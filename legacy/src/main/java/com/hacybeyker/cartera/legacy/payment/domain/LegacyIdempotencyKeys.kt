package com.hacybeyker.cartera.legacy.payment.domain

import javax.inject.Qualifier

/** La fábrica de claves de `:legacy`: `app` ya tiene la suya sin calificador y las dos conviven en el mismo grafo. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class LegacyIdempotencyKeys
