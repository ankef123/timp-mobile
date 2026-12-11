package com.example.battleship.viewmodel

import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.entity.SavedGameEntity
import com.example.battleship.data.repository.FinishResult
import com.example.battleship.data.repository.GamePersistence
import com.example.battleship.data.repository.SaveResult
import com.example.battleship.data.repository.SnapshotRead
import com.example.battleship.model.*
import com.example.battleship.services.bot.BotStrategy
import com.example.battleship.services.game.GameEngine
import com.example.battleship.services.game.GameTimer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {
    @Test
    fun playerCanReplyWhileBotSaveIsPendingAndNextBotTurnStillRuns() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val initial = gameState()
            val repository = DelayedBotSavePersistence(initial)
            val viewModel = GameViewModel(
                gameId = initial.gameId,
                repository = repository,
                engine = GameEngine(),
                strategyFor = { ScriptedStrategy(listOf(Position(5, 5), Position(6, 6))) },
                botDelayMillis = 0,
                botWait = {},
                timer = GameTimer { 0L }
            )
            runCurrent()

            viewModel.shoot(Position(1, 1))
            runCurrent()
            assertTrue(repository.botSaveStarted.isCompleted)
            assertEquals(GamePhase.PLAYER_TURN, viewModel.uiState.value.phase)

            viewModel.shoot(Position(2, 2))
            assertEquals(GamePhase.BOT_TURN, viewModel.uiState.value.phase)
            runCurrent()
            repository.releaseBotSave.complete(Unit)
            runCurrent()

            assertEquals(GamePhase.PLAYER_TURN, viewModel.uiState.value.phase)
            assertEquals(CellState.MISS, viewModel.uiState.value.playerBoard[Position(6, 6)].state)
            assertEquals(null, viewModel.uiState.value.saveError)
            assertTrue(repository.savedRevisions.zipWithNext().all { (previous, next) -> next > previous })

            viewModel.pause()
            runCurrent()
            advanceUntilIdle()
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun gameState() = GameState(
        gameId = "game-session",
        playerBoard = Board(listOf(Ship(1, 1, setOf(Position(0, 0))))),
        enemyBoard = Board(listOf(Ship(1, 1, setOf(Position(9, 9))))),
        difficulty = Difficulty.NORMAL,
        phase = GamePhase.PLAYER_TURN
    )

    private class ScriptedStrategy(private val positions: List<Position>) : BotStrategy {
        private var index = 0

        override fun chooseShot(knowledge: BotKnowledge): Position? {
            while (index < positions.size) {
                val next = positions[index++]
                if (next in knowledge.unknownCells) return next
            }
            return null
        }
    }

    private class DelayedBotSavePersistence(private val initial: GameState) : GamePersistence {
        val botSaveStarted = CompletableDeferred<Unit>()
        val releaseBotSave = CompletableDeferred<Unit>()
        val savedRevisions = mutableListOf<Long>()
        private var latestRevision = initial.revision
        private var delayed = false

        override suspend fun getSaved(): SavedGameEntity = SavedGameEntity(
            gameId = initial.gameId,
            phase = initial.phase.name,
            difficulty = initial.difficulty.name,
            snapshotJson = "test",
            updatedAt = 0L
        )

        override suspend fun beginSession(state: GameState) = Unit

        override suspend fun save(state: GameState): SaveResult {
            if (!delayed && state.phase == GamePhase.PLAYER_TURN &&
                state.statistics.totalShots == 1 && state.playerBoard.shots.isNotEmpty()
            ) {
                delayed = true
                botSaveStarted.complete(Unit)
                releaseBotSave.await()
            }
            if (state.revision <= latestRevision) return SaveResult.STALE_REVISION
            latestRevision = state.revision
            savedRevisions += state.revision
            return SaveResult.SAVED
        }

        override suspend fun finishAndDelete(entity: GameResultEntity): FinishResult =
            FinishResult.Saved(entity)

        override fun decodeSnapshot(snapshot: String): SnapshotRead = SnapshotRead.Valid(initial)
    }
}
