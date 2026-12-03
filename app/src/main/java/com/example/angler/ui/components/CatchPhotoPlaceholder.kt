package com.example.angler.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.angler.R
import com.example.angler.ui.theme.PlaceholderBottom
import com.example.angler.ui.theme.PlaceholderTop
import com.example.angler.ui.theme.White

@Composable
fun CatchPhotoPlaceholder(
    modifier: Modifier = Modifier,
    iconSize: Dp = 40.dp
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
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
            modifier = Modifier.size(iconSize),
            colorFilter = ColorFilter.tint(White.copy(alpha = 0.6f))
        )
    }
}
