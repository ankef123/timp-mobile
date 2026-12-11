package com.example.battleship.services.game

import com.example.battleship.model.*

class GameEngine(private val placement: ShipPlacementService = ShipPlacementService()) {
    fun createPlacementGame(gameId: String, difficulty: Difficulty): GameState =
        GameState(
            gameId = gameId,
            playerBoard = Board(),
            enemyBoard = Board(),
            difficulty = difficulty,
            phase = GamePhase.PLACEMENT
        )

    fun createGame(gameId: String, difficulty: Difficulty, playerShips: List<Ship>): GameState {
        require(placement.isComplete(playerShips))
        val enemyShips = placement.generateFleet()
        check(placement.isComplete(enemyShips)) { "Fleet generator returned an invalid fleet" }
        return GameState(
            gameId = gameId,
            playerBoard = Board(playerShips),
            enemyBoard = Board(enemyShips),
            difficulty = difficulty,
            phase = GamePhase.PLAYER_TURN
        )
    }

    fun startBattle(placementState: GameState, playerShips: List<Ship>): GameState {
        require(placementState.phase == GamePhase.PLACEMENT)
        require(placement.isComplete(playerShips))
        val enemyShips = placement.generateFleet()
        check(placement.isComplete(enemyShips)) { "Fleet generator returned an invalid fleet" }
        return placementState.copy(
            playerBoard = Board(playerShips),
            enemyBoard = Board(enemyShips),
            phase = GamePhase.PLAYER_TURN,
            revision = placementState.revision + 1
        )
    }

    fun shoot(state: GameState, position: Position, byPlayer: Boolean): ShotOutcome {
        if (position.row !in 0..9 || position.column !in 0..9) return ShotOutcome(state, ShotResult.MISS, false)
        val board = if (byPlayer) state.enemyBoard else state.playerBoard
        if (position in board.shots) return ShotOutcome(state, ShotResult.MISS, false)
        if (state.phase == GamePhase.PAUSED || state.phase == GamePhase.FINISHED) {
            return ShotOutcome(state, ShotResult.MISS, false)
        }
        if (byPlayer && state.phase != GamePhase.PLAYER_TURN) return ShotOutcome(state, ShotResult.MISS, false)
        if (!byPlayer && state.phase != GamePhase.BOT_TURN) return ShotOutcome(state, ShotResult.MISS, false)

        val ship = board.shipAt(position)
        val shots = board.shots + position
        val updatedShip = ship?.let { it.copy(hits = it.hits + position) }
        val ships = if (updatedShip == null) board.ships else board.ships.map { if (it.id == updatedShip.id) updatedShip else it }
        val updatedBoard = board.copy(ships = ships, shots = shots)
        val result = when {
            ship == null -> ShotResult.MISS
            updatedShip!!.isSunk -> ShotResult.SUNK
            else -> ShotResult.HIT
        }

        var stats = state.statistics
        var outcome = state.outcome
        var nextPhase = if (byPlayer) {
            if (result == ShotResult.MISS) GamePhase.BOT_TURN else GamePhase.PLAYER_TURN
        } else {
            if (result == ShotResult.MISS) GamePhase.PLAYER_TURN else GamePhase.BOT_TURN
        }
        if (byPlayer) {
            stats = stats.copy(
                totalShots = stats.totalShots + 1,
                hits = stats.hits + if (result != ShotResult.MISS) 1 else 0,
                misses = stats.misses + if (result == ShotResult.MISS) 1 else 0,
                sunkShips = stats.sunkShips + if (result == ShotResult.SUNK) 1 else 0
            )
            if (ships.isNotEmpty() && ships.all { it.isSunk }) {
                outcome = GameOutcome.VICTORY
                nextPhase = GamePhase.FINISHED
            }
        }
        if (!byPlayer && ships.isNotEmpty() && ships.all { it.isSunk }) {
            outcome = GameOutcome.DEFEAT
            nextPhase = GamePhase.FINISHED
        }
        val next = if (byPlayer) state.copy(enemyBoard = updatedBoard, statistics = stats, phase = nextPhase, outcome = outcome)
        else state.copy(playerBoard = updatedBoard, phase = nextPhase, outcome = outcome)
        return ShotOutcome(next, result, true, position)
    }

    fun isGameFinished(state: GameState): Boolean =
        state.phase == GamePhase.FINISHED ||
            state.enemyBoard.ships.isNotEmpty() && state.enemyBoard.ships.all { it.isSunk } ||
            state.playerBoard.ships.isNotEmpty() && state.playerBoard.ships.all { it.isSunk }
}
