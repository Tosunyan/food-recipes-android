package com.tosunyan.foodrecipes.common.coroutines

import com.tosunyan.foodrecipes.testing.TestDispatcherProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

class DispatcherScopeTest {

    private val value = "Meal"
    private val defaultValue = "Default"
    private val errorMessage = "Network is down"

    private val dispatcherProvider = TestDispatcherProvider()
    private val scope = FakeDispatcherScope(dispatcherProvider)

    @Test
    fun `withIOScope returns success when the block returns`() {
        runTest(dispatcherProvider.testDispatcher) {
            val result = scope.withIOScope { value }

            assertEquals(value, result.getOrNull())
        }
    }

    @Test
    fun `withIOScope returns failure when the block throws`() {
        runTest(dispatcherProvider.testDispatcher) {
            val result = scope.withIOScope<String> { throw IOException(errorMessage) }

            val exception = assertIs<IOException>(result.exceptionOrNull())
            assertEquals(errorMessage, exception.message)
        }
    }

    @Test
    fun `withIOScope returns failure when a child coroutine throws`() {
        runTest(dispatcherProvider.testDispatcher) {
            val result = scope.withIOScope {
                launch { throw IOException(errorMessage) }
                value
            }

            val exception = assertIs<IOException>(result.exceptionOrNull())
            assertEquals(errorMessage, exception.message)
        }
    }

    @Test
    fun `withIOScope rethrows cancellation when the block throws a cancellation`() {
        runTest(dispatcherProvider.testDispatcher) {
            assertFailsWith<CancellationException> {
                scope.withIOScope<String> { throw CancellationException() }
            }
        }
    }

    @Test
    fun `withIOScope stops when the caller is cancelled while the block is suspended`() {
        runTest(dispatcherProvider.testDispatcher) {
            var isReached = false
            val job = launch {
                scope.withIOScope { awaitCancellation() }
                isReached = true
            }

            job.cancel()
            job.join()

            assertFalse(isReached, "Cancellation should not be turned into a result")
        }
    }

    @Test
    fun `withIOResultOrNull returns the block result when it returns`() {
        runTest(dispatcherProvider.testDispatcher) {
            val result = scope.withIOResultOrNull { value }

            assertEquals(value, result)
        }
    }

    @Test
    fun `withIOResultOrNull returns null when the block throws`() {
        runTest(dispatcherProvider.testDispatcher) {
            val result = scope.withIOResultOrNull<String> { throw IOException() }

            assertNull(result)
        }
    }

    @Test
    fun `withIOResultOrDefault returns default when the block throws`() {
        runTest(dispatcherProvider.testDispatcher) {
            val result = scope.withIOResultOrDefault(defaultValue) { throw IOException() }

            assertEquals(defaultValue, result)
        }
    }

    @Test
    fun `withIOResultOrDefault returns the block result when it returns`() {
        runTest(dispatcherProvider.testDispatcher) {
            val result = scope.withIOResultOrDefault(defaultValue) { value }

            assertEquals(value, result)
        }
    }

    @Test
    fun `ioFlow emits the values when the block emits`() {
        runTest(dispatcherProvider.testDispatcher) {
            val values = scope.ioFlow { emit(value) }.toList()

            assertEquals(listOf(value), values)
        }
    }

    @Test
    fun `ioFlow completes without values when the block throws`() {
        runTest(dispatcherProvider.testDispatcher) {
            val values = scope.ioFlow<String> { throw IOException(errorMessage) }.toList()

            assertEquals(emptyList(), values)
        }
    }

    @Test
    fun `ioFlow rethrows cancellation when the block throws a cancellation`() {
        runTest(dispatcherProvider.testDispatcher) {
            assertFailsWith<CancellationException> {
                scope.ioFlow<String> { throw CancellationException() }.toList()
            }
        }
    }

    private class FakeDispatcherScope(
        override val dispatcherProvider: DispatcherProvider,
    ) : DispatcherScope
}
