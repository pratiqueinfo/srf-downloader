package com.srfdownloader.core

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderLabelsTest {
    @Test
    fun formatsTreeUrisAsReadableFolders() {
        assertEquals(
            "Documents / Instagram",
            FolderLabels.fromTreeUri(
                "content://com.android.externalstorage.documents/tree/primary%3ADocuments%2FInstagram",
            ),
        )
        assertEquals(
            "Download / Instagram",
            FolderLabels.fromTreeUri(
                "content://com.android.externalstorage.documents/tree/primary%3ADownload%2FInstagram",
            ),
        )
        assertEquals("", FolderLabels.fromTreeUri(null))
    }

    @Test
    fun instagramTitlesStaySanitizedWithUnderscores() {
        val name = FilenameSanitizer.toMp4FileName("Reel du soir 12")
        assertEquals("Reel_du_soir_12.mp4", name)
        assertFalseWhitespace(name)
    }

    private fun assertFalseWhitespace(name: String) {
        org.junit.Assert.assertFalse(name.any { it.isWhitespace() })
    }
}
