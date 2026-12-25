package app.synaps.studio.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import app.synaps.studio.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class AndroidUpdateManifest(
    val version: String,
    val downloadUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val notes: List<String>,
    val source: String,
)

object UpdateManager {
    private const val WEB_MANIFEST_URL =
        "https://synaps-web.vercel.app/api/updates/manifest?channel=stable&platform=android"
    private const val GITHUB_LATEST_URL =
        "https://api.github.com/repos/Vincent-Valent/synaps-android/releases/latest"

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun isNewerVersion(remoteRaw: String, currentRaw: String = BuildConfig.VERSION_NAME): Boolean {
        val r = parseSemver(remoteRaw) ?: return false
        val c = parseSemver(currentRaw) ?: return false
        for (i in 0 until 3) {
            if (r[i] > c[i]) return true
            if (r[i] < c[i]) return false
        }
        return false
    }

    private fun parseSemver(v: String): IntArray? {
        val clean = v.trim().removePrefix("v").removePrefix("V").split("-").firstOrNull() ?: return null
        val parts = clean.split(".")
        if (parts.isEmpty()) return null
        val out = IntArray(3)
        for (i in 0 until minOf(3, parts.size)) {
            out[i] = parts[i].toIntOrNull() ?: return null
        }
        return out
    }

    fun checkForUpdate(currentVersion: String = BuildConfig.VERSION_NAME): Result<AndroidUpdateManifest?> {
        // 1. Primary: synaps-web Vercel Blob / Neon manifest
        val webAttempt = runCatching { fetchFromWebManifest() }.getOrNull()
        if (webAttempt != null && isNewerVersion(webAttempt.version, currentVersion)) {
            return Result.success(webAttempt)
        }

        // 2. Fallback: public GitHub Releases (Vincent-Valent/synaps-android)
        val ghAttempt = runCatching { fetchFromGitHubLatest() }
        val ghManifest = ghAttempt.getOrNull()
        if (ghManifest != null && isNewerVersion(ghManifest.version, currentVersion)) {
            return Result.success(ghManifest)
        }

        if (webAttempt != null) return Result.success(null)
        if (ghManifest != null) return Result.success(null)
        return Result.failure(ghAttempt.exceptionOrNull() ?: IllegalStateException("Update check unavailable"))
    }

    private fun fetchFromWebManifest(): AndroidUpdateManifest? {
        val req = Request.Builder().url(WEB_MANIFEST_URL).get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val raw = resp.body?.string().orEmpty()
            val obj = JSONObject(raw)
            val ver = obj.optString("version")
            val url = obj.optString("downloadUrl").ifEmpty { obj.optString("installerUrl") }
            if (ver.isBlank() || !url.startsWith("https://")) return null
            val notesArr = obj.optJSONArray("notes") ?: JSONArray()
            val notes = (0 until notesArr.length()).mapNotNull { notesArr.optString(it).takeIf { s -> s.isNotBlank() } }
            return AndroidUpdateManifest(
                version = ver.removePrefix("v"),
                downloadUrl = url,
                sha256 = obj.optString("sha256", "").lowercase(),
                sizeBytes = obj.optLong("sizeBytes", 0L),
                notes = notes,
                source = "synaps-web"
            )
        }
    }

    private fun fetchFromGitHubLatest(): AndroidUpdateManifest? {
        val req = Request.Builder()
            .url(GITHUB_LATEST_URL)
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val obj = JSONObject(resp.body?.string().orEmpty())
            val tag = obj.optString("tag_name").removePrefix("v")
            val assets = obj.optJSONArray("assets") ?: JSONArray()
            var apkUrl = ""
            var apkSize = 0L
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val nm = a.optString("name")
                if (nm.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = a.optString("browser_download_url")
                    apkSize = a.optLong("size", 0L)
                    break
                }
            }
            if (tag.isBlank() || !apkUrl.startsWith("https://")) return null
            val bodyNotes = obj.optString("body", "").lines().map { it.trim() }.filter { it.isNotBlank() }
            return AndroidUpdateManifest(
                version = tag,
                downloadUrl = apkUrl,
                sha256 = "",
                sizeBytes = apkSize,
                notes = bodyNotes,
                source = "github"
            )
        }
    }

    fun downloadApkAndVerify(
        context: Context,
        manifest: AndroidUpdateManifest,
        onProgress: (Int) -> Unit,
    ): Result<File> {
        return try {
            val dir = File(context.filesDir, "updates").apply { mkdirs() }
            val outFile = File(dir, "Synaps-Android-v${manifest.version}.apk")
            val tmpFile = File(dir, "Synaps-Android-download.tmp")

            val req = Request.Builder().url(manifest.downloadUrl).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException("Download failed (HTTP ${resp.code})"))
                }
                val body = resp.body ?: return Result.failure(IllegalStateException("Empty download body"))
                val total = body.contentLength().takeIf { it > 0 } ?: manifest.sizeBytes
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                var lastPct = -1

                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { fos ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            fos.write(buf, 0, read)
                            digest.update(buf, 0, read)
                            downloaded += read
                            if (total > 0) {
                                val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }

                if (manifest.sha256.length == 64) {
                    val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actualHex.equals(manifest.sha256, ignoreCase = true)) {
                        tmpFile.delete()
                        return Result.failure(IllegalStateException("SHA-256 mismatch: expected ${manifest.sha256.take(12)}, got ${actualHex.take(12)}"))
                    }
                }

                if (outFile.exists()) outFile.delete()
                if (!tmpFile.renameTo(outFile)) {
                    tmpFile.copyTo(outFile, overwrite = true)
                    tmpFile.delete()
                }
                onProgress(100)
                Result.success(outFile)
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }
}
