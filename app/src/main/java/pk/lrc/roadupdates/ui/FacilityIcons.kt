package pk.lrc.roadupdates.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The same line icons the website uses for facilities (converted from includes/facilities_lib.php). */
object FacilityIcons {
    val labels = linkedMapOf(
        "siren" to "Emergency", "patrol" to "Patrol", "tow" to "Tow truck", "medical" to "Medical",
        "ambulance" to "Ambulance", "fire" to "Fire", "shield" to "Safety", "tools" to "Maintenance",
        "fuel" to "Fuel", "phone" to "Helpline", "camera" to "CCTV", "info" to "Info"
    )

    private val paths: Map<String, List<String>> = mapOf(
        "siren" to listOf(
            "M7 18v-6a5 5 0 0 1 10 0v6",
            "M5 21h14",
            "M4 18h16v3H4z",
            "M12 3V1M4.2 6.2 2.8 4.8M19.8 6.2l1.4-1.4M2 12H1M23 12h-1",
            "M12 12v3"
        ),
        "patrol" to listOf(
            "M3 16V12l2-5h11l3 5h2v4",
            "M3 16h18",
            "M5 17A2 2 0 1 0 9 17A2 2 0 1 0 5 17Z",
            "M15 17A2 2 0 1 0 19 17A2 2 0 1 0 15 17Z",
            "M8 4h3M9.5 2.5v3",
            "M6 12h12"
        ),
        "tow" to listOf(
            "M2 17V9h8v8",
            "M10 12h4l3 5",
            "M4 17.5A2 2 0 1 0 8 17.5A2 2 0 1 0 4 17.5Z",
            "M16 17.5A2 2 0 1 0 20 17.5A2 2 0 1 0 16 17.5Z",
            "M14 12 20 5",
            "M20 5v4a2 2 0 0 1-2 2",
            "M8 17.5h8"
        ),
        "medical" to listOf(
            "M8 3H16A5 5 0 0 1 21 8V16A5 5 0 0 1 16 21H8A5 5 0 0 1 3 16V8A5 5 0 0 1 8 3Z",
            "M12 8v8M8 12h8"
        ),
        "ambulance" to listOf(
            "M2 17V7h11v10",
            "M13 10h4l4 4v3h-8",
            "M4.5 17.5A2 2 0 1 0 8.5 17.5A2 2 0 1 0 4.5 17.5Z",
            "M14.5 17.5A2 2 0 1 0 18.5 17.5A2 2 0 1 0 14.5 17.5Z",
            "M7.5 9.5v4M5.5 11.5h4"
        ),
        "fire" to listOf(
            "M12 22c4 0 7-2.7 7-7 0-3-2-6-4-7.5 0 2.5-1.5 4-3 4 .8-3-1-6.5-4-8.5.5 4-4 6.5-4 12 0 4.3 3.6 7 8 7z",
            "M12 22c-1.7 0-3-1.3-3-3 0-2 2-3 3-5 1 2 3 3 3 5 0 1.7-1.3 3-3 3z"
        ),
        "shield" to listOf(
            "M12 2 4 5v6c0 5 3.4 9.4 8 11 4.6-1.6 8-6 8-11V5z",
            "m9 12 2 2 4-4"
        ),
        "tools" to listOf(
            "M14.7 6.3a4 4 0 0 0-5.4 5.2L3 17.8V21h3.2l6.3-6.3a4 4 0 0 0 5.2-5.4l-2.6 2.6-2.4-.6-.6-2.4z"
        ),
        "fuel" to listOf(
            "M4 21V5a2 2 0 0 1 2-2h6a2 2 0 0 1 2 2v16",
            "M3 21h12",
            "M14 9h2a2 2 0 0 1 2 2v5a1.5 1.5 0 0 0 3 0V8l-3-3",
            "M7 7h4v4H7z"
        ),
        "phone" to listOf(
            "M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3.1 19.5 19.5 0 0 1-6-6A19.8 19.8 0 0 1 2.1 4.2 2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7c.1.9.4 1.8.7 2.7a2 2 0 0 1-.5 2.1L8 9.8a16 16 0 0 0 6 6l1.3-1.3a2 2 0 0 1 2.1-.4c.9.3 1.8.6 2.7.7a2 2 0 0 1 1.7 2z"
        ),
        "camera" to listOf(
            "M3 7h13l3 3v4H3z",
            "M8 14v3H5",
            "M19 10l2-1v6l-2-1",
            "M7.8 10.5A1.2 1.2 0 1 0 10.2 10.5A1.2 1.2 0 1 0 7.8 10.5Z"
        ),
        "info" to listOf(
            "M2 12A10 10 0 1 0 22 12A10 10 0 1 0 2 12Z",
            "M12 16v-5M12 8h.01"
        )
    )

    private val cache = HashMap<String, ImageVector>()

    fun get(key: String): ImageVector = cache.getOrPut(key) {
        val list = paths[key] ?: paths.getValue("shield")
        val b = ImageVector.Builder(
            name = "fac_" + key, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f
        )
        for (d in list) {
            b.addPath(
                pathData = addPathNodes(d), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round
            )
        }
        b.build()
    }
}
