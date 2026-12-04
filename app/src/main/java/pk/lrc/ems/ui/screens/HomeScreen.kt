package pk.lrc.ems.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AccountCircle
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import pk.lrc.ems.R
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.HomeInfo
import pk.lrc.ems.data.RecentLeave
import pk.lrc.ems.ui.Screen
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.components.Avatar
import pk.lrc.ems.ui.components.BannerSlider
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.IconBadge
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.SectionTitle
import pk.lrc.ems.ui.theme.Ems
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class Action(val icon: ImageVector, val label: String, val tint: Color, val soft: Color, val locked: Boolean = false, val onClick: () -> Unit)

private var cachedHome: HomeInfo? = null
private var cachedLeaves: List<RecentLeave> = emptyList()

@Composable
fun HomeScreen() {
    val app = app()
    val user = app.user
    val uri = LocalUriHandler.current
    var refreshKey by rememberSaveable { mutableIntStateOf(0) }
    var home by remember { mutableStateOf(cachedHome?.takeIf { it.user.username == user?.username }) }
    var leaves by remember { mutableStateOf(cachedLeaves) }
    var leavesTime by remember { mutableStateOf("") }

    // signed-in numbers
    LaunchedEffect(user?.username, refreshKey) {
        if (user == null) { home = null; return@LaunchedEffect }
        try {
            val h = Api.home()
            cachedHome = h
            home = h
        } catch (e: Exception) { }
    }
    // latest leaves - refreshes every minute while Home is open
    LaunchedEffect(refreshKey) {
        while (true) {
            try {
                val l = Api.recentLeaves()
                cachedLeaves = l
                leaves = l
                leavesTime = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH))
            } catch (e: Exception) { }
            delay(60_000)
        }
    }

    val hour = LocalTime.now().hour
    val greeting = when { hour < 12 -> "Good morning"; hour < 17 -> "Good afternoon"; else -> "Good evening" }
    val today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH))

    // ---------- quick actions by permission ----------
    val actions = buildList {
        add(Action(Icons.Rounded.Search, "Vehicle Search", Ems.Blue, Ems.BlueSoft) { app.open(Screen.VehicleSearch) })
        add(Action(Icons.Rounded.CalendarMonth, "Leave Search", Ems.Violet, Ems.VioletSoft) { app.open(Screen.LeaveSearch) })
        add(Action(Icons.Rounded.EditCalendar, "Leave Form", Ems.Green, Ems.GreenSoft, locked = user == null) { app.open(Screen.LeaveForm) })
        if (user != null) {
            if (app.can("vehicles_view")) add(Action(Icons.Rounded.DirectionsCar, "All Vehicles", Ems.Navy2, Color(0xFFE7EBF5)) { app.open(Screen.Vehicles("all")) })
            if (app.can("vehicles_add")) add(Action(Icons.Rounded.AddCircle, "Add Vehicle", Ems.Green, Ems.GreenSoft) { app.open(Screen.VehicleEdit(null)) })
            if (app.can("vehicles_edit") && app.can("vehicles_view")) add(Action(Icons.Rounded.FactCheck, "Approvals", Ems.Amber, Ems.AmberSoft) { app.open(Screen.Vehicles("pending")) })
            if (app.can("vehicle_pass")) {
                add(Action(Icons.Rounded.Badge, "Vehicle Passes", Ems.Blue, Ems.BlueSoft) { app.open(Screen.Passes) })
                add(Action(Icons.Rounded.QrCode2, "New Pass", Ems.Violet, Ems.VioletSoft) { app.open(Screen.PassEdit(null)) })
            }
            if (app.can("vehicle_pass_monitor")) add(Action(Icons.Rounded.QrCodeScanner, "Scan Monitor", Ems.Red, Ems.RedSoft) { app.open(Screen.Scans) })
            if (app.can("employees")) {
                add(Action(Icons.Rounded.Groups, "Employees", Ems.Navy2, Color(0xFFE7EBF5)) { app.open(Screen.Employees) })
                add(Action(Icons.Rounded.PersonAdd, "Add Employee", Ems.Green, Ems.GreenSoft) { app.open(Screen.EmployeeAdd) })
            }
            if (app.can("users")) add(Action(Icons.Rounded.AdminPanelSettings, "Users", Ems.Violet, Ems.VioletSoft) { app.open(Screen.Users) })
            if (app.can("app_banners")) add(Action(Icons.Rounded.PhotoLibrary, "App Banners", Ems.Amber, Ems.AmberSoft) { app.open(Screen.Banners) })
            val portalOnly = listOf("payroll", "letters", "departments", "complaints", "leaves").any { app.can(it) }
            if (portalOnly) add(Action(Icons.Rounded.Language, "Web Portal", Ems.Muted, Color(0xFFEEF1F6)) {
                runCatching { uri.openUri(home?.portalUrl?.ifBlank { null } ?: (Api.baseUrl + "admin/dashboard.php")) }
            })
            add(Action(Icons.Rounded.AccountCircle, "My Profile", Ems.Blue, Ems.BlueSoft) { app.open(Screen.Profile) })
        }
    }

    LazyColumn(Modifier.fillMaxSize().background(Ems.Bg), contentPadding = PaddingValues(bottom = 30.dp)) {
        // ---------- header + banners ----------
        item {
            Box(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(if (user != null) 300.dp else 285.dp)
                        .clip(RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))
                        .background(Ems.HeroBrush)
                ) {
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 18.dp).size(240.dp).border(40.dp, Color(0x10FFFFFF), CircleShape))
                    Box(Modifier.align(Alignment.BottomStart).padding(start = 30.dp, bottom = 60.dp).size(90.dp).border(1.dp, Color(0x1FFFFFFF), CircleShape))
                }
                Column(Modifier.statusBarsPadding().padding(horizontal = 18.dp).padding(top = 10.dp)) {
                    // top row
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painterResource(R.drawable.lrc_logo), null,
                            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(3.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("LRC EMS", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Text("LINK ROAD COMPANY", color = Color(0xFFA9C2EE), fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { refreshKey++ }) { Icon(Icons.Rounded.Refresh, "Refresh", tint = Color.White) }
                        if (user != null) {
                            Box(Modifier.clip(RoundedCornerShape(14.dp)).clickable { app.open(Screen.Profile) }) { Avatar(user.initials, size = 42.dp, fontSize = 15) }
                        } else {
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White)
                                    .clickable { app.open(Screen.Login) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Login, null, tint = Ems.Blue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Login", color = Ems.Navy2, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(today.uppercase(), color = Color(0xFFA9C6FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    if (user != null) {
                        Text("$greeting, ${user.firstName}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Pill(if (user.superAdmin) "Super Admin · Full access" else "${user.role} · ${user.permissions.size} sections", Ems.Mint, Color(0x264FE0A8))
                    } else {
                        Text("Assalam-o-Alaikum", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Check vehicle status and employee leaves.", color = Color(0xFFC4D6FF), fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(16.dp))
                    BannerSlider(placement = "home", refreshKey = refreshKey)
                }
            }
        }

        // ---------- quick actions ----------
        item {
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 22.dp)) {
                SectionTitle(if (user == null) "Quick actions" else "Your sections") {
                    if (user != null) Text("${actions.size}", color = Ems.Muted, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                actions.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                        row.forEach { a -> ActionTile(a, Modifier.weight(1f)) }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // ---------- numbers (signed in) ----------
        val h = home
        if (user != null && h != null && (h.stats != null || h.activeEmployees != null)) {
            item {
                Column(Modifier.padding(top = 12.dp)) {
                    SectionTitle("Today at a glance", Modifier.padding(horizontal = 16.dp))
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        h.stats?.let { s ->
                            StatChip(Icons.Rounded.CheckCircle, "Exempted", s.exempted, Ems.Green, Ems.GreenSoft) { if (app.can("vehicles_view")) app.open(Screen.Vehicles("exempted")) }
                            StatChip(Icons.Rounded.Percent, "50% Discounted", s.discounted, Ems.Violet, Ems.VioletSoft) { if (app.can("vehicles_view")) app.open(Screen.Vehicles("discounted")) }
                            StatChip(Icons.Rounded.HourglassTop, "Pending", s.pending, Ems.Amber, Ems.AmberSoft) { if (app.can("vehicles_view")) app.open(Screen.Vehicles("pending")) }
                            StatChip(Icons.Rounded.Badge, "Passes", s.passes, Ems.Blue, Ems.BlueSoft) { if (app.can("vehicle_pass")) app.open(Screen.Passes) }
                            StatChip(Icons.Rounded.QrCodeScanner, "Scans today", s.scansToday, Ems.Red, Ems.RedSoft) { if (app.can("vehicle_pass_monitor")) app.open(Screen.Scans) }
                        }
                        h.activeEmployees?.let { StatChip(Icons.Rounded.Groups, "Active staff", it, Ems.Navy2, Color(0xFFE7EBF5)) { app.open(Screen.Employees) } }
                    }
                }
            }
        }

        // ---------- latest leaves (live) ----------
        item {
            LatestLeaves(leaves, leavesTime, Modifier.padding(horizontal = 16.dp).padding(top = 22.dp)) { app.open(Screen.LeaveSearch) }
        }

        // ---------- staff login / signed in ----------
        item {
            if (user == null) StaffLoginCard(Modifier.padding(horizontal = 16.dp).padding(top = 22.dp)) { app.open(Screen.Login) }
            else SignedInCard(user.fullname, user.username, Modifier.padding(horizontal = 16.dp).padding(top = 22.dp)) { app.logout() }
        }

        item {
            Text(
                "© LRC (Private) Ltd. · Link Road Company",
                color = Ems.Muted, fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 22.dp).navigationBarsPadding(),
            )
        }
    }
}

@Composable
private fun ActionTile(a: Action, modifier: Modifier = Modifier) {
    EmsCard(modifier = modifier, padding = PaddingValues(vertical = 14.dp, horizontal = 8.dp), onClick = a.onClick) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            IconBadge(a.icon, a.tint, a.soft, size = 46.dp, iconSize = 23.dp)
            if (a.locked) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(20.dp).clip(CircleShape).background(Ems.Navy2),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Lock, "Login needed", tint = Color.White, modifier = Modifier.size(11.dp)) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            a.label, color = Ems.Ink, fontWeight = FontWeight.Bold, fontSize = 12.5.sp,
            textAlign = TextAlign.Center, maxLines = 2, lineHeight = 15.sp, modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun StatChip(icon: ImageVector, label: String, value: Int, tint: Color, soft: Color, onClick: () -> Unit) {
    EmsCard(padding = PaddingValues(14.dp), onClick = onClick, modifier = Modifier.width(138.dp)) {
        IconBadge(icon, tint, soft, size = 36.dp, iconSize = 18.dp)
        Spacer(Modifier.height(10.dp))
        Text(String.format(Locale.US, "%,d", value), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ems.Ink)
        Text(label, fontSize = 12.sp, color = Ems.Muted, maxLines = 1)
    }
}

@Composable
private fun LatestLeaves(leaves: List<RecentLeave>, time: String, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    // highlight moves through the list so the card feels "live"
    var highlight by remember { mutableIntStateOf(0) }
    LaunchedEffect(leaves.size) {
        while (leaves.isNotEmpty()) {
            delay(2500)
            highlight = (highlight + 1) % leaves.size
        }
    }
    val pulse = rememberInfiniteTransition(label = "pulse")
    val dot by pulse.animateFloat(0.3f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "dot")

    EmsCard(modifier = modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        Row(Modifier.padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Latest leaves", style = MaterialTheme.typography.titleLarge, color = Ems.Ink)
                    Spacer(Modifier.width(8.dp))
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(Ems.RedSoft).padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(7.dp).alpha(dot).clip(CircleShape).background(Ems.Red))
                        Spacer(Modifier.width(5.dp))
                        Text("LIVE", color = Ems.Red, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text(if (time.isBlank()) "Recent 5 leave entries" else "Recent 5 entries · updated $time", color = Ems.Muted, fontSize = 12.sp)
            }
            Text("See all", color = Ems.Blue, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onOpen).padding(8.dp))
        }
        if (leaves.isEmpty()) {
            Text("Loading latest leaves…", color = Ems.Muted, modifier = Modifier.padding(18.dp))
        }
        leaves.forEachIndexed { i, l ->
            val bg by animateColorAsState(if (i == highlight) Color(0xFFF2F6FF) else Color.White, tween(500), label = "row")
            Row(
                Modifier.fillMaxWidth().background(bg).padding(horizontal = 18.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val initials = l.name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Ems.AvatarBrush), contentAlignment = Alignment.Center) {
                    Text(initials.ifBlank { "?" }, color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(l.name, fontWeight = FontWeight.Bold, color = Ems.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${l.reason.ifBlank { "Leave" }} · ${l.from}${if (l.to.isNotBlank() && l.to != l.from) " → ${l.to}" else ""}",
                        color = Ems.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                when (l.state) {
                    "on_leave" -> Pill("On leave", Ems.Green, Ems.GreenSoft)
                    "upcoming" -> Pill("Upcoming", Ems.Blue, Ems.BlueSoft)
                    "over" -> Pill("${l.days.ifBlank { "-" }}d · Over", Ems.Muted, Color(0xFFEEF1F6))
                    else -> Pill("${l.days}d", Ems.Muted, Color(0xFFEEF1F6))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StaffLoginCard(modifier: Modifier = Modifier, onLogin: () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(24.dp), spotColor = Color(0x40102A6B))
            .clip(RoundedCornerShape(24.dp))
            .background(Ems.NightBrush)
    ) {
        Box(Modifier.align(Alignment.TopEnd).size(160.dp).border(30.dp, Color(0x10FFFFFF), CircleShape))
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Color(0x26FFFFFF)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AdminPanelSettings, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Staff Login", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                    Text("For LRC staff with a portal account", color = Color(0xFFB9CDF2), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Login to apply leave and manage vehicles, approvals, passes, employees and more - you see only the sections your account is allowed.",
                color = Color(0xFFD5E2FA), fontSize = 13.sp, lineHeight = 19.sp,
            )
            Spacer(Modifier.height(16.dp))
            GradientButton("Staff Login", onClick = onLogin, icon = Icons.AutoMirrored.Rounded.Login, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SignedInCard(name: String, username: String, modifier: Modifier = Modifier, onLogout: () -> Unit) {
    EmsCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.DirectionsCar, Ems.Green, Ems.GreenSoft, size = 40.dp, iconSize = 20.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Signed in as $name", fontWeight = FontWeight.Bold, color = Ems.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("@$username", color = Ems.Muted, fontSize = 12.sp)
            }
            Text("Logout", color = Ems.Red, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onLogout).padding(8.dp))
        }
    }
}
