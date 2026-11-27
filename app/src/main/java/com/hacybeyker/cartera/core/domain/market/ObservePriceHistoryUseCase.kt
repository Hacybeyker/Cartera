package com.hacybeyker.cartera.core.domain.market

import com.hacybeyker.cartera.core.domain.Outcome
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * El historial de un rango para el gráfico. 1D se pide siempre al servidor; los rangos largos salen de lo guardado y
 * se vuelven a pedir cuando vence su vigencia ([PriceHistoryFreshness]).
 */
class ObservePriceHistoryUseCase @Inject constructor(
    private val getPriceHistory: GetPriceHistoryUseCase,
    private val histories: PriceHistoryRepository,
    private val freshness: PriceHistoryFreshness
) {
    operator fun invoke(symbol: String, range: HistoryRange): Flow<PriceHistoryLoad> =
        if (freshness.isStored(range)) histories.history(symbol, range) else requested(symbol, range)

    private fun requested(symbol: String, range: HistoryRange): Flow<PriceHistoryLoad> = flow {
        emit(PriceHistoryLoad.Loading)
        when (val outcome = getPriceHistory(symbol, range)) {
            is Outcome.Success -> emit(PriceHistoryLoad.Loaded(outcome.value))
            is Outcome.Failure -> emit(PriceHistoryLoad.Failed(outcome.error))
        }
    }
}
