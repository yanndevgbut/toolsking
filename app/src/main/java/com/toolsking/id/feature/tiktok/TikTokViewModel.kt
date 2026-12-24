package com.toolsking.id.feature.tiktok

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.toolsking.id.core.file.Saver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

data class TikTokUiState(
    val url: String = "",
    val fetching: Boolean = false,
    val result: TikTokResult? = null,
    /** Cover still for the scraped video, decoded off the main thread. */
    val cover: android.graphics.Bitmap? = null,
    /** "URL" or "FETCH" */
    val errorKey: String? = null,
    val treeUri: Uri? = null,
    val downloadingType: String? = null,
    val savedName: String? = null,
    /** Cache copy kept so the result can be shared. */
    val shareFile: File? = null,
    /** "DONE" or "FAIL" */
    val infoKey: String? = null
)

class TikTokViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(TikTokUiState())
    val state: StateFlow<TikTokUiState> = _state.asStateFlow()

    fun setUrl(value: String) = _state.update {
        it.copy(url = value, errorKey = null)
    }

    fun setTree(uri: Uri?) = _state.update { it.copy(treeUri = uri) }

    fun clear() = _state.update {
        it.copy(
            url = "",
            result = null,
            cover = null,
            errorKey = null,
            downloadingType = null,
            savedName = null,
            shareFile = null,
            infoKey = null
        )
    }

    fun fetch() {
        val current = _state.value
        if (current.fetching) return
        val url = current.url.trim()
        if (!TikTokScraper.isTikTokUrl(url)) {
            _state.update { it.copy(errorKey = "URL", result = null) }
            return
        }
        _state.update {
            it.copy(
                fetching = true,
                errorKey = null,
                result = null,
                cover = null,
                infoKey = null,
                savedName = null,
                shareFile = null
            )
        }
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) { TikTokScraper.scrape(url) }
            when (outcome) {
                is ScrapeOutcome.Ok -> {
                    _state.update { it.copy(fetching = false, result = outcome.result) }
                    val coverUrl = outcome.result.cover
                    val cover = if (coverUrl == null) null else withContext(Dispatchers.IO) {
                        TikTokScraper.fetchBitmap(coverUrl, TikTokScraper.refererFor(outcome.result.source))
                    }
                    _state.update { it.copy(cover = cover) }
                }
                is ScrapeOutcome.Fail -> _state.update {
                    it.copy(
                        fetching = false,
                        errorKey = if (outcome.error == "invalid_url") "URL" else "FETCH"
                    )
                }
            }
        }
    }

    fun download(option: TikTokOption) {
        val current = _state.value
        val result = current.result ?: return
        if (current.downloadingType != null) return
        _state.update {
            it.copy(
                downloadingType = option.type,
                infoKey = null,
                errorKey = null,
                savedName = null,
                shareFile = null
            )
        }
        viewModelScope.launch {
            val name = fileName(result, option)
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val cacheDir = File(app.cacheDir, "tiktok").apply { mkdirs() }
                    val cached = File(cacheDir, name)
                    FileOutputStream(cached).use { out ->
                        TikTokScraper.downloadTo(
                            option.url,
                            TikTokScraper.refererFor(result.source),
                            out
                        )
                    }
                    // Cache copy is for sharing; the SAF write is the durable result.
                    current.treeUri?.let { tree ->
                        val mime = if (option.ext == "mp3") "audio/mpeg" else "video/mp4"
                        val target = Saver.createFile(app, tree, mime, name)
                            ?: throw IOException("SAF folder unavailable")
                        app.contentResolver.openOutputStream(target)?.use { out ->
                            cached.inputStream().use { input -> input.copyTo(out) }
                        } ?: throw IOException("SAF write failed")
                    }
                    cached
                }.getOrNull()
            }
            _state.update {
                if (saved != null) {
                    it.copy(
                        downloadingType = null,
                        savedName = name,
                        shareFile = saved,
                        infoKey = "DONE"
                    )
                } else {
                    it.copy(downloadingType = null, infoKey = "FAIL")
                }
            }
        }
    }

    private fun fileName(result: TikTokResult, option: TikTokOption): String {
        val author = result.authorUnique.ifBlank { "tiktok" }
        val id = result.id.ifBlank { "video" }
        val suffix = when (option.type) {
            "no_watermark_hd" -> "hd"
            "no_watermark" -> "sd"
            "watermark" -> "wm"
            else -> "audio"
        }
        val base = "${author}_${id}_$suffix".replace(Regex("[^A-Za-z0-9._-]"), "_")
        return "$base.${option.ext}"
    }
}
