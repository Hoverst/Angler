package com.example.angler.ui.home.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.angler.R
import com.example.angler.data.Catch
import com.example.angler.data.CatchWithSpecies
import com.example.angler.data.FishSpecies
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.DarkGreen
import com.example.angler.ui.theme.PlaceholderBottom
import com.example.angler.ui.theme.PlaceholderTop
import com.example.angler.ui.theme.White
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CardShape = RoundedCornerShape(16.dp)
private val TopPhotoShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)

@Composable
fun CatchCard(
    item: CatchWithSpecies,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now()
) {
    Column(
        modifier = modifier
            .clip(CardShape)
            .background(White)
            .border(width = 1.dp, color = DarkGreen, shape = CardShape)
    ) {
        CatchPhoto(
            photoRes = item.catch.photoRes,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(TopPhotoShape)
        )

        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = item.species.name,
                style = AppTextStyles.catchSpecies,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = formatWeight(item.catch.weightKg),
                    style = AppTextStyles.catchWeight
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = formatCatchTime(item.catch.caughtAt, today),
                    style = AppTextStyles.catchTime
                )
            }
        }
    }
}

@Composable
private fun CatchPhoto(
    photoRes: Int?,
    modifier: Modifier = Modifier
) {
    if (photoRes != null) {
        Image(
            painter = painterResource(photoRes),
            contentDescription = stringResource(R.string.cd_catch_photo),
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier.background(
                brush = Brush.verticalGradient(
                    colors = listOf(PlaceholderTop, PlaceholderBottom)
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            // Temporary fish icon; replace with Figma SVG later.
            Image(
                painter = painterResource(R.drawable.ic_fish),
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                colorFilter = ColorFilter.tint(White.copy(alpha = 0.6f))
            )
        }
    }
}

private fun formatWeight(weightKg: Double): String =
    String.format(Locale.US, "%.1f kg", weightKg)

@Composable
private fun formatCatchTime(caughtAt: LocalDateTime, today: LocalDate): String {
    val time = caughtAt.format(DateTimeFormatter.ofPattern("HH:mm"))
    val catchDate = caughtAt.toLocalDate()
    return when (catchDate) {
        today -> stringResource(R.string.catch_time_today, time)
        today.minusDays(1) -> stringResource(R.string.catch_time_yesterday, time)
        else -> {
            val date = catchDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
            stringResource(R.string.catch_time_other, date, time)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CatchCardPreview() {
    AnglerTheme {
        CatchCard(
            item = CatchWithSpecies(
                catch = Catch(
                    id = "c1",
                    speciesId = "largemouth_bass",
                    weightKg = 2.4,
                    caughtAt = LocalDateTime.now().withHour(8).withMinute(32)
                ),
                species = FishSpecies(
                    id = "largemouth_bass",
                    name = "Largemouth bass",
                    latinName = "Micropterus salmoides"
                )
            ),
            modifier = Modifier.fillMaxWidth(0.5f)
        )
    }
}
