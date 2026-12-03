package com.example.angler.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.angler.R
import com.example.angler.data.curated.CuratedSpot
import com.example.angler.data.curated.CuratedSpotReview
import com.example.angler.data.curated.curatedSpotTextRes
import com.example.angler.data.ukrainianPlural
import com.example.angler.localization.AppLocale
import com.example.angler.ui.theme.Accent
import com.example.angler.ui.theme.AppTextStyles

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterPlaceSheet(
    spot: CuratedSpot,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val texts = curatedSpotTextRes(spot.key)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = texts?.let { stringResource(it.title) } ?: spot.key,
                style = AppTextStyles.sectionTitle
            )

            texts?.let { textRes ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(textRes.region),
                    style = AppTextStyles.placeAddress
                )
            }

            spot.address?.let { address ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = address,
                    style = AppTextStyles.placeAddress
                )
            }

            if (spot.isApproximate) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.map_approximate_location),
                    style = AppTextStyles.reviewMeta
                )
            }

            spot.rating?.let { rating ->
                Spacer(modifier = Modifier.height(12.dp))
                RatingRow(rating = rating, ratingCount = spot.ratingCount ?: 0)
            }

            texts?.let { textRes ->
                Section(
                    title = stringResource(R.string.map_section_location),
                    body = stringResource(textRes.location)
                )
                Section(
                    title = stringResource(R.string.map_section_access),
                    body = stringResource(textRes.access)
                )
                Section(
                    title = stringResource(R.string.map_section_restrictions),
                    body = stringResource(textRes.restrictions)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.map_reviews_from_google),
                style = AppTextStyles.reviewSectionTitle
            )

            if (spot.reviews.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.map_no_reviews),
                    style = AppTextStyles.reviewText
                )
            } else {
                spot.reviews.forEach { review ->
                    ReviewItem(review = review)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.curated_disclaimer),
                style = AppTextStyles.reviewMeta
            )

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    runCatching { uriHandler.openUri(spot.googleMapsUri ?: mapsUrl(spot)) }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = stringResource(R.string.map_open_in_google_maps))
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.map_powered_by_google),
                style = AppTextStyles.mapAttribution
            )
        }
    }
}

@Composable
private fun Section(title: String, body: String) {
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = title,
        style = AppTextStyles.reviewSectionTitle
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = body,
        style = AppTextStyles.reviewText
    )
}

@Composable
private fun RatingRow(rating: Double, ratingCount: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = Accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(
                R.string.map_rating_line,
                formatRating(rating),
                ratingCount,
                ukrainianPlural(ratingCount, "оцінка", "оцінки", "оцінок")
            ),
            style = AppTextStyles.placeRating
        )
    }
}

@Composable
private fun ReviewItem(review: CuratedSpotReview) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = review.authorName ?: stringResource(R.string.map_anonymous_reviewer),
                style = AppTextStyles.reviewAuthor
            )

            review.rating?.let { rating ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = Accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = formatRating(rating),
                        style = AppTextStyles.reviewMeta
                    )
                }
            }
        }

        review.relativeTime?.let { relativeTime ->
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = relativeTime,
                style = AppTextStyles.reviewMeta
            )
        }

        review.text?.let { reviewText ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = reviewText,
                style = AppTextStyles.reviewText
            )
        }
    }

    HorizontalDivider()
}

private fun mapsUrl(spot: CuratedSpot): String =
    "https://www.google.com/maps/search/?api=1&query=${spot.latitude},${spot.longitude}"

private fun formatRating(rating: Double): String =
    String.format(AppLocale.locale, "%.1f", rating)
