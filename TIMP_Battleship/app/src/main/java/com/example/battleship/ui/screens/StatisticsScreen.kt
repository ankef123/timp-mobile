package com.example.battleship.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.battleship.R
import com.example.battleship.viewmodel.StatisticsViewModel
import com.example.battleship.ui.components.AppBottomBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    onBack: () -> Unit,
    onResult: (String) -> Unit,
    onHome: () -> Unit,
    onSettings: () -> Unit
) {
    val results by viewModel.results.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    Scaffold(bottomBar = { AppBottomBar("statistics", onHome, onStatistics = {}, onSettings) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.headlineMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    R.string.stats_all to null,
                    R.string.settings_easy to "EASY",
                    R.string.settings_normal to "NORMAL",
                    R.string.settings_hard to "HARD"
                ).forEach { (label, value) ->
                    FilterChip(
                        selected = selectedFilter == value,
                        onClick = { viewModel.setFilter(value) },
                        label = { Text(stringResource(label)) }
                    )
                }
            }
            val filterLabel = stringResource(when (selectedFilter) {
                "EASY" -> R.string.settings_easy
                "NORMAL" -> R.string.settings_normal
                "HARD" -> R.string.settings_hard
                else -> R.string.stats_all
            })
            Text(
                stringResource(
                    if (selectedFilter == null) R.string.stats_all_summary else R.string.stats_difficulty_summary,
                    filterLabel
                )
            )
            Text(stringResource(R.string.stats_games, summary.games, summary.victories, summary.losses))
            Text(stringResource(R.string.stats_win_rate, summary.winRate))
            Text(stringResource(R.string.stats_average_accuracy, summary.averageAccuracy))
            Text(stringResource(R.string.stats_best_time, summary.bestScore, summary.totalDurationMillis / 60000))
            if (results.isEmpty()) Text(stringResource(R.string.stats_empty))
            LazyColumn(Modifier.weight(1f)) {
                items(results) { result ->
                    ElevatedCard(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onResult(result.gameId) }) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(result.finishedAt)))
                                val difficulty = stringResource(when (result.difficulty) {
                                    "EASY" -> R.string.settings_easy
                                    "HARD" -> R.string.settings_hard
                                    else -> R.string.settings_normal
                                })
                                Text("$difficulty • ${stringResource(if (result.isVictory) R.string.stats_win else R.string.stats_loss)}")
                            }
                            Text("${result.score}", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
            TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
        }
    }
}
