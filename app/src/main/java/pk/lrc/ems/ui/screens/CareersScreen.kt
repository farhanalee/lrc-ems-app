package pk.lrc.ems.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.WorkHistory
import androidx.compose.material.icons.rounded.WorkOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import pk.lrc.ems.data.Careers
import pk.lrc.ems.data.Job
import pk.lrc.ems.data.JobList
import pk.lrc.ems.ui.LocalRefresh
import pk.lrc.ems.ui.Screen
import pk.lrc.ems.ui.app
import pk.lrc.ems.ui.components.ClayButton
import pk.lrc.ems.ui.components.EmptyState
import pk.lrc.ems.ui.components.EmsCard
import pk.lrc.ems.ui.components.ErrorState
import pk.lrc.ems.ui.components.GradientButton
import pk.lrc.ems.ui.components.HeroHeader
import pk.lrc.ems.ui.components.HeroSearchField
import pk.lrc.ems.ui.components.LoadingBlock
import pk.lrc.ems.ui.components.Pill
import pk.lrc.ems.ui.components.clayPage
import pk.lrc.ems.ui.theme.Ems
import pk.lrc.ems.ui.theme.clay

/* ---------------- list ---------------- */

@Composable
fun CareersScreen() {
    val app = app()
    var query by rememberSaveable { mutableStateOf("") }
    var data by remember { mutableStateOf(Careers.cached) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }

    val q = query.trim()
    LaunchedEffect(q, retry, LocalRefresh.current) {
        error = null
        if (q.isNotEmpty()) delay(350)
        loading = true
        try {
            data = Careers.jobs(q)
        } catch (e: Exception) {
            error = e.message
        } finally {
            loading = false
        }
    }

    val d = data
    LazyColumn(Modifier.fillMaxSize().clayPage(), contentPadding = PaddingValues(bottom = 60.dp)) {
        item {
            HeroHeader(
                "Careers at LRC",
                d?.let { "${it.jobs.size} open job${if (it.jobs.size == 1) "" else "s"}${if (it.seats > 0) " · ${it.seats} vacancies" else ""}" } ?: "Job openings · apply online",
                Icons.Rounded.Work,
                onBack = { app.nav.back() },
            ) {
                HeroSearchField(value = query, onValueChange = { query = it }, placeholder = "Search job, department or city…", loading = loading)
            }
        }
        when {
            error != null && d == null -> item { ErrorState(error ?: "", onRetry = { retry++ }) }
            d == null -> item { LoadingBlock("Loading job openings…") }
            d.jobs.isEmpty() -> item {
                EmptyState(
                    Icons.Rounded.WorkOff,
                    if (q.isNotEmpty()) "No matching jobs" else "No open positions right now",
                    if (q.isNotEmpty()) "Try another word, e.g. TBO, Toll, Karachi." else "New openings appear here as soon as HR posts them - you will also get a notification.",
                )
            }
            else -> {
                if (q.isEmpty()) item { IntroCard(d) }
                items(d.jobs, key = { it.id }) { j ->
                    JobCard(j, Modifier.padding(horizontal = 16.dp, vertical = 7.dp)) { app.open(Screen.JobView(j.id)) }
                }
            }
        }
    }
}

@Composable
private fun IntroCard(d: JobList) {
    val b = d.brand ?: return
    if (b.heroTitle.isBlank() && b.heroText.isBlank()) return
    Column(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 6.dp).fillMaxWidth().clay(Ems.VioletSoft, 22.dp, depth = 6.dp).padding(16.dp)) {
        if (b.heroTitle.isNotBlank()) Text(b.heroTitle, color = Ems.Violet, fontWeight = FontWeight.Black, fontSize = 16.sp)
        if (b.heroText.isNotBlank()) Text(b.heroText, color = Ems.Ink2, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

private fun deadlineText(j: Job): String? = when (val d = j.daysLeft) {
    null -> null
    in Int.MIN_VALUE..-1 -> "Closed"
    0 -> "Last day today"
    1 -> "1 day left"
    else -> "$d days left"
}

@Composable
private fun JobCard(j: Job, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    EmsCard(modifier = modifier.fillMaxWidth(), onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (j.jobType.isNotBlank()) Pill(j.jobType, Ems.Blue, Ems.BlueSoft)
            Spacer(Modifier.weight(1f))
            deadlineText(j)?.let {
                val urgent = (j.daysLeft ?: 99) <= 3
                Pill(it, if (urgent) Ems.Red else Ems.Amber, if (urgent) Ems.RedSoft else Ems.AmberSoft, Icons.Rounded.Timer)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(j.title, style = MaterialTheme.typography.titleLarge, color = Ems.Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(6.dp))
        Meta(j)
        if (j.description.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(j.description.replace(Regex("\\s+"), " ").trim(), color = Ems.Muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ems.BlueSoft).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("View details & apply", color = Ems.Blue, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Ems.Blue, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Meta(j: Job) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (j.department.isNotBlank()) MetaItem(Icons.Rounded.Apartment, j.department)
        if (j.location.isNotBlank()) MetaItem(Icons.Rounded.LocationOn, j.location)
        MetaItem(Icons.Rounded.Groups, "${j.positions} vacanc${if (j.positions == 1) "y" else "ies"}")
    }
}

@Composable
private fun MetaItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Ems.Muted, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, color = Ems.Ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/* ---------------- detail ---------------- */

@Composable
fun JobViewScreen(id: Int) {
    val app = app()
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    var job by remember(id) { mutableStateOf(Careers.cached?.jobs?.firstOrNull { it.id == id }) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(id, retry, LocalRefresh.current) {
        error = null
        try { job = Careers.job(id) } catch (e: Exception) { if (job == null) error = e.message }
    }

    fun share(j: Job) {
        val text = buildString {
            append("Job opening at LRC: ${j.title}\n")
            if (j.location.isNotBlank()) append("Location: ${j.location}\n")
            if (j.lastDate.isNotBlank()) append("Apply by: ${prettyDate(j.lastDate)}\n")
            append("Apply online: ${j.shareUrl}")
        }
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, "Share job").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    val j = job
    Box(Modifier.fillMaxSize().clayPage()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 140.dp)) {
            item {
                HeroHeader(j?.title ?: "Job details", j?.let { listOf(it.department, it.location).filter { s -> s.isNotBlank() }.joinToString(" · ").ifBlank { it.jobType } } ?: "", Icons.Rounded.Work, onBack = { app.nav.back() }) {
                    if (j != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (j.jobType.isNotBlank()) Pill(j.jobType, Color.White, Color(0x33FFFFFF))
                            Pill("${j.positions} vacanc${if (j.positions == 1) "y" else "ies"}", Color.White, Color(0x33FFFFFF))
                            deadlineText(j)?.let { Pill(it, Color.White, Color(0x33FFFFFF), Icons.Rounded.Timer) }
                        }
                    }
                }
            }
            when {
                error != null -> item { ErrorState(error ?: "", onRetry = { retry++ }) }
                j == null -> item { LoadingBlock("Loading job…") }
                else -> {
                    item {
                        EmsCard(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp).fillMaxWidth()) {
                            Fact(Icons.Rounded.Apartment, "Department", j.department)
                            Fact(Icons.Rounded.LocationOn, "Location", j.location)
                            Fact(Icons.Rounded.School, "Qualification", j.qualification)
                            Fact(Icons.Rounded.WorkHistory, "Experience", j.experience)
                            Fact(Icons.Rounded.Event, "Last date to apply", if (j.lastDate.isBlank()) "Open until filled" else prettyDate(j.lastDate))
                            Fact(Icons.Rounded.Event, "Posted", prettyDate(j.createdAt))
                        }
                    }
                    if (j.description.isNotBlank()) item { TextBlock("About the job", j.description) }
                    if (j.requirements.isNotBlank()) item { TextBlock("Requirements", j.requirements) }
                    item {
                        Text(
                            "Apply online: fill your name, CNIC, mobile and address, and upload your CV (PDF / Word, max 5 MB). You get a reference number after applying.",
                            color = Ems.Muted, fontSize = 12.sp, lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                        )
                    }
                }
            }
        }
        if (j != null) {
            Row(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ClayButton("Share", { share(j) }, Modifier.weight(1f), icon = Icons.Rounded.Share)
                GradientButton(
                    if (j.open) "Apply Now" else "Applications closed",
                    onClick = { if (j.open) runCatching { uri.openUri(j.applyUrl) } },
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    modifier = Modifier.weight(1.6f),
                )
            }
        }
    }
}

@Composable
private fun Fact(icon: ImageVector, label: String, value: String) {
    if (value.isBlank()) return
    pk.lrc.ems.ui.components.InfoRow(label, value, icon)
}

@Composable
private fun TextBlock(title: String, body: String) {
    EmsCard(Modifier.padding(horizontal = 16.dp).padding(top = 14.dp).fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Ems.Ink)
        Spacer(Modifier.height(8.dp))
        body.trim().lines().forEach { line ->
            val t = line.trim()
            if (t.isEmpty()) Spacer(Modifier.height(6.dp))
            else if (t.startsWith("-") || t.startsWith("•") || t.startsWith("*")) {
                Row(Modifier.padding(vertical = 2.dp)) {
                    Text("•", color = Ems.Blue, fontWeight = FontWeight.Black, modifier = Modifier.width(16.dp))
                    Text(t.trimStart('-', '•', '*', ' '), color = Ems.Ink2, fontSize = 14.sp, lineHeight = 20.sp)
                }
            } else Text(t, color = Ems.Ink2, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}
