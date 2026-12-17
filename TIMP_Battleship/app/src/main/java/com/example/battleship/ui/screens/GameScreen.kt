package com.example.battleship.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.battleship.viewmodel.GameUiError
import com.example.battleship.viewmodel.GameViewModel
import com.example.battleship.ui.LocaleFormatting
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.battleship.ui.components.FleetIndicator
import com.example.battleship.ui.components.GameStatusPanel
import com.example.battleship.ui.components.NavalCard
import com.example.battleship.ui.theme.LocalBattleColors

@Composable
fun GameScreen(viewModel: GameViewModel, onPause: () -> Unit, onFinished: (String) -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(ui.finishedGameId) { ui.finishedGameId?.let(onFinished) }
    BackHandler(enabled = ui.phase == PLAYER_TURN || ui.phase == BOT_TURN) {
        onPause()
    }
    val context = LocalContext.current.applicationContext
    val locale = LocaleFormatting.applicationLocale(context)
    val preferences by context.battleshipDataStore.data.collectAsStateWithLifecycle(initialValue = androidx.datastore.preferences.core.emptyPreferences())
    val soundEnabled by rememberUpdatedState(preferences[booleanPreferencesKey("sound")] ?: true)
    val vibrationEnabled by rememberUpdatedState(preferences[booleanPreferencesKey("vibration")] ?: true)
    val animationsEnabled = preferences[booleanPreferencesKey("animations")] ?: true
    var lastHandledShotEvent by rememberSaveable(ui.gameId) { mutableLongStateOf(0L) }
    val configuration = LocalConfiguration.current
    val landscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val landscapeBoardWidth = minOf((configuration.screenWidthDp - 36).coerceAtLeast(0) / 2, (configuration.screenHeightDp - 180).coerceAtLeast(0))
    val landscapeHasRoom = landscape && landscapeBoardWidth >= 210
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(ui.gameId, ui.shotEventId) {
        if (ui.shotEventId > lastHandledShotEvent && ui.message != GameMessage.NONE) {
            lastHandledShotEvent = ui.shotEventId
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
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) viewModel.onForeground()
        else viewModel.pauseForBackground()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onForeground()
                Lifecycle.Event.ON_STOP -> viewModel.pauseForBackground()
                else -> Unit
            }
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
            val loadError = when (ui.loadError) {
                GameUiError.GAME_LOAD_FAILED -> stringResource(R.string.game_load_error)
                else -> stringResource(R.string.game_unavailable)
            }
            Text(loadError, Modifier.padding(padding))
            return@Scaffold
        }
        var showPlayerBoard by rememberSaveable(ui.gameId) { mutableStateOf(false) }
        val battleColors = LocalBattleColors.current
        val difficultyLabel = stringResource(when (ui.difficulty) {
            com.example.battleship.model.Difficulty.EASY -> R.string.settings_easy
            com.example.battleship.model.Difficulty.HARD -> R.string.settings_hard
            else -> R.string.settings_normal
        })
        val statusTitle = stringResource(when (ui.phase) {
            PLAYER_TURN -> R.string.game_player_turn
            BOT_TURN -> R.string.game_bot_turn
            PAUSED -> R.string.game_paused
            else -> R.string.game_finished
        })
        val statusDetail = stringResource(when (ui.phase) {
            PLAYER_TURN -> R.string.game_player_turn_detail
            BOT_TURN -> R.string.game_bot_turn_detail
            PAUSED -> R.string.game_paused_detail
            else -> R.string.game_finished_detail
        })
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.game_title), style = MaterialTheme.typography.titleLarge)
                    Text(difficultyLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                TextButton(onClick = if (ui.phase == PAUSED) viewModel::resume else onPause) {
                    Text(stringResource(if (ui.phase == PAUSED) R.string.game_continue else R.string.game_pause))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NavalCard(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.game_score_label), style = MaterialTheme.typography.labelMedium)
                    Text(LocaleFormatting.number(ui.score, locale), style = MaterialTheme.typography.titleLarge)
                }
                NavalCard(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.game_time_label), style = MaterialTheme.typography.labelMedium)
                    Text(LocaleFormatting.duration(ui.elapsedMillis / 1000, locale), style = MaterialTheme.typography.titleLarge)
                }
            }
            GameStatusPanel(
                title = statusTitle,
                detail = statusDetail,
                accent = if (ui.phase == PLAYER_TURN) battleColors.primary else if (ui.phase == BOT_TURN) battleColors.hit else battleColors.grid
            )
            if (landscapeHasRoom) {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f, fill = true)) {
                    val boardWidth = minOf((maxWidth - 12.dp) / 2f, maxHeight - 28.dp).coerceAtLeast(120.dp)
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.Top) {
                        Column(Modifier.weight(1f).fillMaxHeight()) {
                            Text(stringResource(R.string.game_enemy_board, ui.enemyShipsRemaining), style = MaterialTheme.typography.labelMedium)
                            BattleBoard(
                                board = ui.enemyBoard,
                                interactionEnabled = ui.canShoot,
                                animationsEnabled = animationsEnabled,
                                onCellClick = viewModel::shoot,
                                modifier = Modifier.width(boardWidth)
                            )
                        }
                        Column(Modifier.weight(1f).fillMaxHeight()) {
                            Text(stringResource(R.string.game_player_board, ui.playerShipsRemaining), style = MaterialTheme.typography.labelMedium)
                            BattleBoard(
                                board = ui.playerBoard,
                                interactionEnabled = false,
                                animationsEnabled = animationsEnabled,
                                onCellClick = {},
                                modifier = Modifier.width(boardWidth)
                            )
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showPlayerBoard,
                        onClick = { showPlayerBoard = false },
                        modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.game_enemy_tab, ui.enemyShipsRemaining)) }
                    )
                    FilterChip(
                        selected = showPlayerBoard,
                        onClick = { showPlayerBoard = true },
                        modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.game_player_tab, ui.playerShipsRemaining)) }
                    )
                }
                BoxWithConstraints(
                    Modifier.fillMaxWidth().weight(1f, fill = true),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    val boardWidth = minOf(maxWidth, maxHeight + 8.dp).coerceAtLeast(160.dp)
                    BattleBoard(
                        board = if (showPlayerBoard) ui.playerBoard else ui.enemyBoard,
                        interactionEnabled = !showPlayerBoard && ui.canShoot,
                        animationsEnabled = animationsEnabled,
                        onCellClick = viewModel::shoot,
                        modifier = Modifier.width(boardWidth)
                    )
                }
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
                    GameUiError.SAVE_FAILED -> stringResource(R.string.game_save_error)
                    GameUiError.RESULT_SAVE_FAILED -> stringResource(R.string.result_save_error)
                    GameUiError.GAME_LOAD_FAILED -> stringResource(R.string.game_load_error)
                }
                Text(localizedError, color = MaterialTheme.colorScheme.error)
                Button(
                    onClick = if (ui.phase == FINISHED) viewModel::retryFinish else viewModel::retrySave
                ) { Text(stringResource(R.string.game_retry_save)) }
            }
        }
    }
}
