package com.example.battleship.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.battleship.R

@Composable
fun AppBottomBar(
    selected: String,
    onHome: () -> Unit,
    onStatistics: () -> Unit,
    onSettings: () -> Unit
) {
    NavigationBar {
        NavigationBarItem(
            selected = selected == "home",
            onClick = onHome,
            icon = { androidx.compose.material3.Icon(Icons.Filled.Home, contentDescription = stringResource(R.string.nav_home)) },
            label = { Text(stringResource(R.string.nav_home)) }
        )
        NavigationBarItem(
            selected = selected == "statistics",
            onClick = onStatistics,
            icon = { androidx.compose.material3.Icon(Icons.Filled.QueryStats, contentDescription = stringResource(R.string.nav_statistics)) },
            label = { Text(stringResource(R.string.nav_statistics)) }
        )
        NavigationBarItem(
            selected = selected == "settings",
            onClick = onSettings,
            icon = { androidx.compose.material3.Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_settings)) },
            label = { Text(stringResource(R.string.nav_settings)) }
        )
    }
}
