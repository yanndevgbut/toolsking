package com.toolsking.id.feature.pdfsplit

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import java.io.ByteArrayOutputStream

sealed class SplitMode {
    data object EachPage : SplitMode()
    data object EveryN : SplitMode()
    data class Range(val spec: String) : SplitMode()
}

data class SplitOutput(
    val displayName: String,
    val bytes: ByteArray
)

class PdfSplitError(kind: String, cause: Throwable? = null) :
    Exception(kind, cause) {
    val kind: String = kind
}

object PdfSplitter {

    fun pageCount(context: Context, uri: Uri): Int =
        openDocument(context, uri).use { it.numberOfPages }

    /**
     * Renders the first page as a bitmap for the pick target. Scale is chosen from
     * the page box so the long side lands near [targetPx], independent of page units.
     */
    fun renderPreview(context: Context, uri: Uri, targetPx: Int = 720): android.graphics.Bitmap? =
        runCatching {
            openDocument(context, uri).use { doc ->
                if (doc.numberOfPages == 0) return@use null
                val box = doc.getPage(0).cropBox ?: doc.getPage(0).mediaBox
                val longSide = maxOf(box.width, box.height).coerceAtLeast(1f)
                val scale = targetPx / longSide
                com.tom_roush.pdfbox.rendering.PDFRenderer(doc)
                    .renderImageWithDPI(0, scale * 72f, com.tom_roush.pdfbox.rendering.ImageType.RGB)
            }
        }.getOrNull()

    /**
     * All work happens in memory on purpose: source URIs from SAF are streams that we
     * cannot seek, and writing each output to a temp file first doubles the bytes touched.
     * Caller persists the returned byte arrays to the tree the user picked.
     */
    fun split(
        context: Context,
        uri: Uri,
        baseName: String,
        mode: SplitMode,
        everyN: Int,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
    ): List<SplitOutput> {
        val doc = openDocument(context, uri)
        val total = doc.numberOfPages
        if (total == 0) {
            doc.close()
            throw PdfSplitError("EMPTY")
        }

        val jobs: List<Pair<String, List<Int>>> = when (mode) {
            SplitMode.EachPage -> (0 until total).map { page ->
                "%s_page-%d.pdf".format(baseName, page + 1) to listOf(page)
            }

            is SplitMode.EveryN -> {
                val n = everyN.coerceAtLeast(1)
                (0 until total step n).map { start ->
                    val end = minOf(start + n, total)
                    "%s_%d-%d.pdf".format(baseName, start + 1, end) to (start until end).toList()
                }
            }

            is SplitMode.Range -> {
                val pages = parseRange(mode.spec, total)
                    ?: throw PdfSplitError("RANGE")
                listOf("%s_%s.pdf".format(baseName, compressRange(pages)) to pages.map { it - 1 })
            }
        }

        val result = ArrayList<SplitOutput>(jobs.size)
        try {
            jobs.forEachIndexed { index, (name, indices) ->
                val out = PDDocument()
                try {
                    indices.forEach { out.importPage(doc.getPage(it)) }
                    val stream = ByteArrayOutputStream()
                    out.save(stream)
                    result += SplitOutput(name, stream.toByteArray())
                } finally {
                    out.close()
                }
                onProgress(index + 1, jobs.size)
            }
        } finally {
            doc.close()
        }
        return result
    }

    private fun openDocument(context: Context, uri: Uri): PDDocument {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw PdfSplitError("OPEN")
        return try {
            PDDocument.load(stream)
        } catch (e: InvalidPasswordException) {
            throw PdfSplitError("ENCRYPTED", e)
        } catch (e: Exception) {
            throw PdfSplitError("CORRUPT", e)
        }
    }

    /** "1-3, 5, 8-12" -> [1,2,3,5,8,...,12]. Null when the spec is malformed. */
    fun parseRange(spec: String, total: Int): List<Int>? {
        val pages = LinkedHashSet<Int>()
        spec.split(',', ';', ' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { token ->
                if (token.contains('-')) {
                    val parts = token.split('-')
                    if (parts.size != 2) return null
                    val from = parts[0].trim().toIntOrNull() ?: return null
                    val to = parts[1].trim().toIntOrNull() ?: return null
                    if (from > to) return null
                    for (p in from..to) {
                        if (p !in 1..total) return null
                        pages += p
                    }
                } else {
                    val p = token.toIntOrNull() ?: return null
                    if (p !in 1..total) return null
                    pages += p
                }
            }
        return if (pages.isEmpty()) null else pages.toList()
    }

    private fun compressRange(pages: List<Int>): String {
        val parts = mutableListOf<String>()
        var i = 0
        while (i < pages.size) {
            var j = i
            while (j + 1 < pages.size && pages[j + 1] == pages[j] + 1) j++
            parts += if (i == j) "${pages[i]}" else "${pages[i]}-${pages[j]}"
            i = j + 1
        }
        return parts.joinToString("_")
    }
}
