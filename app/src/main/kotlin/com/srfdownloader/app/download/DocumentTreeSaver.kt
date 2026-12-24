package com.srfdownloader.app.download

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.srfdownloader.core.FilenameSanitizer
import com.srfdownloader.core.UserText
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

class DocumentTreeSaver(private val context: Context) {
    fun importFile(
        treeUri: Uri,
        displayName: String,
        file: File,
        shouldContinue: () -> Boolean,
        onBeforeFinish: () -> Unit,
        onProgress: (Long, Long) -> Unit,
    ): String {
        val tree = DocumentFile.fromTreeUri(context, treeUri)
            ?: throw UserMessageException(UserText.GALLERY)
        if (!tree.canWrite()) throw UserMessageException(UserText.GALLERY)
        val name = FilenameSanitizer.nextAvailable(displayName) { candidate ->
            tree.findFile(candidate) != null
        }
        val created = tree.createFile("video/mp4", name)
            ?: throw UserMessageException(UserText.GALLERY)
        try {
            context.contentResolver.openOutputStream(created.uri)?.use { output ->
                file.inputStream().use { input ->
                    val total = file.length()
                    val buffer = ByteArray(256 * 1024)
                    var written = 0L
                    while (true) {
                        if (!shouldContinue()) throw CancellationException()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        written += read
                        onProgress(written, total)
                    }
                    if (total > 0 && written != total) throw UserMessageException(UserText.INCOMPLETE_COPY)
                }
            } ?: throw UserMessageException(UserText.GALLERY)
            onBeforeFinish()
            return created.name ?: name
        } catch (error: Throwable) {
            created.delete()
            throw error
        }
    }
}
