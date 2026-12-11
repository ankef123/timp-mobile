package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.battleship.model.Difficulty

@Composable
fun DifficultyScreen(onSelected: (Difficulty) -> Unit) {
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Выбор сложности", style = MaterialTheme.typography.headlineMedium)
            listOf(
                Difficulty.EASY to "Лёгкая — случайные выстрелы",
                Difficulty.NORMAL to "Средняя — Hunt and Target",
                Difficulty.HARD to "Сложная — анализ направления"
            ).forEach { (difficulty, description) ->
                ElevatedCard(onClick = { onSelected(difficulty) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(difficulty.name, style = MaterialTheme.typography.titleLarge)
                        Text(description)
                    }
                }
            }
        }
    }
}
