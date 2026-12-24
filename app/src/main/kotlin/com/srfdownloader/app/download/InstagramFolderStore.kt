package com.srfdownloader.app.download

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.srfdownloader.core.FolderLabels

class InstagramFolderStore(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun savedUri(): Uri? {
        val raw = prefs.getString(KEY_URI, null) ?: return null
        val uri = Uri.parse(raw)
        val granted = app.contentResolver.persistedUriPermissions.any { permission ->
            permission.uri == uri && permission.isWritePermission
        }
        return if (granted) uri else null
    }

    fun save(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        app.contentResolver.takePersistableUriPermission(uri, flags)
        prefs.edit().putString(KEY_URI, uri.toString()).apply()
    }

    fun label(): String {
        val uri = savedUri() ?: return DEFAULT_LABEL
        return FolderLabels.fromTreeUri(uri.toString()).ifBlank { DEFAULT_LABEL }
    }

    companion object {
        const val DEFAULT_PATH = "Movies/Instagram/"
        const val DEFAULT_LABEL = "Movies / Instagram"
        private const val PREFS = "instagram_folder"
        private const val KEY_URI = "tree_uri"
    }
}
