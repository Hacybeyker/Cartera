package com.hacybeyker.cartera.core.domain.portfolio

import com.hacybeyker.cartera.core.domain.Outcome
import java.time.Duration

interface PortfolioRepository {
    /** Desde la caché mientras no cambien las tenencias ([PortfolioChanges]) ni la sesión. */
    suspend fun portfolio(): Outcome<Portfolio>

    /** Como [portfolio], pero lo guardado solo se reutiliza si se obtuvo hace [window] o menos; si no, se pide. */
    suspend fun recentPortfolio(window: Duration): Outcome<Portfolio>
}
