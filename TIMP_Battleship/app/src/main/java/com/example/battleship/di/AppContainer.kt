package com.example.battleship.di

import android.content.Context
import com.example.battleship.data.database.BattleshipDatabase
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.services.game.GameEngine
import com.example.battleship.services.game.ShipPlacementService
import com.example.battleship.services.SessionStatisticsService

class AppContainer(context: Context) {
    val database = BattleshipDatabase.get(context)
    val repository = GameRepository(
        database.resultDao(),
        database.savedGameDao(),
        database.settingsDao(),
        database
    )
    val gameEngine = GameEngine()
    val placementService = ShipPlacementService()
    val sessionStatistics = processSessionStatistics

    private companion object {
        val processSessionStatistics = SessionStatisticsService()
    }
}
