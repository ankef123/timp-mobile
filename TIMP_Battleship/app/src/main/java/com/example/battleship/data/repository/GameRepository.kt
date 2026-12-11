package com.example.battleship.data.repository

import androidx.room.withTransaction
import com.example.battleship.data.dao.GameResultDao
import com.example.battleship.data.dao.SavedGameDao
import com.example.battleship.data.database.BattleshipDatabase
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.entity.SavedGameEntity
import com.example.battleship.model.GameState
import com.example.battleship.model.Position
import com.example.battleship.model.Ship
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(
    private val results: GameResultDao,
    private val saved: SavedGameDao,
    private val database: BattleshipDatabase? = null
) {
    fun observeResults() = results.observeAll()
    suspend fun getResult(id: String) = results.getById(id)
    suspend fun best(difficulty: String) = results.bestByDifficulty(difficulty)
    suspend fun finishOnce(entity: GameResultEntity) {
        val existing = results.getById(entity.gameId)
        if (existing == null) {
            results.insert(entity)
            saved.delete(entity.gameId)
        }
    }
    fun observeSaved() = saved.observeActive()
    suspend fun getSaved() = saved.getActive()
    suspend fun save(state: GameState) {
        saved.upsert(
            SavedGameEntity(
                gameId = state.gameId,
                phase = state.phase.name,
                difficulty = state.difficulty.name,
                snapshotJson = encode(state),
                updatedAt = System.currentTimeMillis()
            )
        )
    }
    suspend fun deleteSaved(gameId: String) = saved.delete(gameId)

    suspend fun finishAndDelete(entity: GameResultEntity) {
        if (database != null) {
            database.withTransaction {
                if (results.getById(entity.gameId) == null) results.insert(entity)
                saved.delete(entity.gameId)
            }
        } else {
            if (results.getById(entity.gameId) == null) results.insert(entity)
            saved.delete(entity.gameId)
        }
    }

    companion object {
        fun encode(state: GameState): String = buildString {
            append(state.gameId).append('|').append(state.difficulty.name).append('|').append(state.phase.name)
                .append('|').append(state.statistics.totalShots).append(',').append(state.statistics.hits).append(',')
                .append(state.statistics.misses).append(',').append(state.statistics.sunkShips).append('|')
                .append(state.activeDurationMillis).append('|').append(state.outcome?.name ?: "").append('|')
            append("P=").append(encodeBoard(state.playerBoard))
            append("|E=").append(encodeBoard(state.enemyBoard))
        }

        private fun encodeBoard(board: com.example.battleship.model.Board): String =
            board.ships.joinToString(";") { ship ->
                "${ship.id}:${ship.size}:${ship.positions.joinToString(".") { "${it.row}-${it.column}" }}:${ship.hits.joinToString(".") { "${it.row}-${it.column}" }}"
            } + "!" + board.shots.joinToString(".") { "${it.row}-${it.column}" }

        fun decode(snapshot: String): GameState? {
            return try {
                val parts = snapshot.split('|')
                if (parts.size < 7) return null
                val stats = parts[3].split(',').map { it.toInt() }
                if (stats.size != 4) return null
                GameState(
                    gameId = parts[0],
                    difficulty = com.example.battleship.model.Difficulty.valueOf(parts[1]),
                    phase = com.example.battleship.model.GamePhase.valueOf(parts[2]),
                    statistics = com.example.battleship.model.GameStatistics(stats[0], stats[1], stats[2], stats[3]),
                    activeDurationMillis = parts[4].toLong(),
                    outcome = parts[5].takeIf { it.isNotEmpty() }?.let { com.example.battleship.model.GameOutcome.valueOf(it) },
                    playerBoard = decodeBoard(parts.first { it.startsWith("P=") }.removePrefix("P=")),
                    enemyBoard = decodeBoard(parts.first { it.startsWith("E=") }.removePrefix("E="))
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun decodeBoard(text: String): com.example.battleship.model.Board {
            val (shipsText, shotsText) = text.split('!', limit = 2)
            val ships = if (shipsText.isEmpty()) emptyList() else shipsText.split(';').map { item ->
                val fields = item.split(':')
                val id = fields[0].toInt()
                val size = fields[1].toInt()
                fun positions(value: String) = if (value.isEmpty()) emptySet() else value.split('.').map {
                    val (row, column) = it.split('-')
                    Position(row.toInt(), column.toInt())
                }.toSet()
                Ship(id, size, positions(fields[2]), positions(fields[3]))
            }
            val shots = if (shotsText.isEmpty()) emptySet() else shotsText.split('.').map {
                val (row, column) = it.split('-')
                Position(row.toInt(), column.toInt())
            }.toSet()
            return com.example.battleship.model.Board(ships, shots)
        }
    }
}
