package com.example.battleship.services.game

import com.example.battleship.model.Position
import com.example.battleship.model.ShipOrientation
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class ShipPlacementServiceTest {
    private val service = ShipPlacementService(Random(42))

    @Test
    fun generatedFleetHasTenShipsAndTwentyCells() {
        val fleet = service.generateFleet()
        assertEquals(10, fleet.size)
        assertEquals(20, fleet.sumOf { it.positions.size })
        assertTrue(service.isComplete(fleet))
    }

    @Test
    fun rejectsOutsidePlacement() {
        assertNotNull(service.validatePlacement(emptyList(), 4, Position(9, 8), ShipOrientation.HORIZONTAL))
    }

    @Test
    fun rejectsAdjacentShips() {
        val ship = service.place(emptyList(), 1, Position(5, 5), ShipOrientation.HORIZONTAL)!!
        assertNotNull(service.validatePlacement(listOf(ship), 1, Position(6, 6), ShipOrientation.HORIZONTAL))
    }
}
