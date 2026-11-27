package com.hacybeyker.cartera.core.common

import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SuspendRunCatchingTest {

    @Test
    fun `returns the value of the block`() = runTest {
        val result = suspendRunCatching {
            delay(10)
            "listo"
        }

        assertEquals(Result.success("listo"), result)
    }

    @Test
    fun `wraps the failure of the block`() = runTest {
        val failure = IOException("sin red")

        val result = suspendRunCatching<String> { throw failure }

        assertTrue(result.isFailure)
        assertSame(failure, result.exceptionOrNull())
    }

    @Test
    fun `cancelling the coroutine is not wrapped as a failure`() = runTest {
        var result: Result<Nothing>? = null
        var continuedAfterCancellation = false
        val job = launch {
            result = suspendRunCatching { awaitCancellation() }
            continuedAfterCancellation = true
        }
        runCurrent()

        job.cancel()
        runCurrent()

        assertTrue(job.isCancelled)
        assertNull(result)
        assertEquals(false, continuedAfterCancellation)
    }

    @Test
    fun `a cancellation thrown by the block passes through`() = runTest {
        val cancellation = CancellationException("cancelado")

        try {
            suspendRunCatching<Unit> { throw cancellation }
            fail("La cancelación no debe envolverse")
        } catch (thrown: CancellationException) {
            assertSame(cancellation, thrown)
        }
    }

    @Test
    fun `an error that is not an exception passes through`() = runTest {
        val error = StackOverflowError()

        try {
            suspendRunCatching<Unit> { throw error }
            fail("Un Error no es un fallo del bloque")
        } catch (thrown: StackOverflowError) {
            assertSame(error, thrown)
        }
    }
}
