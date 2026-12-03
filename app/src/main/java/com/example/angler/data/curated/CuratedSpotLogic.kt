package com.example.angler.data.curated

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class CuratedLatLng(val latitude: Double, val longitude: Double)

/** Inclusive latitude/longitude rectangle used as a Places location restriction. */
data class CuratedBounds(
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double
) {
    fun contains(latitude: Double, longitude: Double): Boolean =
        latitude in south..north && longitude in west..east
}

/** Plain-value candidate extracted from a Places result, kept free of SDK types. */
data class SpotCandidate(
    val latitude: Double,
    val longitude: Double,
    val placeId: String? = null,
    val displayName: String? = null,
    val address: String? = null,
    val rating: Double? = null,
    val ratingCount: Int? = null,
    val googleMapsUri: String? = null,
    val reviews: List<CuratedSpotReview> = emptyList()
)

sealed interface SpotMatch {
    data class Exact(val candidate: SpotCandidate) : SpotMatch
    data class Approximate(val latitude: Double, val longitude: Double) : SpotMatch
    data object NotFound : SpotMatch
}

const val MANUAL_ACCEPT_RADIUS_METERS = 1_500.0
const val MANUAL_BIAS_RADIUS_METERS = 3_000.0

private const val EARTH_RADIUS_METERS = 6_371_000.0

/** Haversine distance in metres between two coordinates. */
fun distanceMeters(
    fromLatitude: Double,
    fromLongitude: Double,
    toLatitude: Double,
    toLongitude: Double
): Double {
    val lat1 = Math.toRadians(fromLatitude)
    val lat2 = Math.toRadians(toLatitude)
    val deltaLat = Math.toRadians(toLatitude - fromLatitude)
    val deltaLon = Math.toRadians(toLongitude - fromLongitude)
    val a = sin(deltaLat / 2) * sin(deltaLat / 2) +
        cos(lat1) * cos(lat2) * sin(deltaLon / 2) * sin(deltaLon / 2)
    return 2 * EARTH_RADIUS_METERS * atan2(sqrt(a), sqrt(1 - a))
}

/**
 * Picks the result to store for one query.
 *
 * Manual spots accept the nearest candidate within [MANUAL_ACCEPT_RADIUS_METERS] of the
 * pinned point. Automatic spots accept the first candidate inside [bounds]; the first
 * query yields an exact match, later village-level queries yield coordinates only.
 */
fun pickMatch(
    candidates: List<SpotCandidate>,
    manualLatLng: CuratedLatLng?,
    bounds: CuratedBounds,
    queryIndex: Int = 0
): SpotMatch {
    if (manualLatLng != null) {
        val nearest = candidates
            .map { candidate ->
                candidate to distanceMeters(
                    manualLatLng.latitude,
                    manualLatLng.longitude,
                    candidate.latitude,
                    candidate.longitude
                )
            }
            .filter { (_, distance) -> distance <= MANUAL_ACCEPT_RADIUS_METERS }
            .minByOrNull { (_, distance) -> distance }
            ?.first
        return nearest?.let(SpotMatch::Exact) ?: SpotMatch.NotFound
    }

    val inside = candidates.firstOrNull { bounds.contains(it.latitude, it.longitude) }
        ?: return SpotMatch.NotFound

    return if (queryIndex == 0) {
        SpotMatch.Exact(inside)
    } else {
        SpotMatch.Approximate(inside.latitude, inside.longitude)
    }
}
