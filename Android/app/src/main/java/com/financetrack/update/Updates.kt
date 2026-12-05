package com.financetrack.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.financetrack.BuildConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private const val REPO = "anirudh-m-k/Finance-Track"
private const val API_LATEST = "https://api.github.com/repos/$REPO/releases/latest"
private const val DOWNLOAD_PREFIX = "https://github.com/$REPO/releases/download/"

@Serializable
data class UpdateInfo(
    val tag: String = "",
    val versionName: String = "",
    val apkUrl: String = "",
    val sha256: String? = null,
    val releaseUrl: String = "",
    val notes: String = "",
    val publishedAt: String = "",
    val assetName: String = "",
)

@Serializable
private data class GhRelease(
    val tag_name: String = "",
    val name: String = "",
    val body: String = "",
    val html_url: String = "",
    val published_at: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GhAsset> = emptyList(),
)

@Serializable
private data class GhAsset(
    val name: String = "",
    val browser_download_url: String = "",
    val digest: String? = null,
)

private val json = Json { ignoreUnknownKeys = true }

class UpdateChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun latest(): UpdateInfo? {
        val request = Request.Builder().url(API_LATEST)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "FinanceTrack-Android")
            .get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val release = json.decodeFromString(GhRelease.serializer(), response.body?.string().orEmpty())
            if (release.draft || release.prerelease) return null
            val apk = release.assets.firstOrNull { it.name.endsWith("-release.apk") }
                ?: release.assets.firstOrNull { it.name.endsWith(".apk") }
                ?: return null
            val assetVersion = Regex("""FinanceTrack-([0-9]+(?:\.[0-9]+)*)-release\.apk""")
                .find(apk.name)?.groupValues?.getOrNull(1)
            val latestVersion = assetVersion
                ?: release.tag_name.removePrefix("v").takeIf { it.matches(Regex("""[0-9]+(?:\.[0-9]+)*""")) }
                ?: return null
            if (compareVersions(latestVersion, BuildConfig.VERSION_NAME) <= 0) return null
            val sha = apk.digest?.removePrefix("sha256:")?.takeIf { it.length == 64 }
            return UpdateInfo(
                tag = release.tag_name,
                versionName = latestVersion,
                apkUrl = apk.browser_download_url,
                sha256 = sha,
                releaseUrl = release.html_url,
                notes = release.body,
                publishedAt = release.published_at,
                assetName = apk.name,
            )
        }
    }

    companion object {
        fun compareVersions(a: String, b: String): Int {
            val pa = a.split('.').mapNotNull { it.toIntOrNull() }
            val pb = b.split('.').mapNotNull { it.toIntOrNull() }
            val size = maxOf(pa.size, pb.size)
            for (i in 0 until size) {
                val x = pa.getOrElse(i) { 0 }
                val y = pb.getOrElse(i) { 0 }
                if (x != y) return x.compareTo(y)
            }
            return 0
        }
    }
}

class UpdateStore(context: Context) {
    private val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)

    fun save(info: UpdateInfo?) {
        if (info == null) {
            prefs.edit().remove(KEY).apply()
        } else {
            prefs.edit().putString(KEY, json.encodeToString(UpdateInfo.serializer(), info)).apply()
        }
    }

    fun load(): UpdateInfo? = prefs.getString(KEY, null)?.let {
        runCatching { json.decodeFromString(UpdateInfo.serializer(), it) }.getOrNull()
    }

    companion object { private const val KEY = "latest" }
}

class UpdateInstaller(private val context: Context) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    fun download(info: UpdateInfo, onProgress: (Int) -> Unit): File {
        require(info.apkUrl.startsWith(DOWNLOAD_PREFIX)) { "Unexpected update URL" }
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, info.assetName.ifBlank { "FinanceTrack-${info.versionName}.apk" })
        val request = Request.Builder().url(info.apkUrl).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Download failed (${response.code})")
            val body = response.body ?: error("Empty download")
            val total = body.contentLength().takeIf { it > 0 } ?: -1L
            body.byteStream().use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    var written = 0L
                    while (input.read(buffer).also { read = it } > 0) {
                        output.write(buffer, 0, read)
                        written += read
                        if (total > 0) onProgress(((written * 100) / total).toInt().coerceIn(0, 100))
                    }
                }
            }
        }
        info.sha256?.let { expected ->
            val actual = sha256(file)
            if (!actual.equals(expected, ignoreCase = true)) {
                file.delete()
                error("Downloaded file checksum does not match the release")
            }
        }
        return file
    }

    fun install(file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun canInstall(): Boolean =
        android.os.Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

    fun unknownSourcesIntent(): Intent? =
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                .setData(Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else null

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            var read: Int
            while (input.read(buffer).also { read = it } > 0) digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
