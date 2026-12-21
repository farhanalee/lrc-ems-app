package pk.lrc.roadupdates.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import pk.lrc.roadupdates.data.Api
import pk.lrc.roadupdates.data.Img
import pk.lrc.roadupdates.data.Options
import pk.lrc.roadupdates.util.Photos
import pk.lrc.roadupdates.util.toast
import java.util.Calendar
import java.util.Locale

/* ---------- Screen frame with dark top bar ---------- */
@Composable
fun ScreenFrame(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize().background(Lrc.Bg)) {
        Row(
            Modifier.fillMaxWidth().background(Lrc.heroBrush).padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Lrc.Gold2) }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Text(
                title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            actions()
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(Lrc.goldBrush))
        content()
    }
}

@Composable
fun RefreshAction(onClick: () -> Unit) {
    IconButton(onClick = onClick) { Icon(Icons.Filled.Refresh, "Refresh", tint = Lrc.Gold2) }
}

/* ---------- Dark hero banner with the 3D globe ---------- */
@Composable
fun Hero(eyebrow: String, title: String, subtitle: String? = null, globe: Boolean = true, content: @Composable ColumnScope.() -> Unit = {}) {
    Box(
        Modifier.fillMaxWidth().padding(14.dp).clip(RoundedCornerShape(24.dp)).background(Lrc.heroBrush)
            .border(1.dp, Lrc.Gold.copy(alpha = .35f), RoundedCornerShape(24.dp))
    ) {
        if (globe) Globe(130.dp, Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp))
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Lrc.Mint))
                Spacer(Modifier.width(8.dp))
                Text(eyebrow.uppercase(), color = Lrc.Gold2, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 30.sp, modifier = Modifier.padding(end = 90.dp))
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(subtitle, color = Color(0xFFE4E9CF), fontSize = 13.5.sp, lineHeight = 19.sp)
            }
            content()
        }
    }
}

/* ---------- Cards ---------- */
@Composable
fun SectionCard(title: String? = null, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, Lrc.Gold.copy(alpha = .18f))
    ) {
        Column(Modifier.padding(16.dp)) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(4.dp).height(18.dp).clip(RoundedCornerShape(4.dp)).background(Lrc.goldBrush))
                    Spacer(Modifier.width(10.dp))
                    Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Lrc.Green)
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

@Composable
fun StatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier, dark: Boolean = false) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp))
            .background(if (dark) Color.White.copy(alpha = .08f) else Color.White)
            .border(1.dp, if (dark) Color.White.copy(alpha = .14f) else accent.copy(alpha = .45f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Box(Modifier.width(26.dp).height(3.dp).clip(RoundedCornerShape(3.dp)).background(accent))
        Spacer(Modifier.height(8.dp))
        Text(value, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = if (dark) Color.White else Lrc.Green, maxLines = 1)
        Text(label.uppercase(), fontSize = 10.5.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold, color = if (dark) Color(0xFF9FC4B2) else Lrc.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
    val c = Lrc.statusColor(status)
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color(0xFF0E1A15)).border(1.dp, c.copy(alpha = .6f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(6.dp))
        Text(Options.statusLabel(status).uppercase(), color = if (c == Lrc.Muted) Color.White else c, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = .8.sp)
    }
}

@Composable
fun Pill(text: String, color: Color = Lrc.Green2, modifier: Modifier = Modifier) {
    Text(
        text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = .1f)).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun InfoRow(label: String, value: String) {
    if (value.isBlank()) return
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label.uppercase(), fontSize = 10.5.sp, color = Lrc.Muted, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
        Text(value, fontSize = 15.sp, color = Lrc.Ink, fontWeight = FontWeight.Medium)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Lrc.Line))
}

/* ---------- States ---------- */
@Composable
fun LoadingView(text: String = "Loading…") {
    Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = Lrc.Gold, strokeWidth = 3.dp)
        Spacer(Modifier.height(12.dp))
        Text(text, color = Lrc.Muted)
    }
}

@Composable
fun ErrorView(message: String, onRetry: () -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, null, tint = Lrc.Red)
            Spacer(Modifier.width(10.dp))
            Text(message, color = Lrc.Ink, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        GreenButton("Try again", onRetry, Modifier.fillMaxWidth())
    }
}

@Composable
fun EmptyView(text: String) {
    Text(
        text, color = Lrc.Muted, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp).clip(RoundedCornerShape(18.dp))
            .background(Color.White).border(1.dp, Lrc.Line, RoundedCornerShape(18.dp)).padding(28.dp)
    )
}

/* ---------- Buttons ---------- */
@Composable
fun GoldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false, icon: ImageVector? = null) {
    Button(
        onClick = onClick, enabled = enabled && !loading, modifier = modifier.height(52.dp), shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Lrc.Gold, contentColor = Lrc.Dark, disabledContainerColor = Lrc.Gold.copy(alpha = .5f), disabledContentColor = Lrc.Dark)
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = Lrc.Dark, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
    }
}

@Composable
fun GreenButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false, icon: ImageVector? = null, color: Color = Lrc.Green2) {
    Button(
        onClick = onClick, enabled = enabled && !loading, modifier = modifier.height(48.dp), shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White)
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Lrc.Green2, icon: ImageVector? = null) {
    OutlinedButton(onClick = onClick, modifier = modifier.height(44.dp), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, color.copy(alpha = .6f))) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp), tint = color)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

/* ---------- Form fields ---------- */
@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Lrc.Gold, focusedLabelColor = Lrc.Green2, cursorColor = Lrc.Green2,
    unfocusedBorderColor = Color(0xFFCFD9D4), focusedContainerColor = Color.White, unfocusedContainerColor = Color(0xFFFFFDF8)
)

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
    password: Boolean = false,
    placeholder: String? = null
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        placeholder = if (placeholder != null) ({ Text(placeholder) }) else null,
        modifier = modifier.fillMaxWidth().padding(vertical = 5.dp),
        singleLine = minLines == 1, minLines = minLines, shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        colors = fieldColors()
    )
}

/** Read-only field that opens a menu of options. */
@Composable
fun SelectField(label: String, value: String, options: List<String>, onSelect: (String) -> Unit, modifier: Modifier = Modifier, display: (String) -> String = { it }) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        OutlinedTextField(
            value = if (value.isEmpty()) "" else display(value), onValueChange = {}, readOnly = true, label = { Text(label) },
            trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, null) }, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp), singleLine = true, colors = fieldColors()
        )
        Box(Modifier.matchParentSize().clickable { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { o ->
                DropdownMenuItem(text = { Text(display(o)) }, onClick = { onSelect(o); open = false })
            }
        }
    }
}

@Composable
fun DateField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, clearable: Boolean = false) {
    val ctx = LocalContext.current
    Box(modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        OutlinedTextField(
            value = value, onValueChange = {}, readOnly = true, label = { Text(label) },
            trailingIcon = {
                if (clearable && value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Close, "Clear") }
                else Icon(Icons.Filled.DateRange, null)
            },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), singleLine = true, colors = fieldColors()
        )
        Box(Modifier.matchParentSize().padding(end = if (clearable && value.isNotEmpty()) 52.dp else 0.dp).clickable {
            val c = Calendar.getInstance()
            val parts = value.split("-")
            if (parts.size == 3) runCatching { c.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt()) }
            DatePickerDialog(ctx, { _, y, m, d -> onChange(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)) },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        })
    }
}

@Composable
fun TimeField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    Box(modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        OutlinedTextField(
            value = value.take(5), onValueChange = {}, readOnly = true, label = { Text(label) },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), singleLine = true, colors = fieldColors()
        )
        Box(Modifier.matchParentSize().clickable {
            val c = Calendar.getInstance()
            val p = value.split(":")
            val h = p.getOrNull(0)?.toIntOrNull() ?: c.get(Calendar.HOUR_OF_DAY)
            val m = p.getOrNull(1)?.toIntOrNull() ?: c.get(Calendar.MINUTE)
            TimePickerDialog(ctx, { _, hh, mm -> onChange(String.format(Locale.US, "%02d:%02d", hh, mm)) }, h, m, false).show()
        })
    }
}

/** Multi-select chips (e.g. vehicles involved) */
@Composable
fun ChipSelector(options: List<String>, selected: Set<String>, onToggle: (String) -> Unit) {
    val rows = options.chunked(2)
    Column {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { o ->
                    val on = o in selected
                    Text(
                        (if (on) "✓  " else "") + o, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        color = if (on) Lrc.Dark else Lrc.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (on) Lrc.Gold2 else Color(0xFFFBF8F0))
                            .border(1.dp, if (on) Lrc.Gold else Lrc.Line, RoundedCornerShape(12.dp))
                            .clickable { onToggle(o) }.padding(horizontal = 12.dp, vertical = 11.dp)
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun StarPicker(value: Int, onChange: (Int) -> Unit) {
    Row {
        for (i in 1..5) {
            Text(
                "★", fontSize = 34.sp, color = if (i <= value) Lrc.Gold else Color(0xFFD5DED9),
                modifier = Modifier.clickable { onChange(i) }.padding(horizontal = 3.dp)
            )
        }
    }
}

@Composable
fun Stars(value: Int) {
    Text("★".repeat(value.coerceIn(0, 5)) + "☆".repeat(5 - value.coerceIn(0, 5)), color = Lrc.Gold, fontSize = 16.sp, letterSpacing = 2.sp)
}

/* ---------- Photos: existing (server) + new (camera / gallery) ---------- */
class NewPhoto(val uri: Uri, val bytes: ByteArray)

@Composable
fun PhotoPicker(
    newPhotos: List<NewPhoto>,
    onAdd: (List<NewPhoto>) -> Unit,
    onRemoveNew: (NewPhoto) -> Unit,
    existing: List<Img> = emptyList(),
    removed: Set<Int> = emptySet(),
    onToggleExisting: (Int) -> Unit = {},
    stampRd: Boolean = false,          // write the RD on photos taken with the camera
    manualRd: String = "",             // RD selected in the form, used when GPS gives none
    onRd: (String) -> Unit = {},       // RD found by GPS while taking a photo
    onBusy: (Boolean) -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }

    var stamping by remember { mutableStateOf(false) }
    val rdCamera = rememberRdCamera(manualRd, onBusy = { stamping = it; onBusy(it) }) { photo, info ->
        onAdd(listOf(photo))
        info.gpsRd?.let(onRd)
    }

    fun addUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        busy = true
        onBusy(true)
        scope.launch {
            val list = uris.mapNotNull { u -> Photos.compress(ctx, u)?.let { NewPhoto(u, it) } }
            if (list.size < uris.size) toast(ctx, "Some photos could not be read.")
            onAdd(list)
            busy = false
            onBusy(false)
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris -> addUris(uris) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = cameraUri
        if (ok && u != null) addUris(listOf(u))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (stampRd) LineButton("RD Camera", rdCamera, Modifier.weight(1f), icon = FacilityIcons.get("camera"))
        else LineButton("Camera", {
            val u = Photos.newCameraUri(ctx)
            cameraUri = u
            camera.launch(u)
        }, Modifier.weight(1f), icon = Icons.Filled.Add)
        LineButton("Gallery", { gallery.launch("image/*") }, Modifier.weight(1f), icon = Icons.Filled.Add)
    }
    if (stampRd) Text("RD Camera writes the RD, date and GPS position on the photo. It is also saved in the gallery (LRC).", color = Lrc.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    if (stamping) Text("Getting GPS and writing the RD on the photo…", color = Lrc.Green2, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    if (busy) Text("Preparing photos…", color = Lrc.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    if (existing.isNotEmpty() || newPhotos.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            existing.forEach { img ->
                val gone = img.id in removed
                Box(Modifier.size(92.dp).clip(RoundedCornerShape(12.dp)).clickable { if (img.id > 0) onToggleExisting(img.id) }) {
                    AsyncImage(Api.imageUrl(img.path), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = if (gone) .3f else 1f)
                    Text(
                        if (gone) "Undo" else "Remove", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(if (gone) Lrc.Green2 else Lrc.Red.copy(alpha = .85f)).padding(3.dp)
                    )
                }
            }
            newPhotos.forEach { p ->
                Box(Modifier.size(92.dp).clip(RoundedCornerShape(12.dp))) {
                    AsyncImage(p.uri, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(4.dp).size(26.dp).clip(CircleShape).background(Color.Black.copy(alpha = .6f))
                            .clickable { onRemoveNew(p) },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.Close, "Remove", tint = Color.White, modifier = Modifier.size(16.dp)) }
                    Text("NEW", color = Lrc.Dark, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).clip(RoundedCornerShape(6.dp)).background(Lrc.Gold).padding(horizontal = 5.dp, vertical = 1.dp))
                }
            }
        }
        Text("${existing.size - removed.size + newPhotos.size} photo(s) · first photo is the cover", color = Lrc.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

/* ---------- Dialogs ---------- */
@Composable
fun ConfirmDialog(title: String, text: String, confirm: String = "Delete", onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm, color = Lrc.Red, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Lrc.Green2) } },
        containerColor = Color.White
    )
}

@Composable
fun Tag(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(text, color = fg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
    }
}
