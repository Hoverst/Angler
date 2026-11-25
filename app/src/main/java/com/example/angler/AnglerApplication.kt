package com.example.angler

import android.app.Application
import org.maplibre.android.MapLibre

class AnglerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Must run before the first MapView is created.
        MapLibre.getInstance(this)
    }
}
