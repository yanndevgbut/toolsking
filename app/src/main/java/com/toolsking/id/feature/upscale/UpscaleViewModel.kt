package com.toolsking.id.feature.upscale

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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

data class UpscaleUiState(
    /** Source image, downscaled for display. */
    val source: Bitmap? = null,
    val sourceUri: Uri? = null,
    val sourceName: String = "",
    val sourceBytes: Long = 0,
    val factor: ScaleFactor = ScaleFactor.X2,
    val filter: UpscaleFilter = UpscaleFilter.Lanczos,
    val treeUri: Uri? = null,
    val running: Boolean = false,
    /** Upscaled result kept in memory for the preview + share. */
    val result: Bitmap? = null,
    val resultBytes: Long = 0,
    val resultName: String = "",
    val errorKey: String? = null,
    val infoKey: String? = null
)

class UpscaleViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(UpscaleUiState())
    val state: StateFlow<UpscaleUiState> = _state.asStateFlow()

    fun setFactor(value: ScaleFactor) = _state.update { it.copy(factor = value, result = null, resultBytes = 0) }
    fun setFilter(value: UpscaleFilter) = _state.update { it.copy(filter = value, result = null, resultBytes = 0) }
    fun setTree(uri: Uri?) = _state.update { it.copy(treeUri = uri) }
    fun dismissError() = _state.update { it.copy(errorKey = null) }

    fun clear() = _state.update {
        it.copy(
            source = null,
            sourceUri = null,
            sourceName = "",
            sourceBytes = 0,
            result = null,
            resultBytes = 0,
            resultName = "",
            errorKey = null,
            infoKey = null
        )
    }

    fun pick(uri: Uri, displayName: String, sizeBytes: Long) {
        _state.update {
            it.copy(
                sourceUri = uri,
                sourceName = displayName,
                sourceBytes = sizeBytes,
                result = null,
                resultBytes = 0,
                resultName = "",
                errorKey = null,
                infoKey = null
            )
        }
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                com.toolsking.id.feature.imageconvert.ImageConverter.preview(getApplication(), uri, 720)
            }
            if (bmp == null) {
                _state.update { it.copy(sourceUri = null, errorKey = "DECODE") }
            } else {
                _state.update { it.copy(source = bmp) }
            }
        }
    }

    fun run() {
        val current = _state.value
        val uri = current.sourceUri ?: return
        if (current.running) return
        _state.update { it.copy(running = true, errorKey = null, infoKey = null) }

        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    ImageUpscaler.upscale(
                        getApplication(),
                        uri,
                        ImageUpscaleOptions(current.factor, current.filter)
                    )
                }.getOrNull()
            }
            if (bytes == null) {
                _state.update { it.copy(running = false, infoKey = "FAIL") }
                return@launch
            }
            val name = "${current.sourceName.substringBeforeLast('.')}_hd_${current.factor.label}.png"
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    current.treeUri?.let { tree ->
                        Saver.write(app, tree, "image/png", name, bytes)
                    }
                    val cacheDir = File(app.cacheDir, "upscaled").apply { mkdirs() }
                    val cached = File(cacheDir, name)
                    cached.writeBytes(bytes)
                    cached
                }.getOrNull()
            }
            if (saved == null) {
                _state.update { it.copy(running = false, infoKey = "FAIL") }
                return@launch
            }
            val preview: Bitmap? = withContext(Dispatchers.IO) {
                val full = BitmapFactory.decodeFile(saved.absolutePath)
                if (full == null) {
                    null
                } else {
                    val scale = 720f / maxOf(full.width, full.height)
                    if (scale < 1f) {
                        val scaled = Bitmap.createScaledBitmap(
                            full,
                            (full.width * scale).toInt().coerceAtLeast(1),
                            (full.height * scale).toInt().coerceAtLeast(1),
                            true
                        )
                        if (scaled !== full) full.recycle()
                        scaled
                    } else {
                        full
                    }
                }
            }
            _state.update {
                it.copy(
                    running = false,
                    result = preview,
                    resultBytes = bytes.size.toLong(),
                    resultName = name,
                    infoKey = "DONE"
                )
            }
        }
    }
}

private fun ImageUpscaleOptions(factor: ScaleFactor, filter: UpscaleFilter) =
    ImageUpscaler.Options(factor, filter)
