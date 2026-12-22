package pk.lrc.roadupdates.data

import org.json.JSONArray
import org.json.JSONObject

/* ---------- small JSON helpers ---------- */
fun JSONObject.s(k: String): String = if (isNull(k)) "" else optString(k, "")
fun JSONObject.i(k: String): Int = if (isNull(k)) 0 else optInt(k, 0)
fun JSONObject.d(k: String): Double = if (isNull(k)) 0.0 else optDouble(k, 0.0)

fun <T> JSONArray?.mapObjects(f: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    val out = ArrayList<T>(length())
    for (idx in 0 until length()) {
        val o = optJSONObject(idx)
        if (o != null) out.add(f(o))
    }
    return out
}

/* ---------- models ---------- */
data class User(val id: Int, val name: String, val email: String, val role: String) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("name", name).put("email", email).put("role", role)
    val roleLabel: String
        get() = when (role) {
            "admin" -> "Admin"
            "entry" -> "Entry User"
            "viewer" -> "Report Viewer"
            else -> role
        }

    companion object {
        fun from(o: JSONObject) = User(o.i("id"), o.s("name"), o.s("email"), o.s("role"))
    }
}

data class Img(val id: Int, val path: String)

private fun images(o: JSONObject): List<Img> = o.optJSONArray("images").mapObjects { Img(it.i("id"), it.s("path")) }

data class RoadUpdate(
    val id: Int,
    val title: String,
    val type: String,
    val location: String,
    val status: String,
    val description: String,
    val picture: String,
    val published: Boolean,
    val createdAt: String,
    val images: List<Img>
) {
    val cover: String? get() = images.firstOrNull()?.path ?: picture.ifBlank { null }

    companion object {
        fun from(o: JSONObject) = RoadUpdate(
            o.i("id"), o.s("title"), o.s("update_type"), o.s("location"), o.s("status"), o.s("description"),
            o.s("picture"), o.i("is_published") == 1, o.s("created_at"), images(o)
        )
    }
}

data class Feedback(
    val id: Int,
    val name: String,
    val contact: String,
    val rating: Int,
    val message: String,
    val status: String,
    val createdAt: String
) {
    companion object {
        fun from(o: JSONObject) = Feedback(
            o.i("id"), o.s("traveler_name"), o.s("contact_no"), o.i("rating"), o.s("message"), o.s("status"), o.s("created_at")
        )
    }
}

data class Accident(
    val id: Int,
    val date: String,
    val time: String,
    val location: String,
    val roadName: String,
    val reason: String,
    val injured: Int,
    val deaths: Int,
    val rescueTeam: String,
    val firstReportedTo: String,
    val reportedBy: String,
    val contactNo: String,
    val vehicleNo: String,
    val vehicles: String,
    val details: String,
    val picture: String,
    val userName: String,
    val createdAt: String,
    val imageCount: Int,
    val images: List<Img>
) {
    companion object {
        fun from(o: JSONObject) = Accident(
            o.i("id"), o.s("accident_date"), o.s("accident_time"), o.s("location"), o.s("road_name"), o.s("accident_reason"),
            o.i("injured"), o.i("deaths"), o.s("rescue_team"), o.s("first_reported_to"), o.s("reported_by"), o.s("contact_no"),
            o.s("vehicle_no"), o.s("vehicles"), o.s("details"), o.s("picture"), o.s("user_name"), o.s("created_at"),
            o.i("image_count"), images(o)
        )
    }
}

data class LocationSummary(val location: String, val accidents: Int, val injured: Int, val deaths: Int)

data class StaffUser(val id: Int, val name: String, val email: String, val role: String, val createdAt: String, val isMe: Boolean) {
    companion object {
        fun from(o: JSONObject) = StaffUser(o.i("id"), o.s("name"), o.s("email"), o.s("role"), o.s("created_at"), o.optBoolean("is_me", false))
    }
}

/** Loading state used by every screen */
sealed class Load<out T> {
    data object Loading : Load<Nothing>()
    data class Ok<T>(val data: T) : Load<T>()
    data class Err(val message: String) : Load<Nothing>()
}

/** Runs an API call and turns errors into a friendly message (logs out on expired session). */
suspend fun <T> load(block: suspend () -> T): Load<T> = try {
    Load.Ok(block())
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Api.ApiException) {
    if (e.code == 401) Session.logout()
    Load.Err(e.message ?: "Something went wrong.")
} catch (e: Exception) {
    Load.Err(e.message ?: "Something went wrong.")
}

/** Same options as the website forms */
object Options {
    val reasons = listOf(
        "Over Speeding", "Signal Violation", "Wrong Way", "U-Turn", "Careless Driving",
        "Mechanical Fault", "Bad Road Condition", "Bad Weather", "Unknown", "Other"
    )
    val rescueTeams = listOf("Edhi", "Chhipa", "Rescue 1122", "LRC Team", "Police", "Other")
    val reportedTo = listOf("LRC Team", "Police", "Rescue 1122", "Edhi", "Chhipa", "Hospital", "Citizen Call", "Other")
    val vehicles = listOf(
        "Motorcycle / Bike", "Car", "Auto Rickshaw", "Loader Rickshaw", "Van / Wagon", "Mini Bus", "Bus", "Truck",
        "Trailer", "Oil Tanker", "Tractor Trolley", "Ambulance", "Government Vehicle", "Cyclist", "Pedestrian", "Animal Cart", "Other"
    )
    val updateTypes = listOf("Maintenance", "Road Block", "Lane Closure", "Construction", "Diversion", "Pothole Repair", "Drainage Work", "Other")
    /** Values stored in the database (shared with the website). Never show these directly: use statusLabel(). */
    val updateStatuses = listOf("Ongoing", "Planned", "Resolved")

    /** Official wording shown to people. The saved value stays the same, so the website keeps working. */
    fun statusLabel(status: String): String = when (status) {
        "Ongoing" -> "Work in Progress"
        "Planned" -> "Scheduled Work"
        "Resolved" -> "Work Completed"
        else -> status
    }
    val roles = listOf("admin", "entry", "viewer")
}

/* ---------- Road facilities + emergency helpline (admin: facilities.php) ---------- */
data class Facility(
    val id: Int,
    val title: String,
    val subtitle: String,
    val icon: String,
    val accent: String,
    val color: String,
    val colorDark: String,
    val shortDesc: String,
    val details: String,
    val features: List<String>,
    val featuresText: String,
    val phone: String,
    val phoneTel: String,
    val responseTime: String,
    val availability: String,
    val picture: String,
    val sortOrder: Int,
    val published: Boolean
) {
    companion object {
        fun from(o: JSONObject): Facility {
            val fa = o.optJSONArray("features")
            val feats = ArrayList<String>()
            if (fa != null) for (k in 0 until fa.length()) fa.optString(k).takeIf { it.isNotBlank() }?.let { feats.add(it) }
            return Facility(
                o.i("id"), o.s("title"), o.s("subtitle"), o.s("icon"), o.s("accent"), o.s("color"), o.s("color_dark"),
                o.s("short_desc"), o.s("details"), feats, o.s("features_text"), o.s("phone"), o.s("phone_tel"),
                o.s("response_time"), o.s("availability"), o.s("picture"), o.i("sort_order"), o.i("is_published") == 1
            )
        }
    }
}

data class Emergency(
    val number: String,
    val altNumber: String,
    val title: String,
    val note: String,
    val whatsapp: Boolean,
    val floating: Boolean,
    val facilitiesTitle: String,
    val facilitiesSubtitle: String,
    val tel: String,
    val altTel: String,
    val wa: String
) {
    companion object {
        fun from(o: JSONObject?): Emergency? {
            if (o == null) return null
            return Emergency(
                o.s("emergency_number"), o.s("emergency_alt_number"), o.s("emergency_title").ifBlank { "LRC Emergency Helpline" },
                o.s("emergency_note"), o.s("emergency_whatsapp") == "1", o.s("emergency_floating") == "1",
                o.s("facilities_title").ifBlank { "Road Facilities & Assistance" }, o.s("facilities_subtitle"),
                o.s("emergency_tel"), o.s("emergency_alt_tel"), o.s("emergency_wa")
            )
        }
    }
}

/* ---------- App home banners (admin only: app_banners.php on the website) ---------- */
data class Banner(
    val id: Int,
    val title: String,
    val subtitle: String,
    val image: String,
    val buttonText: String,
    val linkType: String,
    val linkValue: String,
    val color: String,
    val colorDark: String
) {
    companion object {
        fun from(o: JSONObject) = Banner(
            o.i("id"), o.s("title"), o.s("subtitle"), o.s("image"), o.s("button_text"),
            o.s("link_type").ifBlank { "none" }, o.s("link_value"), o.s("color"), o.s("color_dark")
        )
    }
}
