package com.example.angler

import android.app.Application
import com.google.android.libraries.places.api.Places
import java.util.Locale

class AnglerApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        val apiKey = BuildConfig.MAPS_API_KEY
        if (apiKey.isNotBlank() && apiKey != DEFAULT_API_KEY) {
            // The Places SDK (New) takes the response language from the locale used here
            // because text/place requests do not expose a per-request language option.
            Places.initializeWithNewPlacesApiEnabled(this, apiKey, deviceLocale())
        }
    }

    private fun deviceLocale(): Locale =
        Locale.getDefault().takeIf { it.language.isNotBlank() } ?: Locale.forLanguageTag("uk")

    private companion object {
        const val DEFAULT_API_KEY = "DEFAULT_API_KEY"
    }
}
