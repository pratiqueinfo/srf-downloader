package com.srfdownloader.app.download

import com.srfdownloader.core.ClipError
import com.srfdownloader.core.ClipField
import com.srfdownloader.core.DrmSignals
import com.srfdownloader.core.UserText
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class UserMessageException(val key: UserText) : IOException(key.name)

class ClipRejectedException(val field: ClipField?, val error: ClipError) : IOException("clip")

class SrgHttpException(val code: Int) : IOException("HTTP $code")

object UserErrors {
    fun toNotice(error: Throwable): AppNotice {
        generateSequence(error) { it.cause }
            .filterIsInstance<ClipRejectedException>()
            .firstOrNull()
            ?.let { return AppNotice.Clip(it.field, it.error) }

        generateSequence(error) { it.cause }
            .filterIsInstance<UserMessageException>()
            .firstOrNull()
            ?.let { return AppNotice.Fixed(it.key) }

        val combined = generateSequence(error) { it.cause }
            .joinToString("\n") { it.message.orEmpty() }
        if (DrmSignals.isDrm(combined)) return AppNotice.Fixed(UserText.DRM)
        instagramHint(combined)?.let { return AppNotice.Fixed(it) }

        generateSequence(error) { it.cause }
            .filterIsInstance<SrgHttpException>()
            .firstOrNull()
            ?.let { http ->
                return when (http.code) {
                    404, 410 -> AppNotice.Fixed(UserText.NOT_FOUND)
                    403, 451 -> AppNotice.Fixed(UserText.BLOCKED)
                    else -> AppNotice.Http(http.code)
                }
            }

        if (isNetwork(error)) return AppNotice.Fixed(UserText.NETWORK)

        val line = combined.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "clip" && !it.startsWith("HTTP ") }
            .lastOrNull { it.contains("ERROR", ignoreCase = true) }
            ?: combined.lineSequence()
                .map { it.trim() }
                .lastOrNull { it.isNotEmpty() && it != "clip" && !it.all { char -> char.isUpperCase() || char == '_' } }
        if (line.isNullOrBlank()) return AppNotice.Fixed(UserText.DOWNLOAD_FAILED)
        return AppNotice.Detail(line.take(180))
    }

    private fun instagramHint(text: String): UserText? {
        val lower = text.lowercase()
        val mentionsInstagram = lower.contains("instagram")
        if (!mentionsInstagram) return null
        if (lower.contains("login") || lower.contains("log in") || lower.contains("sign in") ||
            lower.contains("private") || lower.contains("restricted")
        ) {
            return UserText.INSTAGRAM_PRIVATE
        }
        if (lower.contains("unable to extract") || lower.contains("unsupported url") ||
            lower.contains("please update") || lower.contains("update yt-dlp")
        ) {
            return UserText.INSTAGRAM_UPDATE
        }
        return null
    }

    private fun isNetwork(error: Throwable): Boolean {
        return generateSequence(error) { it.cause }.any { cause ->
            cause is UnknownHostException ||
                cause is SocketTimeoutException ||
                cause is ConnectException ||
                (cause is IOException && cause.message?.let { message ->
                    val text = message.lowercase()
                    text.contains("unable to resolve host") ||
                        text.contains("failed to connect") ||
                        text.contains("timeout")
                } == true)
        }
    }
}
