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
import com.example.data.local.VideoAutoWatcher
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.LibraryViewTab
import com.example.data.model.NotificationType
import com.example.data.model.SortMode
import com.example.data.model.SystemNotificationEvent
import com.example.data.model.VaultFolder
import com.example.data.model.VaultFormatters
import com.example.data.model.VaultPreferences
import com.example.data.model.VideoFormat
import com.example.data.model.VideoItem
import com.example.data.model.VideoRank
import com.example.data.model.VideoTitleFormatter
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
    val libraryViewTab: LibraryViewTab = LibraryViewTab.ALL,
    val newlyDetectedIds: Set<String> = emptySet(),
    val isWatcherActive: Boolean = false,
) {
    val totalSizeBytes: Long get() = allVideos.sumOf { it.sizeBytes }
    val sRankCount: Int get() = allVideos.count { it.rank == VideoRank.S }
    val localCount: Int get() = allVideos.count { !it.isMock }
    val mockCount: Int get() = allVideos.count { it.isMock }
    val hasMockOnly: Boolean get() = allVideos.isNotEmpty() && allVideos.all { it.isMock }
    val resumableCount: Int get() = allVideos.count { it.isResumable }
    val recentCount: Int get() = allVideos.count { it.isRecentlyAdded || it.id in newlyDetectedIds }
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
    private val libraryViewTab = MutableStateFlow(LibraryViewTab.ALL)
    private val newlyDetectedIds = MutableStateFlow<Set<String>>(emptySet())
    private val isWatcherActive = MutableStateFlow(false)
    private var simulatedDropCounter = 0
    private var scanInFlight = false

    private val autoWatcher = VideoAutoWatcher(application) {
        if (uiState.value.preferences.autoWatchEnabled) {
            rescanSavedFolders(silentIfNoNew = true)
        }
    }

    init {
        viewModelScope.launch {
            prefsStore.preferences.collect { prefs ->
                soundEngine.isMuted = prefs.isMuted
                soundEngine.volume = prefs.sfxVolume
                soundEngine.hapticsEnabled = prefs.hapticsEnabled
                if (prefs.autoWatchEnabled) {
                    autoWatcher.syncObservedFolders(prefs.savedFolderUris)
                    isWatcherActive.value = true
                } else {
                    autoWatcher.stop()
                    isWatcherActive.value = false
                }
            }
        }
        viewModelScope.launch {
            val prefs = prefsStore.preferences.first()
            val existing = videoDao.getAll()
            if (existing.isEmpty() && prefs.previewModeEnabled && prefs.savedFolderUris.isEmpty()) {
                seedMockLibrary(notify = true)
            } else if (existing.isNotEmpty()) {
                // Upgrade any previously stored numeric/timestamp titles to clean readable movie names
                val repaired = existing.mapNotNull { entity ->
                    val domain = entity.toDomain()
                    val cleaned = when {
                        domain.isMock && domain.id == "mock_gate_briefing_sd" && domain.title.endsWith("04") -> "Guild Briefing Tape"
                        domain.isMock && domain.title.contains(" #") -> domain.title.replace(Regex("\\s*#\\d+$"), "").trim()
                        VideoTitleFormatter.isNumericOrGeneratedTitle(domain.title) -> VideoTitleFormatter.displayTitle(domain)
                        else -> null
                    }
                    if (cleaned != null && cleaned != entity.title) {
                        entity.copy(title = cleaned)
                    } else null
                }
                if (repaired.isNotEmpty()) {
                    videoDao.upsertAll(repaired)
                }

                val top = existing.map { it.toDomain() }.maxByOrNull { it.rank.weight }
                emitNotification(
                    type = NotificationType.SYSTEM,
                    headline = "Shadow Vault Synchronized",
                    message = "${existing.size} movie(s) ready with clean titles.",
                    rank = top?.rank,
                    sound = SystemSound.NOTIFICATION,
                )
            }
            // Automatically refresh any user-granted SAF folders for newly downloaded videos
            if (prefs.savedFolderUris.isNotEmpty()) {
                rescanSavedFolders(silentIfNoNew = true)
            }
        }
    }

    private data class RuntimeState(
        val scanning: Boolean,
        val popup: SystemNotificationEvent?,
        val activePlayId: String?,
        val viewTab: LibraryViewTab,
        val newIds: Set<String>,
        val watcherActive: Boolean,
    )

    private val runtimeFlow = combine(
        combine(isScanning, activeNotification, playingVideoId) { s, n, p -> Triple(s, n, p) },
        combine(libraryViewTab, newlyDetectedIds, isWatcherActive) { t, ids, w -> Triple(t, ids, w) },
    ) { first, second ->
        RuntimeState(
            scanning = first.first,
            popup = first.second,
            activePlayId = first.third,
            viewTab = second.first,
            newIds = second.second,
            watcherActive = second.third,
        )
    }

    val uiState: StateFlow<VaultUiState> = combine(
        videoDao.observeAll().map { list -> list.map { it.toDomain() } },
        logDao.observeLogs().map { list -> list.map { it.toDomain() } },
        prefsStore.preferences,
        filters,
        runtimeFlow,
    ) { videos, logs, prefs, filter, runtime ->
        val scopedVideos = if (prefs.previewModeEnabled) videos else videos.filterNot { it.isMock }
        val filtered = scopedVideos
            .asSequence()
            .filter { item ->
                when (runtime.viewTab) {
                    LibraryViewTab.RECENT -> item.isRecentlyAdded || item.id in runtime.newIds
                    LibraryViewTab.RESUME -> item.isResumable
                    else -> true
                }
            }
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
                if (runtime.viewTab == LibraryViewTab.RECENT) {
                    seq.sortedByDescending { it.dateAddedMs }
                } else {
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
            isScanning = runtime.scanning,
            activeNotification = runtime.popup,
            playingVideo = runtime.activePlayId?.let { id -> scopedVideos.firstOrNull { it.id == id } },
            libraryViewTab = runtime.viewTab,
            newlyDetectedIds = runtime.newIds,
            isWatcherActive = runtime.watcherActive,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = VaultUiState(),
    )

    override fun onCleared() {
        autoWatcher.stop()
        super.onCleared()
    }

    fun onAppResumed() {
        viewModelScope.launch {
            val prefs = prefsStore.preferences.first()
            if (prefs.autoWatchEnabled && prefs.savedFolderUris.isNotEmpty()) {
                rescanSavedFolders(silentIfNoNew = true)
            }
        }
    }

    fun selectLibraryViewTab(tab: LibraryViewTab) {
        soundEngine.play(SystemSound.SELECT)
        libraryViewTab.value = tab
    }

    fun setAutoWatchEnabled(enabled: Boolean) {
        soundEngine.play(SystemSound.SELECT)
        viewModelScope.launch {
            prefsStore.setAutoWatchEnabled(enabled)
        }
    }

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

    private suspend fun mergeAndUpsert(items: List<VideoItem>): List<VideoItem> {
        val existingById = videoDao.getAll().associateBy { it.id }
        val newlyAdded = mutableListOf<VideoItem>()
        val merged = items.map { item ->
            val prev = existingById[item.id]
            if (prev == null) {
                newlyAdded.add(item)
                item.toEntity()
            } else {
                val keepTitle = if (!VideoTitleFormatter.isNumericOrGeneratedTitle(prev.title)) {
                    prev.title
                } else {
                    item.title
                }
                item.copy(
                    title = keepTitle,
                    lastPositionMs = prev.lastPositionMs,
                    isFavorite = prev.isFavorite,
                ).toEntity()
            }
        }
        videoDao.upsertAll(merged)
        return newlyAdded
    }

    fun importVideoUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            isScanning.value = true
            val scanned = scanner.scanUris(uris, defaultFolder = "Imported")
            if (scanned.isNotEmpty()) {
                val newlyAdded = mergeAndUpsert(scanned)
                if (newlyAdded.isNotEmpty()) {
                    newlyDetectedIds.value = newlyDetectedIds.value + newlyAdded.map { it.id }
                }
                val top = (newlyAdded.ifEmpty { scanned }).maxByOrNull { it.rank.weight }
                emitNotification(
                    type = NotificationType.ACQUIRED,
                    headline = if (scanned.size == 1) scanned.first().title else "${scanned.size} Videos Acquired",
                    message = if (scanned.size == 1) {
                        val v = scanned.first()
                        "${v.format.ext} • ${v.resolutionLabel} • ${VaultFormatters.formatBytes(v.sizeBytes)} added to vault."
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
            prefsStore.addSavedFolderUri(treeUri.toString())
            val scanned = scanner.scanDocumentTree(treeUri)
            if (scanned.isNotEmpty()) {
                val newlyAdded = mergeAndUpsert(scanned)
                if (newlyAdded.isNotEmpty()) {
                    newlyDetectedIds.value = newlyDetectedIds.value + newlyAdded.map { it.id }
                }
                val top = (newlyAdded.ifEmpty { scanned }).maxByOrNull { it.rank.weight }
                emitNotification(
                    type = if (newlyAdded.isNotEmpty()) NotificationType.ACQUIRED else NotificationType.SCAN,
                    headline = if (newlyAdded.isNotEmpty()) {
                        "${newlyAdded.size} New Video(s) Acquired"
                    } else {
                        "Folder Indexed: ${scanned.size} Videos"
                    },
                    message = "Watching folder in real time for MP4/MKV/MOV/AVI/WEBM/FLV. Highest aura: ${top?.rank?.label ?: "E-RANK"}.",
                    rank = top?.rank,
                    sound = if (top?.rank == VideoRank.S) SystemSound.RANK_UP else SystemSound.SCAN_COMPLETE,
                )
            } else {
                emitNotification(
                    type = NotificationType.SCAN,
                    headline = "Folder Mounted (Auto-Watch Active)",
                    message = "No supported videos yet. New MP4, MKV, MOV, AVI, WEBM, or FLV downloads will trigger instant alerts.",
                    rank = null,
                    sound = SystemSound.NOTIFICATION,
                )
            }
            isScanning.value = false
        }
    }

    fun rescanSavedFolders(silentIfNoNew: Boolean = false) {
        if (scanInFlight) return
        viewModelScope.launch {
            val savedUris = prefsStore.preferences.first().savedFolderUris
            if (savedUris.isEmpty()) return@launch
            scanInFlight = true
            isScanning.value = true
            var totalFound = 0
            val newlyAdded = mutableListOf<VideoItem>()

            try {
                savedUris.forEach { uriStr ->
                    val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return@forEach
                    val items = runCatching { scanner.scanDocumentTree(uri) }.getOrDefault(emptyList())
                    if (items.isNotEmpty()) {
                        newlyAdded += mergeAndUpsert(items)
                        totalFound += items.size
                    }
                }
            } finally {
                isScanning.value = false
                scanInFlight = false
            }

            if (newlyAdded.isNotEmpty()) {
                newlyDetectedIds.value = newlyDetectedIds.value + newlyAdded.map { it.id }
                val top = newlyAdded.maxByOrNull { it.rank.weight }
                val first = newlyAdded.first()
                emitNotification(
                    type = NotificationType.ACQUIRED,
                    headline = if (newlyAdded.size == 1) first.title else "${newlyAdded.size} New Video(s) Acquired",
                    message = if (newlyAdded.size == 1) {
                        "Detected in ${first.folderName} • ${first.format.ext} • ${first.resolutionLabel}. Ready to stream."
                    } else {
                        "Auto-detected in ${savedUris.size} watched folder(s). Pinned with NEW badge at top."
                    },
                    rank = top?.rank,
                    sound = if (top?.rank == VideoRank.S) SystemSound.RANK_UP else SystemSound.NOTIFICATION,
                )
            } else if (!silentIfNoNew) {
                emitNotification(
                    type = NotificationType.SCAN,
                    headline = "Sync Complete ($totalFound Videos)",
                    message = "All ${savedUris.size} watched folder(s) are up to date.",
                    rank = VideoRank.B,
                    sound = SystemSound.SCAN_COMPLETE,
                )
            }
        }
    }

    fun handleExternalVideoIntent(uri: Uri) {
        viewModelScope.launch {
            isScanning.value = true
            val scanned = scanner.scanUris(listOf(uri), defaultFolder = "Opened Files")
            val target = scanned.firstOrNull()
            isScanning.value = false
            if (target != null) {
                mergeAndUpsert(listOf(target))
                playingVideoId.value = target.id
                emitNotification(
                    type = NotificationType.OPENED,
                    headline = target.title,
                    message = "Opened external ${target.format.ext} (${target.resolutionLabel}) inside Shadow Vault.",
                    rank = target.rank,
                    sound = SystemSound.PLAY_START,
                )
            }
        }
    }

    fun simulateDownloadDetected() {
        viewModelScope.launch {
            prefsStore.setPreviewModeEnabled(true)
            val drop = MockVaultLibrary.createSimulatedDownload(simulatedDropCounter++)
            videoDao.upsert(drop.toEntity())
            newlyDetectedIds.value = newlyDetectedIds.value + drop.id
            emitNotification(
                type = NotificationType.ACQUIRED,
                headline = drop.title,
                message = "New ${drop.format.ext} (${drop.resolutionLabel} • ${VaultFormatters.formatBytes(drop.sizeBytes)}) captured in ${drop.folderName}.",
                rank = drop.rank,
                sound = if (drop.rank == VideoRank.S) SystemSound.RANK_UP else SystemSound.NOTIFICATION,
            )
        }
    }

    fun openVideo(video: VideoItem) {
        newlyDetectedIds.value = newlyDetectedIds.value - video.id
        playingVideoId.value = video.id
        emitNotification(
            type = NotificationType.OPENED,
            headline = video.title,
            message = "Streaming ${video.resolutionLabel} ${video.format.ext} from ${video.folderName}.",
            rank = video.rank,
            sound = SystemSound.PLAY_START,
        )
    }

    fun playAdjacentVideo(delta: Int, currentPositionMs: Long) {
        val currentId = playingVideoId.value ?: return
        updatePlaybackProgress(currentId, currentPositionMs)
        val playlist = uiState.value.filteredVideos.ifEmpty { uiState.value.allVideos }
        if (playlist.size <= 1) return
        val idx = playlist.indexOfFirst { it.id == currentId }
        val nextIdx = if (idx < 0) 0 else (idx + delta + playlist.size) % playlist.size
        val next = playlist[nextIdx]
        newlyDetectedIds.value = newlyDetectedIds.value - next.id
        playingVideoId.value = next.id
        soundEngine.play(SystemSound.PLAY_START)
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
