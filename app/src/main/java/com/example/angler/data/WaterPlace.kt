package com.example.angler.data

data class WaterPlace(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val address: String?,
    val rating: Double?,
    val userRatingCount: Int,
    val reviews: List<WaterReview>,
    val googleMapsUri: String?
)

data class WaterReview(
    val authorName: String?,
    val authorUri: String?,
    val rating: Double?,
    val relativeTime: String?,
    val text: String?
)
