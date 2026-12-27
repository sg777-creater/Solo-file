package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import coil.compose.AsyncImage
import com.example.data.model.VaultFolder
import com.example.data.model.VaultFormatters
import com.example.ui.components.LightningBorderCard
import com.example.ui.components.RankBadge
import com.example.ui.components.accentColor
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.HoloWhite
import com.example.ui.theme.MidnightVault
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.SystemWarning
import java.io.File

@Composable
fun FoldersScreen(
    folders: List<VaultFolder>,
    lightningFxEnabled: Boolean,
    isExpanded: Boolean,
    onSelectFolder: (String) -> Unit,
    onScanFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val columns = if (isExpanded) 3 else 2

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = "[STORAGE SECTORS]",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
                Text(
                    text = "VAULT FOLDERS",
                    style = MaterialTheme.typography.displaySmall,
                    color = HoloWhite,
                )
            }
        }

        item(key = "scan_banner") {
            LightningBorderCard(
                modifier = Modifier.fillMaxWidth(),
                primaryColor = ElectricCyan,
                secondaryColor = ShadowViolet,
                animateLightning = lightningFxEnabled,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CreateNewFolder,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mount Local Directory",
                            style = MaterialTheme.typography.titleMedium,
                            color = HoloWhite,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Scan Downloads or Movies safely via SAF",
                            style = MaterialTheme.typography.bodySmall,
                            color = HoloSilver,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onScanFolder,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianVoid,
                        ),
                        modifier = Modifier.testTag("folders_scan_button"),
                    ) {
                        Text("SCAN", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (folders.isEmpty()) {
            item(key = "empty_folders") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.Folder, contentDescription = null, tint = HoloSilver, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No active sectors detected", style = MaterialTheme.typography.titleMedium, color = HoloSilver)
                    }
                }
            }
        } else {
            val rows = folders.chunked(columns)
            items(rows, key = { row -> row.joinToString("_") { it.name } }) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { folder ->
                        FolderCard(
                            folder = folder,
                            lightningFxEnabled = lightningFxEnabled,
                            onClick = { onSelectFolder(folder.name) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderCard(
    folder: VaultFolder,
    lightningFxEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isInspection = LocalInspectionMode.current
    val accent = folder.highestRank.accentColor()

    LightningBorderCard(
        modifier = modifier.testTag("folder_card_${folder.name}"),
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
                            contentDescription = "Cover for ${folder.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    folder.coverDrawableRes != null -> {
                        val preview = if (isInspection) painterResource(folder.coverDrawableRes) else null
                        AsyncImage(
                            model = folder.coverDrawableRes,
                            contentDescription = "Cover for ${folder.name}",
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
                            Brush.verticalGradient(
                                0.3f to Color.Transparent,
                                1f to ObsidianVoid.copy(alpha = 0.9f),
                            ),
                        ),
                )
                RankBadge(
                    rank = folder.highestRank,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                )
                if (folder.hasMockItems) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SystemWarning.copy(alpha = 0.85f))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    ) {
                        Text("SIM", style = MaterialTheme.typography.labelSmall, color = ObsidianVoid, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = HoloWhite,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${folder.count} file(s) • ${VaultFormatters.formatBytes(folder.totalSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HoloSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
