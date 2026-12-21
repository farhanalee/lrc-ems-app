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
import pk.lrc.ems.ui.LocalRefresh
import pk.lrc.ems.ui.theme.ThemeMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import pk.lrc.ems.ui.theme.clayPress
import pk.lrc.ems.ui.theme.ClayBox
import pk.lrc.ems.ui.components.GlassOrb
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.ui.graphics.graphicsLayer
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.HomeInfo
import pk.lrc.ems.data.RecentLeave
import pk.lrc.ems.ui.Screen
import pk.lrc.ems.ui.app
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.HourglassBottom
import pk.lrc.ems.data.Job
import pk.lrc.ems.ui.components.EmployeePhoto
import pk.lrc.ems.ui.components.LeavePhase
import pk.lrc.ems.ui.components.leaveClock
import pk.lrc.ems.ui.components.rememberNow
import pk.lrc.ems.ui.components.Avatar
import pk.lrc.ems.ui.components.BannerSlider
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.IconBadge
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.SectionTitle
import pk.lrc.ems.ui.components.clayPage
import pk.lrc.ems.ui.components.ClayButton
import pk.lrc.ems.ui.components.ClayBubbles
import pk.lrc.ems.ui.components.ClayIconButton
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.theme.clay
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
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

    // ---------- auto refresh ----------
    // Latest leaves + signed-in numbers refresh every 2 seconds while Home is on screen and the app is open
    // (paused in the background). Banners re-check every 30 seconds.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val pulled = LocalRefresh.current
    // swipe down: reload everything now, banners included
    LaunchedEffect(pulled) { if (pulled > 0) refreshKey++ }
    LaunchedEffect(user?.username, pulled) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var tick = 0
            while (true) {
                try {
                    val l = Api.recentLeaves(20)
                    cachedLeaves = l
                    if (l != leaves) leaves = l
                    leavesTime = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH))
                } catch (e: Exception) { }
                if (user != null) {
                    try {
                        val h = Api.home()
                        cachedHome = h
                        if (h != home) home = h
                    } catch (e: Exception) { }
                } else {
                    home = null
                }
                if (tick > 0 && tick % 15 == 0) refreshKey++
                tick++
                delay(2_000)
            }
        }
    }

    // job openings from the careers portal (everyone sees them)
    var jobs by remember { mutableStateOf(pk.lrc.ems.data.Careers.cached) }
    LaunchedEffect(refreshKey) {
        try { jobs = pk.lrc.ems.data.Careers.jobs() } catch (e: Exception) { }
    }
    val unread by pk.lrc.ems.data.Inbox.unread.collectAsState()

    val hour = LocalTime.now().hour
    val greeting = when { hour < 12 -> "Good morning"; hour < 17 -> "Good afternoon"; else -> "Good evening" }
    val today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH))

    // ---------- quick actions by permission ----------
    val actions = buildList {
        add(Action(Icons.Rounded.Search, "Vehicle Search", Ems.Blue, Ems.BlueSoft) { app.open(Screen.VehicleSearch) })
        add(Action(Icons.Rounded.CalendarMonth, "Leave Search", Ems.Violet, Ems.VioletSoft) { app.open(Screen.LeaveSearch) })
        add(Action(Icons.Rounded.EditCalendar, "Leave Form", Ems.Green, Ems.GreenSoft, locked = user == null) { app.open(Screen.LeaveForm) })
        add(Action(Icons.Rounded.Work, "Careers", Ems.Amber, Ems.AmberSoft) { app.open(Screen.Careers) })
        if (user != null) {
            if (app.can("vehicles_view")) add(Action(Icons.Rounded.DirectionsCar, "All Vehicles", Ems.Ink2, Color(0xFFE7EBF5)) { app.open(Screen.Vehicles("all")) })
            if (app.can("vehicles_add")) add(Action(Icons.Rounded.AddCircle, "Add Vehicle", Ems.Green, Ems.GreenSoft) { app.open(Screen.VehicleEdit(null)) })
            if (app.can("vehicles_edit") && app.can("vehicles_view")) add(Action(Icons.Rounded.FactCheck, "Approvals", Ems.Amber, Ems.AmberSoft) { app.open(Screen.Vehicles("pending")) })
            if (app.can("vehicle_pass")) {
                add(Action(Icons.Rounded.Badge, "Vehicle Passes", Ems.Blue, Ems.BlueSoft) { app.open(Screen.Passes) })
                add(Action(Icons.Rounded.QrCode2, "New Pass", Ems.Violet, Ems.VioletSoft) { app.open(Screen.PassEdit(null)) })
            }
            if (app.can("vehicle_pass_monitor")) add(Action(Icons.Rounded.QrCodeScanner, "Scan Monitor", Ems.Red, Ems.RedSoft) { app.open(Screen.Scans) })
            if (app.can("employees")) {
                add(Action(Icons.Rounded.Groups, "Employees", Ems.Ink2, Color(0xFFE7EBF5)) { app.open(Screen.Employees) })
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

    Box(Modifier.fillMaxSize().clayPage()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
        // ---------- clay header + greeting + banners ----------
        item {
            Column(Modifier.statusBarsPadding()) {
                // floating clay top bar
                Row(
                    Modifier
                        .padding(horizontal = 14.dp)
                        .padding(top = 10.dp)
                        .fillMaxWidth()
                        .clay(Ems.Card, 30.dp, depth = 12.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(46.dp).clay(Color.White, 16.dp, depth = 6.dp).padding(4.dp)) {
                        Image(painterResource(R.drawable.lrc_logo), null, Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("LRC EMS", color = Ems.Ink, style = MaterialTheme.typography.titleLarge)
                        Text("LINK ROAD COMPANY", color = Ems.Muted, fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
                    }
                    // notifications bell with unread badge (like Facebook)
                    NotificationBell(unread) { app.open(Screen.Notifications) }
                    Spacer(Modifier.width(8.dp))
                    // light / dark mode switch (refresh is automatic now)
                    val dark = ThemeMode.dark
                    val spin by animateFloatAsState(if (dark) 360f else 0f, tween(500), label = "spin")
                    Box(Modifier.graphicsLayer { rotationZ = spin }) {
                        ClayIconButton(
                            if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            if (dark) "Light mode" else "Dark mode",
                            { ThemeMode.dark = !ThemeMode.dark },
                            tint = if (dark) Ems.Yellow else Ems.Violet,
                            size = 42.dp,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    if (user != null) {
                        Box(Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { app.open(Screen.Profile) }) {
                            Avatar(user.initials, size = 42.dp, fontSize = 15)
                        }
                    }
                }

                // greeting
                Column(Modifier.padding(horizontal = 22.dp).padding(top = 22.dp, bottom = 4.dp)) {
                    Text(today.uppercase(), color = Ems.Muted, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    if (user != null) {
                        Text("$greeting, ${user.firstName}", color = Ems.Ink, style = MaterialTheme.typography.headlineLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(8.dp))
                        Pill(if (user.superAdmin) "Super Admin · Full access" else "${user.role} · ${user.permissions.size} sections", Ems.Violet, Ems.VioletSoft)
                    } else {
                        Text("Assalam-o-Alaikum!", color = Ems.Ink, style = MaterialTheme.typography.headlineLarge)
                        Text("Check vehicle status and employee leaves.", color = Ems.Muted, fontSize = 14.sp)
                    }
                }

                // smooth clay banner carousel
                BannerSlider(placement = "home", refreshKey = refreshKey, modifier = Modifier.padding(top = 6.dp))
            }
        }

        // ---------- quick actions ----------
        item {
            Column(Modifier.padding(horizontal = 16.dp).padding(top = 22.dp)) {
                SectionTitle(if (user == null) "Quick actions" else "Your sections") {
                    if (user != null) Text("${actions.size}", color = Ems.Muted, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
                // the two main actions as big lit hero tiles
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                    actions.take(2).forEachIndexed { i, a -> HeroAction(a, if (i == 0) Ems.HeroBrush else Ems.NightBrush, Modifier.weight(1f)) }
                }
                actions.drop(2).chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                        row.forEach { a -> ActionTile(a, Modifier.weight(1f)) }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // ---------- we're hiring (careers portal) ----------
        // only jobs that are still open (not closed, last date not passed)
        val openJobs = jobs?.jobs.orEmpty().filter { it.open && (it.daysLeft == null || it.daysLeft >= 0) }
        if (openJobs.isNotEmpty()) {
            item {
                HiringStrip(openJobs, openJobs.sumOf { it.positions }, Modifier.padding(horizontal = 16.dp).padding(top = 8.dp), onJob = { app.open(Screen.JobView(it)) }) { app.open(Screen.Careers) }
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
                        h.activeEmployees?.let { StatChip(Icons.Rounded.Groups, "Active staff", it, Ems.Ink2, Color(0xFFE7EBF5)) { app.open(Screen.Employees) } }
                    }
                }
            }
        }

        // ---------- latest leaves (live) ----------
        item {
            Column {
                LatestLeaves(leaves.take(5), leavesTime, Modifier.padding(horizontal = 16.dp).padding(top = 22.dp), onOpenLeave = { app.open(Screen.LeaveOf(it)) }) { app.open(Screen.LeaveSearch) }
            }
        }

        // ---------- staff login / signed in ----------
        item {
            if (user != null) SignedInCard(user.fullname, user.username, Modifier.padding(horizontal = 16.dp).padding(top = 22.dp)) { app.logout() }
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
}

/** Big glowing pill FAB floating at the bottom centre, with a breathing halo. */
@Composable
private fun SpatialFab(text: String, icon: ImageVector, hint: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "halo")
    val halo by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Restart), label = "h")
    val interaction = remember { MutableInteractionSource() }
    Box(modifier.navigationBarsPadding().padding(bottom = 18.dp), contentAlignment = Alignment.Center) {
        // breathing halo ring
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    val sc = 1f + 0.18f * halo
                    scaleX = sc
                    scaleY = 1f + 0.35f * halo
                    alpha = (1f - halo) * 0.55f
                }
                .clip(RoundedCornerShape(40.dp))
                .background(Ems.HeroBrush)
        )
        Row(
            Modifier
                .height(66.dp)
                .clayPress(interaction)
                .clay(Ems.Blue, 33.dp, depth = 18.dp, brush = Ems.ButtonBrush)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .padding(start = 8.dp, end = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(50.dp).clay(Color.White.copy(alpha = 0.22f), 25.dp, depth = 0.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.matchParentSize().clip(CircleShape).border(1.dp, Color(0x99FFFFFF), CircleShape))
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(text, color = Color.White, fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = (-0.2).sp)
                if (hint != null) Text(hint, color = Color(0xDDFFFFFF), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Large lit action tile (gradient glass) for the primary actions. */
@Composable
private fun HeroAction(a: Action, brush: Brush, modifier: Modifier = Modifier) {
    ClayBox(modifier = modifier.height(132.dp), radius = 28.dp, depth = 16.dp, brush = brush, onClick = a.onClick) {
        GlassOrb(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp).size(34.dp))
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(46.dp).clay(Color.White.copy(alpha = 0.22f), 16.dp, depth = 0.dp).border(1.dp, Color(0x80FFFFFF), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                Icon(a.icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(a.label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp, lineHeight = 19.sp, modifier = Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun ActionTile(a: Action, modifier: Modifier = Modifier) {
    EmsCard(modifier = modifier, padding = PaddingValues(vertical = 14.dp, horizontal = 8.dp), onClick = a.onClick) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val accent = pk.lrc.ems.ui.theme.MaxiAccents[kotlin.math.abs(a.label.hashCode()) % pk.lrc.ems.ui.theme.MaxiAccents.size]
            Box(Modifier.size(50.dp).clay(accent, 18.dp, depth = 10.dp, brush = pk.lrc.ems.ui.theme.accentBrush(accent), shadowColor = accent), contentAlignment = Alignment.Center) {
                Icon(a.icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            if (a.locked) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(22.dp).clay(Ems.Navy2, 11.dp, depth = 3.dp),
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
private fun LatestLeaves(leaves: List<RecentLeave>, time: String, modifier: Modifier = Modifier, onOpenLeave: (String) -> Unit = {}, onOpen: () -> Unit) {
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
                        Modifier.clay(Ems.RedSoft, 50.dp, depth = 3.dp).padding(horizontal = 9.dp, vertical = 4.dp),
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
            val bg by animateColorAsState(if (i == highlight) (if (pk.lrc.ems.ui.theme.ThemeMode.dark) Color(0xFF2A2F6A) else Color(0xFFF1EEFF)) else Ems.Card, tween(600), label = "row")
            Row(
                Modifier.padding(horizontal = 10.dp, vertical = 4.dp).fillMaxWidth().clay(bg, 22.dp, depth = if (i == highlight) 6.dp else 0.dp)
                    .clickable { onOpenLeave(l.name) }
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val clock = pk.lrc.ems.ui.components.leaveClock(l.from, l.to)
                pk.lrc.ems.ui.components.EmployeePhoto(
                    l.name, l.photo, size = 46.dp,
                    onLeave = clock.phase == pk.lrc.ems.ui.components.LeavePhase.Active || (clock.phase == pk.lrc.ems.ui.components.LeavePhase.Unknown && l.state == "on_leave"),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(l.name, fontWeight = FontWeight.Bold, color = Ems.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${l.reason.ifBlank { "Leave" }} · ${l.from}${if (l.to.isNotBlank() && l.to != l.from) " → ${l.to}" else ""}",
                        color = Ems.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                pk.lrc.ems.ui.components.LeaveCountdownPill(l.from, l.to, l.state, l.days)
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
            .clay(Ems.Blue, 32.dp, depth = 16.dp, brush = Ems.NightBrush)
    ) {
        ClayBubbles()
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(50.dp).clay(Color(0x33FFFFFF), 18.dp, depth = 0.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AdminPanelSettings, null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Staff Login", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                    Text("For LRC staff with a portal account", color = Color(0xFFE2E8FF), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Login to apply leave and manage vehicles, approvals, passes, employees and more - you see only the sections your account is allowed.",
                color = Color(0xFFEEF1FF), fontSize = 13.sp, lineHeight = 19.sp,
            )
            Spacer(Modifier.height(16.dp))
            GradientButton("Staff Login", onClick = onLogin, icon = Icons.AutoMirrored.Rounded.Login, modifier = Modifier.fillMaxWidth(), brush = Brush.verticalGradient(listOf(Color(0xFFFFC09A), Color(0xFFFF8FB1))), color = Ems.Pink)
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


/* ---------------- notifications bell ---------------- */

/** Bell button with a red unread counter, like Facebook. The bell wiggles when something new arrives. */
@Composable
internal fun NotificationBell(unread: Int, size: androidx.compose.ui.unit.Dp = 42.dp, onClick: () -> Unit) {
    var lastSeen by remember { mutableIntStateOf(unread) }
    val wiggle = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(unread) {
        if (unread > lastSeen) {
            repeat(3) {
                wiggle.animateTo(18f, tween(70))
                wiggle.animateTo(-18f, tween(110))
            }
            wiggle.animateTo(0f, tween(80))
        }
        lastSeen = unread
    }
    Box {
        Box(Modifier.graphicsLayer { rotationZ = wiggle.value }) {
            ClayIconButton(Icons.Rounded.Notifications, "Notifications", onClick, tint = Ems.Blue, size = size)
        }
        if (unread > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 0.dp)
                    .size(if (unread > 9) 22.dp else 19.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE41E3F)),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (unread > 99) "99+" else unread.toString(), color = Color.White, fontSize = if (unread > 9) 9.sp else 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
    }
}

/* ---------------- we're hiring ---------------- */

@Composable
private fun HiringStrip(jobs: List<Job>, seats: Int, modifier: Modifier = Modifier, onJob: (Int) -> Unit, onAll: () -> Unit) {
    Column(modifier.fillMaxWidth().clay(Ems.Amber, 28.dp, depth = 14.dp, brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFFF7A1A), Color(0xFFFF3D8B), Color(0xFF8B3DFF))))) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clay(Color(0x33FFFFFF), 14.dp, depth = 0.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Work, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("We're hiring!", color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp)
                Text(
                    "${jobs.size} open job${if (jobs.size == 1) "" else "s"}${if (seats > 0) " · $seats vacanc${if (seats == 1) "y" else "ies"}" else ""}",
                    color = Color(0xEEFFFFFF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            Text("See all", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAll).padding(8.dp))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            jobs.take(8).forEach { j ->
                Column(
                    Modifier.width(170.dp).clip(RoundedCornerShape(18.dp)).background(Color(0x2EFFFFFF)).border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(18.dp))
                        .clickable { onJob(j.id) }.padding(12.dp),
                ) {
                    Text(j.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    if (j.location.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, null, tint = Color(0xDDFFFFFF), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(j.location, color = Color(0xDDFFFFFF), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        when (val d = j.daysLeft) { null -> j.jobType; 0 -> "Last day today"; 1 -> "1 day left to apply"; else -> "$d days left to apply" },
                        color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                }
            }
        }
    }
}
