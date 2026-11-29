package com.raccoon.plushie.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class SaveRoomSoundEffects(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null

    private val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(attrs)
        .build().apply {
            setOnLoadCompleteListener { _, sampleId, status ->
                Log.i("SaveRoomAudio", "SoundPool load sampleId=$sampleId status=$status")
            }
        }

    private val loadedIds = mutableMapOf<String, Int>()

    init {
        listOf(
            "sfx_typewriter_save",
            "sfx_herb_chime",
            "sfx_shield_alert",
            "sfx_breach_metallic",
            "sfx_level_up",
            "sfx_tree_grow",
            "sfx_ui_tap",
            "sfx_mystery_box",
            "sfx_choc_rare",
            "sfx_cheer_chime",
            "sfx_calendar_stamp"
        ).forEach { loadRawSound(it) }

        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
            if (ttsReady) {
                tts?.language = Locale.US
            }
        }
    }

    private fun loadRawSound(name: String) {
        val resId = context.resources.getIdentifier(name, "raw", context.packageName)
        if (resId != 0) {
            loadedIds[name] = soundPool.load(context, resId, 1)
        }
    }

    fun playPetSqueeze() {
        if (!playFromPool("sfx_cheer_chime")) playHerbChime()
    }

    fun playBreachAlarm() {
        if (!playFromPool("sfx_breach_metallic") && !playRawFallback("sfx_breach_metallic")) {
            if (!playFromPool("sfx_shield_alert")) playRawFallback("sfx_shield_alert")
        }
    }

    fun playMysteryBox() {
        if (!playFromPool("sfx_mystery_box") && !playRawFallback("sfx_mystery_box")) playLevelUp()
    }

    fun playRareChoc() {
        if (!playFromPool("sfx_choc_rare") && !playRawFallback("sfx_choc_rare")) playLevelUp()
    }

    fun playCheerChime() {
        if (!playFromPool("sfx_cheer_chime") && !playRawFallback("sfx_cheer_chime")) playHerbChime()
    }

    fun playCalendarStamp() {
        if (!playFromPool("sfx_calendar_stamp") && !playRawFallback("sfx_calendar_stamp")) playTypewriterSave()
    }

    fun playSaveRoomConfirm() = playTypewriterSave()

    fun playUiTap() {
        if (!playFromPool("sfx_ui_tap")) playRawFallback("sfx_ui_tap")
    }

    fun playTypewriterSave() {
        if (!playFromPool("sfx_typewriter_save")) playRawFallback("sfx_typewriter_save")
    }

    fun playHerbChime() {
        if (!playFromPool("sfx_herb_chime")) playRawFallback("sfx_herb_chime")
    }

    fun playShieldAlert() = playBreachAlarm()

    fun playLevelUp() {
        if (!playFromPool("sfx_level_up")) playRawFallback("sfx_level_up")
    }

    fun playTreeGrow() {
        if (!playFromPool("sfx_tree_grow")) playRawFallback("sfx_tree_grow")
    }

    fun playOpeningPunchline(enableVoice: Boolean = false) {
        if (!playRawFallback("sfx_re_intro")) playHerbChime()
        if (enableVoice && ttsReady) {
            tts?.speak("Save room secured. Stay sharp.", TextToSpeech.QUEUE_FLUSH, null, "save_room_intro")
        }
    }

    private fun playFromPool(key: String): Boolean {
        val sid = loadedIds[key] ?: return false
        return try {
            soundPool.play(sid, 0.90f, 0.90f, 1, 0, 1.0f) != 0
        } catch (_: Exception) {
            false
        }
    }

    private fun playRawFallback(name: String): Boolean {
        val rawId = context.resources.getIdentifier(name, "raw", context.packageName)
        if (rawId == 0) return false
        return try {
            mediaPlayer?.release()
            val mp = MediaPlayer.create(context, rawId) ?: return false
            mediaPlayer = mp
            mp.setOnCompletionListener {
                it.release()
                if (mediaPlayer === it) mediaPlayer = null
            }
            mainHandler.post { runCatching { mp.start() } }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        mediaPlayer?.release()
        mediaPlayer = null
        soundPool.release()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
