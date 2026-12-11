package com.example.battleship.viewmodel

import com.example.battleship.model.Board
import com.example.battleship.model.Position
import com.example.battleship.model.Ship
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardUiStateTest {
    private val ship = Ship(1, 2, setOf(Position(0, 0), Position(0, 1)))

    @Test
    fun hiddenBoardDoesNotExposeUnhitShipAndKeepsShotAvailability() {
        val board = Board(listOf(ship), shots = setOf(Position(1, 1)))

        val ui = BoardUiState.from(board, revealShips = false, allowShots = true)

        assertEquals(CellState.UNKNOWN, ui[Position(0, 0)].state)
        assertTrue(ui[Position(0, 0)].enabled)
        assertEquals(CellState.MISS, ui[Position(1, 1)].state)
        assertFalse(ui[Position(1, 1)].enabled)
    }

    @Test
    fun revealedBoardDisplaysShipAndDamageState() {
        val damaged = ship.copy(hits = setOf(Position(0, 0)))

        val ui = BoardUiState.from(Board(listOf(damaged), shots = damaged.hits), revealShips = true)

        assertEquals(CellState.HIT, ui[Position(0, 0)].state)
        assertEquals(CellState.SHIP, ui[Position(0, 1)].state)
    }
}
