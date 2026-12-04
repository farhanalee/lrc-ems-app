package pk.lrc.ems.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.lrc.ems.R
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.User
import pk.lrc.ems.data.VehicleStats
import pk.lrc.ems.ui.components.Avatar
import pk.lrc.ems.ui.components.BannerSlider
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.IconBadge
import pk.lrc.ems.ui.components.SectionTitle
import pk.lrc.ems.ui.theme.Ems
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Small in-memory cache so the numbers show instantly when coming back to Home. */
private var cachedStats: VehicleStats? = null

@Composable
fun HomeScreen(user: User, onOpen: (Tab) -> Unit, onUserRefreshed: (User) -> Unit) {
    var refreshKey by rememberSaveable { mutableIntStateOf(0) }
    var stats by remember { mutableStateOf(cachedStats) }

    LaunchedEffect(refreshKey) {
        try {
            val home = Api.home()
            cachedStats = home.stats
            stats = home.stats
            if (home.user != user) onUserRefreshed(home.user)
        } catch (e: Exception) {
            // offline: keep cached values
        }
    }

    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH))

    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
        // ---------- header + slider ----------
        item {
            Box(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                        .background(Ems.HeroBrush)
                ) {
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 20.dp).size(230.dp).border(38.dp, Color(0x10FFFFFF), CircleShape))
                }
                Column(Modifier.statusBarsPadding().padding(horizontal = 18.dp).padding(top = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(user.initials, size = 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(today.uppercase(), color = Color(0xFFA9C6FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text("$greeting, ${user.firstName}", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(user.role, color = Ems.Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { refreshKey++ }) {
                            Icon(Icons.Rounded.Refresh, "Refresh", tint = Color.White)
                        }
                        Image(
                            painterResource(R.drawable.lrc_logo), null,
                            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(3.dp),
                        )
                    }
                    Spacer(Modifier.height(22.dp))
                    BannerSlider(placement = "home", refreshKey = refreshKey)
                }
            }
        }

        // ---------- quick actions ----------
        item {
            Column(Modifier.padding(horizontal = 18.dp).padding(top = 22.dp)) {
                SectionTitle("Quick actions")
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActionCard(
                        Icons.Rounded.Search, "Vehicle Search", "Exempted / 50% / pass",
                        Ems.Blue, Ems.BlueSoft, locked = !user.can("vehicle_search"),
                        modifier = Modifier.weight(1f),
                    ) { onOpen(Tab.Vehicles) }
                    ActionCard(
                        Icons.Rounded.CalendarMonth, "Leave Search", "Employee leave history",
                        Ems.Violet, Ems.VioletSoft, modifier = Modifier.weight(1f),
                    ) { onOpen(Tab.Leaves) }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ActionCard(
                        Icons.Rounded.EditCalendar, "Leave Form", "Apply a new leave",
                        Ems.Green, Ems.GreenSoft, modifier = Modifier.weight(1f),
                    ) { onOpen(Tab.Apply) }
                    ActionCard(
                        Icons.Rounded.DirectionsCar, "My Access", "${if (user.superAdmin) "All" else user.permissions.size} sections",
                        Ems.Amber, Ems.AmberSoft, modifier = Modifier.weight(1f),
                    ) { onOpen(Tab.Profile) }
                }
            }
        }

        // ---------- vehicle numbers ----------
        val s = stats
        if (s != null) {
            item {
                Column(Modifier.padding(horizontal = 18.dp).padding(top = 26.dp)) {
                    SectionTitle("Vehicle section")
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(Icons.Rounded.CheckCircle, "Exempted", s.exempted, Ems.Green, Ems.GreenSoft, Modifier.weight(1f))
                        StatCard(Icons.Rounded.Percent, "50% Discounted", s.discounted, Ems.Violet, Ems.VioletSoft, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(Icons.Rounded.HourglassTop, "Pending", s.pending, Ems.Amber, Ems.AmberSoft, Modifier.weight(1f))
                        StatCard(Icons.Rounded.QrCode2, "Resident passes", s.passes, Ems.Navy2, Color(0xFFE7EBF5), Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Text(
                "LRC (Private) Ltd. · EMS Portal",
                color = Ems.Muted, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 26.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    soft: Color,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    onClick: () -> Unit,
) {
    EmsCard(modifier = modifier, padding = PaddingValues(16.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(icon, tint, soft)
            Spacer(Modifier.weight(1f))
            if (locked) Icon(Icons.Rounded.Lock, "Locked", tint = Ems.Muted, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = Ems.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Ems.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatCard(icon: ImageVector, label: String, value: Int, tint: Color, soft: Color, modifier: Modifier = Modifier) {
    EmsCard(modifier = modifier, padding = PaddingValues(16.dp)) {
        IconBadge(icon, tint, soft, size = 40.dp, iconSize = 20.dp)
        Spacer(Modifier.height(12.dp))
        Text(String.format(Locale.US, "%,d", value), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Ems.Ink)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Ems.Muted, maxLines = 1)
    }
}
