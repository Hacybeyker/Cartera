package com.hacybeyker.cartera.core.data.market.history

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.hacybeyker.cartera.core.testing.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PriceHistoryDaoTest {
    private val dispatcher = StandardTestDispatcher()
    private val database = inMemoryDatabase(dispatcher)
    private val dao = database.priceHistoryDao()

    private val week = PriceHistoryEntity(
        symbol = "QORI",
        range = "1W",
        currency = "USD",
        points = listOf(
            StoredPricePoint(ts = "2026-11-06T10:00-05:00", price = "114.80"),
            StoredPricePoint(ts = "2026-11-07T10:00-05:00", price = "115.20")
        ),
        savedAt = 1_000
    )

    @After
    fun tearDown() = database.close()

    @Test
    fun `nothing is stored at first`() = runTest(dispatcher) {
        assertNull(dao.observe("QORI", "1W").first())
    }

    @Test
    fun `what is saved is read back whole`() = runTest(dispatcher) {
        dao.upsert(week)

        assertEquals(week, dao.observe("QORI", "1W").first())
    }

    @Test
    fun `saving a range again replaces what was stored`() = runTest(dispatcher) {
        val newer = week.copy(points = listOf(StoredPricePoint("2026-11-08T10:00-05:00", "116.00")), savedAt = 2_000)
        dao.upsert(week)

        dao.upsert(newer)

        assertEquals(newer, dao.observe("QORI", "1W").first())
    }

    @Test
    fun `each symbol and each range has its own row`() = runTest(dispatcher) {
        val month = week.copy(range = "1M", savedAt = 2_000)
        val other = week.copy(symbol = "ANDM", savedAt = 3_000)

        listOf(week, month, other).forEach { dao.upsert(it) }

        assertEquals(week, dao.observe("QORI", "1W").first())
        assertEquals(month, dao.observe("QORI", "1M").first())
        assertEquals(other, dao.observe("ANDM", "1W").first())
        assertNull(dao.observe("ANDM", "1M").first())
    }

    @Test
    fun `counts one per symbol and range saved`() = runTest(dispatcher) {
        assertEquals(0, dao.count().first())

        listOf(week, week.copy(range = "1M"), week.copy(savedAt = 2_000)).forEach { dao.upsert(it) }

        assertEquals(2, dao.count().first())
    }

    @Test
    fun `the reading emits again when its row is saved`() = runTest(dispatcher) {
        dao.observe("QORI", "1W").test {
            assertNull(awaitItem())

            dao.upsert(week)
            assertEquals(week, awaitItem())

            dao.upsert(week.copy(savedAt = 2_000))
            assertEquals(2_000L, awaitItem()?.savedAt)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
