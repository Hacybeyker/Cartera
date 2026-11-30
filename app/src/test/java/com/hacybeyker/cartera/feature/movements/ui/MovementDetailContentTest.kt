package com.hacybeyker.cartera.feature.movements.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.hacybeyker.cartera.core.designsystem.CarteraTheme
import com.hacybeyker.cartera.core.ui.LoadUiState
import com.hacybeyker.cartera.core.ui.marks.LocalVisibleContentMarker
import com.hacybeyker.cartera.core.ui.marks.VisibleContentMarker
import com.hacybeyker.cartera.feature.movements.FakeMovementDetailRepository
import com.hacybeyker.cartera.feature.movements.TestDetail
import com.hacybeyker.cartera.feature.movements.domain.usecase.GetMovementDetailUseCase
import com.hacybeyker.cartera.feature.movements.ui.detail.MovementDetailAction
import com.hacybeyker.cartera.feature.movements.ui.detail.MovementDetailContent
import com.hacybeyker.cartera.feature.movements.ui.detail.MovementDetailMessage
import com.hacybeyker.cartera.feature.movements.ui.detail.MovementDetailScreen
import com.hacybeyker.cartera.feature.movements.ui.detail.MovementDetailUiState
import com.hacybeyker.cartera.feature.movements.ui.detail.MovementDetailViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class MovementDetailContentTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val repository = FakeMovementDetailRepository()
    private val actions = mutableListOf<MovementDetailAction>()
    private val marks = mutableListOf<String>()
    private var uiState by mutableStateOf(
        MovementDetailUiState(detail = LoadUiState(isLoading = false, content = TestDetail))
    )

    @Composable
    private fun Content() {
        CarteraTheme(dynamicColor = false) {
            Surface {
                MovementDetailContent(
                    uiState = uiState,
                    onAction = { actions += it },
                    onBack = {},
                    onBreakdownClick = {}
                )
            }
        }
    }

    @Composable
    private fun Screen(viewModel: MovementDetailViewModel) {
        CompositionLocalProvider(LocalVisibleContentMarker provides VisibleContentMarker { marks += it }) {
            CarteraTheme(dynamicColor = false) {
                Surface {
                    MovementDetailScreen(
                        movementId = MOVEMENT_ID,
                        onBack = {},
                        onBreakdownClick = {},
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    private fun newViewModel() = MovementDetailViewModel(MOVEMENT_ID, GetMovementDetailUseCase(repository))

    private fun copiedText(): String? = ApplicationProvider.getApplicationContext<Context>()
        .getSystemService(ClipboardManager::class.java)
        .primaryClip
        ?.getItemAt(0)
        ?.text
        ?.toString()

    @Test
    fun `copy leaves the operation number in the clipboard and tells who holds the state`() {
        compose.setContent { Content() }

        compose.onNodeWithContentDescription("Copiar número de operación").assertIsDisplayed()
        compose.onNodeWithTag(MovementDetailTestTags.COPY_OPERATION_NUMBER).performClick()
        compose.waitForIdle()

        assertEquals("20000001", copiedText())
        assertEquals(listOf<MovementDetailAction>(MovementDetailAction.OperationNumberCopied), actions)
    }

    @Test
    fun `without a pending message there is no snackbar`() {
        compose.setContent { Content() }

        compose.onNodeWithTag(MovementDetailTestTags.MESSAGE).assertDoesNotExist()
    }

    @Test
    fun `a pending message is shown in a snackbar and confirmed once it is gone`() {
        uiState = uiState.copy(userMessage = MovementDetailMessage.OPERATION_NUMBER_COPIED)
        compose.setContent { Content() }

        compose.onNodeWithTag(MovementDetailTestTags.MESSAGE).assertIsDisplayed()
        compose.onNodeWithText("Número de operación copiado").assertIsDisplayed()
        assertEquals(emptyList<MovementDetailAction>(), actions)

        compose.mainClock.advanceTimeBy(SNACKBAR_MILLIS)
        compose.waitForIdle()

        assertEquals(listOf<MovementDetailAction>(MovementDetailAction.UserMessageShown), actions)
        compose.onNodeWithTag(MovementDetailTestTags.MESSAGE).assertDoesNotExist()
    }

    @Test
    fun `the whole round shows the message once and does not repeat the content mark`() {
        val viewModel = newViewModel()
        compose.setContent { Screen(viewModel) }
        compose.waitForIdle()

        compose.onNodeWithTag(MovementDetailTestTags.COPY_OPERATION_NUMBER).performClick()
        compose.onNodeWithTag(MovementDetailTestTags.MESSAGE).assertIsDisplayed()
        compose.mainClock.advanceTimeBy(SNACKBAR_MILLIS)
        compose.waitForIdle()

        assertNull(viewModel.uiState.value.userMessage)
        compose.onNodeWithTag(MovementDetailTestTags.MESSAGE).assertDoesNotExist()
        assertEquals(listOf(MovementDetailTestTags.MARK), marks)
        assertEquals(listOf(MOVEMENT_ID), repository.requested)
    }

    @Test
    fun `a message still on screen survives the recreation of the view and is confirmed once`() {
        val viewModel = newViewModel()
        compose.setContent { Screen(viewModel) }
        compose.onNodeWithTag(MovementDetailTestTags.COPY_OPERATION_NUMBER).performClick()
        compose.onNodeWithTag(MovementDetailTestTags.MESSAGE).assertIsDisplayed()

        compose.activityRule.scenario.recreate()
        compose.activityRule.scenario.onActivity { activity -> activity.setContent { Screen(viewModel) } }

        compose.onNodeWithTag(MovementDetailTestTags.MESSAGE).assertIsDisplayed()
        assertEquals(MovementDetailMessage.OPERATION_NUMBER_COPIED, viewModel.uiState.value.userMessage)

        compose.mainClock.advanceTimeBy(SNACKBAR_MILLIS)
        compose.waitForIdle()

        assertNull(viewModel.uiState.value.userMessage)
        compose.onNodeWithTag(MovementDetailTestTags.MESSAGE).assertDoesNotExist()
        assertEquals(listOf(MOVEMENT_ID), repository.requested)
    }

    @Test
    fun `after the process dies the restored screen loads again without the message`() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            // Como tras la muerte del proceso: se restaura lo guardado y el ViewModel nace de nuevo.
            val viewModel = remember { newViewModel() }
            Screen(viewModel)
        }
        compose.onNodeWithTag(MovementDetailTestTags.COPY_OPERATION_NUMBER).performClick()
        compose.onNodeWithTag(MovementDetailTestTags.MESSAGE).assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        compose.onNodeWithTag(MovementDetailTestTags.MESSAGE).assertDoesNotExist()
        compose.onNodeWithTag(MovementDetailTestTags.AMOUNT).assertIsDisplayed()
        assertEquals(listOf(MOVEMENT_ID, MOVEMENT_ID), repository.requested)
    }

    private companion object {
        const val MOVEMENT_ID = "MOV-002-0001"

        // Más que lo que dura un snackbar corto (4 s), con margen para su animación de salida.
        const val SNACKBAR_MILLIS = 10_000L
    }
}
