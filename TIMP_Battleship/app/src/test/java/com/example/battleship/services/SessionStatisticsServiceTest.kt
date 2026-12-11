package com.example.battleship.services

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionStatisticsServiceTest {
    @Test
    fun sessionBestIsMonotonicAndStartsEmpty() {
        val statistics = SessionStatisticsService()

        assertEquals(0, statistics.bestScore.value)
        statistics.record(120)
        statistics.record(80)
        statistics.record(350)

        assertEquals(350, statistics.bestScore.value)
    }
}
