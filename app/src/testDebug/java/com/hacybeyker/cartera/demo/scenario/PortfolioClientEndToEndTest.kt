package com.hacybeyker.cartera.demo.scenario

import com.hacybeyker.cartera.core.data.market.RemoteMarketRepository
import com.hacybeyker.cartera.core.data.network.ApiCaller
import com.hacybeyker.cartera.core.data.network.ApiResult
import com.hacybeyker.cartera.core.data.network.BearerInterceptor
import com.hacybeyker.cartera.core.data.network.CarteraApi
import com.hacybeyker.cartera.core.data.network.CarteraHttpClient
import com.hacybeyker.cartera.core.data.network.MarketApi
import com.hacybeyker.cartera.core.data.network.dto.LoginRequestDto
import com.hacybeyker.cartera.core.data.portfolio.InMemoryPortfolioChanges
import com.hacybeyker.cartera.core.data.portfolio.RemotePortfolioRepository
import com.hacybeyker.cartera.core.data.session.InMemoryAccessTokenStore
import com.hacybeyker.cartera.core.domain.Outcome
import com.hacybeyker.cartera.core.domain.flags.FeatureFlag
import com.hacybeyker.cartera.core.domain.market.ObserveMarketStreamStatusUseCase
import com.hacybeyker.cartera.core.domain.market.ObserveQuotesUseCase
import com.hacybeyker.cartera.core.domain.portfolio.GetPortfolioRevisionUseCase
import com.hacybeyker.cartera.core.testing.FakeFeatureFlags
import com.hacybeyker.cartera.core.testing.FakeMarketStream
import com.hacybeyker.cartera.core.testing.MainDispatcherRule
import com.hacybeyker.cartera.demo.backend.CarteraBackend
import com.hacybeyker.cartera.demo.backend.MutableClock
import com.hacybeyker.cartera.demo.backend.fileFixtures
import com.hacybeyker.cartera.feature.home.domain.usecase.LoadMarketUseCase
import com.hacybeyker.cartera.feature.market.domain.usecase.LoadPortfolioUseCase
import com.hacybeyker.cartera.feature.market.ui.portfolio.PortfolioUiState
import com.hacybeyker.cartera.feature.market.ui.portfolio.PortfolioViewModel
import java.net.InetAddress
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * De Mercado a Mi portafolio con el cliente de verdad contra el backend embebido: qué se pide al abrir la pantalla
 * según cuánto pasó desde que Mercado cargó, con cada camino de carga.
 */
class PortfolioClientEndToEndTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = MutableClock()
    private val backend = CarteraBackend(fileFixtures, MutableClock())
    private val scenario = ScenarioStore(FakeScenarioStorage())
    private val tokens = InMemoryAccessTokenStore()
    private val caller = ApiCaller(CarteraHttpClient.json) {}
    private val calls = ConcurrentHashMap<String, AtomicInteger>()
    private val changes = InMemoryPortfolioChanges()
    private val flags = FakeFeatureFlags()
    private lateinit var client: OkHttpClient
    private lateinit var api: CarteraApi
    private lateinit var marketApi: MarketApi

    private val market by lazy { RemoteMarketRepository(marketApi, caller) }
    private val portfolio by lazy { RemotePortfolioRepository(marketApi, caller, changes, tokens, clock) }

    @Before
    fun setUp() {
        backend.start(InetAddress.getLoopbackAddress(), port = 0)
        scenario.update(mapOf("latency" to "0", "tick_ms" to "0"))
        val counter = Interceptor { chain ->
            val request = chain.request()
            calls.getOrPut("${request.method} ${request.url.encodedPath.removePrefix("/api/v1/")}") {
                AtomicInteger()
            }.incrementAndGet()
            chain.proceed(request)
        }
        client = CarteraHttpClient.okHttpClient(
            timeoutSeconds = 2,
            interceptors = listOf(BearerInterceptor(tokens), DemoScenarioInterceptor(scenario), counter)
        )
        val retrofit = CarteraHttpClient.retrofit(backend.baseUrl.toString(), client)
        api = retrofit.create(CarteraApi::class.java)
        marketApi = retrofit.create(MarketApi::class.java)
    }

    @After
    fun tearDown() {
        client.dispatcher.executorService.shutdown()
        backend.close()
    }

    @Test
    fun `opened right after Mercado loaded it asks for nothing, with either path`() = runTest {
        openMarket()

        val plain = openPortfolio()
        flags.enabled += FeatureFlag.PORTFOLIO_REUSE_WINDOW
        val windowed = openPortfolio()

        assertEquals(1, count("GET portfolio"))
        assertEquals(plain.holdings, windowed.holdings)
        assertEquals(plain.summary, windowed.summary)
    }

    @Test
    fun `opened seven seconds after Mercado loaded it asks for nothing without the reuse window path`() = runTest {
        openMarket()
        clock.now += Duration.ofSeconds(7)

        openPortfolio()

        assertEquals(1, count("GET portfolio"))
    }

    @Test
    fun `with the reuse window path, opened seven seconds after Mercado loaded it asks once and then reuses it`() =
        runTest {
            flags.enabled += FeatureFlag.PORTFOLIO_REUSE_WINDOW
            openMarket()
            clock.now += Duration.ofSeconds(7)

            val waited = openPortfolio()
            assertEquals(2, count("GET portfolio"))
            clock.now += Duration.ofSeconds(1)
            val rightAfter = openPortfolio()

            assertEquals(2, count("GET portfolio"))
            assertEquals(listOf("ANDM", "MOCH", "QORI"), waited.holdings.map { it.symbol })
            assertEquals(waited.holdings, rightAfter.holdings)
            assertEquals(1, count("GET market/stocks"))
        }

    /** Lo que hace el tab Mercado al cargar: las acciones y el portafolio, que queda en memoria. */
    private suspend fun openMarket() {
        login()
        success(LoadMarketUseCase(market, portfolio)())
        assertEquals(1, count("GET portfolio"))
    }

    /** Abre Mi portafolio y espera su contenido, como la pantalla. */
    private suspend fun openPortfolio(): PortfolioUiState {
        val stream = FakeMarketStream()
        val viewModel = PortfolioViewModel(
            loadPortfolio = LoadPortfolioUseCase(portfolio, flags),
            getPortfolioRevision = GetPortfolioRevisionUseCase(changes),
            observeQuotes = ObserveQuotesUseCase(stream),
            observeStreamStatus = ObserveMarketStreamStatusUseCase(stream)
        )
        return viewModel.uiState.first { it.contentKey == 1 }
    }

    private suspend fun login() {
        val result = caller { api.login(LoginRequestDto("ana.torres", "Cartera2026")) }
        tokens.update((result as ApiResult.Success).value.accessToken)
    }

    private fun count(call: String) = calls[call]?.get() ?: 0

    private fun <T> success(outcome: Outcome<T>): T = (outcome as Outcome.Success).value
}
