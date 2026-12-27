package com.example.ui.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import com.example.data.model.VaultFormatters
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.HoloWhite
import com.example.ui.theme.MidnightVault
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ShadowViolet

@Composable
fun GestureHudOverlay(
    hud: GestureHudState?,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = hud != null,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f),
        modifier = modifier,
    ) {
        if (hud != null) {
            when (hud.type) {
                GestureHudType.BRIGHTNESS, GestureHudType.VOLUME -> {
                    val isBrightness = hud.type == GestureHudType.BRIGHTNESS
                    val accent = if (isBrightness) ElectricCyan else ShadowViolet
                    val pct = (hud.fraction * 100f).toInt().coerceIn(0, 100)
                    val icon = when {
                        isBrightness && pct < 40 -> Icons.Filled.BrightnessLow
                        isBrightness -> Icons.Filled.BrightnessHigh
                        pct == 0 -> Icons.AutoMirrored.Filled.VolumeOff
                        else -> Icons.AutoMirrored.Filled.VolumeUp
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianVoid.copy(alpha = 0.86f))
                            .border(1.25.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = if (isBrightness) "Brightness" else "Volume",
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(104.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(HairlineGlow.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(hud.fraction.coerceIn(0f, 1f))
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(accent, accent.copy(alpha = 0.55f)),
                                        ),
                                    ),
                            )
                        }
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = HoloWhite,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                GestureHudType.SEEK -> {
                    val sign = if (hud.seekDeltaMs >= 0) "+" else "-"
                    val deltaSec = kotlin.math.abs(hud.seekDeltaMs / 1000L)
                    val progress = if (durationMs > 0L) {
                        (hud.seekTargetMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    Column(
                        modifier = Modifier
                            .width(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianVoid.copy(alpha = 0.90f))
                            .border(1.25.dp, ElectricCyan.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${VaultFormatters.formatDuration(hud.seekTargetMs)} / ${VaultFormatters.formatDuration(durationMs)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = HoloWhite,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "$sign${deltaSec}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hud.seekDeltaMs >= 0) ElectricCyan else ShadowViolet,
                            fontWeight = FontWeight.Bold,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(HairlineGlow),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Brush.horizontalGradient(listOf(ElectricCyan, ShadowViolet))),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DoubleTapRippleOverlay(
    ripple: DoubleTapRippleState?,
    modifier: Modifier = Modifier,
) {
    if (ripple == null) return
    val accent = if (ripple.isForward) ShadowViolet else ElectricCyan
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(if (ripple.isForward) Alignment.CenterEnd else Alignment.CenterStart)
                .fillMaxWidth(0.36f)
                .fillMaxHeight(0.65f)
                .clip(
                    if (ripple.isForward) {
                        RoundedCornerShape(topStart = 200.dp, bottomStart = 200.dp)
                    } else {
                        RoundedCornerShape(topEnd = 200.dp, bottomEnd = 200.dp)
                    },
                )
                .background(accent.copy(alpha = 0.22f))
                .border(
                    width = 1.dp,
                    color = accent.copy(alpha = 0.55f),
                    shape = if (ripple.isForward) {
                        RoundedCornerShape(topStart = 200.dp, bottomStart = 200.dp)
                    } else {
                        RoundedCornerShape(topEnd = 200.dp, bottomEnd = 200.dp)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (ripple.isForward) Icons.Filled.FastForward else Icons.Filled.FastRewind,
                    contentDescription = null,
                    tint = HoloWhite,
                    modifier = Modifier.size(34.dp),
                )
                Text(
                    text = "${if (ripple.isForward) "+" else "-"}${ripple.accumulatedSeconds}s",
                    style = MaterialTheme.typography.titleSmall,
                    color = HoloWhite,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun HoldFastForwardPill(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + scaleOut(targetScale = 0.85f),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(ObsidianVoid.copy(alpha = 0.88f))
                .border(1.2.dp, ElectricCyan, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Filled.FastForward, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
            Text(
                text = "2.0× SPEED",
                style = MaterialTheme.typography.labelMedium,
                color = CyanBright,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun FloatingUnlockButton(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianVoid.copy(alpha = 0.86f))
            .border(1.5.dp, ElectricCyan, RoundedCornerShape(14.dp))
            .clickable(onClick = onUnlock)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("player_unlock_button"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.LockOpen,
            contentDescription = "Unlock screen controls",
            tint = ElectricCyan,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = "LOCKED",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = HoloWhite,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun SpeedSelectorOverlay(
    currentSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.55f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .fillMaxWidth(0.82f)
                .clip(RoundedCornerShape(14.dp))
                .background(MidnightVault.copy(alpha = 0.96f))
                .border(1.3.dp, ElectricCyan, RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "PLAYBACK SPEED",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close speed picker", tint = HoloSilver)
                }
            }
            PLAYER_SPEED_OPTIONS.forEach { spd ->
                val selected = kotlin.math.abs(currentSpeed - spd) < 0.01f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) ElectricCyan.copy(alpha = 0.2f) else Color.Transparent)
                        .border(
                            width = if (selected) 1.dp else 0.5.dp,
                            color = if (selected) ElectricCyan else HairlineGlow.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable { onSelectSpeed(spd) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (spd == 1.0f) "1.0× (Normal)" else "${spd}×",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) CyanBright else HoloWhite,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                    if (selected) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun TrackSelectorOverlay(
    audioTracks: List<PlayerTrackOption>,
    subtitleTracks: List<PlayerTrackOption>,
    subtitlesDisabled: Boolean,
    onSelectTrack: (PlayerTrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(14.dp))
                .background(MidnightVault.copy(alpha = 0.97f))
                .border(1.3.dp, ShadowViolet, RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "AUDIO & SUBTITLES",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close track selector", tint = HoloSilver)
                }
            }

            // Audio Section
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Audiotrack, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Text("AUDIO TRACKS", style = MaterialTheme.typography.labelMedium, color = CyanBright, fontWeight = FontWeight.Bold)
            }
            if (audioTracks.isEmpty()) {
                Text("Default embedded audio stream active.", style = MaterialTheme.typography.bodySmall, color = HoloSilver)
            } else {
                audioTracks.forEach { track ->
                    TrackRowItem(track = track, onClick = { onSelectTrack(track) })
                }
            }

            HorizontalDivider(color = HairlineGlow.copy(alpha = 0.5f))

            // Subtitle Section
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Subtitles, contentDescription = null, tint = ShadowViolet, modifier = Modifier.size(18.dp))
                Text("SUBTITLES", style = MaterialTheme.typography.labelMedium, color = ShadowViolet, fontWeight = FontWeight.Bold)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (subtitlesDisabled) ShadowViolet.copy(alpha = 0.2f) else Color.Transparent)
                    .border(
                        width = if (subtitlesDisabled) 1.dp else 0.5.dp,
                        color = if (subtitlesDisabled) ShadowViolet else HairlineGlow.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                    )
                    .clickable(onClick = onDisableSubtitles)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Off / Disable Subtitles",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HoloWhite,
                )
                if (subtitlesDisabled) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = ShadowViolet, modifier = Modifier.size(18.dp))
                }
            }
            if (subtitleTracks.isEmpty()) {
                Text("No embedded subtitle tracks detected in this file.", style = MaterialTheme.typography.bodySmall, color = HoloSilver)
            } else {
                subtitleTracks.forEach { track ->
                    TrackRowItem(track = track, onClick = { onSelectTrack(track) })
                }
            }
        }
    }
}

@Composable
private fun TrackRowItem(
    track: PlayerTrackOption,
    onClick: () -> Unit,
) {
    val accent = if (track.trackType == C.TRACK_TYPE_AUDIO) ElectricCyan else ShadowViolet
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (track.isSelected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .border(
                width = if (track.isSelected) 1.dp else 0.5.dp,
                color = if (track.isSelected) accent else HairlineGlow.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.label,
                style = MaterialTheme.typography.bodyMedium,
                color = HoloWhite,
                fontWeight = if (track.isSelected) FontWeight.Bold else FontWeight.Normal,
            )
            track.language?.let {
                Text(it.uppercase(), style = MaterialTheme.typography.labelSmall, color = HoloSilver)
            }
        }
        if (track.isSelected) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
    }
}
