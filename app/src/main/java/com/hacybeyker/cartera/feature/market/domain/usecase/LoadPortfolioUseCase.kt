package com.hacybeyker.cartera.feature.market.domain.usecase

import com.hacybeyker.cartera.core.domain.Outcome
import com.hacybeyker.cartera.core.domain.flags.FeatureFlag
import com.hacybeyker.cartera.core.domain.flags.FeatureFlags
import com.hacybeyker.cartera.core.domain.portfolio.Portfolio
import com.hacybeyker.cartera.core.domain.portfolio.PortfolioRepository
import java.time.Duration
import javax.inject.Inject

/**
 * Las tenencias que muestra Mi portafolio, que Mercado suele dejar en memoria. Elige el camino de carga con
 * [FeatureFlag.PORTFOLIO_REUSE_WINDOW]: lo guardado se reutiliza mientras no cambien las tenencias, o solo dentro de
 * [REUSE_WINDOW] desde que se obtuvo.
 */
class LoadPortfolioUseCase @Inject constructor(
    private val portfolio: PortfolioRepository,
    private val flags: FeatureFlags
) {
    suspend operator fun invoke(): Outcome<Portfolio> = if (flags.isEnabled(FeatureFlag.PORTFOLIO_REUSE_WINDOW)) {
        portfolio.recentPortfolio(REUSE_WINDOW)
    } else {
        portfolio.portfolio()
    }

    companion object {
        val REUSE_WINDOW: Duration = Duration.ofSeconds(5)
    }
}
