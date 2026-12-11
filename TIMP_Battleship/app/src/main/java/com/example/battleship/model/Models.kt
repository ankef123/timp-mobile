package com.example.battleship.model

import kotlinx.serialization.Serializable

@Serializable
data class Position(val row: Int, val column: Int) {
    fun neighbors(): List<Position> = listOf(
        Position(row - 1, column), Position(row + 1, column),
        Position(row, column - 1), Position(row, column + 1)
    ).filter { it.row in 0..9 && it.column in 0..9 }
}

@Serializable
enum class Difficulty { EASY, NORMAL, HARD }
@Serializable
enum class ShipOrientation { HORIZONTAL, VERTICAL }
@Serializable
enum class ShotResult { MISS, HIT, SUNK }
@Serializable
enum class GamePhase { PLACEMENT, PLAYER_TURN, BOT_TURN, PAUSED, FINISHED }
@Serializable
enum class GameOutcome { VICTORY, DEFEAT }
@Serializable
enum class ThemeMode { LIGHT, DARK, SYSTEM, SCHEDULED }
@Serializable
enum class AppLanguage { RU, EN }

@Serializable
data class Ship(
    val id: Int,
    val size: Int,
    val positions: Set<Position>,
    val hits: Set<Position> = emptySet()
) {
    val isSunk: Boolean get() = positions.isNotEmpty() && positions.all { it in hits }
}

@Serializable
data class Board(
    val ships: List<Ship> = emptyList(),
    val shots: Set<Position> = emptySet()
) {
    fun shipAt(position: Position): Ship? = ships.firstOrNull { position in it.positions }
}

@Serializable
data class GameStatistics(
    val totalShots: Int = 0,
    val hits: Int = 0,
    val misses: Int = 0,
    val sunkShips: Int = 0
) {
    val accuracy: Float get() = if (totalShots == 0) 0f else hits * 100f / totalShots
}

@Serializable
data class GameState(
    val gameId: String,
    val playerBoard: Board,
    val enemyBoard: Board,
    val difficulty: Difficulty,
    val phase: GamePhase,
    val statistics: GameStatistics = GameStatistics(),
    val activeDurationMillis: Long = 0L,
    val lastSavedAt: Long = System.currentTimeMillis(),
    val outcome: GameOutcome? = null,
    val resumedPhase: GamePhase? = null,
    val revision: Long = 0L
)

data class ShotOutcome(
    val state: GameState,
    val result: ShotResult,
    val isValid: Boolean,
    val position: Position? = null
)

data class BotKnowledge(
    val unknownCells: Set<Position>,
    val shots: Set<Position>,
    val hits: Set<Position>,
    val sunkShips: Set<Position>,
    val knownEmpty: Set<Position>,
    val remainingShipSizes: List<Int>
)
