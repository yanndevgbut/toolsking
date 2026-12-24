package com.toolsking.id.feature.pdfsplit

import android.app.Application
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

data class PdfSplitUiState(
    val file: FileInfo? = null,
    val pageCount: Int = 0,
    /** First page rendered for the pick target. */
    val preview: android.graphics.Bitmap? = null,
    val mode: SplitMode = SplitMode.EachPage,
    val rangeSpec: String = "",
    val everyN: String = "2",
    val treeUri: Uri? = null,
    val running: Boolean = false,
    val progress: Int = 0,
    val progressTotal: Int = 0,
    val outputs: List<SplitOutput> = emptyList(),
    val errorKey: String? = null,
    val infoKey: String? = null
)

class PdfSplitViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(PdfSplitUiState())
    val state: StateFlow<PdfSplitUiState> = _state.asStateFlow()

    fun selectFile(uri: Uri) {
        _state.update { PdfSplitUiState(mode = it.mode, rangeSpec = it.rangeSpec, everyN = it.everyN) }
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) { FileMeta.read(getApplication(), uri) }
            val pages = withContext(Dispatchers.IO) {
                runCatching { PdfSplitter.pageCount(getApplication(), uri) }.getOrDefault(0)
            }
            _state.update {
                it.copy(
                    file = info,
                    pageCount = pages,
                    errorKey = when {
                        info.mime != "application/pdf" && !info.name.endsWith(".pdf", true) -> "NOT_PDF"
                        pages == 0 -> "CORRUPT"
                        else -> null
                    }
                )
            }
            if (pages > 0) {
                val preview = withContext(Dispatchers.IO) {
                    PdfSplitter.renderPreview(getApplication(), uri)
                }
                _state.update { it.copy(preview = preview) }
            }
        }
    }

    fun setMode(mode: SplitMode) = _state.update { it.copy(mode = mode, errorKey = null) }
    fun setRange(text: String) = _state.update { it.copy(rangeSpec = text, errorKey = null) }
    fun setEveryN(text: String) = _state.update { it.copy(everyN = text.filter { ch -> ch.isDigit() }, errorKey = null) }
    fun setTree(uri: Uri?) = _state.update { it.copy(treeUri = uri) }
    fun dismissError() = _state.update { it.copy(errorKey = null) }
    fun dismissInfo() = _state.update { it.copy(infoKey = null) }

    fun split() {
        val current = _state.value
        val file = current.file ?: return
        if (current.running) return
        val everyN = current.everyN.toIntOrNull() ?: 1

        if (current.mode is SplitMode.Range &&
            PdfSplitter.parseRange(current.rangeSpec, current.pageCount) == null
        ) {
            _state.update { it.copy(errorKey = "RANGE") }
            return
        }

        _state.update { it.copy(running = true, progress = 0, progressTotal = 0, outputs = emptyList()) }

        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    PdfSplitter.split(
                        context = getApplication(),
                        uri = file.uri,
                        baseName = file.name.substringBeforeLast('.'),
                        mode = current.mode,
                        everyN = everyN
                    ) { done, total ->
                        _state.update { it.copy(progress = done, progressTotal = total) }
                    }
                }
                val tree = current.treeUri
                if (tree != null) {
                    withContext(Dispatchers.IO) {
                        result.forEach { out ->
                            runCatching {
                                Saver.write(
                                    getApplication(),
                                    tree,
                                    "application/pdf",
                                    out.displayName,
                                    out.bytes
                                )
                            }
                        }
                    }
                }
                _state.update {
                    it.copy(
                        running = false,
                        outputs = result,
                        infoKey = "DONE",
                        progress = result.size,
                        progressTotal = result.size
                    )
                }
            } catch (e: PdfSplitError) {
                _state.update { it.copy(running = false, errorKey = e.kind) }
            } catch (e: Exception) {
                _state.update { it.copy(running = false, errorKey = "CORRUPT") }
            }
        }
    }
}
