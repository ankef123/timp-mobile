package com.example.battleship.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.battleship.R
import androidx.compose.ui.graphics.Color

@Composable
fun AppBottomBar(
    selected: String,
    onHome: () -> Unit,
    onStatistics: () -> Unit,
    onSettings: () -> Unit
) {
    NavigationBar(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer) {
        NavigationBarItem(
            selected = selected == "home",
            onClick = onHome,
            icon = { androidx.compose.material3.Icon(Icons.Filled.Home, contentDescription = stringResource(R.string.nav_home)) },
            label = { Text(stringResource(R.string.nav_home)) },
            colors = navColors()
        )
        NavigationBarItem(
            selected = selected == "statistics",
            onClick = onStatistics,
            icon = { androidx.compose.material3.Icon(Icons.Filled.QueryStats, contentDescription = stringResource(R.string.nav_statistics)) },
            label = { Text(stringResource(R.string.nav_statistics)) },
            colors = navColors()
        )
        NavigationBarItem(
            selected = selected == "settings",
            onClick = onSettings,
            icon = { androidx.compose.material3.Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_settings)) },
            label = { Text(stringResource(R.string.nav_settings)) },
            colors = navColors()
        )
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
    selectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
    indicatorColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
    unselectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
)
