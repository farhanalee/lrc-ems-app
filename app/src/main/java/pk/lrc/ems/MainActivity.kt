package pk.lrc.ems

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import pk.lrc.ems.data.EventChecker
import pk.lrc.ems.data.Inbox
import pk.lrc.ems.data.EventWorker
import pk.lrc.ems.data.Notifier
import pk.lrc.ems.ui.EmsApp
import pk.lrc.ems.ui.components.LaunchRequest
import pk.lrc.ems.ui.theme.EmsTheme
import pk.lrc.ems.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {

    // Android 13+: ask once for notification permission
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        // light / dark mode: saved choice, otherwise follow the phone setting
        val prefs = getSharedPreferences("ems_ui", MODE_PRIVATE)
        ThemeMode.dark = if (prefs.contains("dark")) prefs.getBoolean("dark", false)
        else (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        applyBars(ThemeMode.dark)
        super.onCreate(savedInstanceState)

        // notifications: channels, permission, background checks (~15 min) + quick checks while open
        Notifier.createChannels(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !prefs.getBoolean("asked_notify", false)
        ) {
            prefs.edit().putBoolean("asked_notify", true).apply()
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        EventWorker.schedule(this)
        Inbox.load(applicationContext)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    EventChecker.check(applicationContext)
                    delay(20_000)
                }
            }
        }
        handleOpen(intent)

        setContent {
            LaunchedEffect(Unit) {
                snapshotFlow { ThemeMode.dark }.drop(1).collect { dark ->
                    prefs.edit().putBoolean("dark", dark).apply()
                    applyBars(dark)
                }
            }
            EmsTheme {
                EmsApp()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Inbox.foreground = true
        Inbox.load(applicationContext, force = true) // pick up items the background check added
    }

    override fun onStop() {
        Inbox.foreground = false
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOpen(intent)
    }

    /** A notification was tapped: tell the app which screen to show. */
    private fun handleOpen(intent: Intent?) {
        val open = intent?.getStringExtra(Notifier.EXTRA_OPEN) ?: return
        intent.removeExtra(Notifier.EXTRA_OPEN)
        LaunchRequest.open = open
    }

    /** Status / navigation bar icons: dark icons on the light theme, light icons on the dark theme. */
    private fun applyBars(dark: Boolean) {
        val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
        else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
