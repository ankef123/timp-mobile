package com.example.puzzle.lab5.model

import java.time.Clock
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

interface TimeRepository {
    val timeZones: List<TimeZoneItem>

    fun timeUpdates(): Flow<Instant>

    fun deviceZoneId(): String

    fun displayTime(instant: Instant, zoneId: String): TimeDisplay

    fun validZoneIdOrUtc(zoneId: String): String
}

class SystemTimeRepository(
    private val clock: Clock = Clock.systemUTC(),
    private val updateIntervalMillis: Long = 1_000L
) : TimeRepository {
    override val timeZones = listOf(
        TimeZoneItem("UTC", "UTC — Всемирное время"),
        TimeZoneItem("Europe/Amsterdam", "Europe/Amsterdam — Амстердам"),
        TimeZoneItem("Europe/Moscow", "Europe/Moscow — Москва"),
        TimeZoneItem("Asia/Tokyo", "Asia/Tokyo — Токио"),
        TimeZoneItem("America/New_York", "America/New_York — Нью-Йорк"),
        TimeZoneItem("Asia/Dubai", "Asia/Dubai — Дубай")
    )

    init {
        require(updateIntervalMillis > 0) { "Update interval must be positive." }
    }

    override fun timeUpdates(): Flow<Instant> = flow {
        while (true) {
            emit(clock.instant())
            delay(updateIntervalMillis)
        }
    }

    override fun deviceZoneId(): String = ZoneId.systemDefault().id

    override fun displayTime(instant: Instant, zoneId: String): TimeDisplay {
        val validZoneId = validZoneIdOrUtc(zoneId)
        val zonedDateTime = instant.atZone(ZoneId.of(validZoneId))
        return TimeDisplay(
            time = timeFormatter.format(zonedDateTime),
            date = dateFormatter.format(zonedDateTime),
            zoneId = validZoneId
        )
    }

    override fun validZoneIdOrUtc(zoneId: String): String {
        val isSupported = timeZones.any { it.id == zoneId }
        if (!isSupported) return UTC_ZONE_ID
        return try {
            ZoneId.of(zoneId).id
        } catch (_: DateTimeException) {
            UTC_ZONE_ID
        }
    }

    private companion object {
        const val UTC_ZONE_ID = "UTC"
        val timeFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT)
        val dateFormatter: DateTimeFormatter =
            DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT)
    }
}
