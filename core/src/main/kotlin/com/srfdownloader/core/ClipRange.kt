package com.srfdownloader.core

data class ClipRange(
    val startSeconds: Long,
    val endSeconds: Long?,
    val ytDlpSection: String,
    val fileNameSuffix: String,
) {
    fun ytDlpOptions(): List<Pair<String, String?>> {
        return listOf(
            "--download-sections" to ytDlpSection,
            "--force-keyframes-at-cuts" to null,
        )
    }

    fun displayFileName(title: String?): String {
        val room = (FilenameSanitizer.MAX_BASE - fileNameSuffix.length).coerceAtLeast(1)
        var trimmed = FilenameSanitizer.sanitizeBase(title).take(room).trim('_', '.')
        if (trimmed.isEmpty() || trimmed.length > room) {
            trimmed = trimmed.take(room).trim('_', '.')
        }
        if (trimmed.isEmpty()) trimmed = "v"
        return "$trimmed$fileNameSuffix.mp4"
    }
}

object ClipRangeParser {
    const val INVALID_TIME = "Format d'heure invalide. Utilisez h.m.s ou h:m:s (ex. 0.0.10 ou 0:05:30), ou m.s / m:s (ex. 0.10)."
    const val NEGATIVE = "Les temps négatifs ne sont pas acceptés."
    const val MINUTES = "Les minutes doivent être inférieures à 60."
    const val SECONDS = "Les secondes doivent être inférieures à 60."
    const val NEED_BOUND = "Indiquez au moins un début ou une fin."
    const val END_NOT_AFTER_START = "La fin doit être après le début."

    private val digits = Regex("\\d+")
    private val negativeComponent = Regex("(^|[.:])-\\d")

    fun parse(startRaw: String?, endRaw: String?): ClipParseResult {
        val start = parseBound(startRaw, "Début")
        val end = parseBound(endRaw, "Fin")
        val startError = (start as? Bound.Invalid)?.message
        if (startError != null) return ClipParseResult.Rejected(startError)
        val endError = (end as? Bound.Invalid)?.message
        if (endError != null) return ClipParseResult.Rejected(endError)
        val startSeconds = (start as Bound.Value).seconds
        val endSeconds = (end as Bound.Value).seconds
        if (startSeconds == null && endSeconds == null) {
            return ClipParseResult.Rejected(NEED_BOUND)
        }
        val resolvedStart = startSeconds ?: 0L
        if (endSeconds != null && resolvedStart >= endSeconds) {
            return ClipParseResult.Rejected(END_NOT_AFTER_START)
        }
        val startClock = formatClock(resolvedStart)
        val endToken = if (endSeconds == null) "inf" else formatClock(endSeconds)
        val endSuffix = if (endSeconds == null) "fin" else endToken.replace(':', '-')
        return ClipParseResult.Accepted(
            ClipRange(
                startSeconds = resolvedStart,
                endSeconds = endSeconds,
                ytDlpSection = "*$startClock-$endToken",
                fileNameSuffix = "_${startClock.replace(':', '-')}_$endSuffix",
            ),
        )
    }

    private fun parseBound(raw: String?, label: String): Bound {
        val text = raw?.trim { it.isWhitespace() }.orEmpty()
        if (text.isEmpty()) return Bound.Value(null)
        if (negativeComponent.containsMatchIn(text)) return Bound.Invalid("$label : $NEGATIVE")
        val hasDot = '.' in text
        val hasColon = ':' in text
        if (hasDot == hasColon) return Bound.Invalid("$label : $INVALID_TIME")
        val parts = text.split(if (hasDot) '.' else ':')
        if (parts.size !in 2..3 || parts.any { !digits.matches(it) }) {
            return Bound.Invalid("$label : $INVALID_TIME")
        }
        val numbers = parts.map { part ->
            part.toLongOrNull() ?: return Bound.Invalid("$label : $INVALID_TIME")
        }
        val hours: Long
        val minutes: Long
        val seconds: Long
        if (numbers.size == 2) {
            hours = 0L
            minutes = numbers[0]
            seconds = numbers[1]
        } else {
            hours = numbers[0]
            minutes = numbers[1]
            seconds = numbers[2]
        }
        if (hours < 0L || minutes < 0L || seconds < 0L) return Bound.Invalid("$label : $NEGATIVE")
        if (minutes >= 60L) return Bound.Invalid("$label : $MINUTES")
        if (seconds >= 60L) return Bound.Invalid("$label : $SECONDS")
        val total = try {
            Math.addExact(
                Math.addExact(Math.multiplyExact(hours, 3600L), Math.multiplyExact(minutes, 60L)),
                seconds,
            )
        } catch (_: ArithmeticException) {
            return Bound.Invalid("$label : $INVALID_TIME")
        }
        return Bound.Value(total)
    }

    private fun formatClock(totalSeconds: Long): String {
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val hourText = if (hours < 100L) pad2(hours) else hours.toString()
        return "$hourText:${pad2(minutes)}:${pad2(seconds)}"
    }

    private fun pad2(value: Long): String = if (value < 10L) "0$value" else value.toString()

    private sealed class Bound {
        data class Value(val seconds: Long?) : Bound()
        data class Invalid(val message: String) : Bound()
    }
}

sealed class ClipParseResult {
    data class Accepted(val range: ClipRange) : ClipParseResult()
    data class Rejected(val message: String) : ClipParseResult()
}
