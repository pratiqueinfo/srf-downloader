package com.srfdownloader.app.download

import com.srfdownloader.core.AlbumPaths
import com.srfdownloader.core.FilenameSanitizer
import com.srfdownloader.core.InputTargets
import com.srfdownloader.core.MediaComposition
import com.srfdownloader.core.Messages
import com.srfdownloader.core.PlaybackChoice
import com.srfdownloader.core.SrgUrn
import com.yausername.youtubedl_android.YoutubeDL
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.isActive

interface DownloadUi {
    fun phase(text: String, indeterminate: Boolean = true)
    fun bytes(phase: String, downloaded: Long, total: Long, quality: String?)
    fun success(phase: String, detail: String, percent: Int?)
    fun failure(text: String)
}

class DownloadWorker(
    private val srgClient: SrgClient,
    private val downloader: ProgressiveDownloader,
    private val gallery: GallerySaver,
    private val ytDlp: YtDlpEngine,
    private val ui: DownloadUi,
) {
    private var relativePath: String = AlbumPaths.MOVIES

    suspend fun download(raw: String, albumPath: String) {
        relativePath = AlbumPaths.forExisting(albumPath, null)
        try {
            downloadInternal(raw)
        } catch (cancelled: CancellationException) {
            ui.failure(Messages.INTERRUPTED)
            throw cancelled
        } catch (error: Throwable) {
            if (!coroutineContext.isActive) {
                ui.failure(Messages.INTERRUPTED)
                return
            }
            ui.failure(UserErrors.toMessage(error))
        }
    }

    suspend fun update() {
        try {
            ui.phase(Messages.PREPARING_ENGINE)
            ytDlp.ensureInitialized()
            ui.phase(Messages.UPDATING)
            when (ytDlp.update()) {
                YoutubeDL.UpdateStatus.DONE -> ui.success(Messages.UPDATE_OK, "", null)
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> ui.success(Messages.UPDATE_CURRENT, "", null)
                null -> ui.failure(Messages.UPDATE_FAIL)
            }
        } catch (cancelled: CancellationException) {
            ui.failure(Messages.INTERRUPTED)
            throw cancelled
        } catch (_: Throwable) {
            if (!coroutineContext.isActive) {
                ui.failure(Messages.INTERRUPTED)
                return
            }
            ui.failure(Messages.UPDATE_FAIL)
        }
    }

    private suspend fun downloadInternal(raw: String) {
        val target = InputTargets.primaryTarget(raw) ?: throw UserMessageException(Messages.INVALID)
        ui.phase(Messages.ANALYZING)
        gallery.cleanupStalePending()
        val urn = SrgUrn.parse(target) ?: if (InputTargets.isSrgHost(target)) {
            srgClient.findUrnOnPage(target)
        } else {
            null
        }
        if (urn != null) {
            when (val choice = MediaComposition.choose(srgClient.fetchComposition(urn))) {
                is PlaybackChoice.Progressive -> {
                    saveProgressive(choice.title, choice.url, choice.quality)
                    return
                }
                is PlaybackChoice.Hls -> {
                    saveWithEngine(choice.url, choice.title)
                    return
                }
                is PlaybackChoice.DrmProtected -> {
                    // The public composition lists only DRM resources. Do not call yt-dlp.
                    throw UserMessageException(Messages.DRM)
                }
                is PlaybackChoice.Unavailable -> {
                    throw UserMessageException(choice.errorMessage() ?: Messages.NO_STREAM)
                }
            }
        }
        if (target.startsWith("http://") || target.startsWith("https://")) {
            saveWithEngine(target, null)
            return
        }
        throw UserMessageException(Messages.INVALID)
    }

    private suspend fun saveProgressive(title: String, url: String, quality: String) {
        val running = coroutineContext
        val saved = gallery.consume(
            displayName = FilenameSanitizer.toMp4FileName(title),
            relativePath = relativePath,
            shouldContinue = { running.isActive },
            onBeforeFinish = { ui.phase(Messages.SAVING) },
        ) { output ->
            downloader.download(url, output, shouldContinue = { running.isActive }) { downloaded, total ->
                ui.bytes(Messages.DOWNLOADING, downloaded, total, quality)
            }
        }
        ui.success(Messages.DONE, savedDetail(saved), 100)
    }

    private suspend fun saveWithEngine(url: String, knownTitle: String?) {
        val title = knownTitle ?: run {
            ui.phase(Messages.PREPARING_ENGINE)
            ytDlp.readTitle(url)
        }
        ui.phase(Messages.DOWNLOADING)
        val file = ytDlp.download(url) { downloaded, total, merging ->
            if (merging) {
                ui.phase(Messages.MERGING)
            } else {
                ui.bytes(Messages.DOWNLOADING, downloaded, total, null)
            }
        }
        val running = coroutineContext
        try {
            val saved = gallery.importFile(
                displayName = FilenameSanitizer.toMp4FileName(title),
                relativePath = relativePath,
                file = file,
                shouldContinue = { running.isActive },
                onBeforeFinish = { ui.phase(Messages.SAVING) },
            ) { written, total ->
                ui.bytes(Messages.SAVING, written, total, null)
            }
            ui.success(Messages.DONE, savedDetail(saved), 100)
        } finally {
            file.parentFile?.deleteRecursively()
        }
    }

    private fun savedDetail(fileName: String): String {
        return "$fileName · ${AlbumPaths.labelFor(relativePath)}"
    }
}
