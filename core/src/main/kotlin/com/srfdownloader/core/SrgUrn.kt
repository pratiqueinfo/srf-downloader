package com.srfdownloader.core

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object SrgUrn {
    private val pattern = Regex(
        """urn:(srf|rts|rsi|rtr|swi):video:([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})""",
        RegexOption.IGNORE_CASE,
    )

    fun parse(input: String?): String? {
        if (input.isNullOrBlank()) return null
        val trimmed = input.trim()
        return find(trimmed) ?: find(decode(trimmed))
    }

    fun mediaCompositionUrl(urn: String): String {
        val encoded = URLEncoder.encode(urn, StandardCharsets.UTF_8.name()).replace("+", "%20")
        return "https://il.srgssr.ch/integrationlayer/2.0/mediaComposition/byUrn/$encoded?vector=portalplay"
    }

    private fun find(text: String): String? {
        val match = pattern.find(text) ?: return null
        val businessUnit = match.groupValues[1].lowercase()
        val id = match.groupValues[2].lowercase()
        return "urn:$businessUnit:video:$id"
    }

    private fun decode(value: String): String {
        return try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        } catch (_: IllegalArgumentException) {
            value
        }
    }
}
