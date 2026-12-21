package pk.lrc.ems.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import pk.lrc.ems.BuildConfig
import java.io.IOException
import java.util.concurrent.TimeUnit

/** A job opening from the careers portal (careers.lrcpk.com). */
data class Job(
    val id: Int,
    val title: String,
    val department: String,
    val location: String,
    val jobType: String,
    val positions: Int,
    val qualification: String,
    val experience: String,
    val description: String,
    val requirements: String,
    val lastDate: String,
    /** Days until the last date (0 = today is the last day), null when there is no last date. */
    val daysLeft: Int?,
    val open: Boolean,
    val createdAt: String,
    val applyUrl: String,
    val shareUrl: String,
) {
    companion object {
        fun fromJson(o: JSONObject) = Job(
            id = o.optInt("id"),
            title = o.str("title"),
            department = o.str("department"),
            location = o.str("location"),
            jobType = o.str("job_type"),
            positions = o.optInt("positions", 1),
            qualification = o.str("qualification"),
            experience = o.str("experience"),
            description = o.str("description"),
            requirements = o.str("requirements"),
            lastDate = o.str("last_date"),
            daysLeft = if (o.has("days_left") && !o.isNull("days_left")) o.optInt("days_left") else null,
            open = o.optBoolean("open", true),
            createdAt = o.str("created_at"),
            applyUrl = o.str("apply_url").ifBlank { BuildConfig.CAREERS_URL + "job.php?id=" + o.optInt("id") },
            shareUrl = o.str("share_url").ifBlank { BuildConfig.CAREERS_URL + "job.php?id=" + o.optInt("id") },
        )
    }
}

data class CareersBrand(val companyName: String, val heroTitle: String, val heroText: String, val phone: String, val email: String, val logo: String, val url: String)

data class JobList(val brand: CareersBrand?, val seats: Int, val jobs: List<Job>)

/** Reads job openings from https://careers.lrcpk.com/api/jobs.php (public, read only). */
object Careers {
    val baseUrl: String = BuildConfig.CAREERS_URL

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /** Last list loaded (Home shows the "We're hiring" strip from it without waiting). */
    @Volatile
    var cached: JobList? = null

    private suspend fun get(query: Map<String, String>): JSONObject = withContext(Dispatchers.IO) {
        val url = (baseUrl + "api/jobs.php").toHttpUrl().newBuilder().apply {
            query.forEach { (k, v) -> addQueryParameter(k, v) }
        }.build()
        val req = Request.Builder().url(url).header("Accept", "application/json").build()
        val response = try {
            client.newCall(req).execute()
        } catch (e: IOException) {
            throw ApiException("No internet connection. Please check and try again.")
        }
        response.use { r ->
            val text = r.body?.string().orEmpty()
            val json = try { JSONObject(text) } catch (e: Exception) {
                throw ApiException("Careers server error (${r.code}). Please try again.", r.code)
            }
            if (!json.optBoolean("ok", false)) throw ApiException(json.str("error").ifBlank { "Could not load jobs." }, r.code)
            json
        }
    }

    private fun brand(o: JSONObject?): CareersBrand? = o?.let {
        CareersBrand(it.str("company_name"), it.str("hero_title"), it.str("hero_text"), it.str("phone"), it.str("email"), it.str("logo"), it.str("url"))
    }

    suspend fun jobs(q: String = ""): JobList {
        val json = get(if (q.isBlank()) emptyMap() else mapOf("q" to q.trim()))
        // closed jobs or jobs whose last date has passed are never shown
        val jobs = json.optJSONArray("jobs").mapObjects { Job.fromJson(it) }.filter { it.open && (it.daysLeft == null || it.daysLeft >= 0) }
        val list = JobList(brand(json.optJSONObject("brand")), jobs.sumOf { it.positions }, jobs)
        if (q.isBlank()) cached = list
        return list
    }

    suspend fun job(id: Int): Job = Job.fromJson(get(mapOf("id" to id.toString())).getJSONObject("job"))
}
