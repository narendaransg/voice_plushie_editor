package com.raccoon.plushie.event

import com.raccoon.plushie.data.PlushieState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

/**
 * "Outbreak Ops": one surprise day a week. The day is picked at random per week (seeded by the
 * week and this install, so it can't be looked up in advance and differs between phones).
 *
 * On the day: blocks earn 1.5× FP and +1 Green Herb, an event supply drop crate (better odds, plus
 * a Scout Beacon) can be opened once, and finishing 3 blocks earns the event badge and +150 FP.
 */
object OutbreakOps {
    const val NAME = "OUTBREAK OPS"
    const val FP_MULTIPLIER_X10 = 15          // 1.5×
    const val BADGE_BLOCKS = 3
    const val BADGE_FP = 150

    private fun weekStart(now: Long): Calendar = Calendar.getInstance().apply {
        timeInMillis = now
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }

    /** Start (ms) of this week's event day. */
    fun eventDayStart(now: Long, salt: Long): Long {
        val ws = weekStart(now)
        val weekId = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(ws.time)
        val offset = Random(weekId.hashCode().toLong() * 131L + salt).nextInt(7)
        ws.add(Calendar.DAY_OF_YEAR, offset)
        return ws.timeInMillis
    }

    private fun endOf(dayStart: Long): Long =
        Calendar.getInstance().apply { timeInMillis = dayStart; add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis

    fun isLive(now: Long, salt: Long): Boolean {
        val start = eventDayStart(now, salt)
        return now >= start && now < endOf(start)
    }

    /** ms until the event ends (when live). */
    fun msLeft(now: Long, salt: Long): Long = endOf(eventDayStart(now, salt)) - now

    /** True if this week's event already happened (so the next one is next week). */
    fun doneThisWeek(now: Long, salt: Long): Boolean = now >= endOf(eventDayStart(now, salt))

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Calendar.getInstance().time)

    /** Blocks finished during today's event (resets each event day). */
    fun blocksToday(s: PlushieState): Int = if (s.eventBlocksDayKey == todayKey()) s.eventBlocks else 0

    /** Applies the event bonus to a finished block. Returns new state, the bonus FP and whether the badge was just earned. */
    fun onBlockFinished(s: PlushieState, baseFp: Int): Triple<PlushieState, Int, Boolean> {
        val day = todayKey()
        val bonusFp = baseFp * FP_MULTIPLIER_X10 / 10 - baseFp
        val blocks = blocksToday(s) + 1
        val badgeNow = blocks == BADGE_BLOCKS && s.eventBadgeDayKey != day
        val next = s.copy(
            focusPoints = s.focusPoints + bonusFp + if (badgeNow) BADGE_FP else 0,
            greenHerbsCount = s.greenHerbsCount + 1,
            eventBlocksDayKey = day,
            eventBlocks = blocks,
            eventBadges = s.eventBadges + if (badgeNow) 1 else 0,
            eventBadgeDayKey = if (badgeNow) day else s.eventBadgeDayKey
        )
        return Triple(next, bonusFp, badgeNow)
    }
}
