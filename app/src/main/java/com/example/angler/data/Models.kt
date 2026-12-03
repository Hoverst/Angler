package com.example.angler.data

import androidx.annotation.DrawableRes

enum class WeatherCondition { SUNNY, PARTLY_CLOUDY, CLOUDY, RAIN }

enum class WindDirection { SOUTHWEST }

data class Weather(
    val temperatureC: Int,
    val condition: WeatherCondition,
    val windKmh: Int,
    val windDirection: WindDirection
)

data class HomeUiState(
    val userName: String,
    @param:DrawableRes val avatarRes: Int?,
    val weather: Weather,
    val recentCatches: List<Catch>,
    val loadError: Boolean = false
)
