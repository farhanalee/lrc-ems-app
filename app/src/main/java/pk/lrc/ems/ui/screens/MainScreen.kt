package pk.lrc.ems.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.lrc.ems.data.User
import pk.lrc.ems.ui.theme.Ems

enum class Tab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Vehicles("Vehicle", Icons.Rounded.DirectionsCar),
    Leaves("Leaves", Icons.Rounded.CalendarMonth),
    Apply("Leave Form", Icons.Rounded.EditCalendar),
    Profile("Profile", Icons.Rounded.Person),
}

@Composable
fun MainScreen(
    user: User,
    onUserRefreshed: (User) -> Unit,
    onLogout: () -> Unit,
) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    val stateHolder = rememberSaveableStateHolder() // keeps each tab's search text when switching
    val tab = Tab.entries[tabIndex]

    BackHandler(enabled = tab != Tab.Home) { tabIndex = Tab.Home.ordinal }

    Scaffold(
        containerColor = Ems.Bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = t == tab,
                        onClick = { tabIndex = t.ordinal },
                        icon = { Icon(t.icon, t.label) },
                        label = { Text(t.label, fontSize = 11.sp, fontWeight = if (t == tab) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Ems.Navy2,
                            indicatorColor = Ems.Blue,
                            unselectedIconColor = Ems.Muted,
                            unselectedTextColor = Ems.Muted,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tabs",
            ) { current ->
                stateHolder.SaveableStateProvider(current.name) {
                    when (current) {
                        Tab.Home -> HomeScreen(user, onOpen = { tabIndex = it.ordinal }, onUserRefreshed = onUserRefreshed)
                        Tab.Vehicles -> VehicleSearchScreen(user)
                        Tab.Leaves -> LeaveSearchScreen()
                        Tab.Apply -> LeaveFormScreen()
                        Tab.Profile -> ProfileScreen(user, onLogout = onLogout)
                    }
                }
            }
        }
    }
}
