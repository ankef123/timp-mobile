package com.example.battleship.data.dao

import androidx.room.*
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.entity.GameSettingsEntity
import com.example.battleship.data.entity.SavedGameEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GameResultDao {
    @Query("SELECT * FROM game_results ORDER BY finishedAt DESC")
    fun observeAll(): Flow<List<GameResultEntity>>
    @Query("SELECT * FROM game_results WHERE gameId = :gameId")
    suspend fun getById(gameId: String): GameResultEntity?
    @Query("SELECT * FROM game_results WHERE difficulty = :difficulty ORDER BY score DESC LIMIT 1")
    suspend fun bestByDifficulty(difficulty: String): GameResultEntity?
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: GameResultEntity): Long
}

@Dao
interface SavedGameDao {
    @Query("SELECT * FROM saved_games LIMIT 1")
    suspend fun getActive(): SavedGameEntity?
    @Query("SELECT * FROM saved_games LIMIT 1")
    fun observeActive(): Flow<SavedGameEntity?>
    @Upsert
    suspend fun upsert(entity: SavedGameEntity)
    @Query("DELETE FROM saved_games WHERE gameId = :gameId")
    suspend fun delete(gameId: String)
}

@Dao
interface GameSettingsDao {
    @Query("SELECT * FROM game_settings WHERE id = 1")
    suspend fun get(): GameSettingsEntity?
    @Upsert
    suspend fun upsert(entity: GameSettingsEntity)
}
