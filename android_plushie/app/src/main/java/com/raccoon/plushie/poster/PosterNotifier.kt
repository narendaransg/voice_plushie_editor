package com.raccoon.plushie.poster

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.raccoon.plushie.R
import com.raccoon.plushie.nav.DeepLinks
import com.raccoon.plushie.update.UpdateChecker
import kotlinx.coroutines.runBlocking
import java.util.Calendar

/**
 * Every poster the creator publishes reaches her as a notification, and so does every new version.
 *
 * - The feed is checked at most every [CHECK_EVERY_MS] from whichever background service is alive
 *   (pet care tick, app-time watch). With GitHub's own ~5-minute cache, a poster arrives 5–10 minutes after the push.
 * - Each poster and each version is notified once. Several new posters each get their own notification.
 * - Quiet hours 23:00–07:00 (it arrives at 07:00), unless the poster says "notify_anytime" (make_poster.py --anytime).
 * - Never during a focus block; it waits until the block ends.
 * - Posters already seen in the app are not notified again ([markSeen]).
 * - On the very first check after install, existing posters are marked seen instead of notified.
 * - Own notification channel ("Creator posters"), so it can be switched off on its own.
 */
object PosterNotifier {
    private const val CHANNEL_ID = "save_room_posters"
    private const val PREFS = "save_room_poster_notify"
    private const val KEY_LAST_CHECK = "last_check_ms"
    private const val KEY_NOTIFIED = "notified_ids"
    private const val KEY_SEEDED = "seeded"
    private const val KEY_VERSION = "notified_version"
    private const val CHECK_EVERY_MS = 5 * 60 * 1000L
    private const val UPDATE_NOTIF_ID = 7739

    @Volatile private var lastCheckMs = 0L
    @Volatile private var running = false

    /** Cheap to call often: it only goes online every [CHECK_EVERY_MS]. */
    fun maybeCheck(context: Context, focusRunning: Boolean) {
        if (focusRunning || running) return
        val now = System.currentTimeMillis()
        if (now - lastCheckMs < CHECK_EVERY_MS) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        lastCheckMs = maxOf(lastCheckMs, prefs.getLong(KEY_LAST_CHECK, 0L))
        if (now - lastCheckMs < CHECK_EVERY_MS) return
        lastCheckMs = now
        prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
        val app = context.applicationContext
        running = true
        Thread {
            try {
                check(app)
            } finally {
                running = false
            }
        }.start()
    }

    /** The app showed this poster on screen: don't notify it later. */
    fun markSeen(context: Context, posterId: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val notified = prefs.getStringSet(KEY_NOTIFIED, emptySet()).orEmpty()
        if (posterId !in notified) prefs.edit().putStringSet(KEY_NOTIFIED, (notified + posterId).toList().takeLast(300).toSet()).apply()
    }

    /** The app showed the update card for this version: don't notify it later. */
    fun markVersionSeen(context: Context, versionCode: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(KEY_VERSION, 0L) < versionCode) prefs.edit().putLong(KEY_VERSION, versionCode).apply()
    }

    private fun quietNow(): Boolean {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return h >= 23 || h < 7
    }

    private fun check(app: Context) {
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val installed = UpdateChecker.installedVersionCode(app).toInt()
        val posters = runCatching { runBlocking { RemotePosterRepository.fetchFeedPosters(app, installed) } }.getOrNull() ?: return
        val notified = prefs.getStringSet(KEY_NOTIFIED, emptySet()).orEmpty()

        if (!prefs.getBoolean(KEY_SEEDED, false)) {
            prefs.edit()
                .putStringSet(KEY_NOTIFIED, notified + posters.map { it.posterId })
                .putBoolean(KEY_SEEDED, true)
                .apply()
        } else {
            val quiet = quietNow()
            val fresh = posters.filter { it.posterId !in notified && (!quiet || it.notifyAnytime) }
                .take(3)
                .reversed()                        // feed is newest first: notify oldest first
            if (fresh.isNotEmpty()) {
                prefs.edit().putStringSet(KEY_NOTIFIED, (notified + fresh.map { it.posterId }).toList().takeLast(300).toSet()).apply()
                fresh.forEach { showPoster(app, it) }
            }
        }

        // A new version on the feed: once per version, outside quiet hours
        if (!quietNow()) {
            val update = runCatching { runBlocking { UpdateChecker.check(app) } }.getOrNull()
            if (update != null && prefs.getLong(KEY_VERSION, 0L) < update.versionCode) {
                prefs.edit().putLong(KEY_VERSION, update.versionCode).apply()
                show(
                    app, UPDATE_NOTIF_ID, "Update ${update.versionName} is ready",
                    update.notes.ifBlank { "Open the app and tap Download on the home screen. Your progress stays." },
                    "NEW VERSION", "HOME", "update", R.drawable.ic_stat_poster
                )
            }
        }
    }

    private fun showPoster(context: Context, p: SaveRoomPoster) =
        show(context, 7740 + (p.posterId.hashCode() and 0xFFF), p.title, p.message, p.badgeTag,
            p.targetSection.ifBlank { "HOME" }, "poster", R.drawable.ic_stat_poster)

    private fun show(context: Context, id: Int, title: String, text: String, sub: String, section: String, highlight: String, icon: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Creator posters", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Messages and update news from the creator."
                }
            )
        }
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setSubText(sub)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(DeepLinks.pending(context, id, section, highlight))
            .build()
        runCatching { nm.notify(id, n) }
    }
}
