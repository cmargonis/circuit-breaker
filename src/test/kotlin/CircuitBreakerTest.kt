import dev.cmargonis.breaker.CircuitBreaker
import dev.cmargonis.breaker.Configuration
import dev.cmargonis.breaker.OpenCircuitException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class CircuitBreakerTest {

    private val defaultConfiguration = Configuration(failureThreshold = 3)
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
}
