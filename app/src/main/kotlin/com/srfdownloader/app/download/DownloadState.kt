package com.srfdownloader.app.download

import com.srfdownloader.core.UserText
import kotlinx.coroutines.flow.MutableStateFlow

object DownloadState {
    data class Ui(
        val phase: AppNotice = AppNotice.Fixed(UserText.IDLE),
        val detail: String = "",
        val percent: Int? = null,
        val indeterminate: Boolean = false,
        val busy: Boolean = false,
        val error: Boolean = false,
        val done: Boolean = false,
    )

    val flow = MutableStateFlow(Ui())

    fun begin(phase: UserText) {
        flow.value = Ui(phase = AppNotice.Fixed(phase), indeterminate = true, busy = true)
    }

    fun phase(text: UserText, indeterminate: Boolean) {
        val current = flow.value
        flow.value = current.copy(
            phase = AppNotice.Fixed(text),
            indeterminate = indeterminate,
            busy = true,
            error = false,
            done = false,
        )
    }

    fun progress(phase: UserText, detail: String, percent: Int?, indeterminate: Boolean) {
        flow.value = Ui(
            phase = AppNotice.Fixed(phase),
            detail = detail,
            percent = percent,
            indeterminate = indeterminate,
            busy = true,
        )
    }

    fun success(phase: UserText, detail: String, percent: Int?) {
        flow.value = Ui(phase = AppNotice.Fixed(phase), detail = detail, percent = percent, busy = false, done = true)
    }

    fun failure(notice: AppNotice) {
        flow.value = Ui(phase = notice, busy = false, error = true)
    }

    fun failure(key: UserText) {
        failure(AppNotice.Fixed(key))
    }
}
