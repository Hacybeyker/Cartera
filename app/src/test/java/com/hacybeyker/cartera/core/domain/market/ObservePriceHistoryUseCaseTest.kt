package com.hacybeyker.cartera.core.domain.market

import com.hacybeyker.cartera.core.domain.AppError
import com.hacybeyker.cartera.core.testing.FakeMarketRepository
import com.hacybeyker.cartera.core.testing.FakePriceHistoryDao
import com.hacybeyker.cartera.core.testing.TestClock
import com.hacybeyker.cartera.core.testing.observePriceHistoryUseCase
import java.time.Instant
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObservePriceHistoryUseCaseTest {
    private val market = FakeMarketRepository()
    private val dao = FakePriceHistoryDao()

    private fun TestScope.useCase() =
        observePriceHistoryUseCase(market, TestClock(testScheduler, Instant.parse("2026-11-07T15:00:00Z")), dao)

    private fun List<PriceHistoryLoad>.steps(): List<String> = map { load ->
        when (load) {
            PriceHistoryLoad.Loading -> "loading"
            is PriceHistoryLoad.Loaded -> "loaded ${load.history.range.wireName}"
            is PriceHistoryLoad.Failed -> "failed ${load.error}"
        }
    }

    @Test
    fun `the day is asked every time and never stored`() = runTest {
        val observePriceHistory = useCase()

        val first = observePriceHistory("QORI", HistoryRange.DAY).toList()
        val second = observePriceHistory("QORI", HistoryRange.DAY).toList()

        assertEquals(listOf("loading", "loaded 1D"), first.steps())
        assertEquals(first, second)
        assertEquals(listOf("QORI/1D", "QORI/1D"), market.requests)
        assertTrue(dao.saved.isEmpty())
    }

    @Test
    fun `a day that fails is the error`() = runTest {
        market.historyError = AppError.Network

        val loads = useCase()("QORI", HistoryRange.DAY).toList()

        assertEquals(listOf(PriceHistoryLoad.Loading, PriceHistoryLoad.Failed(AppError.Network)), loads)
    }

    @Test
    fun `a long range is asked the first time and then comes from what was stored`() = runTest {
        val observePriceHistory = useCase()

        val first = observePriceHistory("QORI", HistoryRange.MONTH).toList()
        val second = observePriceHistory("QORI", HistoryRange.MONTH).toList()

        assertEquals(listOf("loading", "loaded 1M"), first.steps())
        assertEquals(listOf("loaded 1M"), second.steps())
        assertEquals(listOf("QORI/1M"), market.requests)
        assertEquals(listOf("1M"), dao.saved.map { it.range })
    }

    @Test
    fun `a long range that expired is shown from what was stored and asked again`() = runTest {
        val observePriceHistory = useCase()
        observePriceHistory("QORI", HistoryRange.WEEK).toList()
        advanceTimeBy(2 * HOUR)

        val loads = observePriceHistory("QORI", HistoryRange.WEEK).toList()

        assertEquals(listOf("loaded 1W", "loaded 1W"), loads.steps())
        assertEquals(listOf("QORI/1W", "QORI/1W"), market.requests)
    }

    private companion object {
        const val HOUR = 3_600_000L
    }
}
