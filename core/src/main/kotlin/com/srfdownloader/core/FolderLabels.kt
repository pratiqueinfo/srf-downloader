package com.srfdownloader.core

import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object FolderLabels {
    fun fromTreeUri(uri: String?): String {
        if (uri.isNullOrBlank()) return ""
        val marker = "/tree/"
        val index = uri.indexOf(marker)
        if (index < 0) return uri.substringAfterLast('/').ifBlank { uri }
        val encoded = uri.substring(index + marker.length).substringBefore('?').substringBefore('#')
        val decoded = runCatching {
            URLDecoder.decode(encoded, StandardCharsets.UTF_8.name())
        }.getOrDefault(encoded)
        val path = decoded.substringAfter(':', decoded).trim('/')
        if (path.isBlank()) return decoded.substringBefore(':').ifBlank { decoded }
        return path.split('/').filter { it.isNotBlank() }.joinToString(" / ")
    }
}
