package com.hacybeyker.cartera.navigation

import androidx.lifecycle.SavedStateHandle
import com.hacybeyker.cartera.core.domain.session.AcknowledgeSessionExpiryUseCase
import com.hacybeyker.cartera.core.domain.session.ObserveSessionExpiredUseCase
import com.hacybeyker.cartera.core.testing.FakeSessionRepository
import com.hacybeyker.cartera.core.testing.MainDispatcherRule
import com.hacybeyker.cartera.feature.movements.ui.MovementDetailNavKey
import com.hacybeyker.cartera.navigation.deeplink.DeepLinkResolver
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AppShellViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val session = FakeSessionRepository()

    @Test
    fun `session expiry shows the modal until it is acknowledged`() = runTest {
        val viewModel = collected(SavedStateHandle())
        assertFalse(viewModel.uiState.value.isSessionExpired)

        session.expire()
        assertTrue(viewModel.uiState.value.isSessionExpired)

        viewModel.onAction(AppShellAction.SessionExpiredAcknowledged)
        assertFalse(viewModel.uiState.value.isSessionExpired)
    }

    @Test
    fun `without a link nothing is pending`() = runTest {
        val viewModel = collected(SavedStateHandle())

        assertNull(viewModel.uiState.value.pendingLink)
    }

    @Test
    fun `a valid link stays pending as the screen it opens`() = runTest {
        val viewModel = collected(SavedStateHandle())

        viewModel.onAction(AppShellAction.LinkReceived(LINK))

        assertEquals(MovementDetailNavKey(MOVEMENT_ID), viewModel.uiState.value.pendingLink)
    }

    @Test
    fun `an invalid link is dropped and leaves nothing pending`() = runTest {
        val viewModel = collected(SavedStateHandle())

        viewModel.onAction(AppShellAction.LinkReceived("cartera://movements/$MOVEMENT_ID?next=home"))

        assertNull(viewModel.uiState.value.pendingLink)
    }

    @Test
    fun `an invalid link does not replace the one that was pending`() = runTest {
        val viewModel = collected(SavedStateHandle())
        viewModel.onAction(AppShellAction.LinkReceived(LINK))

        viewModel.onAction(AppShellAction.LinkReceived("https://movements/$MOVEMENT_ID"))

        assertEquals(MovementDetailNavKey(MOVEMENT_ID), viewModel.uiState.value.pendingLink)
    }

    @Test
    fun `a newer valid link replaces the one that was pending`() = runTest {
        val viewModel = collected(SavedStateHandle())
        viewModel.onAction(AppShellAction.LinkReceived(LINK))

        viewModel.onAction(AppShellAction.LinkReceived("cartera://movements/MOV-003-O0001"))

        assertEquals(MovementDetailNavKey("MOV-003-O0001"), viewModel.uiState.value.pendingLink)
    }

    @Test
    fun `an opened link is no longer pending`() = runTest {
        val viewModel = collected(SavedStateHandle())
        viewModel.onAction(AppShellAction.LinkReceived(LINK))

        viewModel.onAction(AppShellAction.PendingLinkOpened)

        assertNull(viewModel.uiState.value.pendingLink)
    }

    @Test
    fun `ending the session discards the pending link`() = runTest {
        val viewModel = collected(SavedStateHandle())
        viewModel.onAction(AppShellAction.LinkReceived(LINK))

        viewModel.onAction(AppShellAction.SessionEnded)

        assertNull(viewModel.uiState.value.pendingLink)
    }

    @Test
    fun `acknowledging an expired session discards the pending link`() = runTest {
        val viewModel = collected(SavedStateHandle())
        viewModel.onAction(AppShellAction.LinkReceived(LINK))
        session.expire()

        viewModel.onAction(AppShellAction.SessionExpiredAcknowledged)

        assertNull(viewModel.uiState.value.pendingLink)
        assertFalse(viewModel.uiState.value.isSessionExpired)
    }

    @Test
    fun `a pending link survives the death of the process`() = runTest {
        val savedState = SavedStateHandle()
        collected(savedState).onAction(AppShellAction.LinkReceived(LINK))

        val restored = collected(savedState.restored())

        assertEquals(MovementDetailNavKey(MOVEMENT_ID), restored.uiState.value.pendingLink)
    }

    @Test
    fun `a link opened before the process died is not pending after it`() = runTest {
        val savedState = SavedStateHandle()
        val viewModel = collected(savedState)
        viewModel.onAction(AppShellAction.LinkReceived(LINK))
        viewModel.onAction(AppShellAction.PendingLinkOpened)

        val restored = collected(savedState.restored())

        assertNull(restored.uiState.value.pendingLink)
    }

    @Test
    fun `restored text that is not a valid link leaves nothing pending`() = runTest {
        val restored = collected(SavedStateHandle(mapOf("pending_link" to "cartera://movements/MOV-001-0001/x")))

        assertNull(restored.uiState.value.pendingLink)
    }

    // Se crea dentro del test: stateIn toma Dispatchers.Main al construirse y la regla ya debe haberlo cambiado.
    private fun TestScope.collected(savedStateHandle: SavedStateHandle): AppShellViewModel {
        val viewModel = AppShellViewModel(
            observeSessionExpired = ObserveSessionExpiredUseCase(session),
            acknowledgeSessionExpiry = AcknowledgeSessionExpiryUseCase(session),
            deepLinks = DeepLinkResolver(),
            savedStateHandle = savedStateHandle
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect() }
        return viewModel
    }

    // Como tras la muerte del proceso: otro SavedStateHandle con lo que el primero había guardado.
    private fun SavedStateHandle.restored() = SavedStateHandle(keys().associateWith { key -> get<Any?>(key) })

    private companion object {
        const val MOVEMENT_ID = "MOV-002-0001"
        const val LINK = "cartera://movements/$MOVEMENT_ID"
    }
}
