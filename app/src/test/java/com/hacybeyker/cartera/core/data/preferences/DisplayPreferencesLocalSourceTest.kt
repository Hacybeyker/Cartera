package com.hacybeyker.cartera.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import app.cash.turbine.test
import com.hacybeyker.cartera.core.data.preferences.source.local.DisplayPreferencesLocalSource
import com.hacybeyker.cartera.core.testing.preferencesStore
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DisplayPreferencesLocalSourceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "cartera_preferences.preferences_pb") }

    private fun TestScope.source() = DisplayPreferencesLocalSource(preferencesStore(backgroundScope, file))

    @Test
    fun `the balances are not hidden until the person asks for it`() = runTest {
        assertFalse(source().balancesHidden.first())
    }

    @Test
    fun `each change reaches whoever observes, and saving the same value again does not`() = runTest {
        val source = source()

        source.balancesHidden.test {
            assertFalse(awaitItem())

            source.setBalancesHidden(true)
            assertTrue(awaitItem())

            source.setBalancesHidden(true)
            advanceUntilIdle()
            expectNoEvents()

            source.setBalancesHidden(false)
            assertFalse(awaitItem())
        }
    }

    @Test
    fun `what was saved is read again by another store over the same file`() = runTest {
        val firstRun = Job()
        DisplayPreferencesLocalSource(preferencesStore(CoroutineScope(coroutineContext + firstRun), file))
            .setBalancesHidden(true)
        firstRun.cancelAndJoin()

        assertTrue(source().balancesHidden.first())
    }

    @Test
    fun `a file that cannot be read counts as nothing saved`() = runTest {
        val source = DisplayPreferencesLocalSource(BrokenStore(readFailure = IOException("sin acceso")))

        assertFalse(source.balancesHidden.first())
    }

    @Test
    fun `a read failure that is not about the file is not swallowed`() = runTest {
        val source = DisplayPreferencesLocalSource(BrokenStore(readFailure = IllegalStateException("otro fallo")))

        val failure = runCatching { source.balancesHidden.first() }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
    }

    @Test
    fun `a write that cannot reach the file leaves what was saved`() = runTest {
        val store = BrokenStore(delegate = preferencesStore(backgroundScope, file))
        val source = DisplayPreferencesLocalSource(store)
        source.setBalancesHidden(true)

        store.writeFailure = IOException("sin espacio")
        source.setBalancesHidden(false)

        assertEquals(2, store.writes)
        assertTrue(source.balancesHidden.first())
    }

    @Test
    fun `a write failure that is not about the file is not swallowed`() = runTest {
        val store = BrokenStore(delegate = preferencesStore(backgroundScope, file))
        store.writeFailure = IllegalStateException("otro fallo")

        val failure = runCatching { DisplayPreferencesLocalSource(store).setBalancesHidden(true) }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
    }

    /** Un DataStore que falla al leer o al escribir cuando el test lo pide; lo demás lo hace [delegate]. */
    private class BrokenStore(
        private val delegate: DataStore<Preferences>? = null,
        private val readFailure: Exception? = null
    ) : DataStore<Preferences> {
        var writeFailure: Exception? = null
        var writes = 0

        override val data: Flow<Preferences> = readFailure?.let { failure -> flow { throw failure } }
            ?: checkNotNull(delegate).data

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            writes++
            writeFailure?.let { throw it }
            return checkNotNull(delegate).updateData(transform)
        }
    }
}
