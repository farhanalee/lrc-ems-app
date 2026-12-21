package pk.lrc.ems.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import pk.lrc.ems.BuildConfig
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(message: String, val code: Int = 0) : Exception(message)

/** Talks to https://ems.lrcpk.com/api/ - same users, data and permissions as the web portal. */
object Api {
    val baseUrl: String = BuildConfig.BASE_URL

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    @Volatile
    var token: String? = null

    /** Called (on the main thread) when the server says the login is no longer valid. */
    var onUnauthorized: (() -> Unit)? = null

    private suspend fun call(
        path: String,
        query: Map<String, String> = emptyMap(),
        body: RequestBody? = null,
    ): JSONObject {
        val (code, json) = withContext(Dispatchers.IO) {
            val url = (baseUrl + path).toHttpUrl().newBuilder().apply {
                query.forEach { (k, v) -> addQueryParameter(k, v) }
            }.build()
            val builder = Request.Builder().url(url).header("Accept", "application/json")
            token?.let {
                builder.header("X-Auth-Token", it)
                builder.header("Authorization", "Bearer $it")
            }
            if (body != null) builder.post(body)
            val response = try {
                client.newCall(builder.build()).execute()
            } catch (e: IOException) {
                throw ApiException("No internet connection. Please check and try again.")
            }
            response.use { r ->
                val text = r.body?.string().orEmpty()
                val parsed = try {
                    JSONObject(text)
                } catch (e: Exception) {
                    throw ApiException("Server error (${r.code}). Please try again.", r.code)
                }
                Pair(r.code, parsed)
            }
        }
        if (code == 401 && token != null && !path.endsWith("login.php")) {
            onUnauthorized?.invoke()
        }
        if (!json.optBoolean("ok", false)) {
            throw ApiException(json.str("error").ifBlank { "Something went wrong. Please try again." }, code)
        }
        return json
    }

    private fun form(fields: List<Pair<String, String>>): RequestBody =
        FormBody.Builder().apply { fields.forEach { (k, v) -> add(k, v) } }.build()

    private fun multipart(fields: List<Pair<String, String>>, files: Map<String, UploadFile>): RequestBody =
        MultipartBody.Builder().setType(MultipartBody.FORM).apply {
            fields.forEach { (k, v) -> addFormDataPart(k, v) }
            files.forEach { (k, f) -> addFormDataPart(k, f.fileName, f.bytes.toRequestBody(f.mime.toMediaType())) }
        }.build()

    private fun post(path: String, action: String, fields: List<Pair<String, String>>, files: Map<String, UploadFile> = emptyMap()) =
        Triple(path, mapOf("action" to action), if (files.isEmpty()) form(fields) else multipart(fields, files))

    private suspend fun send(t: Triple<String, Map<String, String>, RequestBody>): JSONObject = call(t.first, t.second, t.third)

    private fun Boolean.bit() = if (this) "1" else "0"

    // ================= auth =================
    suspend fun login(username: String, password: String, device: String): Pair<String, User> {
        val json = call("api/login.php", body = form(listOf("username" to username, "password" to password, "device" to device)))
        return json.str("token") to User.fromJson(json.getJSONObject("user"))
    }

    suspend fun logout() {
        try { call("api/logout.php") } catch (e: Exception) { }
    }

    suspend fun home(): HomeInfo {
        val json = call("api/home.php")
        val emp = json.optJSONObject("employees")
        return HomeInfo(
            User.fromJson(json.getJSONObject("user")),
            json.optJSONObject("stats")?.let { VehicleStats.fromJson(it) },
            emp?.optInt("active"),
            emp?.optInt("inactive"),
            json.str("portal_url"),
        )
    }

    // ================= public =================
    suspend fun banners(placement: String): Pair<Int, List<Banner>> {
        val json = call("api/banners.php", mapOf("placement" to placement))
        val list = json.optJSONArray("banners").mapObjects { Banner.fromJson(it) }.filter { it.image.isNotBlank() }
        return json.optInt("interval", 4).coerceIn(3, 15) to list
    }

    /** Latest published app version (null when none uploaded yet). */
    suspend fun appVersion(): AppRelease? = AppRelease.fromJson(call("api/app_version.php").optJSONObject("app"))

    /** New leaves / vehicles / app version for notifications. */
    suspend fun notifyFeed(): NotifyFeed {
        val json = call("api/notify.php")
        return NotifyFeed(
            json.optJSONArray("leaves").mapObjects {
                FeedLeave(it.str("key"), it.str("name"), it.str("designation"), it.str("from"), it.str("to"), it.str("days"), it.str("reason"), it.photoUrl())
            },
            if (json.isNull("vehicles")) null else json.optJSONArray("vehicles").mapObjects {
                FeedVehicle(it.optInt("id"), it.str("vehicle_no"), it.str("status_text"))
            },
            json.optJSONArray("messages").mapObjects {
                FeedMessage(it.optInt("id"), it.str("title"), it.str("body"), it.str("open"), it.str("link"))
            },
            AppRelease.fromJson(json.optJSONObject("app")),
        )
    }

    /** Plain download (APK updates). */
    fun downloadTo(url: String, target: java.io.File, onProgress: (Float) -> Unit) {
        val req = Request.Builder().url(url).build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw ApiException("Download failed (${r.code})")
            val body = r.body ?: throw ApiException("Download failed")
            val total = body.contentLength()
            target.parentFile?.mkdirs()
            body.byteStream().use { input ->
                target.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        done += n
                        if (total > 0) onProgress(done.toFloat() / total)
                    }
                }
            }
        }
    }

    suspend fun recentLeaves(limit: Int = 5): List<RecentLeave> =
        call("api/leaves_recent.php", mapOf("limit" to limit.toString())).optJSONArray("leaves").mapObjects { RecentLeave.fromJson(it) }

    suspend fun searchVehicles(q: String): VehicleSearchResult {
        val json = call("api/vehicles.php", mapOf("action" to "search", "q" to q))
        return VehicleSearchResult(
            json.optJSONArray("vehicles").mapObjects { Vehicle.fromJson(it) },
            json.optJSONArray("passes").mapObjects { ResidentPass.fromJson(it) },
        )
    }

    suspend fun searchLeaves(q: String, fresh: Boolean = false): LeaveSearchResult {
        val query = mutableMapOf("q" to q)
        if (fresh) query["fresh"] = "1"
        val json = call("api/leave_search.php", query)
        return LeaveSearchResult(
            json.optJSONObject("profile")?.let { LeaveProfile.fromJson(it) },
            json.optJSONArray("leaves").mapObjects { LeaveRecord.fromJson(it) },
        )
    }

    // ================= leave form =================
    suspend fun employeeSuggestions(q: String): List<Employee> =
        call("api/employees.php", mapOf("q" to q)).optJSONArray("employees").mapObjects { Employee.fromJson(it) }

    /** Photo from the employee name suggestions (if the portal sends one), matched by name key. */
    suspend fun employeeSuggestionPhoto(q: String, key: String): String? {
        val arr = call("api/employees.php", mapOf("q" to q)).optJSONArray("employees")
        val list = arr.mapObjects { it.str("name") to it.photoUrl() }.filter { !it.second.isNullOrBlank() }
        fun k(s: String) = s.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
        return (list.firstOrNull { k(it.first) == key } ?: list.singleOrNull())?.second
    }

    suspend fun leaveTypes(): List<String> {
        val arr = call("api/leave_submit.php").optJSONArray("leave_types") ?: return DefaultLeaveTypes
        return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }.ifEmpty { DefaultLeaveTypes }
    }

    suspend fun submitLeave(empName: String, designation: String, department: String, fromDate: String, toDate: String, leaveReason: String, lateComer: Boolean): String {
        val json = call(
            "api/leave_submit.php",
            body = form(listOf(
                "empName" to empName, "designation" to designation, "department" to department,
                "fromDate" to fromDate, "toDate" to toDate, "leaveReason" to leaveReason,
                "lateComer" to if (lateComer) "true" else "false",
            )),
        )
        return json.str("message").ifBlank { "Leave saved successfully" }
    }

    // ================= vehicles =================
    suspend fun vehicleList(status: String, q: String): VehicleList {
        val json = call("api/vehicles.php", mapOf("action" to "list", "status" to status, "q" to q))
        val counts = mutableMapOf<String, Int>()
        json.optJSONObject("counts")?.let { c -> c.keys().forEach { k -> counts[k] = c.optInt(k) } }
        return VehicleList(counts, json.optJSONArray("vehicles").mapObjects { VehicleFull.fromJson(it) })
    }

    suspend fun vehicle(id: Int): VehicleFull =
        VehicleFull.fromJson(call("api/vehicles.php", mapOf("action" to "get", "id" to id.toString())).getJSONObject("vehicle"))

    suspend fun saveVehicle(
        id: Int?, vehicleNo: String, exempted: Boolean, discounted: Boolean, approved: Boolean,
        referee: String, driver: String, mobile: String, photo: UploadFile?, document: UploadFile?,
    ): VehicleFull {
        val fields = mutableListOf(
            "vehicle_no" to vehicleNo, "exempted" to exempted.bit(), "discounted" to discounted.bit(), "approved" to approved.bit(),
            "referee_name" to referee, "driver_owner_name" to driver, "mobile_no" to mobile,
        )
        if (id != null) fields.add("id" to id.toString())
        val files = mutableMapOf<String, UploadFile>()
        photo?.let { files["v_image"] = it }
        document?.let { files["document_path"] = it }
        return VehicleFull.fromJson(send(post("api/vehicles.php", "save", fields, files)).getJSONObject("vehicle"))
    }

    suspend fun approveVehicle(id: Int, approved: Boolean): String =
        send(post("api/vehicles.php", "approve", listOf("id" to id.toString(), "approved" to approved.bit()))).str("message")

    suspend fun deleteVehicle(id: Int): String =
        send(post("api/vehicles.php", "delete", listOf("id" to id.toString()))).str("message")

    // ================= vehicle passes =================
    suspend fun passes(q: String): List<VehiclePass> =
        call("api/passes.php", mapOf("action" to "list", "q" to q)).optJSONArray("passes").mapObjects { VehiclePass.fromJson(it) }

    suspend fun pass(id: Int): VehiclePass =
        VehiclePass.fromJson(call("api/passes.php", mapOf("action" to "get", "id" to id.toString())).getJSONObject("pass"))

    suspend fun savePass(id: Int?, vehicleNo: String, holder: String, cnic: String, address: String, issueDate: String, issuer: String): VehiclePass {
        val fields = mutableListOf(
            "vehicle_no" to vehicleNo, "holder_name" to holder, "cnic_no" to cnic,
            "address" to address, "issue_date" to issueDate, "issuer_name" to issuer,
        )
        if (id != null) fields.add("id" to id.toString())
        return VehiclePass.fromJson(send(post("api/passes.php", "save", fields)).getJSONObject("pass"))
    }

    suspend fun deletePass(id: Int): String = send(post("api/passes.php", "delete", listOf("id" to id.toString()))).str("message")

    suspend fun scans(date: String): ScanReport {
        val json = call("api/passes.php", mapOf("action" to "scans", "date" to date))
        return ScanReport(json.optInt("today"), json.optJSONArray("scans").mapObjects { PassScan.fromJson(it) })
    }

    // ================= employees =================
    suspend fun employees(q: String, status: String): EmployeeList {
        val json = call("api/employees.php", mapOf("action" to "list", "q" to q, "status" to status))
        return EmployeeList(json.optInt("active"), json.optInt("inactive"), json.optJSONArray("employees").mapObjects { EmployeeSummary.fromJson(it) })
    }

    suspend fun employee(id: Int): EmployeeDetail {
        val json = call("api/employees.php", mapOf("action" to "get", "id" to id.toString()))
        return EmployeeDetail(
            EmployeeSummary.fromJson(json.getJSONObject("employee")),
            json.optJSONArray("fields").mapObjects { LabelValue(it.str("label"), it.str("value")) },
            json.optJSONArray("documents").mapObjects { LabelValue(it.str("label"), it.str("url")) },
        )
    }

    suspend fun employeeOptions(): EmployeeOptions {
        val json = call("api/employees.php", mapOf("action" to "options"))
        val depts = json.optJSONArray("departments")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
        return EmployeeOptions(depts, json.optJSONArray("designations").mapObjects { Designation(it.str("name"), it.str("department")) }, json.str("next_emp_id"))
    }

    suspend fun setEmployeeStatus(id: Int, active: Boolean): String =
        send(post("api/employees.php", "status", listOf("id" to id.toString(), "status" to active.bit()))).str("message")

    suspend fun addEmployee(fields: List<Pair<String, String>>, files: Map<String, UploadFile>): String =
        send(post("api/employees.php", "add", fields, files)).str("message")

    // ================= users =================
    suspend fun users(): UsersData {
        val json = call("api/users.php", mapOf("action" to "list"))
        val catalog = json.optJSONArray("catalog").mapObjects { g ->
            PermissionGroup(
                g.str("key"), g.str("label"),
                g.optJSONArray("items").mapObjects { PermissionItem(it.str("key"), it.str("label"), it.str("description"), it.optBoolean("can_grant")) },
            )
        }
        return UsersData(json.optJSONArray("users").mapObjects { PortalUser.fromJson(it) }, catalog, json.optBoolean("can_make_super"))
    }

    suspend fun saveUser(
        id: Int?, fullname: String, username: String, email: String, password: String,
        active: Boolean, superAdmin: Boolean, permissions: List<String>,
    ): String {
        val fields = mutableListOf(
            "fullname" to fullname, "username" to username, "email" to email,
            "password" to password, "password_confirm" to password,
            "status" to active.bit(), "access" to if (superAdmin) "super" else "custom",
        )
        if (id != null) fields.add("id" to id.toString())
        permissions.forEach { fields.add("perms[]" to it) }
        return send(post("api/users.php", "save", fields)).str("message")
    }

    suspend fun setUserStatus(id: Int, active: Boolean): String =
        send(post("api/users.php", "status", listOf("id" to id.toString(), "status" to active.bit()))).str("message")

    suspend fun deleteUser(id: Int): String = send(post("api/users.php", "delete", listOf("id" to id.toString()))).str("message")

    // ================= banners (manage) =================
    suspend fun allBanners(): Pair<Int, List<BannerAdmin>> {
        val json = call("api/banners.php", mapOf("action" to "all"))
        return json.optInt("interval", 4) to json.optJSONArray("banners").mapObjects { BannerAdmin.fromJson(it) }
    }

    suspend fun saveBanner(id: Int?, title: String, subtitle: String, link: String, placement: String, startsOn: String, endsOn: String, image: UploadFile?): String {
        val fields = mutableListOf(
            "title" to title, "subtitle" to subtitle, "link_url" to link, "placement" to placement,
            "starts_on" to startsOn, "ends_on" to endsOn,
        )
        if (id != null) fields.add("id" to id.toString())
        return send(post("api/banners.php", "save", fields, image?.let { mapOf("image" to it) } ?: emptyMap())).str("message")
    }

    suspend fun bannerAction(action: String, id: Int, dir: String = ""): String =
        send(post("api/banners.php", action, listOf("id" to id.toString(), "dir" to dir))).str("message")

    suspend fun bannerInterval(seconds: Int): String =
        send(post("api/banners.php", "settings", listOf("interval" to seconds.toString()))).str("message")
}
