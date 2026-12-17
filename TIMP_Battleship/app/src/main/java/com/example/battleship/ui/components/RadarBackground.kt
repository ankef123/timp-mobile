package com.example.battleship.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.battleship.ui.theme.LocalBattleColors

@Composable
fun RadarBackground(modifier: Modifier = Modifier, animated: Boolean = true) {
    val battle = LocalBattleColors.current
    val angle = if (animated) {
        val transition = rememberInfiniteTransition(label = "radar")
        val animatedAngle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
            label = "radar-angle"
        )
        animatedAngle
    } else 0f
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height * 0.38f)
        val radius = size.minDimension * 0.34f
        for (ring in 1..4) {
            drawCircle(battle.grid.copy(alpha = 0.25f), radius * ring / 4f, center, style = Stroke(1.dp.toPx()))
        }
        listOf(0f, 45f, 90f, 135f).forEach { rotation ->
            drawContext.transform.rotate(rotation)
            drawLine(battle.grid.copy(alpha = 0.18f), Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), 1.dp.toPx())
            drawLine(battle.grid.copy(alpha = 0.18f), Offset(center.x, center.y - radius), Offset(center.x, center.y + radius), 1.dp.toPx())
            drawContext.transform.rotate(-rotation)
        }
        drawContext.transform.rotate(angle)
        drawLine(battle.primary.copy(alpha = 0.55f), center, Offset(center.x + radius, center.y), 2.dp.toPx())
        drawContext.transform.rotate(-angle)
    }
}
