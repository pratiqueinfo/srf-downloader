package com.srfdownloader.app

import android.Manifest
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.text.method.NumberKeyListener
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.srfdownloader.app.databinding.ActivityMainBinding
import com.srfdownloader.app.databinding.DialogNewAlbumBinding
import com.srfdownloader.app.download.AlbumCatalog
import com.srfdownloader.app.download.AlbumStore
import com.srfdownloader.app.download.DownloadService
import com.srfdownloader.app.download.InstagramFolderStore
import com.srfdownloader.app.download.AppNotice
import com.srfdownloader.app.download.DownloadState
import com.srfdownloader.app.download.Texts
import com.srfdownloader.core.AlbumPaths
import com.srfdownloader.core.AppLanguage
import com.srfdownloader.core.ClipParseResult
import com.srfdownloader.core.ClipRangeParser
import com.srfdownloader.core.AppSection
import com.srfdownloader.core.InputTargets
import com.srfdownloader.core.InstagramUrls
import com.srfdownloader.core.ShareRouting
import com.srfdownloader.core.UserText
import com.srfdownloader.core.VideoAlbum
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val albumStore by lazy { AlbumStore(this) }
    private val albums = mutableListOf<VideoAlbum>()
    private var selectedAlbum: VideoAlbum = AlbumPaths.recents
    private var pendingAction: String? = null
    private var section: AppSection = AppSection.SRG
    private val folderStore by lazy { InstagramFolderStore(this) }

    private val storagePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingAction
        pendingAction = null
        if (granted) {
            ensurePermissionsThen(action)
        } else {
            DownloadState.failure(UserText.STORAGE_DENIED)
        }
    }

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        val action = pendingAction
        pendingAction = null
        dispatch(action)
    }

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@registerForActivityResult
        runCatching { folderStore.save(uri) }
            .onFailure { DownloadState.failure(UserText.GALLERY) }
        renderFolder()
    }

    private val readPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            refreshAlbums(includeDevice = true)
        } else {
            Toast.makeText(this, R.string.albums_denied, Toast.LENGTH_LONG).show()
            refreshAlbums(includeDevice = false)
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase, AppLanguageStore.current(newBase)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingAction = savedInstanceState?.getString(KEY_PENDING)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.WHITE
        window.navigationBarColor = Color.WHITE
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        WindowCompat.getInsetsController(window, binding.root).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        binding.progress.max = 100
        binding.albumInput.keyListener = null
        val timeKeys = TimeKeyListener()
        binding.trimStartInput.keyListener = timeKeys
        binding.trimEndInput.keyListener = timeKeys
        binding.pasteButton.setOnClickListener { paste(binding.urlInput) }
        binding.instagramPasteButton.setOnClickListener { paste(binding.instagramUrlInput) }
        binding.tabSrg.setOnClickListener { showSection(AppSection.SRG) }
        binding.tabInstagram.setOnClickListener { showSection(AppSection.INSTAGRAM) }
        binding.chooseFolderButton.setOnClickListener { folderPicker.launch(null) }
        showSection(AppSection.SRG)
        renderFolder()
        binding.albumInput.setOnItemClickListener { _, _, position, _ -> onAlbumPicked(position) }
        binding.albumInput.setOnClickListener {
            offerDeviceAlbums(fromButton = false)
            binding.albumInput.showDropDown()
        }
        binding.trimSwitch.setOnCheckedChangeListener { _, checked ->
            binding.trimFields.isVisible = checked
            binding.trimHelp.isVisible = checked
            if (!checked) binding.trimError.isVisible = false
        }
        binding.trimStartInput.doAfterTextChanged { binding.trimError.isVisible = false }
        binding.trimEndInput.doAfterTextChanged { binding.trimError.isVisible = false }
        binding.langFr.setOnClickListener { chooseLanguage(AppLanguage.FRENCH) }
        binding.langDe.setOnClickListener { chooseLanguage(AppLanguage.GERMAN) }
        binding.langIt.setOnClickListener { chooseLanguage(AppLanguage.ITALIAN) }
        renderLanguages()
        binding.downloadButton.setOnClickListener { ensurePermissionsThen(DownloadService.ACTION_DOWNLOAD) }
        binding.cancelButton.setOnClickListener {
            startService(DownloadService.cancelIntent(this))
        }
        binding.updateButton.setOnClickListener { ensurePermissionsThen(DownloadService.ACTION_UPDATE) }
        selectedAlbum = albumStore.selectedAlbum()
        refreshAlbums(includeDevice = hasReadPermission())
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                DownloadState.flow.collect { render(it) }
            }
        }
        if (savedInstanceState == null) applySharedText(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_PENDING, pendingAction)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applySharedText(intent)
    }

    private fun ensurePermissionsThen(action: String?) {
        if (action == null) return
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingAction = action
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        val asked = getPreferences(MODE_PRIVATE).getBoolean(KEY_ASKED_NOTIF, false)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED &&
            !asked
        ) {
            getPreferences(MODE_PRIVATE).edit().putBoolean(KEY_ASKED_NOTIF, true).apply()
            pendingAction = action
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        dispatch(action)
    }

    private fun dispatch(action: String?) {
        when (action) {
            DownloadService.ACTION_DOWNLOAD -> startDownload()
            DownloadService.ACTION_UPDATE -> startUpdate()
        }
    }

    private fun startDownload() {
        val instagram = section == AppSection.INSTAGRAM
        val text = if (instagram) {
            binding.instagramUrlInput.text?.toString().orEmpty()
        } else {
            binding.urlInput.text?.toString().orEmpty()
        }
        if (instagram) {
            if (InstagramUrls.videoUrl(text) == null) {
                DownloadState.failure(UserText.INVALID_INSTAGRAM)
                return
            }
        } else if (InputTargets.primaryTarget(text) == null) {
            DownloadState.failure(UserText.INVALID)
            return
        }
        val trim = binding.trimSwitch.isChecked
        val clipStart = binding.trimStartInput.text?.toString().orEmpty()
        val clipEnd = binding.trimEndInput.text?.toString().orEmpty()
        if (trim) {
            val parsed = ClipRangeParser.parse(clipStart, clipEnd)
            if (parsed is ClipParseResult.Rejected) {
                binding.trimError.text = Texts.resolve(this, AppNotice.Clip(parsed.field, parsed.error))
                binding.trimError.isVisible = true
                return
            }
        }
        binding.trimError.isVisible = false
        try {
            ContextCompat.startForegroundService(
                this,
                DownloadService.downloadIntent(
                    this,
                    text,
                    selectedAlbum.relativePath,
                    trim,
                    clipStart,
                    clipEnd,
                    instagram,
                    if (instagram) folderStore.savedUri()?.toString() else null,
                    if (instagram) folderStore.label() else null,
                ),
            )
        } catch (_: Exception) {
            DownloadState.failure(UserText.START_FAILED)
        }
    }

    private fun startUpdate() {
        try {
            ContextCompat.startForegroundService(this, DownloadService.updateIntent(this))
        } catch (_: Exception) {
            DownloadState.failure(UserText.UPDATE_FAIL)
        }
    }

    private fun paste(target: android.widget.EditText) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        val text = clipboard?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(this)
            ?.toString()
            ?.trim()
        if (text.isNullOrEmpty()) {
            Toast.makeText(this, getString(R.string.msg_empty_clipboard), Toast.LENGTH_SHORT).show()
            return
        }
        target.setText(text)
    }

    private fun applySharedText(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type != "text/plain") return
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        if (text.isEmpty()) return
        when (ShareRouting.sectionFor(text)) {
            AppSection.INSTAGRAM -> {
                showSection(AppSection.INSTAGRAM)
                binding.instagramUrlInput.setText(text)
            }
            AppSection.SRG -> {
                showSection(AppSection.SRG)
                binding.urlInput.setText(text)
            }
            null -> {
                if (section == AppSection.INSTAGRAM) binding.instagramUrlInput.setText(text)
                else binding.urlInput.setText(text)
            }
        }
    }

    private fun showSection(next: AppSection) {
        section = next
        binding.srgSection.isVisible = next == AppSection.SRG
        binding.instagramSection.isVisible = next == AppSection.INSTAGRAM
        styleChip(binding.tabSrg, next == AppSection.SRG)
        styleChip(binding.tabInstagram, next == AppSection.INSTAGRAM)
    }

    private fun renderFolder() {
        binding.folderName.text = folderStore.label()
    }

    private fun render(state: DownloadState.Ui) {
        val idle = !state.busy
        binding.status.text = when {
            state.busy || state.error || state.done -> Texts.resolve(this, state.phase)
            else -> getString(R.string.ready_status)
        }
        binding.detail.text = state.detail
        binding.detail.isVisible = state.detail.isNotBlank()
        binding.progress.isVisible = state.busy
        if (state.busy) {
            binding.progress.isIndeterminate = state.indeterminate || state.percent == null
            if (!binding.progress.isIndeterminate) {
                binding.progress.setProgressCompat(state.percent ?: 0, true)
            }
        }
        binding.downloadButton.isVisible = idle
        binding.cancelButton.isVisible = state.busy
        binding.updateButton.isEnabled = idle
        binding.pasteButton.isEnabled = idle
        binding.instagramPasteButton.isEnabled = idle
        binding.urlInput.isEnabled = idle
        binding.instagramUrlInput.isEnabled = idle
        binding.chooseFolderButton.isEnabled = idle
        binding.tabSrg.isEnabled = idle
        binding.tabInstagram.isEnabled = idle
        binding.albumInput.isEnabled = idle
        binding.trimSwitch.isEnabled = idle
        binding.trimFields.isEnabled = idle
        binding.trimStartInput.isEnabled = idle
        binding.trimEndInput.isEnabled = idle
        binding.status.setTextColor(
            when {
                state.error -> getColor(R.color.amber)
                state.done -> getColor(R.color.blue)
                state.busy -> getColor(R.color.ink)
                else -> getColor(R.color.muted)
            },
        )
    }

    private fun refreshAlbums(includeDevice: Boolean) {
        val merged = linkedMapOf<String, VideoAlbum>()
        merged[AlbumPaths.MOVIES] = AlbumPaths.recents
        if (includeDevice && hasReadPermission()) {
            AlbumCatalog.load(this).forEach { merged[it.relativePath] = it }
        }
        albumStore.customAlbums().forEach { merged[it.relativePath] = it }
        if (!merged.containsKey(selectedAlbum.relativePath)) {
            merged[selectedAlbum.relativePath] = selectedAlbum
        }
        albums.clear()
        albums += merged.values
        albums += AlbumPaths.browseAction
        albums += AlbumPaths.createAction
        binding.albumInput.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_list_item_1, albums.map { labelOf(it) }),
        )
        binding.albumInput.setText(labelOf(selectedAlbum), false)
    }

    private fun onAlbumPicked(position: Int) {
        val album = albums.getOrNull(position) ?: return
        if (album.isBrowseAction) {
            binding.albumInput.setText(labelOf(selectedAlbum), false)
            offerDeviceAlbums(fromButton = true)
            return
        }
        if (album.isCreateAction) {
            binding.albumInput.setText(labelOf(selectedAlbum), false)
            showNewAlbumDialog()
            return
        }
        selectedAlbum = album
        albumStore.saveSelection(album)
    }

    private fun showNewAlbumDialog() {
        val dialogBinding = DialogNewAlbumBinding.inflate(layoutInflater)
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.new_album_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.create_album) { _, _ ->
                val raw = dialogBinding.newAlbumInput.text?.toString().orEmpty()
                if (AlbumPaths.sanitizeAlbumName(raw).isEmpty()) {
                    Toast.makeText(this, R.string.invalid_album, Toast.LENGTH_LONG).show()
                    selectedAlbum = AlbumPaths.recents
                    albumStore.saveSelection(selectedAlbum)
                } else {
                    selectedAlbum = albumStore.rememberCustom(raw)
                }
                refreshAlbums(includeDevice = hasReadPermission())
            }
            .show()
    }

    private fun labelOf(album: VideoAlbum): String = when {
        album.isCreateAction -> getString(R.string.new_album_action)
        album.isBrowseAction -> getString(R.string.browse_albums)
        album.relativePath == AlbumPaths.MOVIES -> getString(R.string.album_recents)
        else -> album.label.ifBlank { AlbumPaths.labelFor(album.relativePath) }
    }

    private fun chooseLanguage(tag: String) {
        if (AppLanguageStore.current(this) == tag) return
        AppLanguageStore.save(this, tag)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }

    private fun renderLanguages() {
        val current = AppLanguageStore.current(this)
        styleChip(binding.langFr, current == AppLanguage.FRENCH)
        styleChip(binding.langDe, current == AppLanguage.GERMAN)
        styleChip(binding.langIt, current == AppLanguage.ITALIAN)
    }

    private fun styleChip(view: android.widget.TextView, active: Boolean) {
        view.setBackgroundResource(if (active) R.drawable.bg_chip_active else android.R.color.transparent)
        view.setTextColor(getColor(if (active) R.color.white else R.color.muted))
    }

    private fun offerDeviceAlbums(fromButton: Boolean) {
        if (hasReadPermission()) {
            refreshAlbums(includeDevice = true)
            return
        }
        val asked = getPreferences(MODE_PRIVATE).getBoolean(KEY_ASKED_READ, false)
        if (!fromButton && asked) return
        getPreferences(MODE_PRIVATE).edit().putBoolean(KEY_ASKED_READ, true).apply()
        readPermission.launch(readPermissionName())
    }

    private fun hasReadPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, readPermissionName()) == PackageManager.PERMISSION_GRANTED
    }

    private fun readPermissionName(): String {
        return if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    companion object {
        private const val KEY_PENDING = "pending_action"
        private const val KEY_ASKED_NOTIF = "asked_post_notifications"
        private const val KEY_ASKED_READ = "asked_read_video_albums"
    }
}

private class TimeKeyListener : NumberKeyListener() {
    override fun getAcceptedChars(): CharArray = ACCEPTED

    override fun getInputType(): Int = InputType.TYPE_CLASS_PHONE

    companion object {
        private val ACCEPTED = charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '.', ':')
    }
}
