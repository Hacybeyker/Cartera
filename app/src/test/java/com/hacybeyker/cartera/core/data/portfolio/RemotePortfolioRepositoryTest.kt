package com.hacybeyker.cartera.core.data.portfolio

import com.hacybeyker.cartera.core.data.network.ApiCaller
import com.hacybeyker.cartera.core.data.network.CarteraHttpClient
import com.hacybeyker.cartera.core.domain.AppError
import com.hacybeyker.cartera.core.domain.Money
import com.hacybeyker.cartera.core.domain.Outcome
import com.hacybeyker.cartera.core.testing.enqueueJson
import com.hacybeyker.cartera.core.testing.marketApi
import com.hacybeyker.cartera.core.testing.problemJson
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class RemotePortfolioRepositoryTest {
    private val server = MockWebServer()
    private val changes = InMemoryPortfolioChanges()
    private var token: String? = "token-1"
    private var now = Instant.parse("2026-11-07T15:00:00Z")
    private val clock = object : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC

        override fun withZone(zone: ZoneId?): Clock = this

        override fun instant(): Instant = now
    }
    private lateinit var repository: RemotePortfolioRepository

    @Before
    fun setUp() {
        server.start()
        repository = RemotePortfolioRepository(
            api = server.marketApi(),
            call = ApiCaller(CarteraHttpClient.json) {},
            changes = changes,
            tokens = { token },
            clock = clock
        )
    }

    @After
    fun tearDown() = server.close()

    @Test
    fun `maps the holdings and derives the change per share`() = runTest {
        server.enqueueJson(200, portfolio(QORI))

        val portfolio = (repository.portfolio() as Outcome.Success).value
        val qori = portfolio.holdings.single()

        assertEquals("ACC-003", portfolio.accountId)
        assertEquals(2, qori.quantity)
        assertEquals("120.00", qori.averagePrice.toPlainString())
        assertEquals("115.20", qori.lastPrice.toPlainString())
        assertEquals("-0.36", qori.priceChange.toPlainString())
        assertEquals(Money("-9.60".toBigDecimal(), "USD"), portfolio.totals.gain)
        assertEquals("/api/v1/portfolio", server.takeRequest().url.encodedPath)
    }

    @Test
    fun `the portfolio is cached until an order changes the holdings`() = runTest {
        server.enqueueJson(200, portfolio(QORI))
        server.enqueueJson(200, portfolio())

        repository.portfolio()
        repository.portfolio()
        assertEquals(1, server.requestCount)

        changes.notifyChanged()
        val refreshed = (repository.portfolio() as Outcome.Success).value

        assertEquals(2, server.requestCount)
        assertEquals(1, changes.revision)
        assertEquals(emptyList<Any>(), refreshed.holdings)
    }

    @Test
    fun `another session never sees the previous portfolio`() = runTest {
        server.enqueueJson(200, portfolio(QORI))
        server.enqueueJson(200, portfolio())

        repository.portfolio()
        token = "token-2"
        repository.portfolio()

        assertEquals(2, server.requestCount)
    }

    @Test
    fun `failures are not cached`() = runTest {
        server.enqueueJson(500, problemJson("INTERNAL_ERROR", 500), "application/problem+json")
        server.enqueueJson(200, portfolio(QORI))

        assertEquals(Outcome.Failure(AppError.Server), repository.portfolio())
        assertEquals(1, (repository.portfolio() as Outcome.Success).value.holdings.size)
    }

    @Test
    fun `a holding without shares is a server error, not a crash`() = runTest {
        server.enqueueJson(200, portfolio(QORI.replace("\"quantity\":2", "\"quantity\":0")))

        assertEquals(Outcome.Failure(AppError.Server), repository.portfolio())
    }

    @Test
    fun `without a window the kept portfolio is reused however long ago it was obtained`() = runTest {
        server.enqueueJson(200, portfolio(QORI))

        repository.portfolio()
        now += Duration.ofHours(8)
        repository.portfolio()

        assertEquals(1, server.requestCount)
    }

    @Test
    fun `with a window the kept portfolio is reused up to its last instant and asked again after it`() = runTest {
        server.enqueueJson(200, portfolio(QORI))
        server.enqueueJson(200, portfolio())
        repository.portfolio()

        repository.recentPortfolio(WINDOW)
        now += WINDOW
        val reused = (repository.recentPortfolio(WINDOW) as Outcome.Success).value
        assertEquals(1, server.requestCount)
        assertEquals(1, reused.holdings.size)

        now += Duration.ofMillis(1)
        val asked = (repository.recentPortfolio(WINDOW) as Outcome.Success).value

        assertEquals(2, server.requestCount)
        assertEquals(emptyList<Any>(), asked.holdings)
    }

    @Test
    fun `what a window asks again is kept for everyone and its window starts over`() = runTest {
        server.enqueueJson(200, portfolio(QORI))
        server.enqueueJson(200, portfolio())
        repository.portfolio()
        now += Duration.ofSeconds(7)
        repository.recentPortfolio(WINDOW)

        now += Duration.ofSeconds(4)
        val recent = (repository.recentPortfolio(WINDOW) as Outcome.Success).value
        val kept = (repository.portfolio() as Outcome.Success).value

        assertEquals(2, server.requestCount)
        assertEquals(emptyList<Any>(), recent.holdings)
        assertEquals(recent, kept)
    }

    @Test
    fun `with nothing kept a window asks once, like without it`() = runTest {
        server.enqueueJson(200, portfolio(QORI))

        repository.recentPortfolio(WINDOW)
        repository.recentPortfolio(WINDOW)

        assertEquals(1, server.requestCount)
    }

    @Test
    fun `inside the window an order or another session still asks again`() = runTest {
        repeat(3) { server.enqueueJson(200, portfolio(QORI)) }
        repository.portfolio()

        changes.notifyChanged()
        repository.recentPortfolio(WINDOW)
        assertEquals(2, server.requestCount)

        token = "token-2"
        repository.recentPortfolio(WINDOW)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `a portfolio obtained after the current time does not count as recent`() = runTest {
        repeat(2) { server.enqueueJson(200, portfolio(QORI)) }
        repository.portfolio()

        now -= Duration.ofMinutes(10)
        repository.recentPortfolio(WINDOW)

        assertEquals(2, server.requestCount)
    }

    @Test
    fun `when asking again fails the error comes back and what was kept is still reused without a window`() = runTest {
        server.enqueueJson(200, portfolio(QORI))
        server.enqueueJson(500, problemJson("INTERNAL_ERROR", 500), "application/problem+json")
        repository.portfolio()
        now += Duration.ofSeconds(7)

        assertEquals(Outcome.Failure(AppError.Server), repository.recentPortfolio(WINDOW))
        assertEquals(1, (repository.portfolio() as Outcome.Success).value.holdings.size)
        assertEquals(2, server.requestCount)
    }

    private fun portfolio(vararg holdings: String) =
        """{"accountId":"ACC-003","currency":"USD","holdings":[${holdings.joinToString(",")}],"totals":{}}"""

    private companion object {
        val WINDOW: Duration = Duration.ofSeconds(5)
        const val QORI = """{"symbol":"QORI","name":"Qori Gold","quantity":2,""" +
            """"averagePrice":{"value":"120.00","currency":"USD"},"lastPrice":{"value":"115.20","currency":"USD"},""" +
            """"marketValue":{"value":"230.40","currency":"USD"},"dayChange":{"value":"-0.72","currency":"USD"}}"""
    }
}
