package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.audio.LocalSystemSound
import com.example.audio.SystemSound
import com.example.data.model.VaultPreferences
import com.example.ui.components.LightningBorderCard
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.HoloWhite
import com.example.ui.theme.MidnightVault
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.SystemSuccess

@Composable
fun SettingsScreen(
    prefs: VaultPreferences,
    localCount: Int,
    mockCount: Int,
    onSetMuted: (Boolean) -> Unit,
    onSetSfxVolume: (Float) -> Unit,
    onImportCustomSfx: () -> Unit,
    onClearCustomSfx: () -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetScanlines: (Boolean) -> Unit,
    onSetLightningFx: (Boolean) -> Unit,
    onSetPreviewMode: (Boolean) -> Unit,
    onSetAutoWatch: (Boolean) -> Unit,
    onRestorePreview: () -> Unit,
    onTestSystemClick: () -> Unit,
    onTestAlert: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sound = LocalSystemSound.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column {
                Text("[SYSTEM CALIBRATION]", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                Text("SETTINGS", style = MaterialTheme.typography.displaySmall, color = HoloWhite)
            }
        }

        // Audio & Feedback
        item(key = "audio_card") {
            LightningBorderCard(
                modifier = Modifier.fillMaxWidth(),
                primaryColor = ElectricCyan,
                secondaryColor = ShadowViolet,
                animateLightning = prefs.lightningFxEnabled,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("AUDIO & SYSTEM CLICK", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsToggleRow(
                        icon = if (prefs.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        title = "System SFX Mute / Enable",
                        subtitle = if (prefs.isMuted) {
                            "Muted — all System alerts & drone silenced"
                        } else {
                            "Sub-bass swell + hold drone + closing zap (450ms cooldown)"
                        },
                        checked = !prefs.isMuted,
                        onCheckedChange = { enabled -> onSetMuted(!enabled) },
                        testTag = "settings_sound_toggle",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "SFX VOLUME",
                            style = MaterialTheme.typography.labelSmall,
                            color = HoloSilver,
                        )
                        Text(
                            text = if (prefs.isMuted) "MUTED" else "${(prefs.sfxVolume * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (prefs.isMuted) HoloSilver else ElectricCyan,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Slider(
                        value = if (prefs.isMuted) 0f else prefs.sfxVolume,
                        onValueChange = onSetSfxVolume,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricCyan,
                            activeTrackColor = ElectricCyan,
                            inactiveTrackColor = HairlineGlow,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_volume_slider"),
                    )
                    HorizontalDivider(color = HairlineGlow.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                    SettingsToggleRow(
                        icon = Icons.Filled.Vibration,
                        title = "Haptic Pulses",
                        subtitle = "Tactile impulse on alerts and selections",
                        checked = prefs.hapticsEnabled,
                        onCheckedChange = onSetHaptics,
                        testTag = "settings_haptics_toggle",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onTestSystemClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = ObsidianVoid,
                            ),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("test_system_click_button"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "TEST SYSTEM CLICK",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = onTestAlert,
                            modifier = Modifier.weight(0.8f),
                        ) {
                            Text(
                                "ALERT POP",
                                color = HoloWhite,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    HorizontalDivider(color = HairlineGlow.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null, tint = ShadowViolet, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CUSTOM AUDIO REPLACEMENT",
                                style = MaterialTheme.typography.labelMedium,
                                color = ShadowViolet,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = prefs.customSfxFileName?.let { "$it — active override" }
                                    ?: "Drop assets/audio/system_notify.mp3/.wav or pick below",
                                style = MaterialTheme.typography.bodySmall,
                                color = HoloSilver,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onImportCustomSfx,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("load_custom_sfx_button"),
                        ) {
                            Text(
                                "LOAD .WAV / .MP3",
                                color = CyanBright,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                        if (prefs.customSfxFileName != null) {
                            OutlinedButton(
                                onClick = {
                                    sound?.play(SystemSound.SELECT)
                                    onClearCustomSfx()
                                },
                                modifier = Modifier.testTag("reset_custom_sfx_button"),
                            ) {
                                Text(
                                    "RESET",
                                    color = HoloSilver,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Visual FX
        item(key = "visual_card") {
            LightningBorderCard(
                modifier = Modifier.fillMaxWidth(),
                primaryColor = ShadowViolet,
                secondaryColor = ElectricCyan,
                animateLightning = prefs.lightningFxEnabled,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("HOLOGRAM VISUALS", style = MaterialTheme.typography.labelLarge, color = ShadowViolet)
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsToggleRow(
                        icon = Icons.Filled.Bolt,
                        title = "Electric Lightning Borders",
                        subtitle = "Animated energy arcs around S/A-rank cards & alerts",
                        checked = prefs.lightningFxEnabled,
                        onCheckedChange = onSetLightningFx,
                        testTag = "settings_lightning_toggle",
                    )
                    HorizontalDivider(color = HairlineGlow.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                    SettingsToggleRow(
                        icon = Icons.Filled.Layers,
                        title = "Scanline Shimmer",
                        subtitle = "Subtle CRT holographic scanlines & sweep beam",
                        checked = prefs.scanlinesEnabled,
                        onCheckedChange = onSetScanlines,
                        testTag = "settings_scanlines_toggle",
                    )
                }
            }
        }

        // Storage & Preview Mode
        item(key = "storage_card") {
            LightningBorderCard(
                modifier = Modifier.fillMaxWidth(),
                primaryColor = ElectricCyan,
                secondaryColor = ShadowViolet,
                animateLightning = prefs.lightningFxEnabled,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("STORAGE & SIMULATION", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsToggleRow(
                        icon = Icons.Filled.Bolt,
                        title = "Real-Time Auto-Watch",
                        subtitle = "Auto-detect new downloads in ${prefs.savedFolderUris.size} mounted folder(s) on resume & MediaStore events",
                        checked = prefs.autoWatchEnabled,
                        onCheckedChange = onSetAutoWatch,
                        testTag = "settings_autowatch_toggle",
                    )
                    HorizontalDivider(color = HairlineGlow.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 8.dp))
                    SettingsToggleRow(
                        icon = Icons.Filled.VideoSettings,
                        title = "Preview Video Library Mode",
                        subtitle = "Show mock demo clips ($mockCount active) for emulator/browser preview",
                        checked = prefs.previewModeEnabled,
                        onCheckedChange = onSetPreviewMode,
                        testTag = "settings_preview_toggle",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Indexed locally: $localCount real file(s) • $mockCount simulation file(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = HoloSilver,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRestorePreview,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianVoid,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_restore_preview_button"),
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("RESTORE PREVIEW LIBRARY", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Privacy / Zero-Permission Policy Info
        item(key = "privacy_card") {
            LightningBorderCard(
                modifier = Modifier.fillMaxWidth(),
                primaryColor = SystemSuccess,
                secondaryColor = ElectricCyan,
                animateLightning = false,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = SystemSuccess, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "ZERO-PERMISSION VAULT ACCESS",
                            style = MaterialTheme.typography.labelLarge,
                            color = SystemSuccess,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Shadow Vault uses Android's Photo Picker and Storage Access Framework (SAF) instead of broad storage permissions. Only files and folders you explicitly choose are indexed, processed on-device, and saved locally.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HoloSilver,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) ElectricCyan else HoloSilver,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = HoloWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = HoloSilver)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = ElectricCyan,
                uncheckedThumbColor = HoloSilver,
                uncheckedTrackColor = MidnightVault,
                uncheckedBorderColor = HairlineGlow,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
