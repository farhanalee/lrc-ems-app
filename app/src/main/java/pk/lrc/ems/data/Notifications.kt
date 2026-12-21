package pk.lrc.ems.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pk.lrc.ems.BuildConfig
import pk.lrc.ems.MainActivity
import pk.lrc.ems.R
import java.util.concurrent.TimeUnit

/** Shows phone notifications (new leave, new vehicle, app update). */
object Notifier {
    const val CH_ACTIVITY = "ems_activity"
    const val CH_UPDATE = "ems_update"
    const val CH_NEWS = "ems_news"
    const val EXTRA_OPEN = "open"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_ACTIVITY, "New leaves & vehicles", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "A new leave entry or a new vehicle was added"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_UPDATE, "App updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A new version of the LRC EMS app is available"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_NEWS, "Announcements", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Messages sent by the office from the EMS portal"
            },
        )
    }

    fun allowed(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** @param open which screen the tap opens: "leaves", "vehicles" or "update". */
    fun show(
        context: Context, id: Int, channel: String, title: String, text: String, open: String,
        lines: List<String> = emptyList(), link: String? = null,
    ) {
        if (!allowed(context)) return
        // app is open: the in-app pop-up (Facebook style) shows it instead of a phone notification
        if (Inbox.foreground && channel != CH_UPDATE) return
        val intent = if (!link.isNullOrBlank() && (link.startsWith("https://") || link.startsWith("http://"))) {
            Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN, open)
            }
        }
        val pi = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val b = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_ems)
            .setContentTitle(title)
            .setContentText(text)
            .setColor(0xFF8B3DFF.toInt())
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setPriority(if (channel == CH_UPDATE) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
        if (lines.size > 1) {
            val style = NotificationCompat.InboxStyle().setBigContentTitle(title)
            lines.take(6).forEach { style.addLine(it) }
            if (lines.size > 6) style.setSummaryText("+${lines.size - 6} more")
            b.setStyle(style)
        } else {
            b.setStyle(NotificationCompat.BigTextStyle().bigText(text))
        }
        try {
            NotificationManagerCompat.from(context).notify(id, b.build())
        } catch (e: SecurityException) {
            // permission was taken away
        }
    }
}

/**
 * Compares the server feed with what this phone has already seen and notifies only new items.
 * The very first check just remembers the current items (no flood of old notifications).
 */
object EventChecker {
    private val lock = Mutex()
    private const val ID_LEAVES = 1001
    private const val ID_VEHICLES = 1002
    private const val ID_UPDATE = 1003

    suspend fun check(context: Context) = lock.withLock {
        val prefs = context.getSharedPreferences("ems_notify", Context.MODE_PRIVATE)
        if (Api.token == null) SessionStore(context).load()?.let { Api.token = it.first }
        val feed = try { Api.notifyFeed() } catch (e: Exception) { return@withLock }
        val edit = prefs.edit()
        val now = System.currentTimeMillis()
        val inbox = mutableListOf<InboxItem>()
        Inbox.load(context)
        feed.leaves.forEach { EmployeePhotos.remember(it.name, it.photo) }
        fun leaveItem(l: FeedLeave, time: Long, read: Boolean): InboxItem {
            val dates = listOf(l.from, l.to).filter { it.isNotBlank() }.distinct().joinToString(" → ")
            return InboxItem(
                "leave:${l.key}", "leave", "${l.name} is going on leave",
                listOf(l.designation, dates, l.reason).filter { it.isNotBlank() }.joinToString(" · "),
                time, "leave:${l.name}", photo = l.photo.orEmpty(), name = l.name, read = read,
            )
        }

        // ---- leaves ----
        val seen = prefs.getStringSet("leave_keys", null)
        val keys = feed.leaves.map { it.key }.filter { it.isNotBlank() }
        if (seen == null) {
            edit.putStringSet("leave_keys", keys.toSet())
            // first start: show the current leaves in the list (already read) so it is not empty
            feed.leaves.filter { it.key.isNotBlank() }.take(10).forEachIndexed { i, l -> inbox.add(leaveItem(l, now - (i + 1) * 60_000L, true)) }
        } else if (keys.isNotEmpty()) {
            val fresh = feed.leaves.filter { it.key.isNotBlank() && it.key !in seen }
            fresh.forEachIndexed { i, l -> inbox.add(leaveItem(l, now - i, false)) }
            if (fresh.isNotEmpty()) {
                val one = fresh.first()
                val dates = listOf(one.from, one.to).filter { it.isNotBlank() }.distinct().joinToString(" → ")
                if (fresh.size == 1) {
                    Notifier.show(
                        context, ID_LEAVES, Notifier.CH_ACTIVITY, "New leave: ${one.name}",
                        listOf(one.designation, dates, one.reason).filter { it.isNotBlank() }.joinToString(" · "), "leaves",
                    )
                } else {
                    Notifier.show(
                        context, ID_LEAVES, Notifier.CH_ACTIVITY, "${fresh.size} new leave entries",
                        fresh.joinToString(", ") { it.name }, "leaves",
                        fresh.map { l -> "${l.name} · ${listOf(l.from, l.to).filter { it.isNotBlank() }.distinct().joinToString(" → ")}" },
                    )
                }
            }
            // keep the last 60 keys
            edit.putStringSet("leave_keys", (keys + seen.filter { it !in keys }).take(60).toSet())
        }

        // ---- vehicles (only users who may see them) ----
        val vehicles = feed.vehicles
        if (vehicles != null) {
            val maxId = vehicles.maxOfOrNull { it.id } ?: 0
            val last = prefs.getInt("vehicle_last_id", -1)
            if (last >= 0) {
                val fresh = vehicles.filter { it.id > last }.sortedBy { it.id }
                fresh.forEach { v ->
                    inbox.add(InboxItem("vehicle:${v.id}", "vehicle", "New vehicle added: ${v.vehicleNo}", v.statusText.ifBlank { "Tap to see the vehicle list" }, now - (fresh.size - fresh.indexOf(v)), "vehicles", name = v.vehicleNo))
                }
                if (fresh.size == 1) {
                    val v = fresh.first()
                    Notifier.show(
                        context, ID_VEHICLES, Notifier.CH_ACTIVITY, "New vehicle added: ${v.vehicleNo}",
                        v.statusText.ifBlank { "Tap to see the vehicle list" }, "vehicles",
                    )
                } else if (fresh.size > 1) {
                    Notifier.show(
                        context, ID_VEHICLES, Notifier.CH_ACTIVITY, "${fresh.size} new vehicles added",
                        fresh.joinToString(", ") { it.vehicleNo }, "vehicles",
                        fresh.map { "${it.vehicleNo} · ${it.statusText}" },
                    )
                }
            }
            if (maxId > last) edit.putInt("vehicle_last_id", maxId)
        }

        // ---- messages written in the portal ----
        run {
            val maxMsg = feed.messages.maxOfOrNull { it.id } ?: 0
            val lastMsg = prefs.getInt("msg_last_id", -1)
            if (lastMsg >= 0) {
                feed.messages.filter { it.id > lastMsg }.sortedBy { it.id }.forEach { m ->
                    inbox.add(InboxItem("msg:${m.id}", "message", m.title, m.body, now + m.id % 1000, m.open.ifBlank { "home" }, link = if (m.open == "link") m.link else ""))
                    Notifier.show(
                        context, 2000 + (m.id % 100_000), Notifier.CH_NEWS, m.title, m.body,
                        m.open.ifBlank { "home" }, link = if (m.open == "link") m.link else null,
                    )
                }
            }
            // first check on this phone: remember what exists (0 if nothing yet), notify only newer ones later
            if (lastMsg < 0 || maxMsg > lastMsg) edit.putInt("msg_last_id", maxOf(maxMsg, 0))
        }

        // ---- app update ----
        val app = feed.app
        if (app != null && app.versionCode > BuildConfig.VERSION_CODE && prefs.getInt("update_notified", 0) < app.versionCode) {
            inbox.add(InboxItem("update:${app.versionCode}", "update", "Update available: version ${app.versionName}", app.notes.ifBlank { "Tap to update the app." }, now, "update"))
            Notifier.show(
                context, ID_UPDATE, Notifier.CH_UPDATE, "Update available: version ${app.versionName}",
                app.notes.ifBlank { "Tap to open the app and update." }, "update",
            )
            edit.putInt("update_notified", app.versionCode)
        }
        // ---- job openings (careers.lrcpk.com) - everyone ----
        try {
            val jobs = Careers.jobs().jobs
            val maxJob = jobs.maxOfOrNull { it.id } ?: 0
            val lastJob = prefs.getInt("job_last_id", -1)
            if (lastJob < 0) {
                jobs.take(5).forEachIndexed { i, j -> inbox.add(jobItem(j, now - (i + 20) * 60_000L, true)) }
            } else {
                val fresh = jobs.filter { it.id > lastJob }.sortedBy { it.id }
                fresh.forEach { j -> inbox.add(jobItem(j, now + j.id % 1000, false)) }
                if (fresh.size == 1) {
                    val j = fresh.first()
                    Notifier.show(context, ID_JOBS, Notifier.CH_NEWS, "New job opening: ${j.title}", jobLine(j), "job:${j.id}")
                } else if (fresh.size > 1) {
                    Notifier.show(context, ID_JOBS, Notifier.CH_NEWS, "${fresh.size} new job openings", fresh.joinToString(", ") { it.title }, "careers", fresh.map { "${it.title} · ${jobLine(it)}" })
                }
            }
            if (lastJob < 0 || maxJob > lastJob) edit.putInt("job_last_id", maxOf(maxJob, 0))
        } catch (e: Exception) { }

        edit.apply()
        Inbox.add(context, inbox)
    }

    private const val ID_JOBS = 1004

    private fun jobLine(j: Job) = listOf(j.department, j.location, j.lastDate.takeIf { it.isNotBlank() }?.let { "Apply by $it" } ?: "")
        .filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Tap to see details and apply" }

    private fun jobItem(j: Job, time: Long, read: Boolean) =
        InboxItem("job:${j.id}", "job", "New job opening: ${j.title}", jobLine(j), time, "job:${j.id}", name = j.title, read = read)

    /** Forget vehicle cursor on login / logout so a different user does not get old items. */
    fun resetVehicles(context: Context) {
        context.getSharedPreferences("ems_notify", Context.MODE_PRIVATE).edit().remove("vehicle_last_id").apply()
    }
}

/** Runs in the background (about every 15 minutes, Android's minimum) even when the app is closed. */
class EventWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        EventChecker.check(applicationContext)
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<EventWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("ems_events", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
