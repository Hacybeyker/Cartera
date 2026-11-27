package com.hacybeyker.cartera.feature.legacy.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hacybeyker.cartera.core.domain.preferences.ObserveBalancesHiddenUseCase
import com.hacybeyker.cartera.feature.legacy.domain.usecase.RegisterBillPaymentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class LegacyViewModel @Inject constructor(
    private val registerBillPayment: RegisterBillPaymentUseCase,
    observeBalancesHidden: ObserveBalancesHiddenUseCase
) : ViewModel() {

    val uiState: StateFlow<LegacyUiState> = observeBalancesHidden()
        .map { hidden -> LegacyUiState(balancesHidden = hidden) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), LegacyUiState())

    /** `:legacy` devolvió `Paid`: sube la revisión de las cuentas antes de que la pantalla anterior vuelva a mostrarse. */
    fun onPaid() = registerBillPayment()

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
