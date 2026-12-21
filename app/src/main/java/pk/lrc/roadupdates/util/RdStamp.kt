package pk.lrc.roadupdates.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import pk.lrc.roadupdates.data.Rd
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Writes the RD (chainage), date/time and GPS position on a photo taken with the app camera. */
object RdStamp {
    /** A GPS fix worse than this cannot give a trustworthy RD, so it is not used. */
    const val MAX_ACCURACY = 200f

    /**
     * headline = big text ("RD 7+600"); lines = small text below it.
     * gpsRd = RD found by GPS, used to fill the form (null when GPS did not give one).
     * hasRd = false when the photo could not be given any RD.
     */
    class Info(val headline: String, val lines: List<String>, val gpsRd: String?, val hasRd: Boolean)

    /** Gallery file name, e.g. "LRC_RD-7-600_20261221_085612.jpg" ("LRC_20261221_085612.jpg" when there is no RD). */
    fun fileName(info: Info, taken: Date): String {
        val rd = if (info.hasRd) info.headline.replace(Regex("[^A-Za-z0-9]+"), "-") + "_" else ""
        return "LRC_" + rd + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(taken) + ".jpg"
    }

    /** Finds the RD for a photo taken just now. manualRd = RD already selected in the form ("" if none). */
    suspend fun detect(ctx: Context, manualRd: String, taken: Date): Info {
        val loc = if (Gps.allowed(ctx)) Gps.current(ctx) else null
        return build(loc?.latitude, loc?.longitude, loc?.accuracy ?: 0f, manualRd, taken)
    }

    fun build(lat: Double?, lng: Double?, accuracy: Float, manualRd: String, taken: Date): Info {
        val time = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(taken)
        val manual = manualRd.trim()
        if (lat == null || lng == null || accuracy > MAX_ACCURACY) {
            return if (manual.isNotEmpty()) Info("RD $manual", listOf("N5–M9 Link Road, Karachi", time, "RD selected manually, no GPS"), null, true)
            else Info("RD NOT AVAILABLE", listOf("N5–M9 Link Road, Karachi", time, "No GPS location"), null, false)
        }
        val gps = String.format(Locale.US, "GPS %.5f, %.5f (±%d m)", lat, lng, accuracy.toInt())
        val hit = Rd.locate(lat, lng)
        if (hit.onRoad) return Info("RD " + hit.rounded, listOf("N5–M9 Link Road, Karachi", time, gps), hit.rounded, true)
        if (manual.isNotEmpty()) return Info("RD $manual", listOf("N5–M9 Link Road, Karachi (RD selected manually)", time, gps), null, true)
        val km = String.format(Locale.US, "%.1f", hit.distance / 1000)
        return Info("OFF LINK ROAD", listOf("Nearest RD ${hit.rounded}, $km km away", time, gps), null, false)
    }

    /** Draws the band across the top of the photo (phone cameras put their own text at the bottom). */
    fun draw(photo: Bitmap, info: Info, logo: Bitmap?): Bitmap {
        val out = if (photo.isMutable) photo else photo.copy(Bitmap.Config.ARGB_8888, true)
        val w = out.width.toFloat()
        val u = minOf(out.width, out.height) / 100f
        val c = Canvas(out)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val band = 24f * u
        p.color = Color.argb(205, 30, 46, 14)
        c.drawRect(0f, 0f, w, band, p)
        p.color = Color.rgb(166, 211, 60)
        c.drawRect(0f, band, w, band + 0.8f * u, p)

        var right = w - 4f * u
        if (logo != null) {
            val r = 9f * u
            val cx = w - 4f * u - r
            val cy = band / 2f
            p.color = Color.WHITE
            c.drawCircle(cx, cy, r, p)
            val h = r * 0.92f
            c.drawBitmap(logo, null, RectF(cx - h, cy - h, cx + h, cy + h), p)
            right = cx - r - 3f * u
        }
        val left = 4f * u
        fun text(s: String, size: Float, y: Float, color: Int, bold: Boolean) {
            p.typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            p.color = color
            p.textSize = size
            val tw = p.measureText(s)
            if (tw > right - left) p.textSize = size * (right - left) / tw
            c.drawText(s, left, y, p)
        }
        text(info.headline, 8f * u, 9f * u, Color.rgb(200, 236, 110), true)
        info.lines.forEachIndexed { i, s -> text(s, 3.3f * u, (13.4f + i * 4.2f) * u, Color.WHITE, i == 0) }
        return out
    }
}
