package com.example.battleship.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.battleship.ui.theme.LocalBattleColors

@Composable
fun WinRateChart(
    percent: Int,
    modifier: Modifier = Modifier,
    centerText: String
) {
    val battle = LocalBattleColors.current
    Box(modifier = modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            drawArc(
                battle.grid,
                0f,
                360f,
                false,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                battle.victory,
                -90f,
                360f * percent / 100f,
                false,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Text(centerText)
    }
}
