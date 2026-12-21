package pk.lrc.ems.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * Finds an employee's photo for leave cards (Latest leaves, Leave Search, notifications).
 * Order: photo sent with the leave -> employee list (staff with the Employees permission)
 * -> leave search profile -> employee name suggestions. A found photo is remembered for the
 * whole session; "no photo" is retried after 2 minutes (e.g. after login).
 */
object EmployeePhotos {
    private val cache = ConcurrentHashMap<String, String>()   // key -> url
    private val missed = ConcurrentHashMap<String, Long>()    // key -> time of the last failed lookup
    private val lock = Mutex()
    private const val RETRY_MS = 120_000L

    private fun key(name: String) = name.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    fun remember(name: String, url: String?) {
        if (name.isNotBlank() && !url.isNullOrBlank()) {
            cache[key(name)] = url
            missed.remove(key(name))
        }
    }

    fun known(name: String): String? = cache[key(name)]

    /** Best match by name: exact, then starts-with / contains, then the only result. */
    private fun <T> pick(list: List<T>, k: String, nameOf: (T) -> String): T? =
        list.firstOrNull { key(nameOf(it)) == k }
            ?: list.firstOrNull { key(nameOf(it)).startsWith(k) || k.startsWith(key(nameOf(it))) }
            ?: list.firstOrNull { key(nameOf(it)).contains(k) }
            ?: list.singleOrNull()

    suspend fun find(name: String, canSearchEmployees: Boolean): String? {
        val k = key(name)
        if (k.length < 2) return null
        cache[k]?.let { return it }
        missed[k]?.let { if (System.currentTimeMillis() - it < RETRY_MS) return null }
        return lock.withLock {
            cache[k]?.let { return@withLock it }
            var url: String? = null
            // 1. employee list (photo of every employee) - staff with the Employees permission
            if (canSearchEmployees) {
                url = try {
                    pick(Api.employees(name.trim(), "all").employees, k) { it.name }?.photo?.ifBlank { null }
                } catch (e: Exception) { null }
            }
            // 2. leave search: profile / leave rows may carry the photo (works without login)
            if (url == null) {
                url = try {
                    val r = Api.searchLeaves(name.trim())
                    r.profile?.photo?.ifBlank { null } ?: r.leaves.firstNotNullOfOrNull { it.photo?.ifBlank { null } }
                } catch (e: Exception) { null }
            }
            // 3. employee name suggestions (leave form list) if the portal sends a photo there
            if (url == null) {
                url = try { Api.employeeSuggestionPhoto(name.trim(), k) } catch (e: Exception) { null }
            }
            if (url != null) {
                cache[k] = url
                missed.remove(k)
            } else {
                missed[k] = System.currentTimeMillis()
            }
            url
        }
    }
}
