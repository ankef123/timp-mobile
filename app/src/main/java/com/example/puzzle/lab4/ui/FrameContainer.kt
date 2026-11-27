package com.example.puzzle.lab4.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.puzzle.lab4.model.FrameSettings
import com.example.puzzle.lab4.model.LabelItem

@Composable
internal fun FrameContainer(
    labels: List<LabelItem>,
    settings: FrameSettings,
    frameHeightDp: Int,
    contentScrollable: Boolean
) {
    val padding = settings.padding
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(frameHeightDp.dp),
        shape = RoundedCornerShape(settings.cornerRadiusDp.dp),
        color = Color(0xFF1976D2),
        border = BorderStroke(1.dp, Color(0xFF0D47A1)),
        shadowElevation = if (settings.hasShadow) 12.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (contentScrollable) {
                        Modifier.verticalScroll(rememberScrollState())
                    } else {
                        Modifier
                    }
                )
                .padding(
                    start = padding.leftDp.dp,
                    top = padding.topDp.dp,
                    end = padding.rightDp.dp,
                    bottom = padding.bottomDp.dp
                ),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            labels.forEach { label ->
                Text(label.text, color = Color.White)
            }
        }
    }
}
