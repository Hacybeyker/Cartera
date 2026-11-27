package com.hacybeyker.cartera.feature.movements.ui.detail

import com.hacybeyker.cartera.core.ui.LoadUiState
import com.hacybeyker.cartera.feature.movements.domain.model.MovementDetail

data class MovementDetailUiState(
    val detail: LoadUiState<MovementDetail> = LoadUiState(),
    /**
     * Aviso transitorio pendiente. La pantalla lo muestra y lo confirma con [MovementDetailAction.UserMessageShown];
     * hasta entonces sigue aquí, así una rotación a mitad del aviso no lo pierde.
     */
    val userMessage: MovementDetailMessage? = null
)

/** La pantalla elige el texto: el ViewModel no resuelve recursos. */
enum class MovementDetailMessage {
    OPERATION_NUMBER_COPIED
}

sealed interface MovementDetailAction {
    data object RetryClicked : MovementDetailAction

    data object OperationNumberCopied : MovementDetailAction

    data object UserMessageShown : MovementDetailAction
}
