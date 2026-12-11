package com.example.battleship.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.repository.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ResultViewModel(private val repository: GameRepository) : ViewModel() {
    private val _result = MutableStateFlow<GameResultEntity?>(null)
    val result: StateFlow<GameResultEntity?> = _result.asStateFlow()
    private val _best = MutableStateFlow<GameResultEntity?>(null)
    val best: StateFlow<GameResultEntity?> = _best.asStateFlow()

    fun load(gameId: String) = viewModelScope.launch {
        val result = repository.getResult(gameId)
        _result.value = result
        result?.let { _best.value = repository.best(it.difficulty) }
    }
}
