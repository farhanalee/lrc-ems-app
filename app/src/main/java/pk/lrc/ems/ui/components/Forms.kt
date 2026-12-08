package pk.lrc.ems.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.theme.ClayBox
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.theme.clay
import pk.lrc.ems.ui.theme.clayInset
import pk.lrc.ems.ui.theme.clayPress
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/* ---------------- screen frame ---------------- */

/** Floating clay header slab with a clay back button, used by every inner screen. */
@Composable
fun TopBar(title: String, subtitle: String = "", actions: @Composable RowScope.() -> Unit = {}) {
    val app = app()
    Box(
        Modifier
            .statusBarsPadding()
            .padding(horizontal = 12.dp)
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clay(Ems.Blue, 30.dp, depth = 14.dp, brush = Ems.HeroBrush)
    ) {
        ClayBubbles()
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ClayIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", { app.nav.back() }, tint = Ems.Blue, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) Text(subtitle, color = Color(0xFFE2E8FF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            actions()
        }
    }
}

/** Spatial scene: airy gradient, glowing light orbs and a faint perspective floor grid. */
fun Modifier.clayPage(): Modifier = this
    .background(Ems.BgBrush)
    .drawBehind {
        val w = size.width
        val h = size.height
        fun orb(c: Color, cx: Float, cy: Float, r: Float) =
            drawCircle(Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), center = androidx.compose.ui.geometry.Offset(cx, cy), radius = r), r, androidx.compose.ui.geometry.Offset(cx, cy))
        val night = pk.lrc.ems.ui.theme.ThemeMode.dark
        orb(Color(0x598B3DFF), w * 0.95f, h * 0.06f, w * 0.75f)
        orb(Color(0x4D00B8D9), -w * 0.1f, h * 0.42f, w * 0.7f)
        orb(Color(0x47FF3D8B), w * 1.0f, h * 0.78f, w * 0.7f)
        orb(Color(0x384F5BFF), w * 0.25f, h * 1.02f, w * 0.65f)
        // perspective floor grid (bottom 30%) gives a sense of depth
        val horizon = h * 0.70f
        val vp = androidx.compose.ui.geometry.Offset(w / 2f, horizon)
        val line = if (night) Color(0x12B7BCFF) else Color(0x0F262B6B)
        val sw = 1.dp.toPx()
        for (i in -8..8) {
            drawLine(line, vp, androidx.compose.ui.geometry.Offset(w / 2f + i * w * 0.22f, h), strokeWidth = sw)
        }
        var k = 1f
        while (true) {
            val y = horizon + (h - horizon) * (k * k) / 64f
            if (y > h) break
            drawLine(line, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(w, y), strokeWidth = sw)
            k += 1f
        }
    }

/** Scrollable form page: top bar + clay cards + floating clay bottom button. */
@Composable
fun FormPage(
    title: String,
    subtitle: String = "",
    bottom: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().clayPage().imePadding()) {
        TopBar(title, subtitle)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            content = content,
        )
        if (bottom != null) {
            Box(
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .fillMaxWidth()
                    .clay(Ems.Card, 30.dp, depth = 14.dp)
                    .padding(12.dp)
            ) { bottom() }
        }
    }
}

@Composable
fun NoAccess(title: String) {
    Column(Modifier.fillMaxSize().clayPage()) {
        TopBar(title)
        EmptyState(Icons.Rounded.Lock, "No access", "Your account does not have permission for this section. Ask the administrator on the EMS portal.")
    }
}

/* ---------------- form controls ---------------- */

/** Clay toggle: an inset track with a puffy clay knob. */
@Composable
fun ClayToggle(checked: Boolean, color: Color, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val offset by animateDpAsState(if (checked) 24.dp else 0.dp, spring(dampingRatio = 0.55f, stiffness = 500f), label = "knob")
    val track by animateColorAsState(if (checked) color else if (pk.lrc.ems.ui.theme.ThemeMode.dark) Color(0xFF2A3070) else Color(0xFFDCDFF5), label = "track")
    Box(
        Modifier
            .size(width = 58.dp, height = 34.dp)
            .clayInset(track, 17.dp, depth = 5.dp)
            .clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null) { onChange(!checked) }
            .padding(4.dp)
    ) {
        Box(Modifier.offset(x = offset).size(26.dp).clay(Color.White, 13.dp, depth = 5.dp))
    }
}

@Composable
fun SwitchRow(title: String, subtitle: String, checked: Boolean, enabled: Boolean = true, color: Color = Ems.Green, onChange: (Boolean) -> Unit) {
    val bg by animateColorAsState(if (checked) lighten(color) else Ems.Card, label = "row")
    ClayBox(Modifier.fillMaxWidth(), color = bg, radius = 22.dp, depth = 8.dp, onClick = if (enabled) ({ onChange(!checked) }) else null) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = Ems.Ink)
                if (subtitle.isNotBlank()) Text(subtitle, color = Ems.Muted, fontSize = 12.sp)
            }
            ClayToggle(checked, color, enabled, onChange)
        }
    }
}

private fun lighten(c: Color): Color = Color(
    red = c.red + (1f - c.red) * 0.86f,
    green = c.green + (1f - c.green) * 0.86f,
    blue = c.blue + (1f - c.blue) * 0.86f,
)

/** Read-only clay field that opens something on tap. */
@Composable
fun TapField(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier, trailing: ImageVector? = null, onClick: () -> Unit) {
    val trailingSlot: (@Composable () -> Unit)? = if (trailing != null) {
        { Icon(trailing, null) }
    } else null
    Box(modifier) {
        EmsTextField(value = value, onValueChange = {}, label = label, leading = icon, enabled = false, trailing = trailingSlot)
        Box(Modifier.matchParentSize().clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick))
    }
}

@Composable
fun DropdownField(label: String, value: String, options: List<String>, icon: ImageVector, modifier: Modifier = Modifier, display: (String) -> String = { it }, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        TapField(label, if (value.isBlank()) "" else display(value), icon, Modifier.fillMaxWidth(), trailing = Icons.Rounded.ArrowDropDown) { open = true }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(22.dp),
            containerColor = Ems.Card,
        ) {
            options.forEach { o ->
                DropdownMenuItem(text = { Text(display(o), fontWeight = if (o == value) FontWeight.Bold else FontWeight.Normal) }, onClick = { onSelect(o); open = false })
            }
        }
    }
}

private val prettyFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

/** Date field; value is "yyyy-MM-dd" or "". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, value: String, modifier: Modifier = Modifier, icon: ImageVector = Icons.Rounded.CalendarMonth, clearable: Boolean = false, onChange: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val date = try { if (value.isBlank()) null else LocalDate.parse(value) } catch (e: Exception) { null }
    TapField(label, date?.format(prettyFmt) ?: "", icon, modifier) { open = true }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            shape = RoundedCornerShape(32.dp),
            colors = DatePickerDefaults.colors(containerColor = Ems.Card),
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                    open = false
                }) { Text("OK", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                Row {
                    if (clearable) TextButton(onClick = { onChange(""); open = false }) { Text("Clear") }
                    TextButton(onClick = { open = false }) { Text("Cancel") }
                }
            },
        ) {
            DatePicker(
                state = state,
                colors = DatePickerDefaults.colors(containerColor = Ems.Card, selectedDayContainerColor = Ems.Blue, todayDateBorderColor = Ems.Blue),
            )
        }
    }
}

/** Photo picker well (gallery) with preview of the picked photo or the current one. */
@Composable
fun PhotoPicker(label: String, picked: Uri?, currentUrl: String?, modifier: Modifier = Modifier, required: Boolean = false, onPick: (Uri) -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onPick(uri) }
    Column(modifier) {
        Text(label + if (required) " *" else "", fontWeight = FontWeight.Bold, color = Ems.Ink2, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clayInset(if (picked != null) Color(0xFFE3F6EE) else Color(0xFFE6E9F7), 26.dp, depth = 9.dp)
                .clickable { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            contentAlignment = Alignment.Center,
        ) {
            val model: Any? = picked ?: currentUrl
            if (model != null) {
                AsyncImage(model = model, contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().padding(8.dp).clip(RoundedCornerShape(20.dp)))
                Box(Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
                    Pill(if (picked != null) "New photo ✓" else "Tap to change", if (picked != null) Ems.Green else Ems.Blue, Color.White)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconBadge(Icons.Rounded.CameraAlt, Ems.Blue, Ems.Card, size = 56.dp, iconSize = 26.dp)
                    Spacer(Modifier.height(10.dp))
                    Text("Tap to choose photo", fontWeight = FontWeight.Bold, color = Ems.Ink2)
                    Text("JPG / PNG", color = Ems.Muted, fontSize = 11.sp)
                }
            }
        }
    }
}

/** Document picker (image or PDF). */
@Composable
fun FilePicker(label: String, picked: Uri?, hasCurrent: Boolean, modifier: Modifier = Modifier, onPick: (Uri) -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) onPick(uri) }
    ClayBox(modifier.fillMaxWidth(), color = if (picked != null) Color(0xFFE9F8F1) else Ems.Card, radius = 22.dp, depth = 8.dp, onClick = { launcher.launch("*/*") }) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                if (picked != null) Icons.Rounded.CheckCircle else Icons.Rounded.AttachFile,
                if (picked != null) Ems.Green else Ems.Blue, if (picked != null) Ems.GreenSoft else Ems.BlueSoft, size = 42.dp, iconSize = 20.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, fontWeight = FontWeight.Bold, color = Ems.Ink)
                Text(
                    when {
                        picked != null -> "New file selected"
                        hasCurrent -> "A document is already uploaded · tap to replace"
                        else -> "Image or PDF · max 5 MB"
                    },
                    color = Ems.Muted, fontSize = 12.sp,
                )
            }
        }
    }
}

/* ---------------- lists ---------------- */

/** Row of squishy clay chips. */
@Composable
fun FilterChips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        options.forEach { (key, label) ->
            val on = key == selected
            val interaction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .clayPress(interaction)
                    .clay(if (on) Ems.Blue else Ems.Card, 50.dp, depth = if (on) 8.dp else 6.dp, brush = if (on) Ems.ButtonBrush else null)
                    .clickable(interactionSource = interaction, indication = null) { onSelect(key) }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            ) {
                Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = if (on) Color.White else Ems.Ink2)
            }
        }
    }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String = "Delete", danger: Boolean = true, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.ExtraBold) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onDismiss(); onConfirm() }) { Text(confirm, color = if (danger) Ems.Red else Ems.Blue, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        containerColor = Ems.Card,
        shape = RoundedCornerShape(32.dp),
    )
}

/** Clay thumbnail with fallback icon. */
@Composable
fun Thumb(url: String?, icon: ImageVector, size: Dp = 52.dp) {
    Box(
        Modifier.size(size).clay(Ems.BlueSoft, size * 0.32f, depth = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Icon(icon, null, tint = Ems.Blue, modifier = Modifier.size(size * 0.45f))
    }
}

/** Floating clay action button (used instead of the Material FAB). */
@Composable
fun ClayFab(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .navigationBarsPadding()
            .padding(18.dp)
            .height(58.dp)
            .clayPress(interaction)
            .clay(Ems.Blue, 29.dp, depth = 16.dp, brush = Ems.ButtonBrush)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White)
        Spacer(Modifier.width(8.dp))
        Text(text, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }
}

val ListPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp)
