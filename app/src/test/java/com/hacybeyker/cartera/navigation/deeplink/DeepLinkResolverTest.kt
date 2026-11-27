package com.hacybeyker.cartera.navigation.deeplink

import com.hacybeyker.cartera.feature.movements.ui.MovementDetailNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkResolverTest {
    private val resolver = DeepLinkResolver()

    @Test
    fun `a movement link opens the detail of that movement`() {
        assertEquals(MovementDetailNavKey("MOV-001-0001"), resolver.resolve("cartera://movements/MOV-001-0001"))
    }

    @Test
    fun `the movements that operations create are valid too`() {
        listOf("MOV-002-T0001", "MOV-003-O0001", "MOV-003-X0001", "MOV-002-P0001").forEach { id ->
            assertEquals(id, MovementDetailNavKey(id), resolver.resolve("cartera://movements/$id"))
        }
    }

    @Test
    fun `a well formed id that may not exist still opens the detail`() {
        assertEquals(MovementDetailNavKey("MOV-999-9999"), resolver.resolve("cartera://movements/MOV-999-9999"))
    }

    @Test
    fun `another scheme is rejected`() {
        assertRejected(
            "https://movements/MOV-001-0001",
            "http://movements/MOV-001-0001",
            "CARTERA://movements/MOV-001-0001",
            "carterax://movements/MOV-001-0001",
            "intent://movements/MOV-001-0001",
            "//movements/MOV-001-0001",
            "movements/MOV-001-0001"
        )
    }

    @Test
    fun `another host is rejected`() {
        assertRejected(
            "cartera://accounts/MOV-001-0001",
            "cartera://MOVEMENTS/MOV-001-0001",
            "cartera://movements.example.com/MOV-001-0001",
            "cartera://movement/MOV-001-0001",
            "cartera:///MOV-001-0001",
            "cartera:movements/MOV-001-0001",
            "cartera:/movements/MOV-001-0001"
        )
    }

    @Test
    fun `a user or a port next to the host is rejected`() {
        assertRejected(
            "cartera://ana@movements/MOV-001-0001",
            "cartera://ana:clave@movements/MOV-001-0001",
            "cartera://movements:8765/MOV-001-0001",
            "cartera://movements:/MOV-001-0001"
        )
    }

    @Test
    fun `a link without an id is rejected`() {
        assertRejected("cartera://movements", "cartera://movements/", "cartera://movements//")
    }

    @Test
    fun `an id that is not exactly a movement id is rejected`() {
        assertRejected(
            "cartera://movements/MOV-001-0001x",
            "cartera://movements/MOV-001-00012",
            "cartera://movements/xMOV-001-0001",
            "cartera://movements/MOV-001-0001%20",
            "cartera://movements/MOV-001-0001 ",
            "cartera://movements/MOV%2D001-0001",
            "cartera://movements/mov-001-0001",
            "cartera://movements/MOV-01-0001",
            "cartera://movements/MOV-001-TT0001",
            "cartera://movements/MOV-001-t0001",
            "cartera://movements/ACC-001",
            "cartera://movements/..",
            "cartera://movements/MOV-001-0001\n"
        )
    }

    @Test
    fun `a query or a fragment is rejected`() {
        assertRejected(
            "cartera://movements/MOV-001-0001?",
            "cartera://movements/MOV-001-0001?accountId=ACC-001",
            "cartera://movements/MOV-001-0001#",
            "cartera://movements/MOV-001-0001#detalle",
            "cartera://movements?id=MOV-001-0001"
        )
    }

    @Test
    fun `more than one path segment is rejected`() {
        assertRejected(
            "cartera://movements/MOV-001-0001/",
            "cartera://movements/MOV-001-0001/breakdown",
            "cartera://movements//MOV-001-0001",
            "cartera://movements/MOV-001-0001/MOV-001-0002",
            "cartera://movements/../MOV-001-0001"
        )
    }

    @Test
    fun `text that is not a link is rejected`() {
        assertRejected("", " ", "MOV-001-0001", "cartera", "cartera://", "cartera://movements/MOV 001 0001")
    }

    private fun assertRejected(vararg links: String) {
        links.forEach { link -> assertNull(link, resolver.resolve(link)) }
    }
}
