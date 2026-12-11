package com.example.battleship.services.bot

import com.example.battleship.model.*
import org.junit.Assert.*
import org.junit.Test

class RandomBotTest {
    @Test
    fun neverSelectsShotOrKnownEmptyCell() {
        val available = setOf(Position(0, 0), Position(0, 1))
        val knowledge = BotKnowledge(
            unknownCells = available + Position(1, 0),
            shots = setOf(Position(2, 2)),
            hits = emptySet(),
            sunkShips = emptySet(),
            knownEmpty = setOf(Position(1, 0)),
            remainingShipSizes = listOf(1)
        )
        val shot = RandomBot(kotlin.random.Random(1)).chooseShot(knowledge)
        assertTrue(shot in available)
    }
}
