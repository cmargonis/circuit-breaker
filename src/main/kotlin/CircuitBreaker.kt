package dev.cmargonis.breaker

import dev.cmargonis.breaker.State.CLOSED
import dev.cmargonis.breaker.State.OPEN

class CircuitBreaker<T>(val configuration: Configuration, val command: () -> Result<T>) {

    private var failureCount = 0
    private val state: State
        get() {
            return if (failureCount < configuration.failureThreshold) CLOSED
            else OPEN
        }

    suspend operator fun invoke(): Result<T> = when (state) {
        OPEN -> Result.failure(OpenCircuitException())
        CLOSED -> executeCommand()
    }

    private suspend fun executeCommand(): Result<T> = try {
        command()
    } catch (exception: Exception) {
        failureCount++
        Result.failure(exception)
    }
}

enum class State {
    OPEN,
    CLOSED
}

class OpenCircuitException : Exception()

data class Configuration(val failureThreshold: Int)
