import dev.cmargonis.breaker.CircuitBreaker
import dev.cmargonis.breaker.Configuration
import dev.cmargonis.breaker.OpenCircuitException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class CircuitBreakerTest {

    private val timeSource = TestTimeSource()
    private val defaultConfiguration = Configuration(
        failureThreshold = 3, resetTimeout = 3.seconds, timeSource = timeSource
    )
    private lateinit var testedClass: CircuitBreaker<String>

    @Test
    fun `given failure threshold not exceeded, when call is successful, then return its result`() = runTest {
        testedClass = CircuitBreaker(defaultConfiguration) { Result.success("Test success") }

        val result = testedClass()

        assertEquals("Test success", result.getOrNull())
    }

    @Test
    fun `given closed circuit, when tripped, then throw exception on all subsequent calls`() = runTest {
        testedClass = CircuitBreaker(defaultConfiguration) { error("Call failed") }

        val results = mutableListOf<Any>()
        repeat(5) {
            val result = testedClass()
            if (result.isFailure) {
                result.exceptionOrNull()?.let { element -> results.add(element) }
            } else {
                results.add(result.getOrThrow())
            }
        }

        val expectedResults = listOf(
            IllegalStateException::class,
            IllegalStateException::class,
            IllegalStateException::class,
            OpenCircuitException::class,
            OpenCircuitException::class
        )
        assertEquals(expectedResults, results.map { it::class })
    }

    @Test
    fun `given open circuit and enough time elapsed since last failure, when call is successful, then return its result`() =
        runTest {
            var fakeResult: () -> Result<String> = { error("Call failed") }
            testedClass = CircuitBreaker(defaultConfiguration) { fakeResult() }
            val results = mutableListOf<Result<String>>()
            repeat(4) {
                val result = testedClass()
                results.add(result)
            }

            timeSource.plusAssign(4.seconds)
            fakeResult = { Result.success("Test success") }
            results.add(testedClass())

            // Exceptions use reference equality, so compare value or exception class + message.
            val actual = results.map { it.fold({ value -> value }, { e -> e::class to e.message }) }
            val expected = listOf(
                IllegalStateException::class to "Call failed",
                IllegalStateException::class to "Call failed",
                IllegalStateException::class to "Call failed",
                OpenCircuitException::class to null,
                "Test success"
            )
            assertEquals(expected, actual)
        }
}
