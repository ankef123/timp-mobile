package com.example.puzzle.lab4.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.puzzle.lab4.model.FramePadding
import com.example.puzzle.lab4.model.FrameSettings
import com.example.puzzle.lab4.model.LabelItem
import com.example.puzzle.lab4.model.Lab4LayoutMetrics
import com.example.puzzle.lab4.model.PaddingSide
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class Lab4ViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val _uiState = MutableStateFlow(restoreUiState())
    val uiState: StateFlow<Lab4UiState> = _uiState.asStateFlow()

    fun addLabel() {
        updateState { state ->
            val metrics = state.currentMetricsOrNull() ?: return@updateState state
            if (!state.canAddLabel) return@updateState state

            val nextHeight = metrics.requiredNextHeightDp
            val height = if (nextHeight > state.settings.heightDp) {
                nextHeight
            } else {
                state.settings.heightDp
            }
            val nextId = state.labels.size + 1
            state.copy(
                labels = state.labels + LabelItem(nextId, "Label $nextId"),
                settings = state.settings.copy(heightDp = height),
                layoutMetrics = null
            )
        }
    }

    fun selectPaddingSide(side: PaddingSide) {
        updateState { state ->
            if (state.selectedPaddingSide == side) {
                state
            } else {
                state.copy(selectedPaddingSide = side, layoutMetrics = null)
            }
        }
    }

    fun increasePadding() {
        updateState { state ->
            val metrics = state.currentMetricsOrNull() ?: return@updateState state
            if (!state.canIncreasePadding) return@updateState state

            val padding = state.settings.padding.withValue(
                side = state.selectedPaddingSide,
                valueDp = state.settings.padding.value(state.selectedPaddingSide) + PADDING_STEP_DP
            )
            state.copy(
                settings = state.settings.copy(
                    padding = padding,
                    heightDp = maxOf(
                        state.settings.heightDp,
                        metrics.requiredAfterPaddingIncreaseDp
                    )
                ),
                layoutMetrics = null
            )
        }
    }

    fun decreasePadding() {
        updateState { state ->
            if (state.currentMetricsOrNull() == null || !state.canDecreasePadding) {
                return@updateState state
            }

            val newPaddingValue =
                (state.settings.padding.value(state.selectedPaddingSide) - PADDING_STEP_DP)
                    .coerceAtLeast(0)
            val padding = state.settings.padding.withValue(
                side = state.selectedPaddingSide,
                valueDp = newPaddingValue
            )
            state.copy(
                settings = state.settings.copy(padding = padding),
                layoutMetrics = null
            )
        }
    }

    fun changeFrameHeight(heightDp: Int) {
        updateState { state ->
            if (!state.hasCurrentLayoutMetrics) return@updateState state
            state.copy(
                settings = state.settings.copy(
                    heightDp = heightDp.coerceIn(
                        state.minimumFrameHeightDp,
                        state.maxFrameHeightDp
                    )
                )
            )
        }
    }

    fun setShadowEnabled(enabled: Boolean) {
        updateState { state ->
            state.copy(settings = state.settings.copy(hasShadow = enabled))
        }
    }

    fun setCornerRadius(radiusDp: Int) {
        if (radiusDp !in FrameSettings.CORNER_RADIUS_OPTIONS) return
        updateState { state ->
            state.copy(settings = state.settings.copy(cornerRadiusDp = radiusDp))
        }
    }

    fun invalidateLayoutMetrics() {
        updateState { state ->
            state.copy(
                layoutEpoch = state.layoutEpoch + 1,
                layoutMetrics = null
            )
        }
    }

    fun updateLayoutMetrics(metrics: Lab4LayoutMetrics) {
        updateState { state ->
            if (!metrics.matches(state)) return@updateState state

            val maximum = metrics.maxFrameHeightDp.coerceIn(
                Lab4UiState.MIN_FRAME_HEIGHT_DP,
                Lab4UiState.MAX_FRAME_HEIGHT_DP
            )
            val minimum = metrics.requiredCurrentHeightDp
                .coerceAtLeast(Lab4UiState.MIN_FRAME_HEIGHT_DP)
                .coerceAtMost(maximum)
            val correctedHeight = state.settings.heightDp.coerceIn(minimum, maximum)
            state.copy(
                settings = state.settings.copy(heightDp = correctedHeight),
                layoutMetrics = metrics.copy(maxFrameHeightDp = maximum)
            )
        }
    }

    private fun updateState(transform: (Lab4UiState) -> Lab4UiState) {
        _uiState.update(transform)
        persistUiState(_uiState.value)
    }

    private fun restoreUiState(): Lab4UiState {
        val labelCount = (savedStateHandle[KEY_LABEL_COUNT] ?: 0)
            .coerceIn(0, Lab4UiState.MAX_LABEL_COUNT)
        val padding = FramePadding(
            leftDp = savedStateHandle.get<Int>(KEY_LEFT_PADDING)
                .coerceInPaddingOrDefault(),
            topDp = savedStateHandle.get<Int>(KEY_TOP_PADDING)
                .coerceInPaddingOrDefault(),
            rightDp = savedStateHandle.get<Int>(KEY_RIGHT_PADDING)
                .coerceInPaddingOrDefault(),
            bottomDp = savedStateHandle.get<Int>(KEY_BOTTOM_PADDING)
                .coerceInPaddingOrDefault()
        )
        val selectedSide = savedStateHandle.get<String>(KEY_SELECTED_SIDE)
            ?.let { label -> PaddingSide.entries.firstOrNull { it.label == label } }
            ?: PaddingSide.LEFT
        val cornerRadius = savedStateHandle.get<Int>(KEY_CORNER_RADIUS)
            ?.takeIf { it in FrameSettings.CORNER_RADIUS_OPTIONS }
            ?: 0

        return Lab4UiState(
            labels = (1..labelCount).map { id -> LabelItem(id, "Label $id") },
            selectedPaddingSide = selectedSide,
            settings = FrameSettings(
                heightDp = (savedStateHandle[KEY_FRAME_HEIGHT] ?: 64)
                    .coerceAtLeast(Lab4UiState.MIN_FRAME_HEIGHT_DP),
                padding = padding,
                hasShadow = savedStateHandle[KEY_HAS_SHADOW] ?: false,
                cornerRadiusDp = cornerRadius
            )
        )
    }

    private fun persistUiState(state: Lab4UiState) {
        savedStateHandle[KEY_LABEL_COUNT] = state.labels.size
        savedStateHandle[KEY_SELECTED_SIDE] = state.selectedPaddingSide.label
        savedStateHandle[KEY_FRAME_HEIGHT] = state.settings.heightDp
        savedStateHandle[KEY_LEFT_PADDING] = state.settings.padding.leftDp
        savedStateHandle[KEY_TOP_PADDING] = state.settings.padding.topDp
        savedStateHandle[KEY_RIGHT_PADDING] = state.settings.padding.rightDp
        savedStateHandle[KEY_BOTTOM_PADDING] = state.settings.padding.bottomDp
        savedStateHandle[KEY_HAS_SHADOW] = state.settings.hasShadow
        savedStateHandle[KEY_CORNER_RADIUS] = state.settings.cornerRadiusDp
    }

    private fun Int?.coerceInPaddingOrDefault(): Int =
        this?.coerceIn(0, Lab4UiState.MAX_PADDING_DP) ?: 0

    private fun Lab4LayoutMetrics.matches(state: Lab4UiState): Boolean =
        layoutEpoch == state.layoutEpoch &&
            labelCount == state.labels.size &&
            padding == state.settings.padding &&
            selectedPaddingSide == state.selectedPaddingSide &&
            frameContentWidthPx > 0

    private companion object {
        const val PADDING_STEP_DP = 4
        const val KEY_LABEL_COUNT = "lab4.labelCount"
        const val KEY_SELECTED_SIDE = "lab4.selectedSide"
        const val KEY_FRAME_HEIGHT = "lab4.frameHeight"
        const val KEY_LEFT_PADDING = "lab4.padding.left"
        const val KEY_TOP_PADDING = "lab4.padding.top"
        const val KEY_RIGHT_PADDING = "lab4.padding.right"
        const val KEY_BOTTOM_PADDING = "lab4.padding.bottom"
        const val KEY_HAS_SHADOW = "lab4.hasShadow"
        const val KEY_CORNER_RADIUS = "lab4.cornerRadius"
    }
}
