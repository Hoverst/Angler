package com.example.angler.data.curated

/** Persisted Google data for one curated spot. Coordinates are always present. */
data class CuratedSpot(
    val key: String,
    val latitude: Double,
    val longitude: Double,
    val isLocated: Boolean,
    val isApproximate: Boolean,
    val placeId: String?,
    val googleName: String?,
    val address: String?,
    val rating: Double?,
    val ratingCount: Int?,
    val googleMapsUri: String?,
    val reviews: List<CuratedSpotReview>
)

data class CuratedSpotReview(
    val authorName: String?,
    val rating: Double?,
    val relativeTime: String?,
    val text: String?
)
