package com.example.angler.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.angler.R
import com.example.angler.data.Catch
import com.example.angler.data.CatchRepository
import com.example.angler.data.FakeData
import com.example.angler.data.HomeUiState
import com.example.angler.ui.home.components.AddCatchButton
import com.example.angler.ui.home.components.BiteTipBanner
import com.example.angler.ui.home.components.CatchCard
import com.example.angler.ui.home.components.HomeHeader
import com.example.angler.ui.home.components.LocationRow
import com.example.angler.ui.home.components.WeatherCard
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.Background
import com.example.angler.ui.theme.DarkGreen
import com.example.angler.ui.theme.PlaceholderBottom
import com.example.angler.ui.theme.White

@Composable
fun HomeScreen(
    displayName: String,
    userId: String,
    modifier: Modifier = Modifier,
    onAddCatchClick: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onThemeClick: () -> Unit = {},
    onOpenCatch: (String) -> Unit = {}
) {
    val repository = remember { CatchRepository() }
    val viewModel: HomeViewModel = viewModel(
        key = "home-$userId",
        factory = HomeViewModel.factory(userId, repository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreenContent(
        uiState = uiState.copy(userName = displayName),
        onAddCatchClick = onAddCatchClick,
        onOpenLibrary = onOpenLibrary,
        onThemeClick = onThemeClick,
        onOpenCatch = onOpenCatch,
        modifier = modifier
    )
}

@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    onAddCatchClick: () -> Unit,
    onOpenLibrary: () -> Unit,
    onThemeClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenCatch: (String) -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp)
        ) {
            HomeHeader(
                userName = uiState.userName,
                avatarRes = uiState.avatarRes
            )

            Spacer(modifier = Modifier.height(12.dp))

            LocationRow(
                locationName = stringResource(R.string.home_location_name),
                onThemeClick = onThemeClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            WeatherCard(weather = uiState.weather)

            Spacer(modifier = Modifier.height(20.dp))

            RecentCatchesHeader(onViewAllClick = onOpenLibrary)

            Spacer(modifier = Modifier.height(12.dp))

            CatchGrid(
                catches = uiState.recentCatches,
                loadError = uiState.loadError,
                onOpenCatch = onOpenCatch
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            BiteTipBanner(tip = stringResource(R.string.bite_tip, uiState.userName))
            Spacer(modifier = Modifier.height(12.dp))
            AddCatchButton(onClick = onAddCatchClick)
        }
    }
}

@Composable
private fun RecentCatchesHeader(onViewAllClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.recent_catches),
            style = AppTextStyles.sectionTitle
        )
        TextButton(onClick = onViewAllClick) {
            Text(
                text = stringResource(R.string.view_all),
                style = AppTextStyles.viewAll
            )
        }
    }
}

@Composable
private fun CatchGrid(
    catches: List<Catch>,
    loadError: Boolean,
    onOpenCatch: (String) -> Unit
) {
    when {
        loadError -> CatchMessageCard(
            text = stringResource(R.string.catches_load_failed),
            showFish = false
        )

        catches.isEmpty() -> CatchMessageCard(
            text = stringResource(R.string.catch_empty),
            showFish = true
        )

        else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            catches.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { item ->
                        CatchCard(
                            item = item,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenCatch(item.id) }
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CatchMessageCard(text: String, showFish: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(width = 1.dp, color = DarkGreen, shape = RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            if (showFish) {
                Image(
                    painter = painterResource(R.drawable.ic_fish),
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    colorFilter = ColorFilter.tint(PlaceholderBottom)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
            Text(
                text = text,
                style = AppTextStyles.catchEmpty,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun HomeScreenPreview() {
    AnglerTheme {
        HomeScreenContent(
            uiState = FakeData.homeUiState().copy(userName = stringResource(R.string.app_name)),
            onAddCatchClick = {},
            onOpenLibrary = {},
            onThemeClick = {}
        )
    }
}
