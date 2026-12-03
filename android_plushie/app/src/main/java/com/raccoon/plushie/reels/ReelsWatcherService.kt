package com.raccoon.plushie.reels

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.raccoon.plushie.alarm.TaskAlarmScheduler
import com.raccoon.plushie.data.PlushiePrefs

/**
 * Counts reels. Android only sends it events from Instagram and YouTube, and screen reading is
 * off (canRetrieveWindowContent=false), so it never sees posts, messages or typing.
 *
 * Instagram Reels is a full-screen ViewPager: each new reel raises the pager's item index by 1.
 * A reel counts when the index goes past the highest one seen, so taps (same index), scrolling
 * back, and the normal feed (a RecyclerView) never count.
 */
class ReelsWatcherService : AccessibilityService() {
    private val maxIndex = mutableMapOf<String, Int>()
    private var probeWidened = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg != ReelsCounter.PKG_INSTAGRAM && pkg != ReelsCounter.PKG_YOUTUBE) return

        // QA probe: temporarily listen to every event type so we can learn how Shorts behaves
        val probing = ScrollProbe.isRunning(this)
        if (probing != probeWidened) setProbeMode(probing)
        if (probing) ScrollProbe.record(this, event)

        if (event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return
        val cls = event.className?.toString().orEmpty()
        if (!cls.contains("ViewPager")) return          // feed and lists never count
        val idx = maxOf(event.fromIndex, event.toIndex)
        if (idx < 0) return

        val best = maxIndex[pkg]
        val isNewReel = when {
            best == null -> true                 // first reel since the counter started
            idx > best -> true                   // moved on to a new reel
            idx < best - 3 -> true               // the reels list was reloaded from the top
            else -> false                        // tap, pause, or scrolling back
        }
        if (best == null || idx > best || idx < best - 3) maxIndex[pkg] = idx
        if (!isNewReel) return

        val prefs = PlushiePrefs(this)
        val (next, crossed) = ReelsCounter.add(prefs.loadInitial(), pkg, 1)
        prefs.save(next)
        if (crossed) {
            TaskAlarmScheduler.showBreachNotification(this, "Daily Reels/Shorts cap (${next.dailyReelsCap}) exceeded!")
        }
    }

    private fun setProbeMode(on: Boolean) {
        val info = serviceInfo ?: return
        info.eventTypes = if (on) AccessibilityEvent.TYPES_ALL_MASK
            else AccessibilityEvent.TYPE_VIEW_SCROLLED or AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        serviceInfo = info
        probeWidened = on
    }

    override fun onInterrupt() = Unit
}
