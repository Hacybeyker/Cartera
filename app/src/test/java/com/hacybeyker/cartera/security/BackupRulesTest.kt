package com.hacybeyker.cartera.security

import android.content.Context
import androidx.annotation.XmlRes
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hacybeyker.cartera.R
import com.hacybeyker.cartera.core.database.CarteraDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser

/**
 * La base local es una caché que se vuelve a pedir: no va a los respaldos ni a la copia entre dispositivos, que
 * solo traerían datos vencidos. Las preferencias de pantalla (DataStore, en `files/datastore/`) sí van: no son
 * sensibles y son una elección de la persona.
 */
@RunWith(AndroidJUnit4::class)
class BackupRulesTest {
    private val resources = ApplicationProvider.getApplicationContext<Context>().resources

    /** Los `exclude` de [xml] como `dominio:ruta`, por la sección que los contiene. */
    private fun excludes(@XmlRes xml: Int): Map<String, Set<String>> {
        val found = mutableMapOf<String, MutableSet<String>>()
        val sections = ArrayDeque<String>()
        resources.getXml(xml).use { parser ->
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when {
                    event == XmlPullParser.START_TAG && parser.name == "exclude" -> {
                        val domain = parser.getAttributeValue(null, "domain")
                        val path = parser.getAttributeValue(null, "path")
                        found.getOrPut(sections.last()) { mutableSetOf() } += "$domain:$path"
                    }
                    event == XmlPullParser.START_TAG -> sections.addLast(parser.name)
                    event == XmlPullParser.END_TAG && parser.name != "exclude" -> sections.removeLast()
                }
                event = parser.next()
            }
        }
        return found
    }

    @Test
    fun `the local database stays out of the backups and of the device transfers`() {
        val database = "database:${CarteraDatabase.FILE_NAME}"

        val backup = excludes(R.xml.backup_rules)
        val extraction = excludes(R.xml.data_extraction_rules)

        assertTrue(database in backup.getValue("full-backup-content"))
        assertTrue(database in extraction.getValue("cloud-backup"))
        assertTrue(database in extraction.getValue("device-transfer"))
    }

    @Test
    fun `nothing under files is left out, so the display preferences travel with the backups and the transfers`() {
        val rules = excludes(R.xml.backup_rules).values + excludes(R.xml.data_extraction_rules).values

        assertEquals(emptyList<String>(), rules.flatten().filter { it.startsWith("file:") || it.startsWith("root:") })
    }
}
