package com.example.battleship.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.example.battleship.services.game.PlacementError
import com.example.battleship.ui.components.NavalCard
import com.example.battleship.ui.components.PrimaryActionButton
import com.example.battleship.ui.components.SecondaryActionButton
import com.example.battleship.ui.components.ShipGraphic

@Composable
fun PlacementScreen(viewModel: PlacementViewModel, onStart: () -> Unit, onBack: () -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(enabled = !ui.isLoading, onBack = onBack)
    val context = LocalContext.current.applicationContext
    val preferences by context.battleshipDataStore.data.collectAsStateWithLifecycle(
        initialValue = androidx.datastore.preferences.core.emptyPreferences()
    )
    val animationsEnabled = preferences[booleanPreferencesKey("animations")] ?: true
    val board = BoardUiState.from(com.example.battleship.model.Board(ui.ships), revealShips = true, allowAllCells = true)
    val placementError = when (ui.message) {
        PlacementError.INVALID_SIZE -> R.string.placement_invalid_size
        PlacementError.INVALID_FLEET -> R.string.placement_invalid_fleet
        PlacementError.DUPLICATE_SIZE -> R.string.placement_duplicate_size
        PlacementError.OUT_OF_BOUNDS -> R.string.placement_out_of_bounds
        PlacementError.TOUCHING -> R.string.placement_touching
        null -> null
    }
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.placement_title), style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
            }
            if (ui.isLoading) {
                CircularProgressIndicator()
                return@Column
            }
            if (ui.loadError) {
                Text(stringResource(R.string.placement_load_error), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
                return@Column
            }
            if (ui.saveError) {
                Text(stringResource(R.string.placement_save_error), color = MaterialTheme.colorScheme.error)
            }
            val progress = ui.ships.size / 10f
            NavalCard(modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.placement_progress, ui.ships.size), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            BattleBoard(
                board = board,
                interactionEnabled = !ui.isLoading,
                animationsEnabled = animationsEnabled,
                onCellClick = { position ->
                    if (ui.ships.any { position in it.positions }) viewModel.remove(position) else viewModel.place(position)
                },
                modifier = Modifier.fillMaxWidth()
            )
            placementError?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            Text(stringResource(R.string.placement_fleet), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(4, 3, 2, 1).forEach { size ->
                    val remaining = com.example.battleship.services.game.ShipPlacementService().countForSize(size) -
                        ui.ships.count { it.size == size }
                    val name = stringResource(when (size) {
                        4 -> R.string.ship_battleship
                        3 -> R.string.ship_cruiser
                        2 -> R.string.ship_destroyer
                        else -> R.string.ship_patrol
                    })
                    NavalCard(
                        modifier = Modifier.weight(1f),
                        selected = ui.selectedSize == size,
                        containerColor = if (remaining > 0) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text("$remaining", style = MaterialTheme.typography.titleLarge)
                        ShipGraphic(length = size, compactSize = 40.dp)
                        Text(name, style = MaterialTheme.typography.labelSmall)
                        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
                            TextButton(
                                onClick = { viewModel.selectSize(size) },
                                enabled = remaining > 0,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("$size") }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryActionButton(
                    text = stringResource(if (ui.orientation == ShipOrientation.HORIZONTAL) R.string.placement_horizontal else R.string.placement_vertical),
                    onClick = viewModel::toggleOrientation,
                    modifier = Modifier.weight(1f)
                )
                SecondaryActionButton(
                    text = stringResource(R.string.placement_randomize),
                    onClick = viewModel::randomize,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryActionButton(
                    text = stringResource(R.string.placement_clear),
                    onClick = viewModel::clear,
                    modifier = Modifier.weight(1f)
                )
                PrimaryActionButton(
                    text = stringResource(R.string.placement_start),
                    onClick = onStart,
                    enabled = ui.isComplete && !ui.isLoading,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
