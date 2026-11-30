package com.hacybeyker.cartera.kit.idempotency

fun interface IdempotencyKeyFactory {
    /** Una clave nueva en cada llamada: quien reintenta la misma operación reutiliza la que ya pidió. */
    fun newKey(): String
}
