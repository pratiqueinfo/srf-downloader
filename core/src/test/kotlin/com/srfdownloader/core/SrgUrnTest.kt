package com.srfdownloader.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SrgUrnTest {
    private val srf = "urn:srf:video:b4797a51-4feb-4260-a3b2-45b53fd05552"

    @Test
    fun parsesBareUrn() {
        assertEquals(srf, SrgUrn.parse(srf))
        assertEquals(srf, SrgUrn.parse("  $srf  "))
        assertEquals(srf, SrgUrn.parse(srf.uppercase()))
    }

    @Test
    fun parsesPlayUrlAndEachBusinessUnit() {
        val play = "https://www.srf.ch/play/tv/-/video/-?urn=$srf"
        assertEquals(srf, SrgUrn.parse(play))
        assertEquals(
            srf,
            SrgUrn.parse("https://www.srf.ch/play/tv/emission/video/titre?id=1&urn=$srf&foo=bar"),
        )
        listOf("srf", "rts", "rsi", "rtr", "swi").forEach { unit ->
            val urn = "urn:$unit:video:b4797a51-4feb-4260-a3b2-45b53fd05552"
            val url = "https://www.$unit.ch/play/tv/x/video/y?urn=$urn"
            assertEquals(urn, SrgUrn.parse(url))
            assertEquals(urn, SrgUrn.parse("préfixe $urn suffixe"))
        }
    }

    @Test
    fun parsesPercentEncodedUrn() {
        val encoded = "https://www.srf.ch/play/tv/x?urn=urn%3Asrf%3Avideo%3Ab4797a51-4feb-4260-a3b2-45b53fd05552"
        assertEquals(srf, SrgUrn.parse(encoded))
    }

    @Test
    fun rejectsAudioForeignAndEmptyValues() {
        assertNull(SrgUrn.parse("urn:srf:audio:b4797a51-4feb-4260-a3b2-45b53fd05552"))
        assertNull(SrgUrn.parse("urn:bbc:video:b4797a51-4feb-4260-a3b2-45b53fd05552"))
        assertNull(SrgUrn.parse("urn:srf:video:not-a-uuid"))
        assertNull(SrgUrn.parse(""))
        assertNull(SrgUrn.parse("   "))
        assertNull(SrgUrn.parse(null))
        assertNull(SrgUrn.parse("https://example.com/video.mp4"))
    }

    @Test
    fun buildsTheIntegrationLayerUrl() {
        assertEquals(
            "https://il.srgssr.ch/integrationlayer/2.0/mediaComposition/byUrn/urn%3Asrf%3Avideo%3Ab4797a51-4feb-4260-a3b2-45b53fd05552?vector=portalplay",
            SrgUrn.mediaCompositionUrl(srf),
        )
    }
}
