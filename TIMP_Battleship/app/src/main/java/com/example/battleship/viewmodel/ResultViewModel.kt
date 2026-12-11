package com.example.battleship.viewmodel

import android.database.SQLException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.battleship.data.entity.GameResultEntity
import com.example.battleship.data.repository.ResultReader
import com.example.battleship.services.SessionStatisticsService
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ResultUiState {
    data object Loading : ResultUiState
    data object NotFound : ResultUiState
    data object Error : ResultUiState
    data class Success(
        val result: GameResultEntity,
        val difficultyBestScore: Int,
        val allTimeBestScore: Int,
        val sessionBestScore: Int
    ) : ResultUiState
}

class ResultViewModel(
    private val repository: ResultReader,
    private val sessionStatistics: SessionStatisticsService
) : ViewModel() {
    private val _uiState = MutableStateFlow<ResultUiState>(ResultUiState.Loading)
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    fun load(gameId: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = ResultUiState.Loading
            try {
                val result = repository.getResult(gameId)
                if (result == null) {
                    _uiState.value = ResultUiState.NotFound
                    return@launch
                }
                val difficultyBest = repository.best(result.difficulty)?.score ?: 0
                val allTimeBest = repository.allTimeBest()?.score ?: 0
                _uiState.value = ResultUiState.Success(
                    result = result,
                    difficultyBestScore = difficultyBest,
                    allTimeBestScore = allTimeBest,
                    sessionBestScore = sessionStatistics.bestScore.value
                )
            } catch (_: SQLException) {
                _uiState.value = ResultUiState.Error
            }
        }
    }

    class Factory(
        private val repository: ResultReader,
        private val sessionStatistics: SessionStatisticsService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(ResultViewModel::class.java))
            return ResultViewModel(repository, sessionStatistics) as T
        }
    }
}
