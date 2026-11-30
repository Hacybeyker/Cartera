package com.hacybeyker.cartera.navigation.deeplink

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.hacybeyker.cartera.feature.home.ui.HomeNavKey
import com.hacybeyker.cartera.navigation.bringToTop

/**
 * Abre el enlace pendiente cuando la entrada ya terminó (Home está en la pila) y avisa con [onOpened] para que deje
 * de estar pendiente. Mientras no haya enlace no lee la pila.
 */
@Composable
fun PendingLinkEffect(pendingLink: NavKey?, backStack: NavBackStack<NavKey>, onOpened: () -> Unit) {
    if (pendingLink == null || HomeNavKey !in backStack) return
    val currentOnOpened by rememberUpdatedState(onOpened)
    LaunchedEffect(pendingLink) {
        backStack.bringToTop(pendingLink)
        currentOnOpened()
    }
}
