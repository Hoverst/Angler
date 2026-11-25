package com.example.angler

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.angler.ui.home.HomeScreen
import com.example.angler.ui.map.MapScreen
import com.example.angler.ui.navigation.AppBottomBar
import com.example.angler.ui.navigation.AppTab
import com.example.angler.ui.navigation.StubScreen
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.Background

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnglerTheme {
                AnglerApp()
            }
        }
    }
}

@Composable
fun AnglerApp() {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.Home) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Background,
        bottomBar = {
            AppBottomBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        when (selectedTab) {
            AppTab.Home -> HomeScreen(
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.Map -> MapScreen(
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.Library -> StubScreen(
                title = stringResource(R.string.tab_library),
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.Profile -> StubScreen(
                title = stringResource(R.string.tab_profile),
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AnglerAppPreview() {
    AnglerTheme {
        AnglerApp()
    }
}
