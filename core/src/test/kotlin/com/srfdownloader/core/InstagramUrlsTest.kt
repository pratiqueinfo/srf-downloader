package com.srfdownloader.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramUrlsTest {
    @Test
    fun acceptsPublicReelPostAndShortLinks() {
        assertEquals(
            "https://www.instagram.com/reel/AbC123/?igsh=xyz",
            InstagramUrls.videoUrl("https://www.instagram.com/reel/AbC123/?igsh=xyz"),
        )
        assertTrue(InstagramUrls.isPublicVideo("https://instagram.com/reels/AbC123"))
        assertTrue(InstagramUrls.isPublicVideo("https://m.instagram.com/p/AbC123/"))
        assertTrue(InstagramUrls.isPublicVideo("http://www.instagram.com/tv/AbC123/"))
        assertTrue(InstagramUrls.isPublicVideo("https://instagr.am/p/AbC123/"))
        assertTrue(InstagramUrls.isPublicVideo("https://www.instagr.am/AbC123"))
    }

    @Test
    fun rejectsNonInstagramAndNonVideoLinks() {
        assertNull(InstagramUrls.videoUrl("https://www.srf.ch/play/tv/redirect/detail/abc"))
        assertNull(InstagramUrls.videoUrl("https://www.instagram.com/someuser/"))
        assertNull(InstagramUrls.videoUrl("https://example.com/reel/AbC123"))
        assertFalse(InstagramUrls.isInstagramHost("https://www.srf.ch/play"))
        assertTrue(InstagramUrls.isInstagramHost("https://www.instagram.com/reel/AbC123"))
    }
}
