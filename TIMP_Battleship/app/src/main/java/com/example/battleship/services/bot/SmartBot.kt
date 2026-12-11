package com.example.battleship.services.bot

import com.example.battleship.model.BotKnowledge
import com.example.battleship.model.Position
import kotlin.random.Random

class SmartBot(private val random: Random = Random.Default) : BotStrategy {
    override fun chooseShot(knowledge: BotKnowledge): Position? {
        val unsunkHits = knowledge.hits.filter { it !in knowledge.sunkShips }
        if (unsunkHits.size >= 2) {
            val line = unsunkHits.groupBy { it.row }.filterValues { it.size >= 2 }.keys.firstOrNull()?.let { row ->
                unsunkHits.filter { it.row == row }.sortedBy { it.column }
            } ?: unsunkHits.groupBy { it.column }.filterValues { it.size >= 2 }.keys.firstOrNull()?.let { column ->
                unsunkHits.filter { it.column == column }.sortedBy { it.row }
            }
            line?.let {
                val horizontal = it.first().row == it.last().row
                val ordered = it.sortedBy { p -> if (horizontal) p.column else p.row }
                val candidates = if (horizontal)
                    listOf(Position(ordered.first().row, ordered.first().column - 1),
                        Position(ordered.last().row, ordered.last().column + 1))
                else listOf(Position(ordered.first().row - 1, ordered.first().column),
                    Position(ordered.last().row + 1, ordered.last().column))
                candidates.filter { p -> p in knowledge.unknownCells }.randomOrNull(random)?.let { return it }
            }
        }
        if (unsunkHits.isNotEmpty()) {
            val adjacent = unsunkHits.flatMap { it.neighbors() }.distinct()
                .filter { it in knowledge.unknownCells }
            if (adjacent.isNotEmpty()) return adjacent.random(random)
        }
        val remaining = knowledge.remainingShipSizes
        val candidates = knowledge.unknownCells.filter { position ->
            val parity = (position.row + position.column) % 2 == 0
            remaining.any { size -> size == 1 } || parity
        }
        val pool = candidates.ifEmpty { knowledge.unknownCells.toList() }
        return pool.randomOrNull(random)
    }
}
