package com.example.battleship.services.bot

import com.example.battleship.model.*
import com.example.battleship.services.game.GameEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BotTurnRunnerTest {
    @Test
    fun botContinuesAfterHitAndStopsAfterMiss() = runTest {
        val initial = state(listOf(
            ship(1, listOf(Position(0, 0), Position(0, 1))),
            ship(2, listOf(Position(3, 3)))
        ))
        val outcomes = runScenario(initial, listOf(Position(0, 0), Position(5, 5)))
        assertEquals(listOf(ShotResult.HIT, ShotResult.MISS), outcomes.map { it.result })
        assertEquals(GamePhase.PLAYER_TURN, outcomes.last().state.phase)
    }

    @Test
    fun botCanMakeSeveralHitsDuringSameTurn() = runTest {
        val initial = state(listOf(
            ship(1, listOf(Position(0, 0), Position(0, 1), Position(0, 2))),
            ship(2, listOf(Position(3, 3)))
        ))
        val outcomes = runScenario(initial, listOf(Position(0, 0), Position(0, 1), Position(5, 5)))
        assertEquals(listOf(ShotResult.HIT, ShotResult.HIT, ShotResult.MISS), outcomes.map { it.result })
        assertEquals(GamePhase.PLAYER_TURN, outcomes.last().state.phase)
    }

    @Test
    fun sinkingShipDoesNotEndBotTurnWhenOtherShipsRemain() = runTest {
        val initial = state(listOf(
            ship(1, listOf(Position(0, 0))),
            ship(2, listOf(Position(3, 3)))
        ))
        val outcomes = runScenario(initial, listOf(Position(0, 0), Position(5, 5)))
        assertEquals(ShotResult.SUNK, outcomes.first().result)
        assertEquals(ShotResult.MISS, outcomes.last().result)
    }

    @Test
    fun killingLastShipFinishesGame() = runTest {
        val initial = state(listOf(ship(1, listOf(Position(0, 0)))))
        val outcomes = runScenario(initial, listOf(Position(0, 0)))
        assertEquals(GamePhase.FINISHED, outcomes.single().state.phase)
        assertEquals(GameOutcome.DEFEAT, outcomes.single().state.outcome)
    }

    @Test
    fun pauseDuringDelayCancelsPendingShot() = runTest {
        var current = state(listOf(ship(1, listOf(Position(0, 0)))))
        var shots = 0
        val worker = worker({ current }) { shots++; false }
        worker.start(current.gameId)
        runCurrent()
        advanceTimeBy(300)
        current = current.copy(phase = GamePhase.PAUSED, resumedPhase = GamePhase.BOT_TURN)
        worker.cancel()
        advanceUntilIdle()
        assertEquals(0, shots)
    }

    @Test
    fun repeatedResumeRequestsStartOnlyOneWorker() = runTest {
        var current = state(listOf(
            ship(1, listOf(Position(0, 0))),
            ship(2, listOf(Position(3, 3)))
        ))
        var shotCount = 0
        val worker = worker({ current }) { outcome ->
            shotCount++
            current = outcome.state
            current.phase == GamePhase.BOT_TURN
        }
        worker.start(current.gameId)
        worker.start(current.gameId)
        runCurrent()
        advanceUntilIdle()
        assertEquals(1, shotCount)
    }

    @Test
    fun requestDuringPendingSaveIsRunAfterCurrentWorkerCompletes() = runTest {
        val engine = GameEngine()
        var current = state(listOf(ship(1, listOf(Position(0, 0)))))
        val saveFinished = CompletableDeferred<Unit>()
        var shotCount = 0
        val strategy = ScriptedStrategy(listOf(Position(5, 5), Position(6, 6)))
        lateinit var worker: BotTurnWorker
        worker = BotTurnWorker(
            scope = this,
            runner = BotTurnRunner(engine, { strategy }, wait = {}, delayMillis = 0),
            currentState = { current },
            onShot = { outcome ->
                shotCount++
                current = outcome.state
                if (shotCount == 1) saveFinished.await()
                current.phase == GamePhase.BOT_TURN
            }
        )

        worker.start(current.gameId)
        runCurrent()
        assertEquals(1, shotCount)
        assertEquals(GamePhase.PLAYER_TURN, current.phase)

        current = engine.shoot(current, Position(5, 5), byPlayer = true).state
        assertEquals(GamePhase.BOT_TURN, current.phase)
        worker.start(current.gameId)
        saveFinished.complete(Unit)
        advanceUntilIdle()

        assertEquals(2, shotCount)
        assertEquals(GamePhase.PLAYER_TURN, current.phase)
    }

    @Test
    fun cancelledOldSessionCannotShootIntoRestartedGame() = runTest {
        var current = state(listOf(ship(1, listOf(Position(0, 0)))), id = "old")
        val firedFor = mutableListOf<String>()
        val worker = worker({ current }) { outcome ->
            firedFor += outcome.state.gameId
            current = outcome.state
            false
        }
        worker.start("old")
        runCurrent()
        advanceTimeBy(300)
        worker.cancel()
        current = state(listOf(ship(1, listOf(Position(0, 0)))), id = "new")
        worker.start("new")
        runCurrent()
        advanceUntilIdle()
        assertEquals(listOf("new"), firedFor)
    }

    private suspend fun kotlinx.coroutines.test.TestScope.runScenario(
        initial: GameState,
        shots: List<Position>
    ): List<ShotOutcome> {
        var current = initial
        val outcomes = mutableListOf<ShotOutcome>()
        val strategy = ScriptedStrategy(shots)
        val runner = BotTurnRunner(GameEngine(), { strategy })
        runner.run(initial.gameId, { current }) { outcome ->
            outcomes += outcome
            current = outcome.state
            current.phase == GamePhase.BOT_TURN
        }
        advanceUntilIdle()
        return outcomes
    }

    private fun kotlinx.coroutines.test.TestScope.worker(
        currentState: () -> GameState,
        onShot: suspend (ShotOutcome) -> Boolean = { false }
    ) = BotTurnWorker(
        scope = this,
        runner = BotTurnRunner(GameEngine(), { ScriptedStrategy(listOf(Position(0, 0))) }),
        currentState = currentState,
        onShot = onShot
    )

    private fun state(ships: List<Ship>, id: String = "test") = GameState(
        gameId = id,
        playerBoard = Board(ships),
        enemyBoard = Board(emptyList()),
        difficulty = Difficulty.NORMAL,
        phase = GamePhase.BOT_TURN
    )

    private fun ship(id: Int, cells: List<Position>) =
        Ship(id, cells.size, cells.toSet())

    private class ScriptedStrategy(private val shots: List<Position>) : BotStrategy {
        private var index = 0
        override fun chooseShot(knowledge: BotKnowledge): Position? {
            while (index < shots.size) {
                val next = shots[index++]
                if (next in knowledge.unknownCells) return next
            }
            return null
        }
    }
}
