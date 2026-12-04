package pk.lrc.ems.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import pk.lrc.ems.BuildConfig
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(message: String, val code: Int = 0) : Exception(message)

/** Talks to https://ems.lrcpk.com/api/ - same users & permissions as the web portal. */
object Api {
    private val baseUrl: String = BuildConfig.BASE_URL

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    @Volatile
    var token: String? = null

    /** Called (on the main thread) when the server says the login is no longer valid. */
    var onUnauthorized: (() -> Unit)? = null

    private suspend fun call(
        path: String,
        query: Map<String, String> = emptyMap(),
        form: Map<String, String>? = null,
    ): JSONObject {
        val result = withContext(Dispatchers.IO) {
            val url = (baseUrl + path).toHttpUrl().newBuilder().apply {
                query.forEach { (k, v) -> addQueryParameter(k, v) }
            }.build()
            val builder = Request.Builder().url(url).header("Accept", "application/json")
            token?.let {
                builder.header("X-Auth-Token", it)
                builder.header("Authorization", "Bearer $it")
            }
            if (form != null) {
                val body = FormBody.Builder()
                form.forEach { (k, v) -> body.add(k, v) }
                builder.post(body.build())
            }
            val response = try {
                client.newCall(builder.build()).execute()
            } catch (e: IOException) {
                throw ApiException("No internet connection. Please check and try again.")
            }
            response.use { r ->
                val text = r.body?.string().orEmpty()
                val json = try {
                    JSONObject(text)
                } catch (e: Exception) {
                    throw ApiException("Server error (${r.code}). Please try again.", r.code)
                }
                Pair(r.code, json)
            }
        }
        val (code, json) = result
        if (code == 401 && token != null && path != "api/login.php") {
            onUnauthorized?.invoke()
        }
        if (!json.optBoolean("ok", false)) {
            throw ApiException(json.str("error").ifBlank { "Something went wrong. Please try again." }, code)
        }
        return json
    }

    // ---------- auth ----------
    suspend fun login(username: String, password: String, device: String): Pair<String, User> {
        val json = call("api/login.php", form = mapOf("username" to username, "password" to password, "device" to device))
        return json.str("token") to User.fromJson(json.getJSONObject("user"))
    }

    suspend fun me(): User = User.fromJson(call("api/me.php").getJSONObject("user"))

    suspend fun logout() {
        try { call("api/logout.php") } catch (e: Exception) { }
    }

    // ---------- home / banners ----------
    suspend fun home(): HomeData {
        val json = call("api/home.php")
        val stats = json.optJSONObject("stats")?.let { VehicleStats.fromJson(it) }
        return HomeData(User.fromJson(json.getJSONObject("user")), stats)
    }

    suspend fun banners(placement: String): List<Banner> =
        call("api/banners.php", mapOf("placement" to placement))
            .optJSONArray("banners").mapObjects { Banner.fromJson(it) }
            .filter { it.image.isNotBlank() }

    // ---------- vehicles ----------
    suspend fun searchVehicles(q: String): VehicleSearchResult {
        val json = call("api/vehicles.php", mapOf("action" to "search", "q" to q))
        return VehicleSearchResult(
            json.optJSONArray("vehicles").mapObjects { Vehicle.fromJson(it) },
            json.optJSONArray("passes").mapObjects { ResidentPass.fromJson(it) },
        )
    }

    // ---------- leaves ----------
    suspend fun searchLeaves(q: String, fresh: Boolean = false): LeaveSearchResult {
        val query = mutableMapOf("q" to q)
        if (fresh) query["fresh"] = "1"
        val json = call("api/leave_search.php", query)
        return LeaveSearchResult(
            json.optJSONObject("profile")?.let { LeaveProfile.fromJson(it) },
            json.optJSONArray("leaves").mapObjects { LeaveRecord.fromJson(it) },
        )
    }

    suspend fun employees(q: String): List<Employee> =
        call("api/employees.php", mapOf("q" to q)).optJSONArray("employees").mapObjects { Employee.fromJson(it) }

    suspend fun leaveTypes(): List<String> {
        val arr = call("api/leave_submit.php").optJSONArray("leave_types") ?: return DefaultLeaveTypes
        val out = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        return out.ifEmpty { DefaultLeaveTypes }
    }

    suspend fun submitLeave(
        empName: String,
        designation: String,
        department: String,
        fromDate: String,
        toDate: String,
        leaveReason: String,
        lateComer: Boolean,
    ): String {
        val json = call(
            "api/leave_submit.php",
            form = mapOf(
                "empName" to empName,
                "designation" to designation,
                "department" to department,
                "fromDate" to fromDate,
                "toDate" to toDate,
                "leaveReason" to leaveReason,
                "lateComer" to if (lateComer) "true" else "false",
            ),
        )
        return json.str("message").ifBlank { "Leave saved successfully" }
    }
}
