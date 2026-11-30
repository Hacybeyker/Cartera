package com.hacybeyker.cartera.legacy.core.domain

import com.hacybeyker.cartera.legacy.integration.LegacyFeatureFlags
import javax.inject.Inject

/**
 * Sigue los avisos de sesión expirada para una pantalla, entre [start] y [stop]. Elige el camino de escucha con
 * [LegacyFeatureFlags.sessionWatchOneShot]: un oyente que dura hasta [stop], o uno de un solo aviso, que sale del
 * registro al recibirlo.
 */
class SessionWatch @Inject constructor(private val notices: SessionNotices, private val flags: LegacyFeatureFlags) {

    private var listener: SessionNotices.Listener? = null

    /** [onExpired] se llama en el hilo que publica el aviso. */
    fun start(onExpired: () -> Unit) {
        if (flags.sessionWatchOneShot()) {
            notices.addOneShot { onExpired() }
        } else {
            listener = SessionNotices.Listener { onExpired() }.also(notices::add)
        }
    }

    fun stop() {
        listener?.let(notices::remove)
        listener = null
    }
}
