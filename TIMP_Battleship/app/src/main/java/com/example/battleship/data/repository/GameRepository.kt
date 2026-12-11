package com.example.battleship.data.repository

import androidx.room.withTransaction
import com.example.battleship.data.dao.GameResultDao
import com.example.battleship.data.dao.GameSettingsDao
import com.example.battleship.data.dao.SavedGameDao
import com.example.battleship.data.database.BattleshipDatabase
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.entity.GameSettingsEntity
import com.example.battleship.data.entity.SavedGameEntity
import com.example.battleship.model.GameState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class GameRepository(
    private val results: GameResultDao,
    private val saved: SavedGameDao,
    private val settings: GameSettingsDao,
    private val database: BattleshipDatabase,
    private val codec: GameSnapshotCodec = GameSnapshotCodec()
) {
    private val writes = Mutex()

    fun observeResults(): Flow<List<GameResultEntity>> = results.observeAll()
    fun observeSaved(): Flow<SavedGameEntity?> = saved.observeActive()
    suspend fun getSaved(): SavedGameEntity? = saved.getActive()
    suspend fun getResult(id: String): GameResultEntity? = results.getById(id)
    suspend fun best(difficulty: String): GameResultEntity? = results.bestByDifficulty(difficulty)
    suspend fun bestBefore(difficulty: String, gameId: String): GameResultEntity? =
        results.bestByDifficultyExcluding(difficulty, gameId)
    suspend fun allTimeBest(): GameResultEntity? = results.bestOverall()
    suspend fun settings(): GameSettingsEntity = settings.get() ?: GameSettingsEntity()
    fun observeSettings(): Flow<GameSettingsEntity?> = settings.observe()
    suspend fun updateSettings(value: GameSettingsEntity) = settings.upsert(value)

    suspend fun beginSession(state: GameState) = writes.withLock {
        val entity = state.toEntity()
        database.withTransaction { saved.replaceActive(entity) }
    }

    suspend fun save(state: GameState) = writes.withLock {
        database.withTransaction {
            if (results.getById(state.gameId) != null) return@withTransaction
            val active = saved.getActive()
            if (active != null && active.gameId != state.gameId) return@withTransaction
            if (active != null) {
                val old = (codec.decode(active.snapshotJson) as? SnapshotRead.Valid)?.state
                if (old != null && old.revision > state.revision) return@withTransaction
            }
            saved.upsert(state.toEntity())
        }
    }

    suspend fun deleteSaved(gameId: String) = writes.withLock {
        database.withTransaction {
            if (saved.getActive()?.gameId == gameId) saved.delete(gameId)
        }
    }

    suspend fun finishAndDelete(entity: GameResultEntity) = writes.withLock {
        database.withTransaction {
            results.insert(entity)
            saved.delete(entity.gameId)
        }
    }

    fun decodeSnapshot(snapshot: String): SnapshotRead = codec.decode(snapshot)

    private fun GameState.toEntity() = SavedGameEntity(
        slot = 1,
        gameId = gameId,
        phase = phase.name,
        difficulty = difficulty.name,
        snapshotJson = codec.encode(copy(lastSavedAt = System.currentTimeMillis())),
        updatedAt = System.currentTimeMillis(),
        formatVersion = GameSnapshot.CURRENT_VERSION,
        revision = revision
    )
}
