package com.srfdownloader.core

object InputTargets {
    private val urlPattern = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val hostPattern = Regex("""(?i)^https?://([^/?#]+)""")
    private val srgSuffixes = listOf("srf.ch", "rts.ch", "rsi.ch", "rtr.ch", "swissinfo.ch", "srgssr.ch")

    fun primaryTarget(input: String?): String? {
        val trimmed = input?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val url = urlPattern.find(trimmed)?.value?.trimEnd('.', ',', ';', ')', ']', '>')
        if (url != null) return url
        if (SrgUrn.parse(trimmed) != null) return trimmed
        return null
    }

    fun isSrgHost(url: String): Boolean {
        val host = hostOf(url) ?: return false
        return srgSuffixes.any { suffix -> host == suffix || host.endsWith(".$suffix") }
    }

    private fun hostOf(url: String): String? {
        val raw = hostPattern.find(url)?.groupValues?.get(1) ?: return null
        return raw.substringAfter('@').substringBefore(':').lowercase()
    }
}
