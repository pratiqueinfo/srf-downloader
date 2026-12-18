package com.srfdownloader.app.download

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.srfdownloader.core.AlbumPaths
import com.srfdownloader.core.FilenameSanitizer
import com.srfdownloader.core.UserText
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.coroutines.cancellation.CancellationException

class GallerySaver(private val context: Context) {
    private var activeRelativePath: String = AlbumPaths.MOVIES

    fun cleanupStalePending() {
        if (Build.VERSION.SDK_INT < 29) return
        try {
            val resolver = context.contentResolver
            val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val ids = mutableListOf<Long>()
            resolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID),
                "${MediaStore.MediaColumns.IS_PENDING}=?",
                arrayOf("1"),
                null,
            )?.use { cursor ->
                val column = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                while (cursor.moveToNext()) ids += cursor.getLong(column)
            }
            ids.forEach { id ->
                resolver.delete(ContentUris.withAppendedId(collection, id), null, null)
            }
        } catch (_: Exception) {
            // A failed cleanup must not block a new public download.
        }
    }

    fun consume(
        displayName: String,
        relativePath: String,
        shouldContinue: () -> Boolean,
        onBeforeFinish: () -> Unit,
        write: (OutputStream) -> Unit,
    ): String {
        activeRelativePath = AlbumPaths.forExisting(relativePath, null)
        val name = FilenameSanitizer.nextAvailable(displayName, ::exists)
        val sink = if (Build.VERSION.SDK_INT >= 29) openMediaStore(name) else openLegacy(name)
        try {
            write(sink.counting)
            if (!shouldContinue()) throw CancellationException()
            sink.counting.flush()
            onBeforeFinish()
            finish(sink)
            return sink.displayName
        } catch (error: Throwable) {
            abort(sink)
            throw error
        }
    }

    fun importFile(
        displayName: String,
        relativePath: String,
        file: File,
        shouldContinue: () -> Boolean,
        onBeforeFinish: () -> Unit,
        onProgress: (Long, Long) -> Unit,
    ): String {
        return consume(displayName, relativePath, shouldContinue, onBeforeFinish) { output ->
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
                if (total > 0 && written != total) {
                    throw UserMessageException(UserText.INCOMPLETE_COPY)
                }
            }
        }
    }

    @RequiresApi(29)
    private fun openMediaStore(displayName: String): Sink {
        val attempts = listOf(activeRelativePath, activeRelativePath.trimEnd('/'), AlbumPaths.MOVIES, "Movies")
            .distinct()
        var last: Exception? = null
        for (path in attempts) {
            try {
                return insertPending(displayName, path)
            } catch (error: IllegalArgumentException) {
                last = error
            }
        }
        throw last ?: UserMessageException(UserText.GALLERY)
    }

    @RequiresApi(29)
    private fun insertPending(displayName: String, relativePath: String): Sink {
        val values = contentValues(displayName)
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
        values.put(MediaStore.MediaColumns.IS_PENDING, 1)
        val resolver = context.contentResolver
        val primary = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(primary, values)
            ?: resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw UserMessageException(UserText.GALLERY)
        try {
            val stream = resolver.openOutputStream(uri) ?: throw UserMessageException(UserText.GALLERY)
            activeRelativePath = relativePath
            return Sink(displayName, uri, null, CountingOutputStream(stream))
        } catch (error: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
    }

    @Suppress("DEPRECATION")
    private fun openLegacy(displayName: String): Sink {
        if (Environment.getExternalStorageState() != Environment.MEDIA_MOUNTED) {
            throw UserMessageException(UserText.GALLERY)
        }
        val directory = legacyDirectory(activeRelativePath)
        if (!directory.exists() && !directory.mkdirs()) throw UserMessageException(UserText.GALLERY)
        val file = File(directory, displayName)
        return Sink(displayName, null, file, CountingOutputStream(FileOutputStream(file)))
    }

    private fun finish(sink: Sink) {
        val size = sink.counting.count
        sink.close()
        if (sink.uri != null && Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            values.put(MediaStore.MediaColumns.SIZE, size)
            values.put(MediaStore.MediaColumns.DATE_MODIFIED, System.currentTimeMillis() / 1000)
            context.contentResolver.update(sink.uri, values, null, null)
        } else if (sink.file != null) {
            MediaScannerConnection.scanFile(
                context,
                arrayOf(sink.file.absolutePath),
                arrayOf("video/mp4"),
                null,
            )
        }
    }

    private fun abort(sink: Sink) {
        sink.close()
        if (sink.uri != null) {
            runCatching { context.contentResolver.delete(sink.uri, null, null) }
        }
        sink.file?.delete()
    }

    private fun exists(displayName: String): Boolean {
        if (Build.VERSION.SDK_INT >= 29) {
            return try {
                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val path = activeRelativePath
                val alternate = path.trimEnd('/')
                context.contentResolver.query(
                    collection,
                    arrayOf(MediaStore.MediaColumns._ID),
                    "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND (${MediaStore.MediaColumns.RELATIVE_PATH}=? OR ${MediaStore.MediaColumns.RELATIVE_PATH}=?)",
                    arrayOf(displayName, path, alternate),
                    null,
                )?.use { it.moveToFirst() } ?: false
            } catch (_: Exception) {
                false
            }
        }
        return File(legacyDirectory(activeRelativePath), displayName).exists()
    }

    @Suppress("DEPRECATION")
    private fun legacyDirectory(relativePath: String): File {
        val safe = AlbumPaths.forExisting(relativePath, null).trim('/')
        val root = safe.substringBefore('/')
        val child = safe.substringAfter('/', "")
        val publicRoot = when (root) {
            "DCIM" -> Environment.DIRECTORY_DCIM
            "Pictures" -> Environment.DIRECTORY_PICTURES
            else -> Environment.DIRECTORY_MOVIES
        }
        val base = Environment.getExternalStoragePublicDirectory(publicRoot)
        return if (child.isEmpty()) base else File(base, child)
    }

    private fun contentValues(displayName: String): ContentValues {
        val now = System.currentTimeMillis() / 1000
        return ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            put(MediaStore.MediaColumns.DATE_ADDED, now)
            put(MediaStore.MediaColumns.DATE_MODIFIED, now)
            put(MediaStore.Video.Media.TITLE, displayName.removeSuffix(".mp4"))
        }
    }

    private class Sink(
        val displayName: String,
        val uri: Uri?,
        val file: File?,
        val counting: CountingOutputStream,
    ) {
        private var closed = false

        fun close() {
            if (closed) return
            closed = true
            runCatching { counting.close() }
        }
    }

    private class CountingOutputStream(private val delegate: OutputStream) : OutputStream() {
        var count: Long = 0
            private set

        override fun write(byte: Int) {
            delegate.write(byte)
            count += 1
        }

        override fun write(buffer: ByteArray, offset: Int, length: Int) {
            delegate.write(buffer, offset, length)
            count += length
        }

        override fun flush() = delegate.flush()

        override fun close() = delegate.close()
    }
}
