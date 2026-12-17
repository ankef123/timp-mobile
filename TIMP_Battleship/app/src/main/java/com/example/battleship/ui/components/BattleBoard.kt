package com.example.battleship.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.battleship.model.Position
import com.example.battleship.R
import com.example.battleship.ui.LocaleFormatting
import com.example.battleship.ui.theme.LocalBattleColors
import com.example.battleship.viewmodel.BoardUiState
import com.example.battleship.viewmodel.CellState

@Composable
fun BattleBoard(
    board: BoardUiState,
    interactionEnabled: Boolean,
    onCellClick: (Position) -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = true
) {
    val columns = stringArrayResource(R.array.board_columns)
    val locale = LocaleFormatting.applicationLocale(LocalContext.current)
    val battleColors = LocalBattleColors.current
    val availableDescription = stringResource(R.string.board_available)
    val unavailableDescription = stringResource(R.string.board_unavailable)
    Column(modifier = modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(24.dp).height(18.dp))
            columns.forEach { label ->
                Box(Modifier.weight(1f).height(18.dp), contentAlignment = Alignment.Center) {
                    Text(label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().background(battleColors.water)
        ) {
            Canvas(Modifier.matchParentSize()) {
                val labelWidth = 24.dp.toPx()
                val cellSize = (size.width - labelWidth) / 10f
                board.visibleShips.forEach { ship ->
                    val cells = ship.positions.sortedWith(compareBy<Position> { it.row }.thenBy { it.column })
                    if (cells.isNotEmpty()) {
                        val minRow = cells.minOf { it.row }
                        val maxRow = cells.maxOf { it.row }
                        val minColumn = cells.minOf { it.column }
                        val maxColumn = cells.maxOf { it.column }
                        val left = labelWidth + minColumn * cellSize + cellSize * 0.08f
                        val top = minRow * cellSize + cellSize * 0.18f
                        val right = labelWidth + (maxColumn + 1) * cellSize - cellSize * 0.08f
                        val bottom = (maxRow + 1) * cellSize - cellSize * 0.18f
                        val hull = Path().apply {
                            if (ship.horizontal) {
                                moveTo(left, top)
                                lineTo(right - cellSize * 0.3f, top)
                                lineTo(right, (top + bottom) / 2f)
                                lineTo(right - cellSize * 0.3f, bottom)
                                lineTo(left, bottom)
                            } else {
                                moveTo(left, top + cellSize * 0.3f)
                                lineTo((left + right) / 2f, top)
                                lineTo(right, top + cellSize * 0.3f)
                                lineTo(right, bottom)
                                lineTo(left, bottom)
                            }
                            close()
                        }
                        drawPath(hull, if (ship.isSunk) battleColors.sunk else battleColors.ship)
                        drawPath(hull, battleColors.grid, style = Stroke(1.dp.toPx()))
                        val cabin = if (ship.horizontal) {
                            androidx.compose.ui.geometry.Rect(
                                Offset(left + cellSize * (cells.size * 0.35f), top + cellSize * 0.12f),
                                Size(cellSize * 0.3f, bottom - top - cellSize * 0.24f)
                            )
                        } else {
                            androidx.compose.ui.geometry.Rect(
                                Offset(left + cellSize * 0.12f, top + cellSize * (cells.size * 0.35f)),
                                Size(right - left - cellSize * 0.24f, cellSize * 0.3f)
                            )
                        }
                        drawRoundRect(
                            battleColors.grid,
                            cabin.topLeft,
                            cabin.size,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cellSize * 0.08f)
                        )
                        ship.damagedPositions.forEach { damaged ->
                            drawCircle(
                                battleColors.hit,
                                cellSize * 0.16f,
                                Offset(
                                    labelWidth + (damaged.column + 0.5f) * cellSize,
                                    (damaged.row + 0.5f) * cellSize
                                )
                            )
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                for (row in 0..9) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        Box(Modifier.width(24.dp).aspectRatio(1f), contentAlignment = Alignment.Center) {
                            Text(LocaleFormatting.number(row + 1, locale), style = MaterialTheme.typography.labelSmall)
                        }
                        for (column in 0..9) {
                            val position = Position(row, column)
                            val cell = board[position]
                            val coordinate = "${columns[column]}${row + 1}"
                            val label = stringResource(when (cell.state) {
                                CellState.UNKNOWN -> R.string.board_unknown
                                CellState.EMPTY -> R.string.board_empty
                                CellState.SHIP -> R.string.board_ship
                                CellState.MISS -> R.string.board_miss
                                CellState.HIT -> R.string.board_hit
                                CellState.SUNK -> R.string.board_sunk
                            })
                            val enabled = interactionEnabled && cell.enabled
                            val cellDescription = stringResource(R.string.board_cell_description, coordinate, label)
                            val color by animateColorAsState(
                                targetValue = cellColor(cell.state),
                                animationSpec = if (animationsEnabled) tween(180) else snap(),
                                label = "cell-color"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(color)
                                    .border(0.5.dp, battleColors.grid, RectangleShape)
                                    .semantics {
                                        contentDescription = cellDescription
                                        stateDescription = if (enabled) availableDescription else unavailableDescription
                                    }
                                    .clickable(enabled = enabled, role = Role.Button) { onCellClick(position) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (cell.state) {
                                        CellState.UNKNOWN, CellState.EMPTY, CellState.SHIP -> ""
                                        CellState.MISS -> "•"
                                        CellState.HIT, CellState.SUNK -> "×"
                                    },
                                    color = when (cell.state) {
                                        CellState.MISS -> battleColors.grid
                                        CellState.HIT -> battleColors.hit
                                        CellState.SUNK -> battleColors.sunk
                                        else -> battleColors.ship
                                    },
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
}

@Composable
private fun cellColor(state: CellState): Color {
    val colors = LocalBattleColors.current
    return when (state) {
        CellState.UNKNOWN -> colors.water
        CellState.EMPTY -> colors.water
        CellState.SHIP -> Color.Transparent
        CellState.MISS -> colors.water
        CellState.HIT -> Color.Transparent
        CellState.SUNK -> Color.Transparent
    }
}
