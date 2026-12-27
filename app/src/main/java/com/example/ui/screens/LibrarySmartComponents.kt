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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.LibraryViewTab
import com.example.data.model.VaultFolder
import com.example.data.model.VaultFormatters
import com.example.ui.components.LightningBorderCard
import com.example.ui.components.RankBadge
import com.example.ui.components.accentColor
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.HoloWhite
import com.example.ui.theme.MidnightVault
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.SystemSuccess
import com.example.ui.theme.SystemWarning
import java.io.File

@Composable
internal fun AutoWatchStatusStrip(
    watcherActive: Boolean,
    savedFolderCount: Int,
    hasHybridItems: Boolean,
    isScanning: Boolean,
    onMountFolder: () -> Unit,
    onRescanFolders: () -> Unit,
    onHidePreviewClips: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MidnightVault.copy(alpha = 0.85f))
            .border(
                1.dp,
                if (watcherActive && savedFolderCount > 0) SystemSuccess.copy(alpha = 0.55f) else ShadowViolet.copy(alpha = 0.45f),
                RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (watcherActive && savedFolderCount > 0) SystemSuccess else ElectricCyan,
                        ),
                )
                Column {
                    Text(
                        text = if (watcherActive && savedFolderCount > 0) {
                            "AUTO-WATCH LIVE • $savedFolderCount FOLDER(S)"
                        } else {
                            "AUTO-WATCH READY"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (watcherActive && savedFolderCount > 0) SystemSuccess else ElectricCyan,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = if (savedFolderCount > 0) {
                            "Real-time MediaStore + SAF sync for MP4, MKV, AVI, MOV, WEBM, FLV"
                        } else {
                            "Mount Downloads, Movies, WhatsApp, Telegram, DCIM, or SD card"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = HoloSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isScanning) {
                CircularProgressIndicator(
                    color = ElectricCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = if (watcherActive && savedFolderCount > 0) SystemSuccess else ShadowViolet,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (savedFolderCount > 0) {
                OutlinedButton(
                    onClick = onRescanFolders,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("rescan_folders_button"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "RESCAN ($savedFolderCount)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onMountFolder,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mount_watch_folder_button"),
                ) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null, tint = CyanBright, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "MOUNT & WATCH FOLDER",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanBright,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            if (hasHybridItems) {
                OutlinedButton(
                    onClick = onHidePreviewClips,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hide_preview_button"),
                ) {
                    Text(
                        text = "MY FILES ONLY",
                        style = MaterialTheme.typography.labelSmall,
                        color = HoloWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SmartLibraryTabBar(
    activeTab: LibraryViewTab,
    allCount: Int,
    recentCount: Int,
    folderCount: Int,
    resumeCount: Int,
    onSelectTab: (LibraryViewTab) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(LibraryViewTab.entries, key = { it.name }) { tab ->
            val selected = tab == activeTab
            val count = when (tab) {
                LibraryViewTab.ALL -> allCount
                LibraryViewTab.RECENT -> recentCount
                LibraryViewTab.FOLDERS -> folderCount
                LibraryViewTab.RESUME -> resumeCount
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (selected) {
                            Brush.horizontalGradient(listOf(ElectricCyan.copy(alpha = 0.24f), ShadowViolet.copy(alpha = 0.24f)))
                        } else {
                            Brush.horizontalGradient(listOf(MidnightVault.copy(alpha = 0.8f), MidnightVault.copy(alpha = 0.8f)))
                        },
                    )
                    .border(
                        width = if (selected) 1.25.dp else 0.75.dp,
                        color = if (selected) ElectricCyan else HairlineGlow.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp),
                    )
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("library_tab_${tab.name.lowercase()}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) HoloWhite else HoloSilver,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) ElectricCyan else ObsidianVoid.copy(alpha = 0.7f))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (selected) ObsidianVoid else CyanBright,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun InlineFolderCard(
    folder: VaultFolder,
    lightningFxEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isInspection = LocalInspectionMode.current
    val accent = folder.highestRank.accentColor()

    LightningBorderCard(
        modifier = modifier.testTag("inline_folder_${folder.name}"),
        primaryColor = accent,
        secondaryColor = ShadowViolet,
        animateLightning = lightningFxEnabled,
        onClick = onClick,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(MidnightVault),
            ) {
                when {
                    folder.coverThumbnailPath != null && File(folder.coverThumbnailPath).exists() -> {
                        AsyncImage(
                            model = File(folder.coverThumbnailPath),
                            contentDescription = "Folder ${folder.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    folder.coverDrawableRes != null -> {
                        val preview = if (isInspection) painterResource(folder.coverDrawableRes) else null
                        AsyncImage(
                            model = folder.coverDrawableRes,
                            contentDescription = "Folder ${folder.name}",
                            placeholder = preview,
                            error = preview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(0.3f to Color.Transparent, 1f to ObsidianVoid.copy(alpha = 0.9f)),
                        ),
                )
                RankBadge(
                    rank = folder.highestRank,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                )
                if (folder.hasMockItems) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SystemWarning.copy(alpha = 0.85f))
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                    ) {
                        Text("SIM", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = ObsidianVoid, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = HoloWhite,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${folder.count} • ${VaultFormatters.formatBytes(folder.totalSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = HoloSilver,
                    maxLines = 1,
                )
            }
        }
    }
}
