package com.raccoon.plushie.focus

import com.raccoon.plushie.data.PlushieState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Focus history per day (minutes, finished blocks, FP), kept for about 13 months.
 * Charts, the calendar and the totals are all worked out from these maps, so there is
 * no separate rollover to get wrong.
 */
object FocusLog {
    private const val KEEP_DAYS = 400

    private fun fmt() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    fun dayKey(cal: Calendar): String = fmt().format(cal.time)
    fun todayKey(): String = fmt().format(Date())

    /** Adds [minutes] to today. [finishedBlock] = the block reached at least half its length. */
    fun record(s: PlushieState, minutes: Int, finishedBlock: Boolean, fp: Int): PlushieState {
        if (minutes <= 0 && !finishedBlock) return s
        val day = todayKey()
        fun bump(m: Map<String, Int>, by: Int): Map<String, Int> {
            if (by == 0) return m
            val next = m.toMutableMap()
            next[day] = (next[day] ?: 0) + by
            return if (next.size > KEEP_DAYS) next.toSortedMap().entries.toList().takeLast(KEEP_DAYS).associate { it.key to it.value } else next
        }
        return s.copy(
            focusByDay = bump(s.focusByDay, minutes.coerceAtLeast(0)),
            focusBlocksByDay = bump(s.focusBlocksByDay, if (finishedBlock) 1 else 0),
            focusFpByDay = bump(s.focusFpByDay, fp.coerceAtLeast(0))
        )
    }

    /** Minutes per day for the last [n] days, oldest first (today last). */
    fun lastDays(s: PlushieState, n: Int): List<Int> {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(n - 1))
        return List(n) {
            val v = s.focusByDay[dayKey(cal)] ?: 0
            cal.add(Calendar.DAY_OF_YEAR, 1)
            v
        }
    }

    /** Short day labels for [lastDays] (e.g. "Mo"). */
    fun lastDayLabels(n: Int): List<String> {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(n - 1))
        val f = SimpleDateFormat("EE", Locale.getDefault())
        return List(n) { f.format(cal.time).take(2).also { cal.add(Calendar.DAY_OF_YEAR, 1) } }
    }

    /** Minutes per week (Monday start) for the last [n] weeks, oldest first. */
    fun lastWeeks(s: PlushieState, n: Int): List<Int> {
        val start = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            add(Calendar.WEEK_OF_YEAR, -(n - 1))
        }
        return List(n) {
            var sum = 0
            repeat(7) {
                sum += s.focusByDay[dayKey(start)] ?: 0
                start.add(Calendar.DAY_OF_YEAR, 1)
            }
            sum
        }
    }

    /** Minutes per calendar month for the last [n] months, oldest first. */
    fun lastMonths(s: PlushieState, n: Int): List<Int> {
        val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, -(n - 1)) }
        return List(n) {
            val prefix = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(cal.time)
            cal.add(Calendar.MONTH, 1)
            s.focusByDay.filterKeys { it.startsWith(prefix) }.values.sum()
        }
    }

    fun lastMonthLabels(n: Int): List<String> {
        val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, -(n - 1)) }
        val f = SimpleDateFormat("MMM", Locale.getDefault())
        return List(n) { f.format(cal.time).take(3).also { cal.add(Calendar.MONTH, 1) } }
    }

    /** Minutes per year, oldest first, for every year that has data (at least this year). */
    fun years(s: PlushieState): List<Pair<String, Int>> {
        val thisYear = Calendar.getInstance().get(Calendar.YEAR).toString()
        val byYear = s.focusByDay.entries.groupBy({ it.key.take(4) }, { it.value }).mapValues { it.value.sum() }.toMutableMap()
        byYear.putIfAbsent(thisYear, 0)
        return byYear.toSortedMap().map { it.key to it.value }
    }

    data class Totals(val today: Int, val week: Int, val bestDayKey: String?, val bestDay: Int, val avg7: Int, val totalMinutes: Int, val blocksTotal: Int)

    fun totals(s: PlushieState): Totals {
        val best = s.focusByDay.maxByOrNull { it.value }
        val last7 = lastDays(s, 7)
        return Totals(
            today = s.focusByDay[todayKey()] ?: 0,
            week = lastWeeks(s, 1).firstOrNull() ?: 0,
            bestDayKey = best?.key,
            bestDay = best?.value ?: 0,
            avg7 = last7.sum() / 7,
            totalMinutes = s.focusByDay.values.sum(),
            blocksTotal = s.focusBlocksByDay.values.sum()
        )
    }

    /** "2 h 05 m" / "45 m". */
    fun label(minutes: Int): String =
        if (minutes >= 60) "${minutes / 60} h ${"%02d".format(minutes % 60)} m" else "$minutes m"
}
