package pk.lrc.ems.ui.screens

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pk.lrc.ems.R
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.User
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.components.ClayBubbles
import pk.lrc.ems.ui.components.ClayIconButton
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.EmsTextField
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.MessageBanner
import pk.lrc.ems.ui.components.clayPage
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.theme.clay

@Composable
fun LoginScreen(
    lastUsername: String,
    onLoggedIn: (String, User) -> Unit,
) {
    val app = app()
    var username by rememberSaveable { mutableStateOf(lastUsername) }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    fun submit() {
        if (username.isBlank() || password.isEmpty()) {
            error = "Enter your username and password."
            return
        }
        focus.clearFocus()
        loading = true
        error = null
        scope.launch {
            try {
                val device = "Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}"
                val (token, user) = Api.login(username.trim(), password, device)
                onLoggedIn(token, user)
            } catch (e: Exception) {
                error = e.message ?: "Login failed"
            } finally {
                loading = false
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .clayPage()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        // ---------- clay hero ----------
        Box(Modifier.fillMaxWidth().clay(Ems.Blue, 36.dp, depth = 18.dp, brush = Ems.NightBrush)) {
            ClayBubbles()
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ClayIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", { app.nav.back() }, tint = Ems.Blue, size = 42.dp)
                    Spacer(Modifier.weight(1f))
                    Row(
                        Modifier.clay(Color(0x38FFFFFF), 50.dp, depth = 0.dp).border(1.dp, Color(0x80FFFFFF), RoundedCornerShape(50.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Staff Login", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(64.dp).clay(Color.White, 22.dp, depth = 10.dp).padding(6.dp)) {
                        Image(painterResource(R.drawable.lrc_logo), null, Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("EMS Portal", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp)
                        Text("LRC (PRIVATE) LTD.", color = Color(0xFFE2E8FF), fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    buildAnnotatedString {
                        append("Manage everything,\n")
                        withStyle(SpanStyle(color = Color(0xFFFFE08A))) { append("as per your access.") }
                    },
                    color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 34.sp,
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Feature(Icons.Rounded.DirectionsCar, "Vehicle", Color(0xFF9CF2D2), Modifier.weight(1f))
                    Feature(Icons.Rounded.EventAvailable, "Leaves", Color(0xFFFFD08A), Modifier.weight(1f))
                    Feature(Icons.Rounded.Badge, "Staff", Color(0xFFFFB0C8), Modifier.weight(1f))
                }
            }
        }

        // ---------- clay form card ----------
        EmsCard(padding = androidx.compose.foundation.layout.PaddingValues(22.dp)) {
            Text("Welcome back", style = MaterialTheme.typography.headlineMedium, color = Ems.Ink)
            Text("Sign in with your EMS portal account.", color = Ems.Muted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(16.dp))
            MessageBanner(error ?: "", Ems.Red, Ems.RedSoft, Icons.Rounded.ErrorOutline, visible = error != null)
            if (error != null) Spacer(Modifier.height(12.dp))
            EmsTextField(
                value = username,
                onValueChange = { username = it; error = null },
                label = "Username",
                leading = Icons.Rounded.Person,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(14.dp))
            EmsTextField(
                value = password,
                onValueChange = { password = it; error = null },
                label = "Password",
                leading = Icons.Rounded.Lock,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                trailing = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Show password", tint = Ems.Muted)
                    }
                },
            )
            Spacer(Modifier.height(22.dp))
            GradientButton(
                text = "Sign in",
                onClick = { submit() },
                loading = loading,
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lock, null, tint = Ems.Muted, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(6.dp))
                Text("Access is given by the administrator", color = Ems.Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, label: String, tone: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clay(Color(0x2EFFFFFF), 22.dp, depth = 0.dp).border(1.dp, Color(0x73FFFFFF), RoundedCornerShape(22.dp)).padding(14.dp),
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(tone), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color(0xFF0E1236), modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
    }
}
