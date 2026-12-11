package com.example.battleship.services.game

import org.junit.Assert.assertEquals
import org.junit.Test

class GameTimerTest {
    @Test
    fun onlyCountsRunningSegmentsAndRestoresAccumulatedTime() {
        var clock = 1_000L
        val timer = GameTimer { clock }
        timer.restore(700L)
        timer.start()
        clock += 300L
        timer.pause()
        clock += 5_000L
        assertEquals(1_000L, timer.durationMillis())
        timer.start()
        clock += 200L
        assertEquals(1_200L, timer.durationMillis())
    }

    @Test
    fun repeatedStartAndPauseDoNotDoubleCount() {
        var clock = 0L
        val timer = GameTimer { clock }
        timer.start()
        timer.start()
        clock = 500
        timer.pause()
        timer.pause()
        assertEquals(500L, timer.durationMillis())
    }
}
