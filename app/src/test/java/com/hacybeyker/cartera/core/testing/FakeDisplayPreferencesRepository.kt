package com.hacybeyker.cartera.core.testing

import com.hacybeyker.cartera.core.domain.preferences.DisplayPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * La preferencia "ocultar saldos" en memoria. Con [initial] en `null` no emite hasta el primer cambio: es el rato en
 * que lo guardado todavía no se leyó.
 */
class FakeDisplayPreferencesRepository(initial: Boolean? = false) : DisplayPreferencesRepository {
    private val balancesHidden = MutableSharedFlow<Boolean>(replay = 1).apply { initial?.let(::tryEmit) }

    var writes = 0
        private set

    override fun observeBalancesHidden(): Flow<Boolean> = balancesHidden.distinctUntilChanged()

    override suspend fun setBalancesHidden(hidden: Boolean) {
        writes++
        balancesHidden.emit(hidden)
    }
}
