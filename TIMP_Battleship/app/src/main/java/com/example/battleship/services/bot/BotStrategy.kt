package com.example.battleship.services.bot

import com.example.battleship.model.BotKnowledge
import com.example.battleship.model.Position

interface BotStrategy {
    fun chooseShot(knowledge: BotKnowledge): Position?
}
