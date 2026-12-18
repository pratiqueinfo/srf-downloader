package com.srfdownloader.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YtDlpProgressTest {
    @Test
    fun parsesDownloadPercentAndSize() {
        val line = "[download]  12.5% of 1.09GiB at 2.00MiB/s ETA 08:12"
        val snapshot = YtDlpProgress.parse(line)!!
        assertEquals(12.5, snapshot.percent, 0.001)
        val expectedTotal = (1.09 * 1024 * 1024 * 1024).toLong()
        assertEquals(expectedTotal, snapshot.totalBytes)
        assertEquals((expectedTotal * 12.5 / 100.0).toLong(), snapshot.downloadedBytes)
        assertFalse(YtDlpProgress.isMerging(line))
    }

    @Test
    fun detectsMergerAndIgnoresUnrelatedLines() {
        assertTrue(YtDlpProgress.isMerging("[Merger] Merging formats into \"video.mp4\""))
        assertTrue(YtDlpProgress.isReencoding("[ffmpeg] Destination: video.mp4"))
        assertTrue(YtDlpProgress.isReencoding("frame=  120 fps=30 q=28 size=1024kB"))
        assertFalse(YtDlpProgress.isReencoding("[download]  12.5% of 1.09GiB"))
        assertNull(YtDlpProgress.parse("ERROR: This video is DRM protected"))
        assertTrue(DrmSignals.isDrm("ERROR: This video is DRM protected"))
        assertTrue(DrmSignals.isDrm("unsupported Widevine stream"))
        assertFalse(DrmSignals.isDrm("NONE"))
        assertFalse(DrmSignals.isDrm("HTTP 404"))
        assertFalse(DrmSignals.isDrm(null))
    }
}
