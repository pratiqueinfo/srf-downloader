package com.srfdownloader.app.download

import android.content.Context
import com.srfdownloader.core.AlbumPaths
import com.srfdownloader.core.VideoAlbum

class AlbumStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun customAlbums(): List<VideoAlbum> {
        return prefs.getStringSet(KEY_CUSTOM, emptySet()).orEmpty()
            .map { path -> AlbumPaths.forExisting(path, null) }
            .filter { it != AlbumPaths.MOVIES }
            .distinct()
            .sorted()
            .map { path -> VideoAlbum(AlbumPaths.labelFor(path), path) }
    }

    fun selectedAlbum(): VideoAlbum {
        val path = AlbumPaths.forExisting(prefs.getString(KEY_PATH, null), prefs.getString(KEY_LABEL, null))
        val label = prefs.getString(KEY_LABEL, null)?.takeIf { it.isNotBlank() }
            ?: AlbumPaths.labelFor(path)
        if (path == AlbumPaths.MOVIES) return AlbumPaths.recents
        return VideoAlbum(label, path)
    }

    fun rememberCustom(rawName: String): VideoAlbum {
        val path = AlbumPaths.forCustomName(rawName)
        if (path != AlbumPaths.MOVIES) {
            val updated = prefs.getStringSet(KEY_CUSTOM, emptySet()).orEmpty().toMutableSet()
            updated.add(path)
            prefs.edit().putStringSet(KEY_CUSTOM, updated).apply()
        }
        val album = if (path == AlbumPaths.MOVIES) AlbumPaths.recents else VideoAlbum(AlbumPaths.labelFor(path), path)
        saveSelection(album)
        return album
    }

    fun saveSelection(album: VideoAlbum) {
        if (album.isCreateAction) return
        val path = AlbumPaths.forExisting(album.relativePath, album.label)
        val stored = if (path == AlbumPaths.MOVIES) AlbumPaths.recents else VideoAlbum(AlbumPaths.labelFor(path, album.label), path)
        prefs.edit()
            .putString(KEY_PATH, stored.relativePath)
            .putString(KEY_LABEL, stored.label)
            .apply()
    }

    companion object {
        private const val PREFS = "video_albums"
        private const val KEY_CUSTOM = "custom_paths"
        private const val KEY_PATH = "selected_path"
        private const val KEY_LABEL = "selected_label"
    }
}
