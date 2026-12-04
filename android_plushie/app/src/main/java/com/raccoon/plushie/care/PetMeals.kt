package com.raccoon.plushie.care

import android.content.Context
import com.raccoon.plushie.data.PlushieState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

/**
 * Three meals a day. Each meal falls at a random minute inside a fixed window
 * (breakfast 8–11, lunch 13–16, dinner 19–22). The minute is fixed for each date (seeded by
 * the date and this install), so every screen and service agrees, however often it looks.
 *
 * - At meal time the pet becomes hungry until fed or until the next meal starts.
 * - A meal that passes unfed costs 5 bond, once.
 * - Fullness is worked out from the clock: no draining between meals.
 *
 * State: petMealsDayKey, petMealsFed / petMealsPenalized (bit 0 breakfast, 1 lunch, 2 dinner),
 * lastFedMs. axolotlHunger is kept up to date for the rest of the app (≤ 35 = hungry).
 */
object PetMeals {
    val NAMES = listOf("Breakfast", "Lunch", "Dinner")
    private val WINDOWS = listOf(8 to 11, 13 to 16, 19 to 22)
    private const val MISSED_BOND = 5
    const val FED_BOND = 2

    fun salt(context: Context): Long =
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime }.getOrDefault(1L)

    private fun dayKey(c: Calendar) = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(c.time)

    private fun startOfDay(now: Long, plusDays: Int = 0): Calendar = Calendar.getInstance().apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, plusDays)
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }

    /** The three meal times (ms) of the day containing [now] (+[plusDays]). */
    fun mealTimes(now: Long, salt: Long, plusDays: Int = 0): List<Long> {
        val day = startOfDay(now, plusDays)
        val rnd = Random(dayKey(day).hashCode().toLong() * 31L + salt)
        return WINDOWS.map { (from, to) ->
            val minute = rnd.nextInt((to - from) * 60)
            day.timeInMillis + (from * 60L + minute) * 60_000L
        }
    }

    data class Status(
        val dueIndex: Int?,          // meal waiting to be served now
        val nextIndex: Int,          // next meal (0..2)
        val nextAtMs: Long,          // when the next meal starts
        val fullness: Int
    )

    fun status(s: PlushieState, now: Long, salt: Long): Status {
        val t = mealTimes(now, salt)
        val fed = if (s.petMealsDayKey == dayKey(startOfDay(now))) s.petMealsFed else 0
        var due: Int? = null
        for (i in 0..2) {
            val end = if (i < 2) t[i + 1] else Long.MAX_VALUE
            if (now >= t[i] && now < end && (fed shr i) and 1 == 0) due = i
        }
        val nextI = (0..2).firstOrNull { t[it] > now }
        val nextAt = if (nextI != null) t[nextI] else mealTimes(now, salt, 1)[0]
        val fullness = if (due != null) {
            val hours = ((now - t[due]) / 3_600_000L).toInt()
            (35 - 5 * hours).coerceIn(10, 35)
        } else {
            val from = s.lastFedMs
            if (from <= 0L || now - from > 16 * 3_600_000L) 55
            else {
                val frac = (now - from).toFloat() / (nextAt - from).coerceAtLeast(1L)
                (100 - 55 * frac).toInt().coerceIn(45, 100)
            }
        }
        return Status(due, nextI ?: 0, nextAt, fullness)
    }

    /** New day bookkeeping, missed-meal penalties, and an up-to-date fullness. */
    fun refresh(s0: PlushieState, now: Long, salt: Long): PlushieState {
        val today = dayKey(startOfDay(now))
        var s = s0
        if (s.petMealsDayKey != today) {
            // Meals of the last day we saw that were never fed nor counted yet
            val missed = if (s.petMealsDayKey.isBlank()) 0 else (0..2).count { i ->
                ((s.petMealsFed or s.petMealsPenalized) shr i) and 1 == 0
            }
            s = s.copy(
                petMealsDayKey = today, petMealsFed = 0, petMealsPenalized = 0,
                axolotlAffection = (s.axolotlAffection - MISSED_BOND * missed).coerceIn(0, 100)
            )
        }
        val t = mealTimes(now, salt)
        var penalized = s.petMealsPenalized
        var bond = s.axolotlAffection
        for (i in 0..1) {                       // breakfast and lunch are missed once the next meal starts
            val gone = now >= t[i + 1]
            val open = ((s.petMealsFed or penalized) shr i) and 1 == 0
            if (gone && open) { penalized = penalized or (1 shl i); bond = (bond - MISSED_BOND).coerceAtLeast(0) }
        }
        val st = status(s, now, salt)
        return s.copy(petMealsPenalized = penalized, axolotlAffection = bond, axolotlHunger = st.fullness)
    }

    /** Serves the meal that is due. Returns the new state, or null if no meal is due right now. */
    fun feed(s0: PlushieState, now: Long, salt: Long): PlushieState? {
        val s = refresh(s0, now, salt)
        val due = status(s, now, salt).dueIndex ?: return null
        return s.copy(
            petMealsFed = s.petMealsFed or (1 shl due),
            lastFedMs = now,
            axolotlHunger = 100,
            axolotlAffection = (s.axolotlAffection + FED_BOND).coerceAtMost(100)
        )
    }
}
