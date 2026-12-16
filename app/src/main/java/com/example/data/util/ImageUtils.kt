package com.example.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream

object ImageUtils {

    private val decodedCache = LruCache<String, ImageBitmap>(40)

    fun uriToCompressedBase64(
        context: Context,
        uri: Uri,
        maxDimension: Int = 720,
        quality: Int = 72,
        maxBytes: Int = 240_000
    ): String? {
        return try {
            val original = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            bitmapToDataUri(original, maxDimension, quality, maxBytes)
        } catch (_: Exception) {
            null
        }
    }

    fun bitmapToDataUri(
        bitmap: Bitmap,
        maxDimension: Int = 720,
        quality: Int = 72,
        maxBytes: Int = 240_000
    ): String {
        val scaled = scaleBitmap(bitmap, maxDimension)
        var q = quality
        var bytes: ByteArray
        do {
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, baos)
            bytes = baos.toByteArray()
            q -= 10
        } while (bytes.size > maxBytes && q >= 25)
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:image/jpeg;base64,$encoded"
    }

    fun decodeBase64ToImageBitmap(dataUriOrBase64: String?): ImageBitmap? {
        if (dataUriOrBase64.isNullOrBlank()) return null
        val cacheKey = if (dataUriOrBase64.length > 64) {
            "${dataUriOrBase64.length}:${dataUriOrBase64.takeLast(32)}"
        } else {
            dataUriOrBase64
        }
        decodedCache.get(cacheKey)?.let { return it }

        return try {
            val rawBase64 = dataUriOrBase64.substringAfter("base64,", dataUriOrBase64)
            val bytes = Base64.decode(rawBase64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val imageBitmap = bmp.asImageBitmap()
            decodedCache.put(cacheKey, imageBitmap)
            imageBitmap
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDimension && h <= maxDimension) return bitmap
        val ratio = w.toFloat() / h.toFloat()
        val (newW, newH) = if (w >= h) {
            maxDimension to (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            (maxDimension * ratio).toInt().coerceAtLeast(1) to maxDimension
        }
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
