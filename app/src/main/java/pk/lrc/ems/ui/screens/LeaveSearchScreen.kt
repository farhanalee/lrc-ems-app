package pk.lrc.ems.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.LeaveProfile
import pk.lrc.ems.data.LeaveRecord
import pk.lrc.ems.data.LeaveSearchResult
import pk.lrc.ems.ui.components.EmployeePhoto
import pk.lrc.ems.ui.components.LeaveCountdownPanel
import pk.lrc.ems.ui.components.LeaveCountdownPill
import pk.lrc.ems.ui.components.LeavePhase
import pk.lrc.ems.ui.components.leaveClock
import pk.lrc.ems.ui.components.EmptyState
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.ErrorState
import pk.lrc.ems.ui.components.HeroHeader
import pk.lrc.ems.ui.components.HeroSearchField
import pk.lrc.ems.ui.components.MessageBanner
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.clayPage
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.LocalRefresh
import pk.lrc.ems.ui.theme.clay

@Composable
fun LeaveSearchScreen(initial: String = "") {
    val app = pk.lrc.ems.ui.app()
    var query by rememberSaveable { mutableStateOf(initial) }
    var result by remember { mutableStateOf<LeaveSearchResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }

    val q = query.trim()
    LaunchedEffect(q, retry, LocalRefresh.current) {
        error = null
        if (q.length < 2) {
            result = null
            loading = false
            return@LaunchedEffect
        }
        delay(400)
        loading = true
        try {
            result = Api.searchLeaves(q, fresh = retry > 0)
        } catch (e: Exception) {
            error = e.message
        } finally {
            loading = false
        }
    }

    LazyColumn(Modifier.fillMaxSize().clayPage(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            HeroHeader("Employee Leave Search", "Leave history from the leave register", Icons.Rounded.CalendarMonth, onBack = { app.nav.back() }) {
                HeroSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search employee name…",
                    loading = loading,
                )
            }
        }

        val r = result
        when {
            error != null -> item { ErrorState(error ?: "", onRetry = { retry++ }) }
            q.length < 2 -> item {
                EmptyState(Icons.Rounded.PersonSearch, "Search an employee", "Type at least 2 letters of the name to see all leaves, total days and the latest leave.")
            }
            r == null -> item { Spacer(Modifier.height(1.dp)) }
            r.leaves.isEmpty() -> item {
                EmptyState(Icons.Rounded.EventBusy, "No leave found", "No leave record matches \"$q\".")
            }
            else -> {
                r.profile?.let { p ->
                    item { ProfileCard(p, r.leaves.firstNotNullOfOrNull { it.photo }, Modifier.padding(horizontal = 16.dp).padding(top = 18.dp)) }
                    if (p.stale) {
                        item {
                            Box(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp)) {
                                MessageBanner(
                                    "Last leave is older than 4 months.",
                                    Ems.Amber, Ems.AmberSoft, Icons.Rounded.Warning,
                                )
                            }
                        }
                    }
                }
                // running / next leave: live countdown (days, hours, minutes, seconds)
                val live = r.leaves.firstOrNull {
                    val c = leaveClock(it.from, it.to)
                    c.phase == LeavePhase.Active
                } ?: r.leaves.filter { leaveClock(it.from, it.to).phase == LeavePhase.Upcoming }.minByOrNull { leaveClock(it.from, it.to).remaining }
                if (live != null) {
                    item {
                        Box(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp)) {
                            LeaveCountdownPanel(live.from, live.to)
                        }
                    }
                }
                item {
                    Text(
                        "Leave history (${r.leaves.size})",
                        style = MaterialTheme.typography.titleMedium, color = Ems.Ink,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 4.dp),
                    )
                }
                itemsIndexed(r.leaves) { index, leave ->
                    LeaveCard(leave, latest = index == 0, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp))
                }
            }
        }
    }
}

private fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.let { parts ->
        when {
            parts.isEmpty() -> "—"
            parts.size == 1 -> parts[0].take(1).uppercase()
            else -> (parts.first().take(1) + parts.last().take(1)).uppercase()
        }
    }

@Composable
private fun ProfileCard(p: LeaveProfile, leavePhoto: String?, modifier: Modifier = Modifier) {
    EmsCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmployeePhoto(p.name, p.photo ?: leavePhoto, size = 68.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(p.name, style = MaterialTheme.typography.titleLarge, color = Ems.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(p.designation, p.department).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "—" },
                    color = Ems.Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 2,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = Ems.Line)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStat("Total leaves", p.totalLeaves.toString(), Ems.Blue, Ems.BlueSoft, Modifier.weight(1f))
            MiniStat("Total days", p.totalDays.ifBlank { "0" }, Ems.Green, Ems.GreenSoft, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().clay(Ems.VioletSoft, 20.dp, depth = 6.dp).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Schedule, null, tint = Ems.Violet, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Last leave", color = Ems.Violet, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(p.lastLeave.ifBlank { "—" }, color = Ems.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, tint: Color, soft: Color, modifier: Modifier = Modifier) {
    Column(modifier.clay(soft, 20.dp, depth = 6.dp).padding(12.dp)) {
        Text(value, color = tint, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = Ems.Ink2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LeaveCard(l: LeaveRecord, latest: Boolean, modifier: Modifier = Modifier) {
    EmsCard(modifier = modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(l.reason.ifBlank { "Leave" }, style = MaterialTheme.typography.titleMedium, color = Ems.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(l.name, color = Ems.Muted, fontSize = 12.sp, maxLines = 1)
            }
            val phase = leaveClock(l.from, l.to).phase
            if (phase == LeavePhase.Active || phase == LeavePhase.Upcoming) LeaveCountdownPill(l.from, l.to)
            else if (latest) Pill("Latest", Ems.Blue, Ems.BlueSoft, Icons.Rounded.Star)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            DateBox("From", l.from, Modifier.weight(1f))
            Text("→", color = Ems.Muted, modifier = Modifier.padding(horizontal = 8.dp))
            DateBox("To", l.to.ifBlank { l.from }, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Column(
                Modifier.clay(Ems.Navy2, 18.dp, depth = 6.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(l.days.ifBlank { "—" }, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text("days", color = Color(0xFFA9C2EE), fontSize = 10.sp)
            }
        }
        if (l.nextSchedule.isNotBlank() || l.lateComer) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (l.nextSchedule.isNotBlank()) Pill("Next: ${l.nextSchedule}", Ems.Green, Ems.GreenSoft, Icons.Rounded.CalendarMonth)
                if (l.lateComer) Pill("Late comer", Ems.Red, Ems.RedSoft, Icons.Rounded.NotificationsActive)
            }
        }
    }
}

@Composable
private fun DateBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clay(Color(0xFFF4F7FB), 18.dp, depth = 6.dp).padding(horizontal = 10.dp, vertical = 7.dp)) {
        Text(label, color = Ems.Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(value.ifBlank { "—" }, color = Ems.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
