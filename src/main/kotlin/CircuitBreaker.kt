package dev.cmargonis.breaker

import dev.cmargonis.breaker.State.CLOSED
import dev.cmargonis.breaker.State.OPEN

class CircuitBreaker(val configuration: Configuration, val command: () -> Any) {

    private var failureCount = 0
    private val state: State
        get() {
            return if (failureCount < configuration.failureThreshold) CLOSED
            else OPEN
        }

    operator fun invoke(): Any = when (state) {
        OPEN -> throw OpenCircuitException()
        CLOSED -> executeCommand()
    }

    private fun executeCommand(): Any = try {
        command()
    } catch (exception: Exception) {
        failureCount++
        exception
    }
}

enum class State {
    OPEN,
    CLOSED
}

class OpenCircuitException : Exception()

data class Configuration(val failureThreshold: Int)
