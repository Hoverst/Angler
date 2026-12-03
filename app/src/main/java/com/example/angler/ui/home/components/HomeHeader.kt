package com.example.angler.ui.home.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.angler.R
import com.example.angler.localization.AppLocale
import com.example.angler.ui.theme.Accent
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.DarkGreen
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun HomeHeader(
    userName: String,
    @DrawableRes avatarRes: Int?,
    modifier: Modifier = Modifier,
    nowDate: LocalDate = LocalDate.now(),
    nowTime: LocalTime = LocalTime.now()
) {
    val dateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM", AppLocale.locale)
    val dateText = stringResource(
        R.string.date_label,
        nowDate.format(dateFormatter).uppercase(AppLocale.locale)
    )
    val period = when (nowTime.hour) {
        in 0 until 12 -> stringResource(R.string.greeting_morning)
        in 12 until 17 -> stringResource(R.string.greeting_afternoon)
        else -> stringResource(R.string.greeting_evening)
    }
    val greeting = stringResource(R.string.greeting_format, period, userName)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = dateText, style = AppTextStyles.dateLabel)
            Text(text = greeting, style = AppTextStyles.greeting)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Avatar(userName = userName, avatarRes = avatarRes)
    }
}

@Composable
private fun Avatar(
    userName: String,
    @DrawableRes avatarRes: Int?
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .border(width = 3.dp, color = Accent, shape = CircleShape)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (avatarRes != null) {
            Image(
                painter = painterResource(avatarRes),
                contentDescription = stringResource(R.string.cd_avatar),
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(DarkGreen),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userName.firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
                    style = AppTextStyles.avatarInitial
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeHeaderPreview() {
    AnglerTheme {
        HomeHeader(userName = stringResource(R.string.app_name), avatarRes = null)
    }
}
