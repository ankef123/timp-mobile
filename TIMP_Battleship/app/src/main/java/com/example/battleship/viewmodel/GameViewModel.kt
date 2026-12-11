package com.example.battleship.viewmodel

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.ViewModelProvider
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.data.repository.GamePersistence
import com.example.battleship.model.*
import com.example.battleship.services.bot.BotStrategy
import com.example.battleship.services.bot.BotTurnRunner
import com.example.battleship.services.bot.BotTurnWorker
import com.example.battleship.services.game.*
import com.example.battleship.services.SessionStatisticsService
import com.example.battleship.data.repository.SaveResult
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

class GameViewModel(
    private val gameId: String,
    private val repository: GamePersistence,
    private val engine: GameEngine = GameEngine(),
    strategyFor: (Difficulty) -> BotStrategy = BotTurnRunner::defaultStrategy,
    botDelayMillis: Long = 650L,
    botWait: suspend (Long) -> Unit = { delay(it) },
    private val sessionStatistics: SessionStatisticsService = SessionStatisticsService(),
    private val timer: GameTimer = GameTimer()
) : ViewModel() {
    private val persistenceMutex = Mutex()
    private var timerJob: Job? = null
    private var gameState: GameState? = null
    private var restarting = false
    private var savingAndExiting = false
    private var isForeground = true
    private var pendingFinish: GameState? = null
    private var pendingSave: GameState? = null
    private var logicalRevision = 0L
    private val botRunner = BotTurnRunner(engine, strategyFor, botWait, botDelayMillis)
    private val botWorker by lazy {
        BotTurnWorker(
            scope = viewModelScope,
            runner = botRunner,
            currentState = { gameState },
            onShot = { outcome ->
                val latest = gameState
                if (latest?.gameId != outcome.state.gameId || latest.phase != GamePhase.BOT_TURN) {
                    false
                } else {
                    val state = advance(outcome.state.copy(activeDurationMillis = timer.durationMillis()))
                    publish(state, state.botMessage(outcome.result))
                    persistAndWait(state)
                    if (state.phase == GamePhase.FINISHED) {
                        finish(state)
                        false
                    } else {
                        state.phase == GamePhase.BOT_TURN
                    }
                }
            }
        )
    }
    private val _uiState = MutableStateFlow(GameUiState(isLoading = true))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            val saved = repository.getSaved()
            val state = saved?.takeIf { it.gameId == gameId }?.let {
                (repository.decodeSnapshot(it.snapshotJson) as? com.example.battleship.data.repository.SnapshotRead.Valid)?.state
            }
            if (state == null) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    loadError = GameUiError.GAME_LOAD_FAILED
                )
                return@launch
            }
            publish(state, elapsedMillis = state.activeDurationMillis)
            logicalRevision = state.revision
            timer.restore(state.activeDurationMillis)
            if (state.phase != GamePhase.PAUSED && state.phase != GamePhase.FINISHED) {
                if (isForeground) {
                    timer.start()
                    startTimerUpdates()
                    if (state.phase == GamePhase.BOT_TURN) scheduleBot()
                } else {
                    pause()
                }
            }
            if (state.phase == GamePhase.FINISHED) finish(state)
        }
    }

    fun shoot(position: Position) {
        val current = gameState ?: return
        if (current.phase != GamePhase.PLAYER_TURN) return
        val outcome = engine.shoot(current, position, byPlayer = true)
        if (!outcome.isValid) return
        val state = advance(outcome.state.copy(activeDurationMillis = timer.durationMillis()))
        publish(state, state.playerMessage(outcome.result))
        persist(state)
        if (state.phase == GamePhase.BOT_TURN) scheduleBot()
        if (state.phase == GamePhase.FINISHED) finish(state)
    }

    fun pause() {
        val current = gameState ?: return
        if (current.phase == GamePhase.PAUSED || current.phase == GamePhase.FINISHED) return
        botWorker.cancel()
        timer.pause()
        stopTimerUpdates()
        val paused = advance(current.copy(
            phase = GamePhase.PAUSED,
            resumedPhase = current.phase,
            activeDurationMillis = timer.durationMillis()
        ))
        publish(paused)
        persist(paused)
    }

    fun pauseForBackground() {
        isForeground = false
        val state = gameState ?: return
        if (state.phase == GamePhase.PLAYER_TURN || state.phase == GamePhase.BOT_TURN) pause()
    }

    fun onForeground() {
        isForeground = true
    }

    fun resume() {
        val current = gameState ?: return
        val resumed = current.resumedPhase
            ?.takeIf { it == GamePhase.PLAYER_TURN || it == GamePhase.BOT_TURN }
            ?: return
        timer.restore(current.activeDurationMillis)
        timer.start()
        val state = advance(current.copy(phase = resumed, resumedPhase = null, activeDurationMillis = timer.durationMillis()))
        publish(state)
        persist(state)
        startTimerUpdates()
        if (resumed == GamePhase.BOT_TURN) scheduleBot()
    }

    fun restart(onRestarted: (String) -> Unit) {
        if (restarting) return
        botWorker.cancel()
        val current = gameState ?: return
        restarting = true
        timer.pause()
        stopTimerUpdates()
        viewModelScope.launch {
            try {
                val newId = UUID.randomUUID().toString()
                val placement = ShipPlacementService()
                val newState = engine.createGame(newId, current.difficulty, placement.generateFleet())
                repository.beginSession(newState)
                logicalRevision = newState.revision
                timer.restore(0)
                timer.start()
                publish(newState, message = GameMessage.NONE, elapsedMillis = 0L, saveError = null)
                startTimerUpdates()
                onRestarted(newId)
            } catch (_: SQLException) {
                _uiState.value = _uiState.value.copy(saveError = GameUiError.SAVE_FAILED)
            } finally {
                restarting = false
            }
        }
    }

    fun saveAndExit(onComplete: (Boolean) -> Unit) {
        if (savingAndExiting) return
        val current = gameState ?: return onComplete(false)
        savingAndExiting = true
        botWorker.cancel()
        timer.pause()
        stopTimerUpdates()
        val state = advance(current.copy(activeDurationMillis = timer.durationMillis()))
        publish(state)
        persist(state) { saved ->
            savingAndExiting = false
            onComplete(saved)
        }
    }

    private fun scheduleBot() {
        val sessionId = gameState?.gameId ?: return
        botWorker.start(sessionId)
    }

    private fun startTimerUpdates() {
        if (timerJob?.isActive == true) return
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(250)
                val state = gameState ?: return@launch
                if (state.phase == GamePhase.PAUSED || state.phase == GamePhase.FINISHED) return@launch
                _uiState.value = _uiState.value.copy(elapsedMillis = timer.durationMillis())
            }
        }
    }

    private fun stopTimerUpdates() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun persist(state: GameState, onComplete: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            onComplete?.invoke(persistAndWait(state))
        }
    }

    private suspend fun persistAndWait(state: GameState): Boolean {
        return persistenceMutex.withLock {
            val active = gameState
            if (active?.gameId != state.gameId || _uiState.value.finishedGameId == state.gameId) return@withLock false
            val next = state.copy(lastSavedAt = System.currentTimeMillis())
            try {
                val saveResult = withContext(NonCancellable) { repository.save(next) }
                if (saveResult != SaveResult.SAVED) {
                    if (saveResult == SaveResult.ALREADY_FINISHED) {
                        if (gameState == state) pendingSave = null
                        return@withLock false
                    }
                    if (gameState == state) {
                        pendingSave = state
                        _uiState.value = _uiState.value.copy(saveError = GameUiError.SAVE_FAILED)
                    }
                    return@withLock false
                }
                if (gameState == state) gameState = next
                pendingSave = null
                _uiState.value = _uiState.value.copy(saveError = null)
                true
            } catch (_: SQLException) {
                pendingSave = gameState ?: state
                _uiState.value = _uiState.value.copy(saveError = GameUiError.SAVE_FAILED)
                false
            }
        }
    }

    private fun finish(state: GameState) {
        if (_uiState.value.finishedGameId == state.gameId) return
        timer.pause()
        stopTimerUpdates()
        val finished = state.copy(activeDurationMillis = timer.durationMillis())
        pendingFinish = finished
        val entity = GameResultEntity(
            gameId = finished.gameId,
            finishedAt = System.currentTimeMillis(),
            difficulty = finished.difficulty.name,
            isVictory = finished.outcome == GameOutcome.VICTORY,
            score = ScoreCalculator.calculate(finished.statistics, finished.outcome),
            totalShots = finished.statistics.totalShots,
            hits = finished.statistics.hits,
            misses = finished.statistics.misses,
            sunkShips = finished.statistics.sunkShips,
            durationMillis = finished.activeDurationMillis
        )
        viewModelScope.launch {
            try {
                val result = repository.finishAndDelete(entity)
                sessionStatistics.record(result.result.score)
                publish(finished, elapsedMillis = finished.activeDurationMillis)
                _uiState.value = _uiState.value.copy(finishedGameId = finished.gameId, saveError = null)
                pendingFinish = null
            } catch (_: SQLException) {
                _uiState.value = _uiState.value.copy(saveError = GameUiError.RESULT_SAVE_FAILED)
            }
        }
    }

    fun retryFinish() {
        pendingFinish?.let(::finish)
    }

    fun retrySave() {
        val state = pendingSave ?: return
        if (state.phase == GamePhase.FINISHED) finish(state) else persist(state)
    }

    private fun publish(
        state: GameState,
        message: GameMessage? = null,
        elapsedMillis: Long = _uiState.value.elapsedMillis,
        saveError: GameUiError? = _uiState.value.saveError
    ) {
        val previousUi = _uiState.value
        gameState = state
        _uiState.value = GameUiState(
            gameId = state.gameId,
            difficulty = state.difficulty,
            phase = state.phase,
            statistics = state.statistics,
            score = ScoreCalculator.calculate(state.statistics, state.outcome),
            outcome = state.outcome,
            playerBoard = BoardUiState.from(state.playerBoard, revealShips = true),
            enemyBoard = BoardUiState.from(
                state.enemyBoard,
                revealShips = false,
                allowShots = state.phase == GamePhase.PLAYER_TURN
            ),
            playerShipsRemaining = state.playerBoard.ships.count { !it.isSunk },
            enemyShipsRemaining = state.enemyBoard.ships.count { !it.isSunk },
            message = message ?: previousUi.message,
            shotEventId = if (message != null) state.revision else previousUi.shotEventId,
            elapsedMillis = elapsedMillis,
            isPaused = state.phase == GamePhase.PAUSED,
            finishedGameId = previousUi.finishedGameId,
            saveError = saveError
        )
    }

    private fun advance(state: GameState): GameState {
        val next = state.copy(revision = maxOf(logicalRevision, state.revision) + 1)
        logicalRevision = next.revision
        return next
    }

    private fun GameState.playerMessage(result: ShotResult) = when (result) {
        ShotResult.MISS -> GameMessage.PLAYER_MISS
        ShotResult.HIT -> GameMessage.PLAYER_HIT
        ShotResult.SUNK -> GameMessage.PLAYER_SUNK
    }

    private fun GameState.botMessage(result: ShotResult) = when (result) {
        ShotResult.MISS -> GameMessage.BOT_MISS
        ShotResult.HIT -> GameMessage.BOT_HIT
        ShotResult.SUNK -> GameMessage.BOT_SUNK
    }

    override fun onCleared() {
        botWorker.cancel()
        stopTimerUpdates()
        super.onCleared()
    }

    class Factory(
        private val gameId: String,
        private val repository: GamePersistence,
        private val engine: GameEngine,
        private val sessionStatistics: SessionStatisticsService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(GameViewModel::class.java))
            return GameViewModel(gameId, repository, engine, sessionStatistics = sessionStatistics) as T
        }
    }
}
