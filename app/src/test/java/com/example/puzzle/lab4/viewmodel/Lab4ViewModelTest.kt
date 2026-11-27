package com.example.puzzle.lab4.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.puzzle.lab4.model.FramePadding
import com.example.puzzle.lab4.model.Lab4LayoutMetrics
import com.example.puzzle.lab4.model.PaddingSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Lab4ViewModelTest {
    @Test
    fun initialStateUsesDefaultsAndWaitsForMeasurements() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        val state = viewModel.uiState.value

        assertTrue(state.labels.isEmpty())
        assertEquals(64, state.settings.heightDp)
        assertEquals(FramePadding(), state.settings.padding)
        assertFalse(state.settings.hasShadow)
        assertEquals(0, state.settings.cornerRadiusDp)
        assertFalse(state.canAddLabel)
    }

    @Test
    fun addLabelKeepsFrameHeightWhenLabelFits() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        viewModel.updateLayoutMetrics(metricsFor(viewModel, nextHeight = 60))

        viewModel.addLabel()

        assertEquals(1, viewModel.uiState.value.labels.size)
        assertEquals(64, viewModel.uiState.value.settings.heightDp)
    }

    @Test
    fun addLabelExpandsFrameWhenRequired() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        viewModel.updateLayoutMetrics(metricsFor(viewModel, nextHeight = 85))

        viewModel.addLabel()

        assertEquals(1, viewModel.uiState.value.labels.size)
        assertEquals(85, viewModel.uiState.value.settings.heightDp)
        assertNull(viewModel.uiState.value.layoutMetrics)
    }

    @Test
    fun repeatedAddBeforeRemeasurementDoesNotDuplicateLabel() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        viewModel.updateLayoutMetrics(metricsFor(viewModel, nextHeight = 85))

        viewModel.addLabel()
        viewModel.addLabel()

        assertEquals(1, viewModel.uiState.value.labels.size)
    }

    @Test
    fun addLabelIsRejectedWhenNextLabelExceedsMaximum() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        viewModel.updateLayoutMetrics(metricsFor(viewModel, nextHeight = 241))

        assertFalse(viewModel.uiState.value.canAddLabel)
        viewModel.addLabel()

        assertTrue(viewModel.uiState.value.labels.isEmpty())
        assertEquals(64, viewModel.uiState.value.settings.heightDp)
    }

    @Test
    fun labelLimitDisablesAddition() {
        val viewModel = Lab4ViewModel(SavedStateHandle(mapOf(LABEL_COUNT_KEY to 20)))
        viewModel.updateLayoutMetrics(metricsFor(viewModel, nextHeight = 64))

        assertFalse(viewModel.uiState.value.canAddLabel)
        viewModel.addLabel()

        assertEquals(20, viewModel.uiState.value.labels.size)
    }

    @Test
    fun sliderCannotReduceHeightBelowCurrentContent() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        viewModel.updateLayoutMetrics(
            metricsFor(viewModel, currentHeight = 100, nextHeight = 120)
        )

        viewModel.changeFrameHeight(64)

        assertEquals(100, viewModel.uiState.value.settings.heightDp)
        assertEquals(100, viewModel.uiState.value.minimumFrameHeightDp)
    }

    @Test
    fun paddingIncreaseUsesMeasuredHeightAndPreservesOtherSides() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        viewModel.updateLayoutMetrics(
            metricsFor(viewModel, paddingIncreaseHeight = 90)
        )

        viewModel.increasePadding()

        assertEquals(FramePadding(leftDp = 4), viewModel.uiState.value.settings.padding)
        assertEquals(90, viewModel.uiState.value.settings.heightDp)
        assertNull(viewModel.uiState.value.layoutMetrics)
    }

    @Test
    fun paddingIncreaseIsRejectedWhenItWouldExceedMaximum() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        viewModel.updateLayoutMetrics(
            metricsFor(viewModel, paddingIncreaseHeight = 241)
        )

        assertFalse(viewModel.uiState.value.canIncreasePadding)
        viewModel.increasePadding()

        assertEquals(FramePadding(), viewModel.uiState.value.settings.padding)
    }

    @Test
    fun decreasingPaddingCanAllowAdditionAgainAfterRemeasurement() {
        val viewModel = Lab4ViewModel(
            SavedStateHandle(mapOf(LEFT_PADDING_KEY to 4))
        )
        viewModel.updateLayoutMetrics(
            metricsFor(
                viewModel,
                nextHeight = 241,
                paddingDecreaseHeight = 64
            )
        )
        assertFalse(viewModel.uiState.value.canAddLabel)

        viewModel.decreasePadding()

        assertEquals(0, viewModel.uiState.value.settings.padding.leftDp)
        viewModel.updateLayoutMetrics(metricsFor(viewModel, nextHeight = 85))

        assertTrue(viewModel.uiState.value.canAddLabel)
    }

    @Test
    fun shadowChangeOnlyChangesShadowSetting() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        viewModel.updateLayoutMetrics(metricsFor(viewModel))
        val before = viewModel.uiState.value

        viewModel.setShadowEnabled(true)
        val after = viewModel.uiState.value

        assertTrue(after.settings.hasShadow)
        assertEquals(before.labels, after.labels)
        assertEquals(before.settings.copy(hasShadow = true), after.settings)
        assertTrue(after.hasCurrentLayoutMetrics)
    }

    @Test
    fun cornerRadiusChangeDoesNotChangeLabels() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        viewModel.updateLayoutMetrics(metricsFor(viewModel))

        viewModel.setCornerRadius(30)

        assertEquals(30, viewModel.uiState.value.settings.cornerRadiusDp)
        assertTrue(viewModel.uiState.value.labels.isEmpty())
    }

    @Test
    fun staleMetricsCannotEnableLabelAddition() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        val staleMetrics = metricsFor(viewModel, nextHeight = 85)
        viewModel.invalidateLayoutMetrics()

        viewModel.updateLayoutMetrics(staleMetrics)
        viewModel.addLabel()

        assertNull(viewModel.uiState.value.layoutMetrics)
        assertTrue(viewModel.uiState.value.labels.isEmpty())
        assertFalse(viewModel.uiState.value.canAddLabel)
    }

    @Test
    fun smallerAvailableHeightClampsFrameAndKeepsExistingLabels() {
        val viewModel = Lab4ViewModel(SavedStateHandle())
        viewModel.updateLayoutMetrics(metricsFor(viewModel, nextHeight = 85))
        viewModel.addLabel()
        viewModel.updateLayoutMetrics(
            metricsFor(
                viewModel,
                maxHeight = 80,
                currentHeight = 85,
                nextHeight = 100
            )
        )

        val state = viewModel.uiState.value
        assertEquals(1, state.labels.size)
        assertEquals(80, state.settings.heightDp)
        assertTrue(state.isContentOverflowing)
    }

    @Test
    fun stateIsRestoredWithoutPersistingLayoutMeasurements() {
        val savedStateHandle = SavedStateHandle()
        val firstViewModel = Lab4ViewModel(savedStateHandle)
        firstViewModel.updateLayoutMetrics(metricsFor(firstViewModel, nextHeight = 85))
        firstViewModel.addLabel()
        firstViewModel.setShadowEnabled(true)
        firstViewModel.setCornerRadius(20)

        val restoredViewModel = Lab4ViewModel(savedStateHandle)
        val restored = restoredViewModel.uiState.value

        assertEquals(firstViewModel.uiState.value.labels, restored.labels)
        assertEquals(firstViewModel.uiState.value.settings, restored.settings)
        assertNull(restored.layoutMetrics)
        assertFalse(restored.canAddLabel)
    }

    private fun metricsFor(
        viewModel: Lab4ViewModel,
        maxHeight: Int = 240,
        currentHeight: Int = 64,
        nextHeight: Int = 64,
        paddingIncreaseHeight: Int = 64,
        paddingDecreaseHeight: Int = 64
    ) = Lab4LayoutMetrics(
        layoutEpoch = viewModel.uiState.value.layoutEpoch,
        labelCount = viewModel.uiState.value.labels.size,
        padding = viewModel.uiState.value.settings.padding,
        selectedPaddingSide = viewModel.uiState.value.selectedPaddingSide,
        frameContentWidthPx = 500,
        maxFrameHeightDp = maxHeight,
        requiredCurrentHeightDp = currentHeight,
        requiredNextHeightDp = nextHeight,
        requiredAfterPaddingIncreaseDp = paddingIncreaseHeight,
        requiredAfterPaddingDecreaseDp = paddingDecreaseHeight
    )

    private companion object {
        const val LABEL_COUNT_KEY = "lab4.labelCount"
        const val LEFT_PADDING_KEY = "lab4.padding.left"
    }
}
