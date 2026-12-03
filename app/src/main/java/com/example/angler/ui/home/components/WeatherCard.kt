package com.example.angler.ui.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.angler.R
import com.example.angler.data.Weather
import com.example.angler.data.WeatherCondition
import com.example.angler.data.WindDirection
import com.example.angler.ui.theme.Accent
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.DarkTeal
import com.example.angler.ui.theme.WeatherCardBg

@Composable
fun WeatherCard(
    weather: Weather,
    modifier: Modifier = Modifier
) {
    // Fish silhouette is a temporary placeholder; replace with Figma SVG later.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(WeatherCardBg)
            .padding(horizontal = 16.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_fish),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .width(110.dp),
            colorFilter = ColorFilter.tint(Accent.copy(alpha = 0.25f))
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = weatherIcon(weather.condition),
                    contentDescription = stringResource(R.string.cd_weather),
                    tint = DarkTeal,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = stringResource(R.string.weather_temp, weather.temperatureC),
                        style = AppTextStyles.weatherTemp
                    )
                    Text(
                        text = weatherConditionLabel(weather.condition),
                        style = AppTextStyles.weatherCondition
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.weather_wind, weather.windKmh),
                    style = AppTextStyles.weatherWind
                )
                Text(
                    text = stringResource(
                        R.string.weather_wind_label,
                        stringResource(weather.windDirection.labelRes())
                    ),
                    style = AppTextStyles.weatherWindLabel
                )
            }
        }
    }
}

private fun WindDirection.labelRes(): Int = when (this) {
    WindDirection.SOUTHWEST -> R.string.weather_wind_direction_southwest
}

@Composable
private fun weatherConditionLabel(condition: WeatherCondition): String {
    return when (condition) {
        WeatherCondition.SUNNY -> stringResource(R.string.weather_sunny)
        WeatherCondition.PARTLY_CLOUDY -> stringResource(R.string.weather_partly_cloudy)
        WeatherCondition.CLOUDY -> stringResource(R.string.weather_cloudy)
        WeatherCondition.RAIN -> stringResource(R.string.weather_rain)
    }
}

private fun weatherIcon(condition: WeatherCondition) = when (condition) {
    WeatherCondition.SUNNY -> Icons.Outlined.WbSunny
    WeatherCondition.PARTLY_CLOUDY,
    WeatherCondition.CLOUDY,
    WeatherCondition.RAIN -> Icons.Outlined.WbCloudy
}

@Preview(showBackground = true)
@Composable
private fun WeatherCardPreview() {
    AnglerTheme {
        WeatherCard(
            weather = Weather(16, WeatherCondition.PARTLY_CLOUDY, 12, WindDirection.SOUTHWEST)
        )
    }
}
