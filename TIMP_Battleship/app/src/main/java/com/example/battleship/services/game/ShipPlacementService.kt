package com.example.battleship.services.game

import com.example.battleship.model.Position
import com.example.battleship.model.Ship
import com.example.battleship.model.ShipOrientation
import kotlin.random.Random

enum class PlacementError { INVALID_SIZE, INVALID_FLEET, DUPLICATE_SIZE, OUT_OF_BOUNDS, TOUCHING }

class ShipPlacementService(private val random: Random = Random.Default) {
    val fleetSizes = listOf(4, 3, 3, 2, 2, 2, 1, 1, 1, 1)

    fun isValidPartialFleet(ships: List<Ship>, allowHits: Boolean = false): Boolean {
        if (ships.map { it.id }.toSet().size != ships.size) return false
        if (ships.any { ship ->
                ship.id < 0 ||
                    ship.size !in 1..4 ||
                    ship.positions.size != ship.size ||
                    ship.positions.any { it.row !in 0..9 || it.column !in 0..9 } ||
                    (!allowHits && ship.hits.isNotEmpty()) ||
                    !ship.positions.containsAll(ship.hits) ||
                    !isStraightContiguous(ship.positions)
            }) return false
        if (fleetSizes.distinct().any { size -> ships.count { it.size == size } > countForSize(size) }) return false
        return ships.none { first ->
            ships.any { second ->
                first.id != second.id && first.positions.any { p ->
                    second.positions.any { s ->
                        kotlin.math.abs(p.row - s.row) <= 1 &&
                            kotlin.math.abs(p.column - s.column) <= 1
                    }
                }
            }
        }
    }

    fun isValidFleet(ships: List<Ship>, allowHits: Boolean = true): Boolean =
        ships.size == 10 &&
            ships.sumOf { it.positions.size } == 20 &&
            ships.map { it.size }.sorted() == fleetSizes.sorted() &&
            isValidPartialFleet(ships, allowHits)

    fun validatePlacement(
        ships: List<Ship>,
        size: Int,
        position: Position,
        orientation: ShipOrientation
    ): PlacementError? {
        if (size !in 1..4 || countForSize(size) == 0) return PlacementError.INVALID_SIZE
        if (!isValidPartialFleet(ships)) return PlacementError.INVALID_FLEET
        if (ships.count { it.size == size } >= countForSize(size)) {
            return PlacementError.DUPLICATE_SIZE
        }
        val positions = positionsFor(position, size, orientation) ?: return PlacementError.OUT_OF_BOUNDS
        if (ships.any { ship -> positions.any { it in ship.positions } || positions.any { p ->
                ship.positions.any { s -> kotlin.math.abs(p.row - s.row) <= 1 && kotlin.math.abs(p.column - s.column) <= 1 }
            } }) return PlacementError.TOUCHING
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

    fun isComplete(ships: List<Ship>): Boolean = isValidFleet(ships, allowHits = false)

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
        return generateFleetBacktracking().also {
            check(isComplete(it)) { "Unable to generate a valid fleet" }
        }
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
        if (size !in 1..4) return null
        val positions = (0 until size).map { offset ->
            if (orientation == ShipOrientation.HORIZONTAL) Position(position.row, position.column + offset)
            else Position(position.row + offset, position.column)
        }
        return if (positions.all { it.row in 0..9 && it.column in 0..9 }) positions else null
    }

    fun countForSize(size: Int): Int = when (size) { 4 -> 1; 3 -> 2; 2 -> 3; 1 -> 4; else -> 0 }

    private fun isStraightContiguous(positions: Set<Position>): Boolean {
        if (positions.isEmpty()) return false
        if (positions.size == 1) return true
        val sameRow = positions.map { it.row }.distinct().size == 1
        val sameColumn = positions.map { it.column }.distinct().size == 1
        if (!sameRow && !sameColumn) return false
        val coordinates = if (sameRow) positions.map { it.column } else positions.map { it.row }
        return coordinates.max() - coordinates.min() + 1 == positions.size
    }
}
