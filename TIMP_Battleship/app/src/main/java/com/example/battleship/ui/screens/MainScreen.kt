package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.battleship.data.entity.SavedGameEntity
import com.example.battleship.R
import com.example.battleship.ui.components.AppBottomBar
import com.example.battleship.ui.LocaleFormatting
import com.example.battleship.ui.components.NavalCard
import com.example.battleship.ui.components.PrimaryActionButton
import com.example.battleship.ui.components.RadarBackground
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.example.battleship.data.preferences.battleshipDataStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun MainScreen(
    saved: SavedGameEntity?,
    bestScore: Int,
    wins: Int,
    error: String?,
    onDismissError: () -> Unit,
    onNewGame: () -> Unit,
    onContinue: () -> Unit,
    onRules: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit
) {
    val locale = LocaleFormatting.applicationLocale(LocalContext.current)
    val context = LocalContext.current
    val preferences by remember(context) {
        context.applicationContext.battleshipDataStore.data
    }.collectAsStateWithLifecycle(initialValue = androidx.datastore.preferences.core.emptyPreferences())
    val animationsEnabled = preferences[booleanPreferencesKey("animations")] ?: true
    Scaffold(
        bottomBar = { AppBottomBar("home", onHome = {}, onStatistics = onStats, onSettings = onSettings) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            RadarBackground(
                modifier = Modifier.fillMaxSize(),
                animated = animationsEnabled
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                androidx.compose.foundation.Image(
                    painter = painterResource(R.drawable.ic_battleship_logo),
                    contentDescription = null,
                    modifier = Modifier.size(104.dp)
                )
                Text(
                    stringResource(R.string.game_title),
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(R.string.app_subtitle),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NavalCard(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.home_best_label), style = MaterialTheme.typography.labelLarge)
                        Text(LocaleFormatting.number(bestScore, locale), style = MaterialTheme.typography.headlineMedium)
                    }
                    NavalCard(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.home_wins_label), style = MaterialTheme.typography.labelLarge)
                        Text(LocaleFormatting.number(wins, locale), style = MaterialTheme.typography.headlineMedium)
                    }
                }
                PrimaryActionButton(
                    text = stringResource(R.string.home_new_game),
                    onClick = onNewGame,
                    modifier = Modifier.fillMaxWidth()
                )
                saved?.let {
                    val stage = stringResource(if (it.phase == "PLACEMENT") R.string.home_placement else R.string.home_game)
                    val difficulty = stringResource(when (it.difficulty) {
                        "EASY" -> R.string.settings_easy
                        "HARD" -> R.string.settings_hard
                        else -> R.string.settings_normal
                    })
                    NavalCard(
                        modifier = Modifier.fillMaxWidth(),
                        selected = true
                    ) {
                        Text(stringResource(R.string.home_saved_title), style = MaterialTheme.typography.labelLarge)
                        Text(stage, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$difficulty • ${LocaleFormatting.dateTime(it.updatedAt, locale)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.home_continue))
                        }
                    }
                }
                TextButton(onClick = onRules, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.home_rules))
                }
            }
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
