package com.example.angler.ui.catches

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.angler.R
import com.example.angler.data.CatchFormatting
import com.example.angler.ui.components.OverlayIconButton
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.CatchFormBg
import com.example.angler.ui.theme.ConfirmButtonBg
import com.example.angler.ui.theme.DarkGreen
import com.example.angler.ui.theme.GpsCardBg
import com.example.angler.ui.theme.White

/**
 * Photo area shared by the add/review screen and the catch detail screen: the caller
 * supplies the photo content and an optional top-right action (retake / expand).
 */
@Composable
fun CatchPhotoHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actionIcon: ImageVector? = null,
    actionContentDescription: String = "",
    onAction: (() -> Unit)? = null,
    onPhotoClick: (() -> Unit)? = null,
    photo: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (onPhotoClick != null) {
                        Modifier.clickable(onClick = onPhotoClick)
                    } else {
                        Modifier
                    }
                )
        ) {
            photo()
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )

        CatchTopBar(
            title = title,
            onBack = onBack,
            actionIcon = actionIcon,
            actionContentDescription = actionContentDescription,
            onAction = onAction,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        )
    }
}

@Composable
private fun CatchTopBar(
    title: String,
    onBack: () -> Unit,
    actionIcon: ImageVector?,
    actionContentDescription: String,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        OverlayIconButton(
            onClick = onBack,
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            modifier = Modifier.align(Alignment.CenterStart)
        )
        Text(
            text = title,
            color = White,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center)
        )
        if (actionIcon != null && onAction != null) {
            OverlayIconButton(
                onClick = onAction,
                icon = actionIcon,
                contentDescription = actionContentDescription,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}

/** Weight / length / species fields shared by the add and edit screens. */
@Composable
fun CatchDetailsForm(
    weightText: String,
    lengthText: String,
    speciesText: String,
    fieldErrors: Map<CatchField, Int>,
    onWeightChange: (String) -> Unit,
    onLengthChange: (String) -> Unit,
    onSpeciesChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CatchFormBg)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CatchNumberField(
                    value = weightText,
                    onValueChange = onWeightChange,
                    labelRes = R.string.catch_weight_label,
                    suffixRes = R.string.catch_weight_suffix,
                    errorRes = fieldErrors[CatchField.WEIGHT],
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    modifier = Modifier.weight(1f)
                )
                CatchNumberField(
                    value = lengthText,
                    onValueChange = onLengthChange,
                    labelRes = R.string.catch_length_label,
                    suffixRes = R.string.catch_length_suffix,
                    errorRes = fieldErrors[CatchField.LENGTH],
                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = speciesText,
            onValueChange = onSpeciesChange,
            label = { Text(stringResource(R.string.catch_species_label)) },
            placeholder = { Text(stringResource(R.string.catch_species_placeholder)) },
            singleLine = true,
            isError = fieldErrors[CatchField.SPECIES] != null,
            supportingText = {
                fieldErrors[CatchField.SPECIES]?.let { Text(stringResource(it)) }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CatchNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    labelRes: Int,
    suffixRes: Int,
    errorRes: Int?,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(labelRes)) },
        suffix = { Text(stringResource(suffixRes)) },
        singleLine = true,
        isError = errorRes != null,
        supportingText = { errorRes?.let { Text(stringResource(it)) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        modifier = modifier
    )
}

@Composable
fun CatchGpsCard(
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GpsCardBg)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.GpsFixed,
            contentDescription = null,
            tint = DarkGreen,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(
                R.string.catch_gps_added,
                CatchFormatting.coordinate(latitude),
                CatchFormatting.coordinate(longitude)
            ),
            style = AppTextStyles.mapMessage
        )
    }
}

@Composable
fun CatchPrimaryButton(
    text: String,
    enabled: Boolean,
    isSaving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled && !isSaving,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ConfirmButtonBg,
            contentColor = DarkGreen,
            disabledContainerColor = ConfirmButtonBg.copy(alpha = 0.6f),
            disabledContentColor = DarkGreen
        )
    ) {
        if (isSaving) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = DarkGreen,
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
