package pk.lrc.ems.data

import android.content.Context
import org.json.JSONObject

/** Keeps the login token + user on the phone so the app opens logged in. */
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("ems_session", Context.MODE_PRIVATE)

    fun load(): Pair<String, User>? {
        val token = prefs.getString("token", null) ?: return null
        val userJson = prefs.getString("user", null) ?: return null
        return try {
            token to User.fromJson(JSONObject(userJson))
        } catch (e: Exception) {
            null
        }
    }

    fun save(token: String, user: User) {
        prefs.edit().putString("token", token).putString("user", user.toJson().toString()).apply()
    }

    fun updateUser(user: User) {
        prefs.edit().putString("user", user.toJson().toString()).apply()
    }

    fun clear() {
        prefs.edit().remove("token").remove("user").apply()
    }

    var lastUsername: String
        get() = prefs.getString("last_username", "") ?: ""
        set(value) { prefs.edit().putString("last_username", value).apply() }
}
