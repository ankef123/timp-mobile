package com.example.battleship.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun RulesScreen(onBack: () -> Unit) {
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Правила игры", style = MaterialTheme.typography.headlineMedium)
            Text("Флот: один 4-палубный, два 3-палубных, три 2-палубных и четыре однопалубных корабля.")
            Text("Корабли размещаются по горизонтали или вертикали. Соприкосновение сторонами и углами запрещено.")
            Text("Попадание даёт +10 очков и сохраняет ход. Потопление дополнительно даёт +30 очков. Промах — −2 очка. Победа — +100.")
            Text("Первый ход делает игрок.")
            Text("Лёгкая стратегия выбирает случайную клетку. Средняя использует Hunt and Target. Сложная учитывает направление и сетку.")
            Canvas(Modifier.fillMaxWidth().height(120.dp)) {
                for (i in 0..5) {
                    drawRect(
                        color = if (i == 1) Color(0xFFEF4444) else if (i == 3) Color(0xFFBAE6FD) else Color(0xFF94A3B8),
                        topLeft = Offset(i * size.width / 6, 20f),
                        size = androidx.compose.ui.geometry.Size(size.width / 7, size.width / 7)
                    )
                }
            }
            Text("Схема: ■ корабль • промах • попадание × потопление")
            TextButton(onClick = onBack) { Text("Назад") }
        }
    }
}
