package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.audio.LocalSystemSound
import com.example.audio.SystemSound
import com.example.data.model.VaultFormatters
import com.example.data.model.VideoItem
import com.example.data.model.VideoTitleFormatter
import com.example.ui.components.RankBadge
import com.example.ui.components.ScanlineOverlay
import com.example.ui.components.accentColor
import com.example.ui.screens.player.DoubleTapRippleOverlay
import com.example.ui.screens.player.DoubleTapRippleState
import com.example.ui.screens.player.FloatingUnlockButton
import com.example.ui.screens.player.GestureHudOverlay
import com.example.ui.screens.player.GestureHudState
import com.example.ui.screens.player.GestureHudType
import com.example.ui.screens.player.HoldFastForwardPill
import com.example.ui.screens.player.PlayerFitMode
import com.example.ui.screens.player.PlayerTrackOption
import com.example.ui.screens.player.SpeedSelectorOverlay
import com.example.ui.screens.player.TrackSelectorOverlay
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.HoloWhite
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.SystemSuccess
import com.example.ui.theme.SystemWarning
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun extractTrackOptions(tracks: Tracks, trackType: @C.TrackType Int): List<PlayerTrackOption> {
    val result = mutableListOf<PlayerTrackOption>()
    tracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type != trackType) return@forEachIndexed
        for (i in 0 until group.length) {
            if (!group.isTrackSupported(i)) continue
            val fmt = group.getTrackFormat(i)
            val label = fmt.label?.takeIf { it.isNotBlank() }
                ?: fmt.language?.let { lang -> "Track ${result.size + 1} (${lang.uppercase()})" }
                ?: "Track ${result.size + 1}"
            result.add(
                PlayerTrackOption(
                    id = "${groupIdx}_$i",
                    label = label,
                    language = fmt.language,
                    isSelected = group.isTrackSelected(i),
                    trackType = trackType,
                    group = group.mediaTrackGroup,
                    trackIndex = i,
                ),
            )
        }
    }
    return result
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    video: VideoItem,
    scanlinesEnabled: Boolean,
    isInPipMode: Boolean,
    canNavigatePlaylist: Boolean,
    onBack: (Long) -> Unit,
    onPreviousVideo: (Long) -> Unit,
    onNextVideo: (Long) -> Unit,
    onShowInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val lifecycleOwner = LocalLifecycleOwner.current
    val sound = LocalSystemSound.current
    val scope = rememberCoroutineScope()

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlaying by remember(video.id) { mutableStateOf(true) }
    var isBuffering by remember(video.id) { mutableStateOf(!video.isMock) }
    var isMuted by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var isHolding2x by remember { mutableStateOf(false) }
    var positionMs by remember(video.id) { mutableLongStateOf(video.lastPositionMs) }
    var durationMs by remember(video.id) { mutableLongStateOf(video.durationMs.coerceAtLeast(1000L)) }
    var playbackError by remember(video.id) { mutableStateOf<String?>(null) }

    var fitModeIndex by remember { mutableIntStateOf(0) }
    val currentFitMode = PlayerFitMode.entries[fitModeIndex]
    var isLandscapeForced by remember { mutableStateOf(false) }
    var backgroundPlayEnabled by remember { mutableStateOf(false) }

    // Pinch-to-Zoom (up to 400%) & Pan
    var zoomScale by remember(video.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(video.id) { mutableStateOf(Offset.Zero) }

    // Overlays & Pickers
    var showSpeedPicker by remember { mutableStateOf(false) }
    var showTrackPicker by remember { mutableStateOf(false) }
    var gestureHud by remember { mutableStateOf<GestureHudState?>(null) }
    var doubleTapRipple by remember { mutableStateOf<DoubleTapRippleState?>(null) }
    var audioTracks by remember(video.id) { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var subtitleTracks by remember(video.id) { mutableStateOf<List<PlayerTrackOption>>(emptyList()) }
    var subtitlesDisabled by remember(video.id) { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }

    // Track brightness locally
    var brightness by remember {
        val winAttr = activity?.window?.attributes?.screenBrightness ?: -1f
        mutableFloatStateOf(if (winAttr in 0f..1f) winAttr else 0.65f)
    }

    val latestBackgroundPlay by rememberUpdatedState(backgroundPlayEnabled)
    val latestInPip by rememberUpdatedState(isInPipMode)
    val latestPlaybackSpeed by rememberUpdatedState(playbackSpeed)
    val latestPositionMs by rememberUpdatedState(positionMs)
    val latestDurationMs by rememberUpdatedState(durationMs)
    val latestZoom by rememberUpdatedState(zoomScale)
    val latestPan by rememberUpdatedState(panOffset)

    // ExoPlayer for all real local video formats (MP4, MKV, MOV, AVI, WEBM, FLV)
    val exoPlayer = remember(video.id, video.uriString) {
        if (video.isMock) null
        else {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.parse(video.uriString)))
                if (video.lastPositionMs > 1_000L) {
                    seekTo(video.lastPositionMs)
                }
                playWhenReady = true
                prepare()
            }
        }
    }

    // Lifecycle pause / Background Play awareness
    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (!latestBackgroundPlay && !latestInPip) {
                    exoPlayer?.pause()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Restore original screen orientation when exiting player
    DisposableEffect(activity) {
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onDispose {
            activity?.requestedOrientation = originalOrientation
        }
    }

    DisposableEffect(exoPlayer) {
        if (exoPlayer == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = (state == Player.STATE_BUFFERING)
                if (state == Player.STATE_READY) {
                    val d = exoPlayer.duration
                    if (d > 0L) durationMs = d
                    playbackError = null
                    audioTracks = extractTrackOptions(exoPlayer.currentTracks, C.TRACK_TYPE_AUDIO)
                    subtitleTracks = extractTrackOptions(exoPlayer.currentTracks, C.TRACK_TYPE_TEXT)
                } else if (state == Player.STATE_ENDED) {
                    isPlaying = false
                    positionMs = durationMs
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                audioTracks = extractTrackOptions(tracks, C.TRACK_TYPE_AUDIO)
                subtitleTracks = extractTrackOptions(tracks, C.TRACK_TYPE_TEXT)
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                playbackError = "This codec isn't supported natively (${error.errorCodeName}). Use External Player below."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    BackHandler {
        if (showSpeedPicker) {
            showSpeedPicker = false
        } else if (showTrackPicker) {
            showTrackPicker = false
        } else if (!isLocked) {
            onBack(exoPlayer?.currentPosition ?: positionMs)
        }
    }

    // Auto-hide controls after 4s of inactivity while playing
    LaunchedEffect(controlsVisible, isPlaying, interactionTick, showSpeedPicker, showTrackPicker, isLocked) {
        if (controlsVisible && isPlaying && !showSpeedPicker && !showTrackPicker && !isLocked) {
            delay(4_000L)
            controlsVisible = false
        }
    }

    // Position ticker
    LaunchedEffect(video.id, isPlaying, playbackSpeed, isHolding2x, exoPlayer) {
        val effSpeed = if (isHolding2x) 2.0f else playbackSpeed
        if (video.isMock) {
            while (isPlaying) {
                delay(250L)
                positionMs = (positionMs + (250f * effSpeed).toLong()).coerceAtMost(durationMs)
                if (positionMs >= durationMs) isPlaying = false
            }
        } else if (exoPlayer != null) {
            while (true) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val d = exoPlayer.duration
                if (d > 0L) durationMs = d
                delay(250L)
            }
        }
    }

    // Auto-clear double-tap ripple
    LaunchedEffect(doubleTapRipple?.token) {
        if (doubleTapRipple != null) {
            delay(650L)
            doubleTapRipple = null
        }
    }

    val seekByDelta: (Long) -> Unit = { deltaMs ->
        val base = exoPlayer?.currentPosition ?: latestPositionMs
        val target = (base + deltaMs).coerceIn(0L, latestDurationMs)
        positionMs = target
        exoPlayer?.seekTo(target)
    }

    val enterPipMode = {
        sound?.play(SystemSound.SELECT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                activity.enterPictureInPictureMode(params)
            }
        }
    }

    val toggleOrientation = {
        sound?.play(SystemSound.SELECT)
        isLandscapeForced = !isLandscapeForced
        activity?.requestedOrientation = if (isLandscapeForced) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    val openExternally = {
        sound?.play(SystemSound.SELECT)
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(video.uriString), "video/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Open Video With"))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("video_player_root"),
    ) {
        // Video Stage with Pinch-to-Zoom (up to 400%), Pan & Fit/Half Modes
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .fillMaxHeight(currentFitMode.stageHeightFraction)
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                },
            contentAlignment = Alignment.Center,
        ) {
            if (video.isMock) {
                SimulatedVideoStage(
                    video = video,
                    isPlaying = isPlaying,
                    scanlinesEnabled = scanlinesEnabled,
                )
            } else if (exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            player = exoPlayer
                            resizeMode = currentFitMode.resizeMode
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    update = { view ->
                        view.player = exoPlayer
                        view.resizeMode = currentFitMode.resizeMode
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Unified PLAYit-style Gesture Layer: Pinch-Zoom, Brightness, Volume, Horizontal Seek,
        // Double-Tap ±10s, Long-Press 2x Hold, and Single-Tap Controls Toggle
        if (!isInPipMode) {
            var pendingTapJob by remember { mutableStateOf<Job?>(null) }
            var lastTapTime by remember { mutableLongStateOf(0L) }
            var lastTapRight by remember { mutableStateOf(false) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked, video.id) {
                        if (isLocked) return@pointerInput
                        val touchSlop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startPos = down.position
                            val viewW = size.width.toFloat().coerceAtLeast(1f)
                            val viewH = size.height.toFloat().coerceAtLeast(1f)
                            var isMultiTouch = false
                            var dragMode = 0 // 0=undecided, 1=seek, 2=brightness, 3=volume, 4=pan
                            var totalDx = 0f
                            var totalDy = 0f
                            var holdTriggered = false
                            val seekStartMs = exoPlayer?.currentPosition ?: latestPositionMs
                            val brightnessStart = brightness
                            val maxVol = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
                            val startVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVol / 2)
                            var pendingSeekTarget = seekStartMs

                            val holdJob = scope.launch {
                                delay(400L)
                                if (dragMode == 0 && !isMultiTouch) {
                                    holdTriggered = true
                                    isHolding2x = true
                                    exoPlayer?.setPlaybackSpeed(2.0f)
                                }
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount == 0) break

                                if (pressedCount >= 2) {
                                    isMultiTouch = true
                                    holdJob.cancel()
                                    if (holdTriggered) {
                                        holdTriggered = false
                                        isHolding2x = false
                                        exoPlayer?.setPlaybackSpeed(latestPlaybackSpeed)
                                    }
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val nextZoom = (latestZoom * zoomChange).coerceIn(1f, 4f)
                                    zoomScale = nextZoom
                                    if (nextZoom <= 1.02f) {
                                        panOffset = Offset.Zero
                                    } else {
                                        val maxPanX = (viewW * (nextZoom - 1f)) * 0.5f
                                        val maxPanY = (viewH * (nextZoom - 1f)) * 0.5f
                                        panOffset = Offset(
                                            x = (latestPan.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                            y = (latestPan.y + panChange.y).coerceIn(-maxPanY, maxPanY),
                                        )
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    continue
                                }

                                val change = event.changes.firstOrNull() ?: continue
                                val delta = change.position - change.previousPosition
                                totalDx += delta.x
                                totalDy += delta.y

                                if (dragMode == 0 && !holdTriggered && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                                    holdJob.cancel()
                                    dragMode = when {
                                        latestZoom > 1.05f -> 4
                                        abs(totalDx) > abs(totalDy) -> 1
                                        startPos.x < viewW * 0.5f -> 2
                                        else -> 3
                                    }
                                }

                                when (dragMode) {
                                    1 -> { // Horizontal Seek Scrub
                                        val seekRangeMs = (latestDurationMs.coerceAtMost(180_000L)).coerceAtLeast(30_000L)
                                        val seekDeltaMs = ((totalDx / viewW) * seekRangeMs).toLong()
                                        pendingSeekTarget = (seekStartMs + seekDeltaMs).coerceIn(0L, latestDurationMs)
                                        gestureHud = GestureHudState(
                                            type = GestureHudType.SEEK,
                                            seekTargetMs = pendingSeekTarget,
                                            seekDeltaMs = pendingSeekTarget - seekStartMs,
                                        )
                                        change.consume()
                                    }
                                    2 -> { // Left Brightness Vertical Swipe
                                        val nextB = (brightnessStart - (totalDy / (viewH * 0.72f))).coerceIn(0.05f, 1f)
                                        brightness = nextB
                                        activity?.window?.let { win ->
                                            val lp = win.attributes
                                            lp.screenBrightness = nextB
                                            win.attributes = lp
                                        }
                                        gestureHud = GestureHudState(type = GestureHudType.BRIGHTNESS, fraction = nextB)
                                        change.consume()
                                    }
                                    3 -> { // Right Volume Vertical Swipe
                                        val startFrac = startVol.toFloat() / maxVol.toFloat()
                                        val nextFrac = (startFrac - (totalDy / (viewH * 0.72f))).coerceIn(0f, 1f)
                                        val targetVol = (nextFrac * maxVol).toInt().coerceIn(0, maxVol)
                                        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                        if (targetVol > 0 && isMuted) {
                                            isMuted = false
                                            exoPlayer?.volume = 1f
                                        }
                                        gestureHud = GestureHudState(type = GestureHudType.VOLUME, fraction = nextFrac)
                                        change.consume()
                                    }
                                    4 -> { // Pan when pinched-zoomed
                                        val maxPanX = (viewW * (latestZoom - 1f)) * 0.5f
                                        val maxPanY = (viewH * (latestZoom - 1f)) * 0.5f
                                        panOffset = Offset(
                                            x = (latestPan.x + delta.x).coerceIn(-maxPanX, maxPanX),
                                            y = (latestPan.y + delta.y).coerceIn(-maxPanY, maxPanY),
                                        )
                                        change.consume()
                                    }
                                }
                            }

                            holdJob.cancel()
                            if (holdTriggered) {
                                isHolding2x = false
                                exoPlayer?.setPlaybackSpeed(latestPlaybackSpeed)
                                return@awaitEachGesture
                            }
                            if (dragMode == 1) {
                                positionMs = pendingSeekTarget
                                exoPlayer?.seekTo(pendingSeekTarget)
                                gestureHud = null
                                return@awaitEachGesture
                            }
                            if (dragMode == 2 || dragMode == 3) {
                                scope.launch {
                                    delay(500L)
                                    gestureHud = null
                                }
                                return@awaitEachGesture
                            }
                            if (dragMode == 0 && !isMultiTouch) {
                                val now = System.currentTimeMillis()
                                val isRightSide = startPos.x >= viewW * 0.5f
                                if (now - lastTapTime < 260L && lastTapRight == isRightSide) {
                                    pendingTapJob?.cancel()
                                    lastTapTime = 0L
                                    val deltaMs = if (isRightSide) 10_000L else -10_000L
                                    seekByDelta(deltaMs)
                                    val prevSec = if (doubleTapRipple?.isForward == isRightSide) {
                                        doubleTapRipple?.accumulatedSeconds ?: 0
                                    } else 0
                                    doubleTapRipple = DoubleTapRippleState(
                                        isForward = isRightSide,
                                        accumulatedSeconds = prevSec + 10,
                                        token = System.nanoTime(),
                                    )
                                } else {
                                    lastTapTime = now
                                    lastTapRight = isRightSide
                                    pendingTapJob?.cancel()
                                    pendingTapJob = scope.launch {
                                        delay(240L)
                                        controlsVisible = !controlsVisible
                                        if (controlsVisible) interactionTick++
                                    }
                                }
                            }
                        }
                    },
            )
        }

        // Loading / Error States
        if (isBuffering && playbackError == null && !isInPipMode) {
            CircularProgressIndicator(
                color = ElectricCyan,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (playbackError != null && !isInPipMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid.copy(alpha = 0.94f))
                    .border(1.2.dp, ElectricCyan, RoundedCornerShape(12.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("[CODEC NOTICE]", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                Text(playbackError ?: "", style = MaterialTheme.typography.bodyMedium, color = HoloWhite)
                Button(
                    onClick = { openExternally() },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("OPEN IN EXTERNAL PLAYER", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Gesture Feedback Overlays
        DoubleTapRippleOverlay(ripple = doubleTapRipple)
        HoldFastForwardPill(
            visible = isHolding2x && !isInPipMode,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 14.dp),
        )
        GestureHudOverlay(
            hud = gestureHud,
            durationMs = durationMs,
            modifier = Modifier.align(Alignment.Center),
        )

        // Zoom Reset Pill when pinched > 105%
        if (zoomScale > 1.05f && !isLocked && !isInPipMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 64.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianVoid.copy(alpha = 0.85f))
                    .border(1.dp, ShadowViolet, RoundedCornerShape(50))
                    .clickable {
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = "ZOOM ${(zoomScale * 100f).toInt()}% • TAP RESET",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanBright,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Locked State: Hide everything except floating unlock padlock
        if (isLocked && !isInPipMode) {
            FloatingUnlockButton(
                onUnlock = {
                    sound?.play(SystemSound.SELECT)
                    isLocked = false
                    controlsVisible = true
                    interactionTick++
                },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 18.dp),
            )
        }

        // Full PLAYit-Style Controls Overlay (hidden when locked or in PiP)
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isInPipMode,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to ObsidianVoid.copy(alpha = 0.88f),
                            0.26f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1f to ObsidianVoid.copy(alpha = 0.94f),
                        ),
                    ),
            ) {
                // TOP BAR: Back, Title/Rank, Audio/Subs, PiP, External, Info
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { onBack(exoPlayer?.currentPosition ?: positionMs) },
                        modifier = Modifier.testTag("player_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to library", tint = HoloWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = VideoTitleFormatter.displayTitle(video),
                            style = MaterialTheme.typography.titleMedium,
                            color = HoloWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            RankBadge(rank = video.rank, compact = true)
                            Text(
                                text = if (video.isMock) {
                                    "SIMULATION • ${video.format.ext}"
                                } else {
                                    "${video.format.ext} • ${video.resolutionLabel}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (video.isMock) SystemWarning else CyanBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (backgroundPlayEnabled) {
                                Text(
                                    text = "• BG",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SystemSuccess,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            sound?.play(SystemSound.SELECT)
                            showTrackPicker = true
                        },
                        modifier = Modifier.testTag("player_tracks_button"),
                    ) {
                        Icon(Icons.Filled.Subtitles, contentDescription = "Audio and subtitle tracks", tint = ShadowViolet)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !video.isMock) {
                        IconButton(
                            onClick = { enterPipMode() },
                            modifier = Modifier.testTag("player_pip_button"),
                        ) {
                            Icon(Icons.Filled.PictureInPictureAlt, contentDescription = "Picture in picture", tint = ElectricCyan)
                        }
                    }
                    if (!video.isMock) {
                        IconButton(onClick = { openExternally() }) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open externally", tint = HoloSilver)
                        }
                    }
                    IconButton(
                        onClick = onShowInfo,
                        modifier = Modifier.testTag("player_info_button"),
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = "Video info", tint = ElectricCyan)
                    }
                }

                // LEFT SIDE: Screen Lock Button
                IconButton(
                    onClick = {
                        sound?.play(SystemSound.SELECT)
                        isLocked = true
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                        .clip(CircleShape)
                        .background(ObsidianVoid.copy(alpha = 0.65f))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.7f), CircleShape)
                        .testTag("player_lock_button"),
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = "Lock screen controls", tint = ElectricCyan)
                }

                // CENTER CONTROLS: Prev, -10s, Play/Pause, +10s, Next
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            sound?.play(SystemSound.SELECT)
                            onPreviousVideo(exoPlayer?.currentPosition ?: positionMs)
                        },
                        enabled = canNavigatePlaylist,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianVoid.copy(alpha = 0.55f))
                            .border(1.dp, HairlineGlow, CircleShape)
                            .testTag("player_prev_button"),
                    ) {
                        Icon(
                            Icons.Filled.SkipPrevious,
                            contentDescription = "Previous video",
                            tint = if (canNavigatePlaylist) HoloWhite else HoloSilver.copy(alpha = 0.4f),
                        )
                    }

                    IconButton(
                        onClick = {
                            sound?.play(SystemSound.SELECT)
                            seekByDelta(-10_000L)
                            interactionTick++
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid.copy(alpha = 0.62f))
                            .border(1.dp, ElectricCyan.copy(alpha = 0.65f), CircleShape)
                            .testTag("player_rewind_button"),
                    ) {
                        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10 seconds", tint = HoloWhite, modifier = Modifier.size(26.dp))
                    }

                    IconButton(
                        onClick = {
                            sound?.play(SystemSound.SELECT)
                            if (exoPlayer != null) {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            } else {
                                isPlaying = !isPlaying
                            }
                            interactionTick++
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(ElectricCyan.copy(alpha = 0.35f), ShadowViolet.copy(alpha = 0.35f)),
                                ),
                            )
                            .border(1.6.dp, ElectricCyan, CircleShape)
                            .testTag("player_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = HoloWhite,
                            modifier = Modifier.size(34.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            sound?.play(SystemSound.SELECT)
                            seekByDelta(10_000L)
                            interactionTick++
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(ObsidianVoid.copy(alpha = 0.62f))
                            .border(1.dp, ShadowViolet.copy(alpha = 0.65f), CircleShape)
                            .testTag("player_forward_button"),
                    ) {
                        Icon(Icons.Filled.Forward10, contentDescription = "Forward 10 seconds", tint = HoloWhite, modifier = Modifier.size(26.dp))
                    }

                    IconButton(
                        onClick = {
                            sound?.play(SystemSound.SELECT)
                            onNextVideo(exoPlayer?.currentPosition ?: positionMs)
                        },
                        enabled = canNavigatePlaylist,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianVoid.copy(alpha = 0.55f))
                            .border(1.dp, HairlineGlow, CircleShape)
                            .testTag("player_next_button"),
                    ) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = "Next video",
                            tint = if (canNavigatePlaylist) HoloWhite else HoloSilver.copy(alpha = 0.4f),
                        )
                    }
                }

                // BOTTOM BAR: Timestamps + Scrub Slider + PLAYit Utility Icons Strip
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = VaultFormatters.formatDuration(positionMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = VaultFormatters.formatDuration(durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = HoloSilver,
                        )
                    }
                    Slider(
                        value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                        onValueChange = { newValue ->
                            positionMs = newValue.toLong()
                            exoPlayer?.seekTo(newValue.toLong())
                            interactionTick++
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Speed picker button
                        PlayerUtilityPill(
                            icon = Icons.Filled.Speed,
                            label = "${playbackSpeed}×",
                            accent = ElectricCyan,
                            onClick = {
                                sound?.play(SystemSound.SELECT)
                                showSpeedPicker = true
                            },
                            testTag = "player_speed_button",
                        )
                        // Fit / Stretch / Crop / 100% / Half
                        PlayerUtilityPill(
                            icon = Icons.Filled.AspectRatio,
                            label = currentFitMode.label,
                            accent = ShadowViolet,
                            onClick = {
                                sound?.play(SystemSound.SELECT)
                                fitModeIndex = (fitModeIndex + 1) % PlayerFitMode.entries.size
                                zoomScale = 1f
                                panOffset = Offset.Zero
                                interactionTick++
                            },
                            testTag = "player_fit_button",
                        )
                        // Rotate Portrait / Landscape
                        PlayerUtilityPill(
                            icon = Icons.Filled.ScreenRotation,
                            label = if (isLandscapeForced) "LAND" else "PORT",
                            accent = CyanBright,
                            onClick = { toggleOrientation() },
                            testTag = "player_rotate_button",
                        )
                        // Background Play toggle
                        PlayerUtilityPill(
                            icon = Icons.Filled.Headphones,
                            label = if (backgroundPlayEnabled) "BG ON" else "BG PLAY",
                            accent = if (backgroundPlayEnabled) SystemSuccess else HoloSilver,
                            onClick = {
                                sound?.play(SystemSound.SELECT)
                                backgroundPlayEnabled = !backgroundPlayEnabled
                                interactionTick++
                            },
                            testTag = "player_bg_play_button",
                        )
                        // Mute toggle
                        PlayerUtilityPill(
                            icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            label = if (isMuted) "MUTED" else "AUDIO",
                            accent = if (isMuted) HoloSilver else ElectricCyan,
                            onClick = {
                                sound?.play(SystemSound.SELECT)
                                isMuted = !isMuted
                                exoPlayer?.volume = if (isMuted) 0f else 1f
                                interactionTick++
                            },
                            testTag = "player_mute_button",
                        )
                    }
                }
            }
        }

        // Speed Selector Modal
        if (showSpeedPicker) {
            SpeedSelectorOverlay(
                currentSpeed = playbackSpeed,
                onSelectSpeed = { spd ->
                    sound?.play(SystemSound.SELECT)
                    playbackSpeed = spd
                    exoPlayer?.setPlaybackSpeed(spd)
                    showSpeedPicker = false
                    interactionTick++
                },
                onDismiss = { showSpeedPicker = false },
            )
        }

        // Audio & Subtitle Track Selector Modal
        if (showTrackPicker) {
            TrackSelectorOverlay(
                audioTracks = audioTracks,
                subtitleTracks = subtitleTracks,
                subtitlesDisabled = subtitlesDisabled,
                onSelectTrack = { opt ->
                    sound?.play(SystemSound.SELECT)
                    val group = opt.group
                    if (exoPlayer != null && group != null) {
                        val builder = exoPlayer.trackSelectionParameters.buildUpon()
                        if (opt.trackType == C.TRACK_TYPE_TEXT) {
                            subtitlesDisabled = false
                            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        }
                        builder.setOverrideForType(TrackSelectionOverride(group, opt.trackIndex))
                        exoPlayer.trackSelectionParameters = builder.build()
                    }
                    showTrackPicker = false
                },
                onDisableSubtitles = {
                    sound?.play(SystemSound.SELECT)
                    subtitlesDisabled = true
                    exoPlayer?.let { p ->
                        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                    }
                    showTrackPicker = false
                },
                onDismiss = { showTrackPicker = false },
            )
        }
    }
}

@Composable
private fun PlayerUtilityPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianVoid.copy(alpha = 0.72f))
            .border(1.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = HoloWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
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
