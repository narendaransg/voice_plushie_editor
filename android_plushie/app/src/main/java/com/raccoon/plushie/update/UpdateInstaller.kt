package com.raccoon.plushie.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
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
import java.security.MessageDigest

/**
 * In-app update: download the new APK with a progress bar, check it, then hand it to Android's
 * installer. Android still shows its own "Update this app?" screen, and only installs an update
 * signed with the same key; this class checks that first too, so a wrong file is refused here.
 *
 * Safe for Play Protect: the app declares no accessibility, notification-listener or SMS
 * permission. REQUEST_INSTALL_PACKAGES only lets it *ask* Android to install; she confirms.
 */
object UpdateInstaller {
    private const val MAX_BYTES = 100L * 1024 * 1024
    private const val AUTHORITY_SUFFIX = ".updates"

    private fun dir(context: Context) = File(context.cacheDir, "updates").apply { mkdirs() }

    /** Downloads [url] (a trusted GitHub release link), reporting 0..100. Returns the file. */
    suspend fun download(context: Context, url: String, versionName: String, onProgress: (Int) -> Unit): File =
        withContext(Dispatchers.IO) {
            require(url.startsWith("https://github.com/narendaransg/save-room-feed/releases/")) { "Untrusted download link" }
            dir(context).listFiles()?.forEach { it.delete() }          // old downloads
            val out = File(dir(context), "SaveRoom-$versionName.apk")
            var current = URL(url)
            var conn: HttpURLConnection
            var hops = 0
            while (true) {                                             // follow GitHub's redirects (https only)
                conn = (current.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val next = URL(current, conn.getHeaderField("Location") ?: error("Bad redirect"))
                    conn.disconnect()
                    require(next.protocol == "https") { "Insecure redirect" }
                    current = next
                    if (++hops > 6) error("Too many redirects")
                    continue
                }
                if (code !in 200..299) error("Server said $code")
                break
            }
            val total = conn.contentLengthLong
            if (total > MAX_BYTES) error("File too big")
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
                        if (done > MAX_BYTES) error("File too big")
                        val pct = if (total > 0) (done * 100 / total).toInt() else -1
                        if (pct != lastPct) { lastPct = pct; withContext(Dispatchers.Main) { onProgress(pct) } }
                    }
                }
            }
            conn.disconnect()
            out
        }

    @Suppress("DEPRECATION")
    private fun signerDigests(info: PackageInfo?): Set<String> {
        if (info == null) return emptySet()
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.signingInfo?.apkContentsSigners else info.signatures
        return sigs.orEmpty().map { s ->
            MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    /** Null if the file is a newer version of this app signed with the same key; otherwise the reason. */
    @Suppress("DEPRECATION")
    fun verify(context: Context, apk: File): String? {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val archive = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: return "The download is damaged. Try again."
        archive.applicationInfo?.let { it.sourceDir = apk.absolutePath; it.publicSourceDir = apk.absolutePath }
        if (archive.packageName != context.packageName) return "That file isn't this app."
        val installed = pm.getPackageInfo(context.packageName, flags)
        if (PackageInfoCompat.getLongVersionCode(archive) <= PackageInfoCompat.getLongVersionCode(installed)) return "You already have this version."
        val a = signerDigests(archive)
        val b = signerDigests(installed)
        if (a.isNotEmpty() && b.isNotEmpty() && a != b) return "That file isn't signed by the creator. Not installing it."
        return null
    }

    /** Android 8+: this app must be allowed to install apps (asked once). */
    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    /** Opens Android's installer for [apk]. She taps Update there. */
    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
