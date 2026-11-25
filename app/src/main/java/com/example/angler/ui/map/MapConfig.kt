package com.example.angler.ui.map

import android.content.Context
import java.io.IOException

object MapConfig {
    // Style configuration lives here so the look can be swapped without touching UI code.
    // The bundled style is OpenFreeMap "positron", recolored for the fishing-app look.
    // Remote fallback (used if the asset is missing or cannot be parsed):
    //   https://tiles.openfreemap.org/styles/positron
    // Other OpenFreeMap styles: https://tiles.openfreemap.org/styles/liberty
    //                           https://tiles.openfreemap.org/styles/bright
    const val MAP_STYLE_ASSET = "map_style_angler.json"
    const val MAP_STYLE_FALLBACK_URL = "https://tiles.openfreemap.org/styles/positron"

    // Water texture, built at runtime from an opaque JPG (see WaterTextureLayers).
    // The black/glowing frame is cropped, then mirror tiling makes the edges seamless.
    const val WATER_TEXTURE_SOURCE_ASSET = "water_texture_source.jpg"
    const val WATER_TEXTURE_ID = "water-texture"
    const val WATER_TEXTURE_LAYER_ID = "water-texture"
    const val WATER_TEXTURE_CROP_FRACTION = 0.06f
    const val WATER_TEXTURE_SIZE = 512
    // The source is opaque and full-colour, so keep it very faint: 0.06..0.15.
    const val WATER_TEXTURE_OPACITY = 0.08f

    // Palette used in assets/map_style_angler.json (tune the JSON, this is the reference):
    //   land / background      #E3EBDA
    //   forest / wood / park   #D3E2CB
    //   grass / farmland       #E0EAD6
    //   built-up / residential #EBEDE4
    //   water fill             #BDE5F6
    //   water outline          #6DC0CC
    //   rivers / streams       #9ED4EA
    //   minor roads            #F6F3E6
    //   primary / trunk roads  #F8F4DF
    //   road casing            #EFEBD9
    //   water label text       #4F7F8E

    const val INITIAL_LATITUDE = 54.3667
    const val INITIAL_LONGITUDE = -2.9333
    const val INITIAL_ZOOM = 11.0

    /**
     * Reads the bundled style JSON. Returns null when the asset is missing or unreadable,
     * so the caller can fall back to [MAP_STYLE_FALLBACK_URL].
     */
    fun loadBundledStyleJson(context: Context): String? =
        try {
            context.assets.open(MAP_STYLE_ASSET).bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            null
        }
}
