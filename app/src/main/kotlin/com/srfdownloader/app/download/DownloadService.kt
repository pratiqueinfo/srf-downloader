package com.srfdownloader.app.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import com.srfdownloader.app.LocaleHelper
import com.srfdownloader.app.MainActivity
import com.srfdownloader.app.R
import com.srfdownloader.app.AppLanguageStore
import com.srfdownloader.core.AlbumPaths
import com.srfdownloader.core.UserText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

class DownloadService : android.app.Service(), DownloadUi {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val running = AtomicBoolean(false)
    private val wakeLock: PowerManager.WakeLock by lazy {
        (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "srfdownloader:download")
            .apply { setReferenceCounted(false) }
    }

    private lateinit var worker: DownloadWorker
    private lateinit var downloader: ProgressiveDownloader
    private lateinit var ytDlp: YtDlpEngine
    private var activeJob: Job? = null
    private var lastUi = 0L
    private var lastPercent: Int? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val base = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
        val srgClient = SrgClient(
            base.newBuilder()
                .callTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .build(),
        )
        downloader = ProgressiveDownloader(
            base.newBuilder()
                .callTimeout(0, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build(),
        )
        ytDlp = YtDlpEngine(applicationContext)
        worker = DownloadWorker(
            srgClient = srgClient,
            downloader = downloader,
            gallery = GallerySaver(applicationContext),
            treeSaver = DocumentTreeSaver(applicationContext),
            ytDlp = ytDlp,
            ui = this,
            savedLine = { fileName, albumPath ->
                val album = when (albumPath) {
                    AlbumPaths.MOVIES -> localized().getString(R.string.album_recents)
                    InstagramFolderStore.DEFAULT_PATH -> InstagramFolderStore.DEFAULT_LABEL
                    else -> if (albumPath.startsWith("Movies/") || albumPath.startsWith("DCIM/") || albumPath.startsWith("Pictures/")) {
                        AlbumPaths.labelFor(albumPath)
                    } else {
                        albumPath
                    }
                }
                localized().getString(R.string.saved_detail, fileName, album)
            },
        )
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase, AppLanguageStore.current(newBase)))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val action = intent?.action
        if (action == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (action == ACTION_CANCEL) {
            val active = activeJob
            if (active == null) {
                stopSelf()
            } else {
                downloader.cancel()
                ytDlp.cancel()
                active.cancel()
            }
            return START_NOT_STICKY
        }
        if (!running.compareAndSet(false, true)) {
            val current = DownloadState.flow.value
            showOngoing(phrase(current.phase), current.detail, current.percent, current.indeterminate)
            return START_NOT_STICKY
        }
        val phase = if (action == ACTION_UPDATE) UserText.UPDATING else UserText.ANALYZING
        DownloadState.begin(phase)
        showOngoing(phrase(phase), "", null, true)
        wakeLock.acquire(WAKE_LOCK_MS)
        val input = intent.getStringExtra(EXTRA_INPUT).orEmpty()
        val albumPath = intent.getStringExtra(EXTRA_ALBUM).orEmpty()
        val trim = intent.getBooleanExtra(EXTRA_TRIM, false)
        val clipStart = intent.getStringExtra(EXTRA_CLIP_START).orEmpty()
        val clipEnd = intent.getStringExtra(EXTRA_CLIP_END).orEmpty()
        val instagram = intent.getBooleanExtra(EXTRA_INSTAGRAM, false)
        val folderUri = intent.getStringExtra(EXTRA_FOLDER_URI)
        val job = scope.launch {
            try {
                when (action) {
                    ACTION_UPDATE -> worker.update()
                    else -> worker.download(
                        input,
                        albumPath,
                        trim,
                        clipStart,
                        clipEnd,
                        instagram,
                        folderUri,
                        intent.getStringExtra(EXTRA_FOLDER_LABEL),
                    )
                }
            } catch (cancelled: CancellationException) {
                if (DownloadState.flow.value.busy) DownloadState.failure(UserText.INTERRUPTED)
            } catch (error: Throwable) {
                DownloadState.failure(UserErrors.toNotice(error))
            } finally {
                try {
                    showFinished(DownloadState.flow.value)
                } finally {
                    if (wakeLock.isHeld) wakeLock.release()
                    running.set(false)
                    stopSelf()
                }
            }
        }
        activeJob = job
        job.invokeOnCompletion { cause ->
            if (activeJob === job) activeJob = null
            if (cause is CancellationException) {
                downloader.cancel()
                ytDlp.cancel()
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?) = null

    override fun onDestroy() {
        scope.cancel()
        if (wakeLock.isHeld) wakeLock.release()
        super.onDestroy()
    }

    override fun phase(text: UserText, indeterminate: Boolean) {
        lastUi = 0L
        DownloadState.phase(text, indeterminate)
        showOngoing(phrase(text), DownloadState.flow.value.detail, null, indeterminate)
    }

    override fun bytes(phase: UserText, downloaded: Long, total: Long, quality: String?) {
        val percent = if (total > 0) ((downloaded * 100) / total).toInt().coerceIn(0, 100) else null
        val now = SystemClock.elapsedRealtime()
        val finished = total > 0 && downloaded >= total
        if (!finished && percent == lastPercent && now - lastUi < 250) return
        lastPercent = percent
        lastUi = now
        val detail = formatDetail(downloaded, total, quality)
        DownloadState.progress(phase, detail, percent, percent == null)
        showOngoing(phrase(phase), detail, percent, percent == null)
    }

    override fun success(phase: UserText, detail: String, percent: Int?) {
        DownloadState.success(phase, detail, percent)
    }

    override fun failure(notice: AppNotice) {
        DownloadState.failure(notice)
    }

    private fun showOngoing(title: String, text: String, percent: Int?, indeterminate: Boolean) {
        val notification = baseBuilder(title, text.ifBlank { title })
            .setOngoing(true)
            .setProgress(100, percent ?: 0, indeterminate || percent == null)
            .build()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }

    private fun showFinished(state: DownloadState.Ui) {
        val phase = phrase(state.phase)
        val text = if (state.detail.isNotBlank()) "$phase\n${state.detail}" else phase
        val notification = baseBuilder(localized().getString(R.string.app_name), phase)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(false)
            .setAutoCancel(true)
            .build()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
    }

    private fun baseBuilder(title: String, text: String): NotificationCompat.Builder {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(title)
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setContentIntent(openApp())
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
    }

    private fun openApp(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        val resources = localized()
        val channel = NotificationChannel(
            CHANNEL_ID,
            resources.getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        channel.description = resources.getString(R.string.channel_description)
        manager.createNotificationChannel(channel)
    }

    private fun formatDetail(downloaded: Long, total: Long, quality: String?): String {
        val resources = localized()
        val size = downloaded / (1024.0 * 1024.0)
        val amount = if (total > 0) {
            val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
            resources.getString(
                R.string.progress_of,
                percent,
                resources.getString(R.string.size_mb, size),
                resources.getString(R.string.size_mb, total / (1024.0 * 1024.0)),
            )
        } else {
            resources.getString(R.string.progress_partial, resources.getString(R.string.size_mb, size))
        }
        val prefix = quality?.takeIf { it.isNotBlank() }?.let { "$it  ·  " }.orEmpty()
        return prefix + amount
    }

    private fun phrase(text: UserText): String = localized().getString(Texts.res(text))

    private fun phrase(notice: AppNotice): String = Texts.resolve(localized(), notice)

    private fun localized(): Context = LocaleHelper.wrap(this, AppLanguageStore.current(this))

    companion object {
        const val ACTION_DOWNLOAD = "com.srfdownloader.app.DOWNLOAD"
        const val ACTION_UPDATE = "com.srfdownloader.app.UPDATE"
        const val ACTION_CANCEL = "com.srfdownloader.app.CANCEL"
        const val EXTRA_INPUT = "input"
        const val EXTRA_ALBUM = "album"
        const val EXTRA_TRIM = "trim"
        const val EXTRA_CLIP_START = "clip_start"
        const val EXTRA_CLIP_END = "clip_end"
        const val EXTRA_INSTAGRAM = "instagram"
        const val EXTRA_FOLDER_URI = "folder_uri"
        const val EXTRA_FOLDER_LABEL = "folder_label"
        private const val CHANNEL_ID = "srf_downloads"
        private const val NOTIFICATION_ID = 1001
        private const val WAKE_LOCK_MS = 6L * 60L * 60L * 1000L

        fun downloadIntent(
            context: Context,
            input: String,
            albumPath: String,
            trim: Boolean = false,
            clipStart: String = "",
            clipEnd: String = "",
            instagram: Boolean = false,
            folderUri: String? = null,
            folderLabel: String? = null,
        ): Intent {
            return Intent(context, DownloadService::class.java).apply {
                action = ACTION_DOWNLOAD
                putExtra(EXTRA_INPUT, input)
                putExtra(EXTRA_ALBUM, albumPath)
                putExtra(EXTRA_TRIM, trim)
                putExtra(EXTRA_CLIP_START, clipStart)
                putExtra(EXTRA_CLIP_END, clipEnd)
                putExtra(EXTRA_INSTAGRAM, instagram)
                putExtra(EXTRA_FOLDER_URI, folderUri)
                putExtra(EXTRA_FOLDER_LABEL, folderLabel)
            }
        }

        fun updateIntent(context: Context): Intent {
            return Intent(context, DownloadService::class.java).apply {
                action = ACTION_UPDATE
            }
        }

        fun cancelIntent(context: Context): Intent {
            return Intent(context, DownloadService::class.java).apply {
                action = ACTION_CANCEL
            }
        }
    }
}
