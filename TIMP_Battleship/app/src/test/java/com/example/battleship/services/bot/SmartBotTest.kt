package com.example.battleship.services.bot

import com.example.battleship.model.*
import org.junit.Assert.*
import org.junit.Test

class SmartBotTest {
    @Test
    fun continuesAConnectedLineWithoutCombiningSeparateHitGroups() {
        val firstGroup = setOf(Position(4, 2), Position(4, 3))
        val secondGroup = setOf(Position(4, 7))
        val unknown = (0..9).flatMap { r -> (0..9).map { c -> Position(r, c) } }
            .toSet() - firstGroup - secondGroup
        val shot = SmartBot(kotlin.random.Random(2)).chooseShot(
            BotKnowledge(
                unknownCells = unknown,
                shots = firstGroup + secondGroup,
                hits = firstGroup + secondGroup,
                sunkShips = emptySet(),
                knownEmpty = emptySet(),
                remainingShipSizes = listOf(3, 2)
            )
        )
        assertTrue(shot == Position(4, 1) || shot == Position(4, 4))
    }

    @Test
    fun fallsBackToAnyAvailableCellForSingleDeckShips() {
        val onlyCell = Position(9, 9)
        val shot = SmartBot(kotlin.random.Random(1)).chooseShot(
            BotKnowledge(
                unknownCells = setOf(onlyCell),
                shots = emptySet(),
                hits = emptySet(),
                sunkShips = emptySet(),
                knownEmpty = emptySet(),
                remainingShipSizes = listOf(1)
            )
        )
        assertEquals(onlyCell, shot)
    }
}
