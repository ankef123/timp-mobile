package com.example.battleship.services.game

import com.example.battleship.model.*
import org.junit.Assert.*
import org.junit.Test

class GameEngineTest {
    private val engine = GameEngine()
    private val playerShip = Ship(1, 1, setOf(Position(0, 0)))
    private val enemyShip = Ship(1, 1, setOf(Position(9, 9)))

    private fun state(phase: GamePhase = GamePhase.PLAYER_TURN) = GameState(
        gameId = "engine-test",
        playerBoard = Board(listOf(playerShip)),
        enemyBoard = Board(listOf(enemyShip)),
        difficulty = Difficulty.EASY,
        phase = phase
    )

    @Test
    fun playerHitSinksShipAndWinsWithCorrectStatistics() {
        val outcome = engine.shoot(state(), Position(9, 9), byPlayer = true)
        assertTrue(outcome.isValid)
        assertEquals(ShotResult.SUNK, outcome.result)
        assertEquals(GamePhase.FINISHED, outcome.state.phase)
        assertEquals(GameOutcome.VICTORY, outcome.state.outcome)
        assertEquals(GameStatistics(totalShots = 1, hits = 1, misses = 0, sunkShips = 1), outcome.state.statistics)
    }

    @Test
    fun playerMissPassesTurnAndRepeatShotDoesNotMutateState() {
        val first = engine.shoot(state(), Position(0, 1), byPlayer = true)
        assertEquals(ShotResult.MISS, first.result)
        assertEquals(GamePhase.BOT_TURN, first.state.phase)
        val nextPlayerTurn = first.state.copy(
            phase = GamePhase.PLAYER_TURN,
            enemyBoard = first.state.enemyBoard.copy(shots = first.state.enemyBoard.shots + Position(0, 1))
        )
        val repeated = engine.shoot(nextPlayerTurn, Position(0, 1), byPlayer = true)
        assertFalse(repeated.isValid)
        assertEquals(nextPlayerTurn, repeated.state)
    }

    @Test
    fun botHitKeepsBotTurnAndMissReturnsTurnToPlayer() {
        val hit = engine.shoot(state(GamePhase.BOT_TURN), Position(0, 0), byPlayer = false)
        assertEquals(ShotResult.SUNK, hit.result)
        assertEquals(GamePhase.FINISHED, hit.state.phase)

        val nonterminal = state(GamePhase.BOT_TURN).copy(
            playerBoard = Board(
                listOf(
                    playerShip.copy(positions = setOf(Position(0, 0), Position(0, 1)), size = 2),
                    Ship(2, 1, setOf(Position(3, 3)))
                )
            )
        )
        val nonterminalHit = engine.shoot(nonterminal, Position(0, 0), byPlayer = false)
        assertEquals(GamePhase.BOT_TURN, nonterminalHit.state.phase)
        val miss = engine.shoot(nonterminalHit.state, Position(5, 5), byPlayer = false)
        assertEquals(GamePhase.PLAYER_TURN, miss.state.phase)
    }

    @Test
    fun rejectsOutOfBoundsWrongTurnAndEmptyEnemyFleetCannotFinish() {
        val initial = state()
        assertFalse(engine.shoot(initial, Position(10, 0), byPlayer = true).isValid)
        assertFalse(engine.shoot(initial, Position(0, 0), byPlayer = false).isValid)
        val empty = initial.copy(enemyBoard = Board())
        assertFalse(engine.isGameFinished(empty))
    }
}
