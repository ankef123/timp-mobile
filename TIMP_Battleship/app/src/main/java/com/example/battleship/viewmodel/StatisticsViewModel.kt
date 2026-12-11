package com.example.battleship.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.battleship.data.repository.GameRepository
import com.example.battleship.data.entity.GameResultEntity
import kotlinx.coroutines.flow.*

class StatisticsViewModel(private val repository: GameRepository) : ViewModel() {
    private val filter = MutableStateFlow<String?>(null)
    val results: StateFlow<List<GameResultEntity>> =
        combine(repository.observeResults(), filter) { list, difficulty ->
            if (difficulty == null) list else list.filter { it.difficulty == difficulty }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(difficulty: String?) { filter.value = difficulty }
}
