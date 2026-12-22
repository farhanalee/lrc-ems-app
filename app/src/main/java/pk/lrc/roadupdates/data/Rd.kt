package pk.lrc.roadupdates.data

import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** N5–M9 Link Road chainage helper (same data as the website, from M9LinkRoad.kmz). */
object Rd {
    const val STEP = 200          // metres between points
    const val TOTAL = 21600       // road length in metres
    const val MAX_OFF_ROAD = 400  // metres

    /** lat, lng pairs of chainage 0, 200, 400 ... 21600 m */
    private val RAW = doubleArrayOf(
        24.85975, 67.400503, 24.861552, 67.400379, 24.863354, 67.400255, 24.865156, 67.400131,
        24.866959, 67.400006, 24.868761, 67.399882, 24.870563, 67.399758, 24.872365, 67.399634,
        24.874167, 67.39951, 24.875969, 67.399386, 24.877771, 67.399264, 24.879574, 67.399141,
        24.881376, 67.399018, 24.883178, 67.398895, 24.88498, 67.398772, 24.886782, 67.398649,
        24.888584, 67.398527, 24.890387, 67.398404, 24.892189, 67.398281, 24.893991, 67.398158,
        24.895793, 67.398035, 24.897595, 67.397907, 24.899378, 67.397602, 24.901146, 67.3972,
        24.902914, 67.396798, 24.904682, 67.396396, 24.90645, 67.395994, 24.908218, 67.395593,
        24.909986, 67.395191, 24.911754, 67.394789, 24.913522, 67.394387, 24.91529, 67.393985,
        24.917059, 67.393583, 24.918827, 67.393181, 24.920595, 67.392779, 24.922363, 67.392377,
        24.924131, 67.391975, 24.925916, 67.391695, 24.927716, 67.391801, 24.929461, 67.392296,
        24.931081, 67.393162, 24.932513, 67.394364, 24.933698, 67.395854, 24.934591, 67.397571,
        24.935353, 67.399366, 24.936114, 67.401162, 24.936876, 67.402957, 24.937638, 67.404753,
        24.938399, 67.406549, 24.939161, 67.408344, 24.939928, 67.410137, 24.940786, 67.411879,
        24.94176, 67.413546, 24.942845, 67.415128, 24.944034, 67.416618, 24.945321, 67.418006,
        24.946699, 67.419285, 24.94816, 67.420448, 24.949696, 67.421489, 24.951299, 67.4224,
        24.952959, 67.423179, 24.954667, 67.423819, 24.956414, 67.424318, 24.95819, 67.424672,
        24.959986, 67.42488, 24.96179, 67.424941, 24.963595, 67.424892, 24.9654, 67.424837,
        24.967205, 67.424782, 24.96901, 67.424727, 24.970815, 67.424671, 24.97262, 67.424616,
        24.974425, 67.424561, 24.97623, 67.424506, 24.978035, 67.424451, 24.97984, 67.424395,
        24.981645, 67.42434, 24.98345, 67.424285, 24.985255, 67.42423, 24.987059, 67.424175,
        24.988864, 67.424119, 24.990669, 67.424064, 24.992474, 67.424009, 24.994279, 67.423954,
        24.996084, 67.423898, 24.997889, 67.423843, 24.999694, 67.423788, 25.001499, 67.423733,
        25.003304, 67.423677, 25.005109, 67.423622, 25.006877, 67.423281, 25.008387, 67.422218,
        25.009415, 67.420603, 25.010259, 67.418851, 25.011102, 67.417099, 25.011946, 67.415347,
        25.012789, 67.413594, 25.013633, 67.411842, 25.014533, 67.410127, 25.015771, 67.408692,
        25.017309, 67.407666, 25.018951, 67.406843, 25.020594, 67.40602, 25.022236, 67.405196,
        25.023879, 67.404373, 25.02545, 67.403398, 25.026998, 67.402379, 25.028547, 67.40136,
        25.029752, 67.400567
    )
    val count: Int get() = RAW.size / 2
    fun lat(i: Int): Double = RAW[i * 2]
    fun lng(i: Int): Double = RAW[i * 2 + 1]

    fun fmt(metres: Double): String {
        val m = metres.roundToInt().coerceAtLeast(0)
        return (m / 1000).toString() + "+" + String.format(Locale.US, "%03d", m % 1000)
    }

    /** "6+200" -> 6200, or null */
    fun parse(s: String?): Int? {
        val x = Regex("""^\s*(\d+)\s*\+\s*(\d{1,3})\s*$""").find(s ?: "") ?: return null
        return x.groupValues[1].toInt() * 1000 + x.groupValues[2].toInt()
    }

    /** All RD options used on the website forms: 0+000 to 21+600 every 100 m */
    val options: List<String> by lazy { (0..TOTAL step 100).map { fmt(it.toDouble()) } }

    data class Hit(val chainage: Double, val distance: Double) {
        val exact: String get() = fmt(chainage)
        val rounded: String get() = fmt((min(TOTAL.toDouble(), max(0.0, chainage)) / 100.0).roundToInt() * 100.0)
        val onRoad: Boolean get() = distance <= MAX_OFF_ROAD
    }

    /** Nearest point on the road for a GPS position. */
    fun locate(latitude: Double, longitude: Double): Hit {
        var bestCh = 0.0
        var bestDist = Double.MAX_VALUE
        for (i in 0 until count - 1) {
            val k = cos(lat(i) * Math.PI / 180.0) * 111320.0
            val kk = 110574.0
            val bx = (lng(i + 1) - lng(i)) * k
            val by = (lat(i + 1) - lat(i)) * kk
            val px = (longitude - lng(i)) * k
            val py = (latitude - lat(i)) * kk
            val len2 = bx * bx + by * by
            var t = if (len2 > 0) (px * bx + py * by) / len2 else 0.0
            t = max(0.0, min(1.0, t))
            val dx = px - t * bx
            val dy = py - t * by
            val d = sqrt(dx * dx + dy * dy)
            if (d < bestDist) {
                bestDist = d
                bestCh = (i + t) * STEP
            }
        }
        return Hit(bestCh, bestDist)
    }

    /** lat/lng of a chainage in metres */
    fun point(chainage: Double): Pair<Double, Double> {
        val idx = (chainage / STEP).toInt()
        if (idx >= count - 1) return lat(count - 1) to lng(count - 1)
        if (idx < 0) return lat(0) to lng(0)
        val f = (chainage - idx * STEP) / STEP
        return (lat(idx) + (lat(idx + 1) - lat(idx)) * f) to (lng(idx) + (lng(idx + 1) - lng(idx)) * f)
    }
}
