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

enum class SaveResult {
    SAVED,
    NO_ACTIVE_SESSION,
    SESSION_MISMATCH,
    STALE_REVISION,
    ALREADY_FINISHED
}

sealed interface FinishResult {
    val result: GameResultEntity

    data class Saved(override val result: GameResultEntity) : FinishResult
    data class AlreadyFinished(override val result: GameResultEntity) : FinishResult
}

class GameRepository(
    private val results: GameResultDao,
    private val saved: SavedGameDao,
    private val settings: GameSettingsDao,
    private val database: BattleshipDatabase,
    private val codec: GameSnapshotCodec = GameSnapshotCodec()
) : ResultReader, GamePersistence {
    private val writes = Mutex()

    fun observeResults(): Flow<List<GameResultEntity>> = results.observeAll()
    fun observeSaved(): Flow<SavedGameEntity?> = saved.observeActive()
    override suspend fun getSaved(): SavedGameEntity? = saved.getActive()
    override suspend fun getResult(id: String): GameResultEntity? = results.getById(id)
    override suspend fun best(difficulty: String): GameResultEntity? = results.bestByDifficulty(difficulty)
    override suspend fun allTimeBest(): GameResultEntity? = results.bestOverall()
    suspend fun settings(): GameSettingsEntity = settings.get() ?: GameSettingsEntity()
    fun observeSettings(): Flow<GameSettingsEntity?> = settings.observe()
    suspend fun updateSettings(value: GameSettingsEntity) = settings.upsert(value)

    override suspend fun beginSession(state: GameState) = writes.withLock {
        val entity = state.toEntity()
        database.withTransaction { saved.replaceActive(entity) }
    }

    override suspend fun save(state: GameState): SaveResult = writes.withLock {
        database.withTransaction {
            if (results.getById(state.gameId) != null) return@withTransaction SaveResult.ALREADY_FINISHED
            val active = saved.getActive()
                ?: return@withTransaction SaveResult.NO_ACTIVE_SESSION
            if (active.gameId != state.gameId) return@withTransaction SaveResult.SESSION_MISMATCH
            if (active.revision >= state.revision) return@withTransaction SaveResult.STALE_REVISION
            saved.upsert(state.toEntity())
            SaveResult.SAVED
        }
    }

    suspend fun deleteSaved(gameId: String) = writes.withLock {
        database.withTransaction {
            if (saved.getActive()?.gameId == gameId) saved.delete(gameId)
        }
    }

    override suspend fun finishAndDelete(entity: GameResultEntity): FinishResult = writes.withLock {
        database.withTransaction {
            val existing = results.getById(entity.gameId)
            if (existing != null) {
                saved.delete(entity.gameId)
                return@withTransaction FinishResult.AlreadyFinished(existing)
            }
            val previousBest = results.bestByDifficulty(entity.difficulty)?.score ?: 0
            val completed = entity.copy(isNewRecord = entity.score > previousBest)
            results.insert(completed)
            val persisted = checkNotNull(results.getById(entity.gameId)) {
                "The game result was not persisted"
            }
            saved.delete(entity.gameId)
            if (persisted == completed) FinishResult.Saved(persisted)
            else FinishResult.AlreadyFinished(persisted)
        }
    }

    override fun decodeSnapshot(snapshot: String): SnapshotRead = codec.decode(snapshot)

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
