package com.hacybeyker.cartera.core.domain.startup

import com.hacybeyker.cartera.core.domain.flags.FeatureFlag
import com.hacybeyker.cartera.core.domain.flags.FeatureFlags
import javax.inject.Inject
import javax.inject.Provider

/**
 * Elige, al abrir la app, el camino de apertura del almacenamiento local: con
 * [FeatureFlag.STORAGE_EAGER_OPEN] queda abierto antes de la primera pantalla; sin él, cada parte se abre con su
 * primer uso.
 */
class OpenLocalStorageOnStartUseCase @Inject constructor(
    private val flags: FeatureFlags,
    // Provider: sin el interruptor, ni la base ni las preferencias se construyen aquí.
    private val storage: Provider<LocalStorage>
) {
    operator fun invoke() {
        if (flags.isEnabled(FeatureFlag.STORAGE_EAGER_OPEN)) storage.get().open()
    }
}
