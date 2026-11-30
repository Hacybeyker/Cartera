package com.hacybeyker.cartera.feature.market.domain

import com.hacybeyker.cartera.core.domain.AppError
import com.hacybeyker.cartera.core.domain.Money
import com.hacybeyker.cartera.core.domain.Outcome
import com.hacybeyker.cartera.core.domain.flags.FeatureFlag
import com.hacybeyker.cartera.core.domain.market.HistoryRange
import com.hacybeyker.cartera.core.domain.market.MarketRepository
import com.hacybeyker.cartera.core.domain.portfolio.Portfolio
import com.hacybeyker.cartera.core.domain.portfolio.PortfolioRepository
import com.hacybeyker.cartera.core.testing.FakeFeatureFlags
import com.hacybeyker.cartera.core.testing.FakeMarketRepository
import com.hacybeyker.cartera.core.testing.FakePortfolioRepository
import com.hacybeyker.cartera.core.testing.testQuote
import com.hacybeyker.cartera.feature.market.domain.usecase.LoadStockDetailUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoadStockDetailUseCaseTest {
    private val market = FakeMarketRepository()
    private val portfolio = FakePortfolioRepository()
    private val flags = FakeFeatureFlags()
    private val load = LoadStockDetailUseCase(market, portfolio, flags)

    @Test
    fun `brings the stock, its history and the own holding valued at that price`() = runTest {
        market.stocks = market.stocks.map { if (it.symbol == "QORI") testQuote("QORI", "116.20", "0.64") else it }

        val overview = (load("QORI", HistoryRange.MONTH) as Outcome.Success).value

        assertEquals("116.20", overview.stock.quote.last.toPlainString())
        assertEquals(HistoryRange.MONTH, overview.history.range)
        assertEquals(Money("232.40".toBigDecimal(), "USD"), overview.holding?.marketValue)
        assertEquals(listOf("QORI", "QORI/1M"), market.requests)
        assertEquals(1, portfolio.calls)
    }

    @Test
    fun `a stock that is not held has no holding`() = runTest {
        val overview = (load("LIMA", HistoryRange.DAY) as Outcome.Success).value

        assertNull(overview.holding)
    }

    @Test
    fun `a missing stock wins over other failures`() = runTest {
        portfolio.error = AppError.Network

        assertEquals(Outcome.Failure(AppError.NotFound), load("NOPE", HistoryRange.DAY))
    }

    @Test
    fun `a failed history or portfolio fails the load`() = runTest {
        market.historyError = AppError.Server
        assertEquals(Outcome.Failure(AppError.Server), load("QORI", HistoryRange.DAY))

        market.historyError = null
        portfolio.error = AppError.Network
        assertEquals(Outcome.Failure(AppError.Network), load("QORI", HistoryRange.DAY))
    }

    @Test
    fun `with the flag off the history and the portfolio are asked before the stock answers`() = runTest {
        market.stockGate = CompletableDeferred()
        market.historyGate = CompletableDeferred()

        val loading = async { load("QORI", HistoryRange.DAY) }
        runCurrent()

        assertEquals(listOf("QORI", "QORI/1D"), market.requests)
        assertEquals(1, portfolio.calls)
        assertFalse(loading.isCompleted)

        market.stockGate?.complete(Unit)
        market.historyGate?.complete(Unit)
        assertTrue(loading.await() is Outcome.Success)
    }

    @Test
    fun `with the flag on each request waits for the answer of the one before`() = runTest {
        flags.enabled += FeatureFlag.STOCK_DETAIL_STAGED_LOAD
        market.stockGate = CompletableDeferred()
        market.historyGate = CompletableDeferred()

        val loading = async { load("QORI", HistoryRange.DAY) }
        runCurrent()
        assertEquals(listOf("QORI"), market.requests)
        assertEquals(0, portfolio.calls)

        market.stockGate?.complete(Unit)
        runCurrent()
        assertEquals(listOf("QORI", "QORI/1D"), market.requests)
        assertEquals(0, portfolio.calls)

        market.historyGate?.complete(Unit)
        assertTrue(loading.await() is Outcome.Success)
        assertEquals(listOf("QORI", "QORI/1D"), market.requests)
        assertEquals(1, portfolio.calls)
    }

    @Test
    fun `both paths bring the same detail with the same requests`() = runTest {
        val atOnce = load("QORI", HistoryRange.DAY)
        val requests = market.requests.toList()
        market.requests.clear()

        flags.enabled += FeatureFlag.STOCK_DETAIL_STAGED_LOAD
        val inStages = load("QORI", HistoryRange.DAY)

        assertTrue(atOnce is Outcome.Success)
        assertEquals(atOnce, inStages)
        assertEquals(requests, market.requests)
        assertEquals(2, portfolio.calls)
    }

    @Test
    fun `both paths fail alike, and a missing stock still wins`() = runTest {
        portfolio.error = AppError.Network

        val atOnce = load("NOPE", HistoryRange.DAY)
        flags.enabled += FeatureFlag.STOCK_DETAIL_STAGED_LOAD
        val inStages = load("NOPE", HistoryRange.DAY)

        assertEquals(Outcome.Failure(AppError.NotFound), atOnce)
        assertEquals(atOnce, inStages)
        assertEquals(listOf("NOPE", "NOPE/1D", "NOPE", "NOPE/1D"), market.requests)
        assertEquals(2, portfolio.calls)
    }

    @Test
    fun `the timeline of each path with three answers of 400 ms`() = runTest {
        val latency = 400L
        val timedMarket = object : MarketRepository by market {
            override suspend fun stock(symbol: String) = delayed { market.stock(symbol) }

            override suspend fun history(symbol: String, range: HistoryRange) = delayed {
                market.history(symbol, range)
            }

            private suspend fun <T> delayed(answer: suspend () -> T): T {
                delay(latency)
                return answer()
            }
        }
        val timedPortfolio = object : PortfolioRepository by portfolio {
            override suspend fun portfolio(): Outcome<Portfolio> {
                delay(latency)
                return portfolio.portfolio()
            }
        }
        val timedLoad = LoadStockDetailUseCase(timedMarket, timedPortfolio, flags)

        timedLoad("QORI", HistoryRange.DAY)
        assertEquals(latency, currentTime)

        flags.enabled += FeatureFlag.STOCK_DETAIL_STAGED_LOAD
        timedLoad("QORI", HistoryRange.DAY)
        assertEquals(latency + 3 * latency, currentTime)
    }
}
