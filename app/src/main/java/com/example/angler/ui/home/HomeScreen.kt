package com.example.angler.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.angler.R
import com.example.angler.data.FakeData
import com.example.angler.data.HomeUiState
import com.example.angler.ui.home.components.ActionButtons
import com.example.angler.ui.home.components.BiteTipBanner
import com.example.angler.ui.home.components.CatchCard
import com.example.angler.ui.home.components.HomeHeader
import com.example.angler.ui.home.components.LocationRow
import com.example.angler.ui.home.components.WeatherCard
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.Background

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel(),
    onLuresClick: () -> Unit = {},
    onAddCatchClick: () -> Unit = {},
    onViewAllClick: () -> Unit = {},
    onThemeClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreenContent(
        uiState = uiState,
        onLuresClick = onLuresClick,
        onAddCatchClick = onAddCatchClick,
        onViewAllClick = onViewAllClick,
        onThemeClick = onThemeClick,
        modifier = modifier
    )
}

@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    onLuresClick: () -> Unit,
    onAddCatchClick: () -> Unit,
    onViewAllClick: () -> Unit,
    onThemeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 16.dp)
    ) {
        HomeHeader(
            userName = uiState.userName,
            avatarRes = uiState.avatarRes
        )

        Spacer(modifier = Modifier.height(12.dp))

        LocationRow(
            locationName = uiState.locationName,
            onThemeClick = onThemeClick
        )

        Spacer(modifier = Modifier.height(12.dp))

        WeatherCard(weather = uiState.weather)

        Spacer(modifier = Modifier.height(20.dp))

        RecentCatchesHeader(onViewAllClick = onViewAllClick)

        Spacer(modifier = Modifier.height(12.dp))

        CatchGrid(catches = uiState.recentCatches)

        Spacer(modifier = Modifier.height(16.dp))

        BiteTipBanner(tip = uiState.biteTip)

        Spacer(modifier = Modifier.height(16.dp))

        ActionButtons(
            onLuresClick = onLuresClick,
            onAddCatchClick = onAddCatchClick
        )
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
    catches: List<com.example.angler.data.CatchWithSpecies>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        catches.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    CatchCard(
                        item = item,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun HomeScreenPreview() {
    AnglerTheme {
        HomeScreenContent(
            uiState = FakeData.homeUiState(),
            onLuresClick = {},
            onAddCatchClick = {},
            onViewAllClick = {},
            onThemeClick = {}
        )
    }
}
