package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.battleship.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Настройки", style = MaterialTheme.typography.headlineMedium)
            Text("Оформление")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("LIGHT" to "Светлая", "DARK" to "Тёмная", "SYSTEM" to "Система", "SCHEDULED" to "Расписание").forEach {
                    FilterChip(selected = ui.theme == it.first, onClick = { viewModel.setTheme(it.first) }, label = { Text(it.second) })
                }
            }
            Text("Расписание")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0..23).flatten().take(24).forEach { }
                OutlinedButton(onClick = { viewModel.setLightHour((ui.lightHour + 1) % 24) }, modifier = Modifier.weight(1f)) { Text("Светлая: ${ui.lightHour}:00") }
                OutlinedButton(onClick = { viewModel.setDarkHour((ui.darkHour + 1) % 24) }, modifier = Modifier.weight(1f)) { Text("Тёмная: ${ui.darkHour}:00") }
            }
            Text("Язык")
            Row {
                FilterChip(selected = ui.language == "RU", onClick = { viewModel.setLanguage("RU") }, label = { Text("Русский") })
                Spacer(Modifier.width(8.dp))
                FilterChip(selected = ui.language == "EN", onClick = { viewModel.setLanguage("EN") }, label = { Text("English") })
            }
            Text("Звуки и эффекты")
            Row { Switch(checked = ui.sound, onCheckedChange = viewModel::setSound); Text("Звук") }
            Row { Switch(checked = ui.vibration, onCheckedChange = viewModel::setVibration); Text("Вибрация") }
            Row { Switch(checked = ui.animations, onCheckedChange = viewModel::setAnimations); Text("Анимации") }
            Text("Игровые настройки")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("EASY", "NORMAL", "HARD").forEach {
                    FilterChip(selected = ui.difficulty == it, onClick = { viewModel.setDifficulty(it) }, label = { Text(it) })
                }
            }
            TextButton(onClick = onBack) { Text("Назад") }
        }
    }
}
