package com.srfdownloader.app.download

import com.srfdownloader.core.Messages
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.OutputStream
import kotlin.coroutines.cancellation.CancellationException

class ProgressiveDownloader(private val client: OkHttpClient) {
    @Volatile
    private var active: Call? = null

    fun cancel() {
        active?.cancel()
    }

    fun download(
        url: String,
        output: OutputStream,
        shouldContinue: () -> Boolean,
        onProgress: (downloaded: Long, total: Long) -> Unit,
    ) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", SrgClient.USER_AGENT)
            .header("Accept", "*/*")
            .build()
        val call = client.newCall(request)
        active = call
        try {
            call.execute().use { response ->
                if (!response.isSuccessful) throw SrgHttpException(response.code)
                val type = response.header("Content-Type").orEmpty().lowercase().substringBefore(';').trim()
                if (type.startsWith("text/") || type.contains("html") || type.contains("json") || type.contains("xml")) {
                    throw UserMessageException(Messages.NO_STREAM)
                }
                val body = response.body ?: throw UserMessageException(Messages.NO_STREAM)
                val total = body.contentLength()
                var downloaded = 0L
                body.byteStream().use { input ->
                    val buffer = ByteArray(256 * 1024)
                    while (true) {
                        if (!shouldContinue()) throw CancellationException()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress(downloaded, total)
                    }
                }
                if (downloaded <= 0L) throw UserMessageException(Messages.NO_STREAM)
                if (total > 0 && downloaded != total) {
                    throw IOException("Téléchargement incomplet.")
                }
            }
        } finally {
            if (active === call) active = null
        }
    }
}
