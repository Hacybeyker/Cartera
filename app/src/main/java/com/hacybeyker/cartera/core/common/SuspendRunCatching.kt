package com.hacybeyker.cartera.core.common

import kotlinx.coroutines.CancellationException

/**
 * `runCatching` para código `suspend`: devuelve el fallo de [block] como [Result], pero deja pasar la cancelación.
 * `runCatching` la atraparía como un fallo más y la corrutina seguiría trabajando después de cancelada.
 */
// Atrapar Exception es el propósito del helper: quien lo usa decide qué hacer con cada fallo.
@Suppress("TooGenericExceptionCaught")
suspend fun <T> suspendRunCatching(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (cancellation: CancellationException) {
    throw cancellation
} catch (exception: Exception) {
    Result.failure(exception)
}
