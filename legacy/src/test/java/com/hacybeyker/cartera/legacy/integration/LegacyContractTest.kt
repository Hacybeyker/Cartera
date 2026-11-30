package com.hacybeyker.cartera.legacy.integration

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegacyContractTest {
    private val contract = LegacyContract()

    @Test
    fun `builds an explicit intent for the legacy activity`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val intent = contract.createIntent(context, LegacyInput(balancesVisible = true))

        assertEquals("com.hacybeyker.cartera.legacy.ui.LegacyActivity", intent.component?.className)
        assertEquals(context.packageName, intent.component?.packageName)
    }

    @Test
    fun `the intent carries the input, with the balances shown or not`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        listOf(true, false).forEach { visible ->
            val input = LegacyInput(balancesVisible = visible)

            assertEquals(input, LegacyContract.inputOf(contract.createIntent(context, input)))
        }
    }

    @Test
    fun `an intent without the input shows the balances`() {
        assertEquals(LegacyInput(balancesVisible = true), LegacyContract.inputOf(Intent()))
    }

    @Test
    fun `leaving the module without a result is a dismissal`() {
        assertEquals(LegacyResult.Dismissed, contract.parseResult(Activity.RESULT_CANCELED, null))
    }

    @Test
    fun `an ok result without a known payload is also a dismissal`() {
        assertEquals(LegacyResult.Dismissed, contract.parseResult(Activity.RESULT_OK, Intent()))
    }

    @Test
    fun `the result the activity sets when a payment was made is a payment`() {
        assertEquals(LegacyResult.Paid, contract.parseResult(Activity.RESULT_OK, LegacyContract.paidResult()))
    }

    @Test
    fun `a payment flag without an ok result is still a dismissal`() {
        assertEquals(
            LegacyResult.Dismissed,
            contract.parseResult(Activity.RESULT_CANCELED, LegacyContract.paidResult())
        )
    }

    @Test
    fun `an ok result with the flag off is a dismissal`() {
        val intent = Intent().putExtra(LegacyContract.EXTRA_PAID, false)

        assertEquals(LegacyResult.Dismissed, contract.parseResult(Activity.RESULT_OK, intent))
    }

    @Test
    fun `the marks are the names the scope fixes`() {
        assertEquals(
            listOf("legacy_empresas", "legacy_recibos", "legacy_constancia"),
            listOf(LegacyMarks.BILLERS, LegacyMarks.DEBTS, LegacyMarks.VOUCHER)
        )
    }
}
