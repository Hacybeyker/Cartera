package com.hacybeyker.cartera.feature.movements.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.hacybeyker.cartera.core.designsystem.CarteraTheme
import com.hacybeyker.cartera.core.ui.movement.MovementListUiState
import com.hacybeyker.cartera.core.ui.paging.PagedList
import com.hacybeyker.cartera.core.ui.preview.previewAccounts
import com.hacybeyker.cartera.core.ui.preview.previewMovements
import com.hacybeyker.cartera.feature.movements.ui.account.AccountMovementsAction
import com.hacybeyker.cartera.feature.movements.ui.account.AccountMovementsContent
import com.hacybeyker.cartera.feature.movements.ui.account.AccountMovementsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** La cabecera de Movimientos de cuenta con la preferencia "ocultar saldos". */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class AccountMovementsContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val actions = mutableListOf<AccountMovementsAction>()
    private val loaded = AccountMovementsUiState(
        account = previewAccounts[1],
        list = MovementListUiState(isLoading = false, movements = PagedList(previewMovements))
    )
    private var uiState by mutableStateOf(loaded)

    private fun show(state: AccountMovementsUiState) {
        uiState = state
        compose.setContent {
            CarteraTheme(dynamicColor = false) {
                Surface {
                    AccountMovementsContent(
                        uiState = uiState,
                        onAction = { actions += it },
                        onBack = {},
                        onMovementClick = {}
                    )
                }
            }
        }
    }

    @Test
    fun `with the balances hidden the header shows the mask and the movements keep their amounts`() {
        show(loaded.copy(balancesHidden = true))

        compose.onNodeWithTag(AccountMovementsTestTags.BALANCE).assertTextEquals("••••")
        compose.onNodeWithTag(AccountMovementsTestTags.list.item("MOV-002-0001")).assert(hasText("-S/ 1,379.23"))
        compose.onNodeWithTag(AccountMovementsTestTags.list.item("MOV-001-0001")).assert(hasText("+S/ 5,200.00"))
    }

    @Test
    fun `with the preference off the header shows the balance`() {
        show(loaded)

        compose.onNodeWithTag(AccountMovementsTestTags.BALANCE).assertTextEquals("S/ 2,300.00")
    }

    @Test
    fun `an account without movements also hides its balance`() {
        show(loaded.copy(list = MovementListUiState(isLoading = false), balancesHidden = true))

        compose.onNodeWithTag(AccountMovementsTestTags.BALANCE).assertTextEquals("••••")
    }

    @Test
    fun `hiding and showing the balance repaints the header at the same height and asks for nothing`() {
        show(loaded)
        val balance = compose.onNodeWithTag(AccountMovementsTestTags.BALANCE)
        val height = balance.getUnclippedBoundsInRoot().height

        uiState = loaded.copy(balancesHidden = true)
        compose.waitForIdle()
        balance.assertTextEquals("••••")
        assertEquals(height, balance.getUnclippedBoundsInRoot().height)

        uiState = loaded
        compose.waitForIdle()
        balance.assertTextEquals("S/ 2,300.00")
        assertEquals(height, balance.getUnclippedBoundsInRoot().height)
        assertEquals(emptyList<AccountMovementsAction>(), actions)
    }
}
