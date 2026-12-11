package com.example.battleship.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.battleship.viewmodel.StatisticsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatisticsScreen(viewModel: StatisticsViewModel, onBack: () -> Unit, onResult: (String) -> Unit) {
    val results by viewModel.results.collectAsStateWithLifecycle()
    val victories = results.count { it.isVictory }
    val average = results.map { if (it.totalShots == 0) 0f else it.hits * 100f / it.totalShots }.average().toFloat()
    val totalTime = results.sumOf { it.durationMillis }
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Статистика", style = MaterialTheme.typography.headlineMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Все", "EASY", "NORMAL", "HARD").forEach {
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.setFilter(if (it == "Все") null else it) },
                        label = { Text(it) }
                    )
                }
            }
            Text("Партий: ${results.size} • Побед: $victories • Поражений: ${results.size - victories}")
            Text("Процент побед: ${if (results.isEmpty()) 0 else victories * 100 / results.size}%")
            Text("Средняя точность: ${"%.1f".format(average)}%")
            Text("Лучший: ${results.maxOfOrNull { it.score } ?: 0} • Время: ${totalTime / 60000} мин")
            if (results.isEmpty()) Text("Завершённых партий пока нет.")
            LazyColumn(Modifier.weight(1f)) {
                items(results) { result ->
                    ElevatedCard(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onResult(result.gameId) }) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(result.finishedAt)))
                                Text("${result.difficulty} • ${if (result.isVictory) "Победа" else "Поражение"}")
                            }
                            Text("${result.score}", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
            TextButton(onClick = onBack) { Text("Назад") }
        }
    }
}
