package com.example.puzzle.lab5.model

data class TimeZoneItem(
    val id: String,
    val displayName: String
)

data class TimeDisplay(
    val time: String,
    val date: String,
    val zoneId: String
)
