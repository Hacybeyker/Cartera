package com.hacybeyker.cartera.core.data.preferences

import app.cash.turbine.test
import com.hacybeyker.cartera.core.data.preferences.source.local.DisplayPreferencesLocalSource
import com.hacybeyker.cartera.core.testing.preferencesStore
import java.io.File
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreDisplayPreferencesRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.repository() = DataStoreDisplayPreferencesRepository(
        DisplayPreferencesLocalSource(
            preferencesStore(backgroundScope, File(folder.root, "cartera_preferences.preferences_pb"))
        )
    )

    @Test
    fun `the preference starts off and follows what is saved through the repository`() = runTest {
        val repository = repository()

        repository.observeBalancesHidden().test {
            assertFalse(awaitItem())

            repository.setBalancesHidden(true)
            assertTrue(awaitItem())

            repository.setBalancesHidden(false)
            assertFalse(awaitItem())
        }
    }

    @Test
    fun `two observers see the same change`() = runTest {
        val repository = repository()

        repository.observeBalancesHidden().test {
            assertFalse(awaitItem())
            repository.observeBalancesHidden().test {
                assertFalse(awaitItem())

                repository.setBalancesHidden(true)

                assertTrue(awaitItem())
            }
            assertTrue(awaitItem())
        }
    }
}
