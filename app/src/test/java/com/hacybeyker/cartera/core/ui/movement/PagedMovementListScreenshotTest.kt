package com.hacybeyker.cartera.core.ui.movement

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.hacybeyker.cartera.core.testing.captureLightAndDark
import com.hacybeyker.cartera.core.testing.testMovement
import com.hacybeyker.cartera.core.ui.paging.PagedList
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel5)
class PagedMovementListScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun scrolledWithBackToTop() = compose.captureLightAndDark("movimientos_volver_arriba") {
        PagedMovementList(
            movements = PagedList((1..20).map { testMovement(it) }),
            tags = MovementListTags(list = "movimientos_lista", prefix = "movimientos"),
            onMovementClick = {},
            onLoadMore = {},
            onRetryLoadMore = {},
            modifier = Modifier.fillMaxSize(),
            state = rememberLazyListState(initialFirstVisibleItemIndex = 4)
        )
    }
}
