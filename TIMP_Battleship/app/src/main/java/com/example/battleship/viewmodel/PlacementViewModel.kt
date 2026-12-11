package com.example.battleship.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val message: String = ""
) {
    val isComplete: Boolean get() = ShipPlacementService().isComplete(ships)
}

class PlacementViewModel(
    difficulty: Difficulty,
    private val placement: ShipPlacementService = ShipPlacementService()
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlacementUiState(difficulty = difficulty))
    val uiState: StateFlow<PlacementUiState> = _uiState.asStateFlow()

    fun selectSize(size: Int) { _uiState.value = _uiState.value.copy(selectedSize = size, message = "") }
    fun toggleOrientation() { _uiState.value = _uiState.value.copy(
        orientation = if (_uiState.value.orientation == ShipOrientation.HORIZONTAL) ShipOrientation.VERTICAL else ShipOrientation.HORIZONTAL,
        message = ""
    ) }
    fun place(position: Position) {
        val current = _uiState.value
        val error = placement.validatePlacement(current.ships, current.selectedSize, position, current.orientation)
        if (error != null) { _uiState.value = current.copy(message = error); return }
        val ship = placement.place(current.ships, current.selectedSize, position, current.orientation)
        if (ship != null) _uiState.value = current.copy(ships = current.ships + ship, message = "")
    }
    fun remove(position: Position) {
        val current = _uiState.value
        _uiState.value = current.copy(ships = placement.removeShip(current.ships, position), message = "")
    }
    fun clear() { _uiState.value = _uiState.value.copy(ships = emptyList(), message = "") }
    fun randomize() { _uiState.value = _uiState.value.copy(ships = placement.generateFleet(), message = "") }
    fun createState(gameId: String = java.util.UUID.randomUUID().toString(), engine: GameEngine = GameEngine(placement)): GameState? {
        val current = _uiState.value
        return if (placement.isComplete(current.ships)) engine.createGame(gameId, current.difficulty, current.ships) else null
    }
}
