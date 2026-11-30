package com.hacybeyker.cartera.demo

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hacybeyker.cartera.core.domain.flags.FeatureFlag
import com.hacybeyker.cartera.demo.scenario.ScenarioFeatureFlagSource
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric

@RunWith(AndroidJUnit4::class)
class ScenarioEntryPointsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val source = ScenarioFeatureFlagSource(context.scenarioStore())

    @Test
    fun `an adb broadcast with boolean extras turns the legacy flags on and off`() {
        val receiver = ScenarioReceiver()
        val on = Intent("${context.packageName}.demo.SET_SCENARIO")
            .putExtra("billers_full_rebind", true)
            .putExtra("debts_main_decode", true)

        receiver.onReceive(context, on)

        assertEquals(true, source.valueOf(FeatureFlag.BILLERS_FULL_REBIND))
        assertEquals(true, source.valueOf(FeatureFlag.DEBTS_MAIN_DECODE))

        receiver.onReceive(
            context,
            Intent("${context.packageName}.demo.SET_SCENARIO").putExtra("billers_full_rebind", false)
        )

        assertEquals(false, source.valueOf(FeatureFlag.BILLERS_FULL_REBIND))
        assertEquals(true, source.valueOf(FeatureFlag.DEBTS_MAIN_DECODE))
    }

    @Test
    fun `launch arguments as text turn the legacy flags on, and an invalid text leaves the flag as it was`() {
        val intent = Intent().putExtra("billers_full_rebind", "true").putExtra("debts_main_decode", "si")
        val activity = Robolectric.buildActivity(Activity::class.java, intent).get()

        LaunchArgumentsCallbacks(context.scenarioStore()).onActivityCreated(activity, null)

        assertEquals(true, source.valueOf(FeatureFlag.BILLERS_FULL_REBIND))
        assertEquals(false, source.valueOf(FeatureFlag.DEBTS_MAIN_DECODE))
    }

    @Test
    fun `launch arguments are stored while the activity is created, so its onCreate already reads the storage flag`() {
        val application = context as Application
        val callbacks = LaunchArgumentsCallbacks(context.scenarioStore())
        application.registerActivityLifecycleCallbacks(callbacks)
        try {
            assertEquals(false, source.valueOf(FeatureFlag.STORAGE_EAGER_OPEN))

            val intent = Intent().putExtra("storage_eager_open", true)
            val activity = Robolectric.buildActivity(FlagReadingActivity::class.java, intent).create().get()

            assertEquals(true, activity.storageFlagAfterSuperOnCreate)
            assertEquals(false, source.valueOf(FeatureFlag.STOCK_DETAIL_STAGED_LOAD))
            assertEquals(false, source.valueOf(FeatureFlag.EXCHANGE_DIRECT_START))
        } finally {
            application.unregisterActivityLifecycleCallbacks(callbacks)
        }
    }

    @Test
    fun `an adb broadcast turns the detail and exchange flags on and off one by one`() {
        val receiver = ScenarioReceiver()
        val action = "${context.packageName}.demo.SET_SCENARIO"

        receiver.onReceive(
            context,
            Intent(action).putExtra("stock_detail_staged_load", true).putExtra("exchange_direct_start", true)
        )

        assertEquals(true, source.valueOf(FeatureFlag.STOCK_DETAIL_STAGED_LOAD))
        assertEquals(true, source.valueOf(FeatureFlag.EXCHANGE_DIRECT_START))
        assertEquals(false, source.valueOf(FeatureFlag.STORAGE_EAGER_OPEN))

        receiver.onReceive(context, Intent(action).putExtra("stock_detail_staged_load", false))

        assertEquals(false, source.valueOf(FeatureFlag.STOCK_DETAIL_STAGED_LOAD))
        assertEquals(true, source.valueOf(FeatureFlag.EXCHANGE_DIRECT_START))
    }

    @Test
    fun `an adb broadcast turns the session watch, portfolio and account flags on and off one by one`() {
        val receiver = ScenarioReceiver()
        val action = "${context.packageName}.demo.SET_SCENARIO"

        receiver.onReceive(
            context,
            Intent(action).putExtra("session_watch_one_shot", true).putExtra("account_resume_load", true)
        )

        assertEquals(true, source.valueOf(FeatureFlag.SESSION_WATCH_ONE_SHOT))
        assertEquals(true, source.valueOf(FeatureFlag.ACCOUNT_RESUME_LOAD))
        assertEquals(false, source.valueOf(FeatureFlag.PORTFOLIO_REUSE_WINDOW))

        receiver.onReceive(
            context,
            Intent(action).putExtra("session_watch_one_shot", false).putExtra("portfolio_reuse_window", true)
        )

        assertEquals(false, source.valueOf(FeatureFlag.SESSION_WATCH_ONE_SHOT))
        assertEquals(true, source.valueOf(FeatureFlag.PORTFOLIO_REUSE_WINDOW))
        assertEquals(true, source.valueOf(FeatureFlag.ACCOUNT_RESUME_LOAD))
    }

    @Test
    fun `launch arguments turn the session watch, portfolio and account flags on as text`() {
        val intent = Intent()
            .putExtra("session_watch_one_shot", "true")
            .putExtra("portfolio_reuse_window", "true")
            .putExtra("account_resume_load", "true")
        val activity = Robolectric.buildActivity(Activity::class.java, intent).get()

        LaunchArgumentsCallbacks(context.scenarioStore()).onActivityCreated(activity, null)

        assertEquals(true, source.valueOf(FeatureFlag.SESSION_WATCH_ONE_SHOT))
        assertEquals(true, source.valueOf(FeatureFlag.PORTFOLIO_REUSE_WINDOW))
        assertEquals(true, source.valueOf(FeatureFlag.ACCOUNT_RESUME_LOAD))
        assertEquals(false, source.valueOf(FeatureFlag.EXCHANGE_DIRECT_START))
    }
}

/** Lee el interruptor donde lo lee la app: en `onCreate`, después de `super.onCreate`. */
class FlagReadingActivity : Activity() {
    var storageFlagAfterSuperOnCreate: Boolean? = null
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storageFlagAfterSuperOnCreate =
            ScenarioFeatureFlagSource(scenarioStore()).valueOf(FeatureFlag.STORAGE_EAGER_OPEN)
    }
}
