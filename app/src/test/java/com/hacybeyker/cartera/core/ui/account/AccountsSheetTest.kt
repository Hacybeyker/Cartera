package com.hacybeyker.cartera.core.ui.account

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
import com.hacybeyker.cartera.core.domain.account.Account
import com.hacybeyker.cartera.core.testing.TestAccounts
import com.hacybeyker.cartera.core.ui.preview.previewAccounts
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** El selector de cuentas con la preferencia "ocultar saldos". */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class AccountsSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private var balancesHidden by mutableStateOf(false)
    private val selected = mutableListOf<String>()

    private fun show(accounts: List<Account>, hidden: Boolean) {
        balancesHidden = hidden
        compose.setContent {
            CarteraTheme(dynamicColor = false) {
                AccountsSheet(
                    accounts = accounts,
                    selectedAccountId = "ACC-002",
                    balancesHidden = balancesHidden,
                    onSelect = { selected += it },
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `with the balances hidden an account in soles shows the mask in place of its balance`() {
        show(TestAccounts, hidden = true)

        compose.onNodeWithTag(AccountsSheetTestTags.item("ACC-001"))
            .assert(hasText("Cuenta Sueldo") and hasText("****4821") and hasText("S/ ••••"))
        compose.onNodeWithTag(AccountsSheetTestTags.item("ACC-002"))
            .assert(hasText("Cuenta Gastos") and hasText("****9034") and hasText("S/ ••••"))
        compose.onNodeWithText("S/ 8,450.75").assertDoesNotExist()
        compose.onNodeWithText("S/ 2,300.00").assertDoesNotExist()
    }

    @Test
    fun `with the preference off every account shows its balance, in soles and in dollars`() {
        show(previewAccounts, hidden = false)

        compose.onNodeWithTag(AccountsSheetTestTags.item("ACC-001")).assert(hasText("S/ 8,450.75"))
        compose.onNodeWithTag(AccountsSheetTestTags.item("ACC-002")).assert(hasText("S/ 2,300.00"))
        compose.onNodeWithTag(AccountsSheetTestTags.item("ACC-003")).assert(hasText("US$ 1,050.20"))
        compose.onAllNodes(hasText("••••", substring = true)).assertCountEquals(0)
    }

    @Test
    fun `hiding and showing the balances repaints the options at the same height and chooses nothing`() {
        show(TestAccounts, hidden = false)
        val option = compose.onNodeWithTag(AccountsSheetTestTags.item("ACC-001"))
        val height = option.getUnclippedBoundsInRoot().height

        balancesHidden = true
        compose.waitForIdle()
        option.assert(hasText("S/ ••••"))
        assertEquals(height, option.getUnclippedBoundsInRoot().height)

        balancesHidden = false
        compose.waitForIdle()
        option.assert(hasText("S/ 8,450.75"))
        assertEquals(height, option.getUnclippedBoundsInRoot().height)
        assertEquals(emptyList<String>(), selected)
    }
}
