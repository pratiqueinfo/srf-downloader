package com.srfdownloader.app.download

import android.content.Context
import com.srfdownloader.core.ClipRange
import com.srfdownloader.core.Messages
import com.srfdownloader.core.YtDlpProgress
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class YtDlpEngine(context: Context) {
    private val appContext = context.applicationContext
    private val lock = Any()
    @Volatile
    private var initialized = false

    fun ensureInitialized() {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            FFmpeg.getInstance().init(appContext)
            YoutubeDL.getInstance().init(appContext)
            initialized = true
        }
    }

    fun update(): YoutubeDL.UpdateStatus? {
        synchronized(lock) {
            ensureInitialized()
            return YoutubeDL.getInstance().updateYoutubeDL(
                appContext,
                YoutubeDL.UpdateChannel.STABLE,
            )
        }
    }

    fun readTitle(url: String): String {
        synchronized(lock) {
            ensureInitialized()
            val request = YoutubeDLRequest(url)
            request.addOption("--no-playlist")
            request.addOption("--no-warnings")
            val info = YoutubeDL.getInstance().getInfo(request)
            return info.title?.takeIf { it.isNotBlank() }
                ?: info.fulltitle?.takeIf { it.isNotBlank() }
                ?: "video"
        }
    }

    fun download(
        url: String,
        clip: ClipRange? = null,
        shouldContinue: () -> Boolean = { true },
        onProgress: (downloaded: Long, total: Long, merging: Boolean) -> Unit,
    ): File {
        synchronized(lock) {
            ensureInitialized()
            val directory = File(appContext.cacheDir, "ytdlp-out")
            directory.deleteRecursively()
            directory.mkdirs()
            try {
                val request = YoutubeDLRequest(url)
                request.addOption("--no-playlist")
                request.addOption("--no-mtime")
                request.addOption("--restrict-filenames")
                request.addOption("--newline")
                request.addOption("-f", "bv*[ext=mp4]+ba[ext=m4a]/b[ext=mp4]/bv*+ba/b")
                request.addOption("--merge-output-format", "mp4")
                request.addOption("--remux-video", "mp4")
                clip?.ytDlpOptions()?.forEach { (option, argument) ->
                    if (argument == null) request.addOption(option) else request.addOption(option, argument)
                }
                request.addOption("-o", File(directory, "video.%(ext)s").absolutePath)
                YoutubeDL.getInstance().execute(request, PROCESS_ID, false) { _, _, line ->
                    if (!shouldContinue()) {
                        cancel()
                        return@execute
                    }
                    val reencoding = clip != null && YtDlpProgress.isReencoding(line)
                    if (YtDlpProgress.isMerging(line) || reencoding) {
                        onProgress(0L, -1L, true)
                    } else {
                        val snapshot = YtDlpProgress.parse(line)
                        val downloaded = snapshot?.downloadedBytes
                        val total = snapshot?.totalBytes
                        if (downloaded != null && total != null) {
                            onProgress(downloaded, total, false)
                        }
                    }
                }
                if (!shouldContinue()) throw CancellationException()
                return directory.walkTopDown()
                    .filter { it.isFile && it.extension.equals("mp4", true) && it.length() > 0L }
                    .maxByOrNull { it.length() }
                    ?: throw IOException(Messages.NO_MP4)
            } catch (error: Throwable) {
                directory.deleteRecursively()
                throw error
            }
        }
    }

    fun cancel() {
        runCatching { YoutubeDL.getInstance().destroyProcessById(PROCESS_ID) }
    }

    companion object {
        const val PROCESS_ID = "srf-download"
    }
}
