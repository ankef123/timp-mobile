package com.example.battleship.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.data.entity.GameResultEntity
import kotlinx.coroutines.flow.*

data class StatisticsSummary(
    val games: Int,
    val victories: Int,
    val losses: Int,
    val winRate: Int,
    val averageAccuracy: Float,
    val bestScore: Int,
    val totalDurationMillis: Long
)

class StatisticsViewModel(private val repository: GameRepository) : ViewModel() {
    private val filter = MutableStateFlow<String?>(null)
    val selectedFilter: StateFlow<String?> = filter.asStateFlow()
    val results: StateFlow<List<GameResultEntity>> =
        combine(repository.observeResults(), filter) { list, difficulty ->
            if (difficulty == null) list else list.filter { it.difficulty == difficulty }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val summary: StateFlow<StatisticsSummary> = results.map(::summarizeResults)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), summarizeResults(emptyList()))

    fun setFilter(difficulty: String?) { filter.value = difficulty }
}

fun summarizeResults(results: List<GameResultEntity>): StatisticsSummary {
    val victories = results.count { it.isVictory }
    val accuracy = if (results.isEmpty()) 0f else {
        results.map { result ->
            if (result.totalShots == 0) 0f else result.hits * 100f / result.totalShots
        }.average().toFloat()
    }
    return StatisticsSummary(
        games = results.size,
        victories = victories,
        losses = results.size - victories,
        winRate = if (results.isEmpty()) 0 else victories * 100 / results.size,
        averageAccuracy = accuracy,
        bestScore = results.maxOfOrNull { it.score } ?: 0,
        totalDurationMillis = results.sumOf { it.durationMillis }
    )
}
