package pk.lrc.ems.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pk.lrc.ems.BuildConfig
import pk.lrc.ems.data.PermissionLabels
import pk.lrc.ems.data.User
import pk.lrc.ems.ui.components.Avatar
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.InfoRow
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.clayPage
import pk.lrc.ems.ui.theme.Ems
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.rounded.SystemUpdate
import pk.lrc.ems.ui.components.UpdateCenter
import pk.lrc.ems.ui.theme.clay
import pk.lrc.ems.ui.components.ClayBubbles
import pk.lrc.ems.ui.components.ClayIconButton
import pk.lrc.ems.ui.components.ClayButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen() {
    val app = pk.lrc.ems.ui.app()
    val user = app.user ?: return
    val onLogout = { app.logout() }
    var confirm by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().clayPage(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            Box(
                Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp)
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .clay(Ems.Blue, 36.dp, depth = 16.dp, brush = Ems.HeroBrush)
            ) {
                ClayBubbles()
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth()) {
                        ClayIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", { app.nav.back() }, tint = Ems.Blue, size = 42.dp)
                    }
                    Box(Modifier.clay(Color.White, 34.dp, depth = 12.dp).padding(6.dp)) {
                        Avatar(user.initials, size = 92.dp, fontSize = 30)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(user.fullname, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text("@${user.username}", color = Color(0xFFE2E8FF))
                    Spacer(Modifier.height(10.dp))
                    if (user.superAdmin) Pill("Super Admin · Full access", Ems.Violet, Ems.VioletSoft, Icons.Rounded.Verified)
                    else Pill(user.role, Ems.Blue, Ems.BlueSoft, Icons.Rounded.Verified)
                }
            }
        }

        item {
            EmsCard(Modifier.padding(horizontal = 16.dp).padding(top = 24.dp).fillMaxWidth()) {
                Text("Account", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
                Spacer(Modifier.height(6.dp))
                InfoRow("Username", user.username, Icons.Rounded.AlternateEmail)
                InfoRow("Email", user.email, Icons.Rounded.Mail)
                InfoRow("Role", user.role, Icons.Rounded.Lock)
            }
        }

        item {
            EmsCard(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp).fillMaxWidth()) {
                Text("Your access", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
                Text("Given by the administrator on the EMS portal", color = Ems.Muted, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                val list = if (user.superAdmin) PermissionLabels.keys.toList() else user.permissions
                if (list.isEmpty()) {
                    Text("No sections enabled yet.", color = Ems.Red, fontWeight = FontWeight.Bold)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        list.forEach { key ->
                            Pill(PermissionLabels[key] ?: key, Ems.Green, Ems.GreenSoft, Icons.Rounded.Check)
                        }
                    }
                }
            }
        }

        item {
            EmsCard(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp).fillMaxWidth()) {
                Text("App", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
                Spacer(Modifier.height(6.dp))
                InfoRow("Version", BuildConfig.VERSION_NAME, Icons.Rounded.Info)
                InfoRow("Server", BuildConfig.BASE_URL.removePrefix("https://").trimEnd('/'), Icons.Rounded.Cloud)
                Spacer(Modifier.height(10.dp))
                val upScope = rememberCoroutineScope()
                var upMsg by remember { mutableStateOf<String?>(null) }
                ClayButton(
                    if (UpdateCenter.checking) "Checking…" else "Check for update",
                    {
                        upScope.launch {
                            val found = UpdateCenter.check(manual = true)
                            upMsg = if (found) null else (UpdateCenter.error ?: "You have the latest version.")
                        }
                    },
                    Modifier.fillMaxWidth(), icon = Icons.Rounded.SystemUpdate, enabled = !UpdateCenter.checking,
                )
                upMsg?.let { Text(it, color = Ems.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
            }
        }

        item {
            ClayButton(
                "Logout", { confirm = true },
                Modifier.padding(horizontal = 16.dp).padding(top = 22.dp).fillMaxWidth(),
                icon = Icons.Rounded.PowerSettingsNew, tint = Ems.Red, color = Ems.RedSoft,
            )
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.Center) {
                Text("LRC (Private) Ltd. · Link Road Company", color = Ems.Muted, fontSize = 12.sp)
            }
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Logout?", fontWeight = FontWeight.ExtraBold) },
            text = { Text("You will need your username and password to sign in again.") },
            confirmButton = { TextButton(onClick = { confirm = false; onLogout() }) { Text("Logout", color = Ems.Red, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
            containerColor = Ems.Card,
            shape = RoundedCornerShape(32.dp),
        )
    }
}
