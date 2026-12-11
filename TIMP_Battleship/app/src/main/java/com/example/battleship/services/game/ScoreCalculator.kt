package com.example.battleship.services.game

import com.example.battleship.model.GameOutcome
import com.example.battleship.model.GameStatistics

object ScoreCalculator {
    fun calculate(statistics: GameStatistics, outcome: GameOutcome?): Int =
        (statistics.hits * 10 + statistics.sunkShips * 30 - statistics.misses * 2 +
            if (outcome == GameOutcome.VICTORY) 100 else 0).coerceAtLeast(0)
}
