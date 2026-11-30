package com.hacybeyker.cartera.navigation.deeplink

import android.content.Intent

/**
 * El enlace con el que se abrió la app, sin validar; `null` si el Intent no trae uno. Los extras no se leen. Al volver
 * desde Recientes el sistema repite el Intent original: ese enlace ya se atendió y no cuenta.
 */
fun Intent.incomingLink(): String? {
    val isReplayed = flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
    return dataString?.takeIf { action == Intent.ACTION_VIEW && !isReplayed }
}
