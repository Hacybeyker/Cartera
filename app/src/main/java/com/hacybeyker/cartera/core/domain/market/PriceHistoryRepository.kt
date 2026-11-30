package com.hacybeyker.cartera.core.domain.market

import com.hacybeyker.cartera.core.domain.AppError
import kotlinx.coroutines.flow.Flow

/** El historial de precios de los rangos que se guardan ([PriceHistoryFreshness.isStored]). */
interface PriceHistoryRepository {
    /**
     * Lo guardado de [range], si lo hay, y después lo que llegue al volver a pedirlo, que se pide solo si falta o
     * venció. Termina cuando ya no queda nada por llegar. Si la petición falla y había algo guardado, se queda eso.
     */
    fun history(symbol: String, range: HistoryRange): Flow<PriceHistoryLoad>
}

/** Cada paso de la carga del historial de un rango. */
sealed interface PriceHistoryLoad {
    /** No hay nada que mostrar todavía: se está pidiendo. */
    data object Loading : PriceHistoryLoad

    data class Loaded(val history: PriceHistory) : PriceHistoryLoad

    /** No hay nada guardado y la petición falló. */
    data class Failed(val error: AppError) : PriceHistoryLoad
}
