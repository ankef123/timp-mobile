package com.example.battleship.services.game

import android.os.SystemClock

class GameTimer(private val elapsed: () -> Long = { SystemClock.elapsedRealtime() }) {
    private var segmentStart: Long = elapsed()
    private var accumulated = 0L
    private var running = false

    fun restore(durationMillis: Long) { accumulated = durationMillis.coerceAtLeast(0); segmentStart = elapsed() }
    fun start() { if (!running) { segmentStart = elapsed(); running = true } }
    fun pause() { if (running) { accumulated += (elapsed() - segmentStart).coerceAtLeast(0); running = false } }
    fun durationMillis(): Long = accumulated + if (running) (elapsed() - segmentStart).coerceAtLeast(0) else 0L
}
