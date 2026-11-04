package dev.cmargonis.breaker

import dev.cmargonis.breaker.State.CLOSED
import dev.cmargonis.breaker.State.HALF_OPEN
import dev.cmargonis.breaker.State.OPEN
import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class CircuitBreaker<T>(val configuration: Configuration, val command: () -> Result<T>) {

    private var failureCount = 0
    private var lastFailureMark: TimeMark? = null

    private val state: State
        get() {
            return when {
                failureCount < configuration.failureThreshold -> CLOSED
                failureCount >= configuration.failureThreshold && lastFailureMark!!.elapsedNow() >= configuration.resetTimeout -> HALF_OPEN
                else -> OPEN
            }
        }

    suspend operator fun invoke(): Result<T> = when (state) {
        OPEN -> Result.failure(OpenCircuitException())
        CLOSED, HALF_OPEN -> executeCommand()
    }

    private suspend fun executeCommand(): Result<T> = try {
        val result = command()
        failureCount = 0
        lastFailureMark = null
        result
    } catch (exception: Exception) {
        failureCount++
        lastFailureMark = configuration.timeSource.markNow()
        Result.failure(exception)
    }
}

enum class State {
    OPEN,
    CLOSED,
    HALF_OPEN,
}

class OpenCircuitException : Exception()

data class Configuration(val failureThreshold: Int, val resetTimeout: Duration, val timeSource: TimeSource)
