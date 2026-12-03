package com.example.angler.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.angler.R
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.Background

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    AuthScreenContent(
        state = state,
        onUsernameChange = viewModel::onUsernameChange,
        onPasswordChange = viewModel::onPasswordChange,
        onRepeatChange = viewModel::onRepeatChange,
        onSwitchMode = viewModel::switchMode,
        onSubmit = viewModel::submit,
        onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
        modifier = modifier
    )
}

@Composable
private fun AuthScreenContent(
    state: AuthUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRepeatChange: (String) -> Unit,
    onSwitchMode: () -> Unit,
    onSubmit: () -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val registering = state.mode == AuthMode.REGISTER
    val passwordImeAction = if (registering) ImeAction.Next else ImeAction.Done

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(
                if (registering) R.string.auth_register_title else R.string.auth_login_title
            ),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = state.username,
            onValueChange = onUsernameChange,
            label = { Text(stringResource(R.string.auth_username_label)) },
            singleLine = true,
            isError = AuthField.USERNAME in state.fieldErrors,
            supportingText = {
                state.fieldErrors[AuthField.USERNAME]?.let { Text(stringResource(it)) }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Next
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        PasswordField(
            value = state.password,
            onValueChange = onPasswordChange,
            labelRes = R.string.auth_password_label,
            errorRes = state.fieldErrors[AuthField.PASSWORD],
            passwordVisible = state.passwordVisible,
            imeAction = passwordImeAction,
            onToggleVisibility = onTogglePasswordVisibility,
            onNext = if (registering) {
                { focusManager.moveFocus(FocusDirection.Down) }
            } else {
                { keyboardController?.hide(); onSubmit() }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (registering) {
            Spacer(modifier = Modifier.height(8.dp))
            PasswordField(
                value = state.repeatPassword,
                onValueChange = onRepeatChange,
                labelRes = R.string.auth_repeat_password_label,
                errorRes = state.fieldErrors[AuthField.REPEAT_PASSWORD],
                passwordVisible = state.passwordVisible,
                imeAction = ImeAction.Done,
                onToggleVisibility = onTogglePasswordVisibility,
                onNext = { keyboardController?.hide(); onSubmit() },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = {
                keyboardController?.hide()
                onSubmit()
            },
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                stringResource(
                    if (registering) R.string.auth_register_button else R.string.auth_login_button
                )
            )
        }

        state.formError?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(error),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = onSwitchMode, enabled = !state.isLoading) {
            Text(
                stringResource(
                    if (registering) {
                        R.string.auth_switch_to_login
                    } else {
                        R.string.auth_switch_to_register
                    }
                )
            )
        }
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    labelRes: Int,
    errorRes: Int?,
    passwordVisible: Boolean,
    imeAction: ImeAction,
    onToggleVisibility: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(labelRes)) },
        singleLine = true,
        isError = errorRes != null,
        supportingText = { errorRes?.let { Text(stringResource(it)) } },
        visualTransformation = if (passwordVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(onClick = onToggleVisibility) {
                Icon(
                    imageVector = if (passwordVisible) {
                        Icons.Outlined.VisibilityOff
                    } else {
                        Icons.Outlined.Visibility
                    },
                    contentDescription = stringResource(
                        if (passwordVisible) R.string.auth_hide_password else R.string.auth_show_password
                    )
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Password,
            imeAction = imeAction
        ),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
            onNext = { onNext() },
            onDone = { keyboardController?.hide(); onNext() }
        ),
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
private fun RegisterAuthScreenPreview() {
    AnglerTheme {
        AuthScreenContent(
            state = AuthUiState(),
            onUsernameChange = {},
            onPasswordChange = {},
            onRepeatChange = {},
            onSwitchMode = {},
            onSubmit = {},
            onTogglePasswordVisibility = {},
            modifier = Modifier
                .fillMaxSize()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginAuthScreenPreview() {
    AnglerTheme {
        AuthScreenContent(
            state = AuthUiState(mode = AuthMode.LOGIN),
            onUsernameChange = {},
            onPasswordChange = {},
            onRepeatChange = {},
            onSwitchMode = {},
            onSubmit = {},
            onTogglePasswordVisibility = {},
            modifier = Modifier
                .fillMaxSize()
        )
    }
}
