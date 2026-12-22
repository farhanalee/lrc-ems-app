package pk.lrc.roadupdates.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pk.lrc.roadupdates.data.Rd
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/* ===================== 3D rotating globe (same look as the website) ===================== */
@Composable
fun Globe(size: Dp, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "globe")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "spin")
    val orbit by t.animateFloat(0f, 360f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "orbit")
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f * 0.72f
        val c = center
        // glow
        drawCircle(Brush.radialGradient(listOf(Lrc.Gold.copy(alpha = .35f), Color.Transparent), c, r * 1.6f), r * 1.6f, c)
        // ball
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFDEEC0), Lrc.Gold, Color(0xFF0F6B47), Color(0xFF16230A)), Offset(c.x - r * .35f, c.y - r * .45f), r * 1.7f),
            r, c
        )
        // rotating meridians
        for (k in 0 until 6) {
            val a = Math.toRadians((spin + k * 30f).toDouble())
            val w = (abs(cos(a)) * r).toFloat()
            drawOval(Color.White.copy(alpha = .30f), Offset(c.x - w, c.y - r), Size(w * 2, r * 2), style = Stroke(1.2.dp.toPx()))
        }
        drawOval(Color(0xFF16230A).copy(alpha = .35f), Offset(c.x - r, c.y - r * .22f), Size(r * 2, r * .44f), style = Stroke(1.dp.toPx()))
        // tilted orbit ring + satellite
        rotate(-14f, c) {
            drawOval(Lrc.Gold.copy(alpha = .75f), Offset(c.x - r * 1.35f, c.y - r * .32f), Size(r * 2.7f, r * .64f), style = Stroke(1.6.dp.toPx()))
            val oa = Math.toRadians(orbit.toDouble())
            val sx = c.x + (cos(oa) * r * 1.35f).toFloat()
            val sy = c.y + (sin(oa) * r * .32f).toFloat()
            drawCircle(Lrc.Gold2.copy(alpha = .5f), 7.dp.toPx(), Offset(sx, sy))
            drawCircle(Lrc.Gold2, 3.5.dp.toPx(), Offset(sx, sy))
        }
    }
}

/* ===================== Animated road with toll plaza ===================== */
private fun DrawScope.vehicle(x: Float, baseY: Float, len: Float, h: Float, body: Color, cargo: Color?, facingRight: Boolean) {
    val dir = if (facingRight) 1f else -1f
    scale(dir, 1f, Offset(x + len / 2f, baseY)) {
        val wheelR = h * .2f
        if (cargo != null) {
            drawRoundRect(cargo, Offset(x, baseY - h), Size(len * .68f, h * .78f), CornerRadius(3f))
            drawRoundRect(body, Offset(x + len * .70f, baseY - h * .85f), Size(len * .30f, h * .63f), CornerRadius(5f))
            drawRect(Color(0xFF17323F), Offset(x + len * .84f, baseY - h * .78f), Size(len * .13f, h * .26f))
            for (wx in listOf(.12f, .26f, .80f, .93f)) drawCircle(Color(0xFF0D0F0E), wheelR, Offset(x + len * wx, baseY - wheelR * .2f))
        } else {
            val p = Path().apply {
                moveTo(x, baseY - h * .22f)
                lineTo(x + len * .18f, baseY - h * .45f)
                lineTo(x + len * .32f, baseY - h * .9f)
                lineTo(x + len * .66f, baseY - h * .9f)
                lineTo(x + len * .8f, baseY - h * .48f)
                lineTo(x + len, baseY - h * .4f)
                lineTo(x + len, baseY - h * .12f)
                lineTo(x, baseY - h * .12f)
                close()
            }
            drawPath(p, body)
            drawRect(Color(0xFF17323F), Offset(x + len * .36f, baseY - h * .8f), Size(len * .27f, h * .3f))
            for (wx in listOf(.22f, .78f)) drawCircle(Color(0xFF0D0F0E), wheelR, Offset(x + len * wx, baseY - wheelR * .2f))
        }
        drawCircle(Color(0xFFFFF6C8), 2.2f, Offset(x + len - 2f, baseY - h * .3f))
    }
}

@Composable
fun AnimatedRoad(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "road")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "p")
    Canvas(modifier.fillMaxWidth().height(74.dp)) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF232D29), Color(0xFF101613), Color(0xFF232D29))))
        drawLine(Lrc.Gold, Offset(0f, 1.5f), Offset(w, 1.5f), 3f)
        drawLine(Color.White.copy(alpha = .5f), Offset(0f, 7f), Offset(w, 7f), 2f)
        drawLine(Color.White.copy(alpha = .5f), Offset(0f, h - 5f), Offset(w, h - 5f), 2f)
        drawLine(Lrc.Gold, Offset(0f, h / 2), Offset(w, h / 2), 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(26f, 22f)))
        // toll plaza canopy + booth
        val cw = 90.dp.toPx()
        drawRect(Lrc.Green2.copy(alpha = .45f), Offset(w / 2 - cw / 2, 0f), Size(cw, h))
        drawLine(Lrc.Gold.copy(alpha = .8f), Offset(w / 2 - cw / 2, 0f), Offset(w / 2 - cw / 2, h), 3f)
        drawLine(Lrc.Gold.copy(alpha = .8f), Offset(w / 2 + cw / 2, 0f), Offset(w / 2 + cw / 2, h), 3f)
        val lane = h / 2
        val span = w + 220f
        val cars = listOf(
            Triple(0.00f, Lrc.Gold, true), Triple(0.33f, Color.White, false), Triple(0.62f, Color(0xFF3D7FC4), true)
        )
        cars.forEachIndexed { i, (off, color, truck) ->
            val pos = ((p + off) % 1f) * span - 110f
            vehicle(pos, h - 9f, if (truck) 92f else 56f, lane * .78f, Color.White, if (truck) color else null, true)
            val pos2 = w - (((p * 1.2f + off + .17f) % 1f) * span - 110f)
            val c2 = if (i == 1) Color(0xFF1B7A52) else null
            vehicle(pos2 - 60f, lane - 4f, if (c2 != null) 92f else 56f, lane * .7f, if (c2 != null) Color.White else Color(0xFFE04848), c2, false)
        }
        drawRoundRect(Lrc.Gold, Offset(w / 2 - 22.dp.toPx(), h / 2 - 8.dp.toPx()), Size(44.dp.toPx(), 16.dp.toPx()), CornerRadius(8f))
        drawCircle(Lrc.Mint, 3.dp.toPx(), Offset(w / 2 - 14.dp.toPx(), h / 2))
        drawCircle(Lrc.Red, 3.dp.toPx(), Offset(w / 2 + 14.dp.toPx(), h / 2))
    }
}

/* ===================== Schematic road map with RD labels and markers ===================== */
data class MapPin(val chainage: Double, val color: Color)

@Composable
fun RoadMap(
    modifier: Modifier = Modifier,
    you: Pair<Double, Double>? = null,
    youChainage: Double? = null,
    pins: List<MapPin> = emptyList(),
    height: Dp = 300.dp
) {
    Canvas(modifier.fillMaxWidth().height(height)) {
        drawRect(Brush.linearGradient(listOf(Color(0xFF16230A), Lrc.Green, Lrc.Green2)))
        // grid
        val g = 28.dp.toPx()
        var gx = 0f
        while (gx < size.width) { drawLine(Color.White.copy(alpha = .05f), Offset(gx, 0f), Offset(gx, size.height), 1f); gx += g }
        var gy = 0f
        while (gy < size.height) { drawLine(Color.White.copy(alpha = .05f), Offset(0f, gy), Offset(size.width, gy), 1f); gy += g }

        var minLat = 90.0; var maxLat = -90.0; var minLng = 180.0; var maxLng = -180.0
        for (i in 0 until Rd.count) {
            minLat = minOf(minLat, Rd.lat(i)); maxLat = maxOf(maxLat, Rd.lat(i))
            minLng = minOf(minLng, Rd.lng(i)); maxLng = maxOf(maxLng, Rd.lng(i))
        }
        you?.let {
            minLat = minOf(minLat, it.first); maxLat = maxOf(maxLat, it.first)
            minLng = minOf(minLng, it.second); maxLng = maxOf(maxLng, it.second)
        }
        val kx = cos(Math.toRadians((minLat + maxLat) / 2))
        val spanX = max((maxLng - minLng) * kx, 1e-6)
        val spanY = max(maxLat - minLat, 1e-6)
        val pad = 34.dp.toPx()
        val sc = minOf((size.width - pad * 2) / spanX, (size.height - pad * 2) / spanY)
        val offX = (size.width - spanX * sc) / 2
        val offY = (size.height - spanY * sc) / 2
        fun pt(lat: Double, lng: Double) = Offset(((lng - minLng) * kx * sc + offX).toFloat(), ((maxLat - lat) * sc + offY).toFloat())

        val path = Path()
        for (i in 0 until Rd.count) {
            val o = pt(Rd.lat(i), Rd.lng(i))
            if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
        }
        drawPath(path, Color.Black.copy(alpha = .45f), style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, Lrc.Gold, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))

        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 10.dp.toPx()
            color = android.graphics.Color.WHITE
            isFakeBoldText = true
        }
        val bg = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.argb(210, 2, 26, 17) }
        var ch = 0
        while (ch <= Rd.TOTAL) {
            val (la, ln) = Rd.point(ch.toDouble())
            val o = pt(la, ln)
            drawCircle(Color.White, 3.dp.toPx(), o)
            val label = "RD " + (ch / 1000) + "+000"
            val tw = paint.measureText(label)
            drawContext.canvas.nativeCanvas.apply {
                drawRoundRect(o.x + 6.dp.toPx(), o.y - 8.dp.toPx(), o.x + 12.dp.toPx() + tw, o.y + 6.dp.toPx(), 8f, 8f, bg)
                drawText(label, o.x + 9.dp.toPx(), o.y + 2.dp.toPx(), paint)
            }
            ch += 4000
        }
        for (pin in pins) {
            val (la, ln) = Rd.point(pin.chainage)
            val o = pt(la, ln)
            drawCircle(Color.White, 6.dp.toPx(), o)
            drawCircle(pin.color, 4.5.dp.toPx(), o)
        }
        if (you != null) {
            val me = pt(you.first, you.second)
            if (youChainage != null) {
                val (la, ln) = Rd.point(youChainage)
                drawLine(Lrc.Gold2, me, pt(la, ln), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
            }
            drawCircle(Color(0xFF2F80FF).copy(alpha = .25f), 16.dp.toPx(), me)
            drawCircle(Color.White, 8.dp.toPx(), me)
            drawCircle(Color(0xFF2F80FF), 6.dp.toPx(), me)
        }
    }
}
