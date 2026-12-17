package com.example.battleship.viewmodel

import com.example.battleship.model.*

enum class CellState { UNKNOWN, EMPTY, SHIP, MISS, HIT, SUNK }

data class CellUiState(
    val position: Position,
    val state: CellState,
    val enabled: Boolean
)

data class VisibleShipUiState(
    val positions: Set<Position>,
    val damagedPositions: Set<Position>,
    val isSunk: Boolean,
    val horizontal: Boolean
)

data class BoardUiState(
    val cells: List<CellUiState>,
    val visibleShips: List<VisibleShipUiState> = emptyList()
) {
    operator fun get(position: Position): CellUiState =
        cells[position.row * 10 + position.column]

    companion object {
        fun from(
            board: Board,
            revealShips: Boolean,
            allowShots: Boolean = false,
            allowAllCells: Boolean = false
        ): BoardUiState {
            val cells = (0..9).flatMap { row -> (0..9).map { column ->
                val position = Position(row, column)
                val ship = board.shipAt(position)
                val isShot = position in board.shots
                val state = when {
                    isShot && ship == null -> CellState.MISS
                    isShot && ship?.isSunk == true -> CellState.SUNK
                    isShot && ship != null -> CellState.HIT
                    revealShips && ship != null -> CellState.SHIP
                    else -> CellState.UNKNOWN
                }
                CellUiState(position, state, allowAllCells || allowShots && !isShot)
            } }
            val visibleShips = board.ships.filter { revealShips || it.isSunk }.map { ship ->
                val sorted = ship.positions.toList().sortedWith(compareBy<Position> { it.row }.thenBy { it.column })
                val horizontal = sorted.size == 1 || sorted.all { it.row == sorted.first().row }
                VisibleShipUiState(
                    positions = ship.positions,
                    damagedPositions = ship.hits,
                    isSunk = ship.isSunk,
                    horizontal = horizontal
                )
            }
            return BoardUiState(cells, visibleShips)
        }
    }
}

enum class GameMessage { NONE, PLAYER_MISS, PLAYER_HIT, PLAYER_SUNK, BOT_MISS, BOT_HIT, BOT_SUNK }
enum class GameUiError { GAME_LOAD_FAILED, SAVE_FAILED, RESULT_SAVE_FAILED }

data class GameUiState(
    val gameId: String? = null,
    val difficulty: Difficulty? = null,
    val phase: GamePhase? = null,
    val statistics: GameStatistics = GameStatistics(),
    val score: Int = 0,
    val outcome: GameOutcome? = null,
    val playerBoard: BoardUiState = BoardUiState(emptyList()),
    val enemyBoard: BoardUiState = BoardUiState(emptyList()),
    val playerShipsRemaining: Int = 0,
    val enemyShipsRemaining: Int = 0,
    val message: GameMessage = GameMessage.NONE,
    val shotEventId: Long = 0L,
    val elapsedMillis: Long = 0L,
    val isPaused: Boolean = false,
    val finishedGameId: String? = null,
    val isLoading: Boolean = false,
    val loadError: GameUiError? = null,
    val saveError: GameUiError? = null
) {
    val canShoot: Boolean get() = phase == GamePhase.PLAYER_TURN
}
