package com.daysdots.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Saves user-picked images (including OnePlus/OxygenOS 50MP JPEGs, HEIC/HEIF,
 * Ultra-HDR, WebP, and PNG) into app-private storage as compact EXIF-corrected
 * software JPEGs so phone and tablet widgets load them reliably without OOM or
 * Binder transaction errors.
 */
object EventImageStore {
    private const val DIR_NAME = "event_images"
    private const val MAX_DIM_PX = 640

    fun saveFromUri(context: Context, uri: Uri): String? {
        val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
        val decoded = decodeWithImageDecoder(context, uri)
            ?: decodeWithBitmapFactoryFallback(context, uri)
            ?: return null

        return runCatching {
            val maxSide = max(decoded.width, decoded.height)
            val finalBmp = if (maxSide > MAX_DIM_PX) {
                val factor = MAX_DIM_PX.toFloat() / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * factor).roundToInt().coerceAtLeast(1),
                    (decoded.height * factor).roundToInt().coerceAtLeast(1),
                    true
                ).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            // Ensure software ARGB_8888 before JPEG compression
            val writable = if (finalBmp.config == Bitmap.Config.HARDWARE) {
                finalBmp.copy(Bitmap.Config.ARGB_8888, false).also { finalBmp.recycle() }
            } else {
                finalBmp
            }

            val outFile = File(dir, "evt_${UUID.randomUUID().toString().take(10)}.jpg")
            FileOutputStream(outFile).use { fos ->
                writable.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            writable.recycle()
            if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
        }.getOrNull()
    }

    private fun decodeWithImageDecoder(context: Context, uri: Uri): Bitmap? = runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
            val w = info.size.width
            val h = info.size.height
            val maxSide = max(w, h)
            if (maxSide > MAX_DIM_PX) {
                val factor = MAX_DIM_PX.toFloat() / maxSide.toFloat()
                decoder.setTargetSize(
                    (w * factor).roundToInt().coerceAtLeast(1),
                    (h * factor).roundToInt().coerceAtLeast(1)
                )
            }
        }
    }.getOrNull()

    private fun decodeWithBitmapFactoryFallback(context: Context, uri: Uri): Bitmap? = runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var sample = 1
        while (maxSide / sample > MAX_DIM_PX * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }.getOrNull()

    fun deleteImage(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).takeIf { it.exists() }?.delete() }
    }

    fun loadBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull()
    }
}
