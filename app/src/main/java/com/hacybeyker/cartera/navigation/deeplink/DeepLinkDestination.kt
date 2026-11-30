package com.hacybeyker.cartera.navigation.deeplink

import androidx.navigation3.runtime.NavKey
import com.hacybeyker.cartera.feature.movements.ui.MovementDetailNavKey

/**
 * Destinos de los enlaces `cartera://<destino>/…`. Cada uno se llama como el host de su enlace, así ese texto no se
 * repite, y decide qué pantalla abre con los segmentos de la ruta; `null` si la ruta no es la suya.
 */
sealed interface DeepLinkDestination {
    val host: String get() = javaClass.simpleName.lowercase()

    fun navKey(segments: List<String>): NavKey?

    /** `cartera://movements/{id}` abre el Detalle de ese movimiento. */
    data object Movements : DeepLinkDestination {
        // El id de un movimiento: el número de la cuenta, la letra del tipo de operación que lo creó, si lo creó
        // una, y la secuencia (`MOV-001-0001`, `MOV-002-T0001`).
        private val movementId = Regex("""MOV-\d{3}-[A-Z]?\d{4}""")

        override fun navKey(segments: List<String>): NavKey? =
            segments.singleOrNull()?.takeIf(movementId::matches)?.let(::MovementDetailNavKey)
    }

    companion object {
        val all: List<DeepLinkDestination> = listOf(Movements)
    }
}
