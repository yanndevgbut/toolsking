package com.toolsking.id.core.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** What the update checker found. */
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    /** A newer release exists on GitHub. */
    data class Available(val version: String, val notes: String, val apkUrl: String) : UpdateState
    data object UpToDate : UpdateState
    data class Failed(val message: String) : UpdateState
    /** APK downloaded, ready to install. */
    data class Downloaded(val apk: File) : UpdateState
    data object Downloading : UpdateState
}

/**
 * Checks GitHub Releases for a newer version and downloads the APK.
 *
 * Repo: https://github.com/yanndevgbut/toolsking
 * A release counts as an update when its tag differs from the installed
 * versionName and its tag is not older (tags are compared as v<major>.<minor>).
 */
object UpdateChecker {

    private const val LATEST_URL =
        "https://api.github.com/repos/yanndevgbut/toolsking/releases/latest"

    /** Set from BuildConfig by the app so the checker stays dependency-free. */
    @Volatile
    var installedVersion: String = "1.0"

    @Volatile
    var state: UpdateState = UpdateState.Idle

    suspend fun check(): UpdateState = withContext(Dispatchers.IO) {
        state = UpdateState.Checking
        try {
            val conn = URL(LATEST_URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "toolsking-app")
            val code = conn.responseCode
            if (code != 200) {
                state = UpdateState.Failed("HTTP $code")
                return@withContext state
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val json = JSONObject(body)
            val tag = json.optString("tag_name").removePrefix("v")
            val notes = json.optString("body").orEmpty()
            val apkUrl = json.optJSONArray("assets")?.let { arr ->
                (0 until arr.length())
                    .mapNotNull { arr.optJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk") }
                    ?.optString("browser_download_url")
            }
            if (tag.isEmpty() || apkUrl.isNullOrEmpty()) {
                state = UpdateState.Failed("no apk asset")
                return@withContext state
            }
            if (isNewer(tag, installedVersion)) {
                android.util.Log.d("UpdateChecker", "update available: $tag > $installedVersion")
                state = UpdateState.Available(tag, notes, apkUrl)
            } else {
                android.util.Log.d("UpdateChecker", "up to date: $tag vs $installedVersion")
                state = UpdateState.UpToDate
            }
            state
        } catch (e: Exception) {
            android.util.Log.e("UpdateChecker", "check failed: ${e.javaClass.simpleName}: ${e.message}")
            state = UpdateState.Failed(e.message ?: "error")
            state
        }
    }

    suspend fun download(apkUrl: String): UpdateState = withContext(Dispatchers.IO) {
        state = UpdateState.Downloading
        try {
            val conn = URL(apkUrl).openConnection() as HttpURLConnection
            conn.connectTimeout = 20000
            conn.readTimeout = 30000
            conn.instanceFollowRedirects = true
            val code = conn.responseCode
            if (code !in 200..299) {
                android.util.Log.e("UpdateChecker", "download HTTP $code")
                state = UpdateState.Failed("HTTP $code")
                return@withContext state
            }
            val tmp = File.createTempFile("toolsking_update", ".apk")
            conn.inputStream.use { input ->
                tmp.outputStream().use { output -> input.copyTo(output) }
            }
            conn.disconnect()
            android.util.Log.d("UpdateChecker", "downloaded ${tmp.length()} bytes to ${tmp.absolutePath}")
            state = UpdateState.Downloaded(tmp)
            state
        } catch (e: Exception) {
            android.util.Log.e("UpdateChecker", "download failed: ${e.javaClass.simpleName}: ${e.message}")
            state = UpdateState.Failed(e.message ?: "download failed")
            state
        }
    }

    /** Opens the system installer for the downloaded APK. */
    fun install(context: Context, apk: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", apk
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** Compares "1.2" style tags. Returns true when [tag] is newer than [installed]. */
    private fun isNewer(tag: String, installed: String): Boolean = runCatching {
        val a = tag.split('.').map { it.trim().toIntOrNull() ?: 0 }
        val b = installed.split('.').map { it.trim().toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return@runCatching x > y
        }
        false
    }.getOrDefault(false)
}
