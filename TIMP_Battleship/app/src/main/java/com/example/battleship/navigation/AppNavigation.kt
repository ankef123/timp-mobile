package com.example.battleship.navigation

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.model.*
import com.example.battleship.ui.screens.*
import com.example.battleship.viewmodel.*
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
@Suppress("ViewModelConstructorInComposable")
fun AppNavigation(
    navController: NavHostController,
    repository: GameRepository,
    placementService: com.example.battleship.services.game.ShipPlacementService,
    gameEngine: com.example.battleship.services.game.GameEngine
) {
    val scope = rememberCoroutineScope()
    var placementVm by remember { mutableStateOf<PlacementViewModel?>(null) }
    var gameVm by remember { mutableStateOf<GameViewModel?>(null) }

    NavHost(navController = navController, startDestination = Routes.MAIN) {
        composable(Routes.MAIN) {
            var saved by remember { mutableStateOf<com.example.battleship.data.entity.SavedGameEntity?>(null) }
            LaunchedEffect(Unit) { saved = repository.getSaved() }
            MainScreen(
                saved = saved,
                onNewGame = { navController.navigate(Routes.DIFFICULTY) },
                onContinue = {
                    scope.launch {
                        val entity = repository.getSaved()
                        val state = entity?.let { GameRepository.decode(it.snapshotJson) }
                        if (state != null) {
                            if (state.phase == GamePhase.PLACEMENT) {
                                placementVm = PlacementViewModel(state.difficulty)
                                navController.navigate("placement/${state.difficulty.name}")
                            } else {
                                gameVm = GameViewModel(state, repository, gameEngine)
                                navController.navigate(Routes.GAME)
                            }
                        }
                    }
                },
                onRules = { navController.navigate(Routes.RULES) },
                onStats = { navController.navigate(Routes.STATISTICS) },
                onSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(Routes.DIFFICULTY) {
            DifficultyScreen(onSelected = { difficulty ->
                navController.navigate("placement/${difficulty.name}")
            })
        }
        composable(
            Routes.PLACEMENT,
            arguments = listOf(navArgument("difficulty") { type = NavType.StringType })
        ) { entry ->
            val difficulty = Difficulty.valueOf(entry.arguments?.getString("difficulty") ?: "NORMAL")
            val vm = placementVm ?: PlacementViewModel(difficulty).also { placementVm = it }
            PlacementScreen(
                viewModel = vm,
                onStart = {
                    val state = vm.createState(engine = gameEngine)
                    if (state != null) {
                        gameVm = GameViewModel(state, repository, gameEngine)
                        scope.launch { repository.save(state) }
                        navController.navigate(Routes.GAME) {
                            popUpTo(Routes.MAIN)
                        }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.GAME) {
            val vm = gameVm
            if (vm != null) GameScreen(
                viewModel = vm,
                onPause = { navController.navigate(Routes.PAUSE) },
                onFinished = { gameId -> navController.navigate("result/$gameId") }
            ) else LaunchedEffect(Unit) { navController.popBackStack(Routes.MAIN, false) }
        }
        dialog(Routes.PAUSE) {
            val vm = gameVm
            LaunchedEffect(Unit) { vm?.pause() }
            PauseDialog(
                onResume = { vm?.resume(); navController.popBackStack() },
                onRestart = { vm?.restart(); navController.popBackStack() },
                onSaveExit = {
                    vm?.saveAndExit {
                        navController.popBackStack(Routes.MAIN, false)
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(
            Routes.RESULT,
            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
        ) { entry ->
            val context = LocalContext.current
            val vm = remember(entry.arguments?.getString("gameId")) {
                ResultViewModel(repository)
            }
            ResultScreen(
                gameId = entry.arguments?.getString("gameId").orEmpty(),
                viewModel = vm,
                onPlayAgain = { navController.navigate(Routes.DIFFICULTY) { popUpTo(Routes.MAIN) } },
                onMenu = { navController.popBackStack(Routes.MAIN, false) },
                onStatistics = { navController.navigate(Routes.STATISTICS) }
            )
        }
        composable(Routes.STATISTICS) {
            val vm: StatisticsViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    StatisticsViewModel(repository) as T
            })
            StatisticsScreen(viewModel = vm, onBack = { navController.popBackStack() },
                onResult = { id -> navController.navigate("result/$id") })
        }
        composable(Routes.SETTINGS) {
            val context = LocalContext.current
            val vm: SettingsViewModel = viewModel(factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    SettingsViewModel(context.applicationContext) as T
            })
            SettingsScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }
        composable(Routes.RULES) { RulesScreen(onBack = { navController.popBackStack() }) }
    }
}
