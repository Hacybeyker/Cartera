package com.hacybeyker.cartera.core.testing

/** El nombre del hilo que ejecuta esto, sin el sufijo ` @coroutine#n` que los tests de corrutinas le agregan. */
fun currentThreadName(): String = Thread.currentThread().name.substringBefore(" @")
