package pk.lrc.ems.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.theme.Ems
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/* ---------------- screen frame ---------------- */

/** Blue top bar with back button, used by every inner screen. */
@Composable
fun TopBar(title: String, subtitle: String = "", actions: @Composable RowScope.() -> Unit = {}) {
    val app = app()
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))
            .background(Ems.HeroBrush)
    ) {
        Row(
            Modifier.statusBarsPadding().padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { app.nav.back() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) Text(subtitle, color = Color(0xFFC4D6FF), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            actions()
        }
    }
}

/** Scrollable form page: top bar + card content + optional bottom button. */
@Composable
fun FormPage(
    title: String,
    subtitle: String = "",
    bottom: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Ems.Bg).imePadding()) {
        TopBar(title, subtitle)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
        if (bottom != null) {
            Box(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding().padding(16.dp)) { bottom() }
        }
    }
}

@Composable
fun NoAccess(title: String) {
    Column(Modifier.fillMaxSize().background(Ems.Bg)) {
        TopBar(title)
        EmptyState(Icons.Rounded.Lock, "No access", "Your account does not have permission for this section. Ask the administrator on the EMS portal.")
    }
}

/* ---------------- form controls ---------------- */

@Composable
fun SwitchRow(title: String, subtitle: String, checked: Boolean, enabled: Boolean = true, color: Color = Ems.Green, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (checked) color.copy(alpha = 0.08f) else Color(0xFFF6F8FC))
            .border(1.dp, if (checked) color.copy(alpha = 0.35f) else Ems.Line, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = Ems.Ink)
            if (subtitle.isNotBlank()) Text(subtitle, color = Ems.Muted, fontSize = 12.sp)
        }
        Switch(
            checked = checked, onCheckedChange = onChange, enabled = enabled,
            colors = SwitchDefaults.colors(checkedTrackColor = color, checkedThumbColor = Color.White),
        )
    }
}

/** Read-only field that opens something on tap. */
@Composable
fun TapField(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier, trailing: ImageVector? = null, onClick: () -> Unit) {
    val trailingSlot: (@Composable () -> Unit)? = if (trailing != null) {
        { Icon(trailing, null) }
    } else null
    Box(modifier) {
        EmsTextField(value = value, onValueChange = {}, label = label, leading = icon, enabled = false, trailing = trailingSlot)
        Box(Modifier.matchParentSize().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick))
    }
}

@Composable
fun DropdownField(label: String, value: String, options: List<String>, icon: ImageVector, modifier: Modifier = Modifier, display: (String) -> String = { it }, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        TapField(label, if (value.isBlank()) "" else display(value), icon, Modifier.fillMaxWidth(), trailing = Icons.Rounded.ArrowDropDown) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { o ->
                DropdownMenuItem(text = { Text(display(o)) }, onClick = { onSelect(o); open = false })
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
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = {
                Row {
                    if (clearable) TextButton(onClick = { onChange(""); open = false }) { Text("Clear") }
                    TextButton(onClick = { open = false }) { Text("Cancel") }
                }
            },
        ) { DatePicker(state = state) }
    }
}

/** Photo picker box (gallery / camera roll) with preview of the picked photo or the current one. */
@Composable
fun PhotoPicker(label: String, picked: Uri?, currentUrl: String?, modifier: Modifier = Modifier, required: Boolean = false, onPick: (Uri) -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onPick(uri) }
    val shape = RoundedCornerShape(16.dp)
    Column(modifier) {
        Text(label + if (required) " *" else "", fontWeight = FontWeight.Bold, color = Ems.Ink2, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(Color(0xFFF4F7FC))
                .border(BorderStroke(1.5.dp, if (picked != null) Ems.Green else Color(0xFFC6D3E8)), shape)
                .clickable { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            contentAlignment = Alignment.Center,
        ) {
            val model: Any? = picked ?: currentUrl
            if (model != null) {
                AsyncImage(model = model, contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(10.dp).clip(RoundedCornerShape(50)).background(Color(0xCC0A1630)).padding(horizontal = 10.dp, vertical = 5.dp)
                ) { Text(if (picked != null) "New photo ✓" else "Tap to change", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconBadge(Icons.Rounded.CameraAlt, Ems.Blue, Ems.BlueSoft)
                    Spacer(Modifier.height(8.dp))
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
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF6F8FC))
            .border(1.5.dp, if (picked != null) Ems.Green else Color(0xFFC6D3E8), RoundedCornerShape(14.dp))
            .clickable { launcher.launch("*/*") }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(if (picked != null) Icons.Rounded.CheckCircle else Icons.Rounded.AttachFile, if (picked != null) Ems.Green else Ems.Blue, if (picked != null) Ems.GreenSoft else Ems.BlueSoft, size = 40.dp, iconSize = 20.dp)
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

/* ---------------- lists ---------------- */

@Composable
fun FilterChips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (key, label) ->
            FilterChip(
                selected = key == selected,
                onClick = { onSelect(key) },
                label = { Text(label, fontWeight = FontWeight.Bold) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Ems.Navy2,
                    selectedLabelColor = Color.White,
                    containerColor = Color.White,
                ),
            )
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
        containerColor = Color.White,
    )
}

/** Small round thumbnail with fallback icon. */
@Composable
fun Thumb(url: String?, icon: ImageVector, size: androidx.compose.ui.unit.Dp = 52.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(14.dp)).background(Color(0xFFE9EFF8)),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Icon(icon, null, tint = Color(0xFF9AACC8), modifier = Modifier.size(size * 0.45f))
    }
}

val ListPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp)
