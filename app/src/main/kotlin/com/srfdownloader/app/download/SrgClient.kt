package com.srfdownloader.app.download

import com.srfdownloader.core.Messages
import com.srfdownloader.core.SrgUrn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.Charset

class SrgClient(private val client: OkHttpClient) {
    fun fetchComposition(urn: String): String {
        val request = Request.Builder()
            .url(SrgUrn.mediaCompositionUrl(urn))
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw SrgHttpException(response.code)
            if (body.isBlank()) throw UserMessageException(Messages.BAD_RESPONSE)
            return body
        }
    }

    fun findUrnOnPage(pageUrl: String): String? {
        val request = Request.Builder()
            .url(pageUrl)
            .header("User-Agent", USER_AGENT)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            SrgUrn.parse(response.request.url.toString())?.let { return it }
            val body = response.body ?: return null
            val text = readLimited(body.byteStream(), MAX_PAGE_BYTES).toString(Charset.forName("UTF-8"))
            return SrgUrn.parse(text)
        }
    }

    private fun readLimited(input: InputStream, max: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (total < max) {
            val read = input.read(buffer, 0, minOf(buffer.size, max - total))
            if (read < 0) break
            output.write(buffer, 0, read)
            total += read
        }
        return output.toByteArray()
    }

    companion object {
        const val USER_AGENT = "Mozilla/5.0"
        private const val MAX_PAGE_BYTES = 2_000_000
    }
}
