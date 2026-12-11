package com.example.battleship.services.bot

import com.example.battleship.model.BotKnowledge
import com.example.battleship.model.Position
import kotlin.random.Random

open class TargetBot(private val random: Random = Random.Default) : BotStrategy {
    override fun chooseShot(knowledge: BotKnowledge): Position? {
        if (knowledge.hits.isNotEmpty()) {
            val target = knowledge.hits
                .flatMap { it.neighbors() }
                .filter { it in knowledge.unknownCells }
                .distinct()
            if (target.isNotEmpty()) return target.random(random)
        }
        return knowledge.unknownCells.toList().randomOrNull(random)
    }
}
