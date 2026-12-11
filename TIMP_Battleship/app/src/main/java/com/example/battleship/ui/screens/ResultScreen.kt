package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.battleship.viewmodel.ResultViewModel

@Composable
fun ResultScreen(gameId: String, viewModel: ResultViewModel, onPlayAgain: () -> Unit, onMenu: () -> Unit, onStatistics: () -> Unit) {
    LaunchedEffect(gameId) { viewModel.load(gameId) }
    val result by viewModel.result.collectAsStateWithLifecycle()
    val best by viewModel.best.collectAsStateWithLifecycle()
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (result == null) {
                CircularProgressIndicator()
            } else {
                val r = result!!
                Text(if (r.isVictory) "Победа!" else "Поражение", style = MaterialTheme.typography.headlineLarge)
                Text("Счёт: ${r.score}")
                Text("Сложность: ${r.difficulty}")
                Text("Выстрелы: ${r.totalShots} • Попадания: ${r.hits} • Промахи: ${r.misses}")
                val accuracy = if (r.totalShots == 0) 0f else r.hits * 100f / r.totalShots
                Text("Точность: ${"%.1f".format(accuracy)}% • Потоплено: ${r.sunkShips}")
                val seconds = r.durationMillis / 1000
                Text("Время: %02d:%02d".format(seconds / 60, seconds % 60))
                Text("Лучший результат сложности: ${best?.score ?: 0}")
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = onPlayAgain, modifier = Modifier.fillMaxWidth()) { Text("Играть ещё") }
            OutlinedButton(onClick = onMenu, modifier = Modifier.fillMaxWidth()) { Text("Главное меню") }
            OutlinedButton(onClick = onStatistics, modifier = Modifier.fillMaxWidth()) { Text("Статистика") }
        }
    }
}
