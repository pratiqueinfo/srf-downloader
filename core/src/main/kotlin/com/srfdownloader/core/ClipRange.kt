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

enum class ClipField { START, END }

enum class ClipError {
    INVALID,
    NEGATIVE,
    MINUTES,
    SECONDS,
    NEED_BOUND,
    END_BEFORE_START,
}

object ClipRangeParser {
    private val digits = Regex("\\d+")
    private val negativeComponent = Regex("(^|[.:])-\\d")

    fun parse(startRaw: String?, endRaw: String?): ClipParseResult {
        val start = parseBound(startRaw)
        val end = parseBound(endRaw)
        if (start is Bound.Invalid) return ClipParseResult.Rejected(ClipField.START, start.error)
        if (end is Bound.Invalid) return ClipParseResult.Rejected(ClipField.END, end.error)
        val startSeconds = (start as Bound.Value).seconds
        val endSeconds = (end as Bound.Value).seconds
        if (startSeconds == null && endSeconds == null) {
            return ClipParseResult.Rejected(null, ClipError.NEED_BOUND)
        }
        val resolvedStart = startSeconds ?: 0L
        if (endSeconds != null && resolvedStart >= endSeconds) {
            return ClipParseResult.Rejected(null, ClipError.END_BEFORE_START)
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

    private fun parseBound(raw: String?): Bound {
        val text = raw?.trim { it.isWhitespace() }.orEmpty()
        if (text.isEmpty()) return Bound.Value(null)
        if (negativeComponent.containsMatchIn(text)) return Bound.Invalid(ClipError.NEGATIVE)
        val hasDot = '.' in text
        val hasColon = ':' in text
        if (hasDot == hasColon) return Bound.Invalid(ClipError.INVALID)
        val parts = text.split(if (hasDot) '.' else ':')
        if (parts.size !in 2..3 || parts.any { !digits.matches(it) }) {
            return Bound.Invalid(ClipError.INVALID)
        }
        val numbers = parts.map { part ->
            part.toLongOrNull() ?: return Bound.Invalid(ClipError.INVALID)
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
        if (hours < 0L || minutes < 0L || seconds < 0L) return Bound.Invalid(ClipError.NEGATIVE)
        if (minutes >= 60L) return Bound.Invalid(ClipError.MINUTES)
        if (seconds >= 60L) return Bound.Invalid(ClipError.SECONDS)
        val total = try {
            Math.addExact(
                Math.addExact(Math.multiplyExact(hours, 3600L), Math.multiplyExact(minutes, 60L)),
                seconds,
            )
        } catch (_: ArithmeticException) {
            return Bound.Invalid(ClipError.INVALID)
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
        data class Invalid(val error: ClipError) : Bound()
    }
}

sealed class ClipParseResult {
    data class Accepted(val range: ClipRange) : ClipParseResult()
    data class Rejected(val field: ClipField?, val error: ClipError) : ClipParseResult()
}
