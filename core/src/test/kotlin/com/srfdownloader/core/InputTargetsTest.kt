package com.srfdownloader.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InputTargetsTest {
    @Test
    fun extractsASharedUrlOrBareUrn() {
        val urn = "urn:srf:video:b4797a51-4feb-4260-a3b2-45b53fd05552"
        val url = "https://www.srf.ch/play/tv/-/video/-?urn=$urn"
        assertEquals(url, InputTargets.primaryTarget("Regarde $url merci"))
        assertEquals(urn, InputTargets.primaryTarget("  $urn  "))
        assertEquals("https://example.com/a.mp4", InputTargets.primaryTarget("voir https://example.com/a.mp4."))
        assertNull(InputTargets.primaryTarget("pas de lien"))
        assertNull(InputTargets.primaryTarget("  "))
    }

    @Test
    fun detectsSrgHostsOnly() {
        assertTrue(InputTargets.isSrgHost("https://www.srf.ch/play/tv/foo"))
        assertTrue(InputTargets.isSrgHost("https://www.rts.ch/play/tv/foo"))
        assertTrue(InputTargets.isSrgHost("https://www.rsi.ch/play/tv/foo"))
        assertTrue(InputTargets.isSrgHost("https://www.rtr.ch/play/tv/foo"))
        assertTrue(InputTargets.isSrgHost("https://www.swissinfo.ch/fre/video"))
        assertTrue(InputTargets.isSrgHost("https://il.srgssr.ch/integrationlayer"))
        assertFalse(InputTargets.isSrgHost("https://example.com/srf.ch"))
        assertFalse(InputTargets.isSrgHost("https://notsrf.ch/x"))
        assertFalse(InputTargets.isSrgHost("https://www.srf.ch.evil.com/x"))
        assertFalse(InputTargets.isSrgHost("https://evil-srf.ch/x"))
    }
}
