package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SystemSound
import com.example.audio.SystemSoundEngine
import com.example.data.local.LocalVideoScanner
import com.example.data.local.MockVaultLibrary
import com.example.data.local.SystemLogEntity
import com.example.data.local.VaultDatabase
import com.example.data.local.VaultPreferencesStore
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.NotificationType
import com.example.data.model.SortMode
import com.example.data.model.SystemNotificationEvent
import com.example.data.model.VaultFolder
import com.example.data.model.VaultFormatters
import com.example.data.model.VaultPreferences
import com.example.data.model.VideoFormat
import com.example.data.model.VideoItem
import com.example.data.model.VideoRank
import com.example.data.model.ViewMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VaultUiState(
    val allVideos: List<VideoItem> = emptyList(),
    val filteredVideos: List<VideoItem> = emptyList(),
    val folders: List<VaultFolder> = emptyList(),
    val systemLogs: List<SystemNotificationEvent> = emptyList(),
    val preferences: VaultPreferences = VaultPreferences(),
    val searchQuery: String = "",
    val selectedFolder: String? = null,
    val selectedRank: VideoRank? = null,
    val selectedFormat: VideoFormat? = null,
    val favoritesOnly: Boolean = false,
    val isScanning: Boolean = false,
    val activeNotification: SystemNotificationEvent? = null,
    val playingVideo: VideoItem? = null,
) {
    val totalSizeBytes: Long get() = allVideos.sumOf { it.sizeBytes }
    val sRankCount: Int get() = allVideos.count { it.rank == VideoRank.S }
    val localCount: Int get() = allVideos.count { !it.isMock }
    val mockCount: Int get() = allVideos.count { it.isMock }
    val hasMockOnly: Boolean get() = allVideos.isNotEmpty() && allVideos.all { it.isMock }
}

private data class FilterState(
    val searchQuery: String = "",
    val selectedFolder: String? = null,
    val selectedRank: VideoRank? = null,
    val selectedFormat: VideoFormat? = null,
    val favoritesOnly: Boolean = false,
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val db = VaultDatabase.getInstance(application)
    private val videoDao = db.videoDao()
    private val logDao = db.systemLogDao()
    private val prefsStore = VaultPreferencesStore(application)
    private val scanner = LocalVideoScanner(application)
    val soundEngine = SystemSoundEngine(application)

    private val filters = MutableStateFlow(FilterState())
    private val isScanning = MutableStateFlow(false)
    private val activeNotification = MutableStateFlow<SystemNotificationEvent?>(null)
    private val playingVideoId = MutableStateFlow<String?>(null)
    private var simulatedDropCounter = 0

    init {
        viewModelScope.launch {
            prefsStore.preferences.collect { prefs ->
                soundEngine.isMuted = prefs.isMuted
                soundEngine.volume = prefs.sfxVolume
                soundEngine.hapticsEnabled = prefs.hapticsEnabled
            }
        }
        viewModelScope.launch {
            val prefs = prefsStore.preferences.first()
            val existing = videoDao.getAll()
            if (existing.isEmpty() && prefs.previewModeEnabled) {
                seedMockLibrary(notify = true)
            } else if (existing.isNotEmpty()) {
                val top = existing.map { it.toDomain() }.maxByOrNull { it.rank.weight }
                emitNotification(
                    type = NotificationType.SYSTEM,
                    headline = "Shadow Vault Synchronized",
                    message = "${existing.size} video artifact(s) indexed. Ready for playback.",
                    rank = top?.rank,
                    sound = SystemSound.NOTIFICATION,
                )
            }
        }
    }

    val uiState: StateFlow<VaultUiState> = combine(
        videoDao.observeAll().map { list -> list.map { it.toDomain() } },
        logDao.observeLogs().map { list -> list.map { it.toDomain() } },
        prefsStore.preferences,
        filters,
        combine(isScanning, activeNotification, playingVideoId) { s, n, p -> Triple(s, n, p) },
    ) { videos, logs, prefs, filter, runtime ->
        val (scanning, popup, activePlayId) = runtime
        val scopedVideos = if (prefs.previewModeEnabled) videos else videos.filterNot { it.isMock }
        val filtered = scopedVideos
            .asSequence()
            .filter { item ->
                filter.selectedFolder == null || item.folderName.equals(filter.selectedFolder, ignoreCase = true)
            }
            .filter { item -> filter.selectedRank == null || item.rank == filter.selectedRank }
            .filter { item -> filter.selectedFormat == null || item.format == filter.selectedFormat }
            .filter { item -> !filter.favoritesOnly || item.isFavorite }
            .filter { item ->
                if (filter.searchQuery.isBlank()) true
                else {
                    val q = filter.searchQuery.trim()
                    item.title.contains(q, ignoreCase = true) ||
                        item.fileName.contains(q, ignoreCase = true) ||
                        item.folderName.contains(q, ignoreCase = true) ||
                        item.format.ext.contains(q, ignoreCase = true) ||
                        item.rank.label.contains(q, ignoreCase = true)
                }
            }
            .let { seq ->
                when (prefs.sortMode) {
                    SortMode.DATE_DESC -> seq.sortedByDescending { it.dateAddedMs }
                    SortMode.RANK_DESC -> seq.sortedWith(
                        compareByDescending<VideoItem> { it.rank.weight }.thenByDescending { it.sizeBytes },
                    )
                    SortMode.SIZE_DESC -> seq.sortedByDescending { it.sizeBytes }
                    SortMode.DURATION_DESC -> seq.sortedByDescending { it.durationMs }
                    SortMode.NAME_ASC -> seq.sortedBy { it.title.lowercase() }
                }
            }
            .toList()

        val folders = scopedVideos
            .groupBy { it.folderName }
            .map { (name, items) ->
                val lead = items.maxByOrNull { it.rank.weight } ?: items.first()
                VaultFolder(
                    name = name,
                    count = items.size,
                    totalSizeBytes = items.sumOf { it.sizeBytes },
                    highestRank = lead.rank,
                    coverThumbnailPath = items.firstNotNullOfOrNull { it.thumbnailPath },
                    coverDrawableRes = items.firstNotNullOfOrNull { it.mockDrawableRes },
                    hasMockItems = items.any { it.isMock },
                )
            }
            .sortedByDescending { it.highestRank.weight }

        VaultUiState(
            allVideos = scopedVideos,
            filteredVideos = filtered,
            folders = folders,
            systemLogs = logs,
            preferences = prefs,
            searchQuery = filter.searchQuery,
            selectedFolder = filter.selectedFolder,
            selectedRank = filter.selectedRank,
            selectedFormat = filter.selectedFormat,
            favoritesOnly = filter.favoritesOnly,
            isScanning = scanning,
            activeNotification = popup,
            playingVideo = activePlayId?.let { id -> scopedVideos.firstOrNull { it.id == id } },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = VaultUiState(),
    )

    fun updateSearch(query: String) {
        filters.value = filters.value.copy(searchQuery = query)
    }

    fun selectFolder(folderName: String?) {
        soundEngine.play(SystemSound.SELECT)
        filters.value = filters.value.copy(selectedFolder = folderName)
    }

    fun selectRank(rank: VideoRank?) {
        soundEngine.play(SystemSound.SELECT)
        filters.value = filters.value.copy(
            selectedRank = if (filters.value.selectedRank == rank) null else rank,
        )
    }

    fun selectFormat(format: VideoFormat?) {
        soundEngine.play(SystemSound.SELECT)
        filters.value = filters.value.copy(
            selectedFormat = if (filters.value.selectedFormat == format) null else format,
        )
    }

    fun toggleFavoritesOnly() {
        soundEngine.play(SystemSound.SELECT)
        filters.value = filters.value.copy(favoritesOnly = !filters.value.favoritesOnly)
    }

    fun clearFilters() {
        soundEngine.play(SystemSound.SELECT)
        filters.value = FilterState()
    }

    fun setSortMode(mode: SortMode) {
        soundEngine.play(SystemSound.SELECT)
        viewModelScope.launch { prefsStore.setSortMode(mode) }
    }

    fun toggleViewMode() {
        soundEngine.play(SystemSound.SELECT)
        viewModelScope.launch {
            val next = if (uiState.value.preferences.viewMode == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
            prefsStore.setViewMode(next)
        }
    }

    fun setMuted(muted: Boolean) {
        soundEngine.isMuted = muted
        if (muted) soundEngine.stopHoldDrone()
        viewModelScope.launch {
            prefsStore.setMuted(muted)
            if (!muted) {
                soundEngine.play(SystemSound.SELECT, bypassCooldown = true)
            }
        }
    }

    fun setSfxVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundEngine.volume = clamped
        viewModelScope.launch {
            prefsStore.setSfxVolume(clamped)
            if (clamped > 0.02f && uiState.value.preferences.isMuted) {
                soundEngine.isMuted = false
                prefsStore.setMuted(false)
            }
        }
    }

    fun importCustomSfx(uri: Uri) {
        viewModelScope.launch {
            val savedName = soundEngine.importCustomAudio(uri)
            if (savedName != null) {
                prefsStore.setCustomSfxName(savedName)
                emitNotification(
                    type = NotificationType.SYSTEM,
                    headline = "Custom System SFX Loaded",
                    message = "Replaced System-open sound with $savedName.",
                    rank = VideoRank.S,
                    sound = SystemSound.SCREEN_OPEN,
                )
            } else {
                emitNotification(
                    type = NotificationType.SYSTEM,
                    headline = "Audio Import Failed",
                    message = "Could not read selected file. Use a valid WAV or MP3.",
                    rank = null,
                    sound = SystemSound.DELETE,
                )
            }
        }
    }

    fun clearCustomSfx() {
        viewModelScope.launch {
            soundEngine.clearCustomAudio()
            prefsStore.setCustomSfxName(null)
            emitNotification(
                type = NotificationType.SYSTEM,
                headline = "Synthesized SFX Restored",
                message = "Reverted to built-in 3-layer sharp System-window click.",
                rank = VideoRank.B,
                sound = SystemSound.SCREEN_OPEN,
            )
        }
    }

    fun testSystemClick() {
        soundEngine.play(SystemSound.SCREEN_OPEN, bypassCooldown = false)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        soundEngine.hapticsEnabled = enabled
        viewModelScope.launch { prefsStore.setHapticsEnabled(enabled) }
        if (enabled) soundEngine.play(SystemSound.SELECT)
    }

    fun setScanlinesEnabled(enabled: Boolean) {
        soundEngine.play(SystemSound.SELECT)
        viewModelScope.launch { prefsStore.setScanlinesEnabled(enabled) }
    }

    fun setLightningFxEnabled(enabled: Boolean) {
        soundEngine.play(SystemSound.SELECT)
        viewModelScope.launch { prefsStore.setLightningFxEnabled(enabled) }
    }

    fun setPreviewModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setPreviewModeEnabled(enabled)
            if (enabled) {
                val hasMocks = videoDao.getAll().any { it.isMock }
                if (!hasMocks) seedMockLibrary(notify = false)
                emitNotification(
                    type = NotificationType.SYSTEM,
                    headline = "Simulation Library Online",
                    message = "Preview videos active for demo & emulator browsing.",
                    rank = VideoRank.S,
                    sound = SystemSound.RANK_UP,
                )
            } else {
                filters.value = filters.value.copy(selectedFolder = null)
                emitNotification(
                    type = NotificationType.SYSTEM,
                    headline = "Local-Only Mode Engaged",
                    message = "Preview items hidden. Displaying imported local videos only.",
                    rank = VideoRank.B,
                    sound = SystemSound.SELECT,
                )
            }
        }
    }

    fun importVideoUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isScanning.value = true
            val scanned = scanner.scanUris(uris, defaultFolder = "Imported")
            if (scanned.isNotEmpty()) {
                videoDao.upsertAll(scanned.map { it.toEntity() })
                val top = scanned.maxByOrNull { it.rank.weight }
                emitNotification(
                    type = NotificationType.DETECTED,
                    headline = if (scanned.size == 1) scanned.first().title else "${scanned.size} Videos Imported",
                    message = if (scanned.size == 1) {
                        val v = scanned.first()
                        "${v.format.ext} • ${v.resolutionLabel} • ${VaultFormatters.formatBytes(v.sizeBytes)} indexed."
                    } else {
                        "Added ${scanned.size} local video file(s) via zero-permission picker."
                    },
                    rank = top?.rank,
                    sound = if (top?.rank == VideoRank.S) SystemSound.RANK_UP else SystemSound.SCAN_COMPLETE,
                )
            }
            isScanning.value = false
        }
    }

    fun scanFolderTree(treeUri: Uri) {
        viewModelScope.launch {
            isScanning.value = true
            val scanned = scanner.scanDocumentTree(treeUri)
            if (scanned.isNotEmpty()) {
                videoDao.upsertAll(scanned.map { it.toEntity() })
                val top = scanned.maxByOrNull { it.rank.weight }
                emitNotification(
                    type = NotificationType.SCAN,
                    headline = "Folder Indexed: ${scanned.size} Videos",
                    message = "MP4/MKV/MOV/AVI scan complete. Highest aura: ${top?.rank?.label ?: "E-RANK"}.",
                    rank = top?.rank,
                    sound = if (top?.rank == VideoRank.S) SystemSound.RANK_UP else SystemSound.SCAN_COMPLETE,
                )
            } else {
                emitNotification(
                    type = NotificationType.SCAN,
                    headline = "No Supported Videos Found",
                    message = "Selected folder contained no MP4, MKV, MOV, or AVI files.",
                    rank = null,
                    sound = SystemSound.NOTIFICATION,
                )
            }
            isScanning.value = false
        }
    }

    fun simulateDownloadDetected() {
        viewModelScope.launch {
            prefsStore.setPreviewModeEnabled(true)
            val drop = MockVaultLibrary.createSimulatedDownload(simulatedDropCounter++)
            videoDao.upsert(drop.toEntity())
            emitNotification(
                type = NotificationType.DOWNLOADED,
                headline = drop.title,
                message = "New ${drop.format.ext} (${drop.resolutionLabel} • ${VaultFormatters.formatBytes(drop.sizeBytes)}) captured in ${drop.folderName}.",
                rank = drop.rank,
                sound = if (drop.rank == VideoRank.S) SystemSound.RANK_UP else SystemSound.NOTIFICATION,
            )
        }
    }

    fun openVideo(video: VideoItem) {
        playingVideoId.value = video.id
        emitNotification(
            type = NotificationType.OPENED,
            headline = video.title,
            message = "Streaming ${video.resolutionLabel} ${video.format.ext} from ${video.folderName}.",
            rank = video.rank,
            sound = SystemSound.PLAY_START,
        )
    }

    fun closePlayer() {
        soundEngine.play(SystemSound.SELECT)
        playingVideoId.value = null
    }

    fun updatePlaybackProgress(videoId: String, positionMs: Long) {
        viewModelScope.launch {
            videoDao.updateProgress(videoId, positionMs.coerceAtLeast(0L))
        }
    }

    fun toggleFavorite(video: VideoItem) {
        soundEngine.play(SystemSound.SELECT)
        viewModelScope.launch {
            videoDao.setFavorite(video.id, !video.isFavorite)
        }
    }

    fun renameVideo(video: VideoItem, newTitleInput: String) {
        val cleaned = newTitleInput.trim().substringBeforeLast('.').ifBlank { return }
        val newFileName = "${cleaned.replace(Regex("[/\\\\:*?\"<>|]"), "_")}.${video.format.ext.lowercase()}"
        viewModelScope.launch {
            if (!video.isMock) {
                val updatedUri = scanner.renameDocumentIfPossible(video.uriString, newFileName)
                if (updatedUri != video.uriString) {
                    videoDao.upsert(
                        video.copy(
                            title = cleaned,
                            fileName = newFileName,
                            uriString = updatedUri,
                        ).toEntity(),
                    )
                } else {
                    videoDao.rename(video.id, cleaned, newFileName)
                }
            } else {
                videoDao.rename(video.id, cleaned, newFileName)
            }
            emitNotification(
                type = NotificationType.RENAMED,
                headline = cleaned,
                message = "Artifact renamed to $newFileName.",
                rank = video.rank,
                sound = SystemSound.NOTIFICATION,
            )
        }
    }

    fun moveVideoToFolder(video: VideoItem, targetFolder: String) {
        val cleaned = targetFolder.trim().ifBlank { return }
        viewModelScope.launch {
            videoDao.moveToFolder(video.id, cleaned)
            emitNotification(
                type = NotificationType.SYSTEM,
                headline = "Transferred to $cleaned",
                message = "\"${video.title}\" reassigned to sector [$cleaned].",
                rank = video.rank,
                sound = SystemSound.SELECT,
            )
        }
    }

    fun deleteVideo(video: VideoItem) {
        viewModelScope.launch {
            if (!video.isMock) {
                scanner.deleteDocumentIfPossible(video.uriString)
            }
            videoDao.deleteById(video.id)
            if (playingVideoId.value == video.id) {
                playingVideoId.value = null
            }
            emitNotification(
                type = NotificationType.DELETED,
                headline = video.title,
                message = "${video.format.ext} (${VaultFormatters.formatBytes(video.sizeBytes)}) removed from vault.",
                rank = video.rank,
                sound = SystemSound.DELETE,
            )
        }
    }

    fun restorePreviewLibrary() {
        viewModelScope.launch {
            prefsStore.setPreviewModeEnabled(true)
            seedMockLibrary(notify = true)
        }
    }

    fun clearLogs() {
        soundEngine.play(SystemSound.DELETE)
        viewModelScope.launch { logDao.clearAll() }
    }

    fun triggerTestAlert() {
        emitNotification(
            type = NotificationType.DETECTED,
            headline = "Shadow Monarch Quest Initialized",
            message = "Electric violet-indigo plasma frame, sub-bass swell, hold drone, and dismiss zap active.",
            rank = VideoRank.S,
            sound = SystemSound.NOTIFICATION,
        )
    }

    fun dismissNotification() {
        soundEngine.stopHoldDrone()
        activeNotification.value = null
    }

    private suspend fun seedMockLibrary(notify: Boolean) {
        val mocks = MockVaultLibrary.initialItems()
        videoDao.upsertAll(mocks.map { it.toEntity() })
        if (notify) {
            emitNotification(
                type = NotificationType.DETECTED,
                headline = "Preview Vault Initialized",
                message = "Loaded ${mocks.size} simulation videos (E-Rank to S-Rank). Import local videos anytime.",
                rank = VideoRank.S,
                sound = SystemSound.RANK_UP,
            )
        }
    }

    private fun emitNotification(
        type: NotificationType,
        headline: String,
        message: String,
        rank: VideoRank?,
        sound: SystemSound,
    ) {
        val event = SystemNotificationEvent(
            type = type,
            headline = headline,
            message = message,
            rank = rank,
        )
        activeNotification.value = event
        soundEngine.play(sound)
        viewModelScope.launch {
            logDao.insert(
                SystemLogEntity(
                    type = type.name,
                    headline = headline,
                    message = message,
                    rankCode = rank?.code,
                    timestampMs = event.timestampMs,
                ),
            )
        }
    }
}
