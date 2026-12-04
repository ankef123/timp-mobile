package com.example.puzzle.lab5.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewModelScope
import com.example.puzzle.lab5.model.TimeRepository
import com.example.puzzle.lab5.model.SystemTimeRepository
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class Lab5ViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val timeRepository: TimeRepository
) : ViewModel() {
    private val selectedZoneId = MutableStateFlow(
        timeRepository.validPickerZoneIdOrUtc(
            savedStateHandle[KEY_SELECTED_ZONE_ID] ?: DEFAULT_ZONE_ID
        )
    )

    val uiState: StateFlow<Lab5UiState> = combine(
        timeRepository.timeUpdates(),
        selectedZoneId
    ) { instant, zoneId ->
        createUiState(instant, zoneId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 0),
        initialValue = Lab5UiState(timeZones = timeRepository.timeZones)
    )

    fun selectTimeZone(zoneId: String) {
        val validZoneId = timeRepository.validPickerZoneIdOrUtc(zoneId)
        savedStateHandle[KEY_SELECTED_ZONE_ID] = validZoneId
        selectedZoneId.value = validZoneId
    }

    private fun createUiState(instant: Instant, selectedZone: String) = Lab5UiState(
        instant = instant,
        deviceTime = timeRepository.displayTime(
            instant = instant,
            zoneId = timeRepository.deviceZoneId()
        ),
        selectedTime = timeRepository.displayTime(
            instant = instant,
            zoneId = selectedZone
        ),
        selectedZoneId = selectedZone,
        timeZones = timeRepository.timeZones
    )

    private companion object {
        const val KEY_SELECTED_ZONE_ID = "lab5.selectedZoneId"
        const val DEFAULT_ZONE_ID = "UTC"
    }
}

class Lab5ViewModelFactory(
    private val timeRepository: TimeRepository = SystemTimeRepository()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>,
        extras: CreationExtras
    ): T {
        require(modelClass.isAssignableFrom(Lab5ViewModel::class.java)) {
            "Unsupported ViewModel type: ${modelClass.name}"
        }
        return Lab5ViewModel(
            savedStateHandle = extras.createSavedStateHandle(),
            timeRepository = timeRepository
        ) as T
    }
}
