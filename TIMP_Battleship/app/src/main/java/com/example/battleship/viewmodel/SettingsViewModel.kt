package com.example.battleship.viewmodel

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.battleship.data.entity.GameSettingsEntity
import com.example.battleship.data.preferences.battleshipDataStore
import com.example.battleship.data.repository.GameRepository
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class SettingsUiState(
    val theme: String = "SYSTEM",
    val language: String = "RU",
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val animations: Boolean = true,
    val lightMinutes: Int = 8 * 60,
    val darkMinutes: Int = 20 * 60,
    val difficulty: String = "NORMAL",
    val placementMode: String = "MANUAL"
)

class SettingsViewModel(context: Context, private val repository: GameRepository) : ViewModel() {
    private val dataStore = context.applicationContext.battleshipDataStore
    private val settingsMutex = Mutex()
    val uiState: StateFlow<SettingsUiState> = combine(dataStore.data, repository.observeSettings()) { p, game ->
        SettingsUiState(
            theme = p[stringPreferencesKey("theme")] ?: "SYSTEM",
            language = p[stringPreferencesKey("language")] ?: "RU",
            sound = p[booleanPreferencesKey("sound")] ?: true,
            vibration = p[booleanPreferencesKey("vibration")] ?: true,
            animations = p[booleanPreferencesKey("animations")] ?: true,
            lightMinutes = p[intPreferencesKey("lightMinutes")]
                ?: ((p[intPreferencesKey("lightHour")] ?: 8) * 60),
            darkMinutes = p[intPreferencesKey("darkMinutes")]
                ?: ((p[intPreferencesKey("darkHour")] ?: 20) * 60),
            difficulty = game?.difficulty ?: "NORMAL",
            placementMode = game?.placementMode ?: "MANUAL"
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState())

    fun setTheme(value: String) = setString("theme", value)
    fun setLanguage(value: String) = setString("language", value)
    fun setSound(value: Boolean) = setBoolean("sound", value)
    fun setVibration(value: Boolean) = setBoolean("vibration", value)
    fun setAnimations(value: Boolean) = setBoolean("animations", value)
    fun setDifficulty(value: String) = updateGameSettings { it.copy(difficulty = value) }
    fun setPlacement(value: String) = updateGameSettings { it.copy(placementMode = value) }
    fun setLightMinutes(value: Int) = setInt("lightMinutes", value.coerceIn(0, 1439))
    fun setDarkMinutes(value: Int) = setInt("darkMinutes", value.coerceIn(0, 1439))
    private fun setString(key: String, value: String) = viewModelScope.launch {
        dataStore.edit { it[stringPreferencesKey(key)] = value }
    }
    private fun setBoolean(key: String, value: Boolean) = viewModelScope.launch {
        dataStore.edit { it[booleanPreferencesKey(key)] = value }
    }
    private fun setInt(key: String, value: Int) = viewModelScope.launch {
        dataStore.edit { it[intPreferencesKey(key)] = value }
    }
    private fun updateGameSettings(update: (GameSettingsEntity) -> GameSettingsEntity) = viewModelScope.launch {
        settingsMutex.withLock { repository.updateSettings(update(repository.settings())) }
    }
}
