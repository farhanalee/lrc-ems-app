package pk.lrc.ems.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.SessionStore
import pk.lrc.ems.data.User
import pk.lrc.ems.ui.screens.BannerEditScreen
import pk.lrc.ems.ui.screens.BannersScreen
import pk.lrc.ems.ui.screens.EmployeeAddScreen
import pk.lrc.ems.ui.screens.EmployeeViewScreen
import pk.lrc.ems.ui.screens.EmployeesScreen
import pk.lrc.ems.ui.screens.HomeScreen
import pk.lrc.ems.ui.screens.LeaveFormScreen
import pk.lrc.ems.ui.screens.LeaveSearchScreen
import pk.lrc.ems.ui.screens.LoginScreen
import pk.lrc.ems.ui.screens.PassEditScreen
import pk.lrc.ems.ui.screens.PassViewScreen
import pk.lrc.ems.ui.screens.PassesScreen
import pk.lrc.ems.ui.screens.ProfileScreen
import pk.lrc.ems.ui.screens.ScansScreen
import pk.lrc.ems.ui.screens.UserEditScreen
import pk.lrc.ems.ui.screens.UsersScreen
import pk.lrc.ems.ui.screens.VehicleEditScreen
import pk.lrc.ems.ui.screens.VehicleSearchScreen
import pk.lrc.ems.ui.screens.VehiclesScreen
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.components.SpatialBottomBar
import pk.lrc.ems.ui.components.isTabScreen

/**
 * Root of the app.
 * - Opens on the public Home screen (banners, vehicle search, leave search, latest leaves, Staff Login).
 * - After Staff Login the same Home shows every section the user has permission for.
 */
@Composable
fun EmsApp() {
    val context = LocalContext.current
    val store = remember { SessionStore(context.applicationContext) }
    var user by remember {
        val saved = store.load()
        Api.token = saved?.first
        mutableStateOf<User?>(saved?.second)
    }
    val nav = remember { Navigator() }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val holder = rememberSaveableStateHolder()
    nav.onRemoved = { screen -> holder.removeState(screen.key) }

    fun signOut(message: String?) {
        Api.token = null
        store.clear()
        user = null
        nav.home()
        message?.let { scope.launch { snackbar.showSnackbar(it) } }
    }

    DisposableEffect(Unit) {
        Api.onUnauthorized = { signOut("Your session has ended. Please login again.") }
        onDispose { Api.onUnauthorized = null }
    }

    val state = AppState(
        nav = nav,
        user = user,
        showMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
        logout = {
            scope.launch {
                Api.logout()
                signOut("You have been logged out.")
            }
        },
    )

    BackHandler(enabled = nav.stack.size > 1) { nav.back() }

    CompositionLocalProvider(LocalApp provides state) {
        Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = nav.current,
                transitionSpec = {
                    (slideInHorizontally { it / 6 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 8 } + fadeOut())
                },
                contentKey = { it.key },
                label = "nav",
            ) { screen ->
                holder.SaveableStateProvider(screen.key) {
                    when (screen) {
                        Screen.Home -> HomeScreen()
                        Screen.Login -> LoginScreen(
                            lastUsername = store.lastUsername,
                            onLoggedIn = { token, u ->
                                Api.token = token
                                store.save(token, u)
                                store.lastUsername = u.username
                                user = u
                                nav.onLoggedIn()
                                scope.launch { snackbar.showSnackbar("Welcome, ${u.firstName}") }
                            },
                        )
                        Screen.VehicleSearch -> VehicleSearchScreen()
                        Screen.LeaveSearch -> LeaveSearchScreen()
                        Screen.LeaveForm -> LeaveFormScreen()
                        Screen.Profile -> ProfileScreen()
                        is Screen.Vehicles -> VehiclesScreen(screen.status)
                        is Screen.VehicleEdit -> VehicleEditScreen(screen.id)
                        Screen.Passes -> PassesScreen()
                        is Screen.PassView -> PassViewScreen(screen.id)
                        is Screen.PassEdit -> PassEditScreen(screen.id)
                        Screen.Scans -> ScansScreen()
                        Screen.Employees -> EmployeesScreen()
                        is Screen.EmployeeView -> EmployeeViewScreen(screen.id)
                        Screen.EmployeeAdd -> EmployeeAddScreen()
                        Screen.Users -> UsersScreen()
                        is Screen.UserEdit -> UserEditScreen(screen.id)
                        Screen.Banners -> BannersScreen()
                        is Screen.BannerEdit -> BannerEditScreen(screen.id)
                    }
                }
            }
            // 5-slot bottom menu with centre FAB (Login / Quick create)
            if (isTabScreen(nav.current)) SpatialBottomBar()
            SnackbarHost(
                snackbar,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).padding(bottom = if (isTabScreen(nav.current)) 96.dp else 0.dp),
            ) { data ->
                Snackbar(containerColor = Ems.Navy2, contentColor = Color.White, shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)) {
                    Text(data.visuals.message)
                }
            }
        }
    }
}
