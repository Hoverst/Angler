package com.example.angler.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.angler.R
import com.example.angler.data.Catch
import com.example.angler.data.CatchDefaults
import com.example.angler.data.CatchFormatting
import com.example.angler.ui.components.Base64Photo
import com.example.angler.ui.components.CatchPhotoPlaceholder
import com.example.angler.ui.components.catchDateText
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.DarkGreen
import com.example.angler.ui.theme.White
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val CardShape = RoundedCornerShape(16.dp)
private val TopPhotoShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)

@Composable
fun CatchCard(
    item: Catch,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    onClick: () -> Unit = {}
) {
    val caughtAt = Instant.ofEpochMilli(item.caughtAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    val dateLabel = CatchFormatting.dateLabel(caughtAt, today)

    Column(
        modifier = modifier
            .clip(CardShape)
            .background(White)
            .clickable(onClick = onClick)
            .border(width = 1.dp, color = DarkGreen, shape = CardShape)
    ) {
        Base64Photo(
            photoBase64 = item.photoBase64,
            contentDescription = stringResource(R.string.cd_catch_photo),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(TopPhotoShape),
            placeholder = { CatchPhotoPlaceholder() }
        )

        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = item.species,
                style = AppTextStyles.catchSpecies,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = stringResource(
                        R.string.catch_weight,
                        CatchFormatting.weight(item.weightKg)
                    ),
                    style = AppTextStyles.catchWeight
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = catchDateText(dateLabel),
                    style = AppTextStyles.catchTime
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CatchCardPreview() {
    AnglerTheme {
        CatchCard(
            item = Catch(
                id = "1",
                species = "Щука звичайна",
                weightKg = 2.4,
                lengthCm = 45.0,
                latitude = 49.842,
                longitude = 24.032,
                placeName = CatchDefaults.PLACE_NAME,
                caughtAtMillis = System.currentTimeMillis(),
                photoBase64 = ""
            ),
            modifier = Modifier.fillMaxWidth(0.5f)
        )
    }
}
