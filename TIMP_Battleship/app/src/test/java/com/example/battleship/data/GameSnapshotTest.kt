package com.example.battleship.data

import com.example.battleship.data.repository.GameSnapshotCodec
import com.example.battleship.data.repository.SnapshotRead
import com.example.battleship.model.*
import com.example.battleship.services.game.ShipPlacementService
import org.junit.Assert.*
import org.junit.Test

class GameSnapshotTest {
    private val placement = ShipPlacementService(kotlin.random.Random(2))
    private val codec = GameSnapshotCodec(placement)

    @Test
    fun roundTripsPausedBotTurnAndFullBoards() {
        val playerFleet = placement.generateFleet()
        val enemyFleet = placement.generateFleet()
        val playerHit = playerFleet.first().positions.first()
        val enemyHit = enemyFleet.first().positions.first()
        val enemyMiss = (0..9).asSequence()
            .flatMap { row -> (0..9).asSequence().map { column -> Position(row, column) } }
            .first { position -> enemyFleet.none { position in it.positions } }
        val state = GameState(
            gameId = "game-1",
            playerBoard = Board(
                playerFleet.map { ship ->
                    if (ship.positions.contains(playerHit)) ship.copy(hits = setOf(playerHit)) else ship
                },
                shots = setOf(playerHit)
            ),
            enemyBoard = Board(
                enemyFleet.map { ship ->
                    if (ship.positions.contains(enemyHit)) ship.copy(hits = setOf(enemyHit)) else ship
                },
                shots = setOf(enemyHit, enemyMiss)
            ),
            difficulty = Difficulty.HARD,
            phase = GamePhase.PAUSED,
            statistics = GameStatistics(totalShots = 2, hits = 1, misses = 1),
            activeDurationMillis = 1234,
            resumedPhase = GamePhase.BOT_TURN,
            revision = 7
        )
        val decoded = codec.decode(codec.encode(state))
        assertTrue(decoded is SnapshotRead.Valid)
        assertEquals(state, (decoded as SnapshotRead.Valid).state)
    }

    @Test
    fun roundTripsPartialPlacementAndItsSelectedContinuationPhase() {
        val partial = Ship(0, 2, setOf(Position(1, 1), Position(1, 2)))
        val state = GameState(
            gameId = "placement-1",
            playerBoard = Board(listOf(partial)),
            enemyBoard = Board(),
            difficulty = Difficulty.NORMAL,
            phase = GamePhase.PLACEMENT
        )
        assertEquals(state, (codec.decode(codec.encode(state)) as SnapshotRead.Valid).state)
    }

    @Test
    fun rejectsInvalidFleetAndCoordinates() {
        val invalid = GameState(
            gameId = "invalid",
            playerBoard = Board(listOf(Ship(0, 1, setOf(Position(12, 3))))),
            enemyBoard = Board(),
            difficulty = Difficulty.EASY,
            phase = GamePhase.PLACEMENT
        )
        assertEquals(SnapshotRead.Invalid, codec.decode(codec.encode(invalid)))
    }

    @Test
    fun rejectsUnsupportedVersion() {
        val state = GameState("version", Board(), Board(), Difficulty.EASY, GamePhase.PLACEMENT)
        val encoded = codec.encode(state).replace("\"version\":2", "\"version\":99")
        assertEquals(SnapshotRead.UnsupportedVersion, codec.decode(encoded))
    }
}
