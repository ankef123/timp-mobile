package com.example.battleship.ui

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

object LocaleFormatting {
    fun applicationLocale(context: Context): Locale =
        AppCompatDelegate.getApplicationLocales().get(0)
            ?: context.resources.configuration.locales[0]
            ?: Locale.getDefault()

    fun dateTime(timestampMillis: Long, locale: Locale): String =
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
            .format(Date(timestampMillis))

    fun number(value: Number, locale: Locale): String =
        NumberFormat.getIntegerInstance(locale).format(value)

    fun percent(value: Double, locale: Locale): String =
        NumberFormat.getPercentInstance(locale).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 1
        }.format(value)

    fun duration(totalSeconds: Long, locale: Locale): String =
        String.format(locale, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
}
