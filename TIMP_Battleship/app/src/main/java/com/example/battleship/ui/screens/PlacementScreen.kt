package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.example.battleship.data.preferences.battleshipDataStore
import com.example.battleship.R
import com.example.battleship.model.ShipOrientation
import com.example.battleship.ui.components.BattleBoard
import com.example.battleship.viewmodel.BoardUiState
import com.example.battleship.viewmodel.PlacementViewModel

@Composable
fun PlacementScreen(viewModel: PlacementViewModel, onStart: () -> Unit, onBack: () -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current.applicationContext
    val preferences by context.battleshipDataStore.data.collectAsStateWithLifecycle(
        initialValue = androidx.datastore.preferences.core.emptyPreferences()
    )
    val animationsEnabled = preferences[booleanPreferencesKey("animations")] ?: true
    val board = BoardUiState.from(com.example.battleship.model.Board(ui.ships), revealShips = true, allowAllCells = true)
    val placementError = when (ui.message) {
        "Недопустимый размер корабля" -> R.string.placement_invalid_size
        "Текущее расположение флота некорректно" -> R.string.placement_invalid_fleet
        "Корабль такого размера уже размещён" -> R.string.placement_duplicate_size
        "Корабль выходит за границы поля" -> R.string.placement_out_of_bounds
        "Корабли не должны соприкасаться" -> R.string.placement_touching
        else -> null
    }
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.placement_title), style = MaterialTheme.typography.headlineSmall)
            if (ui.isLoading) {
                CircularProgressIndicator()
                return@Column
            }
            ui.loadError?.let {
                Text(stringResource(R.string.placement_load_error), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
                return@Column
            }
            ui.saveError?.let {
                Text(
                    if (it == "Не удалось сохранить расстановку") stringResource(R.string.placement_save_error) else it,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Text(
                stringResource(
                    R.string.placement_summary,
                    ui.ships.size,
                    ui.selectedSize,
                    stringResource(if (ui.orientation == ShipOrientation.HORIZONTAL) R.string.placement_horizontal else R.string.placement_vertical)
                )
            )
            BattleBoard(
                board = board,
                interactionEnabled = !ui.isLoading,
                animationsEnabled = animationsEnabled,
                onCellClick = { position ->
                    if (ui.ships.any { position in it.positions }) viewModel.remove(position) else viewModel.place(position)
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (ui.message.isNotEmpty()) {
                Text(
                    placementError?.let { stringResource(it) } ?: ui.message,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(4, 3, 2, 1).forEach { size ->
                    val remaining = com.example.battleship.services.game.ShipPlacementService().countForSize(size) -
                        ui.ships.count { it.size == size }
                    FilterChip(
                        selected = ui.selectedSize == size,
                        onClick = { viewModel.selectSize(size) },
                        label = { Text("$size × $remaining") },
                        enabled = remaining > 0
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = viewModel::toggleOrientation, enabled = !ui.isLoading, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.placement_orientation)) }
                OutlinedButton(onClick = viewModel::randomize, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.placement_randomize)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = viewModel::clear, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.placement_clear)) }
                Button(onClick = onStart, enabled = ui.isComplete && !ui.isLoading, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.placement_start)) }
            }
            TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
        }
    }
}
