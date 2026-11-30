package com.hacybeyker.cartera.feature.home.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.hacybeyker.cartera.core.designsystem.CarteraTheme
import com.hacybeyker.cartera.core.testing.TestAccounts
import com.hacybeyker.cartera.core.ui.preview.previewAccounts
import com.hacybeyker.cartera.feature.home.ui.overview.AccountsTabActions
import com.hacybeyker.cartera.feature.home.ui.overview.OverviewAction
import com.hacybeyker.cartera.feature.home.ui.overview.OverviewContent
import com.hacybeyker.cartera.feature.home.ui.overview.OverviewTestTags
import com.hacybeyker.cartera.feature.home.ui.overview.OverviewUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Inicio · Cuentas con la preferencia "ocultar saldos". */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class OverviewContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<OverviewAction>()
    private var uiState by mutableStateOf(OverviewUiState(isLoading = false, firstName = "Ana"))

    private fun show(state: OverviewUiState) {
        uiState = state
        compose.setContent {
            CarteraTheme(dynamicColor = false) {
                Surface {
                    OverviewContent(
                        uiState = uiState,
                        onAction = { actions += it },
                        accountsActions = AccountsTabActions(onAccountClick = {}, onTransferClick = {}),
                        onMenuClick = {}
                    ) {}
                }
            }
        }
    }

    @Test
    fun `with the balances hidden an account in soles shows the mask in place of its balance`() {
        show(uiState.copy(accounts = TestAccounts, balancesHidden = true))

        compose.onNodeWithTag(OverviewTestTags.account("ACC-001"))
            .assert(hasText("Cuenta Sueldo") and hasText("****4821") and hasText("S/ ••••"))
        compose.onNodeWithTag(OverviewTestTags.account("ACC-002"))
            .assert(hasText("Cuenta Gastos") and hasText("****9034") and hasText("S/ ••••"))
        compose.onNodeWithText("S/ 8,450.75").assertDoesNotExist()
        compose.onNodeWithText("S/ 2,300.00").assertDoesNotExist()
    }

    @Test
    fun `with the preference off every account shows its balance, in soles and in dollars`() {
        show(uiState.copy(accounts = previewAccounts))

        compose.onNodeWithTag(OverviewTestTags.account("ACC-001")).assert(hasText("S/ 8,450.75"))
        compose.onNodeWithTag(OverviewTestTags.account("ACC-002")).assert(hasText("S/ 2,300.00"))
        compose.onNodeWithTag(OverviewTestTags.account("ACC-003")).assert(hasText("US$ 1,050.20"))
        compose.onAllNodes(hasText("••••", substring = true)).assertCountEquals(0)
    }

    @Test
    fun `hiding and showing the balances repaints the rows at the same height and asks for nothing`() {
        show(uiState.copy(accounts = TestAccounts))
        val row = compose.onNodeWithTag(OverviewTestTags.account("ACC-001"))
        val height = row.getUnclippedBoundsInRoot().height

        uiState = uiState.copy(balancesHidden = true)
        compose.waitForIdle()
        row.assert(hasText("S/ ••••"))
        assertEquals(height, row.getUnclippedBoundsInRoot().height)

        uiState = uiState.copy(balancesHidden = false)
        compose.waitForIdle()
        row.assert(hasText("S/ 8,450.75"))
        assertEquals(height, row.getUnclippedBoundsInRoot().height)
        assertEquals(emptyList<OverviewAction>(), actions)
    }
}
