package com.example.angler.data

/**
 * Static home-screen data that is not user-generated yet.
 *
 * Catches come from Firestore; this object only supplies the weather placeholder and avatar.
 */
object FakeData {
    val weather = Weather(16, WeatherCondition.PARTLY_CLOUDY, 12, WindDirection.SOUTHWEST)
    const val userName = "Aki"

    fun homeUiState(recentCatches: List<Catch> = emptyList()) = HomeUiState(
        userName = userName,
        // avatarRes null → initial letter circle; set R.drawable.avatar_aki when available
        avatarRes = null,
        weather = weather,
        recentCatches = recentCatches
    )
}
