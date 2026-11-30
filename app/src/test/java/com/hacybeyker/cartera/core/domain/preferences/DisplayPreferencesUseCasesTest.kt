package com.hacybeyker.cartera.core.domain.preferences

import app.cash.turbine.test
import com.hacybeyker.cartera.core.testing.FakeDisplayPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayPreferencesUseCasesTest {
    private val repository = FakeDisplayPreferencesRepository()
    private val observeBalancesHidden = ObserveBalancesHiddenUseCase(repository)
    private val setBalancesHidden = SetBalancesHiddenUseCase(repository)

    @Test
    fun `observing gives the saved preference`() = runTest {
        assertFalse(observeBalancesHidden().first())
        assertTrue(ObserveBalancesHiddenUseCase(FakeDisplayPreferencesRepository(initial = true))().first())
    }

    @Test
    fun `changing the preference saves it and reaches whoever observes`() = runTest {
        observeBalancesHidden().test {
            assertFalse(awaitItem())

            setBalancesHidden(true)
            assertTrue(awaitItem())

            setBalancesHidden(false)
            assertFalse(awaitItem())
        }
        assertEquals(2, repository.writes)
    }
}
