package com.srfdownloader.app.download

import com.srfdownloader.core.AlbumPaths
import com.srfdownloader.core.ClipParseResult
import com.srfdownloader.core.ClipRange
import com.srfdownloader.core.ClipRangeParser
import com.srfdownloader.core.FilenameSanitizer
import com.srfdownloader.core.InputTargets
import com.srfdownloader.core.InstagramUrls
import com.srfdownloader.core.MediaComposition
import com.srfdownloader.core.PlaybackChoice
import com.srfdownloader.core.UserText
import com.srfdownloader.core.SrgUrn
import com.yausername.youtubedl_android.YoutubeDL
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

interface DownloadUi {
    fun phase(text: UserText, indeterminate: Boolean = true)
    fun bytes(phase: UserText, downloaded: Long, total: Long, quality: String?)
    fun success(phase: UserText, detail: String, percent: Int?)
    fun failure(notice: AppNotice)
    fun failure(key: UserText) = failure(AppNotice.Fixed(key))
}

class DownloadWorker(
    private val srgClient: SrgClient,
    private val downloader: ProgressiveDownloader,
    private val gallery: GallerySaver,
    private val treeSaver: DocumentTreeSaver,
    private val ytDlp: YtDlpEngine,
    private val ui: DownloadUi,
    private val savedLine: (fileName: String, albumPath: String) -> String,
) {
    private var relativePath: String = AlbumPaths.MOVIES
    private var destinationLabel: String = AlbumPaths.MOVIES

    suspend fun download(
        raw: String,
        albumPath: String,
        trim: Boolean = false,
        clipStart: String = "",
        clipEnd: String = "",
        instagram: Boolean = false,
        folderUri: String? = null,
        folderLabel: String? = null,
    ) {
        relativePath = if (instagram) InstagramFolderStore.DEFAULT_PATH else AlbumPaths.forExisting(albumPath, null)
        destinationLabel = when {
            instagram && !folderLabel.isNullOrBlank() -> folderLabel
            instagram -> InstagramFolderStore.DEFAULT_PATH
            else -> relativePath
        }
        try {
            downloadInternal(raw, resolveClip(trim, clipStart, clipEnd), instagram, folderUri)
        } catch (cancelled: CancellationException) {
            ui.failure(UserText.INTERRUPTED)
            throw cancelled
        } catch (error: Throwable) {
            if (!coroutineContext.isActive) {
                ui.failure(UserText.INTERRUPTED)
                return
            }
            ui.failure(UserErrors.toNotice(error))
        }
    }

    suspend fun update() {
        try {
            ui.phase(UserText.PREPARING_ENGINE)
            ytDlp.ensureInitialized()
            ui.phase(UserText.UPDATING)
            when (ytDlp.update()) {
                YoutubeDL.UpdateStatus.DONE -> ui.success(UserText.UPDATE_OK, "", null)
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> ui.success(UserText.UPDATE_CURRENT, "", null)
                null -> ui.failure(UserText.UPDATE_FAIL)
            }
        } catch (cancelled: CancellationException) {
            ui.failure(UserText.INTERRUPTED)
            throw cancelled
        } catch (_: Throwable) {
            if (!coroutineContext.isActive) {
                ui.failure(UserText.INTERRUPTED)
                return
            }
            ui.failure(UserText.UPDATE_FAIL)
        }
    }

    private fun resolveClip(trim: Boolean, clipStart: String, clipEnd: String): ClipRange? {
        if (!trim) return null
        return when (val parsed = ClipRangeParser.parse(clipStart, clipEnd)) {
            is ClipParseResult.Accepted -> parsed.range
            is ClipParseResult.Rejected -> throw ClipRejectedException(parsed.field, parsed.error)
        }
    }

    private suspend fun downloadInternal(
        raw: String,
        clip: ClipRange?,
        instagram: Boolean,
        folderUri: String?,
    ) {
        if (instagram) {
            val url = InstagramUrls.videoUrl(raw) ?: throw UserMessageException(UserText.INVALID_INSTAGRAM)
            ui.phase(UserText.ANALYZING)
            gallery.cleanupStalePending()
            saveWithEngine(url, null, clip, folderUri)
            return
        }
        val target = InputTargets.primaryTarget(raw) ?: throw UserMessageException(UserText.INVALID)
        ui.phase(UserText.ANALYZING)
        gallery.cleanupStalePending()
        val urn = SrgUrn.parse(target) ?: if (InputTargets.isSrgHost(target)) {
            srgClient.findUrnOnPage(target)
        } else {
            null
        }
        if (urn != null) {
            when (val choice = MediaComposition.choose(srgClient.fetchComposition(urn))) {
                is PlaybackChoice.Progressive -> {
                    if (clip != null) {
                        saveWithEngine(choice.url, choice.title, clip)
                    } else {
                        saveProgressive(choice.title, choice.url, choice.quality)
                    }
                    return
                }
                is PlaybackChoice.Hls -> {
                    saveWithEngine(choice.url, choice.title, clip)
                    return
                }
                is PlaybackChoice.DrmProtected -> {
                    // The public composition lists only DRM resources. Do not call yt-dlp.
                    throw UserMessageException(UserText.DRM)
                }
                is PlaybackChoice.Unavailable -> {
                    throw UserMessageException(choice.errorMessage() ?: UserText.NO_STREAM)
                }
            }
        }
        if (target.startsWith("http://") || target.startsWith("https://")) {
            saveWithEngine(target, null, clip)
            return
        }
        throw UserMessageException(UserText.INVALID)
    }

    private suspend fun saveProgressive(title: String, url: String, quality: String) {
        val running = coroutineContext
        val saved = gallery.consume(
            displayName = FilenameSanitizer.toMp4FileName(title),
            relativePath = relativePath,
            shouldContinue = { running.isActive },
            onBeforeFinish = { ui.phase(UserText.SAVING) },
        ) { output ->
            downloader.download(url, output, shouldContinue = { running.isActive }) { downloaded, total ->
                ui.bytes(UserText.DOWNLOADING, downloaded, total, quality)
            }
        }
        ui.success(UserText.DONE, savedLine(saved, destinationLabel), 100)
    }

    private suspend fun saveWithEngine(
        url: String,
        knownTitle: String?,
        clip: ClipRange?,
        folderUri: String? = null,
    ) {
        val title = knownTitle ?: run {
            ui.phase(UserText.PREPARING_ENGINE)
            ytDlp.readTitle(url)
        }
        val phase = if (clip != null) UserText.TRIMMING else UserText.DOWNLOADING
        ui.phase(phase)
        val running = coroutineContext
        val file = coroutineScope {
            val finished = AtomicBoolean(false)
            val watch = launch(Dispatchers.IO) {
                try {
                    awaitCancellation()
                } finally {
                    if (!finished.get()) ytDlp.cancel()
                }
            }
            try {
                val downloaded = ytDlp.download(url, clip, shouldContinue = { running.isActive }) { downloaded, total, merging ->
                    if (!running.isActive) {
                        ytDlp.cancel()
                        return@download
                    }
                    if (merging) {
                        ui.phase(if (clip != null) UserText.TRIMMING else UserText.MERGING)
                    } else {
                        ui.bytes(phase, downloaded, total, null)
                    }
                }
                finished.set(true)
                downloaded
            } finally {
                watch.cancel()
            }
        }
        try {
            val displayName = clip?.displayFileName(title) ?: FilenameSanitizer.toMp4FileName(title)
            val saved = if (!folderUri.isNullOrBlank()) {
                treeSaver.importFile(
                    treeUri = android.net.Uri.parse(folderUri),
                    displayName = displayName,
                    file = file,
                    shouldContinue = { running.isActive },
                    onBeforeFinish = { ui.phase(UserText.SAVING) },
                ) { written, total ->
                    ui.bytes(UserText.SAVING, written, total, null)
                }
            } else {
                gallery.importFile(
                    displayName = displayName,
                    relativePath = relativePath,
                    file = file,
                    shouldContinue = { running.isActive },
                    onBeforeFinish = { ui.phase(UserText.SAVING) },
                ) { written, total ->
                    ui.bytes(UserText.SAVING, written, total, null)
                }
            }
            ui.success(UserText.DONE, savedLine(saved, destinationLabel), 100)
        } finally {
            file.parentFile?.deleteRecursively()
        }
    }

}
