package com.srfdownloader.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilenameSanitizerTest {
    @Test
    fun replacesSpacesAndKeepsTheDateDots() {
        assertEquals(
            "10_vor_10_vom_03.12.2026.mp4",
            FilenameSanitizer.toMp4FileName("10 vor 10 vom 03.12.2026"),
        )
    }

    @Test
    fun safeNamesNeverContainWhitespace() {
        val samples = listOf(
            "10 vor 10 vom 03.12.2026",
            "  hello   world  ",
            "Émission — l'été",
            "Straße",
            "a/b\\c:d*e?f\"g<h>i|j",
            "___foo___",
            "foo___bar",
            "Fin.",
            "   ",
            null,
            "*".repeat(12),
            (1..40).joinToString(" ") { "mot" },
            "a".repeat(200),
        )
        samples.forEach { title ->
            val name = FilenameSanitizer.toMp4FileName(title)
            assertTrue(name, FilenameSanitizer.isSafeMp4Name(name))
            assertFalse(name.any { it.isWhitespace() })
            assertTrue(name.endsWith(".mp4"))
            assertTrue(name.removeSuffix(".mp4").length <= FilenameSanitizer.MAX_BASE)
        }
    }

    @Test
    fun collapsesUnderscoresTrimsThemAndFoldsAccents() {
        assertEquals("hello_world.mp4", FilenameSanitizer.toMp4FileName("  hello   world  "))
        assertEquals("foo_bar.mp4", FilenameSanitizer.toMp4FileName("foo___bar"))
        assertEquals("foo.mp4", FilenameSanitizer.toMp4FileName("___foo___"))
        assertEquals("Emission_l_ete.mp4", FilenameSanitizer.toMp4FileName("Émission — l'été"))
        assertEquals("Strasse.mp4", FilenameSanitizer.toMp4FileName("Straße"))
        assertEquals("Bar.mp4", FilenameSanitizer.toMp4FileName("Bär"))
        assertEquals("Fin.mp4", FilenameSanitizer.toMp4FileName("Fin."))
        assertEquals("video.mp4", FilenameSanitizer.toMp4FileName("   "))
        assertEquals("video.mp4", FilenameSanitizer.toMp4FileName(null))
        assertEquals("video.mp4", FilenameSanitizer.toMp4FileName("***"))
        assertEquals("a_b.mp4", FilenameSanitizer.toMp4FileName("a/b"))
    }

    @Test
    fun capsTheBaseNameAt80Characters() {
        val name = FilenameSanitizer.toMp4FileName("a".repeat(100))
        assertEquals(80, name.removeSuffix(".mp4").length)
        assertEquals("a".repeat(80) + ".mp4", name)

        val spaced = FilenameSanitizer.toMp4FileName((1..40).joinToString(" ") { "mot" })
        assertTrue(spaced.removeSuffix(".mp4").length <= 80)
        assertFalse(spaced.endsWith("_.mp4"))
    }

    @Test
    fun duplicateNamesStayWithinTheSafeAlphabet() {
        val taken = mutableSetOf("10_vor_10.mp4")
        val name = FilenameSanitizer.nextAvailable("10_vor_10.mp4") { taken.contains(it) }
        assertEquals("10_vor_10_2.mp4", name)
        assertTrue(FilenameSanitizer.isSafeMp4Name(name))

        val long = "a".repeat(80) + ".mp4"
        val suffixed = FilenameSanitizer.nextAvailable(long) { it == long }
        assertTrue(suffixed.endsWith("_2.mp4"))
        assertTrue(FilenameSanitizer.isSafeMp4Name(suffixed))
        assertTrue(suffixed.removeSuffix(".mp4").length <= 80)
    }
}
