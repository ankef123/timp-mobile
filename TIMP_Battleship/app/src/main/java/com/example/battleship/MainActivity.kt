package com.example.battleship

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.battleship.data.preferences.battleshipDataStore
import com.example.battleship.di.AppContainer
import com.example.battleship.model.ThemeMode
import com.example.battleship.navigation.AppNavigation
import com.example.battleship.services.theme.ThemeService
import com.example.battleship.ui.theme.BattleshipTheme
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.util.concurrent.atomic.AtomicLong

class MainActivity : AppCompatActivity() {
    private lateinit var container: AppContainer
    private val clockChanges = AtomicLong(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = AppContainer(applicationContext)
        setContent {
            val prefs = applicationContext.battleshipDataStore.data.collectAsStateWithLifecycle(initialValue = null)
            val p = prefs.value
            val theme = p?.get(androidx.datastore.preferences.core.stringPreferencesKey("theme")) ?: "SYSTEM"
            val language = p?.get(androidx.datastore.preferences.core.stringPreferencesKey("language")) ?: "RU"
            val lightMinutes = p?.get(androidx.datastore.preferences.core.intPreferencesKey("lightMinutes"))
                ?: ((p?.get(androidx.datastore.preferences.core.intPreferencesKey("lightHour")) ?: 8) * 60)
            val darkMinutes = p?.get(androidx.datastore.preferences.core.intPreferencesKey("darkMinutes"))
                ?: ((p?.get(androidx.datastore.preferences.core.intPreferencesKey("darkHour")) ?: 20) * 60)
            val mode = when (theme) {
                "LIGHT" -> ThemeMode.LIGHT
                "DARK" -> ThemeMode.DARK
                "SCHEDULED" -> ThemeMode.SCHEDULED
                else -> ThemeMode.SYSTEM
            }
            val systemDark = isSystemInDarkTheme()
            var clockRevision by remember { mutableLongStateOf(clockChanges.get()) }
            val lifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(lifecycleOwner) {
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        clockChanges.incrementAndGet()
                        clockRevision = clockChanges.get()
                    }
                }
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                    addAction(Intent.ACTION_TIME_TICK)
                }
                ContextCompat.registerReceiver(this@MainActivity, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        clockChanges.incrementAndGet()
                        clockRevision = clockChanges.get()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    unregisterReceiver(receiver)
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(mode, lightMinutes, darkMinutes) {
                if (mode == ThemeMode.SCHEDULED) {
                    while (true) {
                        val now = LocalTime.now()
                        val untilNextMinute = ((60 - now.second) * 1_000L - now.nano / 1_000_000L).coerceAtLeast(100L)
                        delay(untilNextMinute)
                        clockRevision = clockChanges.incrementAndGet()
                    }
                }
            }
            LaunchedEffect(p != null, language) {
                if (p != null) {
                    val expected = if (language == "EN") "en" else "ru"
                    if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != expected) {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(expected))
                    }
                }
            }

            val active = ThemeService.activeMode(mode, systemDark, lightMinutes, darkMinutes, LocalTime.now())
            val dark = active == ThemeMode.DARK
            BattleshipTheme(darkTheme = dark) {
                val systemBarColor = androidx.compose.material3.MaterialTheme.colorScheme.background.toArgb()
                SideEffect {
                    window.statusBarColor = systemBarColor
                    window.navigationBarColor = systemBarColor
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
                val navController = rememberNavController()
                AppNavigation(
                    navController = navController,
                    repository = container.repository,
                    placementService = container.placementService,
                    gameEngine = container.gameEngine,
                    sessionStatistics = container.sessionStatistics
                )
            }
            clockRevision
        }
    }
}
