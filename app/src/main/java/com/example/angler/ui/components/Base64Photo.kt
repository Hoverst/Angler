package com.example.angler.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale

/**
 * Decodes a Firestore `photoBase64` JPEG off the main thread. Shows [placeholder] while
 * loading or when the string is missing or malformed.
 */
@Composable
fun Base64Photo(
    photoBase64: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: @Composable () -> Unit = {}
) {
    PhotoBox(
        sourceKey = photoBase64,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        placeholder = placeholder,
        decode = { reqWidth, reqHeight -> decodeBase64Bitmap(photoBase64, reqWidth, reqHeight) }
    )
}

internal fun decodeBase64Bitmap(
    photoBase64: String,
    reqWidth: Int,
    reqHeight: Int
): ImageBitmap? {
    if (photoBase64.isEmpty()) return null
    val bytes = try {
        Base64.decode(photoBase64, Base64.DEFAULT)
    } catch (_: IllegalArgumentException) {
        return null
    }
    if (bytes.isEmpty()) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val options = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(
            width = bounds.outWidth,
            height = bounds.outHeight,
            reqWidth = reqWidth,
            reqHeight = reqHeight
        )
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}
