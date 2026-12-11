package com.example.battleship.services.bot

import com.example.battleship.model.BotKnowledge
import com.example.battleship.model.Position
import kotlin.random.Random

class RandomBot(private val random: Random = Random.Default) : BotStrategy {
    override fun chooseShot(knowledge: BotKnowledge): Position? =
        knowledge.unknownCells.toList().randomOrNull(random)
}
