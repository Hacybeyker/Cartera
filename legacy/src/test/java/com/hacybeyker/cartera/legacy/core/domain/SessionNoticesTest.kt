package com.hacybeyker.cartera.legacy.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionNoticesTest {
    private val notices = SessionNotices()
    private val received = mutableListOf<String>()

    @Test
    fun `a notice without listeners does nothing`() {
        notices.publishExpired()

        assertEquals(emptyList<String>(), received)
    }

    @Test
    fun `a listener gets every notice until it is removed`() {
        val listener = SessionNotices.Listener { received += "a" }
        notices.add(listener)

        notices.publishExpired()
        notices.publishExpired()
        notices.remove(listener)
        notices.publishExpired()

        assertEquals(listOf("a", "a"), received)
    }

    @Test
    fun `removing a listener leaves the others in place`() {
        val first = SessionNotices.Listener { received += "a" }
        notices.add(first)
        notices.add { received += "b" }

        notices.remove(first)
        notices.remove(first)
        notices.publishExpired()

        assertEquals(listOf("b"), received)
    }

    @Test
    fun `a one shot listener gets only the next notice`() {
        notices.addOneShot { received += "once" }
        notices.add { received += "always" }

        notices.publishExpired()
        notices.publishExpired()

        assertEquals(listOf("once", "always", "always"), received)
    }

    @Test
    fun `a notice being delivered goes to the listeners there were when it started`() {
        val late = SessionNotices.Listener { received += "late" }
        val early = SessionNotices.Listener { received += "early" }
        notices.add {
            received += "first"
            notices.remove(early)
            notices.add(late)
        }
        notices.add(early)

        notices.publishExpired()

        assertEquals(listOf("first", "early"), received)
    }
}
