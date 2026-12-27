package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.VaultFormatters
import com.example.data.model.VideoItem
import com.example.data.model.VideoTitleFormatter
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.HoloWhite
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.SlateGlass
import com.example.ui.theme.SystemDanger

@Composable
fun VideoActionSheetDialog(
    video: VideoItem,
    lightningFxEnabled: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        LightningBorderCard(
            primaryColor = video.rank.accentColor(),
            secondaryColor = ShadowViolet,
            animateLightning = lightningFxEnabled,
            surfaceColor = Color(0xF6081124),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
            ) {
                Text(
                    text = VideoTitleFormatter.displayTitle(video),
                    style = MaterialTheme.typography.headlineSmall,
                    color = HoloWhite,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RankBadge(rank = video.rank, compact = true)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = video.format.ext + " • " + video.resolutionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = HoloSilver,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = HairlineGlow.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(6.dp))

                ActionRow(Icons.Filled.PlayArrow, "Open Stream Player", ElectricCyan, "action_play", onPlay)
                ActionRow(Icons.Filled.Edit, "Rename Artifact", HoloWhite, "action_rename", onRename)
                ActionRow(Icons.Filled.DriveFileMove, "Move to Sector / Folder", HoloWhite, "action_move", onMove)
                ActionRow(Icons.Filled.Info, "Inspect Telemetry", HoloSilver, "action_info", onInfo)
                ActionRow(Icons.Filled.DeleteForever, "Delete from Vault", SystemDanger, "action_delete", onDelete)
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 13.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = tint,
        )
    }
}

@Composable
fun RenameVideoDialog(
    video: VideoItem,
    lightningFxEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(video.id) { mutableStateOf(VideoTitleFormatter.displayTitle(video)) }
    Dialog(onDismissRequest = onDismiss) {
        LightningBorderCard(
            primaryColor = ElectricCyan,
            secondaryColor = ShadowViolet,
            animateLightning = lightningFxEnabled,
            surfaceColor = Color(0xF6081124),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "[RENAME ARTIFACT]",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Extension .${video.format.ext.lowercase()} is preserved automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = HoloSilver,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("New Title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = HairlineGlow,
                        focusedTextColor = HoloWhite,
                        unfocusedTextColor = HoloWhite,
                        focusedLabelColor = ElectricCyan,
                        cursorColor = ElectricCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_text_input"),
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("CANCEL", color = HoloSilver)
                    }
                    Button(
                        onClick = { onConfirm(name.trim()) },
                        enabled = name.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianVoid,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_rename_button"),
                    ) {
                        Text("APPLY", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun MoveFolderDialog(
    video: VideoItem,
    existingFolders: List<String>,
    lightningFxEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var customFolder by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        LightningBorderCard(
            primaryColor = ShadowViolet,
            secondaryColor = ElectricCyan,
            animateLightning = lightningFxEnabled,
            surfaceColor = Color(0xF6081124),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "[ASSIGN SECTOR]",
                    style = MaterialTheme.typography.labelLarge,
                    color = ShadowViolet,
                )
                Spacer(modifier = Modifier.height(10.dp))
                existingFolders.take(5).forEach { folder ->
                    val selected = folder == video.folderName
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) ElectricCyan.copy(alpha = 0.14f) else SlateGlass.copy(alpha = 0.5f))
                            .border(
                                1.dp,
                                if (selected) ElectricCyan else HairlineGlow,
                                RoundedCornerShape(8.dp),
                            )
                            .clickable { onConfirm(folder) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Folder, contentDescription = null, tint = if (selected) ElectricCyan else HoloSilver, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(folder, color = HoloWhite, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = customFolder,
                    onValueChange = { customFolder = it },
                    label = { Text("Or create new folder") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = HairlineGlow,
                        focusedTextColor = HoloWhite,
                        unfocusedTextColor = HoloWhite,
                        focusedLabelColor = ElectricCyan,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("CLOSE", color = HoloSilver)
                    }
                    Button(
                        onClick = { onConfirm(customFolder.trim()) },
                        enabled = customFolder.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("MOVE", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DeleteConfirmDialog(
    video: VideoItem,
    lightningFxEnabled: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        LightningBorderCard(
            primaryColor = SystemDanger,
            secondaryColor = ShadowViolet,
            animateLightning = lightningFxEnabled,
            surfaceColor = Color(0xF6130710),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "[WARNING: EXTRACTION]",
                    style = MaterialTheme.typography.labelLarge,
                    color = SystemDanger,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (video.isMock) {
                        "Remove preview entry \"${video.title}\" from the Shadow Simulation Library?"
                    } else {
                        "Remove \"${video.title}\" from Shadow Vault? If storage provider allows deletion, the local file will also be erased."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = HoloWhite,
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("CANCEL", color = HoloSilver)
                    }
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = SystemDanger, contentColor = HoloWhite),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_delete_button"),
                    ) {
                        Text("DELETE", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun VideoInfoDialog(
    video: VideoItem,
    lightningFxEnabled: Boolean,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        LightningBorderCard(
            primaryColor = video.rank.accentColor(),
            secondaryColor = ElectricCyan,
            animateLightning = lightningFxEnabled,
            surfaceColor = Color(0xF6081124),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("[FILE TELEMETRY]", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    RankBadge(rank = video.rank, compact = true)
                }
                Spacer(modifier = Modifier.height(12.dp))
                TelemetryRow("TITLE", video.title)
                TelemetryRow("FILENAME", video.fileName)
                TelemetryRow("SECTOR", video.folderName)
                TelemetryRow("CONTAINER", video.format.ext)
                TelemetryRow("RESOLUTION", "${video.width} × ${video.height} (${video.resolutionLabel})")
                TelemetryRow("DURATION", VaultFormatters.formatDuration(video.durationMs))
                TelemetryRow("SIZE", VaultFormatters.formatBytes(video.sizeBytes))
                TelemetryRow("AURA TIER", "${video.rank.label} • ${video.rank.auraTitle}")
                TelemetryRow("SOURCE", if (video.isMock) "PREVIEW SIMULATION" else "LOCAL STORAGE (SAF)")
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("CLOSE", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ElectricCyan.copy(alpha = 0.78f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = HoloWhite)
    }
}
