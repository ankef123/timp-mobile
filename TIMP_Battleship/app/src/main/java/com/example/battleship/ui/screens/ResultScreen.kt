package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
            Modifier.fillMaxSize().padding(padding).padding(24.dp),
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
                    Text(
                        stringResource(if (result.isVictory) R.string.result_victory else R.string.result_defeat),
                        style = MaterialTheme.typography.headlineLarge
                    )
                    if (result.isNewRecord) {
                        Text(
                            stringResource(R.string.result_record),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Text(stringResource(R.string.result_score, LocaleFormatting.number(result.score, locale)))
                    val difficultyLabel = stringResource(when (result.difficulty) {
                        "EASY" -> R.string.settings_easy
                        "HARD" -> R.string.settings_hard
                        else -> R.string.settings_normal
                    })
                    Text(stringResource(R.string.result_difficulty, difficultyLabel))
                    Text(stringResource(
                        R.string.result_shots,
                        LocaleFormatting.number(result.totalShots, locale),
                        LocaleFormatting.number(result.hits, locale),
                        LocaleFormatting.number(result.misses, locale)
                    ))
                    val accuracy = if (result.totalShots == 0) 0.0 else result.hits.toDouble() / result.totalShots
                    Text(stringResource(
                        R.string.result_accuracy,
                        LocaleFormatting.percent(accuracy, locale),
                        LocaleFormatting.number(result.sunkShips, locale)
                    ))
                    val seconds = result.durationMillis / 1000
                    Text(stringResource(R.string.result_time, LocaleFormatting.duration(seconds, locale)))
                    Text(stringResource(R.string.result_best, LocaleFormatting.number(current.difficultyBestScore, locale)))
                    Text(stringResource(R.string.result_all_time_best, LocaleFormatting.number(current.allTimeBestScore, locale)))
                    Text(stringResource(R.string.result_session_best, LocaleFormatting.number(current.sessionBestScore, locale)))
                }
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = onPlayAgain, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.result_play_again))
            }
            OutlinedButton(onClick = onMenu, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.result_menu))
            }
            OutlinedButton(onClick = onStatistics, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nav_statistics))
            }
        }
    }
}
