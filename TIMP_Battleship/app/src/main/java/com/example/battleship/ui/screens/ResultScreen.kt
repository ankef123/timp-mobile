package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.battleship.viewmodel.ResultViewModel
import com.example.battleship.R

@Composable
fun ResultScreen(gameId: String, viewModel: ResultViewModel, onPlayAgain: () -> Unit, onMenu: () -> Unit, onStatistics: () -> Unit) {
    LaunchedEffect(gameId) { viewModel.load(gameId) }
    val result by viewModel.result.collectAsStateWithLifecycle()
    val best by viewModel.best.collectAsStateWithLifecycle()
    val isNewRecord by viewModel.isNewRecord.collectAsStateWithLifecycle()
    val loading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (loading) {
                CircularProgressIndicator()
            } else if (error != null) {
                Text(stringResource(R.string.result_not_found), color = MaterialTheme.colorScheme.error)
            } else {
                val r = result!!
                Text(stringResource(if (r.isVictory) R.string.result_victory else R.string.result_defeat), style = MaterialTheme.typography.headlineLarge)
                if (isNewRecord) Text(stringResource(R.string.result_record), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.result_score, r.score))
                val difficultyLabel = stringResource(when (r.difficulty) {
                    "EASY" -> R.string.settings_easy
                    "HARD" -> R.string.settings_hard
                    else -> R.string.settings_normal
                })
                Text(stringResource(R.string.result_difficulty, difficultyLabel))
                Text(stringResource(R.string.result_shots, r.totalShots, r.hits, r.misses))
                val accuracy = if (r.totalShots == 0) 0f else r.hits * 100f / r.totalShots
                Text(stringResource(R.string.result_accuracy, accuracy, r.sunkShips))
                val seconds = r.durationMillis / 1000
                Text(stringResource(R.string.result_time, seconds / 60, seconds % 60))
                Text(stringResource(R.string.result_best, best?.score ?: 0))
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = onPlayAgain, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.result_play_again)) }
            OutlinedButton(onClick = onMenu, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.result_menu)) }
            OutlinedButton(onClick = onStatistics, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.nav_statistics)) }
        }
    }
}
