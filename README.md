# circuit-breaker

A coroutine-based Circuit Breaker implementation in Kotlin.

## How Coroutines/Flows Are Used

- **Suspend for the protected call**: Circuit breakers wrap I/O-bound calls. Making `execute` a `suspend` function means non-blocking integration with coroutine code.
- **`delay()` for the reset timer**: When the circuit opens it waits before trying half-open. `delay()` is non-blocking and cancellable.
- **`StateFlow` for state observation**, exposes the circuit state (Closed/Open/Half-Open) as a `StateFlow`.
- **`SharedFlow` for events**: emits events (failures, state transitions, success on half-open) for monitoring/logging purposes.
- **Structured concurrency**: Using a `CoroutineScope` enables the reset timer and any pending operations to be automatically cleaned up on cancellation.

### API Surface

```kotlin
class CircuitBreaker(scope: CoroutineScope) {
    val state: StateFlow<State>       // observe current state
    val events: SharedFlow<Event>     // monitor transitions

    suspend fun <T> execute(block: suspend () -> T): T  // protected call
}
```

### Build & Test

```bash
./gradlew build
./gradlew test
```
