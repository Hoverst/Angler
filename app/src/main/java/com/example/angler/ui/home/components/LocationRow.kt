package com.example.angler.ui.home.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.angler.R
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.DarkTeal

@Composable
fun LocationRow(
    locationName: String,
    onThemeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.LocationOn,
            contentDescription = stringResource(R.string.cd_location),
            tint = DarkTeal,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = locationName, style = AppTextStyles.locationName)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.you_are_here),
            style = AppTextStyles.locationHint
        )
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onThemeClick, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = Icons.Outlined.WbSunny,
                contentDescription = stringResource(R.string.cd_theme_toggle),
                tint = DarkTeal,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LocationRowPreview() {
    AnglerTheme {
        LocationRow(
            locationName = stringResource(R.string.home_location_name),
            onThemeClick = {}
        )
    }
}
