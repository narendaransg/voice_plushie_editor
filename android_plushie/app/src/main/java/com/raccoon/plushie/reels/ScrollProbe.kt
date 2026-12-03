package com.raccoon.plushie.reels

import android.content.Context
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * QA-only: for 60 s, records the technical details of each scroll event from Instagram/YouTube
 * (view type, list position, distance). No screen content, text or images are ever recorded.
 */
object ScrollProbe {
    private const val PREFS = "reels_scroll_probe"
    private const val KEY_UNTIL = "until"
    private const val KEY_LOG = "log"
    private const val MAX_LINES = 1500
    private var startedAt = 0L
    private val buffer = mutableListOf<String>()
    private var lastFlush = 0L
    private var lastKey = ""
    private var repeat = 0

    fun start(context: Context, seconds: Int = 60) {
        startedAt = System.currentTimeMillis()
        buffer.clear()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_UNTIL, startedAt + seconds * 1000L)
            .putLong("started", startedAt)
            .putString(KEY_LOG, "")
            .apply()
    }

    fun isRunning(context: Context): Boolean =
        System.currentTimeMillis() < context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_UNTIL, 0L)

    fun results(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LOG, "").orEmpty()

    fun record(context: Context, e: AccessibilityEvent) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now >= prefs.getLong(KEY_UNTIL, 0L)) { flush(context, force = true); return }
        val started = prefs.getLong("started", now)
        val app = when (e.packageName?.toString()) {
            ReelsCounter.PKG_INSTAGRAM -> "IG"
            ReelsCounter.PKG_YOUTUBE -> "YT"
            else -> return
        }
        val type = AccessibilityEvent.eventTypeToString(e.eventType)
            .removePrefix("TYPE_").lowercase().replace("_", "-")
        val cls = e.className?.toString()?.substringAfterLast('.') ?: "?"
        val dy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) e.scrollDeltaY.toString() else "-"
        val line = "%.1f %s %s %s idx=%d>%d n=%d y=%d/%d dy=%s".format(
            (now - started) / 1000.0, app, type, cls, e.fromIndex, e.toIndex, e.itemCount, e.scrollY, e.maxScrollY, dy
        )
        // Collapse identical repeats (e.g. a progress bar updating) into one line with a count
        val key = line.substringAfter(' ')
        if (key == lastKey && buffer.isNotEmpty()) {
            repeat += 1
            buffer[buffer.lastIndex] = buffer.last().substringBefore(" x") + " x${repeat + 1}"
        } else {
            lastKey = key; repeat = 0
            buffer.add(line)
        }
        flush(context, force = false)
    }

    private fun flush(context: Context, force: Boolean) {
        val now = System.currentTimeMillis()
        if (buffer.isEmpty() || (!force && now - lastFlush < 1000L)) return
        lastFlush = now
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val old = prefs.getString(KEY_LOG, "").orEmpty().lines().filter { it.isNotBlank() }
        val merged = (old + buffer).takeLast(MAX_LINES)
        buffer.clear()
        prefs.edit().putString(KEY_LOG, merged.joinToString("\n")).apply()
    }
}
