package com.raccoon.plushie.care

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.raccoon.plushie.R
import com.raccoon.plushie.data.PlushieState
import com.raccoon.plushie.event.OutbreakOps
import com.raccoon.plushie.focus.FocusLog
import com.raccoon.plushie.nav.DeepLinks
import com.raccoon.plushie.poster.PosterNotifier
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Gentle reminders, never while a focus block is running:
 * - meal time (once per meal, 08:00–22:00), the Outbreak Ops morning alert (from 08:00),
 *   the Sunday-evening weekly focus report, and new creator posters (PosterNotifier);
 * - crate, streak and garden: once a day each, only between 10:00 and 21:30.
 */
object SaveRoomReminders {
    private const val CHANNEL_ID = "save_room_reminders"
    private const val PREFS = "save_room_reminders"
    private const val ID_BOX = 7720
    private const val ID_STREAK = 7721
    private const val ID_GARDEN = 7722
    private const val ID_MEAL = 7723
    private const val ID_EVENT = 7724
    private const val ID_WEEKLY = 7725

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    fun check(context: Context, s: PlushieState) {
        PosterNotifier.maybeCheck(context, s.isTimerRunning)       // creator posters: independent of reminder settings
        if (!s.careAlertsEnabled || s.isTimerRunning) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val cal = Calendar.getInstance()
        val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val today = todayKey()
        val now = System.currentTimeMillis()
        val salt = PetMeals.salt(context)

        // Meal time: once per meal
        val due = PetMeals.status(s, now, salt).dueIndex
        if (due != null && minutes in 8 * 60..22 * 60) {
            fireOnce(context, "meal$due", today, ID_MEAL, "${PetMeals.NAMES[due]} time",
                "Your pet is hungry. Feed it in the Sanctuary.", "SANCTUARY", "pet")
        }
        // Outbreak Ops: the morning of the surprise day
        if (minutes >= 8 * 60 && minutes <= 21 * 60 + 30 && OutbreakOps.isLive(now, salt)) {
            fireOnce(context, "event", today, ID_EVENT, "${OutbreakOps.NAME} is live",
                "Today only: 1.5× FP and +1 herb on every block, a supply drop, and a badge for ${OutbreakOps.BADGE_BLOCKS} blocks.",
                "HOME", "event", R.drawable.ic_stat_event)
        }
        // Sunday evening: this week's focus
        if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY && minutes >= 19 * 60 && minutes <= 21 * 60 + 30) {
            val days = FocusLog.lastDays(s, 7)
            val total = days.sum()
            val labels = FocusLog.lastDayLabels(7)
            val bestI = days.indices.maxByOrNull { days[it] } ?: 0
            val text = if (total == 0) "No focus blocks this week. A fresh week starts tomorrow: one 15-minute block is a great start."
                else "This week: ${FocusLog.label(total)} focused. Best day: ${labels[bestI]} (${FocusLog.label(days[bestI])}). u got this!!!"
            fireOnce(context, "weekly", today, ID_WEEKLY, "Your week in the Save Room", text, "REELS_FRIENDS", "stats")
        }

        if (minutes < 10 * 60 || minutes > 21 * 60 + 30) return   // quiet hours for the rest

        // Mystery box still sealed in the evening
        if (minutes >= 17 * 60 && s.lastMysteryBoxDayKey != today) {
            fireOnce(context, "box", today, ID_BOX, "Your daily crate is still sealed",
                "Something is inside. Open it to find out what.", "HOME", "box")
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
        title: String, text: String, section: String, highlight: String,
        icon: Int = android.R.drawable.star_on
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(key, "") == today) return
        prefs.edit().putString(key, today).apply()
        ensureChannel(context)
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(icon)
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
                    description = "Meal times, Outbreak Ops, the weekly report, and crate, streak and garden reminders."
                }
            )
        }
    }
}
