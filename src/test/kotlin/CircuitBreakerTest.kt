import dev.cmargonis.breaker.CircuitBreaker
import dev.cmargonis.breaker.OpenCircuitException
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class CircuitBreakerTest {

    private lateinit var testedClass: CircuitBreaker

    @Test
    fun `given failure threshold not exceeded, when call is successful, then return its result`() {
        testedClass = CircuitBreaker { "Test success" }

        val result = testedClass()

        assertEquals("Test success", result)
    }

    @Test
    fun `given closed circuit, when tripped, then throw exception on all subsequent calls`() {
        testedClass = CircuitBreaker { error("Call failed") }

        val results = mutableListOf<Any>()
        repeat(5) {
            val result = runCatching { testedClass() }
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
