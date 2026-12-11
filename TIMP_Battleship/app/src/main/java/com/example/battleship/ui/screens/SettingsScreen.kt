package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.battleship.R
import com.example.battleship.viewmodel.SettingsViewModel
import com.example.battleship.ui.components.AppBottomBar
import com.example.battleship.ui.LocaleFormatting

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onStatistics: () -> Unit
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    var editingLightTime by remember { mutableStateOf(false) }
    var editingDarkTime by remember { mutableStateOf(false) }
    var scheduleError by remember { mutableStateOf(false) }
    val locale = LocaleFormatting.applicationLocale(LocalContext.current)
    Scaffold(bottomBar = { AppBottomBar("settings", onHome, onStatistics, onSettings = {}) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.settings_appearance))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "LIGHT" to R.string.settings_light,
                    "DARK" to R.string.settings_dark,
                    "SYSTEM" to R.string.settings_system,
                    "SCHEDULED" to R.string.settings_scheduled
                ).forEach {
                    FilterChip(selected = ui.theme == it.first, onClick = { viewModel.setTheme(it.first) }, label = { Text(stringResource(it.second)) })
                }
            }
            Text(stringResource(R.string.settings_schedule))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { scheduleError = false; editingLightTime = true }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_light_time, "%02d:%02d".format(locale, ui.lightMinutes / 60, ui.lightMinutes % 60)))
                }
                OutlinedButton(onClick = { scheduleError = false; editingDarkTime = true }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_dark_time, "%02d:%02d".format(locale, ui.darkMinutes / 60, ui.darkMinutes % 60)))
                }
            }
            if (editingLightTime || editingDarkTime) {
                val selectedMinutes = if (editingLightTime) ui.lightMinutes else ui.darkMinutes
                val timeState = androidx.compose.material3.rememberTimePickerState(
                    initialHour = selectedMinutes / 60,
                    initialMinute = selectedMinutes % 60,
                    is24Hour = true
                )
                AlertDialog(
                    onDismissRequest = { editingLightTime = false; editingDarkTime = false },
                    title = {
                        Text(stringResource(if (editingLightTime) R.string.settings_pick_light_time else R.string.settings_pick_dark_time))
                    },
                    text = {
                        Column {
                            TimePicker(state = timeState)
                            if (scheduleError) {
                                Text(
                                    stringResource(R.string.settings_equal_times_error),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val minutes = timeState.hour * 60 + timeState.minute
                            val otherTime = if (editingLightTime) ui.darkMinutes else ui.lightMinutes
                            if (minutes == otherTime) {
                                scheduleError = true
                            } else {
                                if (editingLightTime) viewModel.setLightMinutes(minutes)
                                else viewModel.setDarkMinutes(minutes)
                                editingLightTime = false
                                editingDarkTime = false
                            }
                        }) { Text(stringResource(R.string.settings_save)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { editingLightTime = false; editingDarkTime = false }) { Text(stringResource(R.string.settings_cancel)) }
                    }
                )
            }
            Text(stringResource(R.string.settings_language))
            Row {
                FilterChip(selected = ui.language == "RU", onClick = { viewModel.setLanguage("RU") }, label = { Text(stringResource(R.string.settings_russian)) })
                Spacer(Modifier.width(8.dp))
                FilterChip(selected = ui.language == "EN", onClick = { viewModel.setLanguage("EN") }, label = { Text("English") })
            }
            Text(stringResource(R.string.settings_effects))
            Row { Switch(checked = ui.sound, onCheckedChange = viewModel::setSound); Text(stringResource(R.string.settings_sound)) }
            Row { Switch(checked = ui.vibration, onCheckedChange = viewModel::setVibration); Text(stringResource(R.string.settings_vibration)) }
            Row { Switch(checked = ui.animations, onCheckedChange = viewModel::setAnimations); Text(stringResource(R.string.settings_animations)) }
            Text(stringResource(R.string.settings_gameplay))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "EASY" to R.string.settings_easy,
                    "NORMAL" to R.string.settings_normal,
                    "HARD" to R.string.settings_hard
                ).forEach {
                    FilterChip(selected = ui.difficulty == it.first, onClick = { viewModel.setDifficulty(it.first) }, label = { Text(stringResource(it.second)) })
                }
            }
            Text(stringResource(R.string.settings_placement))
            Row {
                FilterChip(
                    selected = ui.placementMode == "MANUAL",
                    onClick = { viewModel.setPlacement("MANUAL") },
                    label = { Text(stringResource(R.string.settings_manual)) }
                )
                Spacer(Modifier.width(8.dp))
                FilterChip(
                    selected = ui.placementMode == "RANDOM",
                    onClick = { viewModel.setPlacement("RANDOM") },
                    label = { Text(stringResource(R.string.settings_random)) }
                )
            }
            TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
        }
    }
}
