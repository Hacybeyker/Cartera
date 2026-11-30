package com.hacybeyker.cartera.core.domain.preferences

import kotlinx.coroutines.flow.Flow

/** Lo que la persona eligió sobre cómo se ve la app. Vive en el dispositivo, no en la sesión: cerrar sesión no lo borra. */
interface DisplayPreferencesRepository {
    /** Si pidió ocultar los saldos de sus cuentas. Mientras no elija, no. */
    fun observeBalancesHidden(): Flow<Boolean>

    /** Si no se puede guardar, la preferencia queda como estaba. */
    suspend fun setBalancesHidden(hidden: Boolean)
}
