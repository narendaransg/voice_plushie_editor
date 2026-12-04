package com.raccoon.plushie.music

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent

/**
 * Play/pause/skip for whatever music app is playing, using the same signals as headphone
 * buttons. Needs no permission (no notification access), so Play Protect allows browser
 * installs. The trade-off: the app can't see the song name, only whether music is playing.
 */
object MusicDeck {

    /** Music apps: never blocked by the focus shield, and offered by "Open music". */
    val MUSIC_APPS: Map<String, String> = linkedMapOf(
        "com.spotify.music" to "Spotify",
        "com.google.android.apps.youtube.music" to "YouTube Music",
        "com.jio.media.jiobeats" to "JioSaavn",
        "com.bsbportal.music" to "Wynk",
        "com.gaana" to "Gaana",
        "com.apple.android.music" to "Apple Music",
        "com.amazon.mp3" to "Amazon Music",
        "com.soundcloud.android" to "SoundCloud"
    )

    private fun audio(context: Context): AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    /** True while any app is playing audio. */
    fun isPlaying(context: Context): Boolean = audio(context)?.isMusicActive == true

    private fun press(context: Context, keyCode: Int) {
        val am = audio(context) ?: return
        val t = SystemClock.uptimeMillis()
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    /** Pauses if playing; otherwise resumes the music app that played last. */
    fun togglePlay(context: Context) = press(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun next(context: Context) = press(context, KeyEvent.KEYCODE_MEDIA_NEXT)
    fun previous(context: Context) = press(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    /** Opens the first installed music app. Returns false if none is installed. */
    fun openMusicApp(context: Context): Boolean {
        val launch = MUSIC_APPS.keys.firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
            ?: return false
        return runCatching {
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
        }.getOrDefault(false)
    }
}
