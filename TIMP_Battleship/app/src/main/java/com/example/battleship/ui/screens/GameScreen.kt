package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.battleship.model.GamePhase
import com.example.battleship.services.game.ScoreCalculator
import com.example.battleship.ui.components.BattleBoard
import com.example.battleship.ui.components.BoardView
import com.example.battleship.viewmodel.GameViewModel

@Composable
fun GameScreen(viewModel: GameViewModel, onPause: () -> Unit, onFinished: (String) -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val state = ui.state
    LaunchedEffect(ui.finishedGameId) { ui.finishedGameId?.let(onFinished) }
    Scaffold { padding ->
        if (state == null) return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(padding).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Морской бой", style = MaterialTheme.typography.titleLarge)
                    Text("${state.difficulty} • ${state.phase}")
                }
                TextButton(onClick = onPause) { Text("Пауза") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Счёт: ${ScoreCalculator.calculate(state.statistics, state.outcome)}")
                val seconds = ui.elapsedMillis / 1000
                Text("Время: %02d:%02d".format(seconds / 60, seconds % 60))
            }
            val remainingEnemy = state.enemyBoard.ships.count { !it.isSunk }
            val remainingPlayer = state.playerBoard.ships.count { !it.isSunk }
            Text(if (state.phase == GamePhase.PLAYER_TURN) "ВАШ ХОД" else if (state.phase == GamePhase.BOT_TURN) "ХОД КОМПЬЮТЕРА" else "ПАУЗА / ФИНАЛ")
            Text("Поле противника • уцелело: ${remainingEnemy}")
            BattleBoard(
                board = state.enemyBoard,
                boardView = BoardView.ENEMY,
                interactionEnabled = ui.canShoot,
                onCellClick = viewModel::shoot,
                modifier = Modifier.fillMaxWidth()
            )
            Text("Ваше поле • уцелело: ${remainingPlayer}")
            BattleBoard(
                board = state.playerBoard,
                boardView = BoardView.OWN,
                interactionEnabled = false,
                onCellClick = {},
                modifier = Modifier.fillMaxWidth()
            )
            Text(ui.message)
        }
    }
}
