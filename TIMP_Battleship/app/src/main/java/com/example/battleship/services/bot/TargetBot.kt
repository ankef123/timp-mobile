package com.example.battleship.services.bot

import com.example.battleship.model.BotKnowledge
import com.example.battleship.model.Position
import kotlin.random.Random

open class TargetBot(private val random: Random = Random.Default) : BotStrategy {
    override fun chooseShot(knowledge: BotKnowledge): Position? {
        val available = knowledge.unknownCells - knowledge.knownEmpty
        val unsunkHits = knowledge.hits - knowledge.sunkShips
        if (unsunkHits.isNotEmpty()) {
            val target = unsunkHits
                .flatMap { it.neighbors() }
                .filter { it in available }
                .distinct()
            if (target.isNotEmpty()) return target.random(random)
        }
        return available.toList().randomOrNull(random)
    }
}
