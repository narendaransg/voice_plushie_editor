package com.raccoon.plushie.reels

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import com.raccoon.plushie.data.PlushieState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Shared reel-counting rules: daily rollover, per-app counts, cap crossing. */
object ReelsCounter {
    const val PKG_INSTAGRAM = "com.instagram.android"
    const val PKG_YOUTUBE = "com.google.android.youtube"

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    /** New day: yesterday's total moves into the 7-day chart and today's counts start at 0. */
    fun rollover(s: PlushieState, today: String = todayKey()): PlushieState {
        if (s.reelsDayKey == today) return s
        if (s.reelsDayKey.isBlank()) return s.copy(reelsDayKey = today)
        val series = (s.reelsDaySeries + 0).takeLast(7)
        return s.copy(
            reelsDayKey = today,
            dailyReelsWatched = 0,
            instaReelsToday = 0,
            ytShortsToday = 0,
            estimatedSessionReels = 0,
            reelsDaySeries = series
        )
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
