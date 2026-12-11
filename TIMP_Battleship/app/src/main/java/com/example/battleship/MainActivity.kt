package com.example.battleship

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.core.os.LocaleListCompat
import androidx.navigation.compose.rememberNavController
import com.example.battleship.data.preferences.battleshipDataStore
import com.example.battleship.di.AppContainer
import com.example.battleship.model.ThemeMode
import com.example.battleship.navigation.AppNavigation
import com.example.battleship.services.theme.ThemeService
import com.example.battleship.ui.theme.BattleshipTheme
import kotlinx.coroutines.flow.map
import java.time.LocalTime

class MainActivity : AppCompatActivity() {
    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = AppContainer(applicationContext)
        setContent {
            val prefs = applicationContext.battleshipDataStore.data.collectAsState(initial = null)
            val p = prefs.value
            val theme = p?.get(androidx.datastore.preferences.core.stringPreferencesKey("theme")) ?: "SYSTEM"
            val language = p?.get(androidx.datastore.preferences.core.stringPreferencesKey("language")) ?: "RU"
            val lightHour = p?.get(androidx.datastore.preferences.core.intPreferencesKey("lightHour")) ?: 8
            val darkHour = p?.get(androidx.datastore.preferences.core.intPreferencesKey("darkHour")) ?: 20
            val mode = when (theme) {
                "LIGHT" -> ThemeMode.LIGHT
                "DARK" -> ThemeMode.DARK
                "SCHEDULED" -> ThemeMode.SCHEDULED
                else -> ThemeMode.SYSTEM
            }
            val systemDark = isSystemInDarkTheme()
            val active = ThemeService.activeMode(mode, systemDark, lightHour, darkHour, LocalTime.now())
            AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(if (language == "EN") "en" else "ru")
            )
            BattleshipTheme(darkTheme = active == ThemeMode.DARK) {
                AppNavigation(
                    navController = rememberNavController(),
                    repository = container.repository,
                    placementService = container.placementService,
                    gameEngine = container.gameEngine
                )
            }
        }
    }
}
