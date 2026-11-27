package com.hacybeyker.cartera.core.ui.movement

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hacybeyker.cartera.core.designsystem.CarteraTheme
import com.hacybeyker.cartera.core.domain.AppError
import com.hacybeyker.cartera.core.domain.movement.Movement
import com.hacybeyker.cartera.core.testing.testMovement
import com.hacybeyker.cartera.core.ui.paging.PagedList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PagedMovementListTest {
    @get:Rule
    val compose = createComposeRule()

    private val tags = MovementListTags(list = "movimientos_lista", prefix = "movimientos")
    private val page = (1..20).map { testMovement(it) }
    private var loadMoreRequests = 0
    private var retries = 0
    private val clicked = mutableListOf<String>()

    @Composable
    private fun Content(list: PagedList<Movement>, fontScale: Float = 1f) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            CarteraTheme(dynamicColor = false) {
                Surface {
                    PagedMovementList(
                        movements = list,
                        tags = tags,
                        onMovementClick = { clicked += it },
                        onLoadMore = { loadMoreRequests++ },
                        onRetryLoadMore = { retries++ },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    private fun show(list: PagedList<Movement>) = compose.setContent { Content(list) }

    @Test
    fun `reaching the end asks for the next page once`() {
        show(PagedList(page, nextCursor = "MOV-002-0020"))
        compose.waitForIdle()
        assertEquals(0, loadMoreRequests)

        compose.onNodeWithTag(tags.list).performScrollToNode(hasTestTag(tags.item("MOV-002-0020")))
        compose.waitForIdle()

        assertEquals(1, loadMoreRequests)
    }

    @Test
    fun `the end of the list does not ask for more`() {
        show(PagedList(page, nextCursor = null))

        compose.onNodeWithTag(tags.list).performScrollToNode(hasTestTag(tags.item("MOV-002-0020")))
        compose.waitForIdle()

        assertEquals(0, loadMoreRequests)
    }

    @Test
    fun `a failed load more shows the retry row and keeps the items`() {
        show(PagedList(page, nextCursor = "MOV-002-0020", loadMoreError = AppError.Network))

        compose.onNodeWithTag(tags.list).performScrollToNode(hasTestTag(tags.retryLoadMore))
        compose.onNodeWithTag(tags.retryLoadMore).performClick()

        assertEquals(1, retries)
        assertEquals(0, loadMoreRequests)
        compose.onNodeWithTag(tags.list).performScrollToNode(hasTestTag(tags.item("MOV-002-0001")))
        compose.onNodeWithTag(tags.item("MOV-002-0001")).performClick()
        assertEquals(listOf("MOV-002-0001"), clicked)
    }

    @Test
    fun `with the default font the amount sits beside the description`() {
        show(PagedList(page.take(1)))

        val description = compose.onNodeWithText("Movimiento 1", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val amount = compose.onNodeWithText("-S/ 1.00", useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertTrue("El monto va a la derecha de la descripción", amount.left >= description.right)
    }

    @Test
    fun `with a large font the amount goes under the date and the description keeps the width`() {
        compose.setContent { Content(PagedList(page.take(1)), fontScale = 2f) }

        val description = compose.onNodeWithText("Movimiento 1", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val date = compose.onNodeWithText("06/11/2026 13:32", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val amount = compose.onNodeWithText("-S/ 1.00", useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertTrue("El monto va debajo de la fecha", amount.top >= date.bottom)
        assertEquals(description.left, amount.left)
    }

    @Test
    fun `at the start of the list there is no back to top button`() {
        show(PagedList(page))

        compose.onNodeWithTag(tags.backToTop).assertDoesNotExist()
    }

    @Test
    fun `the back to top button shows once the first row is gone and hides back at the start`() {
        show(PagedList(page))

        compose.onNodeWithTag(tags.list).performScrollToNode(hasTestTag(tags.item("MOV-002-0020")))
        compose.onNodeWithTag(tags.backToTop).assertIsDisplayed()
        compose.onNodeWithContentDescription("Volver arriba").assertIsDisplayed()

        compose.onNodeWithTag(tags.list).performScrollToIndex(0)
        compose.onNodeWithTag(tags.backToTop).assertDoesNotExist()
    }

    @Test
    fun `back to top returns to the first row without asking for another page`() {
        show(PagedList(page, nextCursor = "MOV-002-0020"))
        compose.onNodeWithTag(tags.list).performScrollToNode(hasTestTag(tags.item("MOV-002-0020")))
        compose.waitForIdle()
        val requestsAtTheEnd = loadMoreRequests

        compose.onNodeWithTag(tags.backToTop).performClick()
        compose.waitForIdle()

        compose.onNodeWithTag(tags.item("MOV-002-0001")).assertIsDisplayed()
        compose.onNodeWithTag(tags.backToTop).assertDoesNotExist()
        assertEquals(requestsAtTheEnd, loadMoreRequests)
    }

    @Test
    fun `the last row can be scrolled clear of the back to top button`() {
        show(PagedList(page))

        compose.onNodeWithTag(tags.list).performScrollToIndex(page.lastIndex)
        compose.onNodeWithTag(tags.list).performTouchInput { swipeUp() }
        compose.waitForIdle()

        val lastRow = compose.onNodeWithTag(tags.item("MOV-002-0020")).getUnclippedBoundsInRoot()
        val button = compose.onNodeWithTag(tags.backToTop).getUnclippedBoundsInRoot()
        assertTrue("La última fila queda bajo el botón", lastRow.bottom <= button.top)
    }

    @Test
    fun `the button comes back with the scroll the list restores`() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Content(PagedList(page)) }
        compose.onNodeWithTag(tags.list).performScrollToNode(hasTestTag(tags.item("MOV-002-0020")))
        compose.onNodeWithTag(tags.backToTop).assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag(tags.item("MOV-002-0020")).assertIsDisplayed()
        compose.onNodeWithTag(tags.backToTop).assertIsDisplayed()
    }
}
