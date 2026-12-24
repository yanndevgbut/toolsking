package com.toolsking.id.feature.tiktok

import org.json.JSONObject
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** One downloadable variant returned by a scrape source. */
data class TikTokOption(
    val type: String,
    /** String key resolved by the screen: dlHd / dlSd / dlWm / dlAudio. */
    val labelKey: String,
    val ext: String,
    val url: String
)

data class TikTokResult(
    val source: String,
    val id: String,
    val title: String,
    val authorUnique: String,
    val authorNick: String,
    /** Still frame used as the video cover / poster. */
    val cover: String?,
    val options: List<TikTokOption>
)

sealed interface ScrapeOutcome {
    data class Ok(val result: TikTokResult) : ScrapeOutcome
    data class Fail(val error: String) : ScrapeOutcome
}

/**
 * Kotlin port of the Node tiktok-scraper: metadata + download links only.
 * Source 1 is tikwm.com (JSON API), source 2 is ssstik.io (HTML fallback).
 * No auth, no captcha, no WebView.
 *
 * This is the only tool in the app that talks to the network. Offline tools never
 * touch this class.
 */
object TikTokScraper {

    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/126.0.0.0 Safari/537.36"

    private const val TIKWM = "https://www.tikwm.com"
    private const val TIMEOUT_MS = 30_000

    private val URL_RE = Regex("^https?://((www|vm|vt|m)\\.)?tiktok\\.com/.+", RegexOption.IGNORE_CASE)

    fun isTikTokUrl(u: String): Boolean = URL_RE.matches(u.trim())

    fun refererFor(source: String): String =
        if (source == "ssstik") "https://ssstik.io/" else "$TIKWM/"

    fun scrape(inputUrl: String): ScrapeOutcome {
        val raw = inputUrl.trim()
        if (!isTikTokUrl(raw)) return ScrapeOutcome.Fail("invalid_url")
        val url = resolveShortLink(raw)

        var lastError = "unknown"
        for (src in listOf("tikwm", "ssstik")) {
            try {
                val out = if (src == "tikwm") scrapeTikwm(url) else scrapeSsstik(url)
                if (out.options.isNotEmpty()) return ScrapeOutcome.Ok(out)
                lastError = "no_download"
            } catch (e: Exception) {
                lastError = e.message ?: "error"
            }
        }
        return ScrapeOutcome.Fail(lastError)
    }

    /* ----------------------------- source 1: tikwm ----------------------------- */

    private fun scrapeTikwm(url: String): TikTokResult {
        val api = "$TIKWM/api/?url=${URLEncoder.encode(url, "UTF-8")}&hd=1"
        val body = getText(
            api,
            mapOf("Accept" to "application/json", "Referer" to "$TIKWM/")
        )
        val json = JSONObject(body)
        if (json.optInt("code", -1) != 0) {
            throw IOException("tikwm error: ${json.optString("msg")}")
        }
        val d = json.optJSONObject("data") ?: throw IOException("tikwm: no data")
        val author = d.optJSONObject("author")

        val options = ArrayList<TikTokOption>()
        fun add(type: String, labelKey: String, ext: String, value: String?) {
            val u = absUrl(value) ?: return
            if (options.none { it.url == u }) {
                options.add(TikTokOption(type, labelKey, ext, u))
            }
        }
        add("no_watermark_hd", "dlHd", "mp4", str(d, "hdplay"))
        add("no_watermark", "dlSd", "mp4", str(d, "play"))
        add("watermark", "dlWm", "mp4", str(d, "wmplay"))
        add("audio", "dlAudio", "mp3", str(d, "music"))

        return TikTokResult(
            source = "tikwm",
            id = raw(d.opt("id")),
            title = raw(d.opt("title")),
            authorUnique = raw(author?.opt("unique_id")),
            authorNick = raw(author?.opt("nickname")),
            cover = absUrl(str(d, "cover") ?: str(d, "origin_cover")),
            options = options
        )
    }

    /* ----------------------------- source 2: ssstik ---------------------------- */

    private fun scrapeSsstik(url: String): TikTokResult {
        // 1) landing page, only for the session cookie
        val landing = (URL("https://ssstik.io/en").openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "text/html")
        }
        val cookie = try {
            landing.responseCode
            landing.headerFields["Set-Cookie"].orEmpty()
                .map { it.substringBefore(';') }
                .filter { it.isNotBlank() }
                .joinToString("; ")
                .ifBlank { null }
        } catch (e: Exception) {
            null
        } finally {
            runCatching { landing.inputStream.close() }
            landing.disconnect()
        }

        // 2) htmx form POST
        val conn = (URL("https://ssstik.io/abc?url=dl").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", UA)
            setRequestProperty("Accept", "text/html")
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("HX-Request", "true")
            setRequestProperty("HX-Current-URL", "https://ssstik.io/en")
            setRequestProperty("Origin", "https://ssstik.io")
            setRequestProperty("Referer", "https://ssstik.io/en")
            if (cookie != null) setRequestProperty("Cookie", cookie)
        }
        val html: String = try {
            val form = "id=${URLEncoder.encode(url, "UTF-8")}&locale=en&tt=1"
            conn.outputStream.use { it.write(form.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) throw IOException("ssstik HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }

        // 3) parse result links
        val linkTags = Regex("""<a\b[^>]*class="[^"]*download_link[^"]*"[^>]*>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { it.value }
            .toList()
        if (linkTags.isEmpty()) throw IOException("ssstik: no download links")

        val options = ArrayList<TikTokOption>()
        for (tag in linkTags) {
            val cls = attr(tag, "class") ?: ""
            val href = attr(tag, "href") ?: continue
            if (!href.startsWith("http://", true) && !href.startsWith("https://", true)) continue
            // HD links sit behind an htmx reward endpoint; only direct links are usable here.
            if (cls.contains("without_watermark_hd")) continue
            val type: String
            val labelKey: String
            val ext: String
            when {
                cls.contains("without_watermark") -> {
                    type = "no_watermark"; labelKey = "dlSd"; ext = "mp4"
                }
                Regex("""\bmusic\b""").containsMatchIn(cls) -> {
                    type = "audio"; labelKey = "dlAudio"; ext = "mp3"
                }
                else -> continue
            }
            if (options.none { it.url == href }) {
                options.add(TikTokOption(type, labelKey, ext, href))
            }
        }

        val caption = Regex("""<p class="ssr-caption">([\s\S]*?)</p>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")?.trim().orEmpty()
        val authorNick = Regex("""<div class="ssr-author">\s*<h2>([\s\S]*?)</h2>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")?.trim().orEmpty()
        val id = Regex("""video/(\d+)""").find(url)?.groupValues?.get(1).orEmpty()
        val poster = Regex("""class="ssr-poster"[^>]*background-image:[^;]*url\(['"]?([^'")]+)""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.takeIf { it.startsWith("http") }

        return TikTokResult(
            source = "ssstik",
            id = id,
            title = caption,
            authorUnique = "",
            authorNick = authorNick,
            cover = poster,
            options = options
        )
    }

    /* --------------------------------- download -------------------------------- */

    /** Downloads the cover still as a bitmap, or null when it cannot be decoded. */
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

    /* ---------------------------------- helpers -------------------------------- */

    private fun getText(url: String, headers: Map<String, String>): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", UA)
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun resolveShortLink(url: String): String {
        return try {
            val u = URL(url)
            val host = u.host.lowercase()
            val isShort = host == "vm.tiktok.com" || host == "vt.tiktok.com" || u.path.startsWith("/t/")
            if (!isShort) return url
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", UA)
            }
            val code = conn.responseCode
            val loc = conn.getHeaderField("Location")
            conn.disconnect()
            if (loc != null && code in 300..399) URL(URL(url), loc).toString() else url
        } catch (e: Exception) {
            url
        }
    }

    private fun absUrl(value: String?): String? {
        val v = value?.trim().orEmpty()
        if (v.isEmpty()) return null
        return when {
            v.startsWith("http://") || v.startsWith("https://") -> v
            v.startsWith("//") -> "https:$v"
            v.startsWith("/") -> TIKWM + v
            else -> null
        }
    }

    private fun str(obj: JSONObject, key: String): String? =
        if (obj.isNull(key)) null else obj.optString(key).ifBlank { null }

    private fun raw(value: Any?): String = when (value) {
        null, JSONObject.NULL -> ""
        else -> value.toString().trim()
    }

    private fun attr(tag: String, name: String): String? =
        Regex("""\b$name\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
            .find(tag)?.groupValues?.get(1)
}
