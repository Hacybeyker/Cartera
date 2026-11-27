package com.hacybeyker.cartera.feature.home.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hacybeyker.cartera.core.designsystem.CarteraTheme
import com.hacybeyker.cartera.core.domain.preferences.ObserveBalancesHiddenUseCase
import com.hacybeyker.cartera.core.domain.preferences.SetBalancesHiddenUseCase
import com.hacybeyker.cartera.core.testing.FakeDisplayPreferencesRepository
import com.hacybeyker.cartera.core.testing.FakeSessionRepository
import com.hacybeyker.cartera.core.ui.marks.LocalVisibleContentMarker
import com.hacybeyker.cartera.core.ui.marks.VisibleContentMarker
import com.hacybeyker.cartera.feature.home.FakeProfileRepository
import com.hacybeyker.cartera.feature.home.domain.usecase.GetProfileUseCase
import com.hacybeyker.cartera.feature.home.domain.usecase.LogOutUseCase
import com.hacybeyker.cartera.feature.home.ui.more.MoreScreen
import com.hacybeyker.cartera.feature.home.ui.more.MoreTestTags
import com.hacybeyker.cartera.feature.home.ui.more.MoreViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** El interruptor "Ocultar saldos" de Más, con su ViewModel sobre la preferencia guardada. */
@RunWith(AndroidJUnit4::class)
class MoreScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val profile = FakeProfileRepository()
    private val preferences = FakeDisplayPreferencesRepository()
    private val marks = mutableListOf<String>()

    private fun viewModel() = MoreViewModel(
        getProfile = GetProfileUseCase(profile),
        logOut = LogOutUseCase(FakeSessionRepository()),
        observeBalancesHidden = ObserveBalancesHiddenUseCase(preferences),
        setBalancesHidden = SetBalancesHiddenUseCase(preferences)
    )

    @Composable
    private fun Screen(viewModel: MoreViewModel) {
        CompositionLocalProvider(LocalVisibleContentMarker provides VisibleContentMarker { marks += it }) {
            CarteraTheme(dynamicColor = false) {
                MoreScreen(
                    onLegacyClick = {},
                    onSecurityClick = {},
                    onLoggedOut = {},
                    onHiddenScreenRequested = {},
                    viewModel = viewModel
                )
            }
        }
    }

    private fun show(viewModel: MoreViewModel) {
        compose.setContent { Screen(viewModel) }
        compose.waitForIdle()
    }

    private fun recreateWith(viewModel: MoreViewModel) {
        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { activity -> activity.setContent { Screen(viewModel) } }
        compose.waitForIdle()
    }

    @Test
    fun `the switch starts off and turning it on saves the preference without reporting the content again`() {
        show(viewModel())
        compose.onNodeWithTag(MoreTestTags.HIDE_BALANCES).assertIsOff()

        compose.onNodeWithTag(MoreTestTags.HIDE_BALANCES).performClick()
        compose.waitForIdle()

        compose.onNodeWithTag(MoreTestTags.HIDE_BALANCES).assertIsOn()
        assertEquals(1, preferences.writes)
        assertEquals(1, profile.calls)
        assertEquals(listOf(MoreTestTags.MORE), marks)
    }

    @Test
    fun `turning the switch off again saves it too`() {
        show(viewModel())
        compose.onNodeWithTag(MoreTestTags.HIDE_BALANCES).performClick()
        compose.waitForIdle()

        compose.onNodeWithTag(MoreTestTags.HIDE_BALANCES).performClick()
        compose.waitForIdle()

        compose.onNodeWithTag(MoreTestTags.HIDE_BALANCES).assertIsOff()
        assertEquals(2, preferences.writes)
    }

    @Test
    fun `recreating the view keeps the switch as it was saved and does not report the content again`() {
        val viewModel = viewModel()
        show(viewModel)
        compose.onNodeWithTag(MoreTestTags.HIDE_BALANCES).performClick()
        compose.waitForIdle()

        recreateWith(viewModel)

        compose.onNodeWithTag(MoreTestTags.HIDE_BALANCES).assertIsOn()
        assertEquals(1, preferences.writes)
        assertEquals(listOf(MoreTestTags.MORE), marks)
    }

    @Test
    fun `after the process dies a new screen shows the switch as it was saved`() {
        show(viewModel())
        compose.onNodeWithTag(MoreTestTags.HIDE_BALANCES).performClick()
        compose.waitForIdle()

        recreateWith(viewModel())

        compose.onNodeWithTag(MoreTestTags.HIDE_BALANCES).assertIsOn()
        assertEquals(1, preferences.writes)
    }
}
