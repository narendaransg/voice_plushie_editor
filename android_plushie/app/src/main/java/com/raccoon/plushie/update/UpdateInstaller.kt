package com.raccoon.plushie.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads the update APK into the app's private cache and hands it to Android's installer.
 * No browser or system download manager involved (some phones leave those "pending").
 * Android itself refuses the install unless the APK is signed with the same key.
 */
object UpdateInstaller {
    private const val MAX_BYTES = 80L * 1024 * 1024

    private fun apkFile(context: Context): File =
        File(context.cacheDir, "updates").apply { mkdirs() }.resolve("SaveRoom-update.apk")

    /** Downloads [url]; [onProgress] gets 0–100. Returns the file, or throws with a readable message. */
    suspend fun download(context: Context, url: String, onProgress: (Int) -> Unit): File = withContext(Dispatchers.IO) {
        val out = apkFile(context)
        out.delete()
        var conn = URL(url).openConnection() as HttpURLConnection
        var hops = 0
        // GitHub sends release downloads through a redirect to its file servers (https -> https)
        while (true) {
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 10_000
            conn.readTimeout = 20_000
            val code = conn.responseCode
            if (code in 300..399 && hops < 5) {
                val next = conn.getHeaderField("Location") ?: error("Bad redirect")
                require(next.startsWith("https://")) { "Insecure download link" }
                conn.disconnect()
                conn = URL(next).openConnection() as HttpURLConnection
                hops++
                continue
            }
            if (code !in 200..299) error("Server said $code")
            break
        }
        val total = conn.contentLengthLong
        if (total > MAX_BYTES) error("File too large")
        conn.inputStream.use { input ->
            out.outputStream().use { output ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                var lastPct = -1
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    done += n
                    if (done > MAX_BYTES) error("File too large")
                    if (total > 0) {
                        val pct = (done * 100 / total).toInt()
                        if (pct != lastPct) { lastPct = pct; withContext(Dispatchers.Main) { onProgress(pct) } }
                    }
                }
            }
        }
        conn.disconnect()

        // Sanity check: it must be this app, and newer than what's installed
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageArchiveInfo(out.path, 0) ?: run { out.delete(); error("Download was not a valid app") }
        if (info.packageName != context.packageName) { out.delete(); error("That file is a different app") }
        if (PackageInfoCompat.getLongVersionCode(info) <= UpdateChecker.installedVersionCode(context)) {
            out.delete(); error("Already up to date")
        }
        out
    }

    /** True if Android lets this app open the installer; otherwise sends her to the one-time setting. */
    fun ensureInstallAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        if (context.packageManager.canRequestPackageInstalls()) return true
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        return false
    }

    fun openInstaller(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
