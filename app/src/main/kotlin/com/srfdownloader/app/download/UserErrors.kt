package com.srfdownloader.app.download

import com.srfdownloader.core.DrmSignals
import com.srfdownloader.core.Messages
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class UserMessageException(message: String) : IOException(message)

class SrgHttpException(val code: Int) : IOException("HTTP $code")

object UserErrors {
    fun toMessage(error: Throwable): String {
        generateSequence(error) { it.cause }
            .filterIsInstance<UserMessageException>()
            .firstOrNull()
            ?.message
            ?.let { return it }

        val combined = generateSequence(error) { it.cause }
            .joinToString("\n") { it.message.orEmpty() }
        if (DrmSignals.isDrm(combined)) return Messages.DRM

        generateSequence(error) { it.cause }
            .filterIsInstance<SrgHttpException>()
            .firstOrNull()
            ?.let { http ->
                return when (http.code) {
                    404, 410 -> Messages.NOT_FOUND
                    403, 451 -> Messages.BLOCKED
                    else -> "Le service a répondu ${http.code}."
                }
            }

        if (isNetwork(error)) return Messages.NETWORK

        val line = combined.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .lastOrNull { it.contains("ERROR", ignoreCase = true) }
            ?: combined.lineSequence().map { it.trim() }.lastOrNull { it.isNotEmpty() }
        if (line.isNullOrBlank()) return "Échec du téléchargement."
        return "Échec : ${line.take(180)}"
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
