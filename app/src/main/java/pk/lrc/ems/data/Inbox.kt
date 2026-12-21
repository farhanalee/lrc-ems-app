package pk.lrc.ems.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * One row in the in-app notification list (Facebook style).
 * @param type leave | vehicle | message | job | update
 * @param open what a tap opens: leaves | vehicles | home | update | job:<id> | leave:<name> | link
 */
data class InboxItem(
    val id: String,
    val type: String,
    val title: String,
    val body: String,
    val time: Long,
    val open: String,
    val link: String = "",
    val photo: String = "",
    val name: String = "",
    val read: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("type", type).put("title", title).put("body", body).put("time", time)
        .put("open", open).put("link", link).put("photo", photo).put("name", name).put("read", read)

    companion object {
        fun fromJson(o: JSONObject) = InboxItem(
            o.str("id"), o.str("type"), o.str("title"), o.str("body"), o.optLong("time"),
            o.str("open"), o.str("link"), o.str("photo"), o.str("name"), o.optBoolean("read"),
        )
    }
}

/**
 * Keeps every notification the app showed (last 150) on the phone, with read / unread state.
 * Filled by [EventChecker] (foreground every 20 s and the background worker), shown by the bell on Home
 * and the Notifications screen. A new item while the app is open also slides down as a pop-up.
 */
object Inbox {
    private const val PREFS = "ems_inbox"
    private const val MAX = 150

    private val _items = MutableStateFlow<List<InboxItem>>(emptyList())
    val items: StateFlow<List<InboxItem>> = _items

    private val _unread = MutableStateFlow(0)
    val unread: StateFlow<Int> = _unread

    /** Newest item that arrived while the app is on screen (drives the slide-down pop-up). */
    val popup = MutableStateFlow<InboxItem?>(null)

    /** Set by MainActivity: true while the app is on screen. */
    @Volatile
    var foreground = false

    private var loaded = false

    @Synchronized
    fun load(context: Context, force: Boolean = false) {
        if (loaded && !force) return
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("items", null)
        val list = try {
            val arr = JSONArray(raw ?: "[]")
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(InboxItem::fromJson) }
        } catch (e: Exception) { emptyList() }
        publish(list)
        loaded = true
    }

    private fun publish(list: List<InboxItem>) {
        val sorted = list.sortedByDescending { it.time }.take(MAX)
        _items.value = sorted
        _unread.value = sorted.count { !it.read }
    }

    private fun save(context: Context, list: List<InboxItem>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("items", arr.toString()).apply()
    }

    @Synchronized
    fun add(context: Context, new: List<InboxItem>) {
        if (new.isEmpty()) return
        load(context, force = true) // the background worker may have added items
        val ids = _items.value.map { it.id }.toHashSet()
        val fresh = new.filter { it.id !in ids }
        if (fresh.isEmpty()) return
        val list = (fresh + _items.value).sortedByDescending { it.time }.take(MAX)
        publish(list)
        save(context, list)
        if (foreground) popup.value = fresh.maxByOrNull { it.time }
    }

    @Synchronized
    fun markRead(context: Context, id: String) {
        val list = _items.value.map { if (it.id == id) it.copy(read = true) else it }
        publish(list)
        save(context, list)
    }

    @Synchronized
    fun markAllRead(context: Context) {
        val list = _items.value.map { it.copy(read = true) }
        publish(list)
        save(context, list)
    }

    @Synchronized
    fun remove(context: Context, id: String) {
        val list = _items.value.filter { it.id != id }
        publish(list)
        save(context, list)
    }

    @Synchronized
    fun clear(context: Context) {
        publish(emptyList())
        save(context, emptyList())
    }
}
