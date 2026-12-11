package com.example.battleship.viewmodel

import android.database.SQLException
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.repository.ResultReader
import com.example.battleship.services.SessionStatisticsService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ResultViewModelTest {
    @Test
    fun resultRemainsLoadingUntilDelayedRepositoryResponseCompletes() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val response = CompletableDeferred<GameResultEntity?>()
            val repository = FakeResultReader(resultResponse = { response.await() })
            val viewModel = ResultViewModel(repository, SessionStatisticsService())

            assertEquals(ResultUiState.Loading, viewModel.uiState.value)
            viewModel.load("game")
            runCurrent()
            assertEquals(ResultUiState.Loading, viewModel.uiState.value)

            response.complete(result("game", 120))
            advanceUntilIdle()

            val success = viewModel.uiState.value as ResultUiState.Success
            assertEquals(120, success.result.score)
            assertEquals(120, success.difficultyBestScore)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun missingResultUsesNotFoundState() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = ResultViewModel(FakeResultReader(), SessionStatisticsService())
            viewModel.load("missing")
            advanceUntilIdle()
            assertEquals(ResultUiState.NotFound, viewModel.uiState.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun databaseFailureUsesErrorState() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeResultReader(resultResponse = { throw SQLException("database unavailable") })
            val viewModel = ResultViewModel(repository, SessionStatisticsService())
            viewModel.load("game")
            advanceUntilIdle()
            assertEquals(ResultUiState.Error, viewModel.uiState.value)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun result(gameId: String, score: Int) = GameResultEntity(
        gameId = gameId,
        finishedAt = 1L,
        difficulty = "NORMAL",
        isVictory = true,
        score = score,
        totalShots = 10,
        hits = 10,
        misses = 0,
        sunkShips = 10,
        durationMillis = 1_000L,
        isNewRecord = true
    )

    private class FakeResultReader(
        private val resultResponse: suspend () -> GameResultEntity? = { null }
    ) : ResultReader {
        override suspend fun getResult(id: String): GameResultEntity? = resultResponse()
        override suspend fun best(difficulty: String): GameResultEntity? = result("best", 120)
        override suspend fun allTimeBest(): GameResultEntity? = result("all-time", 120)

        private fun result(gameId: String, score: Int) = GameResultEntity(
            gameId = gameId,
            finishedAt = 1L,
            difficulty = "NORMAL",
            isVictory = true,
            score = score,
            totalShots = 10,
            hits = 10,
            misses = 0,
            sunkShips = 10,
            durationMillis = 1_000L
        )
    }
}
