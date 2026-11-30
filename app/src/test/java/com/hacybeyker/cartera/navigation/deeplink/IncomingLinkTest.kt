package com.hacybeyker.cartera.navigation.deeplink

import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IncomingLinkTest {

    @Test
    fun `an intent that views a link carries it as it came`() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(LINK))

        assertEquals(LINK, intent.incomingLink())
    }

    @Test
    fun `the launcher intent carries no link`() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        assertNull(intent.incomingLink())
    }

    @Test
    fun `data that comes with another action is not a link`() {
        val intent = Intent(Intent.ACTION_MAIN, Uri.parse(LINK))

        assertNull(intent.incomingLink())
    }

    @Test
    fun `viewing nothing carries no link`() {
        assertNull(Intent(Intent.ACTION_VIEW).incomingLink())
    }

    @Test
    fun `the intent the system repeats from recents carries no link`() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(LINK))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        assertNull(intent.incomingLink())
    }

    @Test
    fun `the extras of the intent are not part of the link`() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(LINK)).putExtra("movementId", "MOV-001-0002")

        assertEquals(LINK, intent.incomingLink())
    }

    private companion object {
        const val LINK = "cartera://movements/MOV-002-0001"
    }
}
