package com.example.battleship.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.battleship.ui.theme.LocalBattleColors

@Composable
fun ScoreHistoryChart(
    scores: List<Int>,
    modifier: Modifier = Modifier
) {
    val battle = LocalBattleColors.current
    Canvas(modifier.fillMaxWidth().height(120.dp)) {
        if (scores.isEmpty()) return@Canvas
        val max = (scores.maxOrNull() ?: 1).coerceAtLeast(1)
        val min = 0
        val stepX = size.width / (scores.size - 1).coerceAtLeast(1)
        val path = Path()
        scores.forEachIndexed { index, score ->
            val x = index * stepX
            val y = size.height - (score.toFloat() / max) * (size.height - 8.dp.toPx())
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, battle.primary, style = Stroke(3.dp.toPx()))
        scores.forEachIndexed { index, score ->
            val x = index * stepX
            val y = size.height - (score.toFloat() / max) * (size.height - 8.dp.toPx())
            drawCircle(battle.primary, 5.dp.toPx(), Offset(x, y))
        }
    }
}
