package com.hacybeyker.cartera.navigation.deeplink

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hacybeyker.cartera.core.domain.session.AcknowledgeSessionExpiryUseCase
import com.hacybeyker.cartera.core.domain.session.ObserveSessionExpiredUseCase
import com.hacybeyker.cartera.core.testing.FakeSessionRepository
import com.hacybeyker.cartera.feature.biometric.ui.BiometricOfferNavKey
import com.hacybeyker.cartera.feature.home.ui.HomeNavKey
import com.hacybeyker.cartera.feature.login.ui.LoginNavKey
import com.hacybeyker.cartera.feature.movements.ui.MovementDetailNavKey
import com.hacybeyker.cartera.feature.onboarding.ui.OnboardingNavKey
import com.hacybeyker.cartera.feature.terms.ui.TermsNavKey
import com.hacybeyker.cartera.feature.transfer.ui.TransferFormNavKey
import com.hacybeyker.cartera.navigation.AppShellAction
import com.hacybeyker.cartera.navigation.AppShellViewModel
import com.hacybeyker.cartera.navigation.resetTo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** La pila que deja un enlace de entrada, con el estado del shell y el efecto que lo abre, como los une CarteraApp. */
@RunWith(AndroidJUnit4::class)
class PendingLinkEffectTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val session = FakeSessionRepository()
    private val savedState = SavedStateHandle()
    private val backStack = NavBackStack<NavKey>(LoginNavKey)
    private var opened = 0

    @Composable
    private fun Shell(viewModel: AppShellViewModel) {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        PendingLinkEffect(
            pendingLink = uiState.pendingLink,
            backStack = backStack,
            onOpened = {
                opened++
                viewModel.onAction(AppShellAction.PendingLinkOpened)
            }
        )
    }

    @Test
    fun `without a session the link waits through the entry and opens over home when it ends`() {
        val viewModel = shown()

        viewModel.onAction(AppShellAction.LinkReceived(LINK))
        assertStack(LoginNavKey)

        listOf(TermsNavKey, OnboardingNavKey, BiometricOfferNavKey).forEach { step ->
            navigate { resetTo(step) }
            assertStack(step)
        }
        navigate { resetTo(HomeNavKey) }

        assertStack(HomeNavKey, DETAIL)
        assertNull(viewModel.uiState.value.pendingLink)
    }

    @Test
    fun `with a session the link opens at once over the screen that was open`() {
        val viewModel = shown()
        navigate {
            resetTo(HomeNavKey)
            add(TransferFormNavKey)
        }

        viewModel.onAction(AppShellAction.LinkReceived(LINK))

        assertStack(HomeNavKey, TransferFormNavKey, DETAIL)
        assertNull(viewModel.uiState.value.pendingLink)
    }

    @Test
    fun `an invalid link opens nothing, with or without a session`() {
        val viewModel = shown()

        viewModel.onAction(AppShellAction.LinkReceived("cartera://movements/$MOVEMENT_ID/breakdown"))
        assertStack(LoginNavKey)
        navigate { resetTo(HomeNavKey) }
        assertStack(HomeNavKey)

        viewModel.onAction(AppShellAction.LinkReceived("cartera://accounts/ACC-001"))
        assertStack(HomeNavKey)
        assertEquals(0, opened)
    }

    @Test
    fun `an opened link is not opened again after going back, rotating or entering again`() {
        val viewModel = shown()
        viewModel.onAction(AppShellAction.LinkReceived(LINK))
        navigate { resetTo(HomeNavKey) }
        assertStack(HomeNavKey, DETAIL)

        navigate { removeLastOrNull() }
        assertStack(HomeNavKey)

        recreate(viewModel)
        assertStack(HomeNavKey)

        navigate { resetTo(LoginNavKey) }
        navigate { resetTo(HomeNavKey) }
        assertStack(HomeNavKey)
        assertEquals(1, opened)
    }

    @Test
    fun `a link to the movement that is already on top does not stack it twice`() {
        val viewModel = shown()
        navigate {
            resetTo(HomeNavKey)
            add(DETAIL)
        }

        viewModel.onAction(AppShellAction.LinkReceived(LINK))

        assertStack(HomeNavKey, DETAIL)
        assertNull(viewModel.uiState.value.pendingLink)
    }

    @Test
    fun `ending the session before the entry ends discards the link that was waiting`() {
        val viewModel = shown()
        viewModel.onAction(AppShellAction.LinkReceived(LINK))
        navigate { resetTo(TermsNavKey) }

        viewModel.onAction(AppShellAction.SessionEnded)
        navigate { resetTo(LoginNavKey) }
        navigate { resetTo(HomeNavKey) }

        assertStack(HomeNavKey)
        assertEquals(0, opened)
    }

    @Test
    fun `a session that expires before the entry ends discards the link that was waiting`() {
        val viewModel = shown()
        viewModel.onAction(AppShellAction.LinkReceived(LINK))
        navigate { resetTo(TermsNavKey) }
        session.expire()

        viewModel.onAction(AppShellAction.SessionExpiredAcknowledged)
        navigate { resetTo(LoginNavKey) }
        navigate { resetTo(HomeNavKey) }

        assertStack(HomeNavKey)
        assertEquals(0, opened)
    }

    @Test
    fun `a link that waits survives the recreation of the view and opens once`() {
        val viewModel = shown()
        viewModel.onAction(AppShellAction.LinkReceived(LINK))

        recreate(viewModel)
        assertStack(LoginNavKey)
        navigate { resetTo(HomeNavKey) }

        assertStack(HomeNavKey, DETAIL)
        assertEquals(1, opened)
    }

    @Test
    fun `a link that waits survives the death of the process and opens once`() {
        shown().onAction(AppShellAction.LinkReceived(LINK))
        compose.waitForIdle()

        // Como tras la muerte del proceso: la pila se restaura y el ViewModel nace de nuevo con lo guardado.
        val afterDeath = savedState.restored()
        recreate(newViewModel(afterDeath))
        assertStack(LoginNavKey)
        navigate { resetTo(HomeNavKey) }
        assertStack(HomeNavKey, DETAIL)

        navigate { removeLastOrNull() }
        recreate(newViewModel(afterDeath.restored()))

        assertStack(HomeNavKey)
        assertEquals(1, opened)
    }

    private fun shown(): AppShellViewModel = newViewModel(savedState).also { viewModel ->
        compose.setContent { Shell(viewModel) }
        compose.waitForIdle()
    }

    private fun recreate(viewModel: AppShellViewModel) {
        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { activity -> activity.setContent { Shell(viewModel) } }
        compose.waitForIdle()
    }

    private fun navigate(change: NavBackStack<NavKey>.() -> Unit) {
        compose.runOnIdle { backStack.change() }
        compose.waitForIdle()
    }

    private fun assertStack(vararg keys: NavKey) {
        compose.waitForIdle()
        assertEquals(keys.toList(), backStack.toList())
    }

    private fun newViewModel(savedStateHandle: SavedStateHandle) = AppShellViewModel(
        observeSessionExpired = ObserveSessionExpiredUseCase(session),
        acknowledgeSessionExpiry = AcknowledgeSessionExpiryUseCase(session),
        deepLinks = DeepLinkResolver(),
        savedStateHandle = savedStateHandle
    )

    private fun SavedStateHandle.restored() = SavedStateHandle(keys().associateWith { key -> get<Any?>(key) })

    private companion object {
        const val MOVEMENT_ID = "MOV-002-0001"
        const val LINK = "cartera://movements/$MOVEMENT_ID"
        val DETAIL = MovementDetailNavKey(MOVEMENT_ID)
    }
}
