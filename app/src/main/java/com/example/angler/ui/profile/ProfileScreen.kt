package com.example.angler.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.angler.R
import com.example.angler.ui.theme.Accent
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.Background
import com.example.angler.ui.theme.DarkGreen
import com.example.angler.ui.theme.White

@Composable
fun ProfileScreen(
    displayName: String,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }

    ProfileScreenContent(
        displayName = displayName,
        showLogoutDialog = showLogoutDialog,
        onLogoutClick = { showLogoutDialog = true },
        onDismissDialog = { showLogoutDialog = false },
        onConfirmLogout = {
            showLogoutDialog = false
            onLogout()
        },
        modifier = modifier
    )
}

@Composable
fun ProfileScreenContent(
    displayName: String,
    showLogoutDialog: Boolean,
    onLogoutClick: () -> Unit,
    onDismissDialog: () -> Unit,
    onConfirmLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.tab_profile),
            style = AppTextStyles.libraryTitle
        )

        Spacer(modifier = Modifier.height(20.dp))

        AccountCard(displayName = displayName)

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedButton(
            onClick = onLogoutClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
        ) {
            Text(
                text = stringResource(R.string.profile_logout_button),
                style = AppTextStyles.actionButton.copy(
                    color = MaterialTheme.colorScheme.error
                )
            )
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = onDismissDialog,
            title = { Text(stringResource(R.string.profile_logout_dialog_title)) },
            text = { Text(stringResource(R.string.profile_logout_dialog_text)) },
            confirmButton = {
                TextButton(onClick = onConfirmLogout) {
                    Text(
                        text = stringResource(R.string.profile_logout_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDialog) {
                    Text(text = stringResource(R.string.profile_logout_cancel))
                }
            }
        )
    }
}

@Composable
private fun AccountCard(
    displayName: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(White)
            .border(width = 1.dp, color = DarkGreen, shape = RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.profile_account_title),
            style = AppTextStyles.reviewSectionTitle
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(displayName = displayName)
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = displayName,
                    style = AppTextStyles.sectionTitle
                )
                Text(
                    text = stringResource(R.string.profile_account_name_caption),
                    style = AppTextStyles.libraryStatsCaption
                )
            }
        }
    }
}

@Composable
private fun Avatar(displayName: String) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .border(width = 3.dp, color = Accent, shape = CircleShape)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(DarkGreen),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = displayName.firstOrNull()?.uppercaseChar()?.toString().orEmpty(),
                style = AppTextStyles.avatarInitial
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun ProfileScreenPreview() {
    AnglerTheme {
        ProfileScreenContent(
            displayName = "CaseTest1",
            showLogoutDialog = false,
            onLogoutClick = {},
            onDismissDialog = {},
            onConfirmLogout = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun ProfileLogoutDialogPreview() {
    AnglerTheme {
        ProfileScreenContent(
            displayName = "CaseTest1",
            showLogoutDialog = true,
            onLogoutClick = {},
            onDismissDialog = {},
            onConfirmLogout = {}
        )
    }
}
