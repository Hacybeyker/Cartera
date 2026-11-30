package com.hacybeyker.cartera.kit.idempotency

import java.util.UUID

class UuidIdempotencyKeyFactory : IdempotencyKeyFactory {
    override fun newKey(): String = UUID.randomUUID().toString()
}
