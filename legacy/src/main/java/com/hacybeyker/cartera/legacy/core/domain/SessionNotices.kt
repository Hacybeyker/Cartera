package com.hacybeyker.cartera.legacy.core.domain

import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Avisos de sesión expirada dentro del módulo. Los publica quien traduce los errores de red, desde el hilo de la
 * llamada, y llegan a quien deba enterarse aunque la pantalla que pidió ya no esté a la vista.
 */
@Singleton
class SessionNotices @Inject constructor() {

    fun interface Listener {
        fun onSessionExpired()
    }

    private val listeners = CopyOnWriteArrayList<Listener>()

    fun add(listener: Listener) {
        listeners += listener
    }

    fun remove(listener: Listener) {
        listeners -= listener
    }

    /** [listener] recibe solo el próximo aviso y sale del registro al recibirlo. */
    fun addOneShot(listener: Listener) {
        add(
            object : Listener {
                override fun onSessionExpired() {
                    if (listeners.remove(this)) listener.onSessionExpired()
                }
            }
        )
    }

    fun publishExpired() {
        listeners.forEach { it.onSessionExpired() }
    }
}
