package com.example.angler.ui.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.angler.R
import com.example.angler.data.Catch
import com.example.angler.data.CatchDefaults
import com.example.angler.data.CatchFormatting
import com.example.angler.data.GpsStub
import com.example.angler.data.LIBRARY_LOAD_LIMIT
import com.example.angler.data.LibraryFilter
import com.example.angler.data.applyFilter
import com.example.angler.data.libraryStats
import com.example.angler.data.speciesChips
import com.example.angler.ui.catches.DeleteCatchDialog
import com.example.angler.ui.components.Base64Photo
import com.example.angler.ui.components.CatchPhotoPlaceholder
import com.example.angler.ui.components.catchDateText
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.Background
import com.example.angler.ui.theme.DarkGreen
import com.example.angler.ui.theme.DarkTeal
import com.example.angler.ui.theme.GrayText
import com.example.angler.ui.theme.PlaceholderBottom
import com.example.angler.ui.theme.WeatherCardBg
import com.example.angler.ui.theme.White
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private val CardShape = RoundedCornerShape(16.dp)
private val TopPhotoShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
private val StatsShape = RoundedCornerShape(20.dp)
private val ChipShape = RoundedCornerShape(50)

@Composable
fun LibraryScreen(
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = viewModel(),
    onOpenCatch: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }

    // Close the dialog once the Firestore listener drops the deleted catch from the list.
    LaunchedEffect(uiState.allCatches, pendingDeleteId) {
        val id = pendingDeleteId
        if (id != null && uiState.allCatches.none { it.id == id }) {
            pendingDeleteId = null
        }
    }

    LibraryScreenContent(
        uiState = uiState,
        onSearchOpen = viewModel::onSearchOpen,
        onSearchClose = viewModel::onSearchClose,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onFilterSelected = viewModel::onFilterSelected,
        onOpenCatch = onOpenCatch,
        onLongPressCatch = { pendingDeleteId = it },
        modifier = modifier
    )

    val id = pendingDeleteId
    if (id != null) {
        DeleteCatchDialog(
            isDeleting = uiState.isDeleting,
            onConfirm = { viewModel.deleteCatch(id) },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
fun LibraryScreenContent(
    uiState: LibraryUiState,
    onSearchOpen: () -> Unit,
    onSearchClose: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
    onOpenCatch: (String) -> Unit = {},
    onLongPressCatch: (String) -> Unit = {}
) {
    when {
        uiState.isLoading -> LibraryState(
            text = null,
            showFish = false,
            showProgress = true,
            modifier = modifier
        )

        uiState.loadError -> LibraryState(
            text = stringResource(R.string.catches_load_failed),
            showFish = false,
            modifier = modifier
        )

        uiState.allCatches.isEmpty() -> LibraryState(
            text = stringResource(R.string.library_empty),
            showFish = true,
            modifier = modifier
        )

        else -> LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = modifier
                .fillMaxSize()
                .background(Background),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                LibraryHeader(
                    isSearchOpen = uiState.isSearchOpen,
                    searchQuery = uiState.searchQuery,
                    onSearchOpen = onSearchOpen,
                    onSearchClose = onSearchClose,
                    onSearchQueryChange = onSearchQueryChange
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                StatsCard(uiState = uiState)
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                FilterChipsRow(
                    uiState = uiState,
                    onFilterSelected = onFilterSelected
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = countLine(uiState),
                    style = AppTextStyles.libraryCount
                )
            }

            if (uiState.visibleCatches.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.library_nothing_found),
                            style = AppTextStyles.catchEmpty,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(items = uiState.visibleCatches, key = { it.id }) { item ->
                    LibraryCatchCard(
                        item = item,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenCatch(item.id) },
                        onLongClick = { onLongPressCatch(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryHeader(
    isSearchOpen: Boolean,
    searchQuery: String,
    onSearchOpen: () -> Unit,
    onSearchClose: () -> Unit,
    onSearchQueryChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (isSearchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = stringResource(R.string.library_search_placeholder),
                        style = AppTextStyles.librarySubtitle
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = GrayText
                    )
                },
                trailingIcon = {
                    IconButton(onClick = onSearchClose) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_search_close),
                            tint = DarkTeal
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = AppTextStyles.libraryTitle,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onSearchOpen) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = DarkTeal
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.library_subtitle),
            style = AppTextStyles.librarySubtitle,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun StatsCard(uiState: LibraryUiState) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(StatsShape)
            .background(WeatherCardBg)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_fish),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .size(104.dp)
                .alpha(0.14f),
            colorFilter = ColorFilter.tint(PlaceholderBottom)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatColumn(
                value = if (uiState.statsCountIsCapped) {
                    "${LIBRARY_LOAD_LIMIT}+"
                } else {
                    uiState.stats.count.toString()
                },
                caption = stringResource(R.string.library_stats_count_caption),
                valueStyle = AppTextStyles.libraryStatsNumber,
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.weight(1f)
            )
            StatColumn(
                value = uiState.stats.bestWeightKg?.let { weight ->
                    stringResource(R.string.catch_weight, CatchFormatting.weight(weight))
                } ?: stringResource(R.string.library_record_empty),
                caption = stringResource(R.string.library_stats_record_caption),
                valueStyle = AppTextStyles.libraryRecordNumber,
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatColumn(
    value: String,
    caption: String,
    valueStyle: androidx.compose.ui.text.TextStyle,
    horizontalAlignment: Alignment.Horizontal,
    modifier: Modifier = Modifier
) {
    val textAlign = if (horizontalAlignment == Alignment.End) TextAlign.End else TextAlign.Start

    Column(modifier = modifier, horizontalAlignment = horizontalAlignment) {
        Text(text = value, style = valueStyle, maxLines = 1, textAlign = textAlign)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = caption,
            style = AppTextStyles.libraryStatsCaption,
            textAlign = textAlign
        )
    }
}

@Composable
private fun FilterChipsRow(
    uiState: LibraryUiState,
    onFilterSelected: (LibraryFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChipButton(
            label = stringResource(R.string.library_filter_recent),
            selected = uiState.selectedFilter == LibraryFilter.Recent,
            onClick = { onFilterSelected(LibraryFilter.Recent) }
        )
        FilterChipButton(
            label = stringResource(R.string.library_filter_heaviest),
            selected = uiState.selectedFilter == LibraryFilter.Heaviest,
            onClick = { onFilterSelected(LibraryFilter.Heaviest) }
        )
        uiState.chips.forEach { chip ->
            FilterChipButton(
                label = chip.label,
                selected = uiState.selectedFilter == LibraryFilter.Species(chip.key),
                onClick = { onFilterSelected(LibraryFilter.Species(chip.key)) }
            )
        }
    }
}

@Composable
private fun FilterChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(ChipShape)
            .background(if (selected) DarkGreen else White)
            .border(
                width = 1.dp,
                color = if (selected) DarkGreen else DarkGreen.copy(alpha = 0.3f),
                shape = ChipShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = White,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = if (selected) {
                AppTextStyles.libraryChipSelected
            } else {
                AppTextStyles.libraryChip
            },
            color = if (selected) White else DarkTeal,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryCatchCard(
    item: Catch,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null
) {
    val caughtAt = Instant.ofEpochMilli(item.caughtAtMillis)
        .atZone(ZoneId.systemDefault())
        .toLocalDateTime()
    val dateLabel = CatchFormatting.dateLabel(caughtAt, today)

    Column(
        modifier = modifier
            .clip(CardShape)
            .background(White)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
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
                style = AppTextStyles.librarySpecies,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(
                    R.string.catch_weight,
                    CatchFormatting.weight(item.weightKg)
                ),
                style = AppTextStyles.libraryWeight,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = catchDateText(dateLabel),
                style = AppTextStyles.catchTime,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Place,
                    contentDescription = null,
                    tint = GrayText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = item.placeName,
                    style = AppTextStyles.libraryPlace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LibraryState(
    text: String?,
    showFish: Boolean,
    modifier: Modifier = Modifier,
    showProgress: Boolean = false
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        if (showProgress) {
            CircularProgressIndicator()
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (showFish) {
                    Image(
                        painter = painterResource(R.drawable.ic_fish),
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        colorFilter = ColorFilter.tint(PlaceholderBottom)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                if (text != null) {
                    Text(
                        text = text,
                        style = AppTextStyles.catchEmpty,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun countLine(uiState: LibraryUiState): String {
    val count = uiState.visibleCatches.size
    return if (uiState.countIsCapped) {
        stringResource(R.string.library_count_capped, LIBRARY_LOAD_LIMIT)
    } else {
        pluralStringResource(R.plurals.catches_count, count, count)
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun LibraryScreenPreview() {
    val catches = listOf(
        previewCatch("1", "Щука звичайна", 2.4, 1),
        previewCatch("2", "Короп", 6.2, 2),
        previewCatch("3", "Окунь", 0.8, 3),
        previewCatch("4", "Сом", 12.0, 5)
    )
    val chips = speciesChips(catches)

    AnglerTheme {
        LibraryScreenContent(
            uiState = LibraryUiState(
                isLoading = false,
                allCatches = catches,
                stats = libraryStats(catches),
                chips = chips,
                selectedFilter = LibraryFilter.Recent,
                visibleCatches = applyFilter(catches, LibraryFilter.Recent, "")
            ),
            onSearchOpen = {},
            onSearchClose = {},
            onSearchQueryChange = {},
            onFilterSelected = {}
        )
    }
}

private fun previewCatch(id: String, species: String, weightKg: Double, hoursAgo: Int) = Catch(
    id = id,
    species = species,
    weightKg = weightKg,
    lengthCm = null,
    latitude = GpsStub.LATITUDE,
    longitude = GpsStub.LONGITUDE,
    placeName = CatchDefaults.PLACE_NAME,
    caughtAtMillis = System.currentTimeMillis() - hoursAgo * 3_600_000L,
    photoBase64 = ""
)
