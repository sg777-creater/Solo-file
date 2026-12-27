package com.example.ui.screens

import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.audio.LocalSystemSound
import com.example.audio.SystemSound
import com.example.data.model.VaultFormatters
import com.example.data.model.VideoItem
import com.example.ui.components.RankBadge
import com.example.ui.components.ScanlineOverlay
import com.example.ui.components.accentColor
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.HoloWhite
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.SystemWarning
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun VideoPlayerScreen(
    video: VideoItem,
    scanlinesEnabled: Boolean,
    onBack: (Long) -> Unit,
    onShowInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember(video.id) { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var positionMs by remember(video.id) { mutableLongStateOf(video.lastPositionMs) }
    var durationMs by remember(video.id) { mutableLongStateOf(video.durationMs.coerceAtLeast(1000L)) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    val sound = LocalSystemSound.current

    val speedOptions = remember { listOf(0.5f, 1f, 1.25f, 1.5f, 2f) }

    BackHandler {
        onBack(positionMs)
    }

    // Simulated clock for Preview/Mock videos
    LaunchedEffect(video.id, isPlaying, playbackSpeed) {
        if (video.isMock && isPlaying) {
            while (true) {
                delay(250L)
                positionMs = (positionMs + (250f * playbackSpeed).toLong()).coerceAtMost(durationMs)
                if (positionMs >= durationMs) {
                    isPlaying = false
                }
            }
        }
    }

    // Poll real VideoView position
    LaunchedEffect(video.id, isPlaying) {
        if (!video.isMock) {
            while (true) {
                val vv = videoViewRef
                if (vv != null && vv.isPlaying) {
                    positionMs = vv.currentPosition.toLong()
                    if (vv.duration > 0) durationMs = vv.duration.toLong()
                }
                delay(300L)
            }
        }
    }

    DisposableEffect(video.id) {
        onDispose {
            onBack(positionMs)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { controlsVisible = !controlsVisible },
    ) {
        if (video.isMock) {
            SimulatedVideoStage(
                video = video,
                isPlaying = isPlaying,
                scanlinesEnabled = scanlinesEnabled,
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(video.uriString))
                        setOnPreparedListener { mp ->
                            mediaPlayerRef = mp
                            durationMs = mp.duration.toLong().coerceAtLeast(1000L)
                            val vol = if (isMuted) 0f else 1f
                            mp.setVolume(vol, vol)
                            if (video.lastPositionMs > 1000L && video.lastPositionMs < durationMs - 2000L) {
                                seekTo(video.lastPositionMs.toInt())
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                runCatching { mp.playbackParams = PlaybackParams().setSpeed(playbackSpeed) }
                            }
                            start()
                            isPlaying = true
                        }
                        setOnCompletionListener {
                            isPlaying = false
                            positionMs = durationMs
                        }
                        setOnErrorListener { _, _, _ ->
                            playbackError = "Codec unsupported by system VideoView for this container."
                            isPlaying = false
                            true
                        }
                        videoViewRef = this
                    }
                },
                update = { vv ->
                    videoViewRef = vv
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (playbackError != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid.copy(alpha = 0.9f))
                    .border(1.dp, ElectricCyan, RoundedCornerShape(12.dp))
                    .padding(18.dp),
            ) {
                Text(playbackError ?: "", style = MaterialTheme.typography.bodyMedium, color = HoloWhite)
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to ObsidianVoid.copy(alpha = 0.85f),
                            0.25f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1f to ObsidianVoid.copy(alpha = 0.92f),
                        ),
                    ),
            ) {
                // Top Control Bar
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { onBack(positionMs) },
                        modifier = Modifier.testTag("player_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to library",
                            tint = HoloWhite,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RankBadge(rank = video.rank, compact = true)
                            if (video.isMock) {
                                Text(
                                    text = "SIMULATION STREAM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SystemWarning,
                                )
                            } else {
                                Text(
                                    text = "${video.format.ext} • ${video.resolutionLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanBright,
                                )
                            }
                        }
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = HoloWhite,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onShowInfo,
                        modifier = Modifier.testTag("player_info_button"),
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = "Inspect video telemetry", tint = ElectricCyan)
                    }
                }

                // Center Play / Seek Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            sound?.play(SystemSound.SELECT)
                            val target = (positionMs - 10_000L).coerceAtLeast(0L)
                            positionMs = target
                            videoViewRef?.seekTo(target.toInt())
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid.copy(alpha = 0.6f))
                            .border(1.dp, ElectricCyan.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10 seconds", tint = HoloWhite, modifier = Modifier.size(28.dp))
                    }

                    IconButton(
                        onClick = {
                            sound?.play(SystemSound.SELECT)
                            isPlaying = !isPlaying
                            if (!video.isMock) {
                                if (isPlaying) videoViewRef?.start() else videoViewRef?.pause()
                            }
                        },
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(ElectricCyan.copy(alpha = 0.35f), ShadowViolet.copy(alpha = 0.35f)),
                                ),
                            )
                            .border(1.5.dp, ElectricCyan, CircleShape)
                            .testTag("player_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = HoloWhite,
                            modifier = Modifier.size(36.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            sound?.play(SystemSound.SELECT)
                            val target = (positionMs + 10_000L).coerceAtMost(durationMs)
                            positionMs = target
                            videoViewRef?.seekTo(target.toInt())
                        },
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid.copy(alpha = 0.6f))
                            .border(1.dp, ShadowViolet.copy(alpha = 0.6f), CircleShape),
                    ) {
                        Icon(Icons.Filled.Forward10, contentDescription = "Forward 10 seconds", tint = HoloWhite, modifier = Modifier.size(28.dp))
                    }
                }

                // Bottom Scrub & Speed Bar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Slider(
                        value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                        onValueChange = { newValue ->
                            positionMs = newValue.toLong()
                            if (!video.isMock) videoViewRef?.seekTo(newValue.toInt())
                        },
                        valueRange = 0f..durationMs.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricCyan,
                            activeTrackColor = ElectricCyan,
                            inactiveTrackColor = HairlineGlow,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_seek_slider"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${VaultFormatters.formatDuration(positionMs)} / ${VaultFormatters.formatDuration(durationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = HoloWhite,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ObsidianVoid.copy(alpha = 0.7f))
                                    .border(1.dp, ElectricCyan.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                    .clickable {
                                        sound?.play(SystemSound.SELECT)
                                        val nextIdx = (speedOptions.indexOf(playbackSpeed) + 1) % speedOptions.size
                                        playbackSpeed = speedOptions[nextIdx]
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                            runCatching {
                                                mediaPlayerRef?.playbackParams =
                                                    PlaybackParams().setSpeed(playbackSpeed)
                                            }
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("player_speed_button"),
                            ) {
                                Text(
                                    text = "${playbackSpeed}×",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            IconButton(
                                onClick = {
                                    sound?.play(SystemSound.SELECT)
                                    isMuted = !isMuted
                                    val vol = if (isMuted) 0f else 1f
                                    runCatching { mediaPlayerRef?.setVolume(vol, vol) }
                                },
                                modifier = Modifier.testTag("player_mute_button"),
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isMuted) "Unmute video" else "Mute video",
                                    tint = if (isMuted) HoloSilver else ElectricCyan,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimulatedVideoStage(
    video: VideoItem,
    isPlaying: Boolean,
    scanlinesEnabled: Boolean,
) {
    val isInspection = LocalInspectionMode.current
    val transition = rememberInfiniteTransition(label = "sim_player")
    val zoom by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "zoom",
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave",
    )
    val accent = video.rank.accentColor()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (video.mockDrawableRes != null) {
            val preview = if (isInspection) painterResource(video.mockDrawableRes) else null
            AsyncImage(
                model = video.mockDrawableRes,
                contentDescription = video.title,
                placeholder = preview,
                error = preview,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = if (isPlaying) zoom else 1.02f
                        scaleX = s
                        scaleY = s
                    },
            )
        }
        if (scanlinesEnabled) {
            ScanlineOverlay(modifier = Modifier.fillMaxSize(), intensity = 0.055f, sweepingBar = isPlaying)
        }
        // Subtle live holographic equalizer waveform at bottom
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(140.dp)
                .padding(bottom = 96.dp, start = 24.dp, end = 24.dp),
        ) {
            val barCount = 32
            val step = size.width / barCount
            for (i in 0 until barCount) {
                val amp = if (isPlaying) {
                    (0.25f + 0.65f * ((sin(wavePhase + i * 0.45f) + 1f) * 0.5f))
                } else 0.12f
                val h = size.height * 0.55f * amp
                val x = i * step + step * 0.5f
                drawLine(
                    color = accent.copy(alpha = 0.55f),
                    start = Offset(x, size.height - h),
                    end = Offset(x, size.height),
                    strokeWidth = (step * 0.42f).coerceAtLeast(3f),
                )
            }
        }
    }
}
