package com.hacybeyker.cartera.feature.home.ui

import androidx.compose.material3.Surface
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.hacybeyker.cartera.core.designsystem.CarteraTheme
import com.hacybeyker.cartera.core.ui.account.AccountsSheetTestTags
import com.hacybeyker.cartera.feature.home.ui.exchange.ExchangeAccountRole
import com.hacybeyker.cartera.feature.home.ui.exchange.ExchangeContent
import com.hacybeyker.cartera.feature.home.ui.exchange.ExchangeUiState
import com.hacybeyker.cartera.feature.home.ui.exchange.previewExchange
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Cambio entrega la preferencia "ocultar saldos" a su selector de cuentas. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class ExchangeContentTest {
    @get:Rule
    val compose = createComposeRule()

    /** De dólares a soles: el selector del destino ofrece las dos cuentas en soles. */
    private val choosingDestination = previewExchange.copy(accountSheetFor = ExchangeAccountRole.DESTINATION)

    private fun show(uiState: ExchangeUiState) {
        compose.setContent {
            CarteraTheme(dynamicColor = false) {
                Surface { ExchangeContent(uiState = uiState, onAction = {}) }
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `with the balances hidden the destination selector shows the mask on each account`() {
        show(choosingDestination.copy(balancesHidden = true))

        compose.onNodeWithTag(AccountsSheetTestTags.item("ACC-001"))
            .assert(hasText("Cuenta Sueldo") and hasText("S/ ••••") and !hasText("S/ 8,450.75"))
        compose.onNodeWithTag(AccountsSheetTestTags.item("ACC-002"))
            .assert(hasText("Cuenta Gastos") and hasText("S/ ••••") and !hasText("S/ 2,300.00"))
    }

    @Test
    fun `with the preference off the destination selector shows the balances`() {
        show(choosingDestination)

        compose.onNodeWithTag(AccountsSheetTestTags.item("ACC-001")).assert(hasText("S/ 8,450.75"))
        compose.onNodeWithTag(AccountsSheetTestTags.item("ACC-002")).assert(hasText("S/ 2,300.00"))
    }
}
