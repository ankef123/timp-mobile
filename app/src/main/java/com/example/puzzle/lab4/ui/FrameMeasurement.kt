package com.example.puzzle.lab4.ui

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.puzzle.lab4.model.FramePadding
import com.example.puzzle.lab4.model.FrameSettings
import com.example.puzzle.lab4.model.LabelItem
import com.example.puzzle.lab4.model.Lab4LayoutMetrics
import com.example.puzzle.lab4.model.PaddingSide
import com.example.puzzle.lab4.viewmodel.Lab4UiState
import kotlin.math.ceil

internal object FrameMeasurement {
    fun createMetrics(
        layoutEpoch: Long,
        labels: List<LabelItem>,
        settings: FrameSettings,
        selectedPaddingSide: PaddingSide,
        frameContentWidthPx: Int,
        availableHeight: Dp,
        headerHeightPx: Int,
        controlsHeightPx: Int,
        textMeasurer: TextMeasurer,
        textStyle: TextStyle,
        density: Density,
        layoutDirection: LayoutDirection
    ): Lab4LayoutMetrics {
        val maxFrameHeightDp = with(density) {
            (
                availableHeight -
                    (headerHeightPx + controlsHeightPx).toDp() -
                    CONTENT_SPACING_DP -
                    SCREEN_VERTICAL_PADDING_DP
                )
                .coerceIn(
                    Lab4UiState.MIN_FRAME_HEIGHT_DP.dp,
                    Lab4UiState.MAX_FRAME_HEIGHT_DP.dp
                )
                .value
                .toInt()
        }
        val currentRequiredHeight = requiredHeightDp(
            labels = labels,
            padding = settings.padding,
            frameContentWidthPx = frameContentWidthPx,
            textMeasurer = textMeasurer,
            textStyle = textStyle,
            density = density,
            layoutDirection = layoutDirection
        )
        val nextId = labels.size + 1
        val requiredNextHeight = requiredHeightDp(
            labels = labels + LabelItem(nextId, "Label $nextId"),
            padding = settings.padding,
            frameContentWidthPx = frameContentWidthPx,
            textMeasurer = textMeasurer,
            textStyle = textStyle,
            density = density,
            layoutDirection = layoutDirection
        )
        val currentPaddingValue = settings.padding.value(selectedPaddingSide)
        val increasedPadding = settings.padding.withValue(
            selectedPaddingSide,
            (currentPaddingValue + PADDING_STEP_DP).coerceAtMost(Lab4UiState.MAX_PADDING_DP)
        )
        val decreasedPadding = settings.padding.withValue(
            selectedPaddingSide,
            (currentPaddingValue - PADDING_STEP_DP).coerceAtLeast(0)
        )
        val requiredAfterIncrease = requiredHeightDp(
            labels = labels,
            padding = increasedPadding,
            frameContentWidthPx = frameContentWidthPx,
            textMeasurer = textMeasurer,
            textStyle = textStyle,
            density = density,
            layoutDirection = layoutDirection
        )
        val requiredAfterDecrease = requiredHeightDp(
            labels = labels,
            padding = decreasedPadding,
            frameContentWidthPx = frameContentWidthPx,
            textMeasurer = textMeasurer,
            textStyle = textStyle,
            density = density,
            layoutDirection = layoutDirection
        )

        return Lab4LayoutMetrics(
            layoutEpoch = layoutEpoch,
            labelCount = labels.size,
            padding = settings.padding,
            selectedPaddingSide = selectedPaddingSide,
            frameContentWidthPx = frameContentWidthPx,
            maxFrameHeightDp = maxFrameHeightDp,
            requiredCurrentHeightDp = currentRequiredHeight,
            requiredNextHeightDp = requiredNextHeight,
            requiredAfterPaddingIncreaseDp = requiredAfterIncrease,
            requiredAfterPaddingDecreaseDp = requiredAfterDecrease
        )
    }

    private fun requiredHeightDp(
        labels: List<LabelItem>,
        padding: FramePadding,
        frameContentWidthPx: Int,
        textMeasurer: TextMeasurer,
        textStyle: TextStyle,
        density: Density,
        layoutDirection: LayoutDirection
    ): Int {
        if (labels.isEmpty()) return Lab4UiState.MIN_FRAME_HEIGHT_DP

        val labelWidthPx = with(density) {
            (
                frameContentWidthPx -
                    padding.leftDp.dp.roundToPx() -
                    padding.rightDp.dp.roundToPx()
                ).coerceAtLeast(0)
        }
        val labelsHeightPx = labels.sumOf { label ->
            textMeasurer.measure(
                text = label.text,
                style = textStyle,
                overflow = TextOverflow.Clip,
                softWrap = true,
                maxLines = Int.MAX_VALUE,
                constraints = Constraints(maxWidth = labelWidthPx),
                layoutDirection = layoutDirection
            ).size.height
        }
        val requiredHeightPx = labelsHeightPx +
            with(density) { CONTENT_LABEL_SPACING_DP.roundToPx() } * (labels.size - 1) +
            with(density) { padding.topDp.dp.roundToPx() } +
            with(density) { padding.bottomDp.dp.roundToPx() }

        return with(density) {
            ceil(requiredHeightPx.toDp().value)
                .toInt()
                .coerceAtLeast(Lab4UiState.MIN_FRAME_HEIGHT_DP)
        }
    }

    private val CONTENT_LABEL_SPACING_DP = 6.dp
    private val CONTENT_SPACING_DP = 20.dp
    private val SCREEN_VERTICAL_PADDING_DP = 32.dp
    private const val PADDING_STEP_DP = 4
}
