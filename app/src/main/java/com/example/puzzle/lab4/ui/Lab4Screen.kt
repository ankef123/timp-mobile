package com.example.puzzle.lab4.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.puzzle.lab4.model.FrameSettings
import com.example.puzzle.lab4.model.PaddingSide
import com.example.puzzle.lab4.viewmodel.Lab4ViewModel
import kotlin.math.roundToInt

private data class MeasurementEnvironment(
    val widthPx: Int,
    val heightDp: Float,
    val headerSize: IntSize,
    val controlsSize: IntSize,
    val density: Float,
    val fontScale: Float,
    val textStyle: TextStyle,
    val layoutDirection: LayoutDirection
)

@Composable
fun Lab4Screen(
    lab4ViewModel: Lab4ViewModel = viewModel()
) {
    val uiState by lab4ViewModel.uiState.collectAsStateWithLifecycle()
    var pickerExpanded by remember { mutableStateOf(false) }
    var headerSize by remember { mutableStateOf(IntSize.Zero) }
    var controlsSize by remember { mutableStateOf(IntSize.Zero) }
    var lastMeasurementEnvironment by remember {
        mutableStateOf<MeasurementEnvironment?>(null)
    }

    BoxWithConstraints(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .fillMaxSize()
            .onSizeChanged { lab4ViewModel.invalidateLayoutMetrics() }
    ) {
        val density = LocalDensity.current
        val textMeasurer = rememberTextMeasurer()
        val textStyle = LocalTextStyle.current
        val layoutDirection = LocalLayoutDirection.current
        val screenPadding = 32.dp
        val frameContentWidth = (maxWidth - screenPadding).coerceAtLeast(0.dp)
        val frameContentWidthPx = with(density) { frameContentWidth.roundToPx() }
        val expectedContentWidthPx = frameContentWidthPx
        val measurementsReady =
            headerSize.width == expectedContentWidthPx &&
                controlsSize.width == expectedContentWidthPx &&
                headerSize.height > 0 &&
                controlsSize.height > 0
        val measurementEnvironment = MeasurementEnvironment(
            widthPx = frameContentWidthPx,
            heightDp = maxHeight.value,
            headerSize = headerSize,
            controlsSize = controlsSize,
            density = density.density,
            fontScale = density.fontScale,
            textStyle = textStyle,
            layoutDirection = layoutDirection
        )

        SideEffect {
            if (lastMeasurementEnvironment != measurementEnvironment) {
                lastMeasurementEnvironment = measurementEnvironment
                lab4ViewModel.invalidateLayoutMetrics()
            }
        }

        val layoutMetrics = remember(
            uiState.layoutEpoch,
            uiState.labels,
            uiState.settings.padding,
            uiState.selectedPaddingSide,
            frameContentWidthPx,
            maxHeight,
            headerSize,
            controlsSize,
            textMeasurer,
            textStyle,
            density,
            layoutDirection
        ) {
            if (!measurementsReady) {
                null
            } else {
                FrameMeasurement.createMetrics(
                    layoutEpoch = uiState.layoutEpoch,
                    labels = uiState.labels,
                    settings = uiState.settings,
                    selectedPaddingSide = uiState.selectedPaddingSide,
                    frameContentWidthPx = frameContentWidthPx,
                    availableHeight = maxHeight,
                    headerHeightPx = headerSize.height,
                    controlsHeightPx = controlsSize.height,
                    textMeasurer = textMeasurer,
                    textStyle = textStyle,
                    density = density,
                    layoutDirection = layoutDirection
                )
            }
        }

        LaunchedEffect(layoutMetrics) {
            layoutMetrics?.let(lab4ViewModel::updateLayoutMetrics)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Лабораторная работа №4",
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        if (headerSize != size) {
                            headerSize = size
                            lab4ViewModel.invalidateLayoutMetrics()
                        }
                    }

            )
            FrameContainer(
                labels = uiState.labels,
                settings = uiState.settings,
                frameHeightDp = uiState.displayedFrameHeightDp,
                contentScrollable = uiState.isContentOverflowing
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        if (controlsSize != size) {
                            controlsSize = size
                            lab4ViewModel.invalidateLayoutMetrics()
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = lab4ViewModel::addLabel,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = uiState.canAddLabel
                ) {
                    Text("Добавить Label")
                }

                val selectedPadding = uiState.settings.padding.value(uiState.selectedPaddingSide)
                Text("Padding: $selectedPadding dp, ${uiState.selectedPaddingSide.label}")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoxWithConstraints {
                        OutlinedButton(onClick = { pickerExpanded = true }) {
                            Text(uiState.selectedPaddingSide.label)
                        }
                        DropdownMenu(
                            expanded = pickerExpanded,
                            onDismissRequest = { pickerExpanded = false }
                        ) {
                            PaddingSide.entries.forEach { side ->
                                DropdownMenuItem(
                                    text = { Text(side.label) },
                                    onClick = {
                                        lab4ViewModel.selectPaddingSide(side)
                                        pickerExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = lab4ViewModel::decreasePadding,
                        enabled = uiState.canDecreasePadding
                    ) {
                        Text("−")
                    }
                    OutlinedButton(
                        onClick = lab4ViewModel::increasePadding,
                        enabled = uiState.canIncreasePadding
                    ) {
                        Text("+")
                    }
                }

                Text(
                    "Frame height: ${uiState.displayedFrameHeightDp} dp " +
                        "(max ${uiState.maxFrameHeightDp} dp)"
                )
                Slider(
                    value = uiState.displayedFrameHeightDp.toFloat(),
                    onValueChange = { lab4ViewModel.changeFrameHeight(it.roundToInt()) },
                    valueRange = uiState.minimumFrameHeightDp.toFloat()..
                        uiState.maxFrameHeightDp.toFloat(),
                    enabled = uiState.sliderEnabled,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("HasShadow")
                    Switch(
                        checked = uiState.settings.hasShadow,
                        onCheckedChange = lab4ViewModel::setShadowEnabled
                    )
                }

                Text("CornerRadius")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FrameSettings.CORNER_RADIUS_OPTIONS.forEach { radius ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = uiState.settings.cornerRadiusDp == radius,
                                onClick = { lab4ViewModel.setCornerRadius(radius) }
                            )
                            Text(radius.toString())
                        }
                    }
                }
            }
        }
    }
}

