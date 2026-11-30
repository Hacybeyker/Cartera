package com.hacybeyker.cartera.core.domain.startup

/** Lo que la app guarda en el dispositivo: la base local y las preferencias de pantalla. */
fun interface LocalStorage {
    /** Abre la base y las preferencias, y vuelve cuando las dos quedaron abiertas. */
    fun open()
}
