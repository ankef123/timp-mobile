package com.example.battleship.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.battleship.data.database.BattleshipDatabase
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.entity.GameSettingsEntity
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.model.Difficulty
import com.example.battleship.services.game.GameEngine
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
