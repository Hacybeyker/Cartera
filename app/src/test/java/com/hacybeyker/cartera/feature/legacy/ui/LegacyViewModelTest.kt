package com.hacybeyker.cartera.feature.legacy.ui

import com.hacybeyker.cartera.core.domain.preferences.ObserveBalancesHiddenUseCase
import com.hacybeyker.cartera.core.testing.FakeAccountChanges
import com.hacybeyker.cartera.core.testing.FakeDisplayPreferencesRepository
import com.hacybeyker.cartera.core.testing.MainDispatcherRule
import com.hacybeyker.cartera.feature.legacy.domain.usecase.RegisterBillPaymentUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LegacyViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val changes = FakeAccountChanges()
    private var preferences = FakeDisplayPreferencesRepository()
    private val viewModel by lazy {
        LegacyViewModel(RegisterBillPaymentUseCase(changes), ObserveBalancesHiddenUseCase(preferences))
    }

    /** Recolecta como la pantalla a la vista y deja llegar lo que la preferencia ya tenía guardado. */
    private fun TestScope.shown(): LegacyViewModel {
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `nothing changes until the module reports a payment`() {
        assertEquals(0, changes.revision)
    }

    @Test
    fun `a payment reported by the module invalidates the accounts`() {
        viewModel.onPaid()

        assertEquals(1, changes.revision)
    }

    @Test
    fun `the state carries the saved preference once it has been read`() = runTest {
        preferences = FakeDisplayPreferencesRepository(initial = true)

        assertEquals(LegacyUiState(balancesHidden = true), viewModel.uiState.first { it.balancesHidden })
    }

    @Test
    fun `the state follows each change of the preference while the screen is shown`() = runTest {
        val viewModel = shown()

        preferences.setBalancesHidden(true)
        runCurrent()
        assertTrue(viewModel.uiState.value.balancesHidden)

        preferences.setBalancesHidden(false)
        runCurrent()
        assertFalse(viewModel.uiState.value.balancesHidden)
    }

    @Test
    fun `reading the preference does not touch the accounts`() = runTest {
        preferences = FakeDisplayPreferencesRepository(initial = true)

        shown()

        assertTrue(viewModel.uiState.value.balancesHidden)
        assertEquals(0, changes.revision)
    }
}
