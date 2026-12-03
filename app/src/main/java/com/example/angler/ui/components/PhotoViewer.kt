package com.example.angler.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.angler.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MIN_SCALE = 1f
private const val MAX_SCALE = 5f
private const val DOUBLE_TAP_SCALE = 2.5f

/**
 * Full-screen photo viewer with pinch zoom, panning and double-tap zoom. The bitmap is
 * decoded off the main thread and never downsampled below the screen size.
 */
@Composable
fun PhotoViewer(
    photoBase64: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val density = LocalDensity.current
        val containerWidth = with(density) { maxWidth.toPx() }
        val containerHeight = with(density) { maxHeight.toPx() }

        var bitmap by remember(photoBase64) { mutableStateOf<ImageBitmap?>(null) }
        var loadFailed by remember(photoBase64) { mutableStateOf(false) }

        LaunchedEffect(photoBase64, containerWidth, containerHeight) {
            val decoded = withContext(Dispatchers.IO) {
                decodeBase64Bitmap(
                    photoBase64 = photoBase64,
                    reqWidth = containerWidth.toInt().coerceAtLeast(1),
                    reqHeight = containerHeight.toInt().coerceAtLeast(1)
                )
            }
            bitmap = decoded
            loadFailed = decoded == null
        }

        val image = bitmap
        val contentSize = remember(image, containerWidth, containerHeight) {
            image?.let {
                val imageAspect = it.width.toFloat() / it.height
                val containerAspect = containerWidth / containerHeight
                if (imageAspect > containerAspect) {
                    Size(containerWidth, containerWidth / imageAspect)
                } else {
                    Size(containerHeight * imageAspect, containerHeight)
                }
            } ?: Size.Zero
        }

        var scale by remember { mutableFloatStateOf(MIN_SCALE) }
        var offset by remember { mutableStateOf(Offset.Zero) }

        fun clamp(current: Offset, currentScale: Float): Offset {
            val maxX = ((contentSize.width * currentScale - containerWidth) / 2f)
                .coerceAtLeast(0f)
            val maxY = ((contentSize.height * currentScale - containerHeight) / 2f)
                .coerceAtLeast(0f)
            return Offset(
                x = current.x.coerceIn(-maxX, maxX),
                y = current.y.coerceIn(-maxY, maxY)
            )
        }

        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = stringResource(R.string.cd_catch_photo),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(contentSize, containerWidth, containerHeight) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > MIN_SCALE) {
                                    scale = MIN_SCALE
                                    offset = Offset.Zero
                                } else {
                                    scale = DOUBLE_TAP_SCALE
                                    offset = clamp(offset, DOUBLE_TAP_SCALE)
                                }
                            }
                        )
                    }
                    .pointerInput(contentSize, containerWidth, containerHeight) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(MIN_SCALE, MAX_SCALE)
                            scale = newScale
                            offset = clamp(offset + pan, newScale)
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        }

        if (image == null) {
            if (loadFailed) {
                Text(
                    text = stringResource(R.string.photo_load_failed),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                )
            } else {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        OverlayIconButton(
            onClick = onClose,
            icon = Icons.Filled.Close,
            contentDescription = stringResource(R.string.cd_close),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(12.dp)
        )
    }
}
