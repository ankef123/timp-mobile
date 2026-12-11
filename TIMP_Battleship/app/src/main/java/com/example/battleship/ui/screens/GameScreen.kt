package com.example.battleship.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.example.battleship.data.preferences.battleshipDataStore
import com.example.battleship.R
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.battleship.ui.components.BattleBoard
import com.example.battleship.model.GamePhase.*
import com.example.battleship.viewmodel.GameMessage
import com.example.battleship.viewmodel.GameViewModel

@Composable
fun GameScreen(viewModel: GameViewModel, onPause: () -> Unit, onFinished: (String) -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(ui.finishedGameId) { ui.finishedGameId?.let(onFinished) }
    val context = LocalContext.current.applicationContext
    val preferences by context.battleshipDataStore.data.collectAsStateWithLifecycle(initialValue = androidx.datastore.preferences.core.emptyPreferences())
    val soundEnabled by rememberUpdatedState(preferences[booleanPreferencesKey("sound")] ?: true)
    val vibrationEnabled by rememberUpdatedState(preferences[booleanPreferencesKey("vibration")] ?: true)
    val animationsEnabled = preferences[booleanPreferencesKey("animations")] ?: true
    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(ui.shotEventId) {
        if (ui.shotEventId > 0L && ui.message != GameMessage.NONE) {
            if (vibrationEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (soundEnabled) {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 65)
                try {
                    tone.startTone(
                        if (ui.message == GameMessage.PLAYER_MISS || ui.message == GameMessage.BOT_MISS)
                            ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_ACK,
                        120
                    )
                    kotlinx.coroutines.delay(140)
                } finally {
                    tone.release()
                }
            }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.pauseForBackground()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Scaffold { padding ->
        if (ui.isLoading) {
            CircularProgressIndicator(Modifier.padding(padding))
            return@Scaffold
        }
        if (ui.phase == null) {
            val loadError = if (ui.loadError == "Сохранённая партия не найдена или повреждена") {
                stringResource(R.string.game_load_error)
            } else {
                ui.loadError ?: stringResource(R.string.game_unavailable)
            }
            Text(loadError, Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(stringResource(R.string.game_title), style = MaterialTheme.typography.titleLarge)
                    val difficultyLabel = stringResource(when (ui.difficulty) {
                        com.example.battleship.model.Difficulty.EASY -> R.string.settings_easy
                        com.example.battleship.model.Difficulty.HARD -> R.string.settings_hard
                        else -> R.string.settings_normal
                    })
                    val phaseLabel = stringResource(when (ui.phase) {
                        PLAYER_TURN -> R.string.game_player_turn
                        BOT_TURN -> R.string.game_bot_turn
                        PAUSED -> R.string.game_paused
                        else -> R.string.game_finished
                    })
                    Text("$difficultyLabel • $phaseLabel")
                }
                TextButton(
                    onClick = if (ui.phase == PAUSED) viewModel::resume else onPause
                ) { Text(stringResource(if (ui.phase == PAUSED) R.string.game_continue else R.string.game_pause)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.game_score, ui.score))
                val seconds = ui.elapsedMillis / 1000
                Text(stringResource(R.string.game_time, seconds / 60, seconds % 60))
            }
            Text(stringResource(when (ui.phase) {
                PLAYER_TURN -> R.string.game_player_turn
                BOT_TURN -> R.string.game_bot_turn
                PAUSED -> R.string.game_paused
                else -> R.string.game_finished
            }))
            if (landscape) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.game_enemy_board, ui.enemyShipsRemaining))
                        BattleBoard(
                            board = ui.enemyBoard,
                            interactionEnabled = ui.canShoot,
                            animationsEnabled = animationsEnabled,
                            onCellClick = viewModel::shoot,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.game_player_board, ui.playerShipsRemaining))
                        BattleBoard(
                            board = ui.playerBoard,
                            interactionEnabled = false,
                            animationsEnabled = animationsEnabled,
                            onCellClick = {},
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Text(stringResource(R.string.game_enemy_board, ui.enemyShipsRemaining))
                BattleBoard(
                    board = ui.enemyBoard,
                    interactionEnabled = ui.canShoot,
                    animationsEnabled = animationsEnabled,
                    onCellClick = viewModel::shoot,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.game_player_board, ui.playerShipsRemaining))
                BattleBoard(
                    board = ui.playerBoard,
                    interactionEnabled = false,
                    animationsEnabled = animationsEnabled,
                    onCellClick = {},
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val messageId = when (ui.message) {
                GameMessage.NONE -> null
                GameMessage.PLAYER_MISS -> R.string.game_message_player_miss
                GameMessage.PLAYER_HIT -> R.string.game_message_player_hit
                GameMessage.PLAYER_SUNK -> R.string.game_message_player_sunk
                GameMessage.BOT_MISS -> R.string.game_message_bot_miss
                GameMessage.BOT_HIT -> R.string.game_message_bot_hit
                GameMessage.BOT_SUNK -> R.string.game_message_bot_sunk
            }
            messageId?.let { Text(stringResource(it)) }
            ui.saveError?.let {
                val localizedError = when (it) {
                    "Не удалось сохранить партию" -> stringResource(R.string.game_save_error)
                    "Не удалось сохранить результат" -> stringResource(R.string.result_save_error)
                    else -> it
                }
                Text(localizedError, color = MaterialTheme.colorScheme.error)
                Button(
                    onClick = if (ui.phase == FINISHED) viewModel::retryFinish else viewModel::retrySave
                ) { Text(stringResource(R.string.game_retry_save)) }
            }
        }
    }
}
