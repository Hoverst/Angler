package com.example.angler.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.angler.R
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.Background

@Composable
fun StubScreen(
    title: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Background),
        contentAlignment = Alignment.Center
    ) {
        Text(text = title, style = AppTextStyles.stubTitle)
    }
}

@Preview(showBackground = true)
@Composable
private fun StubScreenPreview() {
    AnglerTheme {
        StubScreen(title = stringResource(R.string.tab_map))
    }
}
