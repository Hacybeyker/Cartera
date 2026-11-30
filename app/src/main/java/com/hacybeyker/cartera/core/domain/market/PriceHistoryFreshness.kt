package com.hacybeyker.cartera.core.domain.market

import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Cuánto vale el historial guardado de cada rango: 1S, una hora; 1M, seis horas; 1A, veinticuatro horas. Pasada su
 * vigencia se vuelve a pedir. 1D no se guarda: se pide siempre y su último punto sigue al canal en vivo.
 */
class PriceHistoryFreshness @Inject constructor(private val clock: Clock) {

    fun isStored(range: HistoryRange): Boolean = validity(range) != null

    /**
     * Si lo guardado en [savedAt] sigue vigente. Una hora de guardado posterior a la actual (cambió el reloj del
     * equipo) no dice nada de su antigüedad: cuenta como vencido.
     */
    fun isFresh(range: HistoryRange, savedAt: Instant): Boolean {
        val validity = validity(range) ?: return false
        val age = Duration.between(savedAt, clock.instant())
        return !age.isNegative && age < validity
    }

    private fun validity(range: HistoryRange): Duration? = when (range) {
        HistoryRange.DAY -> null
        HistoryRange.WEEK -> Duration.ofHours(1)
        HistoryRange.MONTH -> Duration.ofHours(6)
        HistoryRange.YEAR -> Duration.ofDays(24)
    }
}
