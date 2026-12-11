package com.example.battleship.services.bot

import com.example.battleship.model.BotKnowledge
import com.example.battleship.model.Position
import kotlin.random.Random

class SmartBot(private val random: Random = Random.Default) : BotStrategy {
    override fun chooseShot(knowledge: BotKnowledge): Position? {
        val available = knowledge.unknownCells - knowledge.knownEmpty
        if (available.isEmpty()) return knowledge.unknownCells.firstOrNull()

        val unsunkHits = knowledge.hits - knowledge.sunkShips
        val groups = connectedHitGroups(unsunkHits)
        val lineTargets = groups.filter { it.size >= 2 }
            .flatMap(::lineContinuation)
            .filter { it in available }
            .distinct()
        if (lineTargets.isNotEmpty()) return lineTargets.random(random)
        val adjacentTargets = groups.flatMap { group -> group.flatMap { it.neighbors() } }
            .filter { it in available }
            .distinct()
        if (adjacentTargets.isNotEmpty()) return adjacentTargets.random(random)

        val remaining = knowledge.remainingShipSizes.filter { it > 0 }
        val heat = mutableMapOf<Position, Int>()
        for (size in remaining) {
            for (row in 0..9) for (column in 0..9) {
                val start = Position(row, column)
                for (horizontal in listOf(true, false)) {
                    val cells = (0 until size).map { offset ->
                        if (horizontal) Position(row, column + offset) else Position(row + offset, column)
                    }
                    if (cells.all { it in available }) {
                        cells.forEach { heat[it] = (heat[it] ?: 0) + size }
                    }
                }
            }
        }
        val searchPool = if (remaining.any { it > 1 }) {
            available.filter { (it.row + it.column) % 2 == 0 }.ifEmpty { available.toList() }
        } else {
            available.toList()
        }
        val scored = searchPool.maxOfOrNull { heat[it] ?: 0 } ?: 0
        val best = searchPool.filter { (heat[it] ?: 0) == scored }
        return (best.ifEmpty { available.toList() }).randomOrNull(random)
    }

    private fun connectedHitGroups(hits: Set<Position>): List<Set<Position>> {
        val unseen = hits.toMutableSet()
        val groups = mutableListOf<Set<Position>>()
        while (unseen.isNotEmpty()) {
            val group = mutableSetOf<Position>()
            val pending = ArrayDeque<Position>()
            pending.add(unseen.first())
            while (pending.isNotEmpty()) {
                val position = pending.removeFirst()
                if (!unseen.remove(position)) continue
                group.add(position)
                position.neighbors().filter { it in unseen }.forEach(pending::addLast)
            }
            groups += group
        }
        return groups
    }

    private fun lineContinuation(group: Set<Position>): List<Position> {
        if (group.size < 2) return emptyList()
        val sameRow = group.map { it.row }.distinct().size == 1
        val sameColumn = group.map { it.column }.distinct().size == 1
        if (!sameRow && !sameColumn) return emptyList()
        val ordered = if (sameRow) group.sortedBy { it.column } else group.sortedBy { it.row }
        if (ordered.zipWithNext().any { (a, b) ->
                if (sameRow) b.column - a.column != 1 else b.row - a.row != 1
            }) return emptyList()
        return if (sameRow) {
            listOf(
                Position(ordered.first().row, ordered.first().column - 1),
                Position(ordered.last().row, ordered.last().column + 1)
            )
        } else {
            listOf(
                Position(ordered.first().row - 1, ordered.first().column),
                Position(ordered.last().row + 1, ordered.last().column)
            )
        }
    }
}
