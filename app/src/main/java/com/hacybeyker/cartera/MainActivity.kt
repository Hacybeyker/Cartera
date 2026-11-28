package com.hacybeyker.cartera

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.hacybeyker.cartera.core.data.biometric.device.ActivityBiometricPrompter
import com.hacybeyker.cartera.core.designsystem.CarteraTheme
import com.hacybeyker.cartera.core.domain.startup.OpenLocalStorageOnStartUseCase
import com.hacybeyker.cartera.core.ui.marks.VisibleContentMarker
import com.hacybeyker.cartera.navigation.AppShellAction
import com.hacybeyker.cartera.navigation.AppShellViewModel
import com.hacybeyker.cartera.navigation.CarteraApp
import com.hacybeyker.cartera.navigation.HiddenScreen
import com.hacybeyker.cartera.navigation.NavEntryInstaller
import com.hacybeyker.cartera.navigation.deeplink.incomingLink
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

// FragmentActivity porque BiometricPrompt la exige; sigue siendo una ComponentActivity para Compose y edge-to-edge.
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject
    lateinit var navEntryInstallers: Set<@JvmSuppressWildcards NavEntryInstaller>

    @Inject
    lateinit var hiddenScreens: Set<@JvmSuppressWildcards HiddenScreen>

    @Inject
    lateinit var biometricPrompter: ActivityBiometricPrompter

    @Inject
    lateinit var visibleContentMarkers: Set<@JvmSuppressWildcards VisibleContentMarker>

    @Inject
    lateinit var openLocalStorageOnStart: OpenLocalStorageOnStartUseCase

    private val shell: AppShellViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        biometricPrompter.attach(this)
        // Solo en la primera creación. Una Activity recreada conserva el Intent con el que nació, y su enlace ya se
        // entregó; el camino de apertura del almacenamiento se elige una vez por arranque, y aquí y no en la
        // Application porque los argumentos de arranque, que pueden cambiar los interruptores, se aplican al crear la
        // Activity.
        if (savedInstanceState == null) {
            openLocalStorageOnStart()
            deliverLink(intent)
        }
        val marker = VisibleContentMarker { mark -> visibleContentMarkers.forEach { it.onContentVisible(mark) } }
        setContent {
            CarteraTheme {
                CarteraApp(
                    extraEntries = navEntryInstallers,
                    hiddenScreens = hiddenScreens,
                    visibleContentMarker = marker,
                    viewModel = shell
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        deliverLink(intent)
    }

    private fun deliverLink(intent: Intent) {
        intent.incomingLink()?.let { link -> shell.onAction(AppShellAction.LinkReceived(link)) }
    }
}
