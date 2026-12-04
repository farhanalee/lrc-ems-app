package pk.lrc.ems.ui.screens

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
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
import pk.lrc.ems.ui.components.EmsTextField
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.MessageBanner
import pk.lrc.ems.ui.theme.Ems

@Composable
fun LoginScreen(
    lastUsername: String,
    onLoggedIn: (String, User) -> Unit,
) {
    val app = pk.lrc.ems.ui.app()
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

    Box(
        Modifier
            .fillMaxSize()
            .background(Ems.NightBrush)
    ) {
        // decorative rings
        Box(Modifier.align(Alignment.TopEnd).padding(top = 40.dp).size(260.dp).border(44.dp, Color(0x0DFFFFFF), CircleShape))
        Box(Modifier.align(Alignment.TopStart).padding(top = 230.dp).size(120.dp).border(1.dp, Color(0x1FFFFFFF), CircleShape))

        BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenHeight = maxHeight
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .heightIn(min = screenHeight)
        ) {
            // ---------- brand area ----------
            Column(
                Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 26.dp)
                    .padding(top = 8.dp, bottom = 30.dp)
            ) {
                IconButton(onClick = { app.nav.back() }, modifier = Modifier.padding(bottom = 10.dp).size(40.dp).clip(CircleShape).background(Color(0x1FFFFFFF))) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painterResource(R.drawable.lrc_logo), null,
                        Modifier.size(60.dp).clip(RoundedCornerShape(18.dp)).background(Color.White).padding(5.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("EMS Portal", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                        Text("LRC (PRIVATE) LTD.", color = Color(0xFFA9C2EE), fontSize = 11.sp, letterSpacing = 1.5.sp)
                    }
                }
                Spacer(Modifier.height(34.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color(0x1AFFFFFF)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = Color(0xFFCFE0FF), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Staff Login", color = Color(0xFFCFE0FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    buildAnnotatedString {
                        append("Manage everything,\n")
                        withStyle(SpanStyle(color = Ems.Mint)) { append("as per your access.") }
                    },
                    color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 38.sp,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Login with your EMS portal account. Vehicles, passes, employees and leave form open according to your permissions.",
                    color = Color(0xFFB9CDF2), fontSize = 14.sp, lineHeight = 20.sp,
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Feature(Icons.Rounded.DirectionsCar, "Vehicle", Modifier.weight(1f))
                    Feature(Icons.Rounded.EventAvailable, "Leaves", Modifier.weight(1f))
                    Feature(Icons.Rounded.Badge, "Staff", Modifier.weight(1f))
                }
            }

            Spacer(Modifier.weight(1f))

            // ---------- form sheet ----------
            Surface(
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(Modifier.align(Alignment.CenterHorizontally).size(width = 44.dp, height = 5.dp).clip(CircleShape).background(Ems.Line))
                    Text("Welcome back", style = MaterialTheme.typography.headlineMedium, color = Ems.Ink)
                    Text("Sign in with your EMS portal account.", color = Ems.Muted, style = MaterialTheme.typography.bodyMedium)

                    MessageBanner(error ?: "", Ems.Red, Ems.RedSoft, Icons.Rounded.ErrorOutline, visible = error != null)

                    EmsTextField(
                        value = username,
                        onValueChange = { username = it; error = null },
                        label = "Username",
                        leading = Icons.Rounded.Person,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                    )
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
                    Spacer(Modifier.height(4.dp))
                    GradientButton(
                        text = "Sign in",
                        onClick = { submit() },
                        loading = loading,
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, null, tint = Ems.Muted, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Access is given by the administrator", color = Ems.Muted, fontSize = 12.sp)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x14FFFFFF))
            .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Icon(icon, null, tint = Color(0xFF7FB0FF), modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}
