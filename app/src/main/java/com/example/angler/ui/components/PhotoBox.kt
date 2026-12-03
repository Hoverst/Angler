package com.example.angler.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared async photo surface: decodes off the main thread and falls back to [placeholder]
 * while loading or when decoding fails.
 */
@Composable
internal fun PhotoBox(
    sourceKey: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: @Composable () -> Unit = {},
    decode: suspend (reqWidth: Int, reqHeight: Int) -> ImageBitmap?
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val widthPx = if (constraints.hasBoundedWidth) {
            with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        } else {
            DEFAULT_WIDTH_PX
        }
        val heightPx = if (constraints.hasBoundedHeight) {
            with(density) { maxHeight.roundToPx() }.coerceAtLeast(1)
        } else {
            widthPx
        }

        val bitmap by produceState<ImageBitmap?>(
            initialValue = null,
            sourceKey,
            widthPx,
            heightPx
        ) {
            value = withContext(Dispatchers.IO) { decode(widthPx, heightPx) }
        }

        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale
            )
        } else {
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.Center
            ) {
                placeholder()
            }
        }
    }
}

/**
 * Picks the largest power-of-two sample size that keeps the decoded bitmap at least as
 * large as the requested size, so images are never downscaled below the displayed size.
 */
internal fun calculateInSampleSize(
    width: Int,
    height: Int,
    reqWidth: Int,
    reqHeight: Int
): Int {
    if (reqWidth <= 0 || reqHeight <= 0) return 1
    var sampleSize = 1
    while (width / (sampleSize * 2) >= reqWidth && height / (sampleSize * 2) >= reqHeight) {
        sampleSize *= 2
    }
    return sampleSize
}

private const val DEFAULT_WIDTH_PX = 1200
