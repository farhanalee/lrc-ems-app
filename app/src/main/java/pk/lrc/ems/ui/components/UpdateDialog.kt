package pk.lrc.ems.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import pk.lrc.ems.BuildConfig
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.AppRelease
import pk.lrc.ems.data.Updater
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.theme.clay

/** App update state, shared by the start-up check, the Profile button and the update notification. */
object UpdateCenter {
    var release by mutableStateOf<AppRelease?>(null)
    var show by mutableStateOf(false)
    var progress by mutableStateOf<Float?>(null)
    var error by mutableStateOf<String?>(null)
    var checking by mutableStateOf(false)

    /** @return true when a newer version exists (and the dialog is shown). */
    suspend fun check(manual: Boolean): Boolean {
        if (checking) return false
        checking = true
        try {
            val r = Api.appVersion()
            if (r != null && r.versionCode > BuildConfig.VERSION_CODE) {
                release = r
                error = null
                show = true
                return true
            }
            release = null
            return false
        } catch (e: Exception) {
            if (manual) error = e.message
            return false
        } finally {
            checking = false
        }
    }
}

/** Notification tap requests ("leaves", "vehicles", "update"), set by MainActivity. */
object LaunchRequest {
    var open by mutableStateOf<String?>(null)
}

@Composable
fun UpdateDialog() {
    val r = UpdateCenter.release ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val busy = UpdateCenter.progress != null
    var needPermission by androidx.compose.runtime.remember { mutableStateOf(false) }

    fun start(ctx: Context) {
        if (!Updater.canInstall(ctx)) { needPermission = true; return }
        needPermission = false
        UpdateCenter.error = null
        UpdateCenter.progress = 0f
        scope.launch {
            try {
                val f = Updater.download(ctx, r) { p -> UpdateCenter.progress = p }
                UpdateCenter.progress = null
                Updater.install(ctx, f)
            } catch (e: Exception) {
                UpdateCenter.progress = null
                UpdateCenter.error = e.message ?: "Download failed"
            }
        }
    }

    Dialog(onDismissRequest = { if (!busy) UpdateCenter.show = false }) {
        Column(
            Modifier
                .fillMaxWidth()
                .clay(Ems.Card, 30.dp, depth = 18.dp)
                .padding(22.dp),
        ) {
            Box(
                Modifier.size(58.dp).clay(Ems.Violet, 20.dp, depth = 12.dp, brush = Ems.HeroBrush),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.SystemUpdate, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
            Spacer(Modifier.height(14.dp))
            Text("New version available", style = MaterialTheme.typography.headlineSmall, color = Ems.Ink)
            Text(
                "Version ${r.versionName}  ·  you have ${BuildConfig.VERSION_NAME}" +
                    (if (r.size > 0) "  ·  %.1f MB".format(r.size / 1_048_576f) else ""),
                color = Ems.Muted, fontSize = 13.sp,
            )
            if (r.notes.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text("What's new", color = Ems.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Text(
                    r.notes, color = Ems.Ink2, fontSize = 13.sp,
                    modifier = Modifier.heightIn(max = 140.dp).verticalScroll(rememberScrollState()).padding(top = 4.dp),
                )
            }
            UpdateCenter.progress?.let { p ->
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(
                    progress = { p },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = Ems.Violet,
                    trackColor = Ems.VioletSoft,
                )
                Text("Downloading… ${(p * 100).toInt()}%", color = Ems.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
            if (needPermission) {
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ems.AmberSoft).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Security, null, tint = Ems.Amber, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.size(10.dp))
                    Text(
                        "Allow \"Install unknown apps\" for LRC EMS once, then tap Update now again.",
                        color = Ems.Ink, fontSize = 12.sp, modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                ClayButton("Open setting", { Updater.openInstallPermission(context) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Security)
            }
            UpdateCenter.error?.let {
                Text(it, color = Ems.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
            }
            Spacer(Modifier.height(18.dp))
            GradientButton(
                if (busy) "Downloading…" else "Update now", onClick = { start(context) },
                loading = busy, icon = Icons.Rounded.SystemUpdate, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                ClayButton("Later", { UpdateCenter.show = false }, Modifier.fillMaxWidth(), enabled = !busy)
            }
        }
    }
}
