package com.example.battleship.services.theme

import com.example.battleship.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class ThemeServiceTest {
    @Test
    fun scheduledThemeHandlesNormalInterval() {
        assertEquals(ThemeMode.LIGHT, ThemeService.activeMode(ThemeMode.SCHEDULED, false, 8, 20, LocalTime.of(12, 0)))
        assertEquals(ThemeMode.DARK, ThemeService.activeMode(ThemeMode.SCHEDULED, false, 8, 20, LocalTime.of(21, 0)))
    }

    @Test
    fun scheduledThemeHandlesMidnightInterval() {
        assertEquals(ThemeMode.LIGHT, ThemeService.activeMode(ThemeMode.SCHEDULED, false, 20, 8, LocalTime.of(22, 0)))
        assertEquals(ThemeMode.LIGHT, ThemeService.activeMode(ThemeMode.SCHEDULED, false, 20, 8, LocalTime.of(5, 0)))
    }
}
