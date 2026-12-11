package com.example.battleship.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.battleship.model.Board
import com.example.battleship.model.Position
import com.example.battleship.model.Ship

enum class BoardView { OWN, ENEMY }

@Composable
fun BattleBoard(
    board: Board,
    boardView: BoardView,
    interactionEnabled: Boolean,
    onCellClick: (Position) -> Unit,
    modifier: Modifier = Modifier,
    labels: Boolean = true
) {
    Column(modifier = modifier) {
        if (labels) Row(Modifier.height(20.dp)) {
            Spacer(Modifier.width(20.dp))
            for (column in 0..9) {
                Text(
                    text = if (labels) ('A'.code + column).toChar().toString() else "",
                    modifier = Modifier.weight(1f).wrapContentWidth(Alignment.CenterHorizontally),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            if (labels) Column(Modifier.width(20.dp)) {
                for (row in 0..9) Text("${row + 1}", Modifier.height(0.dp).weight(1f))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                for (row in 0..9) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (column in 0..9) {
                            val position = Position(row, column)
                            val ship = board.shipAt(position)
                            val shot = position in board.shots
                            val sunk = ship?.isSunk == true
                            val isHit = shot && ship != null
                            val isMiss = shot && ship == null
                            val showShip = boardView == BoardView.OWN && ship != null
                            val color = when {
                                sunk -> Color(0xFFEF4444)
                                isHit -> Color(0xFFF97316)
                                isMiss -> Color(0xFFBAE6FD)
                                showShip -> Color(0xFF94A3B8)
                                else -> Color(0xFF1B4965)
                            }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    .background(color)
                                    .then(if (interactionEnabled) Modifier.clickable { onCellClick(position) } else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when {
                                        sunk -> "×"
                                        isHit -> "●"
                                        isMiss -> "•"
                                        showShip -> "■"
                                        else -> ""
                                    },
                                    color = if (isMiss) Color(0xFF0B1728) else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
