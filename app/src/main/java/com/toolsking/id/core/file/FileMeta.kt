package com.toolsking.id.core.file

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

data class FileInfo(
    val uri: Uri,
    val name: String,
    val size: Long,
    val mime: String
) {
    val readableSize: String
        get() = when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> "%.0f KB".format(size / 1024f)
            else -> "%.1f MB".format(size / (1024f * 1024f))
        }
}

object FileMeta {
    fun read(context: Context, uri: Uri): FileInfo {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
            if (c.moveToFirst()) {
                if (nameIdx >= 0 && !c.isNull(nameIdx)) name = c.getString(nameIdx)
                if (sizeIdx >= 0 && !c.isNull(sizeIdx)) size = c.getLong(sizeIdx)
            }
        }
        val mime = context.contentResolver.getType(uri) ?: guessMime(name)
        return FileInfo(uri, name, size, mime)
    }

    fun guessMime(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "pdf" -> "application/pdf"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "bmp" -> "image/bmp"
        "heic", "heif" -> "image/heic"
        else -> "application/octet-stream"
    }
}
