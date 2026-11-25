package com.example.angler.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.angler.R
import com.example.angler.ui.theme.AnglerTheme
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.DarkTeal
import com.example.angler.ui.theme.GrayText
import com.example.angler.ui.theme.NavBarBg
import com.example.angler.ui.theme.NavIndicator

enum class AppTab {
    Home,
    Map,
    Library,
    Profile
}

private data class TabItem(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun AppBottomBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        TabItem(AppTab.Home, R.string.tab_home, Icons.Filled.Home, Icons.Outlined.Home),
        TabItem(AppTab.Map, R.string.tab_map, Icons.Filled.Map, Icons.Outlined.Map),
        TabItem(
            AppTab.Library,
            R.string.tab_library,
            Icons.AutoMirrored.Filled.MenuBook,
            Icons.AutoMirrored.Outlined.MenuBook
        ),
        TabItem(AppTab.Profile, R.string.tab_profile, Icons.Filled.Person, Icons.Outlined.Person)
    )

    NavigationBar(
        modifier = modifier,
        containerColor = NavBarBg
    ) {
        items.forEach { item ->
            val selected = item.tab == selectedTab
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(item.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = stringResource(item.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(item.labelRes),
                        style = if (selected) {
                            AppTextStyles.navLabelSelected
                        } else {
                            AppTextStyles.navLabelUnselected
                        }
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DarkTeal,
                    selectedTextColor = DarkTeal,
                    indicatorColor = NavIndicator,
                    unselectedIconColor = GrayText,
                    unselectedTextColor = GrayText
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AppBottomBarPreview() {
    AnglerTheme {
        AppBottomBar(
            selectedTab = AppTab.Home,
            onTabSelected = {}
        )
    }
}
