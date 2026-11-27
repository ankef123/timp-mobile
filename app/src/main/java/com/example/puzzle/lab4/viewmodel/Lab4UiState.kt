package com.example.puzzle.lab4.viewmodel

import com.example.puzzle.lab4.model.FrameSettings
import com.example.puzzle.lab4.model.LabelItem
import com.example.puzzle.lab4.model.Lab4LayoutMetrics
import com.example.puzzle.lab4.model.PaddingSide

data class Lab4UiState(
    val labels: List<LabelItem> = emptyList(),
    val selectedPaddingSide: PaddingSide = PaddingSide.LEFT,
    val settings: FrameSettings = FrameSettings(),
    val layoutEpoch: Long = 0,
    val layoutMetrics: Lab4LayoutMetrics? = null
) {
    private val currentMetrics: Lab4LayoutMetrics?
        get() = layoutMetrics?.takeIf { metrics ->
            metrics.layoutEpoch == layoutEpoch &&
                metrics.labelCount == labels.size &&
                metrics.padding == settings.padding &&
                metrics.selectedPaddingSide == selectedPaddingSide
        }

    val hasCurrentLayoutMetrics: Boolean
        get() = currentMetrics != null

    val maxFrameHeightDp: Int
        get() = currentMetrics?.maxFrameHeightDp ?: MIN_FRAME_HEIGHT_DP

    val minimumFrameHeightDp: Int
        get() = currentMetrics
            ?.requiredCurrentHeightDp
            ?.coerceAtLeast(MIN_FRAME_HEIGHT_DP)
            ?.coerceAtMost(maxFrameHeightDp)
            ?: MIN_FRAME_HEIGHT_DP

    val displayedFrameHeightDp: Int
        get() = settings.heightDp.coerceIn(minimumFrameHeightDp, maxFrameHeightDp)

    val canAddLabel: Boolean
        get() = currentMetrics?.let { metrics ->
            labels.size < MAX_LABEL_COUNT &&
                metrics.requiredNextHeightDp <= metrics.maxFrameHeightDp
        } ?: false

    val canIncreasePadding: Boolean
        get() = currentMetrics?.let { metrics ->
            settings.padding.value(selectedPaddingSide) < MAX_PADDING_DP &&
                metrics.requiredAfterPaddingIncreaseDp <= metrics.maxFrameHeightDp
        } ?: false

    val canDecreasePadding: Boolean
        get() = currentMetrics?.let { metrics ->
            settings.padding.value(selectedPaddingSide) > 0 &&
                metrics.requiredAfterPaddingDecreaseDp <= metrics.maxFrameHeightDp
        } ?: false

    val isContentOverflowing: Boolean
        get() = currentMetrics?.let { metrics ->
            metrics.requiredCurrentHeightDp > metrics.maxFrameHeightDp
        } ?: true

    val sliderEnabled: Boolean
        get() = hasCurrentLayoutMetrics && maxFrameHeightDp > minimumFrameHeightDp

    internal fun currentMetricsOrNull(): Lab4LayoutMetrics? = currentMetrics

    companion object {
        const val MIN_FRAME_HEIGHT_DP = 64
        const val MAX_FRAME_HEIGHT_DP = 240
        const val MAX_PADDING_DP = 64
        const val MAX_LABEL_COUNT = 20
    }
}
