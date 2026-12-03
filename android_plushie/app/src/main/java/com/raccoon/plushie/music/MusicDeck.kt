package com.raccoon.plushie.music

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

data class NowPlaying(
    val title: String,
    val artist: String,
    val appLabel: String,
    val playing: Boolean
)

/** Play/pause/skip for whatever music app is playing. Reads track title and artist only. */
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

    fun hasAccess(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    fun openAccessSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun controller(context: Context): MediaController? = runCatching {
        if (!hasAccess(context)) return null
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return null
        val sessions = msm.getActiveSessions(ComponentName(context, MediaListener::class.java))
        sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: sessions.firstOrNull()
    }.getOrNull()

    fun read(context: Context): NowPlaying? {
        val c = controller(context) ?: return null
        val meta = c.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        return NowPlaying(
            title = title.ifBlank { "Unknown track" },
            artist = artist,
            appLabel = MUSIC_APPS[c.packageName] ?: "Music",
            playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        )
    }

    fun togglePlay(context: Context) {
        val c = controller(context) ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
        else c.transportControls.play()
    }

    fun next(context: Context) { controller(context)?.transportControls?.skipToNext() }
    fun previous(context: Context) { controller(context)?.transportControls?.skipToPrevious() }

    /** Opens the first installed music app. Returns false if none is installed. */
    fun openMusicApp(context: Context): Boolean {
        val launch = MUSIC_APPS.keys.firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
            ?: return false
        return runCatching {
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
        }.getOrDefault(false)
    }
}
