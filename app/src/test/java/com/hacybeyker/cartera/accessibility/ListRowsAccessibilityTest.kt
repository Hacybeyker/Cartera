package com.hacybeyker.cartera.accessibility

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.hacybeyker.cartera.core.designsystem.CarteraTheme
import com.hacybeyker.cartera.core.testing.testMovement
import com.hacybeyker.cartera.core.ui.movement.MovementListTags
import com.hacybeyker.cartera.core.ui.movement.PagedMovementList
import com.hacybeyker.cartera.core.ui.paging.PagedList
import com.hacybeyker.cartera.core.ui.preview.previewAccounts
import com.hacybeyker.cartera.core.ui.preview.previewPortfolio
import com.hacybeyker.cartera.core.ui.preview.previewQuotes
import com.hacybeyker.cartera.feature.home.ui.market.MarketContent
import com.hacybeyker.cartera.feature.home.ui.market.MarketTestTags
import com.hacybeyker.cartera.feature.home.ui.market.MarketUiState
import com.hacybeyker.cartera.feature.home.ui.market.PortfolioHeader
import com.hacybeyker.cartera.feature.home.ui.market.StockItem
import com.hacybeyker.cartera.feature.home.ui.more.MoreContent
import com.hacybeyker.cartera.feature.home.ui.more.MoreTestTags
import com.hacybeyker.cartera.feature.home.ui.more.MoreUiState
import com.hacybeyker.cartera.feature.home.ui.overview.AccountsTabActions
import com.hacybeyker.cartera.feature.home.ui.overview.OverviewContent
import com.hacybeyker.cartera.feature.home.ui.overview.OverviewTestTags
import com.hacybeyker.cartera.feature.home.ui.overview.OverviewUiState
import com.hacybeyker.cartera.feature.market.ui.portfolio.PortfolioContent
import com.hacybeyker.cartera.feature.market.ui.portfolio.PortfolioTestTags
import com.hacybeyker.cartera.feature.market.ui.portfolio.PortfolioUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Las filas que se tocan en las listas se anuncian como un solo botón, con todo su texto. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class ListRowsAccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    private val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
    private val loadedMarket = MarketUiState(
        isLoading = false,
        stocks = previewQuotes.map(StockItem::from),
        portfolio = PortfolioHeader.from(previewPortfolio)
    )

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        CarteraTheme(dynamicColor = false) {
            Surface { content() }
        }
    }

    @Test
    fun `a movement row is one button that reads its description, date and amount`() {
        val tags = MovementListTags(list = "movimientos_lista", prefix = "movimientos")
        show {
            PagedMovementList(
                movements = PagedList(listOf(testMovement(1))),
                tags = tags,
                onMovementClick = {},
                onLoadMore = {},
                onRetryLoadMore = {},
                modifier = Modifier.fillMaxSize()
            )
        }

        compose.onNodeWithTag(tags.item("MOV-002-0001"))
            .assert(isButton)
            .assertHasClickAction()
            .assert(hasText("Movimiento 1") and hasText("06/11/2026 13:32") and hasText("-S/ 1.00"))
    }

    @Test
    fun `an account row of the overview is one button that reads its alias, number and balance`() {
        show {
            OverviewContent(
                uiState = OverviewUiState(isLoading = false, firstName = "Ana", accounts = previewAccounts),
                onAction = {},
                accountsActions = AccountsTabActions(onAccountClick = {}, onTransferClick = {}),
                onMenuClick = {}
            ) {}
        }

        compose.onNodeWithTag(OverviewTestTags.account("ACC-001"))
            .assert(isButton)
            .assertHasClickAction()
            .assert(hasText("Cuenta Sueldo") and hasText("****4821") and hasText("S/ 8,450.75"))
    }

    @Test
    fun `the options of more are buttons`() {
        show {
            MoreContent(
                uiState = MoreUiState(isLoading = false, fullName = "Ana Torres"),
                version = "0.1.0",
                onAction = {},
                onLegacyClick = {},
                onSecurityClick = {}
            )
        }

        listOf(MoreTestTags.SECURITY, MoreTestTags.LEGACY, MoreTestTags.LOG_OUT, MoreTestTags.VERSION).forEach { tag ->
            compose.onNodeWithTag(tag).assert(isButton).assertHasClickAction()
        }
        compose.onNodeWithTag(MoreTestTags.VERSION).assert(hasText("Versión") and hasText("0.1.0"))
    }

    @Test
    fun `the portfolio card and the stocks of the market are buttons`() {
        show { MarketContent(uiState = loadedMarket, onAction = {}, onStockClick = {}, onPortfolioClick = {}) }

        compose.onNodeWithTag(MarketTestTags.PORTFOLIO).assert(isButton).assertHasClickAction()
        compose.onNodeWithTag(MarketTestTags.stock("ANDM"))
            .assert(isButton)
            .assertHasClickAction()
            .assert(hasText("ANDM") and hasText("Andina Minerals"))
    }

    @Test
    fun `the stocks are buttons on the full refresh path too`() {
        show {
            MarketContent(
                uiState = loadedMarket.copy(fullRefresh = true),
                onAction = {},
                onStockClick = {},
                onPortfolioClick = {}
            )
        }

        compose.onNodeWithTag(MarketTestTags.stock("ANDM")).assert(isButton).assertHasClickAction()
    }

    @Test
    fun `a holding is one button and the portfolio summary reads as a single element`() {
        show {
            PortfolioContent(
                uiState = PortfolioUiState().loaded(previewPortfolio),
                onAction = {},
                onBack = {},
                onStockClick = {}
            )
        }

        compose.onNodeWithTag(PortfolioTestTags.holding("ANDM"))
            .assert(isButton)
            .assertHasClickAction()
            .assert(hasText("ANDM") and hasText("Andina Minerals"))
        compose.onNode(
            hasText("Valor de mercado") and
                hasText("Ganancia o pérdida", substring = true) and
                hasText("hoy", substring = true)
        ).assertExists()
    }
}
