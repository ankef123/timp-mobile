package com.example.battleship.data.repository

import com.example.battleship.model.*
import com.example.battleship.services.game.ShipPlacementService
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
data class GameSnapshot(
    val version: Int = CURRENT_VERSION,
    val state: GameState
) {
    companion object {
        const val CURRENT_VERSION = 2
    }
}

sealed interface SnapshotRead {
    data class Valid(val state: GameState) : SnapshotRead
    data object UnsupportedVersion : SnapshotRead
    data object Invalid : SnapshotRead
}

class GameSnapshotCodec(
    private val placement: ShipPlacementService = ShipPlacementService()
) {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = false
    }

    fun encode(state: GameState): String =
        json.encodeToString(GameSnapshot.serializer(), GameSnapshot(state = state))

    fun decode(encoded: String): SnapshotRead {
        val snapshot = try {
            json.decodeFromString(GameSnapshot.serializer(), encoded)
        } catch (_: SerializationException) {
            return SnapshotRead.Invalid
        } catch (_: IllegalArgumentException) {
            return SnapshotRead.Invalid
        }
        if (snapshot.version != GameSnapshot.CURRENT_VERSION) return SnapshotRead.UnsupportedVersion
        return if (isValid(snapshot.state)) SnapshotRead.Valid(snapshot.state) else SnapshotRead.Invalid
    }

    private fun isValid(state: GameState): Boolean {
        if (state.gameId.isBlank() || state.activeDurationMillis < 0 || state.revision < 0) return false
        val stats = state.statistics
        if (stats.totalShots < 0 || stats.hits < 0 || stats.misses < 0 || stats.sunkShips < 0) return false
        if (stats.totalShots != stats.hits + stats.misses) return false
        if (state.phase == GamePhase.PAUSED) {
            if (state.resumedPhase != GamePhase.PLAYER_TURN && state.resumedPhase != GamePhase.BOT_TURN) return false
        } else if (state.resumedPhase != null) {
            return false
        }
        if (state.phase == GamePhase.FINISHED && state.outcome == null) return false
        if (state.phase != GamePhase.FINISHED && state.outcome != null) return false

        val isPlacement = state.phase == GamePhase.PLACEMENT
        if (isPlacement) {
            if (!placement.isValidPartialFleet(state.playerBoard.ships)) return false
            if (state.playerBoard.shots.isNotEmpty() || state.playerBoard.ships.any { it.hits.isNotEmpty() }) return false
            if (state.enemyBoard.ships.isNotEmpty() && !placement.isValidFleet(state.enemyBoard.ships)) return false
            if (stats.totalShots != 0 || state.enemyBoard.shots.isNotEmpty()) return false
        } else {
            if (!placement.isValidFleet(state.playerBoard.ships) ||
                !placement.isValidFleet(state.enemyBoard.ships)
            ) return false
        }
        if (!isValidBoard(state.playerBoard) || !isValidBoard(state.enemyBoard)) return false
        if (state.enemyBoard.shots.size != stats.totalShots) return false
        val enemyHits = state.enemyBoard.ships.sumOf { it.hits.size }
        if (enemyHits != stats.hits || state.enemyBoard.shots.size - enemyHits != stats.misses) return false
        if (stats.sunkShips != state.enemyBoard.ships.count { it.isSunk }) return false
        return true
    }

    private fun isValidBoard(board: Board): Boolean {
        val positions = (0..9).flatMap { row -> (0..9).map { column -> Position(row, column) } }.toSet()
        if (!positions.containsAll(board.shots)) return false
        for (ship in board.ships) {
            if (!ship.positions.containsAll(ship.hits) || !board.shots.containsAll(ship.hits)) return false
            if (ship.positions.any { it in board.shots && it !in ship.hits }) return false
        }
        return true
    }
}
