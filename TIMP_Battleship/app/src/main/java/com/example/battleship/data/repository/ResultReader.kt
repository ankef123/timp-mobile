package com.example.battleship.data.repository

import com.example.battleship.data.entity.GameResultEntity

interface ResultReader {
    suspend fun getResult(id: String): GameResultEntity?
    suspend fun best(difficulty: String): GameResultEntity?
    suspend fun allTimeBest(): GameResultEntity?
}
