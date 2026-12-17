package com.example.battleship.ui

import com.example.battleship.model.Board
import com.example.battleship.model.Position
import com.example.battleship.model.Ship
import com.example.battleship.viewmodel.BoardUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BoardUiStateTest {
    @Test
    fun hiddenBoardExposesOnlySunkShips() {
        val afloat = Ship(1, 2, setOf(Position(0, 0), Position(0, 1)), hits = setOf(Position(0, 0)))
        val sunk = Ship(2, 1, setOf(Position(5, 5)), hits = setOf(Position(5, 5)))

        val board = BoardUiState.from(Board(listOf(afloat, sunk)), revealShips = false)

        assertEquals(1, board.visibleShips.size)
        assertEquals(sunk.positions, board.visibleShips.single().positions)
        assertFalse(board.cells.any { it.position in afloat.positions && it.state.name == "SHIP" })
    }

    @Test
    fun ownBoardIncludesFleetAndOrientation() {
        val ship = Ship(1, 2, setOf(Position(2, 3), Position(3, 3)))

        val board = BoardUiState.from(Board(listOf(ship)), revealShips = true)

        assertEquals(1, board.visibleShips.size)
        assertFalse(board.visibleShips.single().horizontal)
    }
}
