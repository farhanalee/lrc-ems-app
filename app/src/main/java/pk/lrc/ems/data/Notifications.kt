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

        // ---- leaves ----
        val seen = prefs.getStringSet("leave_keys", null)
        val keys = feed.leaves.map { it.key }.filter { it.isNotBlank() }
        if (seen == null) {
            edit.putStringSet("leave_keys", keys.toSet())
        } else if (keys.isNotEmpty()) {
            val fresh = feed.leaves.filter { it.key.isNotBlank() && it.key !in seen }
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
            Notifier.show(
                context, ID_UPDATE, Notifier.CH_UPDATE, "Update available: version ${app.versionName}",
                app.notes.ifBlank { "Tap to open the app and update." }, "update",
            )
            edit.putInt("update_notified", app.versionCode)
        }
        edit.apply()
    }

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
