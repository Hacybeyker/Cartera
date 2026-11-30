package com.hacybeyker.cartera.feature.biometric.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hacybeyker.cartera.core.designsystem.CarteraTheme
import com.hacybeyker.cartera.core.testing.FakeBiometricAvailability
import com.hacybeyker.cartera.core.testing.FakeDeviceTokenVault
import com.hacybeyker.cartera.core.testing.FakeFirstRunRepository
import com.hacybeyker.cartera.core.testing.biometricStatus
import com.hacybeyker.cartera.core.ui.marks.LocalVisibleContentMarker
import com.hacybeyker.cartera.core.ui.marks.VisibleContentMarker
import com.hacybeyker.cartera.feature.biometric.FakeBiometricEnrollmentRepository
import com.hacybeyker.cartera.feature.biometric.domain.usecase.DisableBiometricLoginUseCase
import com.hacybeyker.cartera.feature.biometric.domain.usecase.EnableBiometricLoginUseCase
import com.hacybeyker.cartera.feature.biometric.ui.security.SecurityScreen
import com.hacybeyker.cartera.feature.biometric.ui.security.SecurityTestTags
import com.hacybeyker.cartera.feature.biometric.ui.security.SecurityViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SecurityScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val availability = FakeBiometricAvailability(available = false)
    private val vault = FakeDeviceTokenVault()
    private val enrollment = FakeBiometricEnrollmentRepository()
    private val marks = mutableListOf<String>()

    private val viewModel by lazy {
        SecurityViewModel(
            getBiometricStatus = biometricStatus(availability, vault),
            enableBiometricLogin = EnableBiometricLoginUseCase(
                availability,
                vault,
                enrollment,
                FakeFirstRunRepository()
            ),
            disableBiometricLogin = DisableBiometricLoginUseCase(vault, enrollment)
        )
    }

    @Composable
    private fun Screen() {
        CompositionLocalProvider(LocalVisibleContentMarker provides VisibleContentMarker { marks += it }) {
            CarteraTheme(dynamicColor = false) {
                SecurityScreen(onBack = {}, viewModel = viewModel)
            }
        }
    }

    private fun show() {
        compose.setContent { Screen() }
        compose.waitForIdle()
    }

    private fun leaveAndComeBack() {
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
    }

    @Test
    fun `showing the screen reads the fingerprint status once`() {
        show()

        compose.onNodeWithTag(SecurityTestTags.BIOMETRIC).assertIsNotEnabled()
        assertEquals(1, availability.checks)
    }

    @Test
    fun `coming back to the app after registering a fingerprint enables the switch`() {
        show()
        compose.onNodeWithTag(SecurityTestTags.BIOMETRIC).assertIsNotEnabled()

        availability.available = true
        leaveAndComeBack()

        compose.onNodeWithTag(SecurityTestTags.BIOMETRIC).assertIsEnabled()
        assertEquals(listOf(SecurityTestTags.MARK), marks)
    }

    @Test
    fun `coming back without changes reads the status again and keeps the screen as it was`() {
        show()

        leaveAndComeBack()

        compose.onNodeWithTag(SecurityTestTags.BIOMETRIC).assertIsNotEnabled()
        assertEquals(2, availability.checks)
        assertEquals(listOf(SecurityTestTags.MARK), marks)
    }

    @Test
    fun `recreating the view keeps what the screen showed and does not report the content again`() {
        availability.available = true
        vault.token = "dvc_1"
        show()
        compose.onNodeWithTag(SecurityTestTags.BIOMETRIC).assertIsOn()

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { activity -> activity.setContent { Screen() } }
        compose.waitForIdle()

        compose.onNodeWithTag(SecurityTestTags.BIOMETRIC).assertIsOn().assertIsEnabled()
        assertEquals(listOf(SecurityTestTags.MARK), marks)
    }
}
