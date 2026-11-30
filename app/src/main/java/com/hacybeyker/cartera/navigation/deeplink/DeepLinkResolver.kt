package com.hacybeyker.cartera.navigation.deeplink

import androidx.navigation3.runtime.NavKey
import java.net.URI
import java.net.URISyntaxException
import javax.inject.Inject

/**
 * Valida un enlace de entrada y lo traduce a la pantalla que abre. Solo pasa `cartera://<destino>/<ruta>` escrito tal
 * cual: sin usuario, puerto, query, fragmento ni caracteres codificados. Cualquier otro enlace da `null`, y quien
 * llama lo descarta sin avisar.
 */
class DeepLinkResolver @Inject constructor() {

    fun resolve(link: String): NavKey? {
        val uri = link.toUriOrNull()?.takeIf { it.isAppLink() } ?: return null
        val destination = DeepLinkDestination.all.firstOrNull { it.host == uri.host }
        return destination?.navKey(uri.rawPath.orEmpty().removePrefix("/").split("/"))
    }

    private fun String.toUriOrNull(): URI? = try {
        URI(this)
    } catch (_: URISyntaxException) {
        null
    }

    // Que la autoridad sea solo el host deja fuera el usuario y el puerto (`cartera://alguien@movements:80/…`).
    private fun URI.isAppLink(): Boolean =
        scheme == SCHEME && host != null && rawAuthority == host && rawQuery == null && rawFragment == null

    private companion object {
        const val SCHEME = "cartera"
    }
}
