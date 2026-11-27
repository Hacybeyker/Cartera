package com.hacybeyker.cartera.core.data.market.history

import com.hacybeyker.cartera.core.domain.Outcome
import com.hacybeyker.cartera.core.domain.market.HistoryRange
import com.hacybeyker.cartera.core.domain.market.MarketRepository
import com.hacybeyker.cartera.core.domain.market.PriceHistoryFreshness
import com.hacybeyker.cartera.core.domain.market.PriceHistoryLoad
import com.hacybeyker.cartera.core.domain.market.PriceHistoryRepository
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile

/**
 * El historial de los rangos largos, con la base como única fuente de lo que se muestra: entrega lo guardado y, si
 * falta o venció ([PriceHistoryFreshness]), lo pide a [remote] y lo reemplaza. Lo nuevo llega por la misma lectura
 * de la base, no por la respuesta.
 */
class OfflineFirstPriceHistoryRepository @Inject constructor(
    private val dao: PriceHistoryDao,
    private val remote: MarketRepository,
    private val freshness: PriceHistoryFreshness,
    private val clock: Clock
) : PriceHistoryRepository {

    override fun history(symbol: String, range: HistoryRange): Flow<PriceHistoryLoad> = flow {
        var requested = false
        // Cualquier escritura en la tabla hace que la lectura emita otra vez: sin repetidos, la fila que llega
        // después de pedir es la que se acaba de guardar.
        val rows = dao.observe(symbol, range.wireName).distinctUntilChanged()
        emitAll(
            rows.transformWhile { row ->
                if (row != null) emit(PriceHistoryLoad.Loaded(row.toPriceHistory()))
                if (requested || row.isFresh(range)) return@transformWhile false
                requested = true
                if (row == null) emit(PriceHistoryLoad.Loading)
                when (val outcome = remote.history(symbol, range)) {
                    is Outcome.Success -> {
                        // Con la clave pedida, diga lo que diga la respuesta: es la fila que esta lectura espera.
                        val history = outcome.value.copy(symbol = symbol, range = range)
                        dao.upsert(history.toEntity(savedAt = clock.instant()))
                        true
                    }
                    is Outcome.Failure -> {
                        if (row == null) emit(PriceHistoryLoad.Failed(outcome.error))
                        false
                    }
                }
            }
        )
    }

    private fun PriceHistoryEntity?.isFresh(range: HistoryRange): Boolean =
        this != null && freshness.isFresh(range, Instant.ofEpochMilli(savedAt))
}
