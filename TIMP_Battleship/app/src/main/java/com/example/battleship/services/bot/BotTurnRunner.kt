package com.example.battleship.services.bot

import com.example.battleship.model.*
import com.example.battleship.services.game.GameEngine
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class BotTurnRunner(
    private val engine: GameEngine,
    private val strategyFor: (Difficulty) -> BotStrategy = ::defaultStrategy,
    private val wait: suspend (Long) -> Unit = { delay(it) },
    private val delayMillis: Long = 650L
) {
    suspend fun run(
        sessionId: String,
        currentState: () -> GameState?,
        onShot: suspend (ShotOutcome) -> Boolean
    ) {
        while (currentCoroutineContext().isActive) {
            val before = currentState() ?: return
            if (before.gameId != sessionId || before.phase != GamePhase.BOT_TURN) return

            wait(delayMillis)
            currentCoroutineContext().ensureActive()

            val current = currentState() ?: return
            if (current.gameId != sessionId || current.phase != GamePhase.BOT_TURN) return
            val position = strategyFor(current.difficulty).chooseShot(current.knowledge()) ?: return
            val outcome = engine.shoot(current, position, byPlayer = false)
            if (!outcome.isValid || !onShot(outcome)) return
            if (outcome.state.gameId != sessionId || outcome.state.phase != GamePhase.BOT_TURN) return
        }
    }

    private fun GameState.knowledge(): BotKnowledge {
        val all = (0..9).flatMap { row -> (0..9).map { column -> Position(row, column) } }
        val sunk = playerBoard.ships.filter { it.isSunk }.flatMap { it.positions }.toSet()
        val sunkNeighbors = sunk.flatMap { it.neighbors() }.toSet() - sunk
        return BotKnowledge(
            unknownCells = all.filterNot { it in playerBoard.shots || it in sunkNeighbors }.toSet(),
            shots = playerBoard.shots,
            hits = playerBoard.ships.flatMap { it.hits }.toSet(),
            sunkShips = sunk,
            knownEmpty = playerBoard.shots.filter { playerBoard.shipAt(it) == null }.toSet() + sunkNeighbors,
            remainingShipSizes = playerBoard.ships.filterNot { it.isSunk }.map { it.size }
        )
    }

    companion object {
        fun defaultStrategy(difficulty: Difficulty): BotStrategy = when (difficulty) {
            Difficulty.EASY -> RandomBot()
            Difficulty.NORMAL -> TargetBot()
            Difficulty.HARD -> SmartBot()
        }
    }

}

class BotTurnWorker(
    private val scope: CoroutineScope,
    private val runner: BotTurnRunner,
    private val currentState: () -> GameState?,
    private val onShot: suspend (ShotOutcome) -> Boolean
) {
    private val lock = Any()
    private var job: Job? = null
    private var requestedSessionId: String? = null

    val isActive: Boolean get() = synchronized(lock) { job?.isActive == true }

    fun start(sessionId: String) {
        synchronized(lock) {
            requestedSessionId = sessionId
            if (job?.isActive != true) launchWorkerLocked()
        }
    }

    fun cancel() {
        synchronized(lock) {
            requestedSessionId = null
            job?.cancel()
            job = null
        }
    }

    private fun launchWorkerLocked() {
        val worker = scope.launch(start = CoroutineStart.LAZY) { runRequests() }
        job = worker
        worker.start()
    }

    private suspend fun runRequests() {
        val worker = currentCoroutineContext()[Job] ?: return
        try {
            while (currentCoroutineContext().isActive) {
                val sessionId = synchronized(lock) {
                    requestedSessionId.also { requestedSessionId = null }
                } ?: break
                runner.run(sessionId, currentState, onShot)
            }
        } finally {
            synchronized(lock) {
                if (job === worker) {
                    job = null
                    if (requestedSessionId != null) launchWorkerLocked()
                }
            }
        }
    }
}
