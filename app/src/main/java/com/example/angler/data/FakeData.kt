package com.example.angler.data

import java.time.LocalDate

/**
 * Hard-coded home-screen test data.
 *
 * To plug in real photos later: put JPG/PNG files into res/drawable
 * (for example catch_1.jpg) and set photoRes = R.drawable.catch_1.
 * Same for the avatar (avatar_aki).
 */
object FakeData {
    val species = listOf(
        FishSpecies("largemouth_bass", "Largemouth bass", "Micropterus salmoides"),
        FishSpecies("northern_pike", "Northern pike", "Esox lucius"),
        FishSpecies("rainbow_trout", "Rainbow trout", "Oncorhynchus mykiss"),
        FishSpecies("common_carp", "Common carp", "Cyprinus carpio")
    )

    private val today = LocalDate.now()

    val catches = listOf(
        Catch("c1", "largemouth_bass", 2.4, today.atTime(8, 32)),
        Catch("c2", "largemouth_bass", 2.4, today.atTime(8, 32)),
        Catch("c3", "northern_pike", 4.8, today.minusDays(1).atTime(17, 15)),
        Catch("c4", "northern_pike", 4.9, today.minusDays(1).atTime(13, 15)),
        Catch("c5", "rainbow_trout", 1.6, today.minusDays(3).atTime(7, 40))
    )

    val weather = Weather(16, WeatherCondition.PARTLY_CLOUDY, 12, "SW")
    const val userName = "Aki"
    const val locationName = "Lake Windermere"
    val biteTip = "Look Aki! There's a good bite window on Azure Lake!"

    fun homeUiState(): HomeUiState {
        val speciesById = species.associateBy { it.id }
        val recentCatches = catches
            .mapNotNull { catch ->
                speciesById[catch.speciesId]?.let { CatchWithSpecies(catch, it) }
            }
            .sortedByDescending { it.catch.caughtAt }
            .take(4)

        return HomeUiState(
            userName = userName,
            // avatarRes null → initial letter circle; set R.drawable.avatar_aki when available
            avatarRes = null,
            locationName = locationName,
            weather = weather,
            recentCatches = recentCatches,
            biteTip = biteTip
        )
    }
}
