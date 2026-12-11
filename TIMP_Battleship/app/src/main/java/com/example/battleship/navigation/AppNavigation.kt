package com.example.battleship.navigation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.data.repository.SnapshotRead
import com.example.battleship.R
import com.example.battleship.model.GamePhase
import com.example.battleship.model.Difficulty
import com.example.battleship.ui.screens.*
import com.example.battleship.viewmodel.*
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AppNavigation(
    navController: NavHostController,
    repository: GameRepository,
    placementService: com.example.battleship.services.game.ShipPlacementService,
    gameEngine: com.example.battleship.services.game.GameEngine
) {
    val scope = rememberCoroutineScope()
    val activeDraft by repository.observeSaved().collectAsStateWithLifecycle(initialValue = null)
    val results by repository.observeResults().collectAsStateWithLifecycle(initialValue = emptyList())
    val bestScore = results.maxOfOrNull { it.score } ?: 0
    val invalidDraftMessage = stringResource(R.string.draft_invalid)
    var showReplaceDialog by remember { mutableStateOf(false) }
    var replacementConfirmed by remember { mutableStateOf(false) }
    var draftError by remember { mutableStateOf<String?>(null) }

    NavHost(navController = navController, startDestination = Routes.MAIN) {
        composable(Routes.MAIN) {
            MainScreen(
                saved = activeDraft,
                bestScore = bestScore,
                error = draftError,
                onDismissError = { draftError = null },
                onNewGame = {
                    if (activeDraft != null) showReplaceDialog = true
                    else {
                        replacementConfirmed = false
                        navController.navigate(Routes.DIFFICULTY) { launchSingleTop = true }
                    }
                },
                onContinue = {
                    val decoded = activeDraft?.let { repository.decodeSnapshot(it.snapshotJson) }
                    when (decoded) {
                        is SnapshotRead.Valid -> {
                            draftError = null
                            val route = if (decoded.state.phase == GamePhase.PLACEMENT) {
                                "placement/${decoded.state.gameId}"
                            } else {
                                "game/${decoded.state.gameId}"
                            }
                            navController.navigate(route) { launchSingleTop = true }
                        }
                        SnapshotRead.Invalid, SnapshotRead.UnsupportedVersion, null -> {
                            draftError = invalidDraftMessage
                        }
                    }
                },
                onRules = { navController.navigate(Routes.RULES) },
                onStats = { navController.navigateSection(Routes.STATISTICS) },
                onSettings = { navController.navigateSection(Routes.SETTINGS) }
            )
            if (showReplaceDialog) {
                AlertDialog(
                    onDismissRequest = { showReplaceDialog = false },
                    title = { Text("Заменить сохранённую партию?") },
                    text = { Text("Текущая незавершённая партия будет заменена только после выбора сложности.") },
                    confirmButton = {
                        TextButton(onClick = {
                            showReplaceDialog = false
                            replacementConfirmed = true
                            navController.navigate(Routes.DIFFICULTY) { launchSingleTop = true }
                        }) { Text("Продолжить") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showReplaceDialog = false }) { Text("Отмена") }
                    }
                )
            }
        }
        composable(Routes.DIFFICULTY) {
            DifficultyScreen(onSelected = { difficulty ->
                scope.launch {
                    if (activeDraft != null && !replacementConfirmed) {
                        showReplaceDialog = true
                        return@launch
                    }
                    try {
                        val gameId = UUID.randomUUID().toString()
                        val gameSettings = repository.settings()
                        val state = if (gameSettings.placementMode == "RANDOM") {
                            gameEngine.createGame(gameId, difficulty, placementService.generateFleet())
                        } else {
                            gameEngine.createPlacementGame(gameId, difficulty)
                        }
                        repository.updateSettings(gameSettings.copy(difficulty = difficulty.name))
                        repository.beginSession(state)
                        replacementConfirmed = false
                        navController.navigate(
                            if (state.phase == GamePhase.PLACEMENT) "placement/${state.gameId}" else "game/${state.gameId}"
                        ) {
                            popUpTo(Routes.MAIN) { saveState = true }
                            launchSingleTop = true
                        }
                    } catch (error: android.database.SQLException) {
                        draftError = error.message ?: "Не удалось создать партию"
                    }
                }
            })
        }
        composable(
            route = Routes.PLACEMENT,
            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
        ) { entry ->
            val gameId = entry.arguments?.getString("gameId").orEmpty()
            val vm: PlacementViewModel = viewModel(
                viewModelStoreOwner = entry,
                factory = PlacementViewModel.Factory(gameId, repository, placementService, gameEngine)
            )
            PlacementScreen(
                viewModel = vm,
                onStart = {
                    scope.launch {
                        val state = vm.createBattleState() ?: return@launch
                        navController.navigate("game/${state.gameId}") {
                            popUpTo("placement/$gameId") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Routes.GAME,
            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
        ) { entry ->
            val gameId = entry.arguments?.getString("gameId").orEmpty()
            val vm: GameViewModel = viewModel(
                viewModelStoreOwner = entry,
                factory = GameViewModel.Factory(gameId, repository, gameEngine)
            )
            GameScreen(
                viewModel = vm,
                onPause = {
                    vm.pause()
                    navController.navigate("pause/$gameId")
                },
                onFinished = { id ->
                    navController.navigate("result/$id") {
                        popUpTo("game/$id") { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        dialog(
            route = Routes.PAUSE,
            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
        ) { entry ->
            val gameId = entry.arguments?.getString("gameId").orEmpty()
            val gameEntry = remember(entry) {
                navController.getBackStackEntry("game/$gameId")
            }
            val vm: GameViewModel = viewModel(
                viewModelStoreOwner = gameEntry,
                factory = GameViewModel.Factory(gameId, repository, gameEngine)
            )
            PauseDialog(
                onResume = { vm.resume(); navController.popBackStack() },
                onRestart = { vm.restart(); navController.popBackStack() },
                onSaveExit = {
                    vm.saveAndExit {
                        navController.popBackStack(Routes.MAIN, false)
                    }
                },
                onCancel = { vm.resume(); navController.popBackStack() }
            )
        }
        composable(
            route = Routes.RESULT,
            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
        ) { entry ->
            val gameId = entry.arguments?.getString("gameId").orEmpty()
            val vm: ResultViewModel = viewModel(
                viewModelStoreOwner = entry,
                factory = ResultViewModel.Factory(repository)
            )
            ResultScreen(
                gameId = gameId,
                viewModel = vm,
                onPlayAgain = { navController.navigate(Routes.DIFFICULTY) { popUpTo(Routes.MAIN) } },
                onMenu = { navController.popBackStack(Routes.MAIN, false) },
                onStatistics = { navController.navigateSection(Routes.STATISTICS) }
            )
        }
        composable(Routes.STATISTICS) {
            val vm: StatisticsViewModel = viewModel(
                viewModelStoreOwner = it,
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        StatisticsViewModel(repository) as T
                }
            )
            StatisticsScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onResult = { id -> navController.navigate("result/$id") },
                onHome = { navController.navigateSection(Routes.MAIN) },
                onSettings = { navController.navigateSection(Routes.SETTINGS) }
            )
        }
        composable(Routes.SETTINGS) {
            val context = LocalContext.current
            val vm: SettingsViewModel = viewModel(
                viewModelStoreOwner = it,
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        SettingsViewModel(context.applicationContext, repository) as T
                }
            )
            SettingsScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onHome = { navController.navigateSection(Routes.MAIN) },
                onStatistics = { navController.navigateSection(Routes.STATISTICS) }
            )
        }
        composable(Routes.RULES) { RulesScreen(onBack = { navController.popBackStack() }) }
    }
}

private fun NavHostController.navigateSection(route: String) {
    navigate(route) {
        popUpTo(Routes.MAIN) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
