package com.srfdownloader.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipRangeParserTest {
    @Test
    fun acceptsHourMinuteSecondWithOrWithoutPadding() {
        assertRange("0:5:30", "0:12:00", 330L, 720L, "*00:05:30-00:12:00", "_00-05-30_00-12-00")
        assertRange("0:05:30", "00:12:00", 330L, 720L, "*00:05:30-00:12:00", "_00-05-30_00-12-00")
        assertRange("00:05:30", "00:12:00", 330L, 720L, "*00:05:30-00:12:00", "_00-05-30_00-12-00")
        assertRange("1:02:03", "1:05:00", 3723L, 3900L, "*01:02:03-01:05:00", "_01-02-03_01-05-00")
        assertRange("  1:2:3  ", "  1:5:0 ", 3723L, 3900L, "*01:02:03-01:05:00", "_01-02-03_01-05-00")
    }

    @Test
    fun acceptsDotSeparatorsAndNormalizesToColonClocks() {
        assertRange("0.0.10", "0.2.30", 10L, 150L, "*00:00:10-00:02:30", "_00-00-10_00-02-30")
        assertRange("0.2.30", "0:05:00", 150L, 300L, "*00:02:30-00:05:00", "_00-02-30_00-05-00")
        assertRange("0.10", "1.25.30", 10L, 5130L, "*00:00:10-01:25:30", "_00-00-10_01-25-30")
        assertRange("0:0:10", "0:2:30", 10L, 150L, "*00:00:10-00:02:30", "_00-00-10_00-02-30")
        assertRange("0:10", "1:25:30", 10L, 5130L, "*00:00:10-01:25:30", "_00-00-10_01-25-30")
        val name = accepted("0.0.10", "0.2.30").displayFileName("Journal")
        assertEquals("Journal_00-00-10_00-02-30.mp4", name)
        assertFalse(name.contains(':') || name.contains(' '))
    }

    @Test
    fun rejectsEmptyDotPartsAndMixedSeparators() {
        assertRejected("0..10", "1:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected(".10", "1:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected("0.10.", "1:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected("10.", "1:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected(":10", "1:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected("0:.10", "1:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected("5:30.5", "6:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected("60.00", "1:10:00", "Début : ${ClipRangeParser.MINUTES}")
        assertRejected("0.60.00", "1:10:00", "Début : ${ClipRangeParser.MINUTES}")
        assertRejected("0.60", "1:10:00", "Début : ${ClipRangeParser.SECONDS}")
        assertRejected("0.0.60", "0:01:00", "Début : ${ClipRangeParser.SECONDS}")
        assertRejected("0.2.30", "0.0.10", ClipRangeParser.END_NOT_AFTER_START)
    }

    @Test
    fun acceptsMinuteSecondAndTrimsWhitespace() {
        assertRange("5:30", "12:00", 330L, 720L, "*00:05:30-00:12:00", "_00-05-30_00-12-00")
        assertRange("05:30", "12:00", 330L, 720L, "*00:05:30-00:12:00", "_00-05-30_00-12-00")
        assertRange("\t5:30\n", " 12:00 ", 330L, 720L, "*00:05:30-00:12:00", "_00-05-30_00-12-00")
    }

    @Test
    fun blankStartDefaultsToZeroAndBlankEndMeansUntilTheEnd() {
        val openEnd = accepted("0:05:30", "   ")
        assertEquals(330L, openEnd.startSeconds)
        assertNull(openEnd.endSeconds)
        assertEquals("*00:05:30-inf", openEnd.ytDlpSection)
        assertEquals("_00-05-30_fin", openEnd.fileNameSuffix)

        val openStart = accepted(null, "12:00")
        assertEquals(0L, openStart.startSeconds)
        assertEquals(720L, openStart.endSeconds)
        assertEquals("*00:00:00-00:12:00", openStart.ytDlpSection)
        assertEquals("_00-00-00_00-12-00", openStart.fileNameSuffix)

        val emptyEnd = accepted("5:30", "")
        assertEquals("*00:05:30-inf", emptyEnd.ytDlpSection)
        assertEquals("_00-05-30_fin", emptyEnd.fileNameSuffix)
    }

    @Test
    fun rejectsInvalidSyntaxNegativesAndOutOfRangeFields() {
        assertRejected("abc", "1:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected("1", "1:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected("1:2:3:4", "2:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected("5:30.5", "6:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected("0: 05:30", "1:00", "Début : ${ClipRangeParser.INVALID_TIME}")
        assertRejected("-1:00", "2:00", "Début : ${ClipRangeParser.NEGATIVE}")
        assertRejected("0:-5:30", "1:00", "Début : ${ClipRangeParser.NEGATIVE}")
        assertRejected("1:00", "-5", "Fin : ${ClipRangeParser.NEGATIVE}")
        assertRejected("0:60:00", "1:10:00", "Début : ${ClipRangeParser.MINUTES}")
        assertRejected("60:00", "1:10:00", "Début : ${ClipRangeParser.MINUTES}")
        assertRejected("0:05:00", "60:00", "Fin : ${ClipRangeParser.MINUTES}")
        assertRejected("0:05:00", "0:60", "Fin : ${ClipRangeParser.SECONDS}")
        assertRejected("0:05:60", "0:06:00", "Début : ${ClipRangeParser.SECONDS}")
        assertRejected("0:05:00", "5:60", "Fin : ${ClipRangeParser.SECONDS}")
        assertRejected("   ", "", ClipRangeParser.NEED_BOUND)
        assertRejected(null, null, ClipRangeParser.NEED_BOUND)
    }

    @Test
    fun rejectsEndThatIsNotStrictlyAfterStart() {
        assertRejected("0:12:00", "0:05:30", ClipRangeParser.END_NOT_AFTER_START)
        assertRejected("5:30", "5:30", ClipRangeParser.END_NOT_AFTER_START)
        assertRejected("1:00:00", "0:30:00", ClipRangeParser.END_NOT_AFTER_START)
        assertRejected("0:00:00", "0:00:00", ClipRangeParser.END_NOT_AFTER_START)
    }

    @Test
    fun sectionStringAndSuffixUseOnlySafeCharacters() {
        val samples = listOf(
            accepted("0:05:30", "0:12:00"),
            accepted("5:30", null),
            accepted("", "12:00"),
            accepted("100:00:00", "100:00:01"),
        )
        assertEquals("*100:00:00-100:00:01", samples[3].ytDlpSection)
        assertEquals("_100-00-00_100-00-01", samples[3].fileNameSuffix)
        samples.forEach { range ->
            assertTrue(range.ytDlpSection.startsWith("*"))
            assertFalse(range.fileNameSuffix.any { it.isWhitespace() || it == ':' })
            assertTrue(range.fileNameSuffix.matches(Regex("_[0-9]+(?:-[0-9]+){2}_(?:fin|[0-9]+(?:-[0-9]+){2})")))
            assertFalse(range.ytDlpSection.any { it.isWhitespace() })
        }
    }

    @Test
    fun requestOptionsCarryTheSectionAndForceKeyframeCuts() {
        val range = accepted("0:05:30", "00:12:00")
        assertEquals(
            listOf(
                "--download-sections" to "*00:05:30-00:12:00",
                "--force-keyframes-at-cuts" to null,
            ),
            range.ytDlpOptions(),
        )
        val open = accepted("5:30", "")
        assertEquals("*00:05:30-inf", open.ytDlpOptions().first().second)
        assertEquals("--force-keyframes-at-cuts", open.ytDlpOptions()[1].first)
        assertNull(open.ytDlpOptions()[1].second)
    }

    @Test
    fun fileNameSuffixIsInsertedBeforeMp4WithoutSpacesOrColons() {
        val range = accepted("0:05:30", "0:12:00")
        val name = range.displayFileName("10 vor 10 vom 03.12.2026")
        assertEquals("10_vor_10_vom_03.12.2026_00-05-30_00-12-00.mp4", name)
        assertTrue(FilenameSanitizer.isSafeMp4Name(name))
        assertFalse(name.any { it.isWhitespace() || it == ':' })

        val open = accepted("5:30", " ")
        assertTrue(open.displayFileName("Émission").endsWith("_00-05-30_fin.mp4"))

        val fromStart = accepted("", "12:00")
        assertTrue(fromStart.displayFileName(null).endsWith("_00-00-00_00-12-00.mp4"))

        val longName = range.displayFileName("a".repeat(200))
        assertTrue(longName.endsWith("_00-05-30_00-12-00.mp4"))
        assertTrue(FilenameSanitizer.isSafeMp4Name(longName))
        assertTrue(longName.removeSuffix(".mp4").length <= FilenameSanitizer.MAX_BASE)
    }

    private fun assertRange(
        start: String,
        end: String,
        startSeconds: Long,
        endSeconds: Long,
        section: String,
        suffix: String,
    ) {
        val range = accepted(start, end)
        assertEquals(startSeconds, range.startSeconds)
        assertEquals(endSeconds, range.endSeconds)
        assertEquals(section, range.ytDlpSection)
        assertEquals(suffix, range.fileNameSuffix)
    }

    private fun assertRejected(start: String?, end: String?, message: String) {
        val result = ClipRangeParser.parse(start, end)
        assertTrue(result is ClipParseResult.Rejected)
        assertEquals(message, (result as ClipParseResult.Rejected).message)
    }

    private fun accepted(start: String?, end: String?): ClipRange {
        val result = ClipRangeParser.parse(start, end)
        assertTrue(result.toString(), result is ClipParseResult.Accepted)
        return (result as ClipParseResult.Accepted).range
    }
}
