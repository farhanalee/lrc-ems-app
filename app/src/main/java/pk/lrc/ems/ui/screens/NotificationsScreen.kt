package pk.lrc.ems.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import pk.lrc.ems.data.Inbox
import pk.lrc.ems.data.InboxItem
import pk.lrc.ems.ui.AppState
import pk.lrc.ems.ui.Screen
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.components.EmployeePhoto
import pk.lrc.ems.ui.components.EmptyState
import pk.lrc.ems.ui.components.HeroHeader
import pk.lrc.ems.ui.components.clayPage
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.theme.ThemeMode
import pk.lrc.ems.ui.theme.clay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/* ---------------- helpers ---------------- */

private data class Kind(val icon: ImageVector, val color: Color)

private fun kindOf(type: String): Kind = when (type) {
    "leave" -> Kind(Icons.Rounded.Event, Color(0xFF00A86F))
    "vehicle" -> Kind(Icons.Rounded.DirectionsCar, Color(0xFF4F5BFF))
    "job" -> Kind(Icons.Rounded.Work, Color(0xFFFF7A1A))
    "update" -> Kind(Icons.Rounded.SystemUpdate, Color(0xFF8B3DFF))
    else -> Kind(Icons.Rounded.Campaign, Color(0xFFE0399A))
}

/** "Just now", "5m", "3h", "2d", "12 Dec" - like Facebook. */
internal fun timeAgo(time: Long, now: Long = System.currentTimeMillis()): String {
    val s = ((now - time) / 1000).coerceAtLeast(0)
    return when {
        s < 60 -> "Just now"
        s < 3600 -> "${s / 60}m"
        s < 86_400 -> "${s / 3600}h"
        s < 7 * 86_400 -> "${s / 86_400}d"
        else -> SimpleDateFormat("d MMM", Locale.ENGLISH).format(Date(time))
    }
}

/** Opens what a notification is about and marks it read. */
internal fun openInboxItem(app: AppState, context: android.content.Context, item: InboxItem, openLink: (String) -> Unit) {
    Inbox.markRead(context, item.id)
    val o = item.open
    when {
        o.startsWith("job:") -> o.removePrefix("job:").toIntOrNull()?.let { app.open(Screen.JobView(it)) } ?: app.open(Screen.Careers)
        o.startsWith("leave:") -> app.open(Screen.LeaveOf(o.removePrefix("leave:")))
        o == "careers" -> app.open(Screen.Careers)
        o == "leaves" -> app.open(Screen.LeaveSearch)
        o == "vehicles" -> if (app.can("vehicles_view")) app.open(Screen.Vehicles()) else app.open(Screen.VehicleSearch)
        o == "update" -> pk.lrc.ems.ui.components.LaunchRequest.open = "update"
        o == "link" && item.link.isNotBlank() -> openLink(item.link)
        else -> { }
    }
}

/* ---------------- screen ---------------- */

@Composable
fun NotificationsScreen() {
    val app = app()
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val items by Inbox.items.collectAsState()
    val unread by Inbox.unread.collectAsState()
    var onlyUnread by rememberSaveable { mutableStateOf(false) }
    // refresh "5m ago" labels every minute
    var tick by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        Inbox.load(context, force = true)
        while (true) { delay(60_000); tick = System.currentTimeMillis() }
    }

    val shown = if (onlyUnread) items.filter { !it.read } else items
    val fresh = shown.filter { !it.read }
    val earlier = shown.filter { it.read }

    LazyColumn(Modifier.fillMaxSize().clayPage(), contentPadding = PaddingValues(bottom = 40.dp)) {
        item {
            HeroHeader(
                "Notifications",
                if (unread > 0) "$unread new · leaves, vehicles, jobs & office messages" else "You're all caught up",
                Icons.Rounded.NotificationsActive,
                onBack = { app.nav.back() },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Chip("All", !onlyUnread) { onlyUnread = false }
                    Chip(if (unread > 0) "Unread ($unread)" else "Unread", onlyUnread) { onlyUnread = true }
                    Spacer(Modifier.weight(1f))
                    if (unread > 0) {
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(Color(0x33FFFFFF)).clickable { Inbox.markAllRead(context) }.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.DoneAll, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Mark all read", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (shown.isEmpty()) {
            item {
                EmptyState(
                    Icons.Rounded.NotificationsNone,
                    if (onlyUnread) "No unread notifications" else "No notifications yet",
                    "New leaves, new vehicles, job openings and office messages will appear here.",
                )
            }
        }
        if (fresh.isNotEmpty()) {
            item { SectionLabel("New") }
            items(fresh, key = { it.id }) { n ->
                NotificationRow(n, tick, onOpen = { openInboxItem(app, context, n) { runCatching { uri.openUri(it) } } }) { Inbox.remove(context, n.id) }
            }
        }
        if (earlier.isNotEmpty()) {
            item { SectionLabel("Earlier") }
            items(earlier, key = { it.id }) { n ->
                NotificationRow(n, tick, onOpen = { openInboxItem(app, context, n) { runCatching { uri.openUri(it) } } }) { Inbox.remove(context, n.id) }
            }
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(if (selected) Color.White else Color(0x33FFFFFF)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, color = if (selected) Color(0xFF4F5BFF) else Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = Ems.Ink, fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 6.dp))
}

/** Round picture (employee photo for leaves, coloured icon otherwise) + small type badge, like Facebook. */
@Composable
internal fun NotificationAvatar(n: InboxItem, size: Dp = 56.dp) {
    val k = kindOf(n.type)
    Box(Modifier.size(size + 4.dp)) {
        if (n.type == "leave" && n.name.isNotBlank()) {
            EmployeePhoto(n.name, n.photo.ifBlank { null }, size = size, zoom = false)
        } else {
            Box(Modifier.size(size).clip(CircleShape).background(k.color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(k.icon, null, tint = k.color, modifier = Modifier.size(size * 0.48f))
            }
        }
        Box(
            Modifier.align(Alignment.BottomEnd).size(size * 0.42f).clip(CircleShape).background(Ems.Card).padding(2.dp).clip(CircleShape).background(k.color),
            contentAlignment = Alignment.Center,
        ) { Icon(k.icon, null, tint = Color.White, modifier = Modifier.size(size * 0.24f)) }
    }
}

@Composable
private fun NotificationRow(n: InboxItem, now: Long, onOpen: () -> Unit, onRemove: () -> Unit) {
    val unreadBg = if (ThemeMode.dark) Color(0xFF1F2A66) else Color(0xFFE7F0FF)
    Row(
        Modifier
            .padding(horizontal = 10.dp, vertical = 3.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (n.read) (if (ThemeMode.dark) Color(0xFF1B2052) else Color.White) else unreadBg)
            .clickable(onClick = onOpen)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NotificationAvatar(n)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(n.title, color = Ems.Ink, fontWeight = if (n.read) FontWeight.SemiBold else FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 19.sp)
            if (n.body.isNotBlank()) Text(n.body, color = Ems.Ink2, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
            Spacer(Modifier.height(3.dp))
            Text(timeAgo(n.time, now), color = if (n.read) Ems.Muted else Color(0xFF1877F2), fontSize = 12.sp, fontWeight = if (n.read) FontWeight.Normal else FontWeight.Bold)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, "Remove", tint = Ems.Muted, modifier = Modifier.size(16.dp))
            }
            if (!n.read) Box(Modifier.padding(top = 4.dp).size(11.dp).clip(CircleShape).background(Color(0xFF1877F2)))
        }
    }
}

/* ---------------- slide-down pop-up while the app is open ---------------- */

/**
 * When something new arrives while the app is on screen, a card slides down from the top
 * (photo, title, text, "Just now") for 5 seconds - tap to open it, swipe up to dismiss.
 */
@Composable
fun BoxScope.InboxPopup() {
    val app = app()
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val item by Inbox.popup.collectAsState()
    var shown by remember { mutableStateOf<InboxItem?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(item) {
        val n = item ?: return@LaunchedEffect
        // do not pop up on top of the list that already shows it
        if (app.nav.current == Screen.Notifications) { Inbox.popup.value = null; return@LaunchedEffect }
        shown = n
        visible = true
        delay(5_000)
        visible = false
        delay(400)
        if (Inbox.popup.value == n) Inbox.popup.value = null
    }
    AnimatedVisibility(
        visible = visible && shown != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter),
    ) {
        val n = shown ?: return@AnimatedVisibility
        Row(
            Modifier
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x553B2DB8), spotColor = Color(0x553B2DB8))
                .clip(RoundedCornerShape(24.dp))
                .background(if (ThemeMode.dark) Color(0xFF1B2052) else Color.White)
                .border(1.dp, Ems.Line, RoundedCornerShape(24.dp))
                .pointerInput(n.id) { detectVerticalDragGestures { _, drag -> if (drag < -8) visible = false } }
                .clickable {
                    visible = false
                    openInboxItem(app, context, n) { runCatching { uri.openUri(it) } }
                }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NotificationAvatar(n, size = 46.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(n.title, color = Ems.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (n.body.isNotBlank()) Text(n.body, color = Ems.Ink2, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Just now · tap to open", color = Color(0xFF1877F2), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = { visible = false }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, "Close", tint = Ems.Muted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** On opening the app: "You have N new notifications" banner if there are unread ones. */
@Composable
fun BoxScope.UnreadOnOpenBanner() {
    val app = app()
    val unread by Inbox.unread.collectAsState()
    var visible by remember { mutableStateOf(false) }
    var count by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        delay(1_200) // let the inbox load and the first check run
        count = Inbox.unread.value
        if (count > 0 && Inbox.popup.value == null) {
            visible = true
            delay(6_000)
            visible = false
        }
    }
    LaunchedEffect(unread) { if (unread == 0) visible = false }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter),
    ) {
        Row(
            Modifier
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clay(Color(0xFF1877F2), 24.dp, depth = 16.dp)
                .clickable { visible = false; app.open(Screen.Notifications) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.NotificationsActive, null, tint = Color.White, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("You have $count new notification${if (count == 1) "" else "s"}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                Text("Tap to see them", color = Color(0xDDFFFFFF), fontSize = 12.sp)
            }
            IconButton(onClick = { visible = false }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
