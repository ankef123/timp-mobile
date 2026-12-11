package com.example.battleship.services.bot

import com.example.battleship.model.BotKnowledge
import com.example.battleship.model.Position
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetBotTest {
    @Test
    fun targetsAdjacentToKnownHit() {
        val hit = Position(4, 4)
        val unknown = setOf(Position(4, 3), Position(4, 5), Position(3, 4))
        val choice = TargetBot(kotlin.random.Random(1)).chooseShot(
            BotKnowledge(unknown, unknown, setOf(hit), emptySet(), emptySet(), listOf(2))
        )
        assertTrue(choice in unknown)
    }
}
