package pk.lrc.ems.data

import org.json.JSONArray
import org.json.JSONObject

/** optString() returns "null" for JSON null - this returns "" instead. */
internal fun JSONObject.str(key: String): String =
    if (!has(key) || isNull(key)) "" else optString(key, "")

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
) {
    companion object {
        fun fromJson(o: JSONObject) = LeaveProfile(
            o.str("name"), o.str("designation"), o.str("department"),
            o.optInt("total_leaves"), o.str("total_days"), o.str("last_leave"), o.optBoolean("stale"),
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
) {
    companion object {
        fun fromJson(o: JSONObject) = LeaveRecord(
            o.str("name"), o.str("designation"), o.str("department"), o.str("from"), o.str("to"),
            o.str("days"), o.str("reason"), o.str("next_schedule"), o.optBoolean("late_comer"),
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
)

val DefaultLeaveTypes = listOf(
    "Casual Leave", "Sick Leave", "Annual Leave", "Emergency Leave", "Half Day Leave", "Eid ul Fitr",
    "Eid ul Adha", "Ashura (Muharram)", "12 Rabi ul Awal", "Pakistan Day", "Independence Day", "Labor Day", "others",
)
