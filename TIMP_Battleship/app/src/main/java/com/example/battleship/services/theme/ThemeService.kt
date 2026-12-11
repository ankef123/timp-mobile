package com.example.battleship.services.theme

import com.example.battleship.model.ThemeMode
import java.time.LocalTime

object ThemeService {
    fun activeMode(mode: ThemeMode, isSystemDark: Boolean, lightMinutes: Int, darkMinutes: Int, now: LocalTime = LocalTime.now()): ThemeMode =
        when (mode) {
            ThemeMode.LIGHT -> ThemeMode.LIGHT
            ThemeMode.DARK -> ThemeMode.DARK
            ThemeMode.SYSTEM -> if (isSystemDark) ThemeMode.DARK else ThemeMode.LIGHT
            ThemeMode.SCHEDULED -> {
                val light = LocalTime.of((lightMinutes.coerceIn(0, 1439) / 60), lightMinutes.coerceIn(0, 1439) % 60)
                val dark = LocalTime.of((darkMinutes.coerceIn(0, 1439) / 60), darkMinutes.coerceIn(0, 1439) % 60)
                if (light == dark) {
                    if (now >= light) ThemeMode.LIGHT else ThemeMode.DARK
                } else if (light.isBefore(dark)) {
                    if (!now.isBefore(light) && now.isBefore(dark)) ThemeMode.LIGHT else ThemeMode.DARK
                } else {
                    if (!now.isBefore(light) || now.isBefore(dark)) ThemeMode.LIGHT else ThemeMode.DARK
                }
            }
        }
}
