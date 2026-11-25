package com.example.angler.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.PropertyFactory
import java.io.IOException
import java.lang.ref.WeakReference
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/**
 * Builds the water texture from the bundled opaque JPG and adds it to the bundled style.
 *
 * The source has a dark frame with a cyan glow, and its edges do not tile. The bitmap is
 * therefore cropped by [MapConfig.WATER_TEXTURE_CROP_FRACTION], mirrored into a 2x2 block
 * (which makes opposite edges identical), and scaled to a power-of-two [MapConfig.WATER_TEXTURE_SIZE].
 *
 * Decoding happens on a worker thread; the result is cached for later style loads. Any
 * failure (missing/corrupt asset, OOM, destroyed style) leaves the plain water fill in place.
 */
internal object WaterTextureLayers {
    private const val SOURCE_ID = "openmaptiles"
    private const val SOURCE_LAYER = "water"
    private const val WATER_OUTLINE_LAYER_ID = "water_outline"

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "water-texture").apply { isDaemon = true }
    }

    @Volatile
    private var cachedTexture: Bitmap? = null
    private var loading = false
    private val pendingStyles = mutableListOf<WeakReference<Style>>()

    fun apply(context: Context, style: Style) {
        cachedTexture?.let {
            applyToStyle(style, it)
            return
        }

        val startLoad = synchronized(lock) {
            pendingStyles.removeAll { it.get() == null }
            if (pendingStyles.none { it.get() === style }) {
                pendingStyles += WeakReference(style)
            }
            if (loading) {
                false
            } else {
                loading = true
                true
            }
        }
        if (!startLoad) return

        val appContext = context.applicationContext
        executor.execute {
            val texture = runCatching { buildTexture(appContext) }.getOrNull()
            mainHandler.post {
                val styles = synchronized(lock) {
                    loading = false
                    val pending = pendingStyles.mapNotNull { it.get() }
                    pendingStyles.clear()
                    pending
                }
                if (texture == null) return@post
                cachedTexture = texture
                styles.forEach { applyToStyle(it, texture) }
            }
        }
    }

    private fun applyToStyle(style: Style, texture: Bitmap) {
        try {
            if (!style.isFullyLoaded) return
            if (style.getImage(MapConfig.WATER_TEXTURE_ID) == null) {
                style.addImage(MapConfig.WATER_TEXTURE_ID, texture)
            }
            if (style.getLayer(MapConfig.WATER_TEXTURE_LAYER_ID) != null) return

            val layer = FillLayer(MapConfig.WATER_TEXTURE_LAYER_ID, SOURCE_ID)
                .withSourceLayer(SOURCE_LAYER)
                .withProperties(
                    PropertyFactory.fillPattern(MapConfig.WATER_TEXTURE_ID),
                    PropertyFactory.fillOpacity(MapConfig.WATER_TEXTURE_OPACITY)
                )
            // Above "water", below "water_outline".
            style.addLayerBelow(layer, WATER_OUTLINE_LAYER_ID)
        } catch (e: RuntimeException) {
            // The style was destroyed or rejected the layer; the plain water fill still renders.
        }
    }

    private fun buildTexture(context: Context): Bitmap? {
        val source = decodeAsset(context, MapConfig.WATER_TEXTURE_SOURCE_ASSET) ?: return null

        var cropped: Bitmap? = null
        var mirrored: Bitmap? = null
        var scaled: Bitmap? = null
        try {
            cropped = cropBorder(source)
            mirrored = mirrorTile(cropped)
            scaled = Bitmap.createScaledBitmap(
                mirrored,
                MapConfig.WATER_TEXTURE_SIZE,
                MapConfig.WATER_TEXTURE_SIZE,
                true
            )
            return scaled
        } catch (e: Exception) {
            scaled?.recycle()
            return null
        } catch (e: OutOfMemoryError) {
            scaled?.recycle()
            return null
        } finally {
            if (cropped !== scaled) cropped?.recycle()
            if (mirrored !== scaled) mirrored?.recycle()
            source.recycle()
        }
    }

    private fun decodeAsset(context: Context, asset: String): Bitmap? =
        try {
            context.assets.open(asset).use { BitmapFactory.decodeStream(it) }
        } catch (e: IOException) {
            null
        }

    private fun cropBorder(source: Bitmap): Bitmap {
        val cropX = (source.width * MapConfig.WATER_TEXTURE_CROP_FRACTION).roundToInt()
        val cropY = (source.height * MapConfig.WATER_TEXTURE_CROP_FRACTION).roundToInt()
        val width = source.width - cropX * 2
        val height = source.height - cropY * 2
        require(width > 0 && height > 0) { "Texture too small to crop" }
        return Bitmap.createBitmap(source, cropX, cropY, width, height)
    }

    private fun mirrorTile(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        val tiled = Bitmap.createBitmap(width * 2, height * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(tiled)

        // Top-left: original. Top-right: flipped horizontally.
        canvas.drawBitmap(source, 0f, 0f, null)
        canvas.save()
        canvas.translate(width * 2f, 0f)
        canvas.scale(-1f, 1f)
        canvas.drawBitmap(source, 0f, 0f, null)
        canvas.restore()

        // Bottom-left: flipped vertically. Bottom-right: flipped both ways.
        canvas.save()
        canvas.translate(0f, height * 2f)
        canvas.scale(1f, -1f)
        canvas.drawBitmap(source, 0f, 0f, null)
        canvas.restore()
        canvas.save()
        canvas.translate(width * 2f, height * 2f)
        canvas.scale(-1f, -1f)
        canvas.drawBitmap(source, 0f, 0f, null)
        canvas.restore()

        return tiled
    }
}
