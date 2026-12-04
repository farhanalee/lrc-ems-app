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
import pk.lrc.ems.ui.theme.Ems

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen() {
    val app = pk.lrc.ems.ui.app()
    val user = app.user ?: return
    val onLogout = { app.logout() }
    var confirm by remember { mutableStateOf(false) }

    LazyColumn(Modifier.fillMaxSize().background(Ems.Bg), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Box(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                        .background(Ems.HeroBrush)
                ) {
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 10.dp).size(200.dp).border(34.dp, Color(0x10FFFFFF), CircleShape))
                }
                androidx.compose.material3.IconButton(
                    onClick = { app.nav.back() },
                    modifier = Modifier.statusBarsPadding().padding(8.dp),
                ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) }
                Column(
                    Modifier.statusBarsPadding().padding(top = 70.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.clip(RoundedCornerShape(30.dp)).background(Color.White).padding(5.dp)) {
                        Avatar(user.initials, size = 92.dp, fontSize = 30)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(user.fullname, style = MaterialTheme.typography.headlineSmall, color = Ems.Ink)
                    Text("@${user.username}", color = Ems.Muted)
                    Spacer(Modifier.height(8.dp))
                    if (user.superAdmin) Pill("Super Admin · Full access", Ems.Violet, Ems.VioletSoft, Icons.Rounded.Verified)
                    else Pill(user.role, Ems.Blue, Ems.BlueSoft, Icons.Rounded.Verified)
                }
            }
        }

        item {
            EmsCard(Modifier.padding(horizontal = 16.dp).padding(top = 22.dp).fillMaxWidth()) {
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
            }
        }

        item {
            Button(
                onClick = { confirm = true },
                modifier = Modifier.padding(horizontal = 16.dp).padding(top = 20.dp).fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ems.RedSoft, contentColor = Ems.Red),
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, null)
                Text("  Logout", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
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
            containerColor = Color.White,
        )
    }
}
