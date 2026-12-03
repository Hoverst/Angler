package com.example.angler.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

@Composable
fun BiteTipBanner(
    tip: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Accent)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text = tip, style = AppTextStyles.biteTip)
    }
}

@Preview(showBackground = true)
@Composable
private fun BiteTipBannerPreview() {
    AnglerTheme {
        BiteTipBanner(tip = stringResource(R.string.bite_tip, stringResource(R.string.app_name)))
    }
}
