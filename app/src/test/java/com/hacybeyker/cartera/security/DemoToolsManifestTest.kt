package com.hacybeyker.cartera.security

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Debug y demo declaran las herramientas de demo cada una en su manifest: un manifest en `demoTools` no entraría en
 * ninguna variante, y una diferencia entre los dos dejaría una variante sin backend o sin escenarios.
 */
class DemoToolsManifestTest {
    private val sourceRoot = File(requireNotNull(System.getProperty("cartera.rootDir")), "app/src")

    private fun manifest(sourceSet: String): Element? {
        val file = File(sourceRoot, "$sourceSet/AndroidManifest.xml")
        if (!file.exists()) return null
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
    }

    private fun elements(root: Element, tag: String): List<Element> {
        val nodes = root.getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun attributes(element: Element): Map<String, String> {
        val all = element.attributes
        return (0 until all.length).associate { all.item(it).nodeName to all.item(it).nodeValue }
    }

    private fun components(root: Element): List<Map<String, String>> =
        listOf("provider", "receiver").flatMap { tag -> elements(root, tag).map { attributes(it) + ("tag" to tag) } }

    private fun actions(root: Element): List<String> = elements(root, "action").map { it.getAttribute("android:name") }

    private fun permissions(root: Element): List<String> =
        elements(root, "uses-permission").map { it.getAttribute("android:name") }

    @Test
    fun `debug and demo declare the same demo tools`() {
        val debug = requireNotNull(manifest("debug"))
        val demo = requireNotNull(manifest("demo"))

        assertEquals(components(debug), components(demo))
        assertEquals(actions(debug), actions(demo))
    }

    @Test
    fun `both variants start the embedded backend and accept scenarios from adb only`() {
        listOf("debug", "demo").map { requireNotNull(manifest(it)) }.forEach { root ->
            val provider = elements(root, "provider").single()
            val receiver = elements(root, "receiver").single()

            assertEquals(".demo.DemoToolsProvider", provider.getAttribute("android:name"))
            assertEquals("false", provider.getAttribute("android:exported"))
            assertEquals(".demo.ScenarioReceiver", receiver.getAttribute("android:name"))
            assertEquals("android.permission.DUMP", receiver.getAttribute("android:permission"))
        }
    }

    @Test
    fun `only debug asks for the local network`() {
        val localNetwork = "android.permission.ACCESS_LOCAL_NETWORK"

        assertTrue(permissions(requireNotNull(manifest("debug"))).contains(localNetwork))
        assertFalse(permissions(requireNotNull(manifest("demo"))).contains(localNetwork))
        assertFalse(permissions(requireNotNull(manifest("main"))).contains(localNetwork))
    }

    @Test
    fun `main carries no demo tools`() {
        assertEquals(
            emptyList<Map<String, String>>(),
            components(requireNotNull(manifest("main"))).filter {
                it.getValue("android:name").startsWith(".demo.")
            }
        )
    }

    @Test
    fun `the shared demo tools folder has no manifest of its own`() {
        assertEquals(null, manifest("demoTools"))
    }
}
