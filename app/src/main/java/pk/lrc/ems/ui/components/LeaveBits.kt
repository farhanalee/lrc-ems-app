package pk.lrc.ems.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.delay
import pk.lrc.ems.data.EmployeePhotos
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.theme.clay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/* ======================= dates ======================= */

/** Reads the leave dates in whatever format the portal sends them. */
object LeaveDates {
    private val patterns = listOf(
        "yyyy-MM-dd", "dd-MM-yyyy", "d-M-yyyy", "dd/MM/yyyy", "d/M/yyyy", "dd.MM.yyyy",
        "dd-MMM-yyyy", "d-MMM-yyyy", "dd MMM yyyy", "d MMM yyyy", "dd MMM, yyyy", "MMM d, yyyy", "MMMM d, yyyy",
        "d MMMM yyyy", "dd MMMM yyyy", "EEE, dd MMM yyyy", "EEEE, d MMMM yyyy", "yyyy/MM/dd",
    ).map { DateTimeFormatter.ofPattern(it, Locale.ENGLISH) }

    fun parse(raw: String?): LocalDate? {
        val s = raw?.trim().orEmpty().let { if (it.length > 10 && it[4] == '-' && it[10] in " T") it.substring(0, 10) else it }
        if (s.isBlank()) return null
        for (f in patterns) {
            try { return LocalDate.parse(s, f) } catch (e: Exception) { }
        }
        // "18-dec-2026" (lower case month)
        val cap = s.split(Regex("(?<=[-\\s/])|(?=[-\\s/])")).joinToString("") { p ->
            if (p.length >= 3 && p.all { it.isLetter() }) p.lowercase().replaceFirstChar { it.uppercase() } else p
        }
        if (cap != s) for (f in patterns) {
            try { return LocalDate.parse(cap, f) } catch (e: Exception) { }
        }
        return null
    }

    private val nice = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val niceDay = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    fun pretty(d: LocalDate): String = d.format(nice)
    fun prettyDay(d: LocalDate): String = d.format(niceDay)
}

enum class LeavePhase { Upcoming, Active, Over, Unknown }

/**
 * Where a leave stands right now.
 * The leave runs from the start of [start] until the end of [end] (midnight after the last leave day).
 */
data class LeaveClock(
    val phase: LeavePhase,
    val start: LocalDate?,
    val end: LocalDate?,
    /** Time left until the leave ends (Active) or starts (Upcoming). */
    val remaining: Duration,
    val totalDays: Int,
    /** Leave days still left, today included (Active only). */
    val daysLeft: Int,
    /** 0..1 how much of the leave has passed. */
    val progress: Float,
) {
    val returnDate: LocalDate? get() = end?.plusDays(1)
}

fun leaveClock(from: String, to: String, now: LocalDateTime = LocalDateTime.now()): LeaveClock {
    val start = LeaveDates.parse(from) ?: LeaveDates.parse(to)
    val end = LeaveDates.parse(to)?.takeIf { start == null || !it.isBefore(start) } ?: start
    if (start == null || end == null) return LeaveClock(LeavePhase.Unknown, null, null, Duration.ZERO, 0, 0, 0f)
    val startAt = start.atStartOfDay()
    val endAt = end.plusDays(1).atStartOfDay()
    val total = (ChronoUnit.DAYS.between(start, end) + 1).toInt()
    return when {
        now.isBefore(startAt) -> LeaveClock(LeavePhase.Upcoming, start, end, Duration.between(now, startAt), total, total, 0f)
        now.isBefore(endAt) -> {
            val all = Duration.between(startAt, endAt).seconds.toFloat()
            val done = Duration.between(startAt, now).seconds.toFloat()
            val left = (ChronoUnit.DAYS.between(now.toLocalDate(), end) + 1).toInt()
            LeaveClock(LeavePhase.Active, start, end, Duration.between(now, endAt), total, left, (done / all).coerceIn(0f, 1f))
        }
        else -> LeaveClock(LeavePhase.Over, start, end, Duration.ZERO, total, 0, 1f)
    }
}

/** "3d 4h", "5h 12m", "12m" */
fun shortDuration(d: Duration): String {
    val days = d.toDays()
    val hours = d.toHours() % 24
    val mins = d.toMinutes() % 60
    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${mins}m"
        else -> "${maxOf(mins, 1)}m"
    }
}

/** Current time that ticks every [periodMs] while the screen is shown. */
@Composable
fun rememberNow(periodMs: Long = 1000L): LocalDateTime {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            delay(periodMs)
            value = LocalDateTime.now()
        }
    }
    return now
}

/* ======================= photo ======================= */

private fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.let { p ->
        when {
            p.isEmpty() -> "?"
            p.size == 1 -> p[0].take(1).uppercase()
            else -> (p.first().take(1) + p.last().take(1)).uppercase()
        }
    }

/**
 * Employee photo (round-cornered), initials while loading or when there is no photo.
 * @param onLeave draws a green "on leave" ring.
 * Tap opens the photo full screen.
 */
@Composable
fun EmployeePhoto(name: String, photo: String?, size: Dp = 46.dp, onLeave: Boolean = false, zoom: Boolean = true) {
    val app = app()
    val canLookUp = app.can("employees")
    var url by remember(name, photo) { mutableStateOf(photo?.ifBlank { null } ?: EmployeePhotos.known(name)) }
    LaunchedEffect(name, photo, canLookUp) {
        if (!photo.isNullOrBlank()) {
            EmployeePhotos.remember(name, photo)
        } else {
            // keep trying until a photo is found (lookups are cached, so this is cheap)
            while (url == null) {
                url = EmployeePhotos.find(name, canLookUp)
                if (url == null) kotlinx.coroutines.delay(125_000)
            }
        }
    }
    var viewer by remember { mutableStateOf(false) }
    val radius = size * 0.36f
    val ring = rememberInfiniteTransition(label = "ring")
    val glow by ring.animateFloat(0.45f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "glow")

    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(size)
                .clay(Ems.Peach, radius, depth = 5.dp, brush = Ems.AvatarBrush)
                .then(if (onLeave) Modifier.border(2.5.dp, Ems.Green.copy(alpha = glow), RoundedCornerShape(radius)) else Modifier)
                .clip(RoundedCornerShape(radius))
                .then(
                    if (zoom && url != null) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { viewer = true }
                    else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) {
            val initials: @Composable () -> Unit = {
                Text(initialsOf(name), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.34f).sp)
            }
            val u = url
            if (u != null) {
                SubcomposeAsyncImage(
                    model = u,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    loading = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { initials() } },
                    error = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { initials() } },
                    modifier = Modifier.fillMaxSize(),
                )
            } else initials()
        }
        if (onLeave) {
            Box(
                Modifier.align(Alignment.BottomEnd).size(size * 0.3f).clip(CircleShape).background(Color.White).padding(2.dp).clip(CircleShape).background(Ems.Green),
            )
        }
    }
    val u = url
    if (viewer && u != null) ImageViewer(u, name) { viewer = false }
}

/* ======================= countdown ======================= */

/** Small pill: "Ends in 2d 5h" / "Starts in 3d" / "Back on duty". Null-safe for unknown dates. */
@Composable
fun LeaveCountdownPill(from: String, to: String, fallbackState: String = "", days: String = "") {
    val now = rememberNow(30_000L)
    val c = leaveClock(from, to, now)
    when (c.phase) {
        LeavePhase.Active -> Pill("Ends in ${shortDuration(c.remaining)}", Ems.Green, Ems.GreenSoft, Icons.Rounded.HourglassBottom)
        LeavePhase.Upcoming -> Pill("Starts in ${shortDuration(c.remaining)}", Ems.Blue, Ems.BlueSoft, Icons.Rounded.Schedule)
        LeavePhase.Over -> Pill("${c.totalDays}d · Back on duty", Ems.Muted, if (pk.lrc.ems.ui.theme.ThemeMode.dark) Color(0xFF262B55) else Color(0xFFEEF1F6))
        LeavePhase.Unknown -> when (fallbackState) {
            "on_leave" -> Pill("On leave", Ems.Green, Ems.GreenSoft)
            "upcoming" -> Pill("Upcoming", Ems.Blue, Ems.BlueSoft)
            else -> Pill("${days.ifBlank { "-" }}d", Ems.Muted, Color(0xFFEEF1F6))
        }
    }
}

/**
 * Big live countdown for a leave that is running now or starting soon:
 * DAYS : HRS : MIN : SEC boxes ticking every second, a progress bar and the return-to-duty date.
 * Shows nothing for an old leave.
 */
@Composable
fun LeaveCountdownPanel(from: String, to: String, modifier: Modifier = Modifier) {
    val now = rememberNow(1000L)
    val c = leaveClock(from, to, now)
    if (c.phase != LeavePhase.Active && c.phase != LeavePhase.Upcoming) return
    val active = c.phase == LeavePhase.Active
    val r = c.remaining
    val brush = if (active) Brush.linearGradient(listOf(Color(0xFF00B37A), Color(0xFF00A3A3), Color(0xFF4F5BFF)))
    else Brush.linearGradient(listOf(Color(0xFF4F5BFF), Color(0xFF8B3DFF)))
    val pulse = rememberInfiniteTransition(label = "live")
    val dot by pulse.animateFloat(0.3f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "dot")

    Column(modifier.fillMaxWidth().clay(Ems.Green, 26.dp, depth = 12.dp, brush = brush).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).alpha(dot).clip(CircleShape).background(Color.White))
            Spacer(Modifier.width(8.dp))
            Text(
                if (active) "ON LEAVE NOW · ${c.daysLeft} day${if (c.daysLeft == 1) "" else "s"} left" else "LEAVE STARTS SOON",
                color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp,
                modifier = Modifier.weight(1f),
            )
            Icon(if (active) Icons.Rounded.HourglassBottom else Icons.Rounded.Schedule, null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TimeBox(r.toDays(), "DAYS", Modifier.weight(1f))
            TimeBox(r.toHours() % 24, "HRS", Modifier.weight(1f))
            TimeBox(r.toMinutes() % 60, "MIN", Modifier.weight(1f))
            TimeBox(r.seconds % 60, "SEC", Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        if (active) {
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x40FFFFFF))) {
                Box(Modifier.fillMaxWidth(c.progress).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color.White))
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.EventAvailable, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            val end = c.end
            val back = c.returnDate
            Text(
                if (active && end != null && back != null) "Leave ends ${LeaveDates.prettyDay(end)} · back on duty ${LeaveDates.prettyDay(back)}"
                else c.start?.let { "Leave starts ${LeaveDates.prettyDay(it)} · ${c.totalDays} day${if (c.totalDays == 1) "" else "s"}" } ?: "",
                color = Color(0xEEFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun TimeBox(value: Long, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(Color(0x33FFFFFF)).border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(16.dp)).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            value.coerceAtLeast(0).toString().padStart(2, '0'),
            color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center,
        )
        Text(label, color = Color(0xDDFFFFFF), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
    }
}
