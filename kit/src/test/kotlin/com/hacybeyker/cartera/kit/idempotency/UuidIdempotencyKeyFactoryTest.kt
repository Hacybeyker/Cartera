package com.hacybeyker.cartera.kit.idempotency

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UuidIdempotencyKeyFactoryTest {

    @Test
    fun `uuid keys are new each time`() {
        val keys = UuidIdempotencyKeyFactory()

        assertNotEquals(keys.newKey(), keys.newKey())
    }

    @Test
    fun `the idempotency keys are random uuids and never repeat`() {
        val factory = UuidIdempotencyKeyFactory()

        val keys = List(50) { factory.newKey() }

        assertEquals(50, keys.toSet().size)
        assertTrue(keys.all { Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}").matches(it) })
        assertNotEquals(keys[0], keys[1])
    }
}
