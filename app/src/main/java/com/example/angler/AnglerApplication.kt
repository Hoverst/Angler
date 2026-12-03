package com.example.angler

import android.app.Application
import com.example.angler.localization.AppLocale
import com.google.android.gms.maps.MapsInitializer
import com.google.android.libraries.places.api.Places
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AnglerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Locale.setDefault(AppLocale.locale)

        // Initializes the Maps SDK (including BitmapDescriptorFactory) before any
        // composable can create markers, avoiding "IBitmapDescriptorFactory is not
        // initialized" on slow first draws / process restarts.
        MapsInitializer.initialize(this)

        val apiKey = BuildConfig.MAPS_API_KEY
        if (apiKey.isNotBlank() && apiKey != DEFAULT_API_KEY) {
            // The Places SDK (New) takes the response language from the locale used here
            // because text/place requests do not expose a per-request language option.
            Places.initializeWithNewPlacesApiEnabled(this, apiKey, AppLocale.locale)
        }

        // Catches now live in Firestore; drop photos written by the old Room implementation.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            File(filesDir, LEGACY_CATCHES_DIRECTORY).deleteRecursively()
        }
    }

    private companion object {
        const val DEFAULT_API_KEY = "DEFAULT_API_KEY"
        const val LEGACY_CATCHES_DIRECTORY = "catches"
    }
}
