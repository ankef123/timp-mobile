package com.example.battleship.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.battleship.data.database.BattleshipDatabase
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.entity.GameSettingsEntity
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.data.repository.FinishResult
import com.example.battleship.data.repository.SaveResult
import com.example.battleship.model.Difficulty
import com.example.battleship.services.game.GameEngine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameRepositoryTest {
    private lateinit var database: BattleshipDatabase
    private lateinit var repository: GameRepository

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, BattleshipDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = GameRepository(
            database.resultDao(),
            database.savedGameDao(),
            database.settingsDao(),
            database
        )
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun beginningSessionReplacesDraftAndFinishingAtomicallyRemovesIt() = runBlocking {
        val engine = GameEngine()
        val first = engine.createPlacementGame("first", Difficulty.EASY)
        val next = engine.createPlacementGame("next", Difficulty.HARD)
        repository.beginSession(first)
        repository.beginSession(next)

        assertEquals("next", repository.getSaved()?.gameId)

        repository.finishAndDelete(result("next"))

        assertNull(repository.getSaved())
        assertNotNull(repository.getResult("next"))
    }

    @Test
    fun gameplaySettingsSurviveRepositoryReads() = runBlocking {
        repository.updateSettings(GameSettingsEntity(difficulty = "HARD", placementMode = "RANDOM"))

        assertEquals("HARD", repository.settings().difficulty)
        assertEquals("RANDOM", repository.settings().placementMode)
    }

    @Test
    fun staleSnapshotAndWrongSessionAreExplicitlyRejected() = runBlocking {
        val engine = GameEngine()
        val first = engine.createPlacementGame("first", Difficulty.EASY)
        repository.beginSession(first)

        val latest = first.copy(revision = 3, activeDurationMillis = 300L)
        assertEquals(SaveResult.SAVED, repository.save(latest))
        assertEquals(
            SaveResult.STALE_REVISION,
            repository.save(first.copy(revision = 2, activeDurationMillis = 200L))
        )
        assertEquals(
            SaveResult.SESSION_MISMATCH,
            repository.save(engine.createPlacementGame("other", Difficulty.HARD).copy(revision = 4))
        )

        val restored = repository.decodeSnapshot(repository.getSaved()!!.snapshotJson)
        assertEquals(300L, (restored as com.example.battleship.data.repository.SnapshotRead.Valid).state.activeDurationMillis)
    }

    @Test
    fun completionIsIdempotentAndDoesNotRecreateDraft() = runBlocking {
        val state = GameEngine().createPlacementGame("finished", Difficulty.HARD)
        repository.beginSession(state)

        val first = repository.finishAndDelete(result("finished"))
        assertTrue(first is FinishResult.Saved)
        assertTrue(first.result.isNewRecord)
        assertNull(repository.getSaved())
        assertEquals(SaveResult.ALREADY_FINISHED, repository.save(state.copy(revision = 1)))

        val repeated = repository.finishAndDelete(result("finished").copy(score = 500))
        assertTrue(repeated is FinishResult.AlreadyFinished)
        assertEquals(100, repository.getResult("finished")?.score)
        assertNull(repository.getSaved())
    }

    @Test
    fun tiedTimestampDoesNotMakeAnEqualScoreNewRecord() = runBlocking {
        repository.beginSession(GameEngine().createPlacementGame("first", Difficulty.NORMAL))
        assertTrue(repository.finishAndDelete(result("first").copy(difficulty = "NORMAL")) is FinishResult.Saved)

        repository.beginSession(GameEngine().createPlacementGame("second", Difficulty.NORMAL))
        val second = repository.finishAndDelete(result("second").copy(difficulty = "NORMAL"))

        assertFalse(second.result.isNewRecord)
    }

    @Test
    fun storedRecordFlagDoesNotChangeWhenLaterGamesSetHigherScores() = runBlocking {
        repository.beginSession(GameEngine().createPlacementGame("earlier", Difficulty.NORMAL))
        val earlier = repository.finishAndDelete(
            result("earlier").copy(difficulty = "NORMAL", score = 200, finishedAt = 1L)
        )
        repository.beginSession(GameEngine().createPlacementGame("later", Difficulty.NORMAL))
        val later = repository.finishAndDelete(
            result("later").copy(difficulty = "NORMAL", score = 400, finishedAt = 1L)
        )

        assertTrue(earlier.result.isNewRecord)
        assertTrue(later.result.isNewRecord)
        assertTrue(repository.getResult("earlier")!!.isNewRecord)
    }

    private fun result(gameId: String) = GameResultEntity(
        gameId = gameId,
        finishedAt = 1L,
        difficulty = "HARD",
        isVictory = true,
        score = 100,
        totalShots = 10,
        hits = 10,
        misses = 0,
        sunkShips = 10,
        durationMillis = 1_000L
    )
}
