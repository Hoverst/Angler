package com.example.angler.data

import android.content.Context
import com.example.angler.data.curated.CuratedBounds
import com.example.angler.data.curated.CuratedLatLng
import com.example.angler.data.curated.CuratedSpot
import com.example.angler.data.curated.CuratedSpotReview
import com.example.angler.data.curated.CuratedWaterSpot
import com.example.angler.data.curated.CuratedWaterSpots
import com.example.angler.data.curated.SpotCandidate
import com.example.angler.data.curated.SpotMatch
import com.example.angler.data.curated.pickMatch
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.CircularBounds
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.model.RectangularBounds
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.libraries.places.api.net.SearchByTextRequest
import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

sealed interface CuratedRefreshResult {
    data class Success(val notLocatedKeys: List<String>) : CuratedRefreshResult
    data object Failure : CuratedRefreshResult
}

/**
 * Fetches Google Places data for the five curated water bodies only.
 *
 * Refreshes are manual: [refreshCurated] runs one text search per curated spot, sequentially,
 * and writes the complete snapshot only after every request succeeded. Markers are then
 * restored from Room on launch without any network call.
 */
object WaterPlacesRepository {
    private val PLACE_FIELDS = listOf(
        Place.Field.ID,
        Place.Field.DISPLAY_NAME,
        Place.Field.FORMATTED_ADDRESS,
        Place.Field.LOCATION,
        Place.Field.RATING,
        Place.Field.USER_RATING_COUNT,
        Place.Field.REVIEWS,
        Place.Field.GOOGLE_MAPS_URI
    )

    private const val MAX_RESULTS_PER_QUERY = 5
    private const val MAX_REVIEWS_PER_SPOT = 5

    private val VOLYN_BOUNDS = CuratedBounds(
        south = 50.35,
        west = 23.50,
        north = 52.15,
        east = 26.20
    )

    @Volatile
    private var placesClient: PlacesClient? = null

    fun observeSpots(context: Context): Flow<List<CuratedSpot>> =
        WaterPlacesDatabase.get(context).waterSpotDao().observeSpots().map { rows ->
            rows.map { row ->
                CuratedSpot(
                    key = row.spot.key,
                    latitude = row.spot.latitude,
                    longitude = row.spot.longitude,
                    isLocated = row.spot.isLocated,
                    isApproximate = row.spot.isApproximate,
                    placeId = row.spot.placeId,
                    googleName = row.spot.googleName,
                    address = row.spot.address,
                    rating = row.spot.rating,
                    ratingCount = row.spot.ratingCount,
                    googleMapsUri = row.spot.googleMapsUri,
                    reviews = row.reviews.sortedBy { it.id }.map { review ->
                        CuratedSpotReview(
                            authorName = review.authorName,
                            rating = review.rating,
                            relativeTime = review.relativeTime,
                            text = review.text
                        )
                    }
                )
            }
        }

    suspend fun refreshCurated(
        context: Context,
        languageCode: String
    ): CuratedRefreshResult = withContext(Dispatchers.IO) {
        val client = clientOrNull(context) ?: return@withContext CuratedRefreshResult.Failure
        val fetchedAt = System.currentTimeMillis()

        // The Places SDK 5.1.1 builder has no per-request language code; the client is
        // initialized with AppLocale.locale (uk) in AnglerApplication.
        val spots = try {
            CuratedWaterSpots.spots.map { spot ->
                fetchSpot(client, spot, languageCode, fetchedAt)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext CuratedRefreshResult.Failure
        }

        try {
            WaterPlacesDatabase.get(context).waterSpotDao().replaceSnapshot(
                spots = spots.map { it.spot },
                reviews = spots.flatMap { it.reviews }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return@withContext CuratedRefreshResult.Failure
        }

        CuratedRefreshResult.Success(
            notLocatedKeys = spots.filterNot { it.spot.isLocated }.map { it.spot.key }
        )
    }

    private suspend fun fetchSpot(
        client: PlacesClient,
        spot: CuratedWaterSpot,
        languageCode: String,
        fetchedAt: Long
    ): FetchedSpot {
        val manual = spot.manualLatLng
        if (manual != null) {
            val candidates = search(
                client = client,
                query = spot.searchQueries.first(),
                bias = CircularBounds.newInstance(manual, MANUAL_BIAS_RADIUS)
            )
            val match = pickMatch(
                candidates = candidates,
                manualLatLng = CuratedLatLng(manual.latitude, manual.longitude),
                bounds = VOLYN_BOUNDS
            )
            val candidate = (match as? SpotMatch.Exact)?.candidate
            return buildSpot(
                spot = spot,
                latitude = manual.latitude,
                longitude = manual.longitude,
                isLocated = true,
                isApproximate = false,
                candidate = candidate,
                languageCode = languageCode,
                fetchedAt = fetchedAt
            )
        }

        spot.searchQueries.forEachIndexed { index, query ->
            val candidates = search(
                client = client,
                query = query,
                restriction = RectangularBounds.newInstance(
                    LatLng(VOLYN_BOUNDS.south, VOLYN_BOUNDS.west),
                    LatLng(VOLYN_BOUNDS.north, VOLYN_BOUNDS.east)
                )
            )
            if (candidates.isEmpty()) return@forEachIndexed

            when (val match = pickMatch(candidates, null, VOLYN_BOUNDS, index)) {
                is SpotMatch.Exact -> return buildSpot(
                    spot = spot,
                    latitude = match.candidate.latitude,
                    longitude = match.candidate.longitude,
                    isLocated = true,
                    isApproximate = false,
                    candidate = match.candidate,
                    languageCode = languageCode,
                    fetchedAt = fetchedAt
                )

                is SpotMatch.Approximate -> return buildSpot(
                    spot = spot,
                    latitude = match.latitude,
                    longitude = match.longitude,
                    isLocated = true,
                    isApproximate = true,
                    candidate = null,
                    languageCode = languageCode,
                    fetchedAt = fetchedAt
                )

                SpotMatch.NotFound -> Unit
            }
        }

        return buildSpot(
            spot = spot,
            latitude = 0.0,
            longitude = 0.0,
            isLocated = false,
            isApproximate = false,
            candidate = null,
            languageCode = languageCode,
            fetchedAt = fetchedAt
        )
    }

    private suspend fun search(
        client: PlacesClient,
        query: String,
        bias: CircularBounds? = null,
        restriction: RectangularBounds? = null
    ): List<SpotCandidate> {
        val builder = SearchByTextRequest.builder(query, PLACE_FIELDS)
            .setMaxResultCount(MAX_RESULTS_PER_QUERY)
        if (bias != null) builder.setLocationBias(bias)
        if (restriction != null) builder.setLocationRestriction(restriction)

        return client.searchByText(builder.build()).awaitResult()
            .places
            .mapNotNull { it.toCandidate() }
    }

    private fun buildSpot(
        spot: CuratedWaterSpot,
        latitude: Double,
        longitude: Double,
        isLocated: Boolean,
        isApproximate: Boolean,
        candidate: SpotCandidate?,
        languageCode: String,
        fetchedAt: Long
    ): FetchedSpot {
        val entity = WaterSpotEntity(
            key = spot.key,
            latitude = latitude,
            longitude = longitude,
            isLocated = isLocated,
            isApproximate = isApproximate,
            placeId = candidate?.placeId,
            googleName = candidate?.displayName,
            address = candidate?.address,
            rating = candidate?.rating,
            ratingCount = candidate?.ratingCount,
            googleMapsUri = candidate?.googleMapsUri,
            fetchedAt = fetchedAt,
            languageCode = languageCode
        )
        val reviews = candidate?.reviews.orEmpty()
            .take(MAX_REVIEWS_PER_SPOT)
            .map { review ->
                WaterSpotReviewEntity(
                    spotKey = spot.key,
                    authorName = review.authorName,
                    rating = review.rating,
                    relativeTime = review.relativeTime,
                    text = review.text
                )
            }
        return FetchedSpot(entity, reviews)
    }

    private fun Place.toCandidate(): SpotCandidate? {
        val placeLocation = location ?: return null
        return SpotCandidate(
            latitude = placeLocation.latitude,
            longitude = placeLocation.longitude,
            placeId = id,
            displayName = displayName,
            address = formattedAddress,
            rating = rating,
            ratingCount = userRatingCount,
            googleMapsUri = googleMapsUri?.toString(),
            reviews = reviews.orEmpty().map { review ->
                CuratedSpotReview(
                    authorName = review.authorAttribution?.name,
                    rating = review.rating,
                    relativeTime = review.relativePublishTimeDescription,
                    text = review.text
                )
            }
        )
    }

    private fun clientOrNull(context: Context): PlacesClient? {
        if (!Places.isInitialized()) return null
        return placesClient ?: synchronized(this) {
            placesClient ?: runCatching { Places.createClient(context.applicationContext) }
                .getOrNull()
                ?.also { placesClient = it }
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

    private const val MANUAL_BIAS_RADIUS = 3_000.0

    private data class FetchedSpot(
        val spot: WaterSpotEntity,
        val reviews: List<WaterSpotReviewEntity>
    )
}
