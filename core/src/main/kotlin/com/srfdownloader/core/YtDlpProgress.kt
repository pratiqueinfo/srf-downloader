package com.srfdownloader.core

object YtDlpProgress {
    data class Snapshot(
        val percent: Double,
        val totalBytes: Long?,
        val downloadedBytes: Long?,
    )

    private val percentPattern = Regex("""\[download\]\s+(\d+(?:\.\d+)?)%""")
    private val sizePattern = Regex("""of\s+~?\s*([\d.]+)\s*([KMG]i?B)""", RegexOption.IGNORE_CASE)

    fun parse(line: String): Snapshot? {
        val percent = percentPattern.find(line)?.groupValues?.get(1)?.toDoubleOrNull() ?: return null
        val size = sizePattern.find(line)
        val total = if (size == null) {
            null
        } else {
            val amount = size.groupValues[1].toDoubleOrNull()
            if (amount == null) null else toBytes(amount, size.groupValues[2])
        }
        val downloaded = if (total != null) ((total * percent) / 100.0).toLong() else null
        return Snapshot(percent, total, downloaded)
    }

    fun isMerging(line: String): Boolean {
        return line.contains("[Merger]") ||
            line.contains("[ExtractAudio]") ||
            line.contains("Merging formats")
    }

    fun isReencoding(line: String): Boolean {
        return line.contains("[ffmpeg]", ignoreCase = true) || line.contains("frame=")
    }

    private fun toBytes(amount: Double, unit: String): Long {
        val multiplier = when (unit.lowercase()) {
            "b" -> 1.0
            "kib" -> 1024.0
            "mib" -> 1024.0 * 1024.0
            "gib" -> 1024.0 * 1024.0 * 1024.0
            "kb" -> 1000.0
            "mb" -> 1000.0 * 1000.0
            "gb" -> 1000.0 * 1000.0 * 1000.0
            else -> 1.0
        }
        return (amount * multiplier).toLong()
    }
}
