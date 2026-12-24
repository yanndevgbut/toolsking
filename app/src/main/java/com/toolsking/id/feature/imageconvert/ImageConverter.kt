package com.toolsking.id.feature.imageconvert

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream

enum class OutFormat(val label: String, val ext: String, val mime: String) {
    JPG("JPG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WEBP", "webp", "image/webp")
}

class ImageConvertError(val kind: String, cause: Throwable? = null) : Exception(kind, cause)

object ImageConverter {

    data class Options(
        val format: OutFormat,
        val quality: Int,
        val flattenOn: Int,          // Color.TRANSPARENT == keep alpha
        val maxDimension: Int        // 0 == original
    )

    fun convert(context: Context, uri: Uri, options: Options): ByteArray {
        val source = decode(context, uri, options.maxDimension)
            ?: throw ImageConvertError("DECODE")
        val oriented = applyExif(context, uri, source)
        val flattened = flattenIfNeeded(oriented, options)

        val out = ByteArrayOutputStream()
        val ok = when (options.format) {
            OutFormat.JPG -> flattened.compress(Bitmap.CompressFormat.JPEG, options.quality, out)
            OutFormat.PNG -> flattened.compress(Bitmap.CompressFormat.PNG, 100, out)
            OutFormat.WEBP -> compressWebp(flattened, options.quality, out)
        }
        if (flattened !== oriented) flattened.recycle()
        if (oriented !== source) oriented.recycle()
        source.recycle()
        if (!ok) throw ImageConvertError("ENCODE")
        return out.toByteArray()
    }

    private fun compressWebp(bitmap: Bitmap, quality: Int, out: ByteArrayOutputStream): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, quality, out)
        } else {
            @Suppress("DEPRECATION")
            bitmap.compress(Bitmap.CompressFormat.WEBP, quality, out)
        }

    /** Downscaled, EXIF-oriented still for the pick target. Null when undecodable. */
    fun preview(context: Context, uri: Uri, maxDimension: Int = 720): Bitmap? = runCatching {
        val source = decode(context, uri, maxDimension) ?: return null
        applyExif(context, uri, source)
    }.getOrNull()

    /** Two-pass decode: read bounds, then sample down so huge photos never allocate full size. */
    private fun decode(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxDimension > 0 &&
            (bounds.outWidth / sample) > maxDimension * 2 ||
            maxDimension > 0 && (bounds.outHeight / sample) > maxDimension * 2
        ) {
            sample *= 2
        }

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null

        return if (maxDimension > 0 && (decoded.width > maxDimension || decoded.height > maxDimension)) {
            val scale = minOf(
                maxDimension.toFloat() / decoded.width,
                maxDimension.toFloat() / decoded.height
            )
            val scaled = Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            )
            if (scaled !== decoded) decoded.recycle()
            scaled
        } else {
            decoded
        }
    }

    private fun applyExif(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val degrees = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    /** JPG has no alpha; painting onto a solid canvas is what users expect instead of black. */
    private fun flattenIfNeeded(bitmap: Bitmap, options: Options): Bitmap {
        if (options.format != OutFormat.JPG || options.flattenOn == Color.TRANSPARENT) return bitmap
        val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(options.flattenOn)
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        return out
    }
}
