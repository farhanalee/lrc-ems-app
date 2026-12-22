package pk.lrc.ems.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupervisorAccount
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import pk.lrc.ems.ui.components.ImageViewer
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import kotlinx.coroutines.delay
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.ResidentPass
import pk.lrc.ems.data.Vehicle
import pk.lrc.ems.data.VehicleSearchResult
import pk.lrc.ems.ui.components.EmptyState
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.ErrorState
import pk.lrc.ems.ui.components.HeroHeader
import pk.lrc.ems.ui.components.HeroSearchField
import pk.lrc.ems.ui.components.InfoRow
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.PlateChip
import pk.lrc.ems.ui.components.PENDING_NOTE
import pk.lrc.ems.ui.components.statusStyle
import pk.lrc.ems.ui.components.clayPage
import pk.lrc.ems.ui.components.ClayButton
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.LocalRefresh
import pk.lrc.ems.ui.theme.clay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Last searches kept on the phone (tap a chip to search again). */
private object RecentPlates {
    private const val KEY = "recent_plates"
    fun load(ctx: android.content.Context): List<String> =
        ctx.getSharedPreferences("ems_ui", android.content.Context.MODE_PRIVATE).getString(KEY, "").orEmpty()
            .split("|").filter { it.isNotBlank() }

    fun add(ctx: android.content.Context, plate: String): List<String> {
        val p = plate.trim().uppercase()
        val list = (listOf(p) + load(ctx).filter { norm(it) != norm(p) }).take(8)
        ctx.getSharedPreferences("ems_ui", android.content.Context.MODE_PRIVATE).edit().putString(KEY, list.joinToString("|")).apply()
        return list
    }

    fun clear(ctx: android.content.Context) =
        ctx.getSharedPreferences("ems_ui", android.content.Context.MODE_PRIVATE).edit().remove(KEY).apply()
}

private fun norm(s: String) = s.uppercase().replace(Regex("[^A-Z0-9]"), "")

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun VehicleSearchScreen() {
    val app = pk.lrc.ems.ui.app()
    val context = androidx.compose.ui.platform.LocalContext.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val canEdit = app.can("vehicles_edit")
    var query by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<VehicleSearchResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableStateOf(0) }
    var recent by remember { mutableStateOf(RecentPlates.load(context)) }
    var filter by rememberSaveable { mutableStateOf("all") }
    var expanded by remember { mutableStateOf<Int?>(null) }

    val key = norm(query)
    LaunchedEffect(key, retry, LocalRefresh.current) {
        error = null
        filter = "all"
        expanded = null
        if (key.length < 2) {
            result = null
            loading = false
            return@LaunchedEffect
        }
        delay(350) // wait for typing to stop
        loading = true
        try {
            val r = Api.searchVehicles(query.trim())
            result = r
            // remember numbers that were found (not every half-typed number)
            if (key.length >= 4 && (r.vehicles.isNotEmpty() || r.passes.isNotEmpty())) recent = RecentPlates.add(context, query)
        } catch (e: Exception) {
            error = e.message
        } finally {
            loading = false
        }
    }

    LazyColumn(Modifier.fillMaxSize().clayPage(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            HeroHeader("Vehicle Search", "Type any part of the number · spaces & dashes ignored", Icons.Rounded.DirectionsCar, onBack = { app.nav.back() }) {
                HeroSearchField(
                    value = query,
                    onValueChange = { query = it.uppercase() },
                    placeholder = "e.g. LES-1234 or 1234",
                    plateStyle = true,
                    loading = loading,
                )
                // recent searches
                if (recent.isNotEmpty() && key.length < 2) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, null, tint = Color(0xFFE2E8FF), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Recent", color = Color(0xFFE2E8FF), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            "Clear", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { RecentPlates.clear(context); recent = emptyList() }.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recent.forEach { p ->
                            Text(
                                p, color = Color.White, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0x33FFFFFF)).clickable { query = p; keyboard?.hide() }.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LegendDot(Ems.Mint, "Exempted")
                    LegendDot(Color(0xFFB9A6FF), "50%")
                    LegendDot(Color(0xFFFFCF70), "Pending")
                    LegendDot(Color(0xFF9EC2FF), "Resident pass")
                }
            }
        }

        val r = result
        when {
            error != null -> item { ErrorState(error ?: "", onRetry = { retry++ }) }
            key.length < 2 -> item { HowItWorks() }
            r == null -> item { Spacer(Modifier.height(1.dp)) }
            r.vehicles.isEmpty() && r.passes.isEmpty() -> item {
                Verdict(
                    plate = query.trim(), color = Ems.Red, soft = Ems.RedSoft, icon = Icons.Rounded.Block,
                    title = "NOT IN LIST", note = "No exemption, 50% or resident pass for this number - normal toll / challan applies.",
                    modifier = Modifier.padding(horizontal = 16.dp).padding(top = 18.dp),
                )
            }
            else -> {
                // ---- big answer first: exact match (or the only result) ----
                val exactV = r.vehicles.firstOrNull { it.vehicleNo != null && norm(it.vehicleNo) == key }
                val exactP = r.passes.firstOrNull { norm(it.vehicleNo) == key }
                val single = if (r.vehicles.size + r.passes.size == 1) (r.vehicles.firstOrNull() to r.passes.firstOrNull()) else null
                val v0 = exactV ?: single?.first
                val p0 = if (v0 == null) (exactP ?: single?.second) else null
                if (v0 != null) {
                    val st = statusStyle(v0.status, v0.statusText)
                    item {
                        Verdict(
                            plate = v0.vehicleNo ?: query.trim(), color = st.color, soft = st.soft, icon = st.icon,
                            title = st.label.uppercase(), note = st.note + if (exactP != null) " · also has a resident pass" else "",
                            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 18.dp),
                        )
                    }
                } else if (p0 != null) {
                    item {
                        Verdict(
                            plate = p0.vehicleNo, color = Ems.Blue, soft = Ems.BlueSoft, icon = Icons.Rounded.Shield,
                            title = "RESIDENT PASS", note = "Valid local resident pass${if (p0.holderName.isNotBlank()) " · ${p0.holderName}" else ""}",
                            modifier = Modifier.padding(horizontal = 16.dp).padding(top = 18.dp),
                        )
                    }
                }

                // ---- filter chips when there are several results ----
                val total = r.vehicles.size + r.passes.size
                val counts = linkedMapOf(
                    "all" to total,
                    "exempted" to r.vehicles.count { it.status == "exempted" },
                    "discounted" to r.vehicles.count { it.status == "discounted" },
                    "pending" to r.vehicles.count { it.status == "pending" },
                    "pass" to r.passes.size,
                )
                item {
                    Column(Modifier.padding(top = 18.dp)) {
                        Text(
                            if (v0 != null || p0 != null) "All matches ($total)" else "$total match${if (total == 1) "" else "es"} for \"${query.trim()}\"",
                            style = MaterialTheme.typography.titleMedium, color = Ems.Ink,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        if (total > 1) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val labels = mapOf("all" to "All", "exempted" to "Exempted", "discounted" to "50%", "pending" to "Pending", "pass" to "Pass")
                                counts.filter { it.key == "all" || it.value > 0 }.forEach { (k, n) ->
                                    val sel = filter == k
                                    Text(
                                        "${labels[k]} · $n",
                                        color = if (sel) Color.White else Ems.Ink2, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
                                        modifier = Modifier
                                            .clay(if (sel) Ems.Blue else Ems.Card, 50.dp, depth = if (sel) 6.dp else 3.dp, brush = if (sel) Ems.ButtonBrush else null)
                                            .clickable { filter = k; expanded = null }
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                val vehicles = when (filter) {
                    "all" -> r.vehicles
                    "pass" -> emptyList()
                    else -> r.vehicles.filter { it.status == filter }
                }
                val passes = if (filter == "all" || filter == "pass") r.passes else emptyList()
                val compact = total > 1
                items(vehicles, key = { "v${it.id}" }) { v ->
                    val open = !compact || expanded == v.id || (v.id == v0?.id && expanded == null)
                    if (open) {
                        VehicleCard(
                            v, Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            onEdit = if (canEdit) ({ app.open(pk.lrc.ems.ui.Screen.VehicleEdit(v.id)) }) else null,
                            onCollapse = if (compact) ({ expanded = -1 }) else null,
                        )
                    } else {
                        CompactVehicleRow(v, Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) { expanded = v.id; keyboard?.hide() }
                    }
                }
                if (passes.isNotEmpty()) {
                    item {
                        Text(
                            "Local resident vehicle pass",
                            style = MaterialTheme.typography.titleMedium, color = Ems.Ink,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
                        )
                    }
                    items(passes, key = { "p${it.id}" }) { p ->
                        PassCard(p, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                }
            }
        }
    }
}

/** The big, easy-to-read answer for the searched number. */
@Composable
private fun Verdict(plate: String, color: Color, soft: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, note: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().clay(soft, 28.dp, depth = 12.dp).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(58.dp).clay(color, 22.dp, depth = 10.dp, shadowColor = color), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = color, fontWeight = FontWeight.Black, fontSize = 22.sp, lineHeight = 24.sp)
                Text(note, color = Ems.Ink2, fontSize = 13.sp, lineHeight = 17.sp)
            }
        }
        if (plate.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { PlateChip(plate, large = true) }
        }
    }
}

/** One-line result (used when there are several matches); tap to open the full card. */
@Composable
private fun CompactVehicleRow(v: Vehicle, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val st = statusStyle(v.status, v.statusText)
    EmsCard(modifier = modifier.fillMaxWidth(), padding = PaddingValues(12.dp), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(st.soft), contentAlignment = Alignment.Center) {
                if (v.image != null) AsyncImage(model = v.image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Icon(st.icon, null, tint = st.color, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    v.vehicleNo ?: "•••• ••••", fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Ems.Ink, letterSpacing = 1.sp, maxLines = 1,
                )
                val who = listOf(v.driver, v.referee).firstOrNull { it.isNotBlank() }
                Text(who ?: if (v.status == "pending") "Tap for details" else st.note, color = Ems.Muted, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Pill(st.label, st.color, st.soft, st.icon)
        }
        if (v.status == "pending") {
            Spacer(Modifier.height(8.dp))
            Text(PENDING_NOTE, color = Ems.Red, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

/** Shown before typing: what the colours mean. */
@Composable
private fun HowItWorks() {
    Column(Modifier.padding(horizontal = 16.dp).padding(top = 18.dp)) {
        EmsCard(Modifier.fillMaxWidth()) {
            Text("How to search", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Spacer(Modifier.height(6.dp))
            Text("Type the full number or only a part of it (e.g. 1234). Results appear while you type - no need to press search.", color = Ems.Muted, fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))
            HelpRow(Ems.Green, Ems.GreenSoft, Icons.Rounded.CheckCircle, "Exempted", "No toll / challan")
            HelpRow(Ems.Violet, Ems.VioletSoft, Icons.Rounded.Percent, "50% Discounted", "Only half challan")
            HelpRow(Ems.Amber, Ems.AmberSoft, Icons.Rounded.HourglassTop, "Pending", "Exemption letter required")
            HelpRow(Ems.Blue, Ems.BlueSoft, Icons.Rounded.Shield, "Resident pass", "Local resident vehicle")
            HelpRow(Ems.Red, Ems.RedSoft, Icons.Rounded.Block, "Not in list", "Normal toll / challan")
        }
    }
}

@Composable
private fun HelpRow(color: Color, soft: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, note: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clay(soft, 12.dp, depth = 3.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(title, color = Ems.Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(note, color = Ems.Muted, fontSize = 12.sp)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clay(color, 5.dp, depth = 2.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = Color(0xFFC4D6FF), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun VehicleCard(v: Vehicle, modifier: Modifier = Modifier, onEdit: (() -> Unit)? = null, onCollapse: (() -> Unit)? = null) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val st = statusStyle(v.status, v.statusText)
    EmsCard(modifier = modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
        // photo: shown in full (no cropping) at its own shape; tap to open full screen with zoom
        var ratio by remember(v.image) { mutableStateOf<Float?>(null) }
        var viewer by remember { mutableStateOf(false) }
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(if (v.image != null) (ratio ?: 1.5f).coerceIn(0.75f, 2.2f) else 2f)
                .background(if (pk.lrc.ems.ui.theme.ThemeMode.dark) Color(0xFF0E1236) else Color(0xFFEDEFFA)),
            contentAlignment = Alignment.Center,
        ) {
            if (v.image != null) {
                AsyncImage(
                    model = v.image,
                    contentDescription = "Vehicle photo",
                    contentScale = ContentScale.Fit,
                    onSuccess = { st ->
                        val d = st.result.drawable
                        if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) ratio = d.intrinsicWidth.toFloat() / d.intrinsicHeight
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { viewer = true },
                )
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(10.dp).size(34.dp).clip(CircleShape).background(Color(0x990E1236)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.ZoomOutMap, "Full screen", tint = Color.White, modifier = Modifier.size(18.dp)) }
            } else {
                Icon(Icons.Rounded.DirectionsCar, null, tint = Color(0xFFA9B8D0), modifier = Modifier.size(56.dp))
            }
            Box(Modifier.align(Alignment.TopStart).padding(12.dp)) {
                Pill(st.label, st.color, st.soft, st.icon)
            }
        }
        if (viewer && v.image != null) ImageViewer(v.image, v.vehicleNo ?: "Vehicle photo") { viewer = false }
        Column(Modifier.padding(16.dp)) {
            PlateChip(v.vehicleNo ?: "", large = true, masked = v.vehicleNo == null)
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().clay(st.soft, 20.dp, depth = 6.dp).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(42.dp).clay(st.color, 18.dp, depth = 6.dp), contentAlignment = Alignment.Center) {
                    Icon(st.icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(st.label, color = st.color, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text(st.note, color = Ems.Ink2, fontSize = 12.sp)
                }
            }
            if (v.hasDetails) {
                Spacer(Modifier.height(8.dp))
                InfoRow("Reference", v.referee, Icons.Rounded.SupervisorAccount)
                InfoRow("Driver / Owner", v.driver, Icons.Rounded.Person)
                InfoRow("Mobile", v.mobile, Icons.Rounded.Phone)
                InfoRow("Registered", prettyDate(v.createdAt), Icons.Rounded.Event)
            }
            val digits = v.mobile.filter { it.isDigit() }
            if (onEdit != null || digits.length >= 10 || onCollapse != null) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (digits.length >= 10) ClayButton("Call", {
                        runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:$digits"))) }
                    }, Modifier.weight(1f), icon = Icons.Rounded.Phone, tint = Ems.Green)
                    if (onEdit != null) ClayButton("Update", onEdit, Modifier.weight(1f), icon = Icons.Rounded.Edit)
                    if (onCollapse != null) ClayButton("Close", onCollapse, Modifier.weight(1f), icon = Icons.Rounded.ExpandLess, tint = Ems.Muted)
                }
            }
        }
    }
}

@Composable
private fun PassCard(p: ResidentPass, modifier: Modifier = Modifier) {
    EmsCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlateChip(p.vehicleNo)
            Spacer(Modifier.weight(1f))
            Pill("Valid pass", Ems.Green, Ems.GreenSoft, Icons.Rounded.Shield)
        }
        Spacer(Modifier.height(10.dp))
        if (p.holderName.isNotBlank()) InfoRow("Pass holder", p.holderName, Icons.Rounded.Badge)
        InfoRow("Issue date", prettyDate(p.issueDate), Icons.Rounded.Event)
        if (p.issuer.isNotBlank()) InfoRow("Issued by", p.issuer, Icons.Rounded.QrCode2)
    }
}

/** "2026-12-04 07:30:31" or "2026-12-04" -> "04 Dec 2026" */
internal fun prettyDate(raw: String): String {
    if (raw.isBlank()) return ""
    val out = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    return try {
        if (raw.length > 10) LocalDateTime.parse(raw.replace(" ", "T")).format(out)
        else LocalDate.parse(raw).format(out)
    } catch (e: Exception) {
        raw
    }
}
