package com.hacybeyker.cartera.legacy.core.domain

import com.hacybeyker.cartera.legacy.testing.FakeLegacyFeatureFlags
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionWatchTest {
    private val notices = SessionNotices()
    private val flags = FakeLegacyFeatureFlags()
    private val closed = mutableListOf<Int>()

    /** Una visita a una pantalla: empieza a escuchar al crearse y deja de hacerlo al destruirse. */
    private fun visit(screen: Int, during: () -> Unit = {}) {
        val watch = SessionWatch(notices, flags)
        watch.start { closed += screen }
        during()
        watch.stop()
    }

    @Test
    fun `a screen that is watching closes with the notice`() {
        visit(1) { notices.publishExpired() }

        assertEquals(listOf(1), closed)
    }

    @Test
    fun `after five visits a notice reaches none of their listeners`() {
        (1..VISITS).forEach { visit(it) }

        notices.publishExpired()

        assertEquals(emptyList<Int>(), closed)
    }

    @Test
    fun `stopping without having started, or twice, does nothing`() {
        val watch = SessionWatch(notices, flags)

        watch.stop()
        watch.start { closed += 1 }
        watch.stop()
        watch.stop()
        notices.publishExpired()

        assertEquals(emptyList<Int>(), closed)
    }

    @Test
    fun `with the one shot path a screen that is watching closes with the notice`() {
        flags.sessionWatchOneShot = true

        visit(1) { notices.publishExpired() }

        assertEquals(listOf(1), closed)
    }

    @Test
    fun `with the one shot path the next notice reaches the listener of each of five visits, once`() {
        flags.sessionWatchOneShot = true
        (1..VISITS).forEach { visit(it) }

        notices.publishExpired()
        assertEquals((1..VISITS).toList(), closed)

        notices.publishExpired()
        assertEquals(VISITS, closed.size)
    }

    @Test
    fun `the path is chosen at each start`() {
        visit(1)
        flags.sessionWatchOneShot = true
        visit(2)
        flags.sessionWatchOneShot = false
        visit(3)

        notices.publishExpired()

        assertEquals(listOf(2), closed)
    }

    private companion object {
        const val VISITS = 5
    }
}
