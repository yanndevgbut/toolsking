package com.toolsking.id.feature.upscale

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream

enum class ScaleFactor(val label: String, val times: Int) {
    X2("2x", 2),
    X3("3x", 3),
    X4("4x", 4)
}

enum class UpscaleFilter(val label: String) {
    Bilinear("Bilinear"),
    Lanczos("Lanczos")
}

class UpscaleError(val kind: String, cause: Throwable? = null) : Exception(kind, cause)

/**
 * Offline photo upscaler. Decode is two-pass sampled so a 50 MP source never
 * allocates full size, then the bitmap is scaled up with the chosen filter.
 * Lanczos is approximated with a 3-tap windowed sinc kernel on the CPU.
 */
object ImageUpscaler {

    data class Options(
        val factor: ScaleFactor,
        val filter: UpscaleFilter,
        /** JPEG quality for the output bytes. */
        val quality: Int = 95
    )

    fun upscale(context: Context, uri: Uri, options: Options): ByteArray {
        val source = decode(context, uri) ?: throw UpscaleError("DECODE")
        val oriented = applyExif(context, uri, source)
        val targetW = oriented.width * options.factor.times
        val targetH = oriented.height * options.factor.times
        val big = when (options.filter) {
            UpscaleFilter.Bilinear -> scaleBilinear(oriented, targetW, targetH)
            UpscaleFilter.Lanczos -> scaleLanczos(oriented, targetW, targetH)
        }
        if (big !== oriented && big !== source) oriented.recycle()
        if (oriented !== source) source.recycle()

        val out = ByteArrayOutputStream()
        val ok = big.compress(Bitmap.CompressFormat.PNG, 100, out)
        big.recycle()
        if (!ok) throw UpscaleError("ENCODE")
        return out.toByteArray()
    }

    /** Output pixel dimensions for the current source, or null when nothing is loaded. */
    fun outputSize(width: Int, height: Int, factor: ScaleFactor): Pair<Int, Int> =
        width * factor.times to height * factor.times

    /* --------------------------------- decode ---------------------------------- */

    private fun decode(context: Context, uri: Uri): Bitmap? {
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        // Cap the working area: upscaling a 12 MP photo 4x is 192 MP, beyond that we
        // downsample the source first so the output stays under ~80 MP.
        val maxSourcePixels = 5_000_000
        var sample = 1
        while (bounds.outWidth.toLong() * bounds.outHeight / (sample.toLong() * sample) > maxSourcePixels) {
            sample *= 2
        }
        val opts = android.graphics.BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it, null, opts)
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

    /* --------------------------------- filters --------------------------------- */

    private fun scaleBilinear(src: Bitmap, w: Int, h: Int): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = android.graphics.Paint().apply {
            isFilterBitmap = true
        }
        val matrix = Matrix().apply {
            setScale(w.toFloat() / src.width, h.toFloat() / src.height)
        }
        canvas.drawBitmap(src, matrix, paint)
        return out
    }

    /** Windowed sinc (a = 3) resample, separable: horizontal pass then vertical pass. */
    private fun scaleLanczos(src: Bitmap, w: Int, h: Int): Bitmap {
        val sw = src.width
        val sh = src.height
        val srcPx = IntArray(sw * sh)
        src.getPixels(srcPx, 0, sw, 0, 0, sw, sh)

        // Horizontal: each of the sh rows (length sw) -> length w.
        val tmp = IntArray(w * sh)
        resampleAxis(srcPx, sw, sw, sh, tmp, w, true)
        // Vertical: each of the w columns (length sh) -> length h.
        val outPx = IntArray(w * h)
        resampleAxis(tmp, w, sh, w, outPx, h, false)

        return Bitmap.createBitmap(outPx, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * One axis of a separable resample.
     * Horizontal: [lines] rows of length [srcLen], each resampled to [dstLen] (stride [dstLen]).
     * Vertical: [lines] columns of length [srcLen] in a [srcStride]-wide buffer, each resampled to [dstLen] (stride [dstLen]).
     */
    private fun resampleAxis(
        src: IntArray,
        srcStride: Int,
        srcLen: Int,
        lines: Int,
        dst: IntArray,
        dstLen: Int,
        horizontal: Boolean
    ) {
        val scale = dstLen.toFloat() / srcLen
        val support = if (scale < 1f) 3f / scale else 3f
        val filterScale = if (scale < 1f) scale else 1f

        for (j in 0 until lines) {
            for (i in 0 until dstLen) {
                val center = (i + 0.5f) / scale - 0.5f
                val left = Math.ceil((center - support).toDouble()).toInt().coerceAtLeast(0)
                val right = Math.floor((center + support).toDouble()).toInt().coerceAtMost(srcLen - 1)

                var r = 0f; var g = 0f; var b = 0f; var a = 0f; var wsum = 0f
                for (k in left..right) {
                    val x = (center - k) * filterScale
                    val wgt = lanczos3(x)
                    if (wgt == 0f) continue
                    val px = if (horizontal) src[j * srcStride + k] else src[k * srcStride + j]
                    a += ((px ushr 24) and 0xFF) * wgt
                    r += ((px ushr 16) and 0xFF) * wgt
                    g += ((px ushr 8) and 0xFF) * wgt
                    b += (px and 0xFF) * wgt
                    wsum += wgt
                }
                if (wsum != 0f) {
                    r /= wsum; g /= wsum; b /= wsum; a /= wsum
                }
                val out = (a.toInt().coerceIn(0, 255) shl 24) or
                    (r.toInt().coerceIn(0, 255) shl 16) or
                    (g.toInt().coerceIn(0, 255) shl 8) or
                    b.toInt().coerceIn(0, 255)
                if (horizontal) dst[j * dstLen + i] = out else dst[i * srcStride + j] = out
            }
        }
    }

    private fun lanczos3(x: Float): Float {
        val ax = kotlin.math.abs(x)
        if (ax >= 3f) return 0f
        if (ax < 1e-8f) return 1f
        val pix = kotlin.math.PI.toFloat() * ax
        return (kotlin.math.sin(pix) * kotlin.math.sin(pix / 3f)) / (pix * pix / 3f)
    }
}
