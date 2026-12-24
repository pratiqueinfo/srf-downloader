package com.srfdownloader.core

enum class UserText {
    DRM,
    NO_STREAM,
    BLOCKED,
    INVALID,
    BAD_RESPONSE,
    NOT_FOUND,
    GALLERY,
    NETWORK,
    UPDATE_FAIL,
    UPDATE_OK,
    UPDATE_CURRENT,
    DONE,
    SAVING,
    DOWNLOADING,
    TRIMMING,
    ANALYZING,
    PREPARING_ENGINE,
    UPDATING,
    MERGING,
    BUSY,
    EMPTY_CLIPBOARD,
    STORAGE_DENIED,
    NO_MP4,
    INTERRUPTED,
    IDLE,
    START_FAILED,
    INCOMPLETE,
    INCOMPLETE_COPY,
    DOWNLOAD_FAILED,
    INVALID_INSTAGRAM,
    INSTAGRAM_PRIVATE,
    INSTAGRAM_UPDATE,
}

object DrmSignals {
    private val token = Regex("(?<![a-z0-9])(drm|widevine|playready|fairplay)(?![a-z0-9])")

    fun isDrm(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        return token.containsMatchIn(text.lowercase())
    }
}
