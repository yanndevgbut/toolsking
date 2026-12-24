package com.toolsking.id.feature.imageconvert

import android.app.Application
import android.graphics.Color
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.toolsking.id.core.file.FileInfo
import com.toolsking.id.core.file.FileMeta
import com.toolsking.id.core.file.Saver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ItemStatus(val info: FileInfo, val done: Boolean = false, val failed: Boolean = false)

data class ImageConvertUiState(
    val items: List<ItemStatus> = emptyList(),
    /** Still of the first selected image, drawn inside the pick target. */
    val preview: android.graphics.Bitmap? = null,
    /** Cache copies of the converted files, kept so the result can be shared. */
    val produced: List<File> = emptyList(),
    val format: OutFormat = OutFormat.JPG,
    val quality: Int = 90,
    val background: Int = Color.WHITE,
    val maxDimension: Int = 0,
    val treeUri: Uri? = null,
    val running: Boolean = false,
    val processed: Int = 0,
    val total: Int = 0,
    val errorKey: String? = null,
    val infoKey: String? = null
)

class ImageConvertViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(ImageConvertUiState())
    val state: StateFlow<ImageConvertUiState> = _state.asStateFlow()

    fun addUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val added = withContext(Dispatchers.IO) { uris.map { FileMeta.read(getApplication(), it) } }
            _state.update { current ->
                current.copy(
                    items = current.items + added.map { ItemStatus(it) },
                    errorKey = null
                )
            }
            if (_state.value.preview == null) {
                _state.value.items.firstOrNull()?.let { loadPreview(it.info.uri) }
            }
        }
    }

    private suspend fun loadPreview(uri: Uri) {
        val bmp = withContext(Dispatchers.IO) {
            ImageConverter.preview(getApplication(), uri)
        }
        _state.update { it.copy(preview = bmp) }
    }

    fun remove(index: Int) {
        val removedFirst = index == 0
        _state.update { current ->
            current.copy(
                items = current.items.filterIndexed { i, _ -> i != index },
                preview = if (removedFirst) null else current.preview
            )
        }
        if (removedFirst) {
            val next = _state.value.items.firstOrNull() ?: return
            viewModelScope.launch { loadPreview(next.info.uri) }
        }
    }

    fun clear() = _state.update {
        it.copy(items = emptyList(), preview = null, produced = emptyList(), processed = 0, total = 0)
    }
    fun setFormat(format: OutFormat) = _state.update { it.copy(format = format) }
    fun setQuality(q: Int) = _state.update { it.copy(quality = q.coerceIn(40, 100)) }
    fun setBackground(color: Int) = _state.update { it.copy(background = color) }
    fun setMaxDimension(dim: Int) = _state.update { it.copy(maxDimension = dim) }
    fun setTree(uri: Uri?) = _state.update { it.copy(treeUri = uri) }
    fun dismissError() = _state.update { it.copy(errorKey = null) }
    fun dismissInfo() = _state.update { it.copy(infoKey = null) }

    fun convert() {
        val current = _state.value
        if (current.running || current.items.isEmpty()) return
        _state.update {
            it.copy(running = true, processed = 0, total = it.items.size, produced = emptyList())
        }

        viewModelScope.launch {
            val options = ImageConverter.Options(
                format = current.format,
                quality = current.quality,
                flattenOn = if (current.format == OutFormat.JPG) current.background else Color.TRANSPARENT,
                maxDimension = current.maxDimension
            )
            var succeeded = 0
            val updated = ArrayList<ItemStatus>(current.items.size)
            val producedFiles = ArrayList<File>()

            withContext(Dispatchers.IO) {
                // Cache copies exist only for the share sheet; SAF writes are the durable result.
                val shareDir = File(getApplication<Application>().cacheDir, "converted").apply { mkdirs() }
                current.items.forEach { item ->
                    val ok = runCatching {
                        val bytes = ImageConverter.convert(getApplication(), item.info.uri, options)
                        val base = item.info.name.substringBeforeLast('.')
                        val name = "$base.${options.format.ext}"
                        current.treeUri?.let { tree ->
                            Saver.write(getApplication(), tree, options.format.mime, name, bytes)
                        }
                        val cached = File(shareDir, name)
                        cached.writeBytes(bytes)
                        producedFiles += cached
                        true
                    }.getOrDefault(false)
                    if (ok) succeeded++
                    updated += item.copy(done = ok, failed = !ok)
                    _state.update { it.copy(processed = updated.size) }
                }
            }

            _state.update {
                it.copy(
                    running = false,
                    items = updated,
                    produced = producedFiles,
                    infoKey = if (succeeded > 0) "DONE" else "FAIL"
                )
            }
        }
    }
}
