package com.example.puzzle.lab5.model

import java.time.Instant
import java.time.ZoneId
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeRepositoryTest {
    private val repository = SystemTimeRepository()

    @Test
    fun formatsUtcFromProvidedInstant() {
        val actual = repository.displayTime(
            Instant.parse("2026-12-04T15:42:08Z"),
            "UTC"
        )

        assertEquals(TimeDisplay("15:42:08", "04.12.2026", "UTC"), actual)
    }

    @Test
    fun formatsMoscowAccordingToZoneRules() {
        val actual = repository.displayTime(
            Instant.parse("2026-12-04T15:42:08Z"),
            "Europe/Moscow"
        )

        assertEquals("18:42:08", actual.time)
        assertEquals("04.12.2026", actual.date)
    }

    @Test
    fun formatsTokyoAndMovesToFollowingDate() {
        val actual = repository.displayTime(
            Instant.parse("2026-12-04T15:42:08Z"),
            "Asia/Tokyo"
        )

        assertEquals("00:42:08", actual.time)
        assertEquals("05.12.2026", actual.date)
    }

    @Test
    fun formatsNewYorkUsingWinterOffset() {
        val actual = repository.displayTime(
            Instant.parse("2026-12-04T15:42:08Z"),
            "America/New_York"
        )

        assertEquals("10:42:08", actual.time)
        assertEquals("04.12.2026", actual.date)
    }

    @Test
    fun deviceZoneOutsidePickerIsFormattedAndPickerStillRejectsIt() {
        val originalTimeZone = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
            val instant = Instant.parse("2026-12-04T15:42:08Z")

            val deviceZoneId = repository.deviceZoneId()
            val deviceTime = repository.displayTime(instant, deviceZoneId)

            assertEquals("Europe/Berlin", deviceZoneId)
            assertEquals(
                TimeDisplay("16:42:08", "04.12.2026", "Europe/Berlin"),
                deviceTime
            )
            assertEquals("UTC", repository.validPickerZoneIdOrUtc(deviceZoneId))
        } finally {
            TimeZone.setDefault(originalTimeZone)
        }
    }

    @Test
    fun daylightSavingTransitionUsesZoneRules() {
        val beforeTransition = repository.displayTime(
            Instant.parse("2026-03-08T06:59:59Z"),
            "America/New_York"
        )
        val afterTransition = repository.displayTime(
            Instant.parse("2026-03-08T07:00:00Z"),
            "America/New_York"
        )

        assertEquals("01:59:59", beforeTransition.time)
        assertEquals("03:00:00", afterTransition.time)
        assertEquals(
            ZoneId.of("America/New_York").rules.getOffset(
                Instant.parse("2026-03-08T06:59:59Z")
            ),
            java.time.ZoneOffset.ofHours(-5)
        )
        assertEquals(
            ZoneId.of("America/New_York").rules.getOffset(
                Instant.parse("2026-03-08T07:00:00Z")
            ),
            java.time.ZoneOffset.ofHours(-4)
        )
    }

    @Test
    fun invalidOrUnsupportedZoneFallsBackToUtc() {
        assertEquals("UTC", repository.validPickerZoneIdOrUtc("not/a-zone"))
        assertEquals("UTC", repository.validPickerZoneIdOrUtc("Europe/Berlin"))
        assertEquals(
            TimeDisplay("00:00:00", "01.01.2027", "UTC"),
            repository.displayTime(
                Instant.parse("2027-01-01T00:00:00Z"),
                "invalid"
            )
        )
    }
}
