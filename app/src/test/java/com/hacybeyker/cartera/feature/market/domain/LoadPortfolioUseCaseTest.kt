package com.hacybeyker.cartera.feature.market.domain

import com.hacybeyker.cartera.core.domain.AppError
import com.hacybeyker.cartera.core.domain.Outcome
import com.hacybeyker.cartera.core.domain.flags.FeatureFlag
import com.hacybeyker.cartera.core.testing.FakeFeatureFlags
import com.hacybeyker.cartera.core.testing.FakePortfolioRepository
import com.hacybeyker.cartera.core.testing.TestPortfolio
import com.hacybeyker.cartera.feature.market.domain.usecase.LoadPortfolioUseCase
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class LoadPortfolioUseCaseTest {
    private val portfolio = FakePortfolioRepository()
    private val flags = FakeFeatureFlags()
    private val load = LoadPortfolioUseCase(portfolio, flags)

    @Test
    fun `it asks for the kept portfolio without a window`() = runTest {
        assertEquals(Outcome.Success(TestPortfolio), load())

        assertEquals(listOf<Duration?>(null), portfolio.windows)
    }

    @Test
    fun `with the reuse window path it asks for a portfolio obtained in the last five seconds`() = runTest {
        flags.enabled += FeatureFlag.PORTFOLIO_REUSE_WINDOW

        assertEquals(Outcome.Success(TestPortfolio), load())

        assertEquals(listOf<Duration?>(Duration.ofSeconds(5)), portfolio.windows)
    }

    @Test
    fun `both paths give back the same failure`() = runTest {
        portfolio.error = AppError.Network

        val plain = load()
        flags.enabled += FeatureFlag.PORTFOLIO_REUSE_WINDOW
        val windowed = load()

        assertEquals(Outcome.Failure(AppError.Network), plain)
        assertEquals(plain, windowed)
    }

    @Test
    fun `the path is chosen on every load`() = runTest {
        load()
        flags.enabled += FeatureFlag.PORTFOLIO_REUSE_WINDOW
        load()
        flags.enabled -= FeatureFlag.PORTFOLIO_REUSE_WINDOW
        load()

        assertEquals(listOf(null, LoadPortfolioUseCase.REUSE_WINDOW, null), portfolio.windows)
    }
}
