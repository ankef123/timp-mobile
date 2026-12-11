package com.example.battleship.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.battleship.model.Position
import com.example.battleship.viewmodel.BoardUiState
import com.example.battleship.viewmodel.CellState

@Composable
fun BattleBoard(
    board: BoardUiState,
    interactionEnabled: Boolean,
    animationsEnabled: Boolean = true,
    onCellClick: (Position) -> Unit,
    modifier: Modifier = Modifier
) {
    val language = LocalConfiguration.current.locales[0]?.language
    val columns = if (language == "ru") listOf("А", "Б", "В", "Г", "Д", "Е", "Ж", "З", "И", "К")
        else ('A'..'J').map(Char::toString)
    Column(modifier = modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(24.dp).height(18.dp))
            columns.forEach { label ->
                Box(Modifier.weight(1f).height(18.dp), contentAlignment = Alignment.Center) {
                    Text(label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            for (row in 0..9) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    Box(Modifier.width(24.dp).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        Text("${row + 1}", style = MaterialTheme.typography.labelSmall)
                    }
                    for (column in 0..9) {
                        val position = Position(row, column)
                        val cell = board[position]
                        val coordinate = "${columns[column]}${row + 1}"
                        val label = when (cell.state) {
                            CellState.UNKNOWN -> if (language == "ru") "неизвестно" else "unknown"
                            CellState.EMPTY -> if (language == "ru") "пусто" else "empty"
                            CellState.SHIP -> if (language == "ru") "корабль" else "ship"
                            CellState.MISS -> if (language == "ru") "мимо" else "miss"
                            CellState.HIT -> if (language == "ru") "попадание" else "hit"
                            CellState.SUNK -> if (language == "ru") "потоплен" else "sunk"
                        }
                        val enabled = interactionEnabled && cell.enabled
                        val color by animateColorAsState(
                            targetValue = cellColor(cell.state),
                            animationSpec = if (animationsEnabled) tween(180) else snap(),
                            label = "cell-color"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(color, RoundedCornerShape(2.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(2.dp))
                                .semantics {
                                    contentDescription = "$coordinate, $label"
                                    stateDescription = if (language == "ru") {
                                        if (enabled) "Можно выстрелить" else "Недоступно"
                                    } else if (enabled) "Available" else "Unavailable"
                                }
                                .clickable(enabled = enabled, role = Role.Button) { onCellClick(position) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (cell.state) {
                                    CellState.UNKNOWN, CellState.EMPTY -> ""
                                    CellState.SHIP -> "■"
                                    CellState.MISS -> "•"
                                    CellState.HIT -> "●"
                                    CellState.SUNK -> "×"
                                },
                                color = if (cell.state == CellState.MISS) Color(0xFF0B1728) else Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun cellColor(state: CellState): Color = when (state) {
    CellState.UNKNOWN -> Color(0xFF1B4965)
    CellState.EMPTY -> Color.Transparent
    CellState.SHIP -> Color(0xFF94A3B8)
    CellState.MISS -> Color(0xFFBAE6FD)
    CellState.HIT -> Color(0xFFF97316)
    CellState.SUNK -> Color(0xFFEF4444)
}
