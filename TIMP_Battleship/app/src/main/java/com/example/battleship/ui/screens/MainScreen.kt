package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.battleship.data.entity.SavedGameEntity
import com.example.battleship.R
import com.example.battleship.ui.components.AppBottomBar
import com.example.battleship.ui.LocaleFormatting
import androidx.compose.ui.platform.LocalContext

@Composable
fun MainScreen(
    saved: SavedGameEntity?,
    bestScore: Int,
    error: String?,
    onDismissError: () -> Unit,
    onNewGame: () -> Unit,
    onContinue: () -> Unit,
    onRules: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit
) {
    val locale = LocaleFormatting.applicationLocale(LocalContext.current)
    Scaffold(
        bottomBar = { AppBottomBar("home", onHome = {}, onStatistics = onStats, onSettings = onSettings) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Text("⚓", style = MaterialTheme.typography.displayLarge)
            Text(stringResource(R.string.game_title), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            Text(stringResource(R.string.app_subtitle), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.home_best, LocaleFormatting.number(bestScore, locale)), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            Button(onClick = onNewGame, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.home_new_game)) }
            OutlinedButton(onClick = onContinue, enabled = saved != null, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.home_continue))
            }
            saved?.let {
                val stage = stringResource(if (it.phase == "PLACEMENT") R.string.home_placement else R.string.home_game)
                Text("$stage • ${LocaleFormatting.dateTime(it.updatedAt, locale)}", style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onRules, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.home_rules)) }
                OutlinedButton(onClick = onStats, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.nav_statistics)) }
            }
            OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.nav_settings)) }
            if (error != null) {
                AlertDialog(
                    onDismissRequest = onDismissError,
                    title = { Text(stringResource(R.string.home_error_title)) },
                    text = { Text(error) },
                    confirmButton = { TextButton(onClick = onDismissError) { Text(stringResource(R.string.common_ok)) } }
                )
            }
        }
    }
}
