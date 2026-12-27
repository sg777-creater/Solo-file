package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.AddToPhotos
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.LocalSystemSound
import com.example.audio.SystemSound
import com.example.data.model.LibraryViewTab
import com.example.data.model.SortMode
import com.example.data.model.VaultFolder
import com.example.data.model.VaultFormatters
import com.example.data.model.VideoFormat
import com.example.data.model.VideoItem
import com.example.data.model.VideoRank
import com.example.data.model.VideoTitleFormatter
import com.example.data.model.ViewMode
import com.example.ui.VaultUiState
import com.example.ui.components.LightningBorderCard
import com.example.ui.components.RankBadge
import com.example.ui.components.VideoThumbnail
import com.example.ui.components.accentColor
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.HoloMuted
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.HoloWhite
import com.example.ui.theme.MidnightVault
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RankSGold
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.SlateGlass
import com.example.ui.theme.SystemDanger
import com.example.ui.theme.SystemSuccess
import com.example.ui.theme.SystemWarning
import java.io.File

@Composable
fun LibraryScreen(
    uiState: VaultUiState,
    isExpanded: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectRank: (VideoRank?) -> Unit,
    onSelectFormat: (VideoFormat?) -> Unit,
    onToggleFavorites: () -> Unit,
    onClearFolder: () -> Unit,
    onClearAllFilters: () -> Unit,
    onSelectSort: (SortMode) -> Unit,
    onToggleViewMode: () -> Unit,
    onImportVideos: () -> Unit,
    onScanFolder: () -> Unit,
    onBrowseAnyFiles: () -> Unit,
    onRescanFolders: () -> Unit,
    onHidePreviewClips: () -> Unit,
    onSimulateDrop: () -> Unit,
    onEnablePreviewMode: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onOpenMenu: (VideoItem) -> Unit,
    onSelectLibraryTab: (LibraryViewTab) -> Unit,
    onSelectFolderFromTab: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lightning = uiState.preferences.lightningFxEnabled
    val isGrid = uiState.preferences.viewMode == ViewMode.GRID
    val columns = if (isExpanded) 3 else 2

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Hero System Banner
        item(key = "hero_banner") {
            VaultHeroBanner(
                uiState = uiState,
                lightningFxEnabled = lightning,
                onImportVideos = onImportVideos,
                onScanFolder = onScanFolder,
                onBrowseAnyFiles = onBrowseAnyFiles,
                onSimulateDrop = onSimulateDrop,
            )
        }

        // Live Auto-Watch status bar & quick Rescan / Local-Only toggle
        item(key = "auto_watch_banner") {
            AutoWatchStatusStrip(
                watcherActive = uiState.isWatcherActive && uiState.preferences.autoWatchEnabled,
                savedFolderCount = uiState.preferences.savedFolderUris.size,
                hasHybridItems = uiState.localCount > 0 && uiState.mockCount > 0,
                isScanning = uiState.isScanning,
                onMountFolder = onScanFolder,
                onRescanFolders = onRescanFolders,
                onHidePreviewClips = onHidePreviewClips,
            )
        }

        // Smart Library Views: ALL VIDEOS / RECENT / FOLDERS / RESUME
        item(key = "library_view_tabs") {
            SmartLibraryTabBar(
                activeTab = uiState.libraryViewTab,
                allCount = uiState.allVideos.size,
                recentCount = uiState.recentCount,
                folderCount = uiState.folders.size,
                resumeCount = uiState.resumableCount,
                onSelectTab = onSelectLibraryTab,
            )
        }

        // Search + View Mode + Sort row
        item(key = "search_bar") {
            SearchAndControlsBar(
                query = uiState.searchQuery,
                sortMode = uiState.preferences.sortMode,
                isGrid = isGrid,
                onQueryChange = onSearchChange,
                onSelectSort = onSelectSort,
                onToggleView = onToggleViewMode,
            )
        }

        // Filter chips strip
        item(key = "filters_strip") {
            FilterChipsStrip(
                selectedRank = uiState.selectedRank,
                selectedFormat = uiState.selectedFormat,
                favoritesOnly = uiState.favoritesOnly,
                onSelectRank = onSelectRank,
                onSelectFormat = onSelectFormat,
                onToggleFavorites = onToggleFavorites,
            )
        }

        // Active folder filter badge
        if (uiState.selectedFolder != null) {
            item(key = "active_folder_chip") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ElectricCyan.copy(alpha = 0.12f))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SECTOR: ${uiState.selectedFolder}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanBright,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onClearFolder) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear folder filter", tint = HoloWhite, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Empty State, Inline Folders View, or Video List / Grid
        if (uiState.libraryViewTab == LibraryViewTab.FOLDERS) {
            if (uiState.folders.isEmpty()) {
                item(key = "empty_folders_inline") {
                    EmptyVaultState(
                        hasAnyVideos = false,
                        previewModeEnabled = uiState.preferences.previewModeEnabled,
                        lightningFxEnabled = lightning,
                        onClearFilters = onClearAllFilters,
                        onImportVideos = onImportVideos,
                        onScanFolder = onScanFolder,
                        onEnablePreviewMode = onEnablePreviewMode,
                    )
                }
            } else {
                val folderRows = uiState.folders.chunked(columns)
                items(folderRows, key = { row -> "fld_" + row.joinToString("_") { it.name } }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { folder ->
                            InlineFolderCard(
                                folder = folder,
                                lightningFxEnabled = lightning,
                                onClick = { onSelectFolderFromTab(folder.name) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else if (uiState.filteredVideos.isEmpty()) {
            item(key = "empty_state") {
                EmptyVaultState(
                    hasAnyVideos = uiState.allVideos.isNotEmpty(),
                    previewModeEnabled = uiState.preferences.previewModeEnabled,
                    lightningFxEnabled = lightning,
                    onClearFilters = onClearAllFilters,
                    onImportVideos = onImportVideos,
                    onScanFolder = onScanFolder,
                    onEnablePreviewMode = onEnablePreviewMode,
                )
            }
        } else if (isGrid) {
            val rows = uiState.filteredVideos.chunked(columns)
            items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { video ->
                        val isNew = video.id in uiState.newlyDetectedIds || video.isRecentlyAdded
                        VideoGridCard(
                            video = video,
                            isNew = isNew,
                            lightningFxEnabled = lightning,
                            onClick = { onOpenVideo(video) },
                            onFavorite = { onToggleFavorite(video) },
                            onMenu = { onOpenMenu(video) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(uiState.filteredVideos, key = { it.id }) { video ->
                val isNew = video.id in uiState.newlyDetectedIds || video.isRecentlyAdded
                VideoListCard(
                    video = video,
                    isNew = isNew,
                    lightningFxEnabled = lightning,
                    onClick = { onOpenVideo(video) },
                    onFavorite = { onToggleFavorite(video) },
                    onMenu = { onOpenMenu(video) },
                )
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun VaultHeroBanner(
    uiState: VaultUiState,
    lightningFxEnabled: Boolean,
    onImportVideos: () -> Unit,
    onScanFolder: () -> Unit,
    onBrowseAnyFiles: () -> Unit,
    onSimulateDrop: () -> Unit,
) {
    val isInspection = LocalInspectionMode.current
    val previewPainter = if (isInspection) painterResource(R.drawable.img_vault_hero_1798371661170) else null

    LightningBorderCard(
        modifier = Modifier.fillMaxWidth(),
        primaryColor = ElectricCyan,
        secondaryColor = ShadowViolet,
        cornerRadius = 14.dp,
        animateLightning = lightningFxEnabled,
        strokeWidth = 1.4.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(198.dp),
        ) {
            AsyncImage(
                model = R.drawable.img_vault_hero_1798371661170,
                contentDescription = "Shadow Vault portal banner",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to ObsidianVoid.copy(alpha = 0.58f),
                            0.55f to ObsidianVoid.copy(alpha = 0.72f),
                            1f to ObsidianVoid.copy(alpha = 0.94f),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "[MONARCH MEDIA INTERFACE]",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "SHADOW VAULT",
                            style = MaterialTheme.typography.displaySmall,
                            color = HoloWhite,
                            maxLines = 1,
                        )
                    }
                    // Mode badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (uiState.hasMockOnly || uiState.mockCount > 0) {
                                    SystemWarning.copy(alpha = 0.16f)
                                } else {
                                    ElectricCyan.copy(alpha = 0.16f)
                                },
                            )
                            .border(
                                1.dp,
                                if (uiState.mockCount > 0) SystemWarning.copy(alpha = 0.8f) else ElectricCyan.copy(alpha = 0.8f),
                                RoundedCornerShape(6.dp),
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = when {
                                uiState.localCount > 0 && uiState.mockCount > 0 -> "HYBRID"
                                uiState.mockCount > 0 -> "PREVIEW"
                                else -> "LOCAL"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.mockCount > 0) SystemWarning else ElectricCyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Inline telemetry strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HeroStatPill(label = "ARTIFACTS", value = uiState.allVideos.size.toString(), accent = ElectricCyan)
                    HeroStatPill(label = "CAPACITY", value = VaultFormatters.formatBytes(uiState.totalSizeBytes), accent = ShadowViolet)
                    HeroStatPill(label = "S-RANK", value = uiState.sRankCount.toString(), accent = RankSGold)
                }

                // Primary file access buttons (Play-Policy compliant zero-permission)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onImportVideos,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianVoid,
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("import_videos_button"),
                    ) {
                        if (uiState.isScanning) {
                            CircularProgressIndicator(
                                color = ObsidianVoid,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(15.dp),
                            )
                        } else {
                            Icon(Icons.Filled.AddToPhotos, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PICK", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onScanFolder,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("scan_folder_button"),
                    ) {
                        Icon(Icons.Filled.CreateNewFolder, contentDescription = null, tint = CyanBright, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("FOLDER", style = MaterialTheme.typography.labelSmall, color = CyanBright, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onBrowseAnyFiles,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("browse_any_file_button"),
                    ) {
                        Icon(Icons.Filled.InsertDriveFile, contentDescription = null, tint = HoloWhite, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("FILES", style = MaterialTheme.typography.labelSmall, color = HoloWhite, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    IconButton(
                        onClick = onSimulateDrop,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ShadowViolet.copy(alpha = 0.24f))
                            .border(1.dp, ShadowViolet.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
                            .testTag("simulate_download_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Simulate new video detection",
                            tint = HoloWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatPill(label: String, value: String, accent: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = HoloSilver,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SearchAndControlsBar(
    query: String,
    sortMode: SortMode,
    isGrid: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectSort: (SortMode) -> Unit,
    onToggleView: () -> Unit,
) {
    var sortExpanded by remember { mutableStateOf(false) }
    val sound = LocalSystemSound.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    "Search vault...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HoloMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        sound?.play(SystemSound.SELECT)
                        onQueryChange("")
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = HoloSilver, modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MidnightVault.copy(alpha = 0.9f),
                unfocusedContainerColor = MidnightVault.copy(alpha = 0.72f),
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = HairlineGlow,
                focusedTextColor = HoloWhite,
                unfocusedTextColor = HoloWhite,
                cursorColor = ElectricCyan,
            ),
            modifier = Modifier
                .weight(1f)
                .testTag("search_videos_input"),
        )

        Box {
            IconButton(
                onClick = {
                    sound?.play(SystemSound.SCREEN_OPEN)
                    sortExpanded = true
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MidnightVault.copy(alpha = 0.85f))
                    .border(1.dp, HairlineGlow, RoundedCornerShape(10.dp))
                    .testTag("sort_menu_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort videos", tint = ElectricCyan)
            }
            DropdownMenu(
                expanded = sortExpanded,
                onDismissRequest = { sortExpanded = false },
                containerColor = SlateGlass,
            ) {
                SortMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (mode == sortMode) ElectricCyan else HoloWhite,
                            )
                        },
                        onClick = {
                            onSelectSort(mode)
                            sortExpanded = false
                        },
                    )
                }
            }
        }

        IconButton(
            onClick = onToggleView,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MidnightVault.copy(alpha = 0.85f))
                .border(1.dp, HairlineGlow, RoundedCornerShape(10.dp))
                .testTag("toggle_view_button"),
        ) {
            Icon(
                imageVector = if (isGrid) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                contentDescription = if (isGrid) "Switch to list view" else "Switch to grid view",
                tint = ShadowViolet,
            )
        }
    }
}

@Composable
private fun FilterChipsStrip(
    selectedRank: VideoRank?,
    selectedFormat: VideoFormat?,
    favoritesOnly: Boolean,
    onSelectRank: (VideoRank?) -> Unit,
    onSelectFormat: (VideoFormat?) -> Unit,
    onToggleFavorites: () -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        item(key = "fav_chip") {
            FilterChip(
                selected = favoritesOnly,
                onClick = onToggleFavorites,
                label = { Text("FAVORITES", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(
                        imageVector = if (favoritesOnly) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SystemDanger.copy(alpha = 0.22f),
                    selectedLabelColor = HoloWhite,
                    selectedLeadingIconColor = SystemDanger,
                    containerColor = MidnightVault.copy(alpha = 0.8f),
                    labelColor = HoloSilver,
                ),
            )
        }
        items(VideoRank.entries, key = { "rank_${it.code}" }) { rank ->
            val accent = rank.accentColor()
            FilterChip(
                selected = selectedRank == rank,
                onClick = { onSelectRank(rank) },
                label = { Text(rank.label, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent.copy(alpha = 0.22f),
                    selectedLabelColor = accent,
                    containerColor = MidnightVault.copy(alpha = 0.8f),
                    labelColor = HoloSilver,
                ),
                modifier = Modifier.testTag("filter_rank_${rank.code}"),
            )
        }
        items(VideoFormat.entries, key = { "fmt_${it.ext}" }) { format ->
            FilterChip(
                selected = selectedFormat == format,
                onClick = { onSelectFormat(format) },
                label = { Text(format.ext, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                    selectedLabelColor = ElectricCyan,
                    containerColor = MidnightVault.copy(alpha = 0.8f),
                    labelColor = HoloSilver,
                ),
            )
        }
    }
}

@Composable
private fun VideoListCard(
    video: VideoItem,
    isNew: Boolean,
    lightningFxEnabled: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onMenu: () -> Unit,
) {
    val accent = video.rank.accentColor()
    LightningBorderCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_card_${video.id}"),
        primaryColor = if (isNew) ShadowViolet else accent,
        secondaryColor = if (isNew) ElectricCyan else ShadowViolet,
        animateLightning = lightningFxEnabled && (isNew || video.rank.weight >= VideoRank.A.weight),
        showReticles = video.rank == VideoRank.S,
        strokeWidth = if (video.rank == VideoRank.S || isNew) 1.5.dp else 1.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .aspectRatio(16f / 9f),
            ) {
                VideoThumbnail(video = video, isNew = isNew, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ObsidianVoid.copy(alpha = 0.85f))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = VaultFormatters.formatDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = HoloWhite,
                    )
                }
                if (video.isMock) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SystemWarning.copy(alpha = 0.88f))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "SIM",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            color = ObsidianVoid,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            val cleanTitle = VideoTitleFormatter.displayTitle(video)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = cleanTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = HoloWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RankBadge(rank = video.rank, compact = true)
                    Text(
                        text = video.resolutionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanBright,
                    )
                }
                Text(
                    text = "${video.folderName} • ${VaultFormatters.formatBytes(video.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HoloSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (video.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (video.isFavorite) "Remove favorite" else "Add favorite",
                        tint = if (video.isFavorite) SystemDanger else HoloMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onMenu) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More actions for ${video.title}",
                        tint = HoloSilver,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoGridCard(
    video: VideoItem,
    isNew: Boolean,
    lightningFxEnabled: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LightningBorderCard(
        modifier = modifier.testTag("video_grid_card_${video.id}"),
        primaryColor = if (isNew) ShadowViolet else video.rank.accentColor(),
        secondaryColor = if (isNew) ElectricCyan else ShadowViolet,
        animateLightning = lightningFxEnabled && (isNew || video.rank == VideoRank.S),
        showReticles = video.rank == VideoRank.S,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
            ) {
                VideoThumbnail(video = video, isNew = isNew, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianVoid.copy(alpha = 0.6f))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.85f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ObsidianVoid.copy(alpha = 0.85f))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        VaultFormatters.formatDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = HoloWhite,
                    )
                }
            }
            val cleanTitle = VideoTitleFormatter.displayTitle(video)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = cleanTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                color = HoloWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RankBadge(rank = video.rank, compact = true)
                Text(
                    text = video.resolutionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = CyanBright,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = VaultFormatters.formatBytes(video.sizeBytes),
                    style = MaterialTheme.typography.labelSmall,
                    color = HoloSilver,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onFavorite) {
                    Icon(
                        imageVector = if (video.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (video.isFavorite) SystemDanger else HoloMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(onClick = onMenu) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More actions",
                        tint = HoloSilver,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultState(
    hasAnyVideos: Boolean,
    previewModeEnabled: Boolean,
    lightningFxEnabled: Boolean,
    onClearFilters: () -> Unit,
    onImportVideos: () -> Unit,
    onScanFolder: () -> Unit,
    onEnablePreviewMode: () -> Unit,
) {
    LightningBorderCard(
        modifier = Modifier.fillMaxWidth(),
        primaryColor = ElectricCyan.copy(alpha = 0.7f),
        secondaryColor = ShadowViolet.copy(alpha = 0.7f),
        animateLightning = lightningFxEnabled,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Filled.VideoLibrary,
                contentDescription = null,
                tint = ElectricCyan,
                modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (hasAnyVideos) "NO MATCHING ARTIFACTS" else "VAULT IS EMPTY",
                style = MaterialTheme.typography.headlineSmall,
                color = HoloWhite,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (hasAnyVideos) {
                    "Adjust search or clear active rank/format filters to restore results."
                } else {
                    "Import videos via the zero-permission picker, scan a folder via SAF, or enable Preview Mode."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = HoloSilver,
            )
            Spacer(modifier = Modifier.height(16.dp))
            if (hasAnyVideos) {
                Button(
                    onClick = onClearFilters,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                ) {
                    Text("CLEAR FILTERS", fontWeight = FontWeight.Bold)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onImportVideos,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                    ) {
                        Text("IMPORT", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onScanFolder) {
                        Text("SCAN FOLDER", color = CyanBright)
                    }
                }
                if (!previewModeEnabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onEnablePreviewMode) {
                        Text("LOAD PREVIEW LIBRARY", color = ShadowViolet)
                    }
                }
            }
        }
    }
}
