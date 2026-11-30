package com.hacybeyker.cartera.feature.biometric.ui

import com.hacybeyker.cartera.core.domain.AppError
import com.hacybeyker.cartera.core.domain.biometric.VaultResult
import com.hacybeyker.cartera.core.testing.FakeBiometricAvailability
import com.hacybeyker.cartera.core.testing.FakeDeviceTokenVault
import com.hacybeyker.cartera.core.testing.FakeFirstRunRepository
import com.hacybeyker.cartera.core.testing.MainDispatcherRule
import com.hacybeyker.cartera.core.testing.biometricStatus
import com.hacybeyker.cartera.feature.biometric.FakeBiometricEnrollmentRepository
import com.hacybeyker.cartera.feature.biometric.domain.usecase.DisableBiometricLoginUseCase
import com.hacybeyker.cartera.feature.biometric.domain.usecase.EnableBiometricLoginUseCase
import com.hacybeyker.cartera.feature.biometric.ui.security.SecurityAction
import com.hacybeyker.cartera.feature.biometric.ui.security.SecurityChange
import com.hacybeyker.cartera.feature.biometric.ui.security.SecurityViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SecurityViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val availability = FakeBiometricAvailability()
    private val vault = FakeDeviceTokenVault()
    private val enrollment = FakeBiometricEnrollmentRepository()
    private val viewModel by lazy {
        SecurityViewModel(
            getBiometricStatus = biometricStatus(availability, vault),
            enableBiometricLogin = EnableBiometricLoginUseCase(
                availability,
                vault,
                enrollment,
                FakeFirstRunRepository()
            ),
            disableBiometricLogin = DisableBiometricLoginUseCase(vault, enrollment)
        )
    }

    @Test
    fun `loads the status once and reports the content`() = runTest {
        vault.token = "dvc_1"
        assertTrue(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.contentKey)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isAvailable)
        assertTrue(state.isBiometricEnabled)
        assertEquals(1, state.contentKey)
    }

    @Test
    fun `without a fingerprint the switch cannot be turned on`() = runTest {
        availability.available = false
        loaded()
        assertFalse(viewModel.uiState.value.isAvailable)

        viewModel.onAction(SecurityAction.BiometricToggled(true))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBiometricEnabled)
        assertEquals(0, vault.prompts)
    }

    @Test
    fun `turning it on registers the device`() = runTest {
        loaded()

        viewModel.onAction(SecurityAction.BiometricToggled(true))
        assertTrue(viewModel.uiState.value.isWorking)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isWorking)
        assertTrue(viewModel.uiState.value.isBiometricEnabled)
        assertEquals("dvc_1", vault.token)
        assertEquals(1, viewModel.uiState.value.contentKey)
    }

    @Test
    fun `cancelling the dialog leaves it off`() = runTest {
        vault.promptFailure = VaultResult.Cancelled
        loaded()

        viewModel.onAction(SecurityAction.BiometricToggled(true))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isWorking)
        assertFalse(viewModel.uiState.value.isBiometricEnabled)
        assertNull(viewModel.uiState.value.dialogError)
    }

    @Test
    fun `a fingerprint removed meanwhile turns the switch unavailable`() = runTest {
        loaded()
        vault.promptFailure = VaultResult.Unavailable

        viewModel.onAction(SecurityAction.BiometricToggled(true))
        availability.available = false
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isWorking)
        assertFalse(viewModel.uiState.value.isAvailable)
    }

    @Test
    fun `turning it off revokes and clears the token`() = runTest {
        vault.token = "dvc_1"
        loaded()

        viewModel.onAction(SecurityAction.BiometricToggled(false))
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBiometricEnabled)
        assertEquals(1, enrollment.revokes)
        assertNull(vault.token)
    }

    @Test
    fun `a failed change opens the modal and retry repeats the same change`() = runTest {
        vault.token = "dvc_1"
        enrollment.revokeError = AppError.Network
        loaded()
        viewModel.onAction(SecurityAction.BiometricToggled(false))
        advanceUntilIdle()
        assertEquals(AppError.Network, viewModel.uiState.value.dialogError)
        assertEquals(SecurityChange.DISABLE, viewModel.uiState.value.failedChange)
        assertTrue(viewModel.uiState.value.isBiometricEnabled)

        enrollment.revokeError = null
        viewModel.onAction(SecurityAction.RetryClicked)
        advanceUntilIdle()

        assertEquals(2, enrollment.revokes)
        assertFalse(viewModel.uiState.value.isBiometricEnabled)
        assertNull(viewModel.uiState.value.dialogError)
    }

    @Test
    fun `a failed enable can be dismissed`() = runTest {
        enrollment.enrollError = AppError.Server
        loaded()
        viewModel.onAction(SecurityAction.BiometricToggled(true))
        advanceUntilIdle()
        assertEquals(SecurityChange.ENABLE, viewModel.uiState.value.failedChange)

        viewModel.onAction(SecurityAction.ErrorDismissed)

        assertNull(viewModel.uiState.value.dialogError)
        assertNull(viewModel.uiState.value.failedChange)
        viewModel.onAction(SecurityAction.RetryClicked)
        advanceUntilIdle()
        assertEquals(1, enrollment.enrolls)
    }

    @Test
    fun `changes are ignored while loading`() = runTest {
        viewModel.onAction(SecurityAction.BiometricToggled(true))
        advanceUntilIdle()

        assertEquals(0, vault.prompts)
    }

    @Test
    fun `the first time the screen is shown the status is read once, by the initial load`() = runTest {
        loaded()

        viewModel.onAction(SecurityAction.ScreenResumed)
        advanceUntilIdle()

        assertEquals(1, availability.checks)
        assertEquals(1, viewModel.uiState.value.contentKey)
    }

    @Test
    fun `coming back after registering a fingerprint enables the switch without reporting the content again`() =
        runTest {
            availability.available = false
            shown()
            assertFalse(viewModel.uiState.value.isAvailable)

            availability.available = true
            viewModel.onAction(SecurityAction.ScreenResumed)
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isAvailable)
            assertFalse(viewModel.uiState.value.isBiometricEnabled)
            assertEquals(1, viewModel.uiState.value.contentKey)
        }

    @Test
    fun `coming back after the key was invalidated turns the switch off`() = runTest {
        vault.token = "dvc_1"
        shown()
        assertTrue(viewModel.uiState.value.isBiometricEnabled)

        vault.keyInvalidated = true
        viewModel.onAction(SecurityAction.ScreenResumed)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBiometricEnabled)
        assertNull(vault.token)
    }

    @Test
    fun `coming back while the status still loads does not read it twice`() = runTest {
        viewModel.onAction(SecurityAction.ScreenResumed)
        viewModel.onAction(SecurityAction.ScreenResumed)
        advanceUntilIdle()

        assertEquals(1, availability.checks)
        assertEquals(1, viewModel.uiState.value.contentKey)
    }

    @Test
    fun `coming back while a change is in progress is ignored`() = runTest {
        shown()
        val checksBefore = availability.checks
        viewModel.onAction(SecurityAction.BiometricToggled(true))

        viewModel.onAction(SecurityAction.ScreenResumed)
        assertTrue(viewModel.uiState.value.isWorking)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBiometricEnabled)
        assertFalse(viewModel.uiState.value.isWorking)
        // Solo la comprobación que hace el propio cambio antes de pedir la huella.
        assertEquals(checksBefore + 1, availability.checks)
    }

    @Test
    fun `a change wins over a status check that answers late`() = runTest {
        vault.token = "dvc_1"
        shown()
        val gate = CompletableDeferred<Unit>()
        vault.stateGate = gate
        viewModel.onAction(SecurityAction.ScreenResumed)
        runCurrent()

        vault.stateGate = null
        viewModel.onAction(SecurityAction.BiometricToggled(false))
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isBiometricEnabled)
        assertFalse(viewModel.uiState.value.isWorking)
    }

    @Test
    fun `a newer status check replaces the one still running`() = runTest {
        availability.available = false
        shown()
        val gate = CompletableDeferred<Unit>()
        vault.stateGate = gate
        viewModel.onAction(SecurityAction.ScreenResumed)
        runCurrent()

        vault.stateGate = null
        availability.available = true
        viewModel.onAction(SecurityAction.ScreenResumed)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isAvailable)
    }

    private fun TestScope.loaded(): SecurityViewModel = viewModel.also { advanceUntilIdle() }

    /** Cargada y ya vista: el aviso de que la pantalla se mostró por primera vez quedó atrás. */
    private fun TestScope.shown(): SecurityViewModel = loaded().also { it.onAction(SecurityAction.ScreenResumed) }
}
