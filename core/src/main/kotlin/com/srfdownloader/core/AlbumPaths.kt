package com.srfdownloader.core

data class VideoAlbum(
    val label: String,
    val relativePath: String,
    val isCreateAction: Boolean = false,
    val isBrowseAction: Boolean = false,
)

object AlbumPaths {
    const val MOVIES = "Movies/"
    const val RECENTS_LABEL = "Récents (Movies)"
    const val CREATE_LABEL = "+ Nouvel album…"
    const val BROWSE_LABEL = "Voir mes albums"

    val recents = VideoAlbum(RECENTS_LABEL, MOVIES)
    val createAction = VideoAlbum(CREATE_LABEL, "", isCreateAction = true)
    val browseAction = VideoAlbum(BROWSE_LABEL, "", isBrowseAction = true)

    private val allowedRoots = listOf("Movies", "DCIM", "Pictures")
    private val forbidden = Regex("""[/\\:*?"<>|]""")

    fun sanitizeAlbumName(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var value = raw.replace('\u00A0', ' ')
        value = forbidden.replace(value, "")
        while (value.contains("..")) {
            value = value.replace("..", "")
        }
        value = value.replace(Regex("\\s+"), " ").trim().trim('.')
        if (value.isEmpty() || value.all { it == '.' } || value.contains("..")) return ""
        return value.take(80).trim().trim('.').ifEmpty { "" }
    }

    fun forCustomName(rawName: String?): String {
        val name = sanitizeAlbumName(rawName)
        if (name.isEmpty()) return MOVIES
        return "Movies/$name/"
    }

    fun forExisting(relativePath: String?, bucketDisplayName: String?): String {
        preserveRelativePath(relativePath)?.let { return it }
        val bucket = sanitizeAlbumName(bucketDisplayName)
        if (bucket.isNotEmpty()) return "Movies/$bucket/"
        val leaf = leafAlbumName(relativePath)
        if (leaf.isNotEmpty()) return "Movies/$leaf/"
        return MOVIES
    }

    fun labelFor(relativePath: String, bucketDisplayName: String? = null): String {
        val path = forExisting(relativePath, bucketDisplayName)
        if (path == MOVIES) return RECENTS_LABEL
        val bucket = sanitizeAlbumName(bucketDisplayName)
        if (bucket.isNotEmpty() && path.endsWith("/$bucket/")) return bucket
        return path.trim('/').substringAfterLast('/').ifEmpty { RECENTS_LABEL }
    }

    fun relativeFromPublicFile(absolutePath: String?): String? {
        if (absolutePath.isNullOrBlank() || absolutePath.contains("..")) return null
        val unified = absolutePath.replace('\\', '/')
        var matchAt = -1
        var matchedRoot = ""
        for (root in allowedRoots) {
            val marker = "/$root/"
            val index = unified.lastIndexOf(marker, ignoreCase = true)
            if (index > matchAt) {
                matchAt = index
                matchedRoot = root
            }
        }
        if (matchAt < 0) return null
        val fromRoot = unified.substring(matchAt + 1)
        val directory = fromRoot.substringBeforeLast('/')
        if (directory.isEmpty()) return null
        return preserveRelativePath("$directory/")
            ?: preserveRelativePath("$matchedRoot/")
    }

    private fun leafAlbumName(relativePath: String?): String {
        if (relativePath.isNullOrBlank() || relativePath.contains("..")) return ""
        val segments = relativePath
            .replace('\\', '/')
            .split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "." }
        return sanitizeAlbumName(segments.lastOrNull())
    }

    private fun preserveRelativePath(relativePath: String?): String? {
        if (relativePath.isNullOrBlank() || relativePath.contains("..")) return null
        val segments = relativePath
            .replace('\\', '/')
            .split('/')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "." }
        if (segments.isEmpty() || segments.any { it == ".." || it.contains("..") }) return null
        val canonicalRoot = allowedRoots.firstOrNull { it.equals(segments.first(), ignoreCase = true) }
            ?: return null
        val children = segments.drop(1).map { sanitizeAlbumName(it) }.filter { it.isNotEmpty() }
        return (listOf(canonicalRoot) + children).joinToString(separator = "/", postfix = "/")
    }
}
