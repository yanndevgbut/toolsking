package com.toolsking.id.feature.youtube

import android.app.Application
import android.graphics.Bitmap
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

data class YouTubeUiState(
    val url: String = "",
    val fetching: Boolean = false,
    val result: YtResult? = null,
    val cover: Bitmap? = null,
    /** "URL" or "FETCH" */
    val errorKey: String? = null,
    val treeUri: Uri? = null,
    /** itag of the stream currently downloading, null when idle. */
    val downloadingItag: Int? = null,
    val savedName: String? = null,
    val shareFile: File? = null,
    /** "DONE" or "FAIL" */
    val infoKey: String? = null
)

class YouTubeViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(YouTubeUiState())
    val state: StateFlow<YouTubeUiState> = _state.asStateFlow()

    fun setUrl(value: String) = _state.update { it.copy(url = value, errorKey = null) }

    fun setTree(uri: Uri?) = _state.update { it.copy(treeUri = uri) }

    fun clear() = _state.update {
        it.copy(
            url = "",
            result = null,
            cover = null,
            errorKey = null,
            downloadingItag = null,
            savedName = null,
            shareFile = null,
            infoKey = null
        )
    }

    fun fetch() {
        val current = _state.value
        if (current.fetching) return
        val url = current.url.trim()
        if (!YouTubeScraper.isYouTubeUrl(url) || YouTubeScraper.videoIdFrom(url) == null) {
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
            val outcome = withContext(Dispatchers.IO) { YouTubeScraper.scrape(url) }
            when (outcome) {
                is YtOutcome.Ok -> {
                    _state.update { it.copy(fetching = false, result = outcome.result) }
                    val thumbUrl = outcome.result.thumbnail
                    val cover = if (thumbUrl == null) null else withContext(Dispatchers.IO) {
                        YouTubeScraper.fetchBitmap(thumbUrl)
                    }
                    _state.update { it.copy(cover = cover) }
                }
                is YtOutcome.Fail -> _state.update {
                    it.copy(
                        fetching = false,
                        errorKey = if (outcome.error == "invalid_url") "URL" else "FETCH"
                    )
                }
            }
        }
    }

    fun download(format: YtFormat) {
        val current = _state.value
        val result = current.result ?: return
        if (current.downloadingItag != null) return
        _state.update {
            it.copy(
                downloadingItag = format.itag,
                infoKey = null,
                errorKey = null,
                savedName = null,
                shareFile = null
            )
        }
        viewModelScope.launch {
            val name = fileName(result, format)
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val cacheDir = File(app.cacheDir, "youtube").apply { mkdirs() }
                    val cached = File(cacheDir, name)
                    FileOutputStream(cached).use { out ->
                        YouTubeScraper.downloadTo(format.url, out)
                    }
                    current.treeUri?.let { tree ->
                        val mime = when (format.kind) {
                            "audio" -> "audio/mp4"
                            else -> "video/mp4"
                        }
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
                        downloadingItag = null,
                        savedName = name,
                        shareFile = saved,
                        infoKey = "DONE"
                    )
                } else {
                    it.copy(downloadingItag = null, infoKey = "FAIL")
                }
            }
        }
    }

    private fun fileName(result: YtResult, format: YtFormat): String {
        val id = result.videoId.ifBlank { "video" }
        val suffix = when (format.kind) {
            "muxed" -> "360p"
            "video" -> "${format.detail}_video"
            else -> "audio"
        }
        val base = "${id}_$suffix".replace(Regex("[^A-Za-z0-9._-]"), "_")
        return "$base.${format.ext}"
    }
}
