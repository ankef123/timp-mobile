package com.example.battleship.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.data.repository.SaveResult
import com.example.battleship.data.repository.SnapshotRead
import com.example.battleship.model.*
import com.example.battleship.services.game.GameEngine
import com.example.battleship.services.game.ShipPlacementService
import com.example.battleship.services.game.PlacementError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlacementUiState(
    val difficulty: Difficulty = Difficulty.NORMAL,
    val ships: List<Ship> = emptyList(),
    val selectedSize: Int = 4,
    val orientation: ShipOrientation = ShipOrientation.HORIZONTAL,
    val message: PlacementError? = null,
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val saveError: Boolean = false
) {
    val isComplete: Boolean get() = ships.size == 10 && ShipPlacementService().isComplete(ships)
}

class PlacementViewModel(
    private val gameId: String,
    private val repository: GameRepository,
    private val placement: ShipPlacementService = ShipPlacementService(),
    private val engine: GameEngine = GameEngine(placement)
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlacementUiState())
    val uiState: StateFlow<PlacementUiState> = _uiState.asStateFlow()
    private var gameState: GameState? = null
    private var persistedRevision = -1L

    init {
        viewModelScope.launch {
            val saved = repository.getSaved()
            val state = saved?.takeIf { it.gameId == gameId }?.let {
                (repository.decodeSnapshot(it.snapshotJson) as? SnapshotRead.Valid)?.state
            }
            if (state == null || state.phase != GamePhase.PLACEMENT) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    loadError = true
                )
                return@launch
            }
            gameState = state
            persistedRevision = state.revision
            _uiState.value = PlacementUiState(
                difficulty = state.difficulty,
                ships = state.playerBoard.ships,
                isLoading = false
            )
        }
    }

    fun selectSize(size: Int) {
        if (placement.countForSize(size) == 0) return
        _uiState.value = _uiState.value.copy(selectedSize = size, message = null)
    }

    fun toggleOrientation() {
        val current = _uiState.value
        _uiState.value = current.copy(
            orientation = if (current.orientation == ShipOrientation.HORIZONTAL) ShipOrientation.VERTICAL else ShipOrientation.HORIZONTAL,
            message = null
        )
    }

    fun place(position: Position) {
        val current = _uiState.value
        val error = placement.validatePlacement(current.ships, current.selectedSize, position, current.orientation)
        if (error != null) {
            _uiState.value = current.copy(message = error)
            return
        }
        val ship = placement.place(current.ships, current.selectedSize, position, current.orientation) ?: return
        updateShips(current.ships + ship)
    }

    fun remove(position: Position) = updateShips(placement.removeShip(_uiState.value.ships, position))

    fun clear() = updateShips(emptyList())

    fun randomize() {
        val fleet = placement.generateFleet()
        check(placement.isComplete(fleet))
        updateShips(fleet)
    }

    private fun updateShips(ships: List<Ship>) {
        val current = _uiState.value
        _uiState.value = current.copy(ships = ships, message = null, saveError = false)
        val old = gameState ?: return
        val updated = old.copy(
            playerBoard = Board(ships),
            revision = old.revision + 1,
            lastSavedAt = System.currentTimeMillis()
        )
        gameState = updated
        viewModelScope.launch {
            try {
                val result = repository.save(updated)
                if (result == SaveResult.SAVED) {
                    persistedRevision = maxOf(persistedRevision, updated.revision)
                } else if (gameState == updated) {
                    _uiState.value = _uiState.value.copy(saveError = true)
                }
            } catch (_: android.database.SQLException) {
                if (gameState == updated) _uiState.value = _uiState.value.copy(saveError = true)
            }
        }
    }

    suspend fun createBattleState(): GameState? {
        val current = _uiState.value
        val base = gameState ?: return null
        if (!placement.isComplete(current.ships)) return null
        val state = engine.startBattle(base, current.ships)
        if (repository.save(state) != SaveResult.SAVED) {
            _uiState.value = _uiState.value.copy(saveError = true)
            return null
        }
        gameState = state
        persistedRevision = state.revision
        return state
    }

    suspend fun saveBeforeLeaving(): Boolean {
        val state = gameState ?: return _uiState.value.loadError
        if (persistedRevision >= state.revision) return true
        return try {
            when (repository.save(state)) {
                SaveResult.SAVED -> {
                    persistedRevision = state.revision
                    true
                }
                SaveResult.STALE_REVISION -> {
                    val active = repository.getSaved()
                    val saved = active?.gameId == state.gameId && active.revision >= state.revision
                    if (saved) persistedRevision = active.revision
                    else _uiState.value = _uiState.value.copy(saveError = true)
                    saved
                }
                else -> {
                    _uiState.value = _uiState.value.copy(saveError = true)
                    false
                }
            }
        } catch (_: android.database.SQLException) {
            _uiState.value = _uiState.value.copy(saveError = true)
            false
        }
    }

    class Factory(
        private val gameId: String,
        private val repository: GameRepository,
        private val placement: ShipPlacementService,
        private val engine: GameEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(PlacementViewModel::class.java))
            return PlacementViewModel(gameId, repository, placement, engine) as T
        }
    }
}
