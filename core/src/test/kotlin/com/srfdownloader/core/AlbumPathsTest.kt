package com.srfdownloader.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumPathsTest {
    @Test
    fun sanitizesCustomAlbumNames() {
        assertEquals("SRF", AlbumPaths.sanitizeAlbumName("SRF"))
        assertEquals("Reportages", AlbumPaths.sanitizeAlbumName("Reportages"))
        assertEquals("Mon album", AlbumPaths.sanitizeAlbumName("  Mon   album  "))
        assertEquals("ABC", AlbumPaths.sanitizeAlbumName("A/B\\C"))
        val stripped = AlbumPaths.sanitizeAlbumName("a/b\\c:d*e?f\"g<h>i|j")
        assertFalse(stripped.any { it in "/\\:*?\"<>|" })
        assertEquals("", AlbumPaths.sanitizeAlbumName("   "))
        assertEquals("", AlbumPaths.sanitizeAlbumName(null))
        assertEquals("", AlbumPaths.sanitizeAlbumName(".."))
        assertEquals("", AlbumPaths.sanitizeAlbumName("."))
        assertFalse(AlbumPaths.sanitizeAlbumName("../../etc").contains(".."))
        assertFalse(AlbumPaths.sanitizeAlbumName("../../etc").contains("/"))
    }

    @Test
    fun customAlbumsLiveUnderMovies() {
        assertEquals("Movies/SRF/", AlbumPaths.forCustomName("SRF"))
        assertEquals("Movies/Reportages/", AlbumPaths.forCustomName("Reportages"))
        assertEquals("Movies/Mon album/", AlbumPaths.forCustomName("  Mon   album "))
        assertEquals(AlbumPaths.MOVIES, AlbumPaths.forCustomName(""))
        assertEquals(AlbumPaths.MOVIES, AlbumPaths.forCustomName("   "))
        assertEquals(AlbumPaths.MOVIES, AlbumPaths.forCustomName(null))
        assertEquals(AlbumPaths.MOVIES, AlbumPaths.forCustomName(".."))
        assertEquals(AlbumPaths.MOVIES, AlbumPaths.forCustomName("."))
        assertSafe(AlbumPaths.forCustomName("../../etc"))
        assertFalse(AlbumPaths.forCustomName("../../DCIM").contains(".."))
    }

    @Test
    fun preservesMoviesDcimAndPictures() {
        assertEquals("Movies/", AlbumPaths.forExisting("Movies", null))
        assertEquals("Movies/", AlbumPaths.forExisting("Movies/", "Movies"))
        assertEquals("Movies/", AlbumPaths.forExisting("movies/", null))
        assertEquals("DCIM/Camera/", AlbumPaths.forExisting("DCIM/Camera/", "Camera"))
        assertEquals("DCIM/Camera/", AlbumPaths.forExisting("dcim/Camera", "Camera"))
        assertEquals("Pictures/Vacances/", AlbumPaths.forExisting("Pictures/Vacances/", "Vacances"))
        assertEquals("Movies/SRF/Extra/", AlbumPaths.forExisting("Movies/SRF/Extra/", "Extra"))
        assertEquals("Movies/Mon album/", AlbumPaths.forExisting("Movies/Mon   album/", null))
    }

    @Test
    fun unsupportedRootsAndTraversalFallBackSafely() {
        assertEquals("Movies/Videos/", AlbumPaths.forExisting("Download/Videos/", "Videos"))
        assertEquals("Movies/Videos/", AlbumPaths.forExisting("Download/Videos/", null))
        assertEquals("Movies/Clips/", AlbumPaths.forExisting("/storage/emulated/0/Notifications/", "Clips"))
        assertEquals("Movies/Download/", AlbumPaths.forExisting("Download/", null))
        assertEquals(AlbumPaths.MOVIES, AlbumPaths.forExisting(null, null))
        assertEquals(AlbumPaths.MOVIES, AlbumPaths.forExisting("   ", "   "))
        assertEquals(AlbumPaths.MOVIES, AlbumPaths.forExisting("Movies/../../DCIM/", null))
        assertEquals("Movies/Camera/", AlbumPaths.forExisting("Movies/../../DCIM/Camera", "Camera"))
        assertEquals(AlbumPaths.MOVIES, AlbumPaths.forExisting("../etc/passwd", ".."))
        assertFalse(AlbumPaths.forExisting("DCIM/../../Movies", "X").contains(".."))
        listOf(
            AlbumPaths.forExisting("Download/Videos/", "Videos"),
            AlbumPaths.forExisting("Movies/../../etc", "etc"),
            AlbumPaths.forCustomName("..\\..\\Windows"),
            AlbumPaths.forExisting("", ""),
        ).forEach { assertSafe(it) }
    }

    @Test
    fun readsPublicFileLocationsWithoutLeavingTheGalleryRoots() {
        assertEquals(
            "Movies/SRF/",
            AlbumPaths.relativeFromPublicFile("/storage/emulated/0/Movies/SRF/video.mp4"),
        )
        assertEquals(
            "DCIM/Camera/",
            AlbumPaths.relativeFromPublicFile("/storage/emulated/0/DCIM/Camera/a.mp4"),
        )
        assertEquals(
            "Pictures/Vacances/",
            AlbumPaths.relativeFromPublicFile("/storage/emulated/0/Pictures/Vacances/a.mp4"),
        )
        assertNull(AlbumPaths.relativeFromPublicFile("/storage/emulated/0/Download/a.mp4"))
        assertNull(AlbumPaths.relativeFromPublicFile("/storage/emulated/0/Movies/../../etc/passwd"))
        assertNull(AlbumPaths.relativeFromPublicFile("../etc/passwd"))
        assertEquals(AlbumPaths.RECENTS_LABEL, AlbumPaths.labelFor("Movies/", "Movies"))
        assertEquals("SRF", AlbumPaths.labelFor("Movies/SRF/", "SRF"))
        assertEquals("Camera", AlbumPaths.labelFor("DCIM/Camera/", "Camera"))
    }

    private fun assertSafe(path: String) {
        assertTrue(path, path.startsWith("Movies/") || path.startsWith("DCIM/") || path.startsWith("Pictures/"))
        assertTrue(path.endsWith("/"))
        assertFalse(path.contains(".."))
        assertFalse(path.contains("\\"))
        assertFalse(path.any { it in ":*?\"<>|" })
    }
}
