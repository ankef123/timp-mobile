package com.example.battleship.viewmodel

import com.example.battleship.data.entity.GameResultEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class StatisticsSummaryTest {
    @Test
    fun emptyHistoryHasFiniteZeroAggregates() {
        val summary = summarizeResults(emptyList())

        assertEquals(0, summary.games)
        assertEquals(0, summary.winRate)
        assertEquals(0f, summary.averageAccuracy)
        assertEquals(0, summary.bestScore)
    }

    @Test
    fun aggregatesRespectDifficultyFilteredInputAndZeroShotGames() {
        val results = listOf(
            result("win", victory = true, shots = 4, hits = 3, score = 200),
            result("loss", victory = false, shots = 0, hits = 0, score = 10)
        )

        val summary = summarizeResults(results)

        assertEquals(2, summary.games)
        assertEquals(1, summary.victories)
        assertEquals(1, summary.losses)
        assertEquals(50, summary.winRate)
        assertEquals(37.5f, summary.averageAccuracy, 0.001f)
        assertEquals(200, summary.bestScore)
    }

    private fun result(id: String, victory: Boolean, shots: Int, hits: Int, score: Int) =
        GameResultEntity(
            gameId = id,
            finishedAt = 0,
            difficulty = "NORMAL",
            isVictory = victory,
            score = score,
            totalShots = shots,
            hits = hits,
            misses = shots - hits,
            sunkShips = 0,
            durationMillis = 0
        )
}
