package com.srfdownloader.app.download

import android.content.Context
import com.srfdownloader.app.R
import com.srfdownloader.core.ClipError
import com.srfdownloader.core.ClipField
import com.srfdownloader.core.UserText

sealed class AppNotice {
    data class Fixed(val key: UserText) : AppNotice()
    data class Http(val code: Int) : AppNotice()
    data class Detail(val line: String) : AppNotice()
    data class Clip(val field: ClipField?, val error: ClipError) : AppNotice()
}

object Texts {
    fun res(key: UserText): Int = when (key) {
        UserText.DRM -> R.string.msg_drm
        UserText.NO_STREAM -> R.string.msg_no_stream
        UserText.BLOCKED -> R.string.msg_blocked
        UserText.INVALID -> R.string.msg_invalid
        UserText.BAD_RESPONSE -> R.string.msg_bad_response
        UserText.NOT_FOUND -> R.string.msg_not_found
        UserText.GALLERY -> R.string.msg_gallery
        UserText.NETWORK -> R.string.msg_network
        UserText.UPDATE_FAIL -> R.string.msg_update_fail
        UserText.UPDATE_OK -> R.string.msg_update_ok
        UserText.UPDATE_CURRENT -> R.string.msg_update_current
        UserText.DONE -> R.string.msg_done
        UserText.SAVING -> R.string.msg_saving
        UserText.DOWNLOADING -> R.string.msg_downloading
        UserText.TRIMMING -> R.string.msg_trimming
        UserText.ANALYZING -> R.string.msg_analyzing
        UserText.PREPARING_ENGINE -> R.string.msg_preparing
        UserText.UPDATING -> R.string.msg_updating
        UserText.MERGING -> R.string.msg_merging
        UserText.BUSY -> R.string.msg_busy
        UserText.EMPTY_CLIPBOARD -> R.string.msg_empty_clipboard
        UserText.STORAGE_DENIED -> R.string.msg_storage_denied
        UserText.NO_MP4 -> R.string.msg_no_mp4
        UserText.INTERRUPTED -> R.string.msg_interrupted
        UserText.IDLE -> R.string.msg_idle
        UserText.START_FAILED -> R.string.msg_start_failed
        UserText.INCOMPLETE -> R.string.msg_incomplete
        UserText.INCOMPLETE_COPY -> R.string.msg_incomplete_copy
        UserText.DOWNLOAD_FAILED -> R.string.msg_download_failed
        UserText.INVALID_INSTAGRAM -> R.string.msg_invalid_instagram
        UserText.INSTAGRAM_PRIVATE -> R.string.msg_instagram_private
        UserText.INSTAGRAM_UPDATE -> R.string.msg_instagram_update
    }

    fun resolve(context: Context, notice: AppNotice): String = when (notice) {
        is AppNotice.Fixed -> context.getString(res(notice.key))
        is AppNotice.Http -> context.getString(R.string.msg_http, notice.code)
        is AppNotice.Detail -> context.getString(R.string.msg_download_failed_detail, notice.line)
        is AppNotice.Clip -> {
            val reason = context.getString(
                when (notice.error) {
                    ClipError.INVALID -> R.string.clip_invalid
                    ClipError.NEGATIVE -> R.string.clip_negative
                    ClipError.MINUTES -> R.string.clip_minutes
                    ClipError.SECONDS -> R.string.clip_seconds
                    ClipError.NEED_BOUND -> R.string.clip_need_bound
                    ClipError.END_BEFORE_START -> R.string.clip_end_before_start
                },
            )
            val field = when (notice.field) {
                ClipField.START -> context.getString(R.string.trim_start)
                ClipField.END -> context.getString(R.string.trim_end)
                null -> null
            }
            if (field == null) reason else context.getString(R.string.clip_field_error, field, reason)
        }
    }
}
