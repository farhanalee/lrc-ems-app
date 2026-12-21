package pk.lrc.ems.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateListOf
import pk.lrc.ems.data.User

/** Every screen of the app. `needsLogin` screens send the user to Login first. */
sealed class Screen(val key: String, val needsLogin: Boolean = true) {
    data object Home : Screen("home", needsLogin = false)
    data object Login : Screen("login", needsLogin = false)
    data object VehicleSearch : Screen("vsearch", needsLogin = false)
    data object LeaveSearch : Screen("lsearch", needsLogin = false)
    data object LeaveForm : Screen("lform")
    data object Profile : Screen("profile")

    /** Leave history of one employee (opened from Home's leave cards). */
    data class LeaveOf(val name: String) : Screen("lof_${name.lowercase()}", needsLogin = false)
    /** Job openings from careers.lrcpk.com - open for everyone. */
    data object Careers : Screen("careers", needsLogin = false)
    data class JobView(val id: Int) : Screen("job_$id", needsLogin = false)
    /** Facebook-style list of everything the app notified about. */
    data object Notifications : Screen("notifications", needsLogin = false)

    data class Vehicles(val status: String = "all") : Screen("vehicles_$status")
    data class VehicleEdit(val id: Int?) : Screen("vedit_${id ?: "new"}")
    data object Passes : Screen("passes")
    data class PassView(val id: Int) : Screen("pview_$id")
    data class PassEdit(val id: Int?) : Screen("pedit_${id ?: "new"}")
    data object Scans : Screen("scans")
    data object Employees : Screen("employees")
    data class EmployeeView(val id: Int) : Screen("eview_$id")
    data object EmployeeAdd : Screen("eadd")
    data object Users : Screen("users")
    data class UserEdit(val id: Int?) : Screen("uedit_${id ?: "new"}")
    data object Banners : Screen("banners")
    data class BannerEdit(val id: Int?) : Screen("bedit_${id ?: "new"}")
}

/** Simple back-stack navigator. */
class Navigator {
    val stack = mutableStateListOf<Screen>(Screen.Home)
    var afterLogin: Screen? = null

    /** Called when a screen leaves the stack (used to forget its typed-in form values). */
    var onRemoved: ((Screen) -> Unit)? = null

    private fun pop() {
        val removed = stack.removeAt(stack.lastIndex)
        onRemoved?.invoke(removed)
    }

    val current: Screen get() = stack.last()

    fun open(screen: Screen, user: User?) {
        if (screen.needsLogin && user == null) {
            afterLogin = screen
            push(Screen.Login)
        } else {
            push(screen)
        }
    }

    private fun push(screen: Screen) {
        if (stack.lastOrNull() == screen) return
        stack.add(screen)
    }

    fun back(): Boolean {
        if (stack.size <= 1) return false
        pop()
        return true
    }

    /** Replace the top screen (e.g. after saving a form). */
    fun replace(screen: Screen) {
        if (stack.size > 1) pop()
        stack.add(screen)
    }

    fun home() {
        while (stack.size > 1) pop()
    }

    fun onLoggedIn() {
        if (stack.lastOrNull() == Screen.Login) pop()
        afterLogin?.let { stack.add(it) }
        afterLogin = null
    }
}

class AppState(val nav: Navigator, val user: User?, val showMessage: (String) -> Unit, val logout: () -> Unit) {
    fun open(screen: Screen) = nav.open(screen, user)
    fun can(permission: String) = user?.can(permission) == true
}

val LocalApp = compositionLocalOf<AppState> { error("AppState not provided") }

/** Goes up by one each time the user swipes down to refresh; screens add it to their load keys. */
val LocalRefresh = compositionLocalOf { 0 }

/** Screens that support swipe-down refresh (lists and details, not typing forms). */
fun isRefreshable(s: Screen): Boolean = when (s) {
    Screen.Home, Screen.VehicleSearch, Screen.LeaveSearch, Screen.Profile, Screen.Passes, Screen.Scans,
    Screen.Employees, Screen.Users, Screen.Banners, Screen.Careers, Screen.Notifications -> true
    is Screen.LeaveOf, is Screen.JobView -> true
    is Screen.Vehicles, is Screen.PassView, is Screen.EmployeeView -> true
    else -> false
}

@Composable
fun app(): AppState = LocalApp.current
