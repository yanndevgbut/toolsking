package com.toolsking.id.feature.youtube

import org.json.JSONObject
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

/** One downloadable stream from YouTube's player response. */
data class YtFormat(
    val itag: Int,
    /** "muxed" (video+audio), "video" (video only), "audio" (audio only). */
    val kind: String,
    /** Human detail: "360p", "720p", "M4A". */
    val detail: String,
    val ext: String,
    val url: String,
    val sizeBytes: Long?,
    val height: Int?
)

data class YtResult(
    val videoId: String,
    val title: String,
    val author: String,
    val durationSec: Int,
    val viewCount: Long,
    val thumbnail: String?,
    val formats: List<YtFormat>
)

sealed interface YtOutcome {
    data class Ok(val result: YtResult) : YtOutcome
    data class Fail(val error: String) : YtOutcome
}

/**
 * Kotlin port of metadata.js: talks to YouTube's InnerTube player endpoint with the
 * ANDROID_VR client, which hands back direct (un-ciphered) stream URLs. Same fields
 * as the Node script: id, title, channel, duration, views, thumbnail, formats.
 *
 * Only progressive (muxed) and single-track adaptive streams are exposed; the app
 * does not mux separate video+audio tracks on device.
 */
object YouTubeScraper {

    private const val UA =
        "com.google.android.youtube/19.44.38 (Linux; U; Android 11) gzip"

    private const val PLAYER_URL =
        "https://www.youtube.com/youtubei/v1/player?key=AIzaSyAO_FJ2SlqU8Q4STEHLGCilw_Y9_11qcW8"

    private const val TIMEOUT_MS = 30_000

    private val URL_RE = Regex(
        "^https?://((www|m|music)\\.)?(youtube\\.com|youtu\\.be)/.+",
        RegexOption.IGNORE_CASE
    )

    private val ID_PATTERNS = listOf(
        Regex("""youtu\.be/([A-Za-z0-9_-]{6,})"""),
        Regex("""[?&]v=([A-Za-z0-9_-]{6,})"""),
        Regex("""youtube\.com/shorts/([A-Za-z0-9_-]{6,})"""),
        Regex("""youtube\.com/live/([A-Za-z0-9_-]{6,})"""),
        Regex("""youtube\.com/embed/([A-Za-z0-9_-]{6,})"""),
        Regex("""youtube\.com/v/([A-Za-z0-9_-]{6,})""")
    )

    fun isYouTubeUrl(u: String): Boolean = URL_RE.matches(u.trim())

    fun videoIdFrom(url: String): String? {
        val u = url.trim()
        for (re in ID_PATTERNS) {
            val m = re.find(u) ?: continue
            return m.groupValues[1]
        }
        return null
    }

    fun scrape(inputUrl: String): YtOutcome {
        val raw = inputUrl.trim()
        if (!isYouTubeUrl(raw)) return YtOutcome.Fail("invalid_url")
        val id = videoIdFrom(raw) ?: return YtOutcome.Fail("invalid_url")
        return try {
            val r = fetchPlayer(id)
            android.util.Log.d("YtScraper", "ok formats=${r.formats.size}")
            YtOutcome.Ok(r)
        } catch (e: Exception) {
            android.util.Log.d("YtScraper", "fail: ${e.message}", e)
            YtOutcome.Fail(e.message ?: "error")
        }
    }

    private fun fetchPlayer(videoId: String): YtResult {
        val client = JSONObject()
            .put("clientName", "ANDROID_VR")
            .put("clientVersion", "1.60.19")
            .put("hl", "en")
            .put("gl", "US")
            .put("deviceMake", "Oculus")
            .put("deviceModel", "Quest 3")
            .put("osName", "Android")
            .put("osVersion", "12")
        val body = JSONObject()
            .put("context", JSONObject().put("client", client))
            .put("videoId", videoId)
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)
            .toString()

        val conn = (URL(PLAYER_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }
        val text = try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }

        val json = JSONObject(text)
        val status = json.optJSONObject("playabilityStatus")?.optString("status").orEmpty()
        if (status != "OK") {
            val reason = json.optJSONObject("playabilityStatus")?.optString("reason").orEmpty()
            throw IOException("player: $status${if (reason.isNotBlank()) " ($reason)" else ""}")
        }
        val details = json.optJSONObject("videoDetails") ?: throw IOException("player: no details")
        val streaming = json.optJSONObject("streamingData") ?: throw IOException("player: no streams")

        val formats = ArrayList<YtFormat>()

        // 1) Progressive streams: video + audio in one mp4 (usually itag 18, 360p).
        val progressive = streaming.optJSONArray("formats")
        if (progressive != null) {
            for (i in 0 until progressive.length()) {
                val f = progressive.optJSONObject(i) ?: continue
                val mime = f.optString("mimeType")
                if (!mime.startsWith("video/mp4")) continue
                val url = f.optString("url").ifBlank { null } ?: continue
                val height = f.optInt("height", 0)
                formats.add(
                    YtFormat(
                        itag = f.optInt("itag"),
                        kind = "muxed",
                        detail = if (height > 0) "${height}p" else "MP4",
                        ext = "mp4",
                        url = url,
                        sizeBytes = f.optString("contentLength").toLongOrNull(),
                        height = height
                    )
                )
            }
        }

        // 2) Adaptive video-only mp4 (H.264). Keep the best per height, top 3 heights.
        val adaptive = streaming.optJSONArray("adaptiveFormats")
        if (adaptive != null) {
            val bestVideo = LinkedHashMap<Int, YtFormat>()
            var bestAudio: YtFormat? = null
            var bestAudioBitrate = -1
            for (i in 0 until adaptive.length()) {
                val f = adaptive.optJSONObject(i) ?: continue
                val mime = f.optString("mimeType")
                val url = f.optString("url").ifBlank { null } ?: continue
                val itag = f.optInt("itag")
                if (mime.startsWith("video/mp4")) {
                    val vcodec = f.optString("vcodec")
                    // ANDROID_VR omits vcodec; itag 399/398/397/396/394 are AV1. Restrict to H.264 itags.
                    if (vcodec.isNotBlank() && !vcodec.startsWith("avc1")) continue
                    val h264Itag = itag in setOf(137, 136, 135, 134, 133, 160, 18)
                    if (vcodec.isBlank() && !h264Itag) continue
                    val height = f.optInt("height", 0)
                    if (height <= 0) continue
                    val existing = bestVideo[height]
                    val newSize = f.optString("contentLength").toLongOrNull() ?: 0L
                    if (existing == null || (existing.sizeBytes ?: 0L) < newSize) {
                        bestVideo[height] = YtFormat(
                            itag = itag,
                            kind = "video",
                            detail = "${height}p",
                            ext = "mp4",
                            url = url,
                            sizeBytes = f.optString("contentLength").toLongOrNull(),
                            height = height
                        )
                    }
                } else if (mime.startsWith("audio/mp4")) {
                    val bitrate = f.optInt("bitrate", 0)
                    if (bitrate > bestAudioBitrate) {
                        bestAudioBitrate = bitrate
                        bestAudio = YtFormat(
                            itag = itag,
                            kind = "audio",
                            detail = "M4A",
                            ext = "m4a",
                            url = url,
                            sizeBytes = f.optString("contentLength").toLongOrNull(),
                            height = null
                        )
                    }
                }
            }
            bestVideo.keys
                .sortedDescending()
                .filter { it in 360..1080 }
                .take(3)
                .forEach { h -> bestVideo[h]?.let { formats.add(it) } }
            bestAudio?.let { formats.add(it) }
        }

        if (formats.isEmpty()) throw IOException("player: no downloadable formats")

        val thumbs = details.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
        val thumb = if (thumbs != null && thumbs.length() > 0) {
            thumbs.optJSONObject(thumbs.length() - 1)?.optString("url")?.ifBlank { null }
        } else {
            null
        }

        return YtResult(
            videoId = details.optString("videoId").ifBlank { videoId },
            title = details.optString("title"),
            author = details.optString("author"),
            durationSec = details.optString("lengthSeconds").toIntOrNull() ?: 0,
            viewCount = details.optString("viewCount").toLongOrNull() ?: 0L,
            thumbnail = thumb,
            formats = formats
        )
    }

    /* --------------------------------- download --------------------------------- */

    fun fetchBitmap(url: String): android.graphics.Bitmap? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", UA)
        }
        return try {
            if (conn.responseCode !in 200..299) null
            else conn.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    /** Streams the stream bytes straight into [out]. Caller owns [out]. */
    fun downloadTo(url: String, out: OutputStream) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "*/*")
        }
        try {
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            conn.inputStream.use { input -> input.copyTo(out) }
        } finally {
            conn.disconnect()
        }
    }
}
