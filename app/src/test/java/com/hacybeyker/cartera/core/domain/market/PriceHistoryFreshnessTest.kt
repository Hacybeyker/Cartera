package com.hacybeyker.cartera.core.domain.market

import com.hacybeyker.cartera.core.testing.TestClock
import java.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceHistoryFreshnessTest {
    private val savedAt = Instant.parse("2026-11-07T15:00:00Z")

    /** El reloj arranca en [savedAt]: lo que avance el tiempo virtual es la antigüedad de lo guardado. */
    private fun TestScope.freshness() = PriceHistoryFreshness(TestClock(testScheduler, savedAt))

    @Test
    fun `the long ranges are stored and the day is not`() = runTest {
        val freshness = freshness()

        assertEquals(
            listOf(HistoryRange.WEEK, HistoryRange.MONTH, HistoryRange.YEAR),
            HistoryRange.entries.filter(freshness::isStored)
        )
    }

    @Test
    fun `the week is valid until one hour has passed`() = runTest {
        val freshness = freshness()

        advanceTimeBy(HOUR - SECOND)
        assertTrue(freshness.isFresh(HistoryRange.WEEK, savedAt))

        advanceTimeBy(SECOND)
        assertFalse(freshness.isFresh(HistoryRange.WEEK, savedAt))
    }

    @Test
    fun `the month is valid until six hours have passed`() = runTest {
        val freshness = freshness()

        advanceTimeBy(6 * HOUR - SECOND)
        assertTrue(freshness.isFresh(HistoryRange.MONTH, savedAt))

        advanceTimeBy(SECOND)
        assertFalse(freshness.isFresh(HistoryRange.MONTH, savedAt))
    }

    @Test
    fun `each range has its own validity`() = runTest {
        val freshness = freshness()

        advanceTimeBy(2 * HOUR)

        assertFalse(freshness.isFresh(HistoryRange.WEEK, savedAt))
        assertTrue(freshness.isFresh(HistoryRange.MONTH, savedAt))
    }

    @Test
    fun `the year is valid when it has just been saved`() = runTest {
        val freshness = freshness()

        assertTrue(freshness.isFresh(HistoryRange.YEAR, savedAt))
    }

    @Test
    fun `the year has expired after thirty days`() = runTest {
        val freshness = freshness()

        advanceTimeBy(30 * DAY)

        assertFalse(freshness.isFresh(HistoryRange.YEAR, savedAt))
    }

    @Test
    fun `the day is never valid`() = runTest {
        val freshness = freshness()

        assertFalse(freshness.isFresh(HistoryRange.DAY, savedAt))
    }

    @Test
    fun `what was saved after the current time is not valid`() = runTest {
        val freshness = freshness()

        assertFalse(freshness.isFresh(HistoryRange.WEEK, savedAt.plusSeconds(1)))
        assertFalse(freshness.isFresh(HistoryRange.YEAR, savedAt.plusSeconds(1)))
    }

    private companion object {
        const val SECOND = 1_000L
        const val HOUR = 3_600 * SECOND
        const val DAY = 24 * HOUR
    }
}
