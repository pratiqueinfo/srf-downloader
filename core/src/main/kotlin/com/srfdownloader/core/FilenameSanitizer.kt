package com.srfdownloader.core

import java.text.Normalizer

object FilenameSanitizer {
    const val MAX_BASE = 80
    private val mark = Regex("\\p{M}+")
    private val whitespace = Regex("[\\s\\p{Z}]+")
    private val unsafe = Regex("[^A-Za-z0-9._-]+")
    private val repeatedUnderscore = Regex("_+")
    private val safeFile = Regex("[A-Za-z0-9._-]{1,80}\\.mp4")

    fun toMp4FileName(title: String?): String {
        return sanitizeBase(title) + ".mp4"
    }

    fun sanitizeBase(title: String?): String {
        if (title.isNullOrBlank()) return "video"
        var value = foldAccents(title.trim())
        value = whitespace.replace(value, "_")
        value = unsafe.replace(value, "_")
        value = repeatedUnderscore.replace(value, "_")
        value = value.trim('_', '.')
        if (value.length > MAX_BASE) {
            value = value.take(MAX_BASE).trim('_', '.')
        }
        return value.ifEmpty { "video" }
    }

    fun nextAvailable(desiredFileName: String, exists: (String) -> Boolean): String {
        val normalized = toMp4FileName(desiredFileName.replace(Regex("(?i)\\.mp4$"), ""))
        if (!exists(normalized)) return normalized
        val base = normalized.removeSuffix(".mp4").ifEmpty { "video" }
        var index = 2
        while (index < 1000) {
            val suffix = "_$index"
            val room = (MAX_BASE - suffix.length).coerceAtLeast(1)
            var trimmed = base.take(room).trim('_', '.')
            if (trimmed.isEmpty()) trimmed = "video"
            if (trimmed.length > room) trimmed = trimmed.take(room).trim('_', '.')
            if (trimmed.isEmpty()) trimmed = "v"
            val candidate = "$trimmed$suffix.mp4"
            if (!exists(candidate)) return candidate
            index++
        }
        return "video.mp4"
    }

    fun isSafeMp4Name(name: String): Boolean {
        return safeFile.matches(name) && name.none { it.isWhitespace() }
    }

    private fun foldAccents(input: String): String {
        val mapped = input
            .replace("ß", "ss")
            .replace("ẞ", "SS")
            .replace("æ", "ae")
            .replace("Æ", "AE")
            .replace("œ", "oe")
            .replace("Œ", "OE")
            .replace("ø", "o")
            .replace("Ø", "O")
            .replace("ł", "l")
            .replace("Ł", "L")
            .replace("đ", "d")
            .replace("Đ", "D")
            .replace("ð", "d")
            .replace("Ð", "D")
            .replace("þ", "th")
            .replace("Þ", "Th")
            .replace("å", "a")
            .replace("Å", "A")
        val decomposed = Normalizer.normalize(mapped, Normalizer.Form.NFD)
        return mark.replace(decomposed, "")
    }
}
