package com.srfdownloader.app.download

import com.srfdownloader.core.Messages
import kotlinx.coroutines.flow.MutableStateFlow

object DownloadState {
    data class Ui(
        val phase: String = Messages.IDLE,
        val detail: String = "",
        val percent: Int? = null,
        val indeterminate: Boolean = false,
        val busy: Boolean = false,
        val error: Boolean = false,
        val done: Boolean = false,
    )

    val flow = MutableStateFlow(Ui())

    fun begin(phase: String) {
        flow.value = Ui(phase = phase, indeterminate = true, busy = true)
    }

    fun phase(text: String, indeterminate: Boolean) {
        val current = flow.value
        flow.value = current.copy(phase = text, indeterminate = indeterminate, busy = true, error = false, done = false)
    }

    fun progress(phase: String, detail: String, percent: Int?, indeterminate: Boolean) {
        flow.value = Ui(
            phase = phase,
            detail = detail,
            percent = percent,
            indeterminate = indeterminate,
            busy = true,
        )
    }

    fun success(phase: String, detail: String, percent: Int?) {
        flow.value = Ui(phase = phase, detail = detail, percent = percent, busy = false, done = true)
    }

    fun failure(text: String) {
        flow.value = Ui(phase = text, busy = false, error = true)
    }
}
