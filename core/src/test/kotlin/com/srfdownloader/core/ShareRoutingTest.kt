package com.srfdownloader.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShareRoutingTest {
    @Test
    fun routesInstagramAndSrgShares() {
        assertEquals(
            AppSection.INSTAGRAM,
            ShareRouting.sectionFor("Regarde https://www.instagram.com/reel/AbC123/ maintenant"),
        )
        assertEquals(
            AppSection.SRG,
            ShareRouting.sectionFor("https://www.srf.ch/play/tv/redirect/detail/123"),
        )
        assertEquals(
            AppSection.SRG,
            ShareRouting.sectionFor("urn:srf:video:b4797a51-4feb-4260-a3b2-45b53fd05552"),
        )
        assertNull(ShareRouting.sectionFor("https://example.com/video"))
        assertNull(ShareRouting.sectionFor("   "))
    }
}
