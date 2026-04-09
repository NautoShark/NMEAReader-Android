package com.nautoshark.nmeareader.manager

import kotlin.math.min
import kotlin.math.pow

class ReconnectionManager(
    private val maxAttempts: Int = 10,
    private val baseDelay: Double = 1.0,
    private val maxDelay: Double = 30.0
) {
    private var attemptCount: Int = 0

    val shouldReconnect: Boolean
        get() = attemptCount < maxAttempts

    val currentAttempt: Int
        get() = attemptCount

    fun nextAttempt(): Int {
        attemptCount++
        return attemptCount
    }

    fun backoffDurationMs(attempt: Int): Long {
        val delay = min(baseDelay * 2.0.pow(attempt - 1), maxDelay)
        return (delay * 1000).toLong()
    }

    fun reset() {
        attemptCount = 0
    }
}
