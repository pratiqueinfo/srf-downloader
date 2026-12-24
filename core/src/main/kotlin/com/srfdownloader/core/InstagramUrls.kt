package com.srfdownloader.core

object InstagramUrls {
    private val hostPattern = Regex("""(?i)^https?://([^/?#]+)""")
    private val videoPath = Regex("""(?i)^/(reel|reels|p|tv)/[^/]+/?$""")

    fun videoUrl(input: String?): String? {
        val url = InputTargets.primaryTarget(input) ?: return null
        return url.takeIf { isPublicVideo(it) }
    }

    fun isInstagramHost(url: String): Boolean {
        val host = hostOf(url) ?: return false
        return host == "instagram.com" || host.endsWith(".instagram.com") ||
            host == "instagr.am" || host.endsWith(".instagr.am")
    }

    fun isPublicVideo(url: String): Boolean {
        if (!isInstagramHost(url)) return false
        val path = pathOf(url)
        val host = hostOf(url).orEmpty()
        if (host == "instagr.am" || host.endsWith(".instagr.am")) {
            return path.length > 1
        }
        return videoPath.matches(path)
    }

    private fun hostOf(url: String): String? {
        val raw = hostPattern.find(url)?.groupValues?.get(1) ?: return null
        return raw.substringAfter('@').substringBefore(':').lowercase()
    }

    private fun pathOf(url: String): String {
        val withoutScheme = url.substringAfter("://")
        val path = withoutScheme.substringAfter('/', missingDelimiterValue = "")
        val clean = path.substringBefore('?').substringBefore('#')
        return if (clean.isEmpty()) "/" else "/$clean"
    }
}
