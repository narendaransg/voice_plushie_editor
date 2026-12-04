package com.raccoon.plushie.update

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import com.raccoon.plushie.Edition
import com.raccoon.plushie.poster.RemotePosterRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdate(val versionCode: Long, val versionName: String, val apkUrl: String, val notes: String)

/**
 * Reads version.json from the public feed repo. If it lists a newer version, home shows an
 * update card. LITE: the card's button downloads [AppUpdate.apkUrl] in the browser (field
 * "lite_apk_url"). FULL: the card says to update over USB (field "apk_url").
 * Only links to this project's own GitHub releases are accepted.
 */
object UpdateChecker {
    private const val VERSION_URL = "${RemotePosterRepository.FEED_BASE}/version.json"
    private const val TRUSTED_PREFIX = "https://github.com/narendaransg/save-room-feed/releases/"

    fun installedVersionCode(context: Context): Long = runCatching {
        PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
    }.getOrDefault(0L)

    suspend fun check(context: Context): AppUpdate? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(VERSION_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4500
                readTimeout = 4500
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                if (body.length > 8_192) return@runCatching null
                val o = JSONObject(body)
                val code = o.optLong("version_code", 0L)
                val apk = o.optString(Edition.APK_URL_KEY).trim()
                if (code <= installedVersionCode(context) || !apk.startsWith(TRUSTED_PREFIX)) return@runCatching null
                AppUpdate(code, o.optString("version_name", "new").take(20), apk, o.optString("notes", "").take(300))
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}
