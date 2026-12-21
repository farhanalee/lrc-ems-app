package pk.lrc.ems.data

import org.json.JSONArray
import org.json.JSONObject

/** optString() returns "null" for JSON null - this returns "" instead. */
internal fun JSONObject.str(key: String): String =
    if (!has(key) || isNull(key)) "" else optString(key, "")

/** Employee photo URL sent by the portal (any of the usual field names), or null. */
internal fun JSONObject.photoUrl(): String? =
    listOf("photo", "photo_url", "image", "emp_photo", "passport_photo").map { str(it) }.firstOrNull { it.isNotBlank() }

internal fun <T> JSONArray?.mapObjects(block: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    val out = ArrayList<T>(length())
    for (i in 0 until length()) {
        val o = optJSONObject(i) ?: continue
        out.add(block(o))
    }
    return out
}

data class User(
    val username: String,
    val fullname: String,
    val email: String,
    val role: String,
    val superAdmin: Boolean,
    val permissions: List<String>,
) {
    fun can(permission: String): Boolean = superAdmin || permissions.contains(permission)

    val firstName: String get() = fullname.trim().split(" ").firstOrNull().orEmpty().ifBlank { username }

    val initials: String
        get() {
            val parts = fullname.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            val s = parts.take(2).joinToString("") { it.first().uppercase() }
            return s.ifBlank { username.take(1).uppercase() }
        }

    fun toJson(): JSONObject = JSONObject()
        .put("username", username)
        .put("fullname", fullname)
        .put("email", email)
        .put("role", role)
        .put("super", superAdmin)
        .put("permissions", JSONArray(permissions))

    companion object {
        fun fromJson(o: JSONObject): User {
            val perms = mutableListOf<String>()
            o.optJSONArray("permissions")?.let { arr -> for (i in 0 until arr.length()) perms.add(arr.optString(i)) }
            return User(
                username = o.str("username"),
                fullname = o.str("fullname").ifBlank { o.str("username") },
                email = o.str("email"),
                role = o.str("role").ifBlank { "User" },
                superAdmin = o.optBoolean("super", false),
                permissions = perms,
            )
        }
    }
}

data class Banner(val id: Int, val title: String, val subtitle: String, val image: String, val link: String) {
    companion object {
        fun fromJson(o: JSONObject) = Banner(o.optInt("id"), o.str("title"), o.str("subtitle"), o.str("image"), o.str("link"))
    }
}

data class VehicleStats(
    val total: Int,
    val exempted: Int,
    val discounted: Int,
    val pending: Int,
    val passes: Int,
    val scansToday: Int,
) {
    companion object {
        fun fromJson(o: JSONObject) = VehicleStats(
            o.optInt("total"), o.optInt("exempted"), o.optInt("discounted"),
            o.optInt("pending"), o.optInt("passes"), o.optInt("scans_today"),
        )
    }
}

/** status: exempted | discounted | pending | unknown */
data class Vehicle(
    val id: Int,
    val vehicleNo: String?,
    val status: String,
    val statusText: String,
    val image: String?,
    val referee: String,
    val driver: String,
    val mobile: String,
    val createdAt: String,
    val hasDetails: Boolean,
) {
    companion object {
        fun fromJson(o: JSONObject) = Vehicle(
            id = o.optInt("id"),
            vehicleNo = o.str("vehicle_no").ifBlank { null },
            status = o.str("status"),
            statusText = o.str("status_text"),
            image = o.str("image").ifBlank { null },
            referee = o.str("referee_name"),
            driver = o.str("driver_owner_name"),
            mobile = o.str("mobile_no"),
            createdAt = o.str("created_at"),
            hasDetails = o.has("referee_name"),
        )
    }
}

data class ResidentPass(val id: Int, val vehicleNo: String, val holderName: String, val issueDate: String, val issuer: String) {
    companion object {
        fun fromJson(o: JSONObject) = ResidentPass(o.optInt("id"), o.str("vehicle_no"), o.str("holder_name"), o.str("issue_date"), o.str("issuer_name"))
    }
}

data class VehicleSearchResult(val vehicles: List<Vehicle>, val passes: List<ResidentPass>)

data class Employee(val name: String, val designation: String, val department: String) {
    companion object {
        fun fromJson(o: JSONObject) = Employee(o.str("name"), o.str("designation"), o.str("department"))
    }
}

data class LeaveProfile(
    val name: String,
    val designation: String,
    val department: String,
    val totalLeaves: Int,
    val totalDays: String,
    val lastLeave: String,
    val stale: Boolean,
    val photo: String? = null,
) {
    companion object {
        fun fromJson(o: JSONObject) = LeaveProfile(
            o.str("name"), o.str("designation"), o.str("department"),
            o.optInt("total_leaves"), o.str("total_days"), o.str("last_leave"), o.optBoolean("stale"),
            o.photoUrl(),
        )
    }
}

data class LeaveRecord(
    val name: String,
    val designation: String,
    val department: String,
    val from: String,
    val to: String,
    val days: String,
    val reason: String,
    val nextSchedule: String,
    val lateComer: Boolean,
    val photo: String? = null,
) {
    companion object {
        fun fromJson(o: JSONObject) = LeaveRecord(
            o.str("name"), o.str("designation"), o.str("department"), o.str("from"), o.str("to"),
            o.str("days"), o.str("reason"), o.str("next_schedule"), o.optBoolean("late_comer"),
            o.photoUrl(),
        )
    }
}

data class LeaveSearchResult(val profile: LeaveProfile?, val leaves: List<LeaveRecord>)

data class HomeData(val user: User, val stats: VehicleStats?)

/** Human labels for permission keys (same as the portal). */
val PermissionLabels = linkedMapOf(
    "vehicle_search" to "Vehicle No. Search",
    "vehicles_view" to "View Vehicle Lists",
    "vehicles_add" to "Add New Vehicle",
    "vehicles_edit" to "Update / Approve / Delete",
    "vehicle_pass" to "Resident Vehicle Pass",
    "vehicle_pass_monitor" to "Pass Scan Monitor",
    "employees" to "Employees",
    "complaints" to "Employee Complaints",
    "payroll" to "Payroll",
    "departments" to "Departments",
    "letters" to "Employee Letters",
    "leaves" to "Leave Records",
    "users" to "Users & Permissions",
    "app_banners" to "App Banners",
    "app_notify" to "App Notifications",
)

val DefaultLeaveTypes = listOf(
    "Casual Leave", "Sick Leave", "Annual Leave", "Emergency Leave", "Half Day Leave", "Eid ul Fitr",
    "Eid ul Adha", "Ashura (Muharram)", "12 Rabi ul Awal", "Pakistan Day", "Independence Day", "Labor Day", "others",
)

// ---------------------------------------------------------------- v2 models

data class VehicleFull(
    val id: Int,
    val vehicleNo: String,
    val status: String,
    val statusText: String,
    val image: String?,
    val document: String?,
    val referee: String,
    val driver: String,
    val mobile: String,
    val approved: Boolean,
    val exempted: Boolean,
    val discounted: Boolean,
    val createdAt: String,
) {
    companion object {
        fun fromJson(o: JSONObject) = VehicleFull(
            id = o.optInt("id"),
            vehicleNo = o.str("vehicle_no"),
            status = o.str("status"),
            statusText = o.str("status_text"),
            image = o.str("image").ifBlank { null },
            document = o.str("document").ifBlank { null },
            referee = o.str("referee_name"),
            driver = o.str("driver_owner_name"),
            mobile = o.str("mobile_no"),
            approved = o.optBoolean("approved"),
            exempted = o.optBoolean("exempted"),
            discounted = o.optBoolean("discounted"),
            createdAt = o.str("created_at"),
        )
    }
}

data class VehicleList(val counts: Map<String, Int>, val vehicles: List<VehicleFull>)

data class VehiclePass(
    val id: Int,
    val vehicleNo: String,
    val holderName: String,
    val cnic: String,
    val address: String,
    val issueDate: String,
    val issuer: String,
    val createdAt: String,
    val scans: Int,
    val qrImage: String,
    val verifyUrl: String,
) {
    companion object {
        fun fromJson(o: JSONObject) = VehiclePass(
            o.optInt("id"), o.str("vehicle_no"), o.str("holder_name"), o.str("cnic_no"), o.str("address"),
            o.str("issue_date"), o.str("issuer_name"), o.str("created_at"), o.optInt("scans"),
            o.str("qr_image"), o.str("verify_url"),
        )
    }
}

data class PassScan(val vehicleNo: String, val holderName: String, val scannedAt: String, val totalScans: Int, val ip: String, val device: String) {
    companion object {
        fun fromJson(o: JSONObject) = PassScan(o.str("vehicle_no"), o.str("holder_name"), o.str("scanned_at"), o.optInt("total_scans"), o.str("ip"), o.str("device"))
    }
}

data class ScanReport(val today: Int, val scans: List<PassScan>)

data class EmployeeSummary(
    val id: Int,
    val empId: String,
    val name: String,
    val designation: String,
    val department: String,
    val mobile: String,
    val active: Boolean,
    val photo: String?,
) {
    companion object {
        fun fromJson(o: JSONObject) = EmployeeSummary(
            o.optInt("id"), o.str("emp_id"), o.str("name"), o.str("designation"), o.str("department"),
            o.str("mobile"), o.optInt("status") == 1, o.str("photo").ifBlank { null },
        )
    }
}

data class EmployeeList(val active: Int, val inactive: Int, val employees: List<EmployeeSummary>)

data class LabelValue(val label: String, val value: String)

data class EmployeeDetail(val employee: EmployeeSummary, val fields: List<LabelValue>, val documents: List<LabelValue>)

data class Designation(val name: String, val department: String)

data class EmployeeOptions(val departments: List<String>, val designations: List<Designation>, val nextEmpId: String)

data class PermissionItem(val key: String, val label: String, val description: String, val canGrant: Boolean)

data class PermissionGroup(val key: String, val label: String, val items: List<PermissionItem>)

data class PortalUser(
    val id: Int,
    val username: String,
    val fullname: String,
    val email: String,
    val superAdmin: Boolean,
    val fixed: Boolean,
    val active: Boolean,
    val permissions: List<String>,
    val lastLogin: String,
    val isMe: Boolean,
    val editable: Boolean,
) {
    companion object {
        fun fromJson(o: JSONObject): PortalUser {
            val perms = mutableListOf<String>()
            o.optJSONArray("permissions")?.let { a -> for (i in 0 until a.length()) perms.add(a.optString(i)) }
            return PortalUser(
                o.optInt("id"), o.str("username"), o.str("fullname"), o.str("email"), o.optBoolean("super"),
                o.optBoolean("fixed"), o.optBoolean("active", true), perms, o.str("last_login"),
                o.optBoolean("is_me"), o.optBoolean("editable", true),
            )
        }
    }
}

data class UsersData(val users: List<PortalUser>, val catalog: List<PermissionGroup>, val canMakeSuper: Boolean)

data class BannerAdmin(
    val id: Int,
    val title: String,
    val subtitle: String,
    val image: String,
    val link: String,
    val placement: String,
    val active: Boolean,
    val startsOn: String,
    val endsOn: String,
) {
    companion object {
        fun fromJson(o: JSONObject) = BannerAdmin(
            o.optInt("id"), o.str("title"), o.str("subtitle"), o.str("image"), o.str("link"),
            o.str("placement"), o.optBoolean("active", true), o.str("starts_on"), o.str("ends_on"),
        )
    }
}

data class RecentLeave(
    val name: String,
    val designation: String,
    val department: String,
    val from: String,
    val to: String,
    val days: String,
    val reason: String,
    val state: String,
    val photo: String? = null,
) {
    companion object {
        fun fromJson(o: JSONObject) = RecentLeave(
            o.str("name"), o.str("designation"), o.str("department"), o.str("from"), o.str("to"),
            o.str("days"), o.str("reason"), o.str("state"), o.photoUrl(),
        )
    }
}

data class HomeInfo(val user: User, val stats: VehicleStats?, val activeEmployees: Int?, val inactiveEmployees: Int?, val portalUrl: String)


/* ---------------- app updates + notification feed ---------------- */

data class AppRelease(
    val versionCode: Int,
    val versionName: String,
    val notes: String,
    val apkUrl: String,
    val size: Long,
) {
    companion object {
        fun fromJson(o: JSONObject?): AppRelease? {
            if (o == null) return null
            val url = o.str("apk_url")
            if (url.isBlank()) return null
            return AppRelease(o.optInt("version_code"), o.str("version_name"), o.str("notes"), url, o.optLong("size"))
        }
    }
}

data class FeedLeave(val key: String, val name: String, val designation: String, val from: String, val to: String, val days: String, val reason: String, val photo: String? = null)
data class FeedVehicle(val id: Int, val vehicleNo: String, val statusText: String)
/** A notification written in the portal (App Notifications page). */
data class FeedMessage(val id: Int, val title: String, val body: String, val open: String, val link: String)
data class NotifyFeed(val leaves: List<FeedLeave>, val vehicles: List<FeedVehicle>?, val messages: List<FeedMessage>, val app: AppRelease?)
