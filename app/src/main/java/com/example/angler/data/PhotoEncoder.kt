package com.example.angler.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface PhotoEncodeResult {
    data class Success(val base64: String) : PhotoEncodeResult
    data object TooLarge : PhotoEncodeResult
    data object Unreadable : PhotoEncodeResult
}

/**
 * Turns a pending camera JPEG into a Base64 string small enough to fit in a Firestore document.
 *
 * Firestore documents are limited to 1 MiB, so the photo is downscaled to at most 1024 px on
 * its longest side and compressed with decreasing JPEG quality until it is at most 500 000 bytes.
 */
class PhotoEncoder {
    suspend fun encode(pendingPhotoPath: String): PhotoEncodeResult = withContext(Dispatchers.IO) {
        val original = BitmapFactory.decodeFile(pendingPhotoPath)
            ?: return@withContext PhotoEncodeResult.Unreadable
        val scaled = scaleDown(original).also { if (it !== original) original.recycle() }

        try {
            var quality = START_QUALITY
            while (quality >= MIN_QUALITY) {
                val bytes = compress(scaled, quality)
                if (bytes.size <= MAX_PHOTO_BYTES) {
                    return@withContext PhotoEncodeResult.Success(
                        Base64.encodeToString(bytes, Base64.NO_WRAP)
                    )
                }
                quality -= QUALITY_STEP
            }
            PhotoEncodeResult.TooLarge
        } finally {
            scaled.recycle()
        }
    }

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val longestSide = maxOf(bitmap.width, bitmap.height)
        if (longestSide <= MAX_SIDE_PX) return bitmap

        val scale = MAX_SIDE_PX.toFloat() / longestSide
        val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return bitmap.scale(width, height)
    }

    private fun compress(bitmap: Bitmap, quality: Int): ByteArray =
        ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
            output.toByteArray()
        }

    private companion object {
        const val MAX_SIDE_PX = 1024
        const val MAX_PHOTO_BYTES = 500_000
        const val START_QUALITY = 80
        const val MIN_QUALITY = 40
        const val QUALITY_STEP = 10
    }
}
