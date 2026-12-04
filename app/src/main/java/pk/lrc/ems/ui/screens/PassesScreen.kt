package pk.lrc.ems.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Today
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pk.lrc.ems.R
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.ScanReport
import pk.lrc.ems.data.VehiclePass
import pk.lrc.ems.ui.Screen
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.components.ConfirmDialog
import pk.lrc.ems.ui.components.DateField
import pk.lrc.ems.ui.components.EmptyState
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.EmsTextField
import pk.lrc.ems.ui.components.ErrorState
import pk.lrc.ems.ui.components.FormPage
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.HeroSearchField
import pk.lrc.ems.ui.components.InfoRow
import pk.lrc.ems.ui.components.ListPadding
import pk.lrc.ems.ui.components.LoadingBlock
import pk.lrc.ems.ui.components.MessageBanner
import pk.lrc.ems.ui.components.NoAccess
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.PlateChip
import pk.lrc.ems.ui.components.TopBar
import pk.lrc.ems.ui.theme.Ems
import java.time.LocalDate

/* ===================== list ===================== */

@Composable
fun PassesScreen() {
    val app = app()
    if (!app.can("vehicle_pass")) { NoAccess("Vehicle passes"); return }
    var query by rememberSaveable { mutableStateOf("") }
    var passes by remember { mutableStateOf<List<VehiclePass>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, reload) {
        if (query.isNotBlank()) delay(300)
        error = null
        try { passes = Api.passes(query.trim()) } catch (e: Exception) { error = e.message }
    }

    Box(Modifier.fillMaxSize().background(Ems.Bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Vehicle passes", "Local resident QR passes") {
                if (app.can("vehicle_pass_monitor")) IconButton(onClick = { app.open(Screen.Scans) }) { Icon(Icons.Rounded.QrCodeScanner, "Scans", tint = Color.White) }
            }
            Box(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp)) {
                HeroSearchField(query, { query = it }, "Vehicle no, holder or CNIC")
            }
            val list = passes
            when {
                error != null -> ErrorState(error ?: "") { reload++ }
                list == null -> LoadingBlock()
                list.isEmpty() -> EmptyState(Icons.Rounded.Badge, "No vehicle passes", "Tap \"New pass\" to create one.")
                else -> LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(list, key = { it.id }) { p ->
                        EmsCard(onClick = { app.open(Screen.PassView(p.id)) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PlateChip(p.vehicleNo)
                                Spacer(Modifier.weight(1f))
                                Pill("#${p.id}", Ems.Blue, Ems.BlueSoft)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(p.holderName, fontWeight = FontWeight.Bold, color = Ems.Ink)
                            Text("${p.cnic} · issued ${prettyDate(p.issueDate)}", color = Ems.Muted, fontSize = 12.sp)
                            Spacer(Modifier.height(8.dp))
                            Pill("${p.scans} QR scans", if (p.scans > 0) Ems.Green else Ems.Muted, if (p.scans > 0) Ems.GreenSoft else Color(0xFFEEF1F6), Icons.Rounded.QrCode2)
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { app.open(Screen.PassEdit(null)) },
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("New pass", fontWeight = FontWeight.Bold) },
            containerColor = Ems.Blue, contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(18.dp),
        )
    }
}

/* ===================== view (card + QR) ===================== */

@Composable
fun PassViewScreen(id: Int) {
    val app = app()
    if (!app.can("vehicle_pass")) { NoAccess("Vehicle pass"); return }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pass by remember { mutableStateOf<VehiclePass?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        try { pass = Api.pass(id) } catch (e: Exception) { error = e.message }
    }

    Column(Modifier.fillMaxSize().background(Ems.Bg)) {
        TopBar("Vehicle pass #$id")
        val p = pass
        when {
            error != null -> ErrorState(error ?: "")
            p == null -> LoadingBlock()
            else -> Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PassCard(p)
                EmsCard {
                    InfoRow("Holder", p.holderName, Icons.Rounded.Person)
                    InfoRow("CNIC", p.cnic, Icons.Rounded.Badge)
                    InfoRow("Address", p.address, Icons.Rounded.Home)
                    InfoRow("Issue date", prettyDate(p.issueDate), Icons.Rounded.Event)
                    InfoRow("Issued by", p.issuer, Icons.Rounded.Person)
                    InfoRow("QR scans", p.scans.toString(), Icons.Rounded.QrCodeScanner)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val text = "LRC Vehicle Pass\nVehicle: ${p.vehicleNo}\nHolder: ${p.holderName}\nIssued: ${p.issueDate}\nVerify: ${p.verifyUrl}"
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share pass"))
                        },
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp),
                    ) { Icon(Icons.Rounded.Share, null); Text("  Share", fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = { app.open(Screen.PassEdit(p.id)) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Edit, null); Text("  Edit", fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.Delete, null, tint = Ems.Red); Text("  Delete pass", color = Ems.Red, fontWeight = FontWeight.Bold)
                }
                Text("Print the card from the web portal: Vehicle Section → Pass Records → Reprint.", color = Ems.Muted, fontSize = 12.sp)
            }
        }
    }
    if (confirm) {
        ConfirmDialog("Delete this pass?", "Its QR code will stop verifying.", onConfirm = {
            scope.launch {
                try { app.showMessage(Api.deletePass(id)); app.nav.back() } catch (e: Exception) { app.showMessage(e.message ?: "Failed") }
            }
        }, onDismiss = { confirm = false })
    }
}

/** Same look as the printed card. */
@Composable
private fun PassCard(p: VehiclePass) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(85.6f / 54f)
            .shadow(18.dp, shape, spotColor = Color(0x66003E7F))
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF005BAA), Color(0xFF003E7F))))
            .padding(16.dp)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.lrc_logo), null, Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).padding(3.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("VEHICLE PASS", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text("LRC PRIVATE LIMITED", color = Color(0xE6FFFFFF), fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.weight(1f)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CardItem("VEHICLE NO", p.vehicleNo)
                    CardItem("HOLDER NAME", p.holderName)
                    CardItem("CNIC NO", p.cnic)
                    CardItem("ISSUE DATE", p.issueDate)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(88.dp).clip(RoundedCornerShape(8.dp)).background(Color.White).padding(5.dp)) {
                        AsyncImage(model = p.qrImage, contentDescription = "QR", modifier = Modifier.fillMaxSize())
                    }
                    Text("SCAN TO VERIFY", color = Color.White, fontSize = 8.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
            Text("Property of LRC Private Limited", color = Color(0xB3FFFFFF), fontSize = 8.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun CardItem(label: String, value: String) {
    Column {
        Text(label, color = Color(0xCCFFFFFF), fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/* ===================== create / edit ===================== */

@Composable
fun PassEditScreen(id: Int?) {
    val app = app()
    if (!app.can("vehicle_pass")) { NoAccess("Vehicle pass"); return }
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf(id == null) }
    var vehicle by rememberSaveable { mutableStateOf("") }
    var holder by rememberSaveable { mutableStateOf("") }
    var cnic by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var issueDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var issuer by rememberSaveable { mutableStateOf(app.user?.fullname ?: "") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(id) {
        if (id == null || loaded) return@LaunchedEffect
        try {
            val p = Api.pass(id)
            vehicle = p.vehicleNo; holder = p.holderName; cnic = p.cnic; address = p.address; issueDate = p.issueDate; issuer = p.issuer
        } catch (e: Exception) { error = e.message }
        loaded = true
    }

    fun formatCnic(raw: String): String {
        val d = raw.filter { it.isDigit() }.take(13)
        return when {
            d.length > 12 -> d.substring(0, 5) + "-" + d.substring(5, 12) + "-" + d.substring(12)
            d.length > 5 -> d.substring(0, 5) + "-" + d.substring(5)
            else -> d
        }
    }

    fun save() {
        if (listOf(vehicle, holder, cnic, address, issueDate, issuer).any { it.isBlank() }) { error = "All fields are required."; return }
        saving = true; error = null
        scope.launch {
            try {
                val p = Api.savePass(id, vehicle.trim(), holder.trim(), cnic.trim(), address.trim(), issueDate, issuer.trim())
                app.showMessage("Vehicle pass saved")
                app.nav.replace(Screen.PassView(p.id))
            } catch (e: Exception) { error = e.message } finally { saving = false }
        }
    }

    if (!loaded) { Column(Modifier.fillMaxSize().background(Ems.Bg)) { TopBar("Vehicle pass"); LoadingBlock() }; return }

    FormPage(
        title = if (id == null) "New vehicle pass" else "Edit pass #$id",
        subtitle = "Local resident QR pass",
        bottom = { GradientButton(if (id == null) "Generate pass" else "Save changes", onClick = { save() }, loading = saving, icon = Icons.Rounded.Check, modifier = Modifier.fillMaxWidth()) },
    ) {
        if (error != null) MessageBanner(error ?: "", Ems.Red, Ems.RedSoft, Icons.Rounded.ErrorOutline)
        EmsCard {
            EmsTextField(vehicle, { vehicle = it.uppercase() }, "Vehicle no", leading = Icons.Rounded.DirectionsCar,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Next))
            Spacer(Modifier.height(10.dp))
            EmsTextField(holder, { holder = it }, "Holder name", leading = Icons.Rounded.Person)
            Spacer(Modifier.height(10.dp))
            EmsTextField(cnic, { cnic = formatCnic(it) }, "CNIC no (00000-0000000-0)", leading = Icons.Rounded.Badge,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next))
            Spacer(Modifier.height(10.dp))
            EmsTextField(address, { address = it }, "Address", leading = Icons.Rounded.Home)
            Spacer(Modifier.height(10.dp))
            DateField("Issue date", issueDate, Modifier.fillMaxWidth(), Icons.Rounded.Today) { issueDate = it }
            Spacer(Modifier.height(10.dp))
            EmsTextField(issuer, { issuer = it }, "Issued by", leading = Icons.Rounded.Person)
        }
        if (id != null) Text("The QR code stays the same, so printed cards keep working.", color = Ems.Muted, fontSize = 12.sp)
    }
}

/* ===================== scan monitor ===================== */

@Composable
fun ScansScreen() {
    val app = app()
    if (!app.can("vehicle_pass_monitor")) { NoAccess("Scan monitor"); return }
    var date by rememberSaveable { mutableStateOf("") }
    var report by remember { mutableStateOf<ScanReport?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(date, reload) {
        error = null
        report = null
        try { report = Api.scans(date) } catch (e: Exception) { error = e.message }
    }

    Column(Modifier.fillMaxSize().background(Ems.Bg)) {
        TopBar("Pass scan monitor", if (date.isBlank()) "Latest scan of each pass" else "All scans on ${prettyDate(date)}")
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            DateField("Choose day", date, Modifier.weight(1f), clearable = true) { date = it }
            Spacer(Modifier.width(10.dp))
            EmsCard(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                Text("${report?.today ?: "–"}", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = Ems.Blue)
                Text("today", color = Ems.Muted, fontSize = 11.sp)
            }
        }
        val r = report
        when {
            error != null -> ErrorState(error ?: "") { reload++ }
            r == null -> LoadingBlock()
            r.scans.isEmpty() -> EmptyState(Icons.Rounded.QrCodeScanner, "No scans", "QR scans of vehicle passes appear here.")
            else -> LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(r.scans) { s ->
                    EmsCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlateChip(s.vehicleNo)
                            Spacer(Modifier.weight(1f))
                            Pill("${s.totalScans} total", Ems.Blue, Ems.BlueSoft)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(s.holderName, fontWeight = FontWeight.Bold, color = Ems.Ink)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Smartphone, null, tint = Ems.Muted, modifier = Modifier.size(14.dp))
                            Text(" ${s.device} · ${s.ip} · ${s.scannedAt}", color = Ems.Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
