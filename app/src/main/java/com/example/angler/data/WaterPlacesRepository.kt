package com.example.angler.data

import android.content.Context
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.tasks.Task
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.RectangularBounds
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.libraries.places.api.net.SearchByTextRequest
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

sealed interface WaterSearchOutcome {
    data class Success(val places: List<WaterPlace>) : WaterSearchOutcome
    data class Failure(val kind: WaterSearchFailure) : WaterSearchOutcome
}

enum class WaterSearchFailure {
    Network,
    Quota,
    Forbidden,
    Unavailable,
    Unknown
}

/**
 * Fetches water-related places from Google Places API (New).
 *
 * Searches are manual: callers invoke [findWaterPlaces] only when the user presses the
 * "Find water places" button. Results for the same rounded viewport + query set are cached
 * in memory so configuration changes and sheet re-opens do not trigger paid requests.
 */
object WaterPlacesRepository {
    /** Edit this list to change the words used for the water search. */
    val TEXT_QUERIES = listOf(
        "lake",
        "river",
        "pond",
        "reservoir",
        "озеро",
        "річка",
        "ставок",
        "водосховище"
    )

    private val PLACE_FIELDS = listOf(
        Place.Field.ID,
        Place.Field.DISPLAY_NAME,
        Place.Field.LOCATION,
        Place.Field.FORMATTED_ADDRESS,
        Place.Field.RATING,
        Place.Field.USER_RATING_COUNT,
        Place.Field.REVIEWS,
        Place.Field.GOOGLE_MAPS_URI
    )

    private const val MAX_RESULTS_PER_QUERY = 20
    private const val MAX_REVIEWS_PER_PLACE = 5
    private const val CACHE_SIZE = 8

    private val cache = object : LinkedHashMap<String, List<WaterPlace>>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<WaterPlace>>) =
            size > CACHE_SIZE
    }

    @Volatile
    private var placesClient: PlacesClient? = null

    suspend fun findWaterPlaces(
        context: Context,
        bounds: LatLngBounds,
        languageCode: String
    ): WaterSearchOutcome = withContext(Dispatchers.IO) {
        val key = cacheKey(bounds, languageCode)
        synchronized(cache) { cache[key] }?.let {
            return@withContext WaterSearchOutcome.Success(it)
        }

        val client = clientOrNull(context)
            ?: return@withContext WaterSearchOutcome.Failure(WaterSearchFailure.Unavailable)
        val restriction = RectangularBounds.newInstance(bounds)
        val merged = LinkedHashMap<String, WaterPlace>()

        try {
            for (query in TEXT_QUERIES) {
                val request = SearchByTextRequest.builder(query, PLACE_FIELDS)
                    .setMaxResultCount(MAX_RESULTS_PER_QUERY)
                    .setLocationRestriction(restriction)
                    .build()
                val response = client.searchByText(request).awaitResult()
                response.places.forEach { place ->
                    place.toWaterPlace()?.let { merged.putIfAbsent(it.id, it) }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            return@withContext WaterSearchOutcome.Failure(e.toFailureKind())
        } catch (e: Exception) {
            return@withContext WaterSearchOutcome.Failure(WaterSearchFailure.Unknown)
        }

        val results = merged.values.toList()
        synchronized(cache) { cache[key] = results }
        WaterSearchOutcome.Success(results)
    }

    fun cacheKey(bounds: LatLngBounds, languageCode: String): String = String.format(
        Locale.US,
        "%.3f,%.3f,%.3f,%.3f|%s|%s",
        bounds.southwest.latitude,
        bounds.southwest.longitude,
        bounds.northeast.latitude,
        bounds.northeast.longitude,
        languageCode,
        TEXT_QUERIES.joinToString(",")
    )

    fun cached(key: String): List<WaterPlace>? = synchronized(cache) { cache[key] }

    private fun clientOrNull(context: Context): PlacesClient? {
        if (!Places.isInitialized()) return null
        return placesClient ?: synchronized(this) {
            placesClient ?: runCatching { Places.createClient(context.applicationContext) }
                .getOrNull()
                ?.also { placesClient = it }
        }
    }

    private fun Place.toWaterPlace(): WaterPlace? {
        val placeId = id ?: return null
        val placeLocation = location ?: return null
        return WaterPlace(
            id = placeId,
            name = displayName ?: formattedAddress ?: "\u2014",
            latitude = placeLocation.latitude,
            longitude = placeLocation.longitude,
            address = formattedAddress,
            rating = rating,
            userRatingCount = userRatingCount ?: 0,
            reviews = reviews.orEmpty().take(MAX_REVIEWS_PER_PLACE).map { review ->
                WaterReview(
                    authorName = review.authorAttribution?.name,
                    authorUri = review.authorAttribution?.uri,
                    rating = review.rating,
                    relativeTime = review.relativePublishTimeDescription,
                    text = review.text
                )
            },
            googleMapsUri = googleMapsUri?.toString()
        )
    }

    private fun ApiException.toFailureKind(): WaterSearchFailure {
        val errorMessage = message.orEmpty().lowercase(Locale.US)
        return when {
            statusCode == CommonStatusCodes.NETWORK_ERROR ||
                statusCode == CommonStatusCodes.TIMEOUT -> WaterSearchFailure.Network

            statusCode == 429 ||
                "quota" in errorMessage ||
                "rate limit" in errorMessage -> WaterSearchFailure.Quota

            statusCode == 403 ||
                "403" in errorMessage ||
                "permission" in errorMessage ||
                "not authorized" in errorMessage ||
                "api key" in errorMessage -> WaterSearchFailure.Forbidden

            else -> WaterSearchFailure.Unknown
        }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            if (task.isSuccessful) {
                continuation.resume(task.result)
            } else {
                continuation.resumeWithException(
                    task.exception ?: IllegalStateException("Places request failed")
                )
            }
        }
    }
}
