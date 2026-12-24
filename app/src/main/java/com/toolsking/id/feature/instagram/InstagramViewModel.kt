package com.toolsking.id.feature.instagram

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

data class InstagramUiState(
    val url: String = "",
    val fetching: Boolean = false,
    val result: IgResult? = null,
    /** Cover still for the scraped post, decoded off the main thread. */
    val cover: Bitmap? = null,
    /** "URL" or "FETCH" */
    val errorKey: String? = null,
    val treeUri: Uri? = null,
    /** Index of the media currently downloading, null when idle. */
    val downloadingIndex: Int? = null,
    val savedName: String? = null,
    /** Cache copy of the last download, kept so the result can be shared. */
    val shareFile: File? = null,
    /** "DONE" or "FAIL" */
    val infoKey: String? = null
)

class InstagramViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(InstagramUiState())
    val state: StateFlow<InstagramUiState> = _state.asStateFlow()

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
            downloadingIndex = null,
            savedName = null,
            shareFile = null,
            infoKey = null
        )
    }

    fun fetch() {
        val current = _state.value
        if (current.fetching) return
        val url = current.url.trim()
        if (!InstagramScraper.isInstagramUrl(url)) {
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
            val outcome = withContext(Dispatchers.IO) { InstagramScraper.scrape(url) }
            when (outcome) {
                is IgOutcome.Ok -> {
                    _state.update { it.copy(fetching = false, result = outcome.result) }
                    val coverUrl = outcome.result.thumbnail
                    val cover = if (coverUrl == null) null else withContext(Dispatchers.IO) {
                        InstagramScraper.fetchBitmap(coverUrl, InstagramScraper.refererFor(outcome.result.source))
                    }
                    _state.update { it.copy(cover = cover) }
                }
                is IgOutcome.Fail -> _state.update {
                    it.copy(
                        fetching = false,
                        errorKey = if (outcome.error == "invalid_url") "URL" else "FETCH"
                    )
                }
            }
        }
    }

    fun download(media: IgMedia) {
        val current = _state.value
        val result = current.result ?: return
        if (current.downloadingIndex != null) return
        _state.update {
            it.copy(
                downloadingIndex = media.index,
                infoKey = null,
                errorKey = null,
                savedName = null,
                shareFile = null
            )
        }
        viewModelScope.launch {
            val name = fileName(result, media)
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val cacheDir = File(app.cacheDir, "instagram").apply { mkdirs() }
                    val cached = File(cacheDir, name)
                    FileOutputStream(cached).use { out ->
                        InstagramScraper.downloadTo(
                            media.url,
                            InstagramScraper.refererFor(result.source),
                            out
                        )
                    }
                    // Cache copy is for sharing; the SAF write is the durable result.
                    current.treeUri?.let { tree ->
                        val mime = if (media.type == "video") "video/mp4" else "image/jpeg"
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
                        downloadingIndex = null,
                        savedName = name,
                        shareFile = saved,
                        infoKey = "DONE"
                    )
                } else {
                    it.copy(downloadingIndex = null, infoKey = "FAIL")
                }
            }
        }
    }

    private fun fileName(result: IgResult, media: IgMedia): String {
        val author = result.author.ifBlank { "instagram" }
        val code = result.shortcode.ifBlank { "post" }
        val suffix = "${media.index}_${media.type}"
        val base = "${author}_${code}_$suffix".replace(Regex("[^A-Za-z0-9._-]"), "_")
        return "$base.${if (media.type == "video") "mp4" else "jpg"}"
    }
}
