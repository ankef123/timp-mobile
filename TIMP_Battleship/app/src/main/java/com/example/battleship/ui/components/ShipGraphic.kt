package com.example.battleship.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.battleship.ui.theme.LocalBattleColors

@Composable
fun ShipGraphic(
    length: Int,
    horizontal: Boolean = true,
    modifier: Modifier = Modifier,
    compactSize: Dp = 48.dp
) {
    val colors = LocalBattleColors.current
    Canvas(modifier.then(if (horizontal) Modifier.size(compactSize, 22.dp) else Modifier.size(22.dp, compactSize))) {
        val isHorizontal = horizontal
        val width = if (isHorizontal) size.width else size.height
        val height = if (isHorizontal) size.height else size.width
        val padding = 2.dp.toPx()
        val body = Path().apply {
            moveTo(padding, padding)
            lineTo(width - padding * 2.2f, padding)
            lineTo(width - padding, height * 0.5f)
            lineTo(width - padding * 2.2f, height - padding)
            lineTo(padding, height - padding)
            close()
        }
        if (!isHorizontal) {
            drawContext.transform.rotate(90f, Offset(size.width / 2f, size.height / 2f))
        }
        val finalPath = body
        if (isHorizontal) {
            drawPath(finalPath, colors.ship)
            drawPath(finalPath, color = colors.grid, style = Stroke(1.dp.toPx()))
            drawRect(colors.grid, topLeft = Offset(width * 0.42f, height * 0.18f), size = Size(width * 0.16f, height * 0.64f))
        } else {
            drawPath(finalPath, colors.ship)
            drawPath(finalPath, color = colors.grid, style = Stroke(1.dp.toPx()))
        }
    }
}
