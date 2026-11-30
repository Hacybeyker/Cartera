package com.hacybeyker.cartera.security

import com.hacybeyker.cartera.navigation.deeplink.DeepLinkResolver
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.w3c.dom.Element

/**
 * Los enlaces de entrada tienen una sola puerta: el filtro `VIEW` de `MainActivity` en el manifest de `main`, con el
 * esquema propio. Lo que ese filtro deja pasar lo valida después [DeepLinkResolver].
 */
class DeepLinkManifestTest {
    private val sourceRoot = File(requireNotNull(System.getProperty("cartera.rootDir")), "app/src")

    private fun manifest(sourceSet: String): Element = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(File(sourceRoot, "$sourceSet/AndroidManifest.xml")).documentElement

    private fun Element.children(tag: String): List<Element> {
        val nodes = getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    private fun Element.names(tag: String): List<String> = children(tag).map { it.getAttribute("android:name") }

    private fun Element.values(attribute: String): List<String> =
        children("data").map { it.getAttribute(attribute) }.filter { it.isNotEmpty() }

    private fun viewFilters(root: Element): List<Element> =
        root.children("intent-filter").filter { "android.intent.action.VIEW" in it.names("action") }

    @Test
    fun `only the main activity takes links, with the scheme of the app`() {
        val filter = viewFilters(manifest("main")).single()
        val activity = filter.parentNode as Element

        assertEquals(".MainActivity", activity.getAttribute("android:name"))
        assertEquals(listOf("android.intent.action.VIEW"), filter.names("action"))
        assertEquals(
            listOf("android.intent.category.DEFAULT", "android.intent.category.BROWSABLE"),
            filter.names("category")
        )
        assertEquals(listOf("cartera"), filter.values("android:scheme"))
    }

    @Test
    fun `the app understands the links its filter lets in`() {
        val filter = viewFilters(manifest("main")).single()
        val resolver = DeepLinkResolver()

        filter.values("android:host").forEach { host ->
            assertNotNull(host, resolver.resolve("cartera://$host/MOV-001-0001"))
        }
    }

    @Test
    fun `a link that arrives with the app open goes to the activity that is already there`() {
        val activity = viewFilters(manifest("main")).single().parentNode as Element

        assertEquals("singleTop", activity.getAttribute("android:launchMode"))
    }

    @Test
    fun `debug and demo add no other way in`() {
        listOf("debug", "demo").forEach { sourceSet ->
            assertEquals(sourceSet, emptyList<Element>(), viewFilters(manifest(sourceSet)))
        }
    }
}
