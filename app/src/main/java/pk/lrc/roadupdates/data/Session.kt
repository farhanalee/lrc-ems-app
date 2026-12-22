package pk.lrc.roadupdates.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/** Keeps the logged-in staff user (token is stored privately on the phone). */
object Session {
    private var prefs: SharedPreferences? = null

    var user by mutableStateOf<User?>(null)
        private set

    fun init(ctx: Context) {
        val p = ctx.getSharedPreferences("lrc_session", Context.MODE_PRIVATE)
        prefs = p
        val t = p.getString("token", null)
        val u = p.getString("user", null)
        if (t != null && u != null) {
            Api.token = t
            user = runCatching { User.from(JSONObject(u)) }.getOrNull()
        }
    }

    fun login(token: String, u: User) {
        Api.token = token
        user = u
        prefs?.edit()?.putString("token", token)?.putString("user", u.toJson().toString())?.apply()
    }

    fun logout() {
        Api.token = null
        user = null
        prefs?.edit()?.clear()?.apply()
    }

    val role: String get() = user?.role ?: ""
    val isAdmin: Boolean get() = role == "admin"
    val canEntry: Boolean get() = role == "admin" || role == "entry"
    val canReports: Boolean get() = role == "admin" || role == "viewer"
}
