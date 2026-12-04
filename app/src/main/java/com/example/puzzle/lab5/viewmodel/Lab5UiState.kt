package com.example.puzzle.lab5.viewmodel

import java.time.Instant
import com.example.puzzle.lab5.model.TimeDisplay
import com.example.puzzle.lab5.model.TimeZoneItem

data class Lab5UiState(
    val instant: Instant? = null,
    val deviceTime: TimeDisplay = TimeDisplay("--:--:--", "", ""),
    val selectedTime: TimeDisplay = TimeDisplay("--:--:--", "", "UTC"),
    val selectedZoneId: String = "UTC",
    val timeZones: List<TimeZoneItem> = emptyList()
)
