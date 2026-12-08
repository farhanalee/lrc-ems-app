package pk.lrc.ems.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.lrc.ems.ui.Screen
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.theme.MaxiAccents
import pk.lrc.ems.ui.theme.accentBrush
import pk.lrc.ems.ui.theme.clay
import pk.lrc.ems.ui.theme.clayPress

private data class Tab(val screen: Screen, val icon: ImageVector, val label: String)
private data class QuickItem(val icon: ImageVector, val label: String, val color: Color, val screen: Screen)

/** Screens that show the bottom menu bar. */
fun isTabScreen(s: Screen): Boolean =
    s == Screen.Home || s == Screen.VehicleSearch || s == Screen.LeaveSearch || s == Screen.Profile

/**
 * 5-slot spatial bottom bar: Home · Vehicles · [centre FAB] · Leaves · Profile.
 * Centre FAB = Login when signed out; "+" Quick create menu (by permission) when signed in.
 */
@Composable
fun BoxScope.SpatialBottomBar() {
    val app = app()
    val user = app.user
    val current = app.nav.current
    var menuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(user?.username, current.key) { menuOpen = false }

    val left = listOf(
        Tab(Screen.Home, Icons.Rounded.Home, "Home"),
        Tab(Screen.VehicleSearch, Icons.Rounded.DirectionsCar, "Vehicles"),
    )
    val right = listOf(
        Tab(Screen.LeaveSearch, Icons.Rounded.CalendarMonth, "Leaves"),
        Tab(Screen.Profile, Icons.Rounded.Person, "Profile"),
    )
    val quick = buildList {
        add(QuickItem(Icons.Rounded.EditCalendar, "Apply Leave", MaxiAccents[5], Screen.LeaveForm))
        if (app.can("vehicles_add")) add(QuickItem(Icons.Rounded.AddCircle, "Add Vehicle", MaxiAccents[0], Screen.VehicleEdit(null)))
        if (app.can("vehicle_pass")) add(QuickItem(Icons.Rounded.QrCode2, "New Pass", MaxiAccents[1], Screen.PassEdit(null)))
        if (app.can("employees")) add(QuickItem(Icons.Rounded.PersonAdd, "Add Employee", MaxiAccents[3], Screen.EmployeeAdd))
        if (app.can("users")) add(QuickItem(Icons.Rounded.AdminPanelSettings, "Add User", MaxiAccents[2], Screen.UserEdit(null)))
        if (app.can("app_banners")) add(QuickItem(Icons.Rounded.PhotoLibrary, "New Banner", MaxiAccents[4], Screen.BannerEdit(null)))
    }

    fun go(s: Screen) {
        menuOpen = false
        if (s == current) return
        app.nav.home()
        if (s != Screen.Home) app.open(s)
    }

    // dim scrim behind the quick-create panel
    AnimatedVisibility(menuOpen, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.matchParentSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x730E1236))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { menuOpen = false }
        )
    }

    Column(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(
            visible = menuOpen && user != null,
            enter = fadeIn() + slideInVertically { it / 3 } + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + slideOutVertically { it / 3 } + scaleOut(targetScale = 0.95f),
        ) {
            QuickPanel(quick) { item -> menuOpen = false; app.open(item.screen) }
        }

        Box(Modifier.fillMaxWidth().height(100.dp)) {
            // glass bar
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(72.dp)
                    .clay(Ems.Card, 30.dp, depth = 18.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                left.forEach { t -> TabItem(t, t.screen == current, Modifier.weight(1f)) { go(t.screen) } }
                Box(Modifier.width(84.dp).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                    Text(
                        if (user == null) "Login" else if (menuOpen) "Close" else "Create",
                        color = Ems.Violet, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                right.forEach { t -> TabItem(t, t.screen == current, Modifier.weight(1f)) { go(t.screen) } }
            }
            // raised centre FAB
            CenterFab(
                signedIn = user != null,
                open = menuOpen,
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                if (user == null) app.open(Screen.Login) else menuOpen = !menuOpen
            }
        }
    }
}

@Composable
private fun CenterFab(signedIn: Boolean, open: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val rot by animateFloatAsState(if (open) 135f else 0f, spring(dampingRatio = 0.6f, stiffness = 400f), label = "rot")
    val t = rememberInfiniteTransition(label = "halo")
    val halo by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Restart), label = "h")
    val interaction = remember { MutableInteractionSource() }
    Box(modifier.size(72.dp), contentAlignment = Alignment.Center) {
        // breathing halo (draws the eye to the main action)
        if (!open) {
            Box(
                Modifier
                    .size(62.dp)
                    .graphicsLayer {
                        val s = 1f + 0.38f * halo
                        scaleX = s
                        scaleY = s
                        alpha = (1f - halo) * 0.5f
                    }
                    .clip(CircleShape)
                    .background(Ems.HeroBrush)
            )
        }
        // glass ring = the "notch" around the button
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(if (pk.lrc.ems.ui.theme.ThemeMode.dark) Color(0xF21B2052) else Color(0xD9FFFFFF))
                .border(1.2.dp, if (pk.lrc.ems.ui.theme.ThemeMode.dark) Color(0x66B7BCFF) else Color.White, CircleShape)
        )
        Box(
            Modifier
                .size(58.dp)
                .clayPress(interaction)
                .clay(Ems.Violet, 29.dp, depth = 18.dp, brush = Ems.ButtonBrush)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (signedIn) Icons.Rounded.Add else Icons.AutoMirrored.Rounded.Login,
                contentDescription = if (signedIn) "Quick create" else "Login",
                tint = Color.White,
                modifier = Modifier.size(if (signedIn) 32.dp else 26.dp).graphicsLayer { rotationZ = if (signedIn) rot else 0f },
            )
        }
    }
}

@Composable
private fun TabItem(tab: Tab, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tint by animateColorAsState(if (selected) Ems.Blue else Ems.Muted, label = "tint")
    val bg by animateColorAsState(if (selected) Ems.BlueSoft else Color.Transparent, label = "bg")
    val lift by animateFloatAsState(if (selected) 1f else 0f, spring(dampingRatio = 0.55f), label = "lift")
    Column(
        modifier
            .fillMaxHeight()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .graphicsLayer { translationY = -2.dp.toPx() * lift }
                .size(width = 50.dp, height = 30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(bg),
            contentAlignment = Alignment.Center,
        ) { Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(23.dp)) }
        Spacer(Modifier.height(3.dp))
        Text(tab.label, color = tint, fontSize = 11.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun QuickPanel(items: List<QuickItem>, onPick: (QuickItem) -> Unit) {
    Column(
        Modifier
            .padding(bottom = 12.dp)
            .fillMaxWidth()
            .clay(Ems.Card, 30.dp, depth = 18.dp)
            .padding(18.dp),
    ) {
        Text("Quick create", color = Ems.Ink, fontSize = 19.sp, fontWeight = FontWeight.Black)
        Text("Jo aap ki permission mein hai", color = Ems.Muted, fontSize = 12.sp)
        Spacer(Modifier.height(14.dp))
        items.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { q ->
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        Modifier
                            .weight(1f)
                            .clayPress(interaction)
                            .clickable(interactionSource = interaction, indication = null) { onPick(q) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(54.dp).clay(q.color, 19.dp, depth = 12.dp, brush = accentBrush(q.color), shadowColor = q.color),
                            contentAlignment = Alignment.Center,
                        ) { Icon(q.icon, null, tint = Color.White, modifier = Modifier.size(26.dp)) }
                        Spacer(Modifier.height(7.dp))
                        Text(q.label, color = Ems.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
