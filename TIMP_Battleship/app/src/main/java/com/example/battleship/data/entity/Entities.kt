package com.example.battleship.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "game_results", indices = [Index("difficulty"), Index("finishedAt")])
data class GameResultEntity(
    @PrimaryKey val gameId: String,
    val finishedAt: Long,
    val difficulty: String,
    val isVictory: Boolean,
    val score: Int,
    val totalShots: Int,
    val hits: Int,
    val misses: Int,
    val sunkShips: Int,
    val durationMillis: Long,
    val isNewRecord: Boolean = false
)

@Entity(tableName = "saved_games", indices = [Index(value = ["gameId"], unique = true)])
data class SavedGameEntity(
    @PrimaryKey val slot: Int = 1,
    val gameId: String,
    val phase: String,
    val difficulty: String,
    val snapshotJson: String,
    val updatedAt: Long,
    val formatVersion: Int = 2,
    val revision: Long = 0L
)

@Entity(tableName = "game_settings")
data class GameSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val difficulty: String = "NORMAL",
    val placementMode: String = "MANUAL"
)
