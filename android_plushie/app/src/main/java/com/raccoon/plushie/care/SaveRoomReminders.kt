package com.raccoon.plushie.care

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.raccoon.plushie.data.PlushieState
import com.raccoon.plushie.nav.DeepLinks
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Gentle reminders: mystery box, streak and garden. Each fires at most once a day,
 * only between 10:00 and 21:30, and never while a focus block is running.
 */
object SaveRoomReminders {
    private const val CHANNEL_ID = "save_room_reminders"
    private const val PREFS = "save_room_reminders"
    private const val ID_BOX = 7720
    private const val ID_STREAK = 7721
    private const val ID_GARDEN = 7722

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    fun check(context: Context, s: PlushieState) {
        if (!s.careAlertsEnabled || s.isTimerRunning) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val cal = Calendar.getInstance()
        val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        if (minutes < 10 * 60 || minutes > 21 * 60 + 30) return   // quiet hours
        val today = todayKey()

        // Mystery box still sealed in the evening
        if (minutes >= 17 * 60 && s.lastMysteryBoxDayKey != today) {
            fireOnce(context, "box", today, ID_BOX, "Your Mystery Box is still sealed",
                "Today's drop is waiting in the Save Room.", "HOME", "box")
        }
        // No focus block yet today, later in the evening
        if (minutes >= 19 * 60 && s.blocksTodayKey != today) {
            fireOnce(context, "streak", today, ID_STREAK, "Keep the streak alive",
                "One short block before the day ends. Even 15 minutes counts.", "HOME", "streak")
        }
        // Full garden ready to sell
        if (s.allNineMature) {
            fireOnce(context, "garden", today, ID_GARDEN, "Your 3x3 garden is ready",
                "All nine trees are mature. Sell the harvest for FP, herbs and a spray.", "SANCTUARY", "garden")
        }
    }

    private fun fireOnce(
        context: Context, key: String, today: String, id: Int,
        title: String, text: String, section: String, highlight: String
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(key, "") == today) return
        prefs.edit().putString(key, today).apply()
        ensureChannel(context)
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.star_on)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(DeepLinks.pending(context, id, section, highlight))
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(id, n)
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Save Room reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Mystery box, streak and garden reminders. Once a day each, 10:00–21:30."
                }
            )
        }
    }
}
