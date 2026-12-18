package com.srfdownloader.app.download

import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.srfdownloader.core.AlbumPaths
import com.srfdownloader.core.VideoAlbum

object AlbumCatalog {
    fun load(context: Context): List<VideoAlbum> {
        return if (Build.VERSION.SDK_INT >= 29) loadFromRelativePath(context) else loadFromFilePath(context)
    }

    @RequiresApi(29)
    private fun loadFromRelativePath(context: Context): List<VideoAlbum> {
        val projection = arrayOf(
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.RELATIVE_PATH,
        )
        return query(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, projection)
    }

    @Suppress("DEPRECATION")
    private fun loadFromFilePath(context: Context): List<VideoAlbum> {
        val projection = arrayOf(
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.DATA,
        )
        return query(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, projection)
    }

    private fun query(
        context: Context,
        collection: android.net.Uri,
        projection: Array<String>,
    ): List<VideoAlbum> {
        val found = linkedMapOf<String, VideoAlbum>()
        try {
            context.contentResolver.query(collection, projection, null, null, null)?.use { cursor ->
                val nameColumn = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val pathColumn = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                val dataColumn = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                while (cursor.moveToNext()) {
                    val bucket = if (nameColumn >= 0) cursor.getString(nameColumn) else null
                    val relative = when {
                        pathColumn >= 0 -> cursor.getString(pathColumn)
                        dataColumn >= 0 -> AlbumPaths.relativeFromPublicFile(cursor.getString(dataColumn))
                        else -> null
                    }
                    val path = AlbumPaths.forExisting(relative, bucket)
                    if (path == AlbumPaths.MOVIES) continue
                    found.putIfAbsent(path, VideoAlbum(AlbumPaths.labelFor(path, bucket), path))
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: IllegalArgumentException) {
            return emptyList()
        }
        return found.values.sortedBy { it.label.lowercase() }
    }
}
