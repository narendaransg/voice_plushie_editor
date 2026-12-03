package com.raccoon.plushie.reels

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import com.raccoon.plushie.data.PlushieState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Shared reel-counting rules: daily rollover, per-app counts, cap crossing. */
object ReelsCounter {
    const val PKG_INSTAGRAM = "com.instagram.android"
    const val PKG_YOUTUBE = "com.google.android.youtube"

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun monthKey(day: String) = day.take(7)            // "yyyy-MM"

    private fun yesterdayKey(): String {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(c.time)
    }

    /**
     * New day: yesterday's reels go into the 7-day, weekly and monthly charts, today's counts start
     * at 0, the calendar clears when the month changes, and the streak resets if a day was missed.
     */
    fun rollover(s: PlushieState, today: String = todayKey()): PlushieState {
        if (s.reelsDayKey == today) return s
        val streak = if (s.lastFocusDayKey == today || s.lastFocusDayKey == yesterdayKey()) s.focusStreakDays else 0
        val newMonth = s.calendarMonthKey != monthKey(today)
        val base = s.copy(
            reelsDayKey = today,
            focusStreakDays = streak,
            calendarMonthKey = monthKey(today),
            activeCalendarDays = if (newMonth && s.calendarMonthKey.isNotBlank()) emptySet() else s.activeCalendarDays
        )
        if (s.reelsDayKey.isBlank()) return base
        val y = s.dailyReelsWatched
        val week = s.reelsMonthSeries.ifEmpty { listOf(0) }.toMutableList().apply { this[lastIndex] += y }
        if (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) == Calendar.MONDAY) week.add(0)
        val year = s.reelsYearSeries.ifEmpty { listOf(0) }.toMutableList().apply { this[lastIndex] += y }
        if (monthKey(s.reelsDayKey) != monthKey(today)) year.add(0)
        return base.copy(
            dailyReelsWatched = 0,
            instaReelsToday = 0,
            ytShortsToday = 0,
            estimatedSessionReels = 0,
            reelsDaySeries = (s.reelsDaySeries + 0).takeLast(7),
            reelsMonthSeries = week.takeLast(4),
            reelsYearSeries = year.takeLast(12)
        )
    }

    /** A focus block finished today: extend the streak (once per day) and light today's square. */
    fun recordFocusDay(s: PlushieState, dayOfMonth: Int, today: String = todayKey()): PlushieState {
        val streak = when (s.lastFocusDayKey) {
            today -> s.focusStreakDays
            yesterdayKey() -> s.focusStreakDays + 1
            else -> 1
        }
        return s.copy(lastFocusDayKey = today, focusStreakDays = streak, activeCalendarDays = s.activeCalendarDays + dayOfMonth)
    }

    /** Adds [n] reels for [pkg]. Returns the new state and whether this crossed the daily cap. */
    fun add(s0: PlushieState, pkg: String, n: Int): Pair<PlushieState, Boolean> {
        val s = rollover(s0)
        val next = s.dailyReelsWatched + n
        val crossed = s.dailyReelsWatched <= s.dailyReelsCap && next > s.dailyReelsCap
        val over = next > s.dailyReelsCap
        val series = s.reelsDaySeries.toMutableList().apply { if (isNotEmpty()) this[lastIndex] = next }
        return s.copy(
            dailyReelsWatched = next,
            instaReelsToday = s.instaReelsToday + if (pkg == PKG_INSTAGRAM) n else 0,
            ytShortsToday = s.ytShortsToday + if (pkg == PKG_YOUTUBE) n else 0,
            estimatedSessionReels = s.estimatedSessionReels + n,
            reelsDaySeries = series,
            breachAlertActive = over || s.breachAlertActive,
            breachActive = over || s.breachActive
        ) to crossed
    }

    fun watcherEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val me = ComponentName(context, ReelsWatcherService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(me, ignoreCase = true) }
    }
}
