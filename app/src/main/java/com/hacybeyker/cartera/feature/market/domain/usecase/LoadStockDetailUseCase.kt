package com.hacybeyker.cartera.feature.market.domain.usecase

import com.hacybeyker.cartera.core.domain.Outcome
import com.hacybeyker.cartera.core.domain.flags.FeatureFlag
import com.hacybeyker.cartera.core.domain.flags.FeatureFlags
import com.hacybeyker.cartera.core.domain.flatMap
import com.hacybeyker.cartera.core.domain.map
import com.hacybeyker.cartera.core.domain.market.HistoryRange
import com.hacybeyker.cartera.core.domain.market.MarketRepository
import com.hacybeyker.cartera.core.domain.market.PriceHistory
import com.hacybeyker.cartera.core.domain.market.StockDetail
import com.hacybeyker.cartera.core.domain.portfolio.Portfolio
import com.hacybeyker.cartera.core.domain.portfolio.PortfolioRepository
import com.hacybeyker.cartera.feature.market.domain.model.StockOverview
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * Detalle de acción: `GET /market/stocks/{symbol}`, su historial en [range] y `GET /portfolio`. Si la acción no
 * existe gana ese error, así se ve "no encontrada" aunque falle otra llamada. El camino de carga se elige en cada
 * carga con [FeatureFlag.STOCK_DETAIL_STAGED_LOAD]: las tres llamadas a la vez o por etapas, con el mismo resultado.
 */
class LoadStockDetailUseCase @Inject constructor(
    private val market: MarketRepository,
    private val portfolio: PortfolioRepository,
    private val flags: FeatureFlags
) {
    suspend operator fun invoke(symbol: String, range: HistoryRange): Outcome<StockOverview> =
        if (flags.isEnabled(FeatureFlag.STOCK_DETAIL_STAGED_LOAD)) {
            loadInStages(symbol, range)
        } else {
            loadAtOnce(symbol, range)
        }

    private suspend fun loadAtOnce(symbol: String, range: HistoryRange): Outcome<StockOverview> = coroutineScope {
        val stock = async { market.stock(symbol) }
        val history = async { market.history(symbol, range) }
        val holdings = async { portfolio.portfolio() }
        overview(symbol, stock.await(), history.await(), holdings.await())
    }

    private suspend fun loadInStages(symbol: String, range: HistoryRange): Outcome<StockOverview> {
        val stock = market.stock(symbol)
        val history = market.history(symbol, range)
        val holdings = portfolio.portfolio()
        return overview(symbol, stock, history, holdings)
    }

    private fun overview(
        symbol: String,
        stock: Outcome<StockDetail>,
        history: Outcome<PriceHistory>,
        holdings: Outcome<Portfolio>
    ): Outcome<StockOverview> = stock.flatMap { detail ->
        history.flatMap { points ->
            holdings.map { current ->
                StockOverview(
                    stock = detail,
                    history = points,
                    holding = current.holdings.firstOrNull { it.symbol == symbol }?.withQuote(detail.quote)
                )
            }
        }
    }
}
