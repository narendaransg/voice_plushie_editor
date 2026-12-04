package com.raccoon.plushie.focus

import java.util.Calendar

/** Small helpers for "ready in 5h 12m" labels. */
object Countdown {
    fun msUntilMidnight(now: Long = System.currentTimeMillis()): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        return c.timeInMillis - now
    }

    /** "5h 12m", "12m", "45s". */
    fun label(ms: Long): String {
        val s = (ms / 1000L).coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        return when {
            h > 0 -> "${h}h ${m}m"
            m > 0 -> "${m}m"
            else -> "${s}s"
        }
    }
}
