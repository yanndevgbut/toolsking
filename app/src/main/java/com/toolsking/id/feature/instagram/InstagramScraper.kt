package com.toolsking.id.feature.instagram

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** One downloadable media item from an Instagram post / reel. */
data class IgMedia(
    val type: String,
    val index: Int,
    val url: String,
    val thumbnail: String?
)

data class IgResult(
    val source: String,
    val shortcode: String,
    val mediaType: String,
    val author: String,
    val caption: String,
    val thumbnail: String?,
    val downloads: List<IgMedia>
)

sealed interface IgOutcome {
    data class Ok(val result: IgResult) : IgOutcome
    data class Fail(val error: String) : IgOutcome
}

/**
 * Kotlin port of the Node instagram-scraper: metadata + download links only.
 * Source 1 is instagrab.me (form POST, JSON), source 2 is curl-x.com (JSON API).
 * No auth, no captcha, no WebView.
 */
object InstagramScraper {

    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/126.0.0.0 Safari/537.36"

    private const val TIMEOUT_MS = 30_000

    private val URL_RE = Regex("^https?://(www\\.)?instagram\\.com/.+", RegexOption.IGNORE_CASE)

    fun isInstagramUrl(u: String): Boolean = URL_RE.matches(u.trim())

    fun shortcodeFrom(url: String): String =
        Regex("""instagram\.com/(?:[^/]+/)?(?:p|reel|reels|tv)/([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE)
            .find(url)?.groupValues?.get(1).orEmpty()

    fun scrape(inputUrl: String): IgOutcome {
        val raw = inputUrl.trim()
        if (!isInstagramUrl(raw)) return IgOutcome.Fail("invalid_url")

        var lastError = "unknown"
        for (src in listOf("instagrab", "curlx")) {
            try {
                val out = if (src == "instagrab") scrapeInstagrab(raw) else scrapeCurlx(raw)
                if (out.downloads.isNotEmpty()) return IgOutcome.Ok(out)
                lastError = "no_download"
            } catch (e: Exception) {
                lastError = e.message ?: "error"
            }
        }
        return IgOutcome.Fail(lastError)
    }

    /* ---------------------------- source 1: instagrab --------------------------- */

    private fun scrapeInstagrab(url: String): IgResult {
        val body = "url=${URLEncoder.encode(url, "UTF-8")}"
        val text = postText(
            "https://instagrab.me/instagram.php",
            body,
            mapOf(
                "Accept" to "application/json",
                "Content-Type" to "application/x-www-form-urlencoded",
                "Origin" to "https://instagrab.me",
                "Referer" to "https://instagrab.me/"
            )
        )
        val data = JSONObject(text)
        if (data.has("error") && !data.isNull("error")) {
            throw IOException("instagrab: ${data.optString("error")}")
        }

        val downloads = ArrayList<IgMedia>()
        val type = data.optString("type")
        if (type == "carousel" && data.optJSONArray("items") != null) {
            val items = data.getJSONArray("items")
            for (i in 0 until items.length()) {
                val item = items.getJSONObject(i)
                val mediaUrl = item.optString("url")
                if (mediaUrl.isBlank()) continue
                downloads.add(
                    IgMedia(
                        type = if (item.optString("type") == "video") "video" else "photo",
                        index = i,
                        url = mediaUrl,
                        thumbnail = optStringOrNull(item, "thumbnail")
                    )
                )
            }
        } else {
            val mediaUrl = data.optString("url")
            if (mediaUrl.isBlank()) throw IOException("instagrab: no media in response")
            downloads.add(
                IgMedia(
                    type = if (type == "video") "video" else "photo",
                    index = 0,
                    url = mediaUrl,
                    thumbnail = optStringOrNull(data, "thumbnail")
                )
            )
        }

        return IgResult(
            source = "instagrab",
            shortcode = shortcodeFrom(url),
            mediaType = if (type.isBlank()) "unknown" else type,
            author = data.optString("author"),
            caption = data.optString("caption"),
            thumbnail = optStringOrNull(data, "thumbnail"),
            downloads = downloads
        )
    }

    /* ----------------------------- source 2: curl-x ----------------------------- */

    private fun scrapeCurlx(url: String): IgResult {
        val payload = JSONObject().put("url", url).toString()
        val text = postText(
            "https://www.curl-x.com/api/extract",
            payload,
            mapOf(
                "Accept" to "application/json",
                "Content-Type" to "application/json",
                "Origin" to "https://www.curl-x.com",
                "Referer" to "https://www.curl-x.com/instagram-video-downloader"
            )
        )
        val data = JSONObject(text)
        if (data.has("error") && !data.isNull("error")) {
            val code = data.optString("code")
            throw IOException("curl-x: ${data.optString("error")}${if (code.isNotBlank()) " ($code)" else ""}")
        }
        val media = data.optJSONArray("media") ?: throw IOException("curl-x: no media in response")
        if (media.length() == 0) throw IOException("curl-x: no media in response")

        val downloads = ArrayList<IgMedia>()
        for (i in 0 until media.length()) {
            val item = media.getJSONObject(i)
            val variants = item.optJSONArray("variants") ?: continue
            if (variants.length() == 0) continue
            val best = variants.getJSONObject(0)
            val mediaUrl = best.optString("url")
            if (mediaUrl.isBlank()) continue
            downloads.add(
                IgMedia(
                    type = if (item.optString("type") == "video") "video" else "photo",
                    index = i,
                    url = mediaUrl,
                    thumbnail = optStringOrNull(item, "thumbnailUrl")
                )
            )
        }
        if (downloads.isEmpty()) throw IOException("curl-x: no downloadable variants")

        return IgResult(
            source = "curlx",
            shortcode = shortcodeFrom(url),
            mediaType = if (media.length() > 1) "carousel" else media.getJSONObject(0).optString("type"),
            author = data.optString("author"),
            caption = data.optString("text"),
            thumbnail = optStringOrNull(media.getJSONObject(0), "thumbnailUrl"),
            downloads = downloads
        )
    }

    /* --------------------------------- download --------------------------------- */

    /** Downloads the thumbnail still as a bitmap, or null when it cannot be decoded. */
    fun fetchBitmap(url: String, referer: String): android.graphics.Bitmap? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Referer", referer)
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

    fun refererFor(source: String): String =
        if (source == "curlx") "https://www.curl-x.com/" else "https://instagrab.me/"

    /** Streams the media bytes straight into [out]. Caller owns [out]. */
    fun downloadTo(url: String, referer: String, out: OutputStream) {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "*/*")
            setRequestProperty("Referer", referer)
        }
        try {
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            conn.inputStream.use { input -> input.copyTo(out) }
        } finally {
            conn.disconnect()
        }
    }

    /* ---------------------------------- helpers --------------------------------- */

    private fun postText(url: String, body: String, headers: Map<String, String>): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", UA)
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun optStringOrNull(obj: JSONObject, key: String): String? =
        if (obj.isNull(key)) null else obj.optString(key).ifBlank { null }
}
