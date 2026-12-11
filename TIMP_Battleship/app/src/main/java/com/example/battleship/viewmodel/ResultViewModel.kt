package com.example.battleship.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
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
    private val _isNewRecord = MutableStateFlow(false)
    val isNewRecord: StateFlow<Boolean> = _isNewRecord.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun load(gameId: String) = viewModelScope.launch {
        _isLoading.value = true
        val result = repository.getResult(gameId)
        _result.value = result
        if (result == null) {
            _error.value = "Результат партии не найден"
            _isLoading.value = false
            return@launch
        }
        val previousBest = repository.bestBefore(result.difficulty, result.gameId)
        _best.value = repository.best(result.difficulty)
        _isNewRecord.value = result.score > (previousBest?.score ?: 0)
        _error.value = null
        _isLoading.value = false
    }

    class Factory(private val repository: GameRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ResultViewModel::class.java))
            return ResultViewModel(repository) as T
        }
    }
}
