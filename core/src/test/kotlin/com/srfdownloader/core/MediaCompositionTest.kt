package com.srfdownloader.core

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaCompositionTest {
    @Test
    fun prefersHdQ60ProgressiveOverSdQ50() {
        val json = composition(
            "10 vor 10 vom 03.12.2026",
            listOf(
                resource(
                    "https://srf-vod.example/master_q40_q50_q60.m3u8",
                    "HLS",
                    "application/x-mpegURL",
                    "HD",
                ),
                resource(
                    "https://download-media.srf.ch/video/q50.mp4",
                    "PROGRESSIVE",
                    "video/mp4",
                    "SD",
                ),
                resource(
                    "https://download-media.srf.ch/video/q60.mp4",
                    "PROGRESSIVE",
                    "video/mp4",
                    "HD",
                ),
            ),
        )
        val choice = MediaComposition.choose(json) as PlaybackChoice.Progressive
        assertEquals("10 vor 10 vom 03.12.2026", choice.title)
        assertEquals("https://download-media.srf.ch/video/q60.mp4", choice.url)
        assertEquals("HD", choice.quality)
    }

    @Test
    fun fallsBackToSdQ50WhenHdIsMissing() {
        val json = composition(
            "Journal",
            listOf(
                resource(
                    "https://download-media.rsi.ch/video/q50.mp4",
                    "PROGRESSIVE",
                    "video/mp4",
                    "SD",
                ),
            ),
        )
        val choice = MediaComposition.choose(json) as PlaybackChoice.Progressive
        assertEquals("https://download-media.rsi.ch/video/q50.mp4", choice.url)
        assertEquals("SD", choice.quality)
    }

    @Test
    fun usesHdQualityWhenBothHlsMastersMentionQ60() {
        val json = composition(
            "Sans progressif",
            listOf(
                resource(
                    "https://cdn.example/sd_,q40,q50,q60,.mp4/master.m3u8",
                    "HLS",
                    "application/x-mpegURL",
                    "SD",
                ),
                resource(
                    "https://cdn.example/hd_,q40,q50,q60,.mp4/master.m3u8",
                    "HLS",
                    "application/x-mpegURL",
                    "HD",
                ),
            ),
        )
        val choice = MediaComposition.choose(json) as PlaybackChoice.Hls
        assertEquals("https://cdn.example/hd_,q40,q50,q60,.mp4/master.m3u8", choice.url)
        assertEquals("HD", choice.quality)
    }

    @Test
    fun skipsDrmAndAudioDescription() {
        val json = composition(
            "Mixte",
            listOf(
                resource(
                    "https://drm.example/video.mpd",
                    "DASH",
                    "application/dash+xml",
                    "HD",
                    drm = true,
                ),
                resource(
                    "https://download-media.srf.ch/ad.mp4",
                    "PROGRESSIVE",
                    "video/mp4",
                    "HD",
                    presentation = "AUDIO_DESCRIPTION",
                ),
                resource(
                    "https://download-media.srf.ch/video/q50.mp4",
                    "PROGRESSIVE",
                    "video/mp4",
                    "SD",
                ),
            ),
        )
        val choice = MediaComposition.choose(json) as PlaybackChoice.Progressive
        assertEquals("https://download-media.srf.ch/video/q50.mp4", choice.url)
    }

    @Test
    fun drmOnlyReturnsTheFrenchErrorAndDoesNotExposeAUrl() {
        val json = composition(
            "Film",
            listOf(
                resource(
                    "https://drm.example/manifest.mpd",
                    "DASH",
                    "application/dash+xml",
                    "HD",
                    drm = true,
                ),
                resource(
                    "https://drm.example/master.m3u8",
                    "HLS",
                    "application/x-mpegURL",
                    "HD",
                    tokenType = "WIDEVINE",
                ),
            ),
        )
        val choice = MediaComposition.choose(json)
        assertTrue(choice is PlaybackChoice.DrmProtected)
        assertEquals(Messages.DRM, choice.errorMessage())
        assertFalse(choice.errorMessage()!!.any { it == '\n' })
    }

    @Test
    fun emptyDrmListIsNotTreatedAsDrm() {
        val json = composition(
            "Clair",
            listOf(
                resource(
                    "https://download-media.srf.ch/video/q60.mp4",
                    "PROGRESSIVE",
                    "video/mp4",
                    "HD",
                    emptyDrmList = true,
                    tokenType = "NONE",
                ),
            ),
        )
        val choice = MediaComposition.choose(json)
        assertTrue(choice is PlaybackChoice.Progressive)
    }

    @Test
    fun usesEpisodeTitleAndReportsBlockedOrEmpty() {
        val root = JSONObject()
        val chapter = JSONObject()
        chapter.put("title", "")
        chapter.put(
            "resourceList",
            JSONArray().put(
                resource(
                    "https://download-media.rts.ch/video/q60.mp4",
                    "PROGRESSIVE",
                    "video/mp4",
                    "HD",
                ),
            ),
        )
        root.put("chapterList", JSONArray().put(chapter))
        root.put("episode", JSONObject().put("title", "Journal soir"))
        val choice = MediaComposition.choose(root.toString()) as PlaybackChoice.Progressive
        assertEquals("Journal soir", choice.title)

        val blocked = JSONObject()
        val blockedChapter = JSONObject()
        blockedChapter.put("title", "Hors zone")
        blockedChapter.put("blockReason", "GEOBLOCK")
        blockedChapter.put("resourceList", JSONArray())
        blocked.put("chapterList", JSONArray().put(blockedChapter))
        assertEquals(Messages.BLOCKED, MediaComposition.choose(blocked.toString()).errorMessage())
        assertEquals(Messages.BAD_RESPONSE, MediaComposition.choose("{").errorMessage())
        assertEquals(Messages.NO_STREAM, MediaComposition.choose("""{"chapterList":[]}""").errorMessage())
    }

    @Test
    fun q60OutranksQ50WhenTheQualityFieldIsMissing() {
        assertTrue(
            MediaComposition.score("https://cdn.example/q60.mp4", "") >
                MediaComposition.score("https://cdn.example/q50.mp4", ""),
        )
    }

    private fun composition(title: String, resources: List<JSONObject>): String {
        val chapter = JSONObject()
        chapter.put("title", title)
        val array = JSONArray()
        resources.forEach { array.put(it) }
        chapter.put("resourceList", array)
        val root = JSONObject()
        root.put("chapterList", JSONArray().put(chapter))
        return root.toString()
    }

    private fun resource(
        url: String,
        streaming: String,
        mime: String,
        quality: String,
        drm: Boolean = false,
        presentation: String = "DEFAULT",
        tokenType: String = "NONE",
        emptyDrmList: Boolean = false,
    ): JSONObject {
        val json = JSONObject()
        json.put("url", url)
        json.put("streaming", streaming)
        json.put("mimeType", mime)
        json.put("quality", quality)
        json.put("presentation", presentation)
        json.put("tokenType", tokenType)
        if (drm) {
            json.put("drmList", JSONArray().put(JSONObject().put("type", "WIDEVINE")))
        } else if (emptyDrmList) {
            json.put("drmList", JSONArray())
        }
        return json
    }
}
