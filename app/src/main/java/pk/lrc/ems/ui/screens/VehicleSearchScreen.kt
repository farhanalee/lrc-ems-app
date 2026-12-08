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

@Composable
fun VehicleSearchScreen() {
    val app = pk.lrc.ems.ui.app()
    val canEdit = app.can("vehicles_edit")
    var query by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<VehicleSearchResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableStateOf(0) }

    val key = query.replace(Regex("[\\s-]+"), "")
    LaunchedEffect(key, retry, LocalRefresh.current) {
        error = null
        if (key.length < 2) {
            result = null
            loading = false
            return@LaunchedEffect
        }
        delay(350) // wait for typing to stop
        loading = true
        try {
            result = Api.searchVehicles(query.trim())
        } catch (e: Exception) {
            error = e.message
        } finally {
            loading = false
        }
    }

    LazyColumn(Modifier.fillMaxSize().clayPage(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            HeroHeader("Vehicle Search", "Check status instantly · spaces & dashes ignored", Icons.Rounded.DirectionsCar, onBack = { app.nav.back() }) {
                HeroSearchField(
                    value = query,
                    onValueChange = { query = it.uppercase() },
                    placeholder = "Type vehicle number, e.g. LES-1234",
                    plateStyle = true,
                    loading = loading,
                )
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
            key.length < 2 -> item {
                EmptyState(Icons.Rounded.Keyboard, "Start typing a vehicle number", "Results appear as you type. Example: LES1234 finds LES-1234.")
            }
            r == null -> item { Spacer(Modifier.height(1.dp)) }
            r.vehicles.isEmpty() && r.passes.isEmpty() -> item {
                EmptyState(
                    Icons.Rounded.SearchOff,
                    "No vehicle found",
                    "This number is not in the exempted / discounted list or the resident pass list - normal challan applies.",
                )
            }
            else -> {
                item {
                    Text(
                        "${r.vehicles.size + r.passes.size} result${if (r.vehicles.size + r.passes.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.titleMedium, color = Ems.Ink,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp),
                    )
                }
                items(r.vehicles, key = { "v${it.id}" }) { v ->
                    VehicleCard(
                        v, Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        onEdit = if (canEdit) ({ app.open(pk.lrc.ems.ui.Screen.VehicleEdit(v.id)) }) else null,
                    )
                }
                if (r.passes.isNotEmpty()) {
                    item {
                        Text(
                            "Local resident vehicle pass",
                            style = MaterialTheme.typography.titleMedium, color = Ems.Ink,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
                        )
                    }
                    items(r.passes, key = { "p${it.id}" }) { p ->
                        PassCard(p, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                }
            }
        }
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
private fun VehicleCard(v: Vehicle, modifier: Modifier = Modifier, onEdit: (() -> Unit)? = null) {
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
            if (onEdit != null) {
                Spacer(Modifier.height(10.dp))
                ClayButton("Update / Approve", onEdit, Modifier.fillMaxWidth(), icon = Icons.Rounded.Edit)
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
