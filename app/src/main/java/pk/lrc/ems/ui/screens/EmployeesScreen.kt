package pk.lrc.ems.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.EmployeeDetail
import pk.lrc.ems.data.EmployeeList
import pk.lrc.ems.data.EmployeeOptions
import pk.lrc.ems.data.UploadFile
import pk.lrc.ems.data.Uploads
import pk.lrc.ems.ui.Screen
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.components.DateField
import pk.lrc.ems.ui.components.DropdownField
import pk.lrc.ems.ui.components.EmptyState
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.EmsTextField
import pk.lrc.ems.ui.components.ErrorState
import pk.lrc.ems.ui.components.FilterChips
import pk.lrc.ems.ui.components.FormPage
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.HeroSearchField
import pk.lrc.ems.ui.components.InfoRow
import pk.lrc.ems.ui.components.ListPadding
import pk.lrc.ems.ui.components.LoadingBlock
import pk.lrc.ems.ui.components.MessageBanner
import pk.lrc.ems.ui.components.NoAccess
import pk.lrc.ems.ui.components.PhotoPicker
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.Thumb
import pk.lrc.ems.ui.components.TopBar
import pk.lrc.ems.ui.components.ClayFab
import pk.lrc.ems.ui.components.clayPage
import pk.lrc.ems.ui.components.ClayButton
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.components.ClayIconButton
import androidx.compose.material.icons.rounded.Close
import androidx.compose.foundation.layout.statusBarsPadding
import pk.lrc.ems.ui.theme.clay
import pk.lrc.ems.ui.LocalRefresh
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.gestures.transformable
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import pk.lrc.ems.ui.components.CnicMask
import pk.lrc.ems.ui.components.MobileMask
import pk.lrc.ems.ui.components.digitsOnly
import pk.lrc.ems.ui.components.formatCnic
import pk.lrc.ems.ui.components.formatMobile

/* ===================== list ===================== */

@Composable
fun EmployeesScreen() {
    val app = app()
    if (!app.can("employees")) { NoAccess("Employees"); return }
    var query by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf("1") }
    var data by remember { mutableStateOf<EmployeeList?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, status, reload, LocalRefresh.current) {
        if (query.isNotBlank()) delay(300)
        error = null
        try { data = Api.employees(query.trim(), status) } catch (e: Exception) { error = e.message }
    }

    Box(Modifier.fillMaxSize().clayPage()) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Employees", data?.let { "${it.active} active · ${it.inactive} inactive" } ?: "Staff records")
            Box(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp)) {
                HeroSearchField(query, { query = it }, "Search name or employee code")
            }
            Spacer(Modifier.height(12.dp))
            FilterChips(listOf("1" to "Active", "0" to "Inactive", "all" to "All"), status, { status = it })
            val d = data
            when {
                error != null -> ErrorState(error ?: "") { reload++ }
                d == null -> LoadingBlock()
                d.employees.isEmpty() -> EmptyState(Icons.Rounded.Groups, "No employees found")
                else -> LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(d.employees, key = { it.id }) { e ->
                        EmsCard(onClick = { app.open(Screen.EmployeeView(e.id)) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Thumb(e.photo, Icons.Rounded.Person, 54.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(e.name, fontWeight = FontWeight.Bold, color = Ems.Ink, maxLines = 1)
                                    Text(listOf(e.designation, e.department).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "—" }, color = Ems.Muted, fontSize = 12.sp, maxLines = 1)
                                    Text(e.empId, color = Ems.Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                if (e.active) Pill("Active", Ems.Green, Ems.GreenSoft) else Pill("Inactive", Ems.Muted, Color(0xFFEEF1F6))
                            }
                        }
                    }
                }
            }
        }
        ClayFab("Add employee", Icons.Rounded.PersonAdd, Modifier.align(Alignment.BottomEnd)) { app.open(Screen.EmployeeAdd) }
    }
}

/* ===================== detail ===================== */

@Composable
fun EmployeeViewScreen(id: Int) {
    val app = app()
    if (!app.can("employees")) { NoAccess("Employee"); return }
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    var data by remember { mutableStateOf<EmployeeDetail?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    var showPdf by remember { mutableStateOf(false) }

    LaunchedEffect(id, reload, LocalRefresh.current) {
        try { data = Api.employee(id); error = null } catch (e: Exception) { error = e.message }
    }
    data?.let { if (showPdf) EmployeePdfPreview(it) { showPdf = false } }

    Column(Modifier.fillMaxSize().clayPage()) {
        TopBar(data?.employee?.name ?: "Employee", data?.employee?.empId ?: "")
        val d = data
        when {
            error != null -> ErrorState(error ?: "")
            d == null -> LoadingBlock()
            else -> Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                EmsCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Thumb(d.employee.photo, Icons.Rounded.Person, 84.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.employee.name, style = MaterialTheme.typography.titleLarge, color = Ems.Ink)
                            Text(listOf(d.employee.designation, d.employee.department).filter { it.isNotBlank() }.joinToString(" · "), color = Ems.Muted)
                            Spacer(Modifier.height(6.dp))
                            if (d.employee.active) Pill("Active", Ems.Green, Ems.GreenSoft) else Pill("Inactive", Ems.Muted, Color(0xFFEEF1F6))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ClayButton(
                        if (d.employee.active) "Mark as inactive" else "Mark as active",
                        onClick = {
                            scope.launch {
                                try { app.showMessage(Api.setEmployeeStatus(id, !d.employee.active)); reload++ } catch (e: Exception) { app.showMessage(e.message ?: "Failed") }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        tint = if (d.employee.active) Ems.Red else Ems.Green,
                    )
                }
                // official record: preview + PDF download
                GradientButton(
                    "Preview & download PDF", onClick = { showPdf = true }, icon = Icons.Rounded.PictureAsPdf,
                    modifier = Modifier.fillMaxWidth(),
                )
                EmsCard {
                    Text("Record", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
                    pk.lrc.ems.data.EmployeeRecord.rows(d).forEach { f -> InfoRow(f.label, f.value) }
                }
                if (d.documents.isNotEmpty()) {
                    EmsCard {
                        Text("Documents", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
                        Spacer(Modifier.height(6.dp))
                        d.documents.forEach { doc ->
                            Row(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { runCatching { uri.openUri(doc.value) } }.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Description, null, tint = Ems.Blue)
                                Text("  ${doc.label}", color = Ems.Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text("Open", color = Ems.Blue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ===================== add (same fields as the portal form) ===================== */

@Composable
fun EmployeeAddScreen() {
    val app = app()
    if (!app.can("employees")) { NoAccess("Add employee"); return }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var options by remember { mutableStateOf<EmployeeOptions?>(null) }

    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var fatherName by rememberSaveable { mutableStateOf("") }
    var nic by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf("") }
    var dob by rememberSaveable { mutableStateOf("") }
    var mobile by rememberSaveable { mutableStateOf("") }
    var department by rememberSaveable { mutableStateOf("") }
    var designation by rememberSaveable { mutableStateOf("") }
    var joining by rememberSaveable { mutableStateOf("") }
    var salary by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var country by rememberSaveable { mutableStateOf("Pakistan") }
    var ssc by rememberSaveable { mutableStateOf("") }
    var sscYear by rememberSaveable { mutableStateOf("") }
    var hsc by rememberSaveable { mutableStateOf("") }
    var hscYear by rememberSaveable { mutableStateOf("") }
    var graduation by rememberSaveable { mutableStateOf("") }
    var graduationYear by rememberSaveable { mutableStateOf("") }
    var passport by remember { mutableStateOf<Uri?>(null) }
    var nicFront by remember { mutableStateOf<Uri?>(null) }
    var nicBack by remember { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { try { options = Api.employeeOptions() } catch (e: Exception) { } }

    fun save() {
        error = when {
            firstName.isBlank() || lastName.isBlank() -> "First and last name are required."
            password.length < 4 -> "Password is required."
            gender.isBlank() -> "Select gender."
            mobile.length != 11 -> "Mobile number must be 11 digits, e.g. 0304-5466951."
            nic.isNotEmpty() && nic.length != 13 -> "CNIC must be 13 digits, e.g. 45303-3913611-7."
            designation.isBlank() -> "Designation is required."
            passport == null || nicFront == null || nicBack == null -> "Passport photo, NIC front and NIC back are required."
            else -> null
        }
        if (error != null) return
        saving = true
        scope.launch {
            try {
                val files = mutableMapOf<String, UploadFile>()
                passport?.let { files["passport_photo"] = Uploads.image(context, it, "passport") }
                nicFront?.let { files["nic_front"] = Uploads.image(context, it, "nic_front") }
                nicBack?.let { files["nic_back"] = Uploads.image(context, it, "nic_back") }
                val msg = Api.addEmployee(
                    listOf(
                        "firstName" to firstName.trim(), "lastName" to lastName.trim(), "fatherName" to fatherName.trim(),
                        "nicNumber" to formatCnic(nic), "email" to email.trim(), "password" to password, "gender" to gender,
                        "dob" to dob, "mobileno" to mobile, "department" to department, "designation" to designation.trim(),
                        "joiningDate" to joining, "salary" to salary.trim(), "address" to address.trim(), "city" to city.trim(),
                        "country" to country.trim(), "ssc" to ssc.trim(), "sscPassingYear" to sscYear.trim(), "hsc" to hsc.trim(),
                        "hscPassingYear" to hscYear.trim(), "graduation" to graduation.trim(), "graduationPassingYear" to graduationYear.trim(),
                    ),
                    files,
                )
                app.showMessage(msg)
                app.nav.back()
            } catch (e: Exception) { error = e.message } finally { saving = false }
        }
    }

    val desigOptions = options?.designations
        ?.filter { department.isBlank() || it.department.isBlank() || it.department.equals(department, true) }
        ?.map { it.name }?.distinct() ?: emptyList()

    FormPage(
        title = "Add employee",
        subtitle = options?.nextEmpId?.let { "New code: $it" } ?: "Same form as the portal",
        bottom = { GradientButton("Save employee", onClick = { save() }, loading = saving, icon = Icons.Rounded.Check, modifier = Modifier.fillMaxWidth()) },
    ) {
        if (error != null) MessageBanner(error ?: "", Ems.Red, Ems.RedSoft, Icons.Rounded.ErrorOutline)
        EmsCard {
            Text("Personal", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EmsTextField(firstName, { firstName = it }, "First name *", Modifier.weight(1f))
                EmsTextField(lastName, { lastName = it }, "Last name *", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            EmsTextField(fatherName, { fatherName = it }, "Father name", leading = Icons.Rounded.Person)
            Spacer(Modifier.height(10.dp))
            EmsTextField(
                nic, { nic = digitsOnly(it, 13) }, "CNIC number  (45303-3913611-7)", leading = Icons.Rounded.Badge,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = CnicMask,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownField("Gender *", gender, listOf("Male", "Female", "Other"), Icons.Rounded.Wc, Modifier.weight(1f)) { gender = it }
                DateField("Date of birth", dob, Modifier.weight(1f), Icons.Rounded.Cake) { dob = it }
            }
            Spacer(Modifier.height(10.dp))
            EmsTextField(
                mobile, { mobile = digitsOnly(it, 11) }, "Mobile no *  (0304-5466951)", leading = Icons.Rounded.Phone,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), visualTransformation = MobileMask,
            )
            Spacer(Modifier.height(10.dp))
            EmsTextField(email, { email = it }, "Email", leading = Icons.Rounded.Mail, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            Spacer(Modifier.height(10.dp))
            EmsTextField(password, { password = it }, "Employee portal password *", leading = Icons.Rounded.Lock, visualTransformation = PasswordVisualTransformation())
        }
        EmsCard {
            Text("Job", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Spacer(Modifier.height(12.dp))
            DropdownField("Department", department, options?.departments ?: emptyList(), Icons.Rounded.Apartment, Modifier.fillMaxWidth()) { department = it; designation = "" }
            Spacer(Modifier.height(10.dp))
            if (desigOptions.isNotEmpty()) {
                DropdownField("Designation *", designation, desigOptions, Icons.Rounded.Work, Modifier.fillMaxWidth()) { designation = it }
            } else {
                EmsTextField(designation, { designation = it }, "Designation *", leading = Icons.Rounded.Work)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField("Joining date", joining, Modifier.weight(1f), Icons.Rounded.Event) { joining = it }
                EmsTextField(salary, { salary = it }, "Salary", Modifier.weight(1f), leading = Icons.Rounded.Payments, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        }
        EmsCard {
            Text("Address", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Spacer(Modifier.height(12.dp))
            EmsTextField(address, { address = it }, "Address", leading = Icons.Rounded.Home)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EmsTextField(city, { city = it }, "City", Modifier.weight(1f), leading = Icons.Rounded.LocationCity)
                EmsTextField(country, { country = it }, "Country", Modifier.weight(1f))
            }
        }
        EmsCard {
            Text("Education", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Spacer(Modifier.height(12.dp))
            listOf(
                Triple("SSC / Matric", ssc to sscYear, 0),
                Triple("HSC / Inter", hsc to hscYear, 1),
                Triple("Graduation", graduation to graduationYear, 2),
            ).forEach { (label, values, idx) ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    EmsTextField(values.first, {
                        when (idx) { 0 -> ssc = it; 1 -> hsc = it; else -> graduation = it }
                    }, label, Modifier.weight(1.6f), leading = Icons.Rounded.School)
                    EmsTextField(values.second, {
                        when (idx) { 0 -> sscYear = it; 1 -> hscYear = it; else -> graduationYear = it }
                    }, "Year", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            }
        }
        EmsCard {
            Text("Photos (required)", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Spacer(Modifier.height(12.dp))
            PhotoPicker("Passport photo", passport, null, required = true) { passport = it }
            Spacer(Modifier.height(12.dp))
            PhotoPicker("CNIC front", nicFront, null, required = true) { nicFront = it }
            Spacer(Modifier.height(12.dp))
            PhotoPicker("CNIC back", nicBack, null, required = true) { nicBack = it }
        }
    }
}


/* ===================== official PDF preview ===================== */

@Composable
private fun EmployeePdfPreview(d: EmployeeDetail, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var file by remember { mutableStateOf<java.io.File?>(null) }
    var page by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(d) {
        try {
            val f = pk.lrc.ems.data.EmployeePdf.build(context, d)
            file = f
            page = pk.lrc.ems.data.EmployeePdf.render(f)
        } catch (e: Exception) {
            failed = e.message ?: "Could not create the PDF"
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        var scale by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        val zoom = androidx.compose.foundation.gestures.rememberTransformableState { z, pan, _ ->
            scale = (scale * z).coerceIn(1f, 4f)
            offset = if (scale == 1f) androidx.compose.ui.geometry.Offset.Zero else offset + pan
        }
        Column(Modifier.fillMaxSize().clayPage()) {
            Row(
                Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .clay(Ems.Card, 26.dp, depth = 12.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Employee record", style = MaterialTheme.typography.titleLarge, color = Ems.Ink)
                    Text("Official PDF · ${d.employee.empId} · pinch to zoom", color = Ems.Muted, fontSize = 12.sp)
                }
                ClayIconButton(Icons.Rounded.Close, "Close", onClose, tint = Ems.Ink, size = 42.dp)
            }
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = page
                when {
                    failed != null -> ErrorState(failed ?: "")
                    bmp == null -> LoadingBlock()
                    else -> androidx.compose.foundation.Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "PDF preview",
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .transformable(zoom)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                    )
                }
            }
            Column(
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .fillMaxWidth()
                    .clay(Ems.Card, 30.dp, depth = 14.dp)
                    .padding(12.dp),
            ) {
                status?.let {
                    Text(it, color = Ems.Green, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, bottom = 8.dp))
                }
                GradientButton(
                    "Download PDF", loading = busy, enabled = file != null, icon = Icons.Rounded.Download,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val f = file ?: return@GradientButton
                        busy = true
                        scope.launch {
                            status = try { "Saved: " + pk.lrc.ems.data.EmployeePdf.saveToDownloads(context, f) } catch (e: Exception) { "Could not save: ${e.message}" }
                            busy = false
                        }
                    },
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClayButton("Share", { file?.let { runCatching { pk.lrc.ems.data.EmployeePdf.share(context, it) } } }, Modifier.weight(1f), icon = Icons.Rounded.Share, enabled = file != null)
                    ClayButton("Open", { file?.let { runCatching { pk.lrc.ems.data.EmployeePdf.open(context, it) } } }, Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.OpenInNew, enabled = file != null)
                }
            }
        }
    }
}
