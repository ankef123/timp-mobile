package com.example.battleship.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.model.*
import com.example.battleship.services.bot.*
import com.example.battleship.services.game.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GameViewModel(
    initialState: GameState,
    private val repository: GameRepository,
    private val engine: GameEngine = GameEngine()
) : ViewModel() {
    private val timer = GameTimer()
    private var botJob: Job? = null
    private val _uiState = MutableStateFlow(GameUiState(state = initialState))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        timer.restore(initialState.activeDurationMillis)
        if (initialState.phase != GamePhase.PAUSED && initialState.phase != GamePhase.FINISHED) timer.start()
        viewModelScope.launch { repository.save(initialState) }
        if (initialState.phase == GamePhase.BOT_TURN) scheduleBot()
        viewModelScope.launch {
            while (isActive) {
                delay(250)
                val state = _uiState.value.state ?: continue
                if (state.phase != GamePhase.PAUSED && state.phase != GamePhase.FINISHED) {
                    _uiState.value = _uiState.value.copy(elapsedMillis = timer.durationMillis())
                }
            }
        }
    }

    fun shoot(position: Position) {
        val current = _uiState.value.state ?: return
        if (current.phase != GamePhase.PLAYER_TURN) return
        val outcome = engine.shoot(current, position, byPlayer = true)
        if (!outcome.isValid) return
        val state = outcome.state.copy(activeDurationMillis = timer.durationMillis())
        _uiState.value = _uiState.value.copy(state = state, message = when (outcome.result) {
            ShotResult.MISS -> "Промах"
            ShotResult.HIT -> "Попадание"
            ShotResult.SUNK -> "Корабль потоплен"
        })
        viewModelScope.launch { repository.save(state) }
        if (state.phase == GamePhase.BOT_TURN) scheduleBot()
        if (state.phase == GamePhase.FINISHED) finish(state)
    }

    fun pause() {
        val current = _uiState.value.state ?: return
        if (current.phase == GamePhase.PAUSED || current.phase == GamePhase.FINISHED) return
        botJob?.cancel()
        botJob = null
        timer.pause()
        val paused = current.copy(
            phase = GamePhase.PAUSED,
            resumedPhase = current.phase,
            activeDurationMillis = timer.durationMillis()
        )
        _uiState.value = _uiState.value.copy(state = paused, isPaused = true)
        viewModelScope.launch { repository.save(paused) }
    }

    fun resume() {
        val current = _uiState.value.state ?: return
        val resumed = current.resumedPhase ?: GamePhase.PLAYER_TURN
        timer.restore(current.activeDurationMillis)
        timer.start()
        val state = current.copy(phase = resumed, resumedPhase = null, activeDurationMillis = timer.durationMillis())
        _uiState.value = _uiState.value.copy(state = state, isPaused = false)
        viewModelScope.launch { repository.save(state) }
        if (resumed == GamePhase.BOT_TURN) scheduleBot()
    }

    fun restart() {
        botJob?.cancel()
        botJob = null
        val current = _uiState.value.state ?: return
        val placement = ShipPlacementService()
        val newState = engine.createGame(java.util.UUID.randomUUID().toString(), current.difficulty, placement.generateFleet())
        timer.restore(0)
        timer.start()
        _uiState.value = GameUiState(state = newState)
        viewModelScope.launch { repository.save(newState) }
    }

    fun saveAndExit(onSaved: () -> Unit) {
        val current = _uiState.value.state ?: return onSaved()
        botJob?.cancel()
        botJob = null
        timer.pause()
        val state = current.copy(activeDurationMillis = timer.durationMillis())
        viewModelScope.launch {
            runCatching { repository.save(state) }.onSuccess { onSaved() }
        }
    }

    private fun scheduleBot() {
        if (botJob?.isActive == true) return
        botJob = viewModelScope.launch {
            delay(650)
            val before = _uiState.value.state ?: return@launch
            if (before.phase != GamePhase.BOT_TURN) return@launch
            val player = before.playerBoard
            val unknown = (0..9).flatMap { row -> (0..9).map { column -> Position(row, column) } }
                .filter { it !in player.shots }.toSet()
            val hits = player.ships.flatMap { ship -> ship.hits.toList() }.toSet()
            val sunk = player.ships.filter { it.isSunk }.flatMap { it.positions }.toSet()
            val sizes = player.ships.filter { !it.isSunk }.groupingBy { it.size }.eachCount()
                .flatMap { (size, count) -> List(count) { size } }
            val knowledge = BotKnowledge(
                unknownCells = unknown,
                shots = player.shots,
                hits = hits,
                sunkShips = sunk,
                knownEmpty = player.shots.filter { position -> player.shipAt(position) == null }.toSet(),
                remainingShipSizes = sizes
            )
            val bot: BotStrategy = when (before.difficulty) {
                Difficulty.EASY -> RandomBot()
                Difficulty.NORMAL -> TargetBot()
                Difficulty.HARD -> SmartBot()
            }
            val position = bot.chooseShot(knowledge) ?: return@launch
            val outcome = engine.shoot(before, position, byPlayer = false)
            if (!outcome.isValid) return@launch
            val state = outcome.state.copy(activeDurationMillis = timer.durationMillis())
            _uiState.value = _uiState.value.copy(
                state = state,
                message = "Компьютер: " + when (outcome.result) {
                    ShotResult.MISS -> "промах"
                    ShotResult.HIT -> "попадание"
                    ShotResult.SUNK -> "потопил ваш корабль"
                }
            )
            repository.save(state)
            if (state.phase == GamePhase.BOT_TURN) scheduleBot()
            if (state.phase == GamePhase.FINISHED) finish(state)
        }
    }

    private fun finish(state: GameState) {
        if (_uiState.value.finishedGameId == state.gameId) return
        timer.pause()
        val finished = state.copy(activeDurationMillis = timer.durationMillis())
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
            runCatching { repository.finishAndDelete(entity) }.onSuccess {
                _uiState.value = _uiState.value.copy(
                    state = finished,
                    elapsedMillis = finished.activeDurationMillis,
                    finishedGameId = finished.gameId
                )
            }
        }
    }

    override fun onCleared() {
        botJob?.cancel()
        val state = _uiState.value.state
        if (state != null && state.phase != GamePhase.FINISHED) {
            timer.pause()
            val saved = state.copy(activeDurationMillis = timer.durationMillis())
            viewModelScope.launch { runCatching { repository.save(saved) } }
        }
        super.onCleared()
    }
}
