package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.battleship.data.entity.SavedGameEntity

@Composable
fun MainScreen(
    saved: SavedGameEntity?,
    onNewGame: () -> Unit,
    onContinue: () -> Unit,
    onRules: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit
) {
    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = false, onClick = onRules, icon = { Text("?", style = MaterialTheme.typography.titleMedium) }, label = { Text("Правила") })
                NavigationBarItem(selected = false, onClick = onStats, icon = { Text("▥", style = MaterialTheme.typography.titleMedium) }, label = { Text("Статистика") })
                NavigationBarItem(selected = false, onClick = onSettings, icon = { Text("⚙", style = MaterialTheme.typography.titleMedium) }, label = { Text("Настройки") })
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Text("⚓", style = MaterialTheme.typography.displayLarge)
            Text("Морской бой", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            Text("Battleship", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.weight(1f))
            Button(onClick = onNewGame, modifier = Modifier.fillMaxWidth()) { Text("Новая игра") }
            OutlinedButton(onClick = onContinue, enabled = saved != null, modifier = Modifier.fillMaxWidth()) {
                Text("Продолжить игру")
            }
            saved?.let {
                Text("${it.difficulty} • ${java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.getDefault()).format(it.updatedAt)}",
                    style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onRules, modifier = Modifier.weight(1f)) { Text("Правила") }
                OutlinedButton(onClick = onStats, modifier = Modifier.weight(1f)) { Text("Статистика") }
            }
            OutlinedButton(onClick = onSettings, modifier = Modifier.fillMaxWidth()) { Text("Настройки") }
        }
    }
}
