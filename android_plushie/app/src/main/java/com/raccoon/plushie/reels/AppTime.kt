package com.raccoon.plushie.reels

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.PowerManager
import com.raccoon.plushie.data.PlushieState
import com.raccoon.plushie.music.MusicDeck
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Daily time limit for restricted apps (Instagram, YouTube and the apps on the block list).
 *
 * The minutes come from Android's own screen-time records (usage access), so they stay right
 * even if the phone killed Save Room in the background: every refresh recounts the whole day.
 * Music apps are never counted.
 *
 * Stored in the old reel fields (now in minutes): dailyReelsWatched = minutes today,
 * dailyReelsCap = daily limit in minutes, instaReelsToday / ytShortsToday = minutes per app,
 * reelsDaySeries / reelsMonthSeries / reelsYearSeries = minutes per day / week / month.
 */
object AppTime {
    const val PKG_INSTAGRAM = ReelsCounter.PKG_INSTAGRAM
    const val PKG_YOUTUBE = ReelsCounter.PKG_YOUTUBE

    // UsageEvents.Event types, as numbers so older Android versions compile and run the same.
    private const val RESUMED = 1                 // ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
    private const val PAUSED = 2                  // ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
    private const val STOPPED = 23                // ACTIVITY_STOPPED (Android 10+)
    private const val SCREEN_OFF = 16             // SCREEN_NON_INTERACTIVE (Android 9+)
    private const val KEYGUARD_SHOWN = 17         // lock screen shown (Android 9+)
    private const val SHUTDOWN = 26               // DEVICE_SHUTDOWN (Android 10+)
    private const val STARTUP = 27                // DEVICE_STARTUP (Android 10+)

    private const val LOOKBACK_MS = 3 * 60 * 60 * 1000L   // catch an app that was already open at midnight

    fun restrictedSet(s: PlushieState): Set<String> =
        (s.blockedPackages + PKG_INSTAGRAM + PKG_YOUTUBE)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet() - MusicDeck.MUSIC_APPS.keys

    fun isScreenOn(context: Context): Boolean =
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive ?: true

    private fun startOfDay(dayKey: String): Long? = runCatching {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dayKey) ?: return null
        Calendar.getInstance().apply {
            time = d
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }.getOrNull()

    private fun nextDay(start: Long): Long =
        Calendar.getInstance().apply { timeInMillis = start; add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis

    /**
     * Milliseconds each app in [pkgs] was on screen between [start] and [end].
     * An app counts from the moment one of its screens opens until its last screen closes,
     * another app comes to the front, or the screen turns off.
     */
    fun msByApp(context: Context, pkgs: Set<String>, start: Long, end: Long): Map<String, Long> {
        if (pkgs.isEmpty() || end <= start) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
        val events = runCatching { usm.queryEvents(start - LOOKBACK_MS, end) }.getOrNull() ?: return emptyMap()

        val openScreens = HashMap<String, MutableSet<String>>()
        val openSince = HashMap<String, Long>()
        val total = HashMap<String, Long>()

        fun close(pkg: String, ts: Long) {
            openScreens[pkg]?.clear()
            val t0 = openSince.remove(pkg) ?: return
            val a = maxOf(t0, start)
            val b = minOf(ts, end)
            if (b > a) total[pkg] = (total[pkg] ?: 0L) + (b - a)
        }
        fun closeAll(ts: Long) = openSince.keys.toList().forEach { close(it, ts) }

        val ev = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(ev)
            val pkg = ev.packageName ?: continue
            val ts = ev.timeStamp
            when (ev.eventType) {
                RESUMED -> {
                    // A different app came to the front: anything else still "open" is behind it now.
                    openSince.keys.filter { it != pkg }.forEach { close(it, ts) }
                    if (pkg in pkgs) {
                        val screens = openScreens.getOrPut(pkg) { mutableSetOf() }
                        if (pkg !in openSince) openSince[pkg] = ts
                        screens.add(ev.className.orEmpty())
                    }
                }
                PAUSED, STOPPED -> {
                    val screens = openScreens[pkg] ?: continue
                    screens.remove(ev.className.orEmpty())
                    if (screens.isEmpty()) close(pkg, ts)
                }
                SCREEN_OFF, KEYGUARD_SHOWN, SHUTDOWN, STARTUP -> closeAll(ts)
            }
        }
        // Still open now: count up to [end] only if the screen is on (otherwise we can't know when it went off).
        if (end >= System.currentTimeMillis() - 5_000L && isScreenOn(context)) closeAll(end)
        else openSince.clear()
        return total
    }

    /**
     * Recounts today's restricted-app minutes and returns the new state, plus whether today's
     * limit was just crossed (for the breach alert). Before a new day starts, the old day is
     * finished with Android's numbers so the charts don't lose the last hours.
     */
    fun refresh(context: Context, s0: PlushieState): Pair<PlushieState, Boolean> {
        val today = ReelsCounter.todayKey()
        val pkgs = restrictedSet(s0)
        var s = s0

        if (s.reelsDayKey.isNotBlank() && s.reelsDayKey != today) {
            val oldStart = startOfDay(s.reelsDayKey)
            if (oldStart != null) {
                val mins = (msByApp(context, pkgs, oldStart, nextDay(oldStart)).values.sum() / 60_000L).toInt()
                if (mins > 0) {
                    val series = s.reelsDaySeries.toMutableList().apply { if (isNotEmpty()) this[lastIndex] = mins }
                    s = s.copy(dailyReelsWatched = mins, reelsDaySeries = series)
                }
            }
        }
        val firstCountToday = s.reelsDayKey != today
        s = ReelsCounter.rollover(s, today)

        val dayStart = startOfDay(today) ?: return s to false
        val byApp = msByApp(context, pkgs, dayStart, System.currentTimeMillis())
        val total = (byApp.values.sum() / 60_000L).toInt()
        val insta = ((byApp[PKG_INSTAGRAM] ?: 0L) / 60_000L).toInt()
        val yt = ((byApp[PKG_YOUTUBE] ?: 0L) / 60_000L).toInt()
        if (total == s.dailyReelsWatched && insta == s.instaReelsToday && yt == s.ytShortsToday) return s to false

        // Breach only when the limit is crossed while we are watching (not on the first count of a day,
        // and not again after it was cured), so a cure isn't undone a few seconds later.
        val crossed = !firstCountToday && s.dailyReelsWatched <= s.dailyReelsCap && total > s.dailyReelsCap
        val series = s.reelsDaySeries.toMutableList().apply { if (isNotEmpty()) this[lastIndex] = total }
        return s.copy(
            dailyReelsWatched = total,
            instaReelsToday = insta,
            ytShortsToday = yt,
            estimatedSessionReels = 0,
            reelsDaySeries = series,
            breachAlertActive = crossed || s.breachAlertActive,
            breachActive = crossed || s.breachActive
        ) to crossed
    }

    /** "1 h 05 min" / "12 min". */
    fun label(minutes: Int): String =
        if (minutes >= 60) "${minutes / 60} h ${"%02d".format(minutes % 60)} min" else "$minutes min"
}
