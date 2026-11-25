package com.example.angler.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phishing
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.angler.R
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.DarkGreen
import com.example.angler.ui.theme.White

@Composable
fun ActionButtons(
    onLuresClick: () -> Unit,
    onAddCatchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Phishing (hook) is a temporary stand-in; replace with Figma lure SVG later.
        ActionButton(
            text = stringResource(R.string.your_lures),
            icon = Icons.Outlined.Phishing,
            contentDescription = stringResource(R.string.cd_lures),
            onClick = onLuresClick,
            modifier = Modifier.weight(1f)
        )
        ActionButton(
            text = stringResource(R.string.add_catch),
            icon = Icons.Outlined.PhotoCamera,
            contentDescription = stringResource(R.string.cd_add_catch),
            onClick = onAddCatchClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DarkGreen,
            contentColor = White
        ),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
            tint = White
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, style = AppTextStyles.actionButton)
    }
}

@Preview(showBackground = true)
@Composable
private fun ActionButtonsPreview() {
    AnglerTheme {
        ActionButtons(onLuresClick = {}, onAddCatchClick = {})
    }
}
