package com.example.battleship.viewmodel

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.battleship.data.preferences.battleshipDataStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val theme: String = "SYSTEM",
    val language: String = "RU",
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val animations: Boolean = true,
    val lightHour: Int = 8,
    val darkHour: Int = 20,
    val difficulty: String = "NORMAL",
    val placementMode: String = "MANUAL"
)

class SettingsViewModel(private val context: Context) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> = context.battleshipDataStore.data.map { p ->
        SettingsUiState(
            theme = p[stringPreferencesKey("theme")] ?: "SYSTEM",
            language = p[stringPreferencesKey("language")] ?: "RU",
            sound = p[booleanPreferencesKey("sound")] ?: true,
            vibration = p[booleanPreferencesKey("vibration")] ?: true,
            animations = p[booleanPreferencesKey("animations")] ?: true,
            lightHour = p[intPreferencesKey("lightHour")] ?: 8,
            darkHour = p[intPreferencesKey("darkHour")] ?: 20,
            difficulty = p[stringPreferencesKey("difficulty")] ?: "NORMAL",
            placementMode = p[stringPreferencesKey("placementMode")] ?: "MANUAL"
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState())

    fun setTheme(value: String) = setString("theme", value)
    fun setLanguage(value: String) = setString("language", value)
    fun setSound(value: Boolean) = setBoolean("sound", value)
    fun setVibration(value: Boolean) = setBoolean("vibration", value)
    fun setAnimations(value: Boolean) = setBoolean("animations", value)
    fun setDifficulty(value: String) = setString("difficulty", value)
    fun setPlacement(value: String) = setString("placementMode", value)
    fun setLightHour(value: Int) = setInt("lightHour", value)
    fun setDarkHour(value: Int) = setInt("darkHour", value)
    private fun setString(key: String, value: String) = viewModelScope.launch {
        context.battleshipDataStore.edit { it[stringPreferencesKey(key)] = value }
    }
    private fun setBoolean(key: String, value: Boolean) = viewModelScope.launch {
        context.battleshipDataStore.edit { it[booleanPreferencesKey(key)] = value }
    }
    private fun setInt(key: String, value: Int) = viewModelScope.launch {
        context.battleshipDataStore.edit { it[intPreferencesKey(key)] = value }
    }
}
