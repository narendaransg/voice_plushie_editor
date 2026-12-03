package com.raccoon.plushie.data

import android.content.Context
import android.net.Uri
import org.json.JSONObject

/**
 * Real backup: writes all progress to a JSON file she chooses (phone storage, Drive, etc.)
 * and restores it. The file stays wherever she saves it; the app sends nothing anywhere.
 */
object SaveRoomBackup {
    private const val PREFS_NAME = "save_room_plushie_v2"   // same as PlushieStorage
    private const val KEY_JSON = "state_json"
    private const val KEY_BEFORE_RESTORE = "state_json_before_restore"
    private const val APP_TAG = "save_room_plushie"
    private const val MAX_BYTES = 5 * 1024 * 1024

    fun suggestedFileName(nowMs: Long = System.currentTimeMillis()): String {
        val day = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US).format(java.util.Date(nowMs))
        return "save-room-backup-$day.json"
    }

    fun export(context: Context, uri: Uri, state: PlushieState): Result<Unit> = runCatching {
        PlushieStorage.save(context, state)
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_JSON, null)
            ?: error("Nothing saved yet")
        val wrapper = JSONObject().apply {
            put("app", APP_TAG)
            put("version", 1)
            put("exportedAtMs", System.currentTimeMillis())
            put("state", JSONObject(raw))
        }
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Can't open that file")
        out.use { it.write(wrapper.toString(2).toByteArray(Charsets.UTF_8)) }
    }

    /** Replaces current progress with the file's. The old progress is kept once, under a spare key. */
    fun restore(context: Context, uri: Uri): Result<PlushieState> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            val bytes = input.readBytes()
            require(bytes.size <= MAX_BYTES) { "File too large to be a Save Room backup" }
            String(bytes, Charsets.UTF_8)
        } ?: error("Can't open that file")
        val wrapper = JSONObject(text)
        require(wrapper.optString("app") == APP_TAG) { "Not a Save Room backup file" }
        val newState = wrapper.getJSONObject("state").toString()

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val oldRaw = prefs.getString(KEY_JSON, null)
        prefs.edit().apply {
            if (oldRaw != null) putString(KEY_BEFORE_RESTORE, oldRaw)
            putString(KEY_JSON, newState)
        }.commit()

        val loaded = PlushieStorage.load(context)
        // load() falls back to a blank state if it can't read the data. Treat that as a failed restore.
        if (loaded == PlushieState() && JSONObject(newState).length() > 3) {
            prefs.edit().apply { if (oldRaw != null) putString(KEY_JSON, oldRaw) else remove(KEY_JSON) }.commit()
            error("Backup file could not be read; your progress was not changed")
        }
        loaded
    }
}
