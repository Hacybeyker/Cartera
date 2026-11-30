package com.hacybeyker.cartera.core.data.market.history

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hacybeyker.cartera.core.domain.AppError
import com.hacybeyker.cartera.core.domain.Outcome
import com.hacybeyker.cartera.core.domain.map
import com.hacybeyker.cartera.core.domain.market.HistoryRange
import com.hacybeyker.cartera.core.domain.market.MarketRepository
import com.hacybeyker.cartera.core.domain.market.PriceHistory
import com.hacybeyker.cartera.core.domain.market.PriceHistoryFreshness
import com.hacybeyker.cartera.core.domain.market.PriceHistoryLoad
import com.hacybeyker.cartera.core.domain.market.PricePoint
import com.hacybeyker.cartera.core.testing.FakeMarketRepository
import com.hacybeyker.cartera.core.testing.TestClock
import com.hacybeyker.cartera.core.testing.TestQuotes
import com.hacybeyker.cartera.core.testing.inMemoryDatabase
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineFirstPriceHistoryRepositoryTest {
    private val dispatcher = StandardTestDispatcher()
    private val database = inMemoryDatabase(dispatcher)
    private val dao = database.priceHistoryDao()
    private val clock = TestClock(dispatcher.scheduler, START)
    private val market = FakeMarketRepository().apply { historyPrices = OLD_PRICES }
    private val repository = repository(market)

    private fun repository(remote: MarketRepository) =
        OfflineFirstPriceHistoryRepository(dao, remote, PriceHistoryFreshness(clock), clock)

    private suspend fun stored(range: HistoryRange): PriceHistoryEntity? = dao.observe("QORI", range.wireName).first()

    private fun List<PriceHistoryLoad>.prices(): List<List<String>?> = map { load ->
        (load as? PriceHistoryLoad.Loaded)?.history?.points?.map { it.price.toPlainString() }
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `with nothing stored it asks, stores what arrives and delivers it`() = runTest(dispatcher) {
        val loads = repository.history("QORI", HistoryRange.WEEK).toList()

        val ts = TestQuotes.first { it.symbol == "QORI" }.ts
        val expected = PriceHistory("QORI", HistoryRange.WEEK, "USD", OLD_PRICES.map { PricePoint(ts, it) })
        assertEquals(listOf(PriceHistoryLoad.Loading, PriceHistoryLoad.Loaded(expected)), loads)
        assertEquals(listOf("QORI/1W"), market.requests)
        assertEquals(START.toEpochMilli(), stored(HistoryRange.WEEK)?.savedAt)
    }

    @Test
    fun `what is stored and still valid is delivered without asking`() = runTest(dispatcher) {
        repository.history("QORI", HistoryRange.WEEK).toList()
        market.historyPrices = NEW_PRICES
        advanceTimeBy(HOUR - SECOND)

        val loads = repository.history("QORI", HistoryRange.WEEK).toList()

        assertEquals(listOf(listOf("114.80", "115.20")), loads.prices())
        assertEquals(listOf("QORI/1W"), market.requests)
    }

    @Test
    fun `what is stored and expired is delivered, asked again and replaced`() = runTest(dispatcher) {
        repository.history("QORI", HistoryRange.WEEK).toList()
        market.historyPrices = NEW_PRICES
        advanceTimeBy(HOUR + SECOND)

        val loads = repository.history("QORI", HistoryRange.WEEK).toList()

        assertEquals(listOf(listOf("114.80", "115.20"), listOf("115.90", "116.40")), loads.prices())
        assertEquals(listOf("QORI/1W", "QORI/1W"), market.requests)
        assertEquals(START.plusMillis(HOUR + SECOND).toEpochMilli(), stored(HistoryRange.WEEK)?.savedAt)
        assertEquals(listOf("115.90", "116.40"), stored(HistoryRange.WEEK)?.points?.map { it.price })
    }

    @Test
    fun `a failed request keeps what was stored`() = runTest(dispatcher) {
        repository.history("QORI", HistoryRange.WEEK).toList()
        market.historyError = AppError.Network
        advanceTimeBy(HOUR + SECOND)

        val loads = repository.history("QORI", HistoryRange.WEEK).toList()

        assertEquals(listOf(listOf("114.80", "115.20")), loads.prices())
        assertEquals(listOf("QORI/1W", "QORI/1W"), market.requests)
        assertEquals(START.toEpochMilli(), stored(HistoryRange.WEEK)?.savedAt)
    }

    @Test
    fun `a failed request with nothing stored is the error and stores nothing`() = runTest(dispatcher) {
        market.historyError = AppError.Server

        val loads = repository.history("QORI", HistoryRange.WEEK).toList()

        assertEquals(listOf(PriceHistoryLoad.Loading, PriceHistoryLoad.Failed(AppError.Server)), loads)
        assertNull(stored(HistoryRange.WEEK))
    }

    @Test
    fun `each range is stored and expires on its own`() = runTest(dispatcher) {
        repository.history("QORI", HistoryRange.WEEK).toList()
        repository.history("QORI", HistoryRange.MONTH).toList()
        advanceTimeBy(2 * HOUR)

        repository.history("QORI", HistoryRange.WEEK).toList()
        repository.history("QORI", HistoryRange.MONTH).toList()

        assertEquals(listOf("QORI/1W", "QORI/1M", "QORI/1W"), market.requests)
        assertEquals(START.toEpochMilli(), stored(HistoryRange.MONTH)?.savedAt)
    }

    @Test
    fun `the month is asked again after six hours`() = runTest(dispatcher) {
        repository.history("QORI", HistoryRange.MONTH).toList()
        advanceTimeBy(6 * HOUR - SECOND)
        repository.history("QORI", HistoryRange.MONTH).toList()
        assertEquals(listOf("QORI/1M"), market.requests)

        advanceTimeBy(2 * SECOND)
        repository.history("QORI", HistoryRange.MONTH).toList()

        assertEquals(listOf("QORI/1M", "QORI/1M"), market.requests)
    }

    @Test
    fun `the year just stored is delivered without asking`() = runTest(dispatcher) {
        repository.history("QORI", HistoryRange.YEAR).toList()

        val loads = repository.history("QORI", HistoryRange.YEAR).toList()

        assertEquals(listOf(listOf("114.80", "115.20")), loads.prices())
        assertEquals(listOf("QORI/1Y"), market.requests)
    }

    @Test
    fun `the year stored thirty days ago is asked again`() = runTest(dispatcher) {
        repository.history("QORI", HistoryRange.YEAR).toList()
        market.historyPrices = NEW_PRICES
        advanceTimeBy(30 * DAY)

        val loads = repository.history("QORI", HistoryRange.YEAR).toList()

        assertEquals(listOf(listOf("114.80", "115.20"), listOf("115.90", "116.40")), loads.prices())
        assertEquals(listOf("QORI/1Y", "QORI/1Y"), market.requests)
    }

    @Test
    fun `what arrives is stored under the symbol and the range that were asked`() = runTest(dispatcher) {
        val loads = repository(StubSingleExampleMarket(market)).history("QORI", HistoryRange.WEEK).toList()

        val delivered = (loads.last() as PriceHistoryLoad.Loaded).history
        assertEquals("QORI", delivered.symbol)
        assertEquals(HistoryRange.WEEK, delivered.range)
        assertEquals(listOf("114.80", "115.20"), stored(HistoryRange.WEEK)?.points?.map { it.price })
    }

    /** Como un mock del contrato: responde siempre el mismo ejemplo, sea cual sea la acción y el rango pedidos. */
    private class StubSingleExampleMarket(private val market: FakeMarketRepository) : MarketRepository by market {
        override suspend fun history(symbol: String, range: HistoryRange): Outcome<PriceHistory> =
            market.history(symbol, range).map { it.copy(symbol = "ANDM", range = HistoryRange.DAY) }
    }

    private companion object {
        val START: Instant = Instant.parse("2026-11-07T15:00:00Z")
        val OLD_PRICES = listOf("114.80", "115.20").map { it.toBigDecimal() }
        val NEW_PRICES = listOf("115.90", "116.40").map { it.toBigDecimal() }
        const val SECOND = 1_000L
        const val HOUR = 3_600 * SECOND
        const val DAY = 24 * HOUR
    }
}
