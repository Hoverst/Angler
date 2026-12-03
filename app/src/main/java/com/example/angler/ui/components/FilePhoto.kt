package com.example.angler.ui.components

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import java.io.File

/**
 * Loads a photo from [path] off the main thread and decodes it with a sample size based on
 * the available layout space. Shows [placeholder] when the file is missing or cannot be decoded.
 */
@Composable
fun FilePhoto(
    path: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: @Composable () -> Unit = {}
) {
    PhotoBox(
        sourceKey = path,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        placeholder = placeholder,
        decode = { reqWidth, reqHeight -> loadSampledBitmap(path, reqWidth, reqHeight) }
    )
}

private fun loadSampledBitmap(path: String?, reqWidth: Int, reqHeight: Int): ImageBitmap? {
    if (path == null) return null
    if (!File(path).isFile) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val options = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(
            width = bounds.outWidth,
            height = bounds.outHeight,
            reqWidth = reqWidth,
            reqHeight = reqHeight
        )
    }
    return BitmapFactory.decodeFile(path, options)?.asImageBitmap()
}
