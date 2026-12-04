package pk.lrc.ems.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.DefaultLeaveTypes
import pk.lrc.ems.data.Employee
import pk.lrc.ems.ui.components.BannerSlider
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.EmsTextField
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.MessageBanner
import pk.lrc.ems.ui.theme.Ems
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val niceDate = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
private fun String.toLocalDateOrNull(): LocalDate? = try { if (isBlank()) null else LocalDate.parse(this) } catch (e: Exception) { null }

private data class SavedLeave(val name: String, val from: String, val to: String, val days: Long, val type: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveFormScreen() {
    val app = pk.lrc.ems.ui.app()
    var empName by rememberSaveable { mutableStateOf("") }
    var selectedName by rememberSaveable { mutableStateOf("") }
    var designation by rememberSaveable { mutableStateOf("") }
    var department by rememberSaveable { mutableStateOf("") }
    var fromText by rememberSaveable { mutableStateOf("") }   // yyyy-MM-dd
    var toText by rememberSaveable { mutableStateOf("") }
    var leaveType by rememberSaveable { mutableStateOf("") }
    var lateComer by rememberSaveable { mutableStateOf(false) }

    var suggestions by remember { mutableStateOf<List<Employee>>(emptyList()) }
    var leaveTypes by remember { mutableStateOf(DefaultLeaveTypes) }
    var typeMenu by remember { mutableStateOf(false) }
    var pickFrom by remember { mutableStateOf(false) }
    var pickTo by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf<SavedLeave?>(null) }

    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val from = fromText.toLocalDateOrNull()
    val to = toText.toLocalDateOrNull()
    val totalDays: Long? = if (from != null && to != null && !to.isBefore(from)) ChronoUnit.DAYS.between(from, to) + 1 else null

    LaunchedEffect(Unit) {
        try { leaveTypes = Api.leaveTypes() } catch (e: Exception) { }
    }

    // employee autocomplete
    LaunchedEffect(empName) {
        val q = empName.trim()
        if (q.length < 2 || q == selectedName) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(300)
        suggestions = try { Api.employeeSuggestions(q) } catch (e: Exception) { emptyList() }
    }

    fun submit() {
        focus.clearFocus()
        error = when {
            empName.isBlank() -> "Select the employee."
            from == null || to == null -> "Select from and to dates."
            to.isBefore(from) -> "To date cannot be before from date."
            leaveType.isBlank() -> "Select the leave type."
            else -> null
        }
        if (error != null) return
        submitting = true
        scope.launch {
            try {
                Api.submitLeave(empName.trim(), designation, department, fromText, toText, leaveType, lateComer)
                saved = SavedLeave(empName.trim(), from!!.format(niceDate), to!!.format(niceDate), totalDays ?: 1, leaveType)
                empName = ""; selectedName = ""; designation = ""; department = ""
                fromText = ""; toText = ""; leaveType = ""; lateComer = false
            } catch (e: Exception) {
                error = e.message ?: "Could not save the leave."
            } finally {
                submitting = false
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize().background(Ems.Bg).imePadding(), contentPadding = PaddingValues(bottom = 28.dp)) {
        // ---------- header + banner slider ----------
        item {
            Box(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                        .background(Ems.HeroBrush)
                ) {
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 10.dp).size(200.dp).border(34.dp, Color(0x10FFFFFF), CircleShape))
                }
                Column(Modifier.statusBarsPadding().padding(horizontal = 18.dp).padding(top = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color(0x26FFFFFF)).clickable { app.nav.back() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Employee Leave Form", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                            Text("Saved to the leave register instantly", color = Color(0xFFC4D6FF), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    BannerSlider(placement = "leave")
                }
            }
        }

        // ---------- form ----------
        item {
            EmsCard(Modifier.padding(horizontal = 16.dp).padding(top = 20.dp).fillMaxWidth()) {
                Text("Leave details", style = MaterialTheme.typography.titleLarge, color = Ems.Ink)
                Text("Pick the employee, dates and leave type.", color = Ems.Muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(16.dp))

                // employee with suggestions
                EmsTextField(
                    value = empName,
                    onValueChange = {
                        empName = it
                        if (it != selectedName) { designation = ""; department = "" }
                        error = null
                    },
                    label = "Employee name",
                    leading = Icons.Rounded.Person,
                )
                if (suggestions.isNotEmpty()) {
                    Column(
                        Modifier
                            .padding(top = 6.dp)
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, Ems.Line, RoundedCornerShape(14.dp))
                            .background(Color.White)
                    ) {
                        suggestions.take(6).forEachIndexed { i, emp ->
                            if (i > 0) HorizontalDivider(color = Ems.Line)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        empName = emp.name
                                        selectedName = emp.name
                                        designation = emp.designation
                                        department = emp.department
                                        suggestions = emptyList()
                                        focus.clearFocus()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Ems.BlueSoft), contentAlignment = Alignment.Center) {
                                    Text(emp.name.take(1).uppercase(), color = Ems.Blue, fontWeight = FontWeight.ExtraBold)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(emp.name, fontWeight = FontWeight.Bold, color = Ems.Ink)
                                    Text(listOf(emp.designation, emp.department).filter { it.isNotBlank() }.joinToString(" — "), color = Ems.Muted, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EmsTextField(designation, {}, "Designation", Modifier.weight(1f), leading = Icons.Rounded.Work, enabled = false)
                    EmsTextField(department, {}, "Department", Modifier.weight(1f), leading = Icons.Rounded.Apartment, enabled = false)
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PickerField("From date", from?.format(niceDate) ?: "", Icons.Rounded.Event, Modifier.weight(1f)) { pickFrom = true }
                    PickerField("To date", to?.format(niceDate) ?: "", Icons.Rounded.EventAvailable, Modifier.weight(1f)) { pickTo = true }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ems.Bg).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Total days", color = Ems.Ink2, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(
                        totalDays?.let { "$it ${if (it == 1L) "Day" else "Days"}" } ?: "Auto calculated",
                        color = if (totalDays != null) Ems.Blue else Ems.Muted,
                        fontWeight = FontWeight.ExtraBold, fontSize = if (totalDays != null) 18.sp else 13.sp,
                    )
                }

                Spacer(Modifier.height(12.dp))
                Box {
                    PickerField("Leave type", leaveType, Icons.Rounded.Category, Modifier.fillMaxWidth(), trailing = Icons.Rounded.ArrowDropDown) { typeMenu = true }
                    DropdownMenu(expanded = typeMenu, onDismissRequest = { typeMenu = false }) {
                        leaveTypes.forEach { t ->
                            DropdownMenuItem(
                                text = { Text(if (t == "others") "Others" else t) },
                                onClick = { leaveType = t; typeMenu = false; error = null },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (lateComer) Ems.RedSoft else Ems.Bg)
                        .clickable { lateComer = !lateComer }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Mark as late comer", fontWeight = FontWeight.Bold, color = Ems.Ink)
                        Text("Shows a late comer badge on this leave", color = Ems.Muted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = lateComer,
                        onCheckedChange = { lateComer = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = Ems.Red, checkedThumbColor = Color.White),
                    )
                }

                Spacer(Modifier.height(16.dp))
                MessageBanner(error ?: "", Ems.Red, Ems.RedSoft, Icons.Rounded.ErrorOutline, visible = error != null)
                if (error != null) Spacer(Modifier.height(12.dp))
                GradientButton("Submit leave", onClick = { submit() }, loading = submitting, icon = Icons.Rounded.CheckCircle, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    // ---------- date pickers ----------
    if (pickFrom) {
        LeaveDatePicker(from, onDismiss = { pickFrom = false }) { d ->
            fromText = d.toString()
            if (to == null || to.isBefore(d)) toText = d.toString()
            error = null
        }
    }
    if (pickTo) {
        LeaveDatePicker(to ?: from, onDismiss = { pickTo = false }) { d ->
            toText = d.toString()
            error = null
        }
    }

    // ---------- success ----------
    saved?.let { s ->
        AlertDialog(
            onDismissRequest = { saved = null },
            icon = { Icon(Icons.Rounded.CheckCircle, null, tint = Ems.Green, modifier = Modifier.size(48.dp)) },
            title = { Text("Leave saved", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.name, fontWeight = FontWeight.Bold, color = Ems.Ink)
                    Text("${s.type} · ${s.days} ${if (s.days == 1L) "day" else "days"}", color = Ems.Ink2)
                    Text("${s.from}  →  ${s.to}", color = Ems.Muted)
                }
            },
            confirmButton = { TextButton(onClick = { saved = null }) { Text("Apply another") } },
            dismissButton = { TextButton(onClick = { saved = null; app.nav.back() }) { Text("Done") } },
            containerColor = Color.White,
        )
    }
}

/** Read-only field that opens a picker on tap. */
@Composable
private fun PickerField(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailing: ImageVector? = null,
    onClick: () -> Unit,
) {
    val trailingSlot: (@Composable () -> Unit)? = if (trailing != null) {
        { Icon(trailing, null) }
    } else null
    Box(modifier) {
        EmsTextField(
            value = value,
            onValueChange = {},
            label = label,
            leading = icon,
            enabled = false,
            trailing = trailingSlot,
        )
        Box(
            Modifier
                .matchParentSize()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LeaveDatePicker(initial: LocalDate?, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = (initial ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state)
    }
}
