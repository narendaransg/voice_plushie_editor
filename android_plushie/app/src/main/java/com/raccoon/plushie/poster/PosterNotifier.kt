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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * New creator posters also arrive as a notification: the feed is checked at most every 3 hours,
 * each poster is notified once, at most one poster notification a day, only 10:00–21:30.
 * It has its own notification channel ("Creator posters"), so it can be switched off on its own.
 */
object PosterNotifier {
    private const val CHANNEL_ID = "save_room_posters"
    private const val PREFS = "save_room_poster_notify"
    private const val KEY_LAST_CHECK = "last_check_ms"
    private const val KEY_NOTIFIED = "notified_ids"
    private const val KEY_LAST_DAY = "last_notify_day"
    private const val CHECK_EVERY_MS = 3 * 60 * 60 * 1000L
    private const val NOTIF_ID = 7730

    fun maybeCheck(context: Context, minutesOfDay: Int) {
        if (minutesOfDay < 10 * 60 || minutesOfDay > 21 * 60 + 30) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        if (prefs.getString(KEY_LAST_DAY, "") == today) return
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(KEY_LAST_CHECK, 0L) < CHECK_EVERY_MS) return
        prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
        val app = context.applicationContext
        Thread {
            val posters = runCatching {
                runBlocking { RemotePosterRepository.fetchFeedPosters(app, UpdateChecker.installedVersionCode(app).toInt()) }
            }.getOrDefault(emptyList())
            val notified = prefs.getStringSet(KEY_NOTIFIED, emptySet()).orEmpty()
            val p = posters.firstOrNull { it.posterId !in notified } ?: return@Thread
            prefs.edit()
                .putStringSet(KEY_NOTIFIED, (notified + p.posterId).toList().takeLast(200).toSet())
                .putString(KEY_LAST_DAY, today)
                .apply()
            show(app, p)
        }.start()
    }

    private fun show(context: Context, p: SaveRoomPoster) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Creator posters", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "New posters from the creator. At most one a day."
                }
            )
        }
        val section = p.targetSection.ifBlank { "HOME" }
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_poster)
            .setContentTitle(p.title)
            .setContentText(p.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(p.message))
            .setSubText(p.badgeTag)
            .setAutoCancel(true)
            .setContentIntent(DeepLinks.pending(context, NOTIF_ID, section, "poster"))
            .build()
        runCatching { nm.notify(NOTIF_ID, n) }
    }
}
