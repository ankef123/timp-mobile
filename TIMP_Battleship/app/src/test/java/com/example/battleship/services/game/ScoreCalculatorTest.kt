package com.example.battleship.services.game

import com.example.battleship.model.GameOutcome
import com.example.battleship.model.GameStatistics
import org.junit.Assert.assertEquals
import org.junit.Test

class ScoreCalculatorTest {
    @Test
    fun calculatesLastCellAndVictory() {
        val score = ScoreCalculator.calculate(
            GameStatistics(totalShots = 10, hits = 10, misses = 0, sunkShips = 10),
            GameOutcome.VICTORY
        )
        assertEquals(500, score)
    }

    @Test
    fun neverReturnsNegativeScore() {
        assertEquals(0, ScoreCalculator.calculate(
            GameStatistics(totalShots = 20, hits = 0, misses = 20, sunkShips = 0),
            null
        ))
    }
}
