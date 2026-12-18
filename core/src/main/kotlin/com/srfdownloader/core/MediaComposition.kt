package com.srfdownloader.core

import org.json.JSONObject
import java.util.Locale

sealed class PlaybackChoice {
    data class Progressive(
        val title: String,
        val url: String,
        val quality: String,
    ) : PlaybackChoice()

    data class Hls(
        val title: String,
        val url: String,
        val quality: String,
    ) : PlaybackChoice()

    data object DrmProtected : PlaybackChoice()

    data class Unavailable(val code: String) : PlaybackChoice()

    fun errorMessage(): UserText? = when (this) {
        is DrmProtected -> UserText.DRM
        is Unavailable -> when (code) {
            "blocked" -> UserText.BLOCKED
            "parse" -> UserText.BAD_RESPONSE
            else -> UserText.NO_STREAM
        }
        else -> null
    }
}

object MediaComposition {
    fun choose(json: String): PlaybackChoice {
        val root = try {
            JSONObject(json)
        } catch (_: Exception) {
            return PlaybackChoice.Unavailable("parse")
        }
        val chapters = root.optJSONArray("chapterList")
        if (chapters == null || chapters.length() == 0) {
            return PlaybackChoice.Unavailable("empty")
        }
        val chapter = chapters.optJSONObject(0) ?: return PlaybackChoice.Unavailable("empty")
        val title = firstNonBlank(
            chapter.optString("title"),
            root.optJSONObject("episode")?.optString("title"),
            root.optJSONObject("show")?.optString("title"),
        ) ?: "video"
        val resources = chapter.optJSONArray("resourceList")
        val blocked = chapter.optString("blockReason").takeIf { it.isNotBlank() }
        if (resources == null || resources.length() == 0) {
            return if (blocked != null) {
                PlaybackChoice.Unavailable("blocked")
            } else {
                PlaybackChoice.Unavailable("empty")
            }
        }

        val progressive = mutableListOf<Scored>()
        val hls = mutableListOf<Scored>()
        var sawDrm = false
        for (index in 0 until resources.length()) {
            val resource = resources.optJSONObject(index) ?: continue
            if (isDrm(resource)) {
                sawDrm = true
                continue
            }
            val presentation = resource.optString("presentation").uppercase(Locale.ROOT)
            if (presentation.contains("DESCRIPTION")) continue
            val url = resource.optString("url").trim()
            if (!url.startsWith("https://") && !url.startsWith("http://")) continue
            val mime = resource.optString("mimeType").lowercase(Locale.ROOT)
            if (mime.startsWith("audio/")) continue
            val streaming = resource.optString("streaming").uppercase(Locale.ROOT)
            val quality = resource.optString("quality").trim()
            val scored = Scored(url, quality, score(url, quality))
            val path = url.substringBefore('?').lowercase(Locale.ROOT)
            val isProgressive = streaming == "PROGRESSIVE" &&
                (mime == "video/mp4" || mime == "application/mp4" || path.endsWith(".mp4"))
            val isHls = streaming == "HLS" ||
                mime.contains("mpegurl") ||
                mime.contains("m3u8") ||
                path.endsWith(".m3u8")
            if (isProgressive) {
                progressive += scored
            } else if (isHls) {
                hls += scored
            }
        }

        progressive.maxByOrNull { it.score }?.let { best ->
            return PlaybackChoice.Progressive(title, best.url, displayQuality(best))
        }
        hls.maxByOrNull { it.score }?.let { best ->
            return PlaybackChoice.Hls(title, best.url, displayQuality(best))
        }
        if (sawDrm) return PlaybackChoice.DrmProtected
        if (blocked != null) return PlaybackChoice.Unavailable("blocked")
        return PlaybackChoice.Unavailable("empty")
    }

    internal fun score(url: String, quality: String): Int {
        val normalizedUrl = url.lowercase(Locale.ROOT)
        val normalizedQuality = quality.uppercase(Locale.ROOT)
        var value = 0
        if (normalizedQuality == "HD") value += 100
        if (normalizedQuality == "SD") value += 40
        if (normalizedUrl.contains("q60")) value += 30
        if (normalizedUrl.contains("q50")) value += 10
        if (normalizedUrl.startsWith("https://")) value += 1
        return value
    }

    private fun isDrm(resource: JSONObject): Boolean {
        val drmList = resource.optJSONArray("drmList")
        if (drmList != null && drmList.length() > 0) return true
        return DrmSignals.isDrm(resource.optString("tokenType")) ||
            DrmSignals.isDrm(resource.optString("protection"))
    }

    private fun displayQuality(item: Scored): String {
        val quality = item.quality.uppercase(Locale.ROOT)
        if (quality == "HD" || quality == "SD") return quality
        val url = item.url.lowercase(Locale.ROOT)
        if (url.contains("q60")) return "HD"
        if (url.contains("q50")) return "SD"
        return item.quality
    }

    private fun firstNonBlank(vararg values: String?): String? {
        return values.firstOrNull { !it.isNullOrBlank() }?.trim()
    }

    private data class Scored(val url: String, val quality: String, val score: Int)
}
