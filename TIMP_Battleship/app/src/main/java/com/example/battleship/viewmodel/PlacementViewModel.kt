package com.example.battleship.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.data.repository.SnapshotRead
import com.example.battleship.model.*
import com.example.battleship.services.game.GameEngine
import com.example.battleship.services.game.ShipPlacementService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlacementUiState(
    val difficulty: Difficulty = Difficulty.NORMAL,
    val ships: List<Ship> = emptyList(),
    val selectedSize: Int = 4,
    val orientation: ShipOrientation = ShipOrientation.HORIZONTAL,
    val message: String = "",
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val saveError: String? = null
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

    init {
        viewModelScope.launch {
            val saved = repository.getSaved()
            val state = saved?.takeIf { it.gameId == gameId }?.let {
                (repository.decodeSnapshot(it.snapshotJson) as? SnapshotRead.Valid)?.state
            }
            if (state == null || state.phase != GamePhase.PLACEMENT) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    loadError = "Состояние расстановки не найдено или повреждено"
                )
                return@launch
            }
            gameState = state
            _uiState.value = PlacementUiState(
                difficulty = state.difficulty,
                ships = state.playerBoard.ships,
                isLoading = false
            )
        }
    }

    fun selectSize(size: Int) {
        if (placement.countForSize(size) == 0) return
        _uiState.value = _uiState.value.copy(selectedSize = size, message = "")
    }

    fun toggleOrientation() {
        val current = _uiState.value
        _uiState.value = current.copy(
            orientation = if (current.orientation == ShipOrientation.HORIZONTAL) ShipOrientation.VERTICAL else ShipOrientation.HORIZONTAL,
            message = ""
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
        _uiState.value = current.copy(ships = ships, message = "", saveError = null)
        val old = gameState ?: return
        val updated = old.copy(
            playerBoard = Board(ships),
            revision = old.revision + 1,
            lastSavedAt = System.currentTimeMillis()
        )
        gameState = updated
        viewModelScope.launch {
            try {
                repository.save(updated)
            } catch (error: android.database.SQLException) {
                _uiState.value = _uiState.value.copy(saveError = error.message ?: "Не удалось сохранить расстановку")
            }
        }
    }

    suspend fun createBattleState(): GameState? {
        val current = _uiState.value
        val base = gameState ?: return null
        if (!placement.isComplete(current.ships)) return null
        val state = engine.startBattle(base, current.ships)
        repository.save(state)
        gameState = state
        return state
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
