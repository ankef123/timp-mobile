package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.battleship.R
import com.example.battleship.viewmodel.ResultUiState
import com.example.battleship.viewmodel.ResultViewModel
import com.example.battleship.ui.LocaleFormatting
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.battleship.ui.components.NavalCard
import com.example.battleship.ui.components.PrimaryActionButton
import com.example.battleship.ui.components.SecondaryActionButton
import com.example.battleship.ui.theme.LocalBattleColors

@Composable
fun ResultScreen(
    gameId: String,
    viewModel: ResultViewModel,
    onPlayAgain: () -> Unit,
    onMenu: () -> Unit,
    onStatistics: () -> Unit
) {
    LaunchedEffect(gameId) { viewModel.load(gameId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = LocaleFormatting.applicationLocale(LocalContext.current)
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (val current = state) {
                ResultUiState.Loading -> CircularProgressIndicator()
                ResultUiState.NotFound -> Text(
                    stringResource(R.string.result_not_found),
                    color = MaterialTheme.colorScheme.error
                )
                ResultUiState.Error -> {
                    Text(stringResource(R.string.result_load_error), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { viewModel.load(gameId) }) {
                        Text(stringResource(R.string.result_retry))
                    }
                }
                is ResultUiState.Success -> {
                    val result = current.result
                    val battleColors = LocalBattleColors.current
                    val accent = if (result.isVictory) battleColors.victory else battleColors.sunk
                    NavalCard(
                        modifier = Modifier.fillMaxWidth(),
                        selected = result.isNewRecord
                    ) {
                        Text(
                            if (result.isVictory) "◆" else "—",
                            style = MaterialTheme.typography.displayMedium,
                            color = accent
                        )
                        Text(
                            stringResource(if (result.isVictory) R.string.result_victory else R.string.result_defeat),
                            style = MaterialTheme.typography.headlineLarge,
                            color = accent
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            LocaleFormatting.number(result.score, locale),
                            style = MaterialTheme.typography.displaySmall,
                            color = accent
                        )
                        Text(stringResource(R.string.result_score_label), style = MaterialTheme.typography.labelLarge)
                    }
                    if (result.isNewRecord) {
                        Text(
                            stringResource(R.string.result_record),
                            color = battleColors.record,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    val difficultyLabel = stringResource(when (result.difficulty) {
                        "EASY" -> R.string.settings_easy
                        "HARD" -> R.string.settings_hard
                        else -> R.string.settings_normal
                    })
                    Text(stringResource(R.string.result_difficulty, difficultyLabel))
                    val accuracy = if (result.totalShots == 0) 0.0 else result.hits.toDouble() / result.totalShots
                    val seconds = result.durationMillis / 1000
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ResultStatCard(Modifier.weight(1f), stringResource(R.string.result_accuracy_label), LocaleFormatting.percent(accuracy, locale))
                        ResultStatCard(Modifier.weight(1f), stringResource(R.string.result_time_label), LocaleFormatting.duration(seconds, locale))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ResultStatCard(Modifier.weight(1f), stringResource(R.string.result_shots_label), LocaleFormatting.number(result.totalShots, locale))
                        ResultStatCard(Modifier.weight(1f), stringResource(R.string.result_sunk_label), "${LocaleFormatting.number(result.sunkShips, locale)}/10")
                    }
                    NavalCard(modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.result_records_label), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.result_session_best, LocaleFormatting.number(current.sessionBestScore, locale)))
                        Text(stringResource(R.string.result_best, LocaleFormatting.number(current.difficultyBestScore, locale)))
                        Text(stringResource(R.string.result_all_time_best, LocaleFormatting.number(current.allTimeBestScore, locale)))
                    }
                }
            }
            PrimaryActionButton(
                text = stringResource(R.string.result_play_again),
                onClick = onPlayAgain,
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryActionButton(
                text = stringResource(R.string.result_menu),
                onClick = onMenu,
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = onStatistics, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nav_statistics))
            }
        }
    }
}

@Composable
private fun ResultStatCard(modifier: Modifier, label: String, value: String) {
    NavalCard(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
