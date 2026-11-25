package com.example.angler.ui.map

import androidx.compose.foundation.clickable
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
import com.example.angler.data.WaterPlace
import com.example.angler.data.WaterReview
import com.example.angler.ui.theme.Accent
import com.example.angler.ui.theme.AppTextStyles
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterPlaceSheet(
    place: WaterPlace,
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = place.name,
                style = AppTextStyles.sectionTitle
            )

            place.address?.let { address ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = address,
                    style = AppTextStyles.placeAddress
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            RatingRow(rating = place.rating, ratingCount = place.userRatingCount)

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.map_reviews_from_google),
                style = AppTextStyles.reviewSectionTitle
            )

            if (place.reviews.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.map_no_reviews),
                    style = AppTextStyles.reviewText
                )
            } else {
                place.reviews.forEach { review ->
                    ReviewItem(
                        review = review,
                        onAuthorClick = { uri ->
                            runCatching { uriHandler.openUri(uri) }
                        }
                    )
                }
            }

            place.googleMapsUri?.let { googleMapsUri ->
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { runCatching { uriHandler.openUri(googleMapsUri) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = stringResource(R.string.map_open_in_google_maps))
                }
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
private fun RatingRow(rating: Double?, ratingCount: Int) {
    if (rating == null) {
        Text(
            text = stringResource(R.string.map_no_rating),
            style = AppTextStyles.reviewMeta
        )
        return
    }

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
                R.string.map_rating_count,
                formatRating(rating),
                ratingCount
            ),
            style = AppTextStyles.placeRating
        )
    }
}

@Composable
private fun ReviewItem(
    review: WaterReview,
    onAuthorClick: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val authorModifier = if (review.authorUri != null) {
                Modifier.clickable { onAuthorClick(review.authorUri) }
            } else {
                Modifier
            }
            Text(
                text = review.authorName ?: stringResource(R.string.map_anonymous_reviewer),
                style = AppTextStyles.reviewAuthor,
                modifier = authorModifier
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

private fun formatRating(rating: Double): String =
    String.format(Locale.getDefault(), "%.1f", rating)
