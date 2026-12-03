package com.example.angler.ui.catches

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.angler.R
import com.example.angler.data.CatchDefaults
import com.example.angler.data.CatchFormatting
import com.example.angler.data.GpsStub
import com.example.angler.ui.components.CatchPhotoPlaceholder
import com.example.angler.ui.components.FilePhoto
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.Background
import java.time.LocalDateTime

@Composable
fun ReviewCatchScreen(
    viewModel: AddCatchViewModel,
    userId: String,
    onBack: () -> Unit,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val capturedAt = remember { LocalDateTime.now() }

    BackHandler(onBack = onBack)

    ReviewCatchScreenContent(
        state = state,
        capturedAt = capturedAt,
        onWeightChange = viewModel::onWeightChange,
        onLengthChange = viewModel::onLengthChange,
        onSpeciesChange = viewModel::onSpeciesChange,
        onConfirm = { viewModel.confirm(userId) },
        onBack = onBack,
        onRetake = onRetake,
        modifier = modifier
    )
}

@Composable
fun ReviewCatchScreenContent(
    state: AddCatchUiState,
    capturedAt: LocalDateTime,
    onWeightChange: (String) -> Unit,
    onLengthChange: (String) -> Unit,
    onSpeciesChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val confirm = {
        keyboardController?.hide()
        focusManager.clearFocus()
        onConfirm()
    }
    val timeText = CatchFormatting
        .dateLabel(capturedAt, capturedAt.toLocalDate())
        .timeText

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .imePadding()
    ) {
        CatchPhotoHeader(
            title = stringResource(R.string.review_title),
            onBack = onBack,
            actionIcon = Icons.Filled.Refresh,
            actionContentDescription = stringResource(R.string.cd_retake),
            onAction = onRetake,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.38f)
        ) {
            FilePhoto(
                path = state.pendingPhotoPath,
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
                        R.string.review_subtitle_today,
                        timeText,
                        CatchDefaults.PLACE_NAME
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
                    onDone = confirm
                )

                Spacer(modifier = Modifier.height(12.dp))

                CatchGpsCard(
                    latitude = GpsStub.LATITUDE,
                    longitude = GpsStub.LONGITUDE
                )

                Spacer(modifier = Modifier.height(20.dp))

                CatchPrimaryButton(
                    text = stringResource(R.string.catch_confirm),
                    enabled = true,
                    isSaving = state.isSaving,
                    onClick = confirm
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun ReviewCatchPreview() {
    AnglerTheme {
        ReviewCatchScreenContent(
            state = AddCatchUiState(
                weightText = "2,4",
                lengthText = "45",
                speciesText = "Щука звичайна"
            ),
            capturedAt = LocalDateTime.of(2026, 10, 22, 9, 40),
            onWeightChange = {},
            onLengthChange = {},
            onSpeciesChange = {},
            onConfirm = {},
            onBack = {},
            onRetake = {}
        )
    }
}
