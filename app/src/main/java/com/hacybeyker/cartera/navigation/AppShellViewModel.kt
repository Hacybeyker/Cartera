package com.hacybeyker.cartera.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import com.hacybeyker.cartera.core.domain.session.AcknowledgeSessionExpiryUseCase
import com.hacybeyker.cartera.core.domain.session.ObserveSessionExpiredUseCase
import com.hacybeyker.cartera.navigation.deeplink.DeepLinkResolver
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** [pendingLink] es la pantalla de un enlace de entrada que todavía no se abrió. */
data class AppShellUiState(val isSessionExpired: Boolean = false, val pendingLink: NavKey? = null)

sealed interface AppShellAction {
    data object SessionExpiredAcknowledged : AppShellAction

    data class LinkReceived(val link: String) : AppShellAction

    data object PendingLinkOpened : AppShellAction

    data object SessionEnded : AppShellAction
}

/**
 * Estado de la app por encima de las pantallas: el modal de sesión expirada y el enlace de entrada pendiente. El
 * enlace se guarda ya validado y como texto, para que sobreviva a la muerte del proceso, y se vuelve a validar al
 * leerlo. Deja de estar pendiente cuando se abre o cuando la sesión termina.
 */
@HiltViewModel
class AppShellViewModel @Inject constructor(
    observeSessionExpired: ObserveSessionExpiredUseCase,
    private val acknowledgeSessionExpiry: AcknowledgeSessionExpiryUseCase,
    private val deepLinks: DeepLinkResolver,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val uiState: StateFlow<AppShellUiState> =
        combine(
            observeSessionExpired(),
            savedStateHandle.getStateFlow<String?>(KEY_PENDING_LINK, null)
        ) { isSessionExpired, link ->
            AppShellUiState(isSessionExpired = isSessionExpired, pendingLink = link?.let(deepLinks::resolve))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AppShellUiState())

    fun onAction(action: AppShellAction) {
        when (action) {
            AppShellAction.SessionExpiredAcknowledged -> {
                acknowledgeSessionExpiry()
                discardPendingLink()
            }
            is AppShellAction.LinkReceived -> if (deepLinks.resolve(action.link) != null) {
                savedStateHandle[KEY_PENDING_LINK] = action.link
            }
            AppShellAction.PendingLinkOpened, AppShellAction.SessionEnded -> discardPendingLink()
        }
    }

    private fun discardPendingLink() {
        savedStateHandle[KEY_PENDING_LINK] = null
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val KEY_PENDING_LINK = "pending_link"
    }
}
