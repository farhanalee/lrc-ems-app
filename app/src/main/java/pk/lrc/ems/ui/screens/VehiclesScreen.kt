package pk.lrc.ems.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.Uploads
import pk.lrc.ems.data.VehicleFull
import pk.lrc.ems.data.VehicleList
import pk.lrc.ems.ui.Screen
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.components.ConfirmDialog
import pk.lrc.ems.ui.components.EmptyState
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.EmsTextField
import pk.lrc.ems.ui.components.ErrorState
import pk.lrc.ems.ui.components.FilePicker
import pk.lrc.ems.ui.components.FilterChips
import pk.lrc.ems.ui.components.FormPage
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.HeroSearchField
import pk.lrc.ems.ui.components.ListPadding
import pk.lrc.ems.ui.components.LoadingBlock
import pk.lrc.ems.ui.components.NoAccess
import pk.lrc.ems.ui.components.PhotoPicker
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.PlateChip
import pk.lrc.ems.ui.components.SwitchRow
import pk.lrc.ems.ui.components.Thumb
import pk.lrc.ems.ui.components.TopBar
import pk.lrc.ems.ui.components.statusStyle
import pk.lrc.ems.ui.theme.Ems

/* ===================== list (All entries / approvals / register) ===================== */

@Composable
fun VehiclesScreen(initialStatus: String) {
    val app = app()
    if (!app.can("vehicles_view")) { NoAccess("Vehicles"); return }
    val canEdit = app.can("vehicles_edit")
    val scope = rememberCoroutineScope()

    var status by rememberSaveable { mutableStateOf(initialStatus) }
    var query by rememberSaveable { mutableStateOf("") }
    var data by remember { mutableStateOf<VehicleList?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var deleting by remember { mutableStateOf<VehicleFull?>(null) }

    LaunchedEffect(status, query, reload) {
        if (query.isNotBlank()) delay(300)
        error = null
        try { data = Api.vehicleList(status, query.trim()) } catch (e: Exception) { error = e.message }
    }

    fun act(block: suspend () -> String) {
        scope.launch {
            try { app.showMessage(block()); reload++ } catch (e: Exception) { app.showMessage(e.message ?: "Failed") }
        }
    }

    Box(Modifier.fillMaxSize().background(Ems.Bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Vehicles", "Exempted & 50% challan register") {
                IconButton(onClick = { app.open(Screen.VehicleSearch) }) { Icon(Icons.Rounded.Search, "Search", tint = Color.White) }
            }
            Box(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp)) {
                HeroSearchField(query, { query = it }, "Filter by number, reference, driver…")
            }
            Spacer(Modifier.height(12.dp))
            val c = data?.counts ?: emptyMap()
            FilterChips(
                listOf(
                    "all" to "All ${c["all"] ?: ""}", "pending" to "Pending ${c["pending"] ?: ""}",
                    "exempted" to "Exempted ${c["exempted"] ?: ""}", "discounted" to "50% ${c["discounted"] ?: ""}",
                    "approved" to "Approved ${c["approved"] ?: ""}",
                ),
                status, { status = it },
            )
            val d = data
            when {
                error != null -> ErrorState(error ?: "") { reload++ }
                d == null -> LoadingBlock()
                d.vehicles.isEmpty() -> EmptyState(Icons.Rounded.DirectionsCar, "No vehicles here", "Nothing matches this filter.")
                else -> LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(d.vehicles, key = { it.id }) { v ->
                        VehicleRow(
                            v, canEdit,
                            onOpen = { if (canEdit) app.open(Screen.VehicleEdit(v.id)) },
                            onApprove = { act { Api.approveVehicle(v.id, !v.approved) } },
                            onDelete = { deleting = v },
                        )
                    }
                }
            }
        }
        if (app.can("vehicles_add")) {
            ExtendedFloatingActionButton(
                onClick = { app.open(Screen.VehicleEdit(null)) },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Add vehicle", fontWeight = FontWeight.Bold) },
                containerColor = Ems.Blue, contentColor = Color.White,
                modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(18.dp),
            )
        }
    }
    deleting?.let { v ->
        ConfirmDialog("Delete ${v.vehicleNo}?", "This vehicle will be removed from the exempted / discounted list.", onConfirm = { act { Api.deleteVehicle(v.id) } }, onDismiss = { deleting = null })
    }
}

@Composable
private fun VehicleRow(v: VehicleFull, canEdit: Boolean, onOpen: () -> Unit, onApprove: () -> Unit, onDelete: () -> Unit) {
    val st = statusStyle(v.status, v.statusText)
    EmsCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Thumb(v.image, Icons.Rounded.DirectionsCar)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                PlateChip(v.vehicleNo)
                Spacer(Modifier.height(6.dp))
                Pill(st.label, st.color, st.soft, st.icon)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.SupervisorAccount, null, tint = Ems.Muted, modifier = Modifier.padding(end = 6.dp))
            Text(v.referee.ifBlank { "—" }, color = Ems.Ink2, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
            Icon(Icons.Rounded.Person, null, tint = Ems.Muted, modifier = Modifier.padding(end = 6.dp))
            Text(v.driver.ifBlank { "—" }, color = Ems.Ink2, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
        }
        if (canEdit) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onApprove, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Icon(if (v.approved) Icons.Rounded.Replay else Icons.Rounded.Check, null, tint = if (v.approved) Ems.Muted else Ems.Green)
                    Text(if (v.approved) " Unapprove" else " Approve", color = if (v.approved) Ems.Ink2 else Ems.Green, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onOpen, shape = RoundedCornerShape(12.dp)) { Icon(Icons.Rounded.Edit, "Edit", tint = Ems.Blue) }
                OutlinedButton(onClick = onDelete, shape = RoundedCornerShape(12.dp)) { Icon(Icons.Rounded.Delete, "Delete", tint = Ems.Red) }
            }
        }
    }
}

/* ===================== add / update ===================== */

@Composable
fun VehicleEditScreen(id: Int?) {
    val app = app()
    val allowed = if (id == null) app.can("vehicles_add") else app.can("vehicles_edit")
    if (!allowed) { NoAccess(if (id == null) "Add vehicle" else "Update vehicle"); return }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loaded by remember { mutableStateOf(id == null) }
    var current by remember { mutableStateOf<VehicleFull?>(null) }
    var plate by rememberSaveable { mutableStateOf("") }
    var exempted by rememberSaveable { mutableStateOf(true) }
    var discounted by rememberSaveable { mutableStateOf(false) }
    var approved by rememberSaveable { mutableStateOf(false) }
    var referee by rememberSaveable { mutableStateOf("") }
    var driver by rememberSaveable { mutableStateOf("") }
    var mobile by rememberSaveable { mutableStateOf("") }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var document by remember { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val canApprove = app.can("vehicles_edit")

    LaunchedEffect(id) {
        if (id == null || current != null) return@LaunchedEffect
        try {
            val v = Api.vehicle(id)
            current = v
            plate = v.vehicleNo; exempted = v.exempted; discounted = v.discounted; approved = v.approved
            referee = v.referee; driver = v.driver; mobile = v.mobile
            loaded = true
        } catch (e: Exception) { error = e.message; loaded = true }
    }

    fun save() {
        if (plate.isBlank()) { error = "Vehicle number is required."; return }
        saving = true; error = null
        scope.launch {
            try {
                val photoFile = photo?.let { Uploads.image(context, it, "vehicle") }
                val docFile = document?.let { Uploads.document(context, it, "document") }
                val saved = Api.saveVehicle(id, plate.trim(), exempted, discounted, approved, referee.trim(), driver.trim(), mobile.trim(), photoFile, docFile)
                app.showMessage("Vehicle ${saved.vehicleNo} saved")
                app.nav.back()
            } catch (e: Exception) { error = e.message } finally { saving = false }
        }
    }

    if (!loaded) { Column(Modifier.fillMaxSize().background(Ems.Bg)) { TopBar("Update vehicle"); LoadingBlock() }; return }

    FormPage(
        title = if (id == null) "Add new vehicle" else "Update vehicle",
        subtitle = if (id == null) "Exempted / 50% discounted" else "Entry #$id",
        bottom = { GradientButton(if (id == null) "Save vehicle" else "Save update", onClick = { save() }, loading = saving, icon = Icons.Rounded.Check, modifier = Modifier.fillMaxWidth()) },
    ) {
        if (error != null) pk.lrc.ems.ui.components.MessageBanner(error ?: "", Ems.Red, Ems.RedSoft, Icons.Rounded.ErrorOutline)
        EmsCard {
            Text("Vehicle", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Spacer(Modifier.height(12.dp))
            EmsTextField(
                plate, { plate = it.uppercase() }, "Vehicle number  (گاڑی نمبر)", leading = Icons.Rounded.DirectionsCar,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(12.dp))
            SwitchRow("Fully Exempted", "معاف شدہ · no challan", exempted) { exempted = it; if (it) discounted = false }
            Spacer(Modifier.height(8.dp))
            SwitchRow("50% Discounted", "رعایتی · half challan", discounted, color = Ems.Violet) { discounted = it; if (it) exempted = false }
            if (canApprove) {
                Spacer(Modifier.height(8.dp))
                SwitchRow("Approved", "Active at the weigh bridge", approved, color = Ems.Blue) { approved = it }
            }
        }
        EmsCard {
            Text("Details", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Spacer(Modifier.height(12.dp))
            EmsTextField(referee, { referee = it }, "Referee name  (حوالہ)", leading = Icons.Rounded.SupervisorAccount)
            Spacer(Modifier.height(10.dp))
            EmsTextField(driver, { driver = it }, "Driver / Owner", leading = Icons.Rounded.Person)
            Spacer(Modifier.height(10.dp))
            EmsTextField(mobile, { mobile = it }, "Mobile no", leading = Icons.Rounded.Phone, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
        }
        EmsCard {
            PhotoPicker("Vehicle photo", photo, current?.image) { photo = it }
            Spacer(Modifier.height(12.dp))
            FilePicker("Document / CNIC", document, current?.document != null) { document = it }
        }
        if (id != null && canApprove) {
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Rounded.Delete, null, tint = Ems.Red)
                Text("  Delete this vehicle", color = Ems.Red, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (confirmDelete && id != null) {
        ConfirmDialog("Delete $plate?", "This cannot be undone.", onConfirm = {
            scope.launch {
                try { app.showMessage(Api.deleteVehicle(id)); app.nav.back() } catch (e: Exception) { error = e.message }
            }
        }, onDismiss = { confirmDelete = false })
    }
}
