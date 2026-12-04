package com.example.puzzle.lab5.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.puzzle.lab5.viewmodel.Lab5ViewModel
import com.example.puzzle.lab5.viewmodel.Lab5ViewModelFactory

@Composable
fun Lab5Screen() {
    val factory = remember { Lab5ViewModelFactory() }
    val lab5ViewModel: Lab5ViewModel = viewModel(factory = factory)
    val uiState by lab5ViewModel.uiState.collectAsStateWithLifecycle()
    var pickerExpanded by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .fillMaxSize()
    ) {
        val isLandscapeLayout = maxWidth > maxHeight
        val timeFontSize = if (isLandscapeLayout) 32.sp else 40.sp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Лабораторная работа №5",
                style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
            )

            if (isLandscapeLayout) {
                TimeZonePicker(
                    selectedZoneId = uiState.selectedZoneId,
                    zones = uiState.timeZones.map { it.id to it.displayName },
                    expanded = pickerExpanded,
                    onExpandedChange = { pickerExpanded = it },
                    onZoneSelected = lab5ViewModel::selectTimeZone
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TimeDisplayCard(
                        title = "Местное время устройства",
                        timeDisplay = uiState.deviceTime,
                        modifier = Modifier.weight(1f),
                        timeFontSize = timeFontSize
                    )
                    TimeDisplayCard(
                        title = "Время в выбранной зоне",
                        timeDisplay = uiState.selectedTime,
                        modifier = Modifier.weight(1f),
                        timeFontSize = timeFontSize
                    )
                }
            } else {
                TimeDisplayCard(
                    title = "Местное время устройства",
                    timeDisplay = uiState.deviceTime,
                    timeFontSize = timeFontSize
                )
                TimeZonePicker(
                    selectedZoneId = uiState.selectedZoneId,
                    zones = uiState.timeZones.map { it.id to it.displayName },
                    expanded = pickerExpanded,
                    onExpandedChange = { pickerExpanded = it },
                    onZoneSelected = lab5ViewModel::selectTimeZone
                )
                TimeDisplayCard(
                    title = "Время в выбранной зоне",
                    timeDisplay = uiState.selectedTime,
                    timeFontSize = timeFontSize
                )
            }
        }
    }
}

@Composable
private fun TimeZonePicker(
    selectedZoneId: String,
    zones: List<Pair<String, String>>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onZoneSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Выберите часовой пояс",
            style = androidx.compose.material3.MaterialTheme.typography.titleMedium
        )
        BoxWithConstraints {
            OutlinedButton(
                onClick = { onExpandedChange(true) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "$selectedZoneId  ▼",
                    maxLines = 1
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { onExpandedChange(false) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
            ) {
                zones.forEach { (id, displayName) ->
                    DropdownMenuItem(
                        text = { Text(displayName) },
                        onClick = {
                            onZoneSelected(id)
                            onExpandedChange(false)
                        }
                    )
                }
            }
        }
    }
}
