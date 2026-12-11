package com.example.battleship.ui

import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Locale

class LocaleFormattingTest {
    @Test
    fun datesAndNumbersUseTheRequestedLocale() {
        val timestamp = 1_704_067_200_000L
        val english = LocaleFormatting.dateTime(timestamp, Locale.US)
        val russian = LocaleFormatting.dateTime(timestamp, Locale("ru", "RU"))

        assertNotEquals(english, russian)
        assertNotEquals(
            LocaleFormatting.number(12_345, Locale.US),
            LocaleFormatting.number(12_345, Locale("ru", "RU"))
        )
        assertNotEquals(
            LocaleFormatting.percent(0.125, Locale.US),
            LocaleFormatting.percent(0.125, Locale("ru", "RU"))
        )
    }
}
