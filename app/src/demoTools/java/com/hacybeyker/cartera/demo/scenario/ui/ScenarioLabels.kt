package com.hacybeyker.cartera.demo.scenario.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.hacybeyker.cartera.R
import com.hacybeyker.cartera.core.domain.flags.FeatureFlag

@StringRes
internal fun FeatureFlag.labelRes(): Int = when (this) {
    FeatureFlag.MOVEMENTS_FULL_PAGE -> R.string.scenario_movements_full_page
    FeatureFlag.ACCOUNTS_EAGER_REFRESH -> R.string.scenario_accounts_eager_refresh
    FeatureFlag.BREAKDOWN_RICH_TRANSITION -> R.string.scenario_breakdown_rich_transition
    FeatureFlag.QUOTES_FULL_REFRESH -> R.string.scenario_quotes_full_refresh
    FeatureFlag.CHART_LIVE_PATH -> R.string.scenario_chart_live_path
    FeatureFlag.BILLERS_FULL_REBIND -> R.string.scenario_billers_full_rebind
    FeatureFlag.DEBTS_MAIN_DECODE -> R.string.scenario_debts_main_decode
    FeatureFlag.STORAGE_EAGER_OPEN -> R.string.scenario_storage_eager_open
    FeatureFlag.STOCK_DETAIL_STAGED_LOAD -> R.string.scenario_stock_detail_staged_load
    FeatureFlag.EXCHANGE_DIRECT_START -> R.string.scenario_exchange_direct_start
    FeatureFlag.SESSION_WATCH_ONE_SHOT -> R.string.scenario_session_watch_one_shot
    FeatureFlag.PORTFOLIO_REUSE_WINDOW -> R.string.scenario_portfolio_reuse_window
    FeatureFlag.ACCOUNT_RESUME_LOAD -> R.string.scenario_account_resume_load
}

@Composable
internal fun ScenarioMessage.text(): String = when (this) {
    ScenarioMessage.Saved -> stringResource(R.string.scenario_saved)
    is ScenarioMessage.Rejected -> stringResource(R.string.scenario_rejected, values.joinToString())
    ScenarioMessage.DefaultsRestored -> stringResource(R.string.scenario_defaults_restored)
    ScenarioMessage.DataReset -> stringResource(R.string.scenario_data_reset)
    ScenarioMessage.DataResetFailed -> stringResource(R.string.scenario_data_reset_failed)
}
