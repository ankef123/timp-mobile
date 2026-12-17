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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.battleship.R
import android.graphics.Paint
import com.example.battleship.ui.components.NavalCard
import com.example.battleship.ui.components.ShipGraphic

@Composable
fun RulesScreen(onBack: () -> Unit) {
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.rules_title), style = MaterialTheme.typography.headlineMedium)
            NavalCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.rules_goal_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.rules_first_turn))
            }
            NavalCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.rules_fleet_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                listOf(4, 3, 2, 1).forEach { size ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ShipGraphic(length = size, compactSize = 64.dp)
                        Text("$size", style = MaterialTheme.typography.titleMedium)
                    }
                }
                Text(stringResource(R.string.rules_fleet))
            }
            NavalCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.rules_placement_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.rules_placement))
            }
            NavalCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.rules_scoring_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.rules_scoring))
            }
            NavalCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.rules_difficulty_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.rules_strategies))
            }
            val labels = listOf(
                stringResource(R.string.rules_ship),
                stringResource(R.string.rules_miss),
                stringResource(R.string.rules_hit),
                stringResource(R.string.rules_sunk)
            )
            val legendDescription = stringResource(R.string.rules_legend_description)
            val labelColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
            Canvas(
                Modifier.fillMaxWidth().height(116.dp).semantics {
                    contentDescription = legendDescription
                }
            ) {
                val cellSize = 42.dp.toPx()
                val cellTop = 8.dp.toPx()
                val labelBaseline = size.height - 8.dp.toPx()
                labels.forEachIndexed { index, label ->
                    val centerX = size.width * (index + 0.5f) / labels.size
                    drawRect(
                        color = when (index) {
                            1 -> Color(0xFFBAE6FD)
                            2 -> Color(0xFFEF4444)
                            3 -> Color(0xFF7F1D1D)
                            else -> Color(0xFF94A3B8)
                        },
                        topLeft = Offset(centerX - cellSize / 2f, cellTop),
                        size = androidx.compose.ui.geometry.Size(cellSize, cellSize)
                    )
                    when (index) {
                        0 -> {
                            drawLine(
                                Color(0xFF334155),
                                Offset(centerX - 10.dp.toPx(), cellTop + cellSize / 2),
                                Offset(centerX + 10.dp.toPx(), cellTop + cellSize / 2),
                                3.dp.toPx()
                            )
                            drawLine(
                                Color(0xFF334155),
                                Offset(centerX - 6.dp.toPx(), cellTop + cellSize / 2 - 5.dp.toPx()),
                                Offset(centerX + 6.dp.toPx(), cellTop + cellSize / 2 - 5.dp.toPx()),
                                3.dp.toPx()
                            )
                        }
                        1 -> drawCircle(
                            Color(0xFF0369A1),
                            radius = 4.dp.toPx(),
                            center = Offset(centerX, cellTop + cellSize / 2)
                        )
                        else -> {
                            val inset = 11.dp.toPx()
                            drawLine(Color.White, Offset(centerX - inset, cellTop + inset), Offset(centerX + inset, cellTop + cellSize - inset), 3.dp.toPx())
                            drawLine(Color.White, Offset(centerX + inset, cellTop + inset), Offset(centerX - inset, cellTop + cellSize - inset), 3.dp.toPx())
                        }
                    }
                    drawIntoCanvas { canvas ->
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = labelColor
                            textAlign = Paint.Align.CENTER
                            textSize = 12.sp.toPx()
                        }
                        canvas.nativeCanvas.drawText(label, centerX, labelBaseline, paint)
                    }
                }
            }
            Text(stringResource(R.string.rules_legend))
            TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
        }
    }
}
