package com.raccoon.plushie.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.raccoon.plushie.MainActivity
import com.raccoon.plushie.alarm.TaskAlarmScheduler
import com.raccoon.plushie.data.PlushiePrefs
import com.raccoon.plushie.music.MusicDeck
import com.raccoon.plushie.reels.ReelsCounter
import com.raccoon.plushie.overlay.LeonOverlayService

class ContainmentService : Service() {

    companion object {
        const val CHANNEL_ID = "raccoon_containment_channel"
        const val NOTIF_ID = 4042
        const val ACTION_START_LOCK = "com.raccoon.plushie.START_CONTAINMENT_LOCK"
        const val ACTION_STOP_LOCK = "com.raccoon.plushie.STOP_CONTAINMENT_LOCK"
        const val ACTION_SHOW_REELS_PILL = "com.raccoon.plushie.SHOW_REELS_PILL"
        const val EXTRA_BLOCKED_PKGS = "extra_blocked_packages"
        const val PKG_INSTAGRAM = "com.instagram.android"
        const val PKG_YOUTUBE = "com.google.android.youtube"

        fun hasUsageStatsPermission(context: Context): Boolean {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return false
            val now = System.currentTimeMillis()
            val events = usm.queryEvents(now - 60_000L, now)
            return (events != null && events.hasNextEvent()) ||
                !usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 86_400_000L, now).isNullOrEmpty()
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var shieldView: View? = null
    private var reelsPillView: View? = null
    private var activeBlockedPackages: Set<String> = setOf(PKG_INSTAGRAM, PKG_YOUTUBE)
    private var isLockActive = false
    private var warningSecondsLeft = 10
    private var interceptedPkg: String? = null
    private var activeShortSessionPkg: String? = null
    private var lastEventScanMs: Long = 0L
    private var sessionScrollTicks: Int = 0

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (!isLockActive) return
            val prefs = PlushiePrefs(this@ContainmentService)
            val cur = prefs.loadInitial()
            val fgPkg = detectForegroundPackage()
            val isShortFormApp = fgPkg == PKG_INSTAGRAM || fgPkg == PKG_YOUTUBE

            if (!cur.isTimerRunning || cur.timerModeBreak) {
                removeShieldOverlay()
                if (isShortFormApp) {
                    if (activeShortSessionPkg != fgPkg) {
                        activeShortSessionPkg = fgPkg
                        sessionScrollTicks = 0
                        lastEventScanMs = System.currentTimeMillis() - 2000L
                    }
                    // The accessibility reel counter does the counting when it is on; avoid double counts.
                    val newScrolls = if (ReelsCounter.watcherEnabled(this@ContainmentService)) 0 else countRecentScrollEvents(fgPkg!!)
                    if (newScrolls > 0) {
                        sessionScrollTicks += newScrolls
                        val ratio = cur.scrollsPerReel.coerceIn(1, 10)
                        val estReels = sessionScrollTicks / ratio
                        val rem = sessionScrollTicks % ratio
                        if (estReels > 0) {
                            sessionScrollTicks = rem
                            val nextWatched = cur.dailyReelsWatched + estReels
                            val overCap = nextWatched > cur.dailyReelsCap
                            prefs.save(
                                cur.copy(
                                    dailyReelsWatched = nextWatched,
                                    estimatedSessionReels = cur.estimatedSessionReels + estReels,
                                    breachAlertActive = overCap || cur.breachAlertActive,
                                    breachActive = overCap || cur.breachActive
                                )
                            )
                            if (overCap) {
                                TaskAlarmScheduler.showBreachNotification(
                                    this@ContainmentService,
                                    "Daily Reels/Shorts cap (${cur.dailyReelsCap}) exceeded!"
                                )
                            }
                        }
                    }
                    val latest = prefs.loadInitial()
                    val now = System.currentTimeMillis()
                    if (latest.dailyReelsWatched >= latest.dailyReelsCap && now > frictionPassUntil) {
                        // Over today's cap: a pause card first, never a hard block
                        removeReelsPill()
                        showOrUpdateFriction(latest.dailyReelsWatched, latest.dailyReelsCap)
                    } else {
                        removeFriction()
                        showOrUpdateReelsPill(latest.dailyReelsWatched, latest.dailyReelsCap, fgPkg)
                    }
                } else {
                    activeShortSessionPkg = null
                    sessionScrollTicks = 0
                    removeReelsPill()
                    removeFriction()
                }
                handler.postDelayed(this, 1000L)
                return
            }

            removeReelsPill()
            removeFriction()
            activeShortSessionPkg = null
            val blockedNow = fgPkg != null &&
                fgPkg != packageName &&
                fgPkg in activeBlockedPackages

            if (blockedNow) {
                if (interceptedPkg != fgPkg) {
                    interceptedPkg = fgPkg
                    warningSecondsLeft = 10
                    prefs.save(
                        cur.copy(
                            sessionDistractionHits = cur.sessionDistractionHits + 1,
                            breachAlertActive = true,
                            breachActive = true
                        )
                    )
                    TaskAlarmScheduler.showBreachNotification(
                        this@ContainmentService,
                        "Opened $fgPkg during active focus lock"
                    )
                    try {
                        startService(
                            Intent(this@ContainmentService, LeonOverlayService::class.java).apply {
                                action = LeonOverlayService.ACTION_TRIGGER_SHIELD_POSE
                            }
                        )
                    } catch (_: Exception) {
                    }
                }
                showOrUpdateShieldOverlay(fgPkg!!, warningSecondsLeft)
                if (warningSecondsLeft <= 0) {
                    exitBlockedAppToHome()
                    removeShieldOverlay()
                    interceptedPkg = null
                    warningSecondsLeft = 10
                } else {
                    warningSecondsLeft -= 1
                }
            } else {
                interceptedPkg = null
                warningSecondsLeft = 10
                removeShieldOverlay()
            }

            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_LOCK -> {
                isLockActive = false
                interceptedPkg = null
                warningSecondsLeft = 10
                handler.removeCallbacks(pollRunnable)
                removeShieldOverlay()
                removeReelsPill()
                removeFriction()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SHOW_REELS_PILL -> {
                val cur = PlushiePrefs(this).loadInitial()
                showOrUpdateReelsPill(cur.dailyReelsWatched, cur.dailyReelsCap, PKG_INSTAGRAM)
                return START_STICKY
            }
            else -> {
                val list = intent?.getStringArrayListExtra(EXTRA_BLOCKED_PKGS)
                if (!list.isNullOrEmpty()) {
                    // Music apps are never blocked, so the music deck keeps working during focus.
                    activeBlockedPackages = list.toSet() - MusicDeck.MUSIC_APPS.keys
                }
                isLockActive = true
                startForeground(NOTIF_ID, buildForegroundNotification())
                handler.removeCallbacks(pollRunnable)
                handler.post(pollRunnable)
                return START_STICKY
            }
        }
    }

    // Last app seen coming to the foreground. Kept between polls so the pill doesn't flicker
    // when no new foreground event arrives for a while (the old 15 s window then guessed wrong).
    private var lastFgPkg: String? = null
    private var lastFgScanMs: Long = 0L

    private fun detectForegroundPackage(): String? {
        if (!hasUsageStatsPermission(this)) return null
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val start = if (lastFgScanMs == 0L) end - 60_000L else lastFgScanMs - 2_000L
        lastFgScanMs = end
        val events = usm.queryEvents(start, end)
        val ev = UsageEvents.Event()
        var latestTs = 0L
        while (events != null && events.hasNextEvent()) {
            events.getNextEvent(ev)
            @Suppress("DEPRECATION")
            val isResume = ev.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                ev.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            if (isResume && ev.timeStamp >= latestTs && !ev.packageName.isNullOrBlank()) {
                latestTs = ev.timeStamp
                lastFgPkg = ev.packageName
            }
        }
        if (lastFgPkg == null) {
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, end - 60_000L, end)
            lastFgPkg = stats?.maxByOrNull { it.lastTimeUsed }?.packageName
        }
        return lastFgPkg
    }

    private fun countRecentScrollEvents(targetPkg: String): Int {
        if (!hasUsageStatsPermission(this)) return 0
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return 0
        val now = System.currentTimeMillis()
        val start = if (lastEventScanMs > 0L) lastEventScanMs else now - 1500L
        lastEventScanMs = now
        val events = usm.queryEvents(start, now) ?: return 0
        val ev = UsageEvents.Event()
        var count = 0
        while (events.hasNextEvent()) {
            events.getNextEvent(ev)
            if (ev.packageName == targetPkg && ev.eventType == UsageEvents.Event.USER_INTERACTION) {
                count += 1
            }
        }
        return count
    }

    private fun exitBlockedAppToHome() {
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(homeIntent)
        } catch (_: Exception) {
        }
    }

    private var pillPkg: String = PKG_INSTAGRAM

    private fun showOrUpdateReelsPill(watched: Int, cap: Int, pkg: String) {
        pillPkg = pkg
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm
        val appTag = if (pkg == PKG_YOUTUBE) "Shorts" else "Reels"
        val label = "$appTag: $watched / $cap"

        val existing = reelsPillView
        if (existing != null) {
            existing.findViewById<TextView>(android.R.id.text1)?.text = label
            return
        }

        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(24, 10, 24, 10)
            setBackgroundColor(0xE6101B16.toInt())
        }
        val tv = TextView(this).apply {
            id = android.R.id.text1
            text = label
            setTextColor(0xFF39D98A.toInt())
            textSize = 12f
        }
        val plusBtn = Button(this).apply {
            text = "+1"
            textSize = 11f
            minHeight = 0
            minWidth = 0
            setPadding(16, 4, 16, 4)
            setOnClickListener {
                // Manual count (mainly for YouTube Shorts): same rules as the automatic counter
                val prefs = PlushiePrefs(this@ContainmentService)
                val (next, crossed) = ReelsCounter.add(prefs.loadInitial(), pillPkg, 1)
                prefs.save(next)
                if (crossed) {
                    TaskAlarmScheduler.showBreachNotification(
                        this@ContainmentService,
                        "Daily Reels/Shorts cap (${next.dailyReelsCap}) exceeded!"
                    )
                }
                val tag = if (pillPkg == PKG_YOUTUBE) "Shorts" else "Reels"
                tv.text = "$tag: ${next.dailyReelsWatched} / ${next.dailyReelsCap}"
            }
        }
        pill.addView(tv)
        pill.addView(plusBtn)

        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 48
        }

        try {
            wm.addView(pill, params)
            reelsPillView = pill
        } catch (_: Exception) {
            reelsPillView = null
        }
    }

    private fun removeReelsPill() {
        val v = reelsPillView ?: return
        try {
            windowManager?.removeView(v)
        } catch (_: Exception) {
        } finally {
            reelsPillView = null
        }
    }

    private fun showOrUpdateShieldOverlay(pkg: String, secondsRemaining: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm

        val existing = shieldView
        if (existing != null) {
            existing.findViewById<TextView>(android.R.id.text1)?.text = "CONTAINMENT WARNING · EXIT IN ${secondsRemaining}s"
            existing.findViewById<TextView>(android.R.id.text2)?.text = "Blocked during focus: $pkg"
            return
        }

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 36, 36, 36)
            setBackgroundColor(0xF20B1310.toInt())
        }

        val titleTv = TextView(this).apply {
            id = android.R.id.text1
            text = "CONTAINMENT WARNING · EXIT IN ${secondsRemaining}s"
            setTextColor(0xFF34D399.toInt())
            textSize = 16f
        }

        val subTv = TextView(this).apply {
            id = android.R.id.text2
            text = "Blocked during focus: $pkg"
            setTextColor(0xFFF3F4F6.toInt())
            textSize = 13f
            setPadding(0, 8, 0, 16)
        }

        val returnBtn = Button(this).apply {
            text = "Return to Save Room Now"
            setOnClickListener {
                removeShieldOverlay()
                val openIntent = Intent(this@ContainmentService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(openIntent)
            }
        }

        val exitNowBtn = Button(this).apply {
            text = "Exit App Now"
            setOnClickListener {
                removeShieldOverlay()
                exitBlockedAppToHome()
            }
        }

        box.addView(titleTv)
        box.addView(subTv)
        box.addView(returnBtn)
        box.addView(exitNowBtn)

        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            x = 24
            y = 0
        }

        try {
            wm.addView(box, params)
            shieldView = box
        } catch (_: Exception) {
            shieldView = null
        }
    }

    // ---- Friction card: shown when a reels app opens after the daily cap is reached ----
    private var frictionView: View? = null
    private var frictionShownAt = 0L
    private var frictionPassUntil = 0L
    private val frictionSeconds = 10

    private fun showOrUpdateFriction(watched: Int, cap: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm
        val now = System.currentTimeMillis()
        val existing = frictionView
        if (existing != null) {
            val left = (frictionSeconds - ((now - frictionShownAt) / 1000L).toInt()).coerceAtLeast(0)
            existing.findViewById<TextView>(android.R.id.text2)?.text =
                if (left > 0) "Breathe in… breathe out.  $left" else "Your call. The squad is proud either way."
            existing.findViewById<Button>(android.R.id.button2)?.apply {
                isEnabled = left == 0
                alpha = if (left == 0) 1f else 0.4f
            }
            return
        }
        frictionShownAt = now

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            setBackgroundColor(0xF50B100E.toInt())
            isClickable = true      // swallow touches so the reel underneath can't be used
        }
        val title = TextView(this).apply {
            text = "Reel cap reached"
            setTextColor(0xFFE5B54B.toInt())
            textSize = 22f
            gravity = Gravity.CENTER
        }
        val body = TextView(this).apply {
            id = android.R.id.text1
            text = "You've watched $watched of $cap reels today."
            setTextColor(0xFFEAF3EE.toInt())
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 8)
        }
        val breathe = TextView(this).apply {
            id = android.R.id.text2
            text = "Breathe in… breathe out.  $frictionSeconds"
            setTextColor(0xFF9BB5A8.toInt())
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }
        val back = Button(this).apply {
            text = "Back to Save Room"
            setOnClickListener {
                giveFrictionBonusOncePerDay()
                removeFriction()
                exitBlockedAppToHome()
                startActivity(Intent(this@ContainmentService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                })
            }
        }
        val anyway = Button(this).apply {
            id = android.R.id.button2
            text = "Open anyway (5 min)"
            isEnabled = false
            alpha = 0.4f
            setOnClickListener {
                frictionPassUntil = System.currentTimeMillis() + 5 * 60_000L
                removeFriction()
            }
        }
        box.addView(title); box.addView(body); box.addView(breathe); box.addView(back); box.addView(anyway)

        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        try {
            wm.addView(box, params)
            frictionView = box
        } catch (_: Exception) {
            frictionView = null
        }
    }

    private fun removeFriction() {
        val v = frictionView ?: return
        try { windowManager?.removeView(v) } catch (_: Exception) {}
        frictionView = null
    }

    /** Choosing the Save Room over reels gives the pet +3 bond, once a day. */
    private fun giveFrictionBonusOncePerDay() {
        val day = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        val fp = getSharedPreferences("save_room_friction", Context.MODE_PRIVATE)
        if (fp.getString("bonus_day", "") == day) return
        fp.edit().putString("bonus_day", day).apply()
        val prefs = PlushiePrefs(this)
        val cur = prefs.loadInitial()
        prefs.save(cur.copy(axolotlAffection = (cur.axolotlAffection + 3).coerceAtMost(100)))
    }

    private fun removeShieldOverlay() {
        val v = shieldView ?: return
        try {
            windowManager?.removeView(v)
        } catch (_: Exception) {
        } finally {
            shieldView = null
        }
    }

    private fun buildForegroundNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Save Room Bio-Shield & Reels Pill")
            .setContentText("Monitors focus lock & outside-focus Reels/Shorts")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(pi)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Biohazard Containment Shield",
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        isLockActive = false
        handler.removeCallbacks(pollRunnable)
        removeShieldOverlay()
        removeReelsPill()
        removeFriction()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
