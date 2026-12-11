package com.example.battleship.viewmodel

import com.example.battleship.model.*

data class GameUiState(
    val state: GameState? = null,
    val message: String = "",
    val elapsedMillis: Long = 0L,
    val isPaused: Boolean = false,
    val finishedGameId: String? = null
) {
    val canShoot: Boolean get() = state?.phase == GamePhase.PLAYER_TURN
}
