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
import com.example.battleship.model.ShipOrientation
import com.example.battleship.ui.components.BattleBoard
import com.example.battleship.ui.components.BoardView
import com.example.battleship.viewmodel.PlacementViewModel

@Composable
fun PlacementScreen(viewModel: PlacementViewModel, onStart: () -> Unit, onBack: () -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val board = com.example.battleship.model.Board(ui.ships)
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Расстановка флота", style = MaterialTheme.typography.headlineSmall)
            Text("Корабли: ${ui.ships.size}/10 • Размер: ${ui.selectedSize} • ${if (ui.orientation == ShipOrientation.HORIZONTAL) "Горизонтально" else "Вертикально"}")
            BattleBoard(
                board = board,
                boardView = BoardView.OWN,
                interactionEnabled = true,
                onCellClick = { position ->
                    if (ui.ships.any { position in it.positions }) viewModel.remove(position) else viewModel.place(position)
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (ui.message.isNotEmpty()) Text(ui.message, color = MaterialTheme.colorScheme.error)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(4, 3, 2, 1).forEach { size ->
                    val remaining = com.example.battleship.services.game.ShipPlacementService().countForSize(size) -
                        ui.ships.count { it.size == size }
                    FilterChip(
                        selected = ui.selectedSize == size,
                        onClick = { viewModel.selectSize(size) },
                        label = { Text("$size × $remaining") },
                        enabled = remaining > 0
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = viewModel::toggleOrientation, modifier = Modifier.weight(1f)) { Text("Ориентация") }
                OutlinedButton(onClick = viewModel::randomize, modifier = Modifier.weight(1f)) { Text("Случайно") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = viewModel::clear, modifier = Modifier.weight(1f)) { Text("Очистить") }
                Button(onClick = onStart, enabled = ui.isComplete, modifier = Modifier.weight(1f)) { Text("Начать бой") }
            }
            TextButton(onClick = onBack) { Text("Назад") }
        }
    }
}
