package com.example.battleship.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

val Context.battleshipDataStore by preferencesDataStore("battleship_preferences")

class AppPreferences(private val context: Context) {
    val data = context.battleshipDataStore.data
    val theme = data.map { it[stringPreferencesKey("theme")] ?: "SYSTEM" }
    val language = data.map { it[stringPreferencesKey("language")] ?: "RU" }
    val sound = data.map { it[booleanPreferencesKey("sound")] ?: true }
    val vibration = data.map { it[booleanPreferencesKey("vibration")] ?: true }
    val animations = data.map { it[booleanPreferencesKey("animations")] ?: true }
    val lightHour = data.map { it[intPreferencesKey("lightHour")] ?: 8 }
    val darkHour = data.map { it[intPreferencesKey("darkHour")] ?: 20 }
}
