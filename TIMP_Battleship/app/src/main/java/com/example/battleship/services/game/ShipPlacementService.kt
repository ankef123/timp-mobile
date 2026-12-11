package com.example.battleship.services.game

import com.example.battleship.model.Position
import com.example.battleship.model.Ship
import com.example.battleship.model.ShipOrientation
import kotlin.random.Random

class ShipPlacementService(private val random: Random = Random.Default) {
    val fleetSizes = listOf(4, 3, 3, 2, 2, 2, 1, 1, 1, 1)

    fun validatePlacement(
        ships: List<Ship>,
        size: Int,
        position: Position,
        orientation: ShipOrientation
    ): String? {
        if (ships.count { it.size == size } >= countForSize(size)) {
            return "Корабль такого размера уже размещён"
        }
        val positions = positionsFor(position, size, orientation) ?: return "Корабль выходит за границы поля"
        if (ships.any { ship -> positions.any { it in ship.positions } || positions.any { p ->
                ship.positions.any { s -> kotlin.math.abs(p.row - s.row) <= 1 && kotlin.math.abs(p.column - s.column) <= 1 }
            } }) return "Корабли не должны соприкасаться"
        return null
    }

    fun place(ships: List<Ship>, size: Int, position: Position, orientation: ShipOrientation): Ship? {
        val positions = positionsFor(position, size, orientation) ?: return null
        if (validatePlacement(ships, size, position, orientation) != null) return null
        val id = (ships.maxOfOrNull { it.id } ?: -1) + 1
        return Ship(id, size, positions.toSet())
    }

    fun removeShip(ships: List<Ship>, position: Position): List<Ship> =
        ships.filter { position !in it.positions }

    fun isComplete(ships: List<Ship>): Boolean =
        ships.size == 10 &&
            ships.map { it.size }.sorted() == fleetSizes.sorted() &&
            ships.all { it.positions.size == it.size } &&
            ships.none { first ->
                ships.filter { it.id != first.id }.any { second ->
                    first.positions.any { p -> second.positions.any { s ->
                        kotlin.math.abs(p.row - s.row) <= 1 && kotlin.math.abs(p.column - s.column) <= 1
                    } }
                }
            }

    fun generateFleet(maxAttempts: Int = 200): List<Ship> {
        repeat(maxAttempts) {
            val ships = mutableListOf<Ship>()
            var id = 0
            var ok = true
            for (size in fleetSizes) {
                var placed = false
                repeat(100) {
                    if (placed) return@repeat
                    val horizontal = random.nextBoolean()
                    val start = Position(random.nextInt(10), random.nextInt(10))
                    val positions = positionsFor(start, size, if (horizontal) ShipOrientation.HORIZONTAL else ShipOrientation.VERTICAL)
                    if (positions != null && ships.none { ship ->
                            positions.any { p -> ship.positions.any { s ->
                                kotlin.math.abs(p.row - s.row) <= 1 && kotlin.math.abs(p.column - s.column) <= 1
                            } }
                        }) {
                        ships += Ship(id++, size, positions.toSet())
                        placed = true
                    }
                }
                if (!placed) ok = false
                if (!ok) return@repeat
            }
            if (ok && isComplete(ships)) return ships
        }
        return generateFleetBacktracking()
    }

    private fun generateFleetBacktracking(): List<Ship> {
        val ships = mutableListOf<Ship>()
        fun placeNext(index: Int): Boolean {
            if (index == fleetSizes.size) return true
            val size = fleetSizes[index]
            val candidates = mutableListOf<Set<Position>>()
            for (row in 0..9) for (column in 0..9) for (orientation in ShipOrientation.entries) {
                positionsFor(Position(row, column), size, orientation)?.let { candidates += it.toSet() }
            }
            candidates.shuffle(random)
            for (candidate in candidates) {
                val collides = ships.any { ship ->
                    candidate.any { p ->
                        ship.positions.any { s ->
                            kotlin.math.abs(p.row - s.row) <= 1 &&
                                kotlin.math.abs(p.column - s.column) <= 1
                        }
                    }
                }
                if (!collides) {
                    ships += Ship(index, size, candidate)
                    if (placeNext(index + 1)) return true
                    ships.removeAt(ships.lastIndex)
                }
            }
            return false
        }
        return if (placeNext(0)) ships else emptyList()
    }

    fun positionsFor(position: Position, size: Int, orientation: ShipOrientation): List<Position>? {
        val positions = (0 until size).map { offset ->
            if (orientation == ShipOrientation.HORIZONTAL) Position(position.row, position.column + offset)
            else Position(position.row + offset, position.column)
        }
        return if (positions.all { it.row in 0..9 && it.column in 0..9 }) positions else null
    }

    fun countForSize(size: Int): Int = when (size) { 4 -> 1; 3 -> 2; 2 -> 3; 1 -> 4; else -> 0 }
}
