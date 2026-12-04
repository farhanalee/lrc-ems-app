package pk.lrc.ems.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.SessionStore
import pk.lrc.ems.data.User
import pk.lrc.ems.ui.screens.LoginScreen
import pk.lrc.ems.ui.screens.MainScreen

/** Root: shows the login screen until a user is signed in, then the tabbed app. */
@Composable
fun EmsApp() {
    val context = LocalContext.current
    val store = remember { SessionStore(context.applicationContext) }
    var user by remember {
        val saved = store.load()
        Api.token = saved?.first
        mutableStateOf<User?>(saved?.second)
    }
    var expiredMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        Api.onUnauthorized = {
            Api.token = null
            store.clear()
            user = null
            expiredMessage = "Your session has ended. Please sign in again."
        }
        onDispose { Api.onUnauthorized = null }
    }

    AnimatedContent(
        targetState = user,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        contentKey = { it?.username ?: "" },
        label = "auth",
    ) { current ->
        if (current == null) {
            LoginScreen(
                lastUsername = store.lastUsername,
                notice = expiredMessage,
                onLoggedIn = { token, u ->
                    Api.token = token
                    store.save(token, u)
                    store.lastUsername = u.username
                    expiredMessage = null
                    user = u
                },
            )
        } else {
            MainScreen(
                user = current,
                onUserRefreshed = { fresh ->
                    store.updateUser(fresh)
                    user = fresh
                },
                onLogout = {
                    scope.launch {
                        Api.logout()
                        Api.token = null
                        store.clear()
                        user = null
                    }
                },
            )
        }
    }
}
