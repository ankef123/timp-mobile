package com.example.battleship.data.repository

import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.entity.SavedGameEntity
import com.example.battleship.model.GameState

interface GamePersistence {
    suspend fun getSaved(): SavedGameEntity?
    suspend fun beginSession(state: GameState)
    suspend fun save(state: GameState): SaveResult
    suspend fun finishAndDelete(entity: GameResultEntity): FinishResult
    fun decodeSnapshot(snapshot: String): SnapshotRead
}
