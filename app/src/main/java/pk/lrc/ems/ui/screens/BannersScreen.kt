package pk.lrc.ems.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import pk.lrc.ems.data.Api
import pk.lrc.ems.data.BannerAdmin
import pk.lrc.ems.data.Uploads
import pk.lrc.ems.ui.Screen
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.components.ConfirmDialog
import pk.lrc.ems.ui.components.DateField
import pk.lrc.ems.ui.components.DropdownField
import pk.lrc.ems.ui.components.EmptyState
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.EmsTextField
import pk.lrc.ems.ui.components.ErrorState
import pk.lrc.ems.ui.components.FilterChips
import pk.lrc.ems.ui.components.FormPage
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.ListPadding
import pk.lrc.ems.ui.components.LoadingBlock
import pk.lrc.ems.ui.components.MessageBanner
import pk.lrc.ems.ui.components.NoAccess
import pk.lrc.ems.ui.components.PhotoPicker
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.TopBar
import pk.lrc.ems.ui.theme.Ems

private val placements = listOf("home" to "Home screen", "leave" to "Leave form", "all" to "Both")
private var lastBanners: List<BannerAdmin> = emptyList()

@Composable
fun BannersScreen() {
    val app = app()
    if (!app.can("app_banners")) { NoAccess("App banners"); return }
    val scope = rememberCoroutineScope()
    var banners by remember { mutableStateOf<List<BannerAdmin>?>(null) }
    var interval by remember { mutableIntStateOf(4) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var deleting by remember { mutableStateOf<BannerAdmin?>(null) }

    LaunchedEffect(reload) {
        error = null
        try { val (i, list) = Api.allBanners(); interval = i; banners = list; lastBanners = list } catch (e: Exception) { error = e.message }
    }
    fun act(block: suspend () -> String) {
        scope.launch { try { app.showMessage(block()); reload++ } catch (e: Exception) { app.showMessage(e.message ?: "Failed") } }
    }

    Box(Modifier.fillMaxSize().background(Ems.Bg)) {
        Column(Modifier.fillMaxSize()) {
            TopBar("App banners", "Slider on the app home screen")
            Text("SLIDE CHANGES EVERY", color = Ems.Muted, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 6.dp))
            FilterChips(listOf(3, 4, 5, 6, 8, 10).map { it.toString() to "$it sec" }, interval.toString(), { v ->
                interval = v.toInt()
                act { Api.bannerInterval(v.toInt()) }
            })
            val list = banners
            when {
                error != null && list == null -> ErrorState(error ?: "") { reload++ }
                list == null -> LoadingBlock()
                list.isEmpty() -> EmptyState(Icons.Rounded.PhotoLibrary, "No banners yet", "Add a banner - it shows on the app home screen right away. Until then the built-in LRC slide is shown.")
                else -> LazyColumn(contentPadding = ListPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(list, key = { _, b -> b.id }) { i, b ->
                        EmsCard(padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(Ems.HeroBrush)) {
                                AsyncImage(model = b.image, contentDescription = b.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().alpha(if (b.active) 1f else 0.45f))
                                Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (b.active) Pill("Live", Ems.Green, Ems.GreenSoft) else Pill("Hidden", Ems.Muted, Color(0xFFEEF1F6))
                                    Pill(placements.firstOrNull { it.first == b.placement }?.second ?: b.placement, Ems.Blue, Ems.BlueSoft)
                                }
                            }
                            Column(Modifier.padding(14.dp)) {
                                Text(b.title.ifBlank { "Untitled banner" }, fontWeight = FontWeight.Bold, color = Ems.Ink)
                                if (b.subtitle.isNotBlank()) Text(b.subtitle, color = Ems.Muted, fontSize = 12.sp)
                                if (b.startsOn.isNotBlank() || b.endsOn.isNotBlank()) {
                                    Text("Shows ${b.startsOn.ifBlank { "…" }} → ${b.endsOn.ifBlank { "…" }}", color = Ems.Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { act { Api.bannerAction("move", b.id, "up") } }, enabled = i > 0) { Icon(Icons.Rounded.ArrowUpward, "Up") }
                                    IconButton(onClick = { act { Api.bannerAction("move", b.id, "down") } }, enabled = i < list.size - 1) { Icon(Icons.Rounded.ArrowDownward, "Down") }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { act { Api.bannerAction("toggle", b.id) } }) {
                                        Icon(if (b.active) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Show / hide", tint = Ems.Amber)
                                    }
                                    IconButton(onClick = { app.open(Screen.BannerEdit(b.id)) }) { Icon(Icons.Rounded.Edit, "Edit", tint = Ems.Blue) }
                                    IconButton(onClick = { deleting = b }) { Icon(Icons.Rounded.Delete, "Delete", tint = Ems.Red) }
                                }
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { app.open(Screen.BannerEdit(null)) },
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text("Add banner", fontWeight = FontWeight.Bold) },
            containerColor = Ems.Blue, contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(18.dp),
        )
    }
    deleting?.let { b ->
        ConfirmDialog("Delete banner?", "It will be removed from the app slider.", onConfirm = { act { Api.bannerAction("delete", b.id) } }, onDismiss = { deleting = null })
    }
}

@Composable
fun BannerEditScreen(id: Int?) {
    val app = app()
    if (!app.can("app_banners")) { NoAccess("Banner"); return }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val existing = remember(id) { lastBanners.firstOrNull { it.id == id } }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var subtitle by remember { mutableStateOf(existing?.subtitle ?: "") }
    var link by remember { mutableStateOf(existing?.link ?: "") }
    var placement by remember { mutableStateOf(existing?.placement ?: "home") }
    var startsOn by remember { mutableStateOf(existing?.startsOn ?: "") }
    var endsOn by remember { mutableStateOf(existing?.endsOn ?: "") }
    var image by remember { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun save() {
        if (id == null && image == null) { error = "Choose a banner image."; return }
        saving = true; error = null
        scope.launch {
            try {
                val file = image?.let { Uploads.image(context, it, "banner") }
                app.showMessage(Api.saveBanner(id, title.trim(), subtitle.trim(), link.trim(), placement, startsOn, endsOn, file))
                app.nav.back()
            } catch (e: Exception) { error = e.message } finally { saving = false }
        }
    }

    FormPage(
        title = if (id == null) "Add banner" else "Edit banner",
        subtitle = "Best size 1200 × 675 (16:9)",
        bottom = { GradientButton("Save banner", onClick = { save() }, loading = saving, icon = Icons.Rounded.Check, modifier = Modifier.fillMaxWidth()) },
    ) {
        if (error != null) MessageBanner(error ?: "", Ems.Red, Ems.RedSoft, Icons.Rounded.ErrorOutline)
        EmsCard { PhotoPicker("Banner image", image, existing?.image?.ifBlank { null }, required = id == null) { image = it } }
        EmsCard {
            EmsTextField(title, { title = it }, "Title (optional)", leading = Icons.Rounded.Title)
            Spacer(Modifier.height(10.dp))
            EmsTextField(subtitle, { subtitle = it }, "Subtitle (optional)")
            Spacer(Modifier.height(10.dp))
            EmsTextField(link, { link = it }, "Open link on tap (https://…)", leading = Icons.Rounded.Link)
            Spacer(Modifier.height(10.dp))
            DropdownField("Show on", placement, placements.map { it.first }, Icons.Rounded.PhotoLibrary, Modifier.fillMaxWidth(),
                display = { key -> placements.firstOrNull { it.first == key }?.second ?: key }) { placement = it }
        }
        EmsCard {
            Text("Schedule (optional)", style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
            Text("Good for Eid / event banners - hidden automatically after the end date.", color = Ems.Muted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField("Show from", startsOn, Modifier.weight(1f), Icons.Rounded.Event, clearable = true) { startsOn = it }
                DateField("Show until", endsOn, Modifier.weight(1f), Icons.Rounded.EventBusy, clearable = true) { endsOn = it }
            }
        }
    }
}
