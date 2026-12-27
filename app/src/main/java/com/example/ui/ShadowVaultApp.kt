package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.LocalSystemSound
import com.example.audio.SystemSound
import com.example.data.model.LibraryViewTab
import com.example.data.model.VideoItem
import com.example.ui.components.DeleteConfirmDialog
import com.example.ui.components.MoveFolderDialog
import com.example.ui.components.ObsidianBackdrop
import com.example.ui.components.RenameVideoDialog
import com.example.ui.components.SystemNotificationPopup
import com.example.ui.components.VideoActionSheetDialog
import com.example.ui.components.VideoInfoDialog
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SystemLogsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.MidnightVault
import com.example.ui.theme.ObsidianVoid

enum class VaultTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    LIBRARY("library", "Library", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary),
    FOLDERS("folders", "Folders", Icons.Filled.Folder, Icons.Outlined.Folder),
    SYSTEM("system", "System", Icons.Filled.Bolt, Icons.Outlined.Bolt),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings),
}

@Composable
fun ShadowVaultApp(
    viewModel: VaultViewModel,
    isInPipMode: Boolean = false,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by remember { mutableStateOf(VaultTab.LIBRARY) }

    var actionVideo by remember { mutableStateOf<VideoItem?>(null) }
    var renameVideo by remember { mutableStateOf<VideoItem?>(null) }
    var moveVideo by remember { mutableStateOf<VideoItem?>(null) }
    var deleteVideo by remember { mutableStateOf<VideoItem?>(null) }
    var infoVideo by remember { mutableStateOf<VideoItem?>(null) }

    // Zero-permission Android Photo Picker (multiple videos)
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 50),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importVideoUris(uris)
        }
    }

    // Play-Policy compliant Storage Access Framework folder scanner
    val folderScannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.scanFolderTree(treeUri)
        }
    }

    // Custom System SFX file loader (system_open.wav / system_open.mp3)
    val customAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importCustomSfx(uri)
        }
    }

    // Play-Policy compliant SAF file browser (finds .mkv, .avi, .mov, .mp4 even when Photo Picker hides them)
    val anyFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importVideoUris(uris)
        }
    }

    // Back from secondary tabs returns to Library first
    if (uiState.playingVideo == null && activeTab != VaultTab.LIBRARY) {
        BackHandler {
            viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
            activeTab = VaultTab.LIBRARY
        }
    }

    val launchImport = {
        viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
        videoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
        )
    }

    val launchFolderScan = {
        viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
        folderScannerLauncher.launch(null)
    }

    CompositionLocalProvider(LocalSystemSound provides viewModel.soundEngine) {
    Box(modifier = Modifier.fillMaxSize()) {
        val currentPlaying = uiState.playingVideo
        if (currentPlaying != null) {
            val playlistSize = uiState.filteredVideos.ifEmpty { uiState.allVideos }.size
            VideoPlayerScreen(
                video = currentPlaying,
                scanlinesEnabled = uiState.preferences.scanlinesEnabled,
                isInPipMode = isInPipMode,
                canNavigatePlaylist = playlistSize > 1,
                onBack = { pos ->
                    viewModel.updatePlaybackProgress(currentPlaying.id, pos)
                    viewModel.closePlayer()
                },
                onPreviousVideo = { pos -> viewModel.playAdjacentVideo(-1, pos) },
                onNextVideo = { pos -> viewModel.playAdjacentVideo(1, pos) },
                onShowInfo = {
                    viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
                    infoVideo = currentPlaying
                },
            )
        } else {
            ObsidianBackdrop(scanlinesEnabled = uiState.preferences.scanlinesEnabled) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isExpanded = maxWidth >= 600.dp

                    val contentBody: @Composable (Modifier) -> Unit = { bodyModifier ->
                        when (activeTab) {
                            VaultTab.LIBRARY -> LibraryScreen(
                                uiState = uiState,
                                isExpanded = isExpanded,
                                onSearchChange = viewModel::updateSearch,
                                onSelectRank = viewModel::selectRank,
                                onSelectFormat = viewModel::selectFormat,
                                onToggleFavorites = viewModel::toggleFavoritesOnly,
                                onClearFolder = { viewModel.selectFolder(null) },
                                onClearAllFilters = viewModel::clearFilters,
                                onSelectSort = viewModel::setSortMode,
                                onToggleViewMode = viewModel::toggleViewMode,
                                onImportVideos = launchImport,
                                onScanFolder = launchFolderScan,
                                onBrowseAnyFiles = {
                                    viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
                                    anyFileLauncher.launch(
                                        arrayOf("video/*", "application/x-matroska", "video/webm", "video/x-flv"),
                                    )
                                },
                                onRescanFolders = { viewModel.rescanSavedFolders(silentIfNoNew = false) },
                                onHidePreviewClips = { viewModel.setPreviewModeEnabled(false) },
                                onSimulateDrop = viewModel::simulateDownloadDetected,
                                onEnablePreviewMode = { viewModel.setPreviewModeEnabled(true) },
                                onOpenVideo = viewModel::openVideo,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenMenu = {
                                    viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
                                    actionVideo = it
                                },
                                onSelectLibraryTab = viewModel::selectLibraryViewTab,
                                onSelectFolderFromTab = { folder ->
                                    viewModel.selectFolder(folder)
                                    viewModel.selectLibraryViewTab(LibraryViewTab.ALL)
                                },
                                modifier = bodyModifier,
                            )

                            VaultTab.FOLDERS -> FoldersScreen(
                                folders = uiState.folders,
                                lightningFxEnabled = uiState.preferences.lightningFxEnabled,
                                isExpanded = isExpanded,
                                onSelectFolder = { folder ->
                                    viewModel.selectFolder(folder)
                                    activeTab = VaultTab.LIBRARY
                                },
                                onScanFolder = launchFolderScan,
                                modifier = bodyModifier,
                            )

                            VaultTab.SYSTEM -> SystemLogsScreen(
                                videos = uiState.allVideos,
                                logs = uiState.systemLogs,
                                lightningFxEnabled = uiState.preferences.lightningFxEnabled,
                                onTriggerTestAlert = viewModel::triggerTestAlert,
                                onSimulateDownload = viewModel::simulateDownloadDetected,
                                onClearLogs = viewModel::clearLogs,
                                modifier = bodyModifier,
                            )

                            VaultTab.SETTINGS -> SettingsScreen(
                                prefs = uiState.preferences,
                                localCount = uiState.localCount,
                                mockCount = uiState.mockCount,
                                onSetMuted = viewModel::setMuted,
                                onSetSfxVolume = viewModel::setSfxVolume,
                                onImportCustomSfx = {
                                    viewModel.soundEngine.play(SystemSound.SELECT)
                                    customAudioLauncher.launch(arrayOf("audio/wav", "audio/x-wav", "audio/mpeg", "audio/*"))
                                },
                                onClearCustomSfx = viewModel::clearCustomSfx,
                                onSetHaptics = viewModel::setHapticsEnabled,
                                onSetScanlines = viewModel::setScanlinesEnabled,
                                onSetLightningFx = viewModel::setLightningFxEnabled,
                                onSetPreviewMode = viewModel::setPreviewModeEnabled,
                                onSetAutoWatch = viewModel::setAutoWatchEnabled,
                                onRestorePreview = viewModel::restorePreviewLibrary,
                                onTestSystemClick = viewModel::testSystemClick,
                                onTestAlert = viewModel::triggerTestAlert,
                                modifier = bodyModifier,
                            )
                        }
                    }

                    if (isExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            NavigationRail(
                                containerColor = MidnightVault.copy(alpha = 0.94f),
                                contentColor = ElectricCyan,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .border(0.75.dp, HairlineGlow.copy(alpha = 0.6f)),
                            ) {
                                Spacer(modifier = Modifier.size(16.dp))
                                VaultTab.entries.forEach { tab ->
                                    val selected = tab == activeTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
                                            activeTab = tab
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = {
                                            Text(tab.label, style = MaterialTheme.typography.labelSmall)
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = ElectricCyan,
                                            selectedTextColor = ElectricCyan,
                                            indicatorColor = CyanContainer,
                                            unselectedIconColor = HoloSilver,
                                            unselectedTextColor = HoloSilver,
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.route}"),
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                contentBody(Modifier.fillMaxSize())
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.statusBars,
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MidnightVault.copy(alpha = 0.96f),
                                    contentColor = ElectricCyan,
                                    windowInsets = WindowInsets.navigationBars,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(ObsidianVoid)
                                        .border(0.5.dp, HairlineGlow.copy(alpha = 0.55f)),
                                ) {
                                    VaultTab.entries.forEach { tab ->
                                        val selected = tab == activeTab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
                                                activeTab = tab
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label,
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = ElectricCyan,
                                                selectedTextColor = ElectricCyan,
                                                indicatorColor = CyanContainer,
                                                unselectedIconColor = HoloSilver,
                                                unselectedTextColor = HoloSilver,
                                            ),
                                            modifier = Modifier.testTag("nav_${tab.route}"),
                                        )
                                    }
                                }
                            },
                        ) { innerPadding ->
                            contentBody(
                                Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            )
                        }
                    }
                }
            }
        }

        // Full-screen stormy holographic [SYSTEM NOTIFICATION] modal overlay (hidden inside PiP window)
        if (!isInPipMode) {
            SystemNotificationPopup(
                event = uiState.activeNotification,
                lightningFxEnabled = uiState.preferences.lightningFxEnabled,
                scanlinesEnabled = uiState.preferences.scanlinesEnabled,
                onDismiss = viewModel::dismissNotification,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }

    // Holographic Action / Edit / Move / Delete / Telemetry Modals
    actionVideo?.let { video ->
        VideoActionSheetDialog(
            video = video,
            lightningFxEnabled = uiState.preferences.lightningFxEnabled,
            onDismiss = {
                viewModel.soundEngine.play(SystemSound.SELECT)
                actionVideo = null
            },
            onPlay = {
                actionVideo = null
                viewModel.openVideo(video)
            },
            onRename = {
                viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
                actionVideo = null
                renameVideo = video
            },
            onMove = {
                viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
                actionVideo = null
                moveVideo = video
            },
            onInfo = {
                viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
                actionVideo = null
                infoVideo = video
            },
            onDelete = {
                viewModel.soundEngine.play(SystemSound.SCREEN_OPEN)
                actionVideo = null
                deleteVideo = video
            },
        )
    }

    renameVideo?.let { video ->
        RenameVideoDialog(
            video = video,
            lightningFxEnabled = uiState.preferences.lightningFxEnabled,
            onDismiss = {
                viewModel.soundEngine.play(SystemSound.SELECT)
                renameVideo = null
            },
            onConfirm = { newTitle ->
                viewModel.renameVideo(video, newTitle)
                renameVideo = null
            },
        )
    }

    moveVideo?.let { video ->
        MoveFolderDialog(
            video = video,
            existingFolders = (uiState.folders.map { it.name } + listOf("Downloads", "S-Rank Raids", "Gate Captures", "Archives")).distinct(),
            lightningFxEnabled = uiState.preferences.lightningFxEnabled,
            onDismiss = {
                viewModel.soundEngine.play(SystemSound.SELECT)
                moveVideo = null
            },
            onConfirm = { folder ->
                viewModel.moveVideoToFolder(video, folder)
                moveVideo = null
            },
        )
    }

    deleteVideo?.let { video ->
        DeleteConfirmDialog(
            video = video,
            lightningFxEnabled = uiState.preferences.lightningFxEnabled,
            onDismiss = {
                viewModel.soundEngine.play(SystemSound.SELECT)
                deleteVideo = null
            },
            onConfirm = {
                viewModel.deleteVideo(video)
                deleteVideo = null
            },
        )
    }

    infoVideo?.let { video ->
        VideoInfoDialog(
            video = video,
            lightningFxEnabled = uiState.preferences.lightningFxEnabled,
            onDismiss = {
                viewModel.soundEngine.play(SystemSound.SELECT)
                infoVideo = null
            },
        )
    }
    }
}
