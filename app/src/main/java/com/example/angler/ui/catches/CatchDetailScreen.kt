package com.example.angler.ui.catches

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.angler.R
import com.example.angler.data.Catch
import com.example.angler.data.CatchDefaults
import com.example.angler.data.CatchFormatting
import com.example.angler.ui.components.Base64Photo
import com.example.angler.ui.components.CatchPhotoPlaceholder
import com.example.angler.ui.components.OverlayIconButton
import com.example.angler.ui.components.PhotoViewer
import com.example.angler.ui.components.catchDayText
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.Background
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun CatchDetailScreen(
    viewModel: EditCatchViewModel,
    isDeleting: Boolean,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is EditCatchEvent.ShowMessage ->
                    snackbarHostState.showSnackbar(resources.getString(event.messageRes))
            }
        }
    }

    CatchDetailScreenContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onWeightChange = viewModel::onWeightChange,
        onLengthChange = viewModel::onLengthChange,
        onSpeciesChange = viewModel::onSpeciesChange,
        onSave = viewModel::save,
        onBack = onBack,
        modifier = modifier,
        isDeleting = isDeleting,
        onDelete = onDelete
    )
}

@Composable
fun CatchDetailScreenContent(
    state: EditCatchUiState,
    snackbarHostState: SnackbarHostState,
    onWeightChange: (String) -> Unit,
    onLengthChange: (String) -> Unit,
    onSpeciesChange: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isDeleting: Boolean = false,
    onDelete: () -> Unit = {}
) {
    val savedCatch = state.original

    when {
        state.isLoading -> CatchDetailStatus(
            showProgress = true,
            onBack = onBack,
            modifier = modifier
        )

        state.loadError -> CatchDetailStatus(
            textRes = R.string.catch_load_failed,
            showProgress = false,
            onBack = onBack,
            modifier = modifier
        )

        savedCatch == null -> CatchDetailStatus(
            textRes = R.string.catch_not_found,
            showProgress = false,
            onBack = onBack,
            modifier = modifier
        )

        else -> CatchDetailLoaded(
            state = state,
            savedCatch = savedCatch,
            snackbarHostState = snackbarHostState,
            onWeightChange = onWeightChange,
            onLengthChange = onLengthChange,
            onSpeciesChange = onSpeciesChange,
            onSave = onSave,
            onBack = onBack,
            modifier = modifier,
            isDeleting = isDeleting,
            onDelete = onDelete
        )
    }
}

@Composable
private fun CatchDetailLoaded(
    state: EditCatchUiState,
    savedCatch: Catch,
    snackbarHostState: SnackbarHostState,
    onWeightChange: (String) -> Unit,
    onLengthChange: (String) -> Unit,
    onSpeciesChange: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isDeleting: Boolean = false,
    onDelete: () -> Unit = {}
) {
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPhotoViewer by rememberSaveable { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val save = {
        keyboardController?.hide()
        focusManager.clearFocus()
        onSave()
    }
    val requestBack = {
        if (state.hasChanges) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(enabled = !showPhotoViewer, onBack = requestBack)

    val caughtAt = remember(savedCatch.caughtAtMillis) {
        Instant.ofEpochMilli(savedCatch.caughtAtMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
    }
    val dateLabel = remember(caughtAt) {
        CatchFormatting.dateLabel(caughtAt, LocalDate.now())
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .imePadding()
        ) {
            CatchPhotoHeader(
                title = stringResource(R.string.edit_title),
                onBack = requestBack,
                actionIcon = Icons.Filled.Fullscreen,
                actionContentDescription = stringResource(R.string.cd_view_photo),
                onAction = { showPhotoViewer = true },
                onPhotoClick = { showPhotoViewer = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.38f)
            ) {
                Base64Photo(
                    photoBase64 = savedCatch.photoBase64,
                    contentDescription = stringResource(R.string.cd_catch_photo),
                    modifier = Modifier.fillMaxSize(),
                    placeholder = { CatchPhotoPlaceholder(iconSize = 56.dp) }
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.62f),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.review_details_title),
                        style = AppTextStyles.sectionTitle
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.edit_subtitle,
                            catchDayText(dateLabel),
                            dateLabel.timeText,
                            savedCatch.placeName
                        ),
                        style = AppTextStyles.catchTime
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    CatchDetailsForm(
                        weightText = state.weightText,
                        lengthText = state.lengthText,
                        speciesText = state.speciesText,
                        fieldErrors = state.fieldErrors,
                        onWeightChange = onWeightChange,
                        onLengthChange = onLengthChange,
                        onSpeciesChange = onSpeciesChange,
                        onDone = save
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    CatchGpsCard(
                        latitude = savedCatch.latitude,
                        longitude = savedCatch.longitude
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    CatchPrimaryButton(
                        text = stringResource(R.string.catch_save_changes),
                        enabled = state.hasChanges,
                        isSaving = state.isSaving,
                        onClick = save
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    TextButton(
                        onClick = { showDeleteDialog = true },
                        enabled = !state.isSaving && !isDeleting,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.catch_delete))
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        )

        if (showPhotoViewer) {
            PhotoViewer(
                photoBase64 = savedCatch.photoBase64,
                onClose = { showPhotoViewer = false }
            )
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.cancel_changes_title)) },
            text = { Text(stringResource(R.string.cancel_changes_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    }
                ) {
                    Text(stringResource(R.string.cancel_changes_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.cancel_changes_keep))
                }
            }
        )
    }

    if (showDeleteDialog) {
        DeleteCatchDialog(
            isDeleting = isDeleting,
            onConfirm = onDelete,
            onDismiss = { showDeleteDialog = false }
        )
    }
}

@Composable
private fun CatchDetailStatus(
    onBack: () -> Unit,
    showProgress: Boolean,
    modifier: Modifier = Modifier,
    textRes: Int? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (showProgress) {
                CircularProgressIndicator()
            } else if (textRes != null) {
                Text(
                    text = stringResource(textRes),
                    style = AppTextStyles.catchEmpty,
                    textAlign = TextAlign.Center
                )
            }
        }

        OverlayIconButton(
            onClick = onBack,
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(8.dp)
        )
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun CatchDetailPreview() {
    val sample = Catch(
        id = "catch-1",
        species = "Щука звичайна",
        weightKg = 2.4,
        lengthCm = 45.0,
        latitude = 49.842,
        longitude = 24.032,
        placeName = CatchDefaults.PLACE_NAME,
        caughtAtMillis = System.currentTimeMillis(),
        photoBase64 = ""
    )

    AnglerTheme {
        CatchDetailScreenContent(
            state = EditCatchUiState(
                isLoading = false,
                original = sample,
                weightText = "2,4",
                lengthText = "45",
                speciesText = "Щука звичайна",
                hasChanges = false
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onWeightChange = {},
            onLengthChange = {},
            onSpeciesChange = {},
            onSave = {},
            onBack = {}
        )
    }
}
