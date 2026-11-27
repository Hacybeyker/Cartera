package com.hacybeyker.cartera.core.domain.preferences

import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** Emite la preferencia "ocultar saldos" y cada cambio suyo; quien la recolecta no vuelve a pedir sus datos. */
class ObserveBalancesHiddenUseCase @Inject constructor(private val repository: DisplayPreferencesRepository) {
    operator fun invoke(): Flow<Boolean> = repository.observeBalancesHidden()
}
