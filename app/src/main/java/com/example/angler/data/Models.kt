package com.example.angler.data

import androidx.annotation.DrawableRes
import java.time.LocalDateTime

data class FishSpecies(
    val id: String,
    val name: String,
    val latinName: String
)

data class Catch(
    val id: String,
    val speciesId: String,
    val weightKg: Double,
    val caughtAt: LocalDateTime,
    @param:DrawableRes val photoRes: Int? = null
)

enum class WeatherCondition { SUNNY, PARTLY_CLOUDY, CLOUDY, RAIN }

data class Weather(
    val temperatureC: Int,
    val condition: WeatherCondition,
    val windKmh: Int,
    val windDirection: String
)

data class CatchWithSpecies(
    val catch: Catch,
    val species: FishSpecies
)

data class HomeUiState(
    val userName: String,
    @param:DrawableRes val avatarRes: Int?,
    val locationName: String,
    val weather: Weather,
    val recentCatches: List<CatchWithSpecies>,
    val biteTip: String
)
