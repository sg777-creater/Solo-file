package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.audio.LocalSystemSound
import com.example.audio.SystemSound
import com.example.data.model.SystemNotificationEvent
import com.example.data.model.VideoItem
import com.example.data.model.VideoRank
import com.example.ui.theme.CyanBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineGlow
import com.example.ui.theme.HoloSilver
import com.example.ui.theme.HoloWhite
import com.example.ui.theme.MidnightVault
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RankAViolet
import com.example.ui.theme.RankBCyan
import com.example.ui.theme.RankCSky
import com.example.ui.theme.RankDEmerald
import com.example.ui.theme.RankESlate
import com.example.ui.theme.RankSCrimson
import com.example.ui.theme.RankSGold
import com.example.ui.theme.ShadowViolet
import com.example.ui.theme.SlateGlass
import com.example.ui.theme.VioletDeep
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

fun VideoRank.accentColor(): Color = when (this) {
    VideoRank.S -> RankSGold
    VideoRank.A -> RankAViolet
    VideoRank.B -> RankBCyan
    VideoRank.C -> RankCSky
    VideoRank.D -> RankDEmerald
    VideoRank.E -> RankESlate
}

fun VideoRank.secondaryGlow(): Color = when (this) {
    VideoRank.S -> RankSCrimson
    VideoRank.A -> ElectricCyan
    VideoRank.B -> ShadowViolet
    VideoRank.C -> ElectricCyan
    VideoRank.D -> ElectricCyan
    VideoRank.E -> HairlineGlow
}

@Composable
fun ObsidianBackdrop(
    scanlinesEnabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Deep obsidian radial cyan/violet aura at top and lower edge
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricCyan.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.22f, size.height * 0.08f),
                    radius = size.width * 0.95f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(ShadowViolet.copy(alpha = 0.15f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.42f),
                    radius = size.width * 0.85f,
                ),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, ObsidianVoid.copy(alpha = 0.65f)),
                ),
            )
            // Subtle tactical blueprint grid lines
            val step = 42.dp.toPx()
            val gridColor = ElectricCyan.copy(alpha = 0.025f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }
        content()
        if (scanlinesEnabled) {
            ScanlineOverlay(modifier = Modifier.fillMaxSize(), intensity = 0.03f)
        }
    }
}

@Composable
fun ScanlineOverlay(
    modifier: Modifier = Modifier,
    intensity: Float = 0.055f,
    sweepingBar: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "scanline")
    val sweepY by transition.animateFloat(
        initialValue = -0.15f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweepY",
    )

    Canvas(modifier = modifier) {
        val spacing = 4.dp.toPx()
        var y = 0f
        val lineColor = ElectricCyan.copy(alpha = intensity)
        while (y < size.height) {
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += spacing
        }
        if (sweepingBar) {
            val barTop = sweepY * size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        ElectricCyan.copy(alpha = intensity * 1.9f),
                        Color.Transparent,
                    ),
                    startY = barTop - 18.dp.toPx(),
                    endY = barTop + 18.dp.toPx(),
                ),
                topLeft = Offset(0f, barTop - 18.dp.toPx()),
                size = Size(size.width, 36.dp.toPx()),
            )
        }
    }
}

/**
 * Signature Solo Leveling holographic card container with corner reticles and
 * electric cyan-violet lightning borders.
 */
@Composable
fun LightningBorderCard(
    modifier: Modifier = Modifier,
    primaryColor: Color = ElectricCyan,
    secondaryColor: Color = ShadowViolet,
    cornerRadius: Dp = 12.dp,
    surfaceColor: Color = MidnightVault.copy(alpha = 0.92f),
    animateLightning: Boolean = true,
    showReticles: Boolean = true,
    strokeWidth: Dp = 1.25.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val phase = if (animateLightning) {
        val transition = rememberInfiniteTransition(label = "lightning_card")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase",
        ).value
    } else 0f

    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else Modifier

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(surfaceColor, SlateGlass.copy(alpha = 0.78f)),
                ),
            )
            .then(clickModifier),
    ) {
        content()
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val radiusPx = cornerRadius.toPx()
            val inset = strokePx / 2f

            // Ambient outer electric rim
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.78f),
                        secondaryColor.copy(alpha = 0.58f),
                        primaryColor.copy(alpha = 0.42f),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                ),
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokePx, size.height - strokePx),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = strokePx),
            )

            // Animated subtle lightning crackle segments along top & bottom edges
            if (animateLightning) {
                val pulse = 0.35f + 0.55f * ((sin(phase) + 1f) * 0.5f)
                val arcColor = CyanBright.copy(alpha = pulse)
                val sparkWidth = 1.6.dp.toPx()
                val segLen = (size.width * 0.24f).coerceAtLeast(36f)
                val startX = ((phase / (2f * PI.toFloat())) * (size.width - segLen)).coerceIn(radiusPx, (size.width - segLen - radiusPx).coerceAtLeast(radiusPx))

                val topBolt = Path().apply {
                    moveTo(startX, inset + 1f)
                    lineTo(startX + segLen * 0.32f, inset + 4f)
                    lineTo(startX + segLen * 0.55f, inset - 1f)
                    lineTo(startX + segLen * 0.78f, inset + 3.5f)
                    lineTo(startX + segLen, inset + 1f)
                }
                drawPath(topBolt, color = arcColor, style = Stroke(width = sparkWidth, cap = StrokeCap.Round))

                val botStart = (size.width - startX - segLen).coerceIn(radiusPx, (size.width - segLen - radiusPx).coerceAtLeast(radiusPx))
                val botBolt = Path().apply {
                    moveTo(botStart, size.height - inset - 1f)
                    lineTo(botStart + segLen * 0.28f, size.height - inset - 4f)
                    lineTo(botStart + segLen * 0.62f, size.height - inset + 1f)
                    lineTo(botStart + segLen, size.height - inset - 1f)
                }
                drawPath(
                    botBolt,
                    color = secondaryColor.copy(alpha = pulse * 0.9f),
                    style = Stroke(width = sparkWidth, cap = StrokeCap.Round),
                )
            }

            if (showReticles) {
                val rLen = 10.dp.toPx()
                val rStroke = 2.dp.toPx()
                // Top-left reticle
                drawLine(primaryColor, Offset(1f, rLen), Offset(1f, 1f), strokeWidth = rStroke, cap = StrokeCap.Square)
                drawLine(primaryColor, Offset(1f, 1f), Offset(rLen, 1f), strokeWidth = rStroke, cap = StrokeCap.Square)
                // Top-right reticle
                drawLine(secondaryColor, Offset(size.width - rLen, 1f), Offset(size.width - 1f, 1f), strokeWidth = rStroke, cap = StrokeCap.Square)
                drawLine(secondaryColor, Offset(size.width - 1f, 1f), Offset(size.width - 1f, rLen), strokeWidth = rStroke, cap = StrokeCap.Square)
                // Bottom-left reticle
                drawLine(secondaryColor, Offset(1f, size.height - rLen), Offset(1f, size.height - 1f), strokeWidth = rStroke, cap = StrokeCap.Square)
                drawLine(secondaryColor, Offset(1f, size.height - 1f), Offset(rLen, size.height - 1f), strokeWidth = rStroke, cap = StrokeCap.Square)
                // Bottom-right reticle
                drawLine(primaryColor, Offset(size.width - rLen, size.height - 1f), Offset(size.width - 1f, size.height - 1f), strokeWidth = rStroke, cap = StrokeCap.Square)
                drawLine(primaryColor, Offset(size.width - 1f, size.height - rLen), Offset(size.width - 1f, size.height - 1f), strokeWidth = rStroke, cap = StrokeCap.Square)
            }
        }
    }
}

@Composable
fun RankBadge(
    rank: VideoRank,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val accent = rank.accentColor()
    val secondary = rank.secondaryGlow()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 4.dp else 6.dp))
            .background(
                brush = Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.24f), secondary.copy(alpha = 0.16f)),
                ),
            )
            .border(
                width = 1.dp,
                color = accent.copy(alpha = 0.85f),
                shape = RoundedCornerShape(if (compact) 4.dp else 6.dp),
            )
            .padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (compact) "${rank.code}-RANK" else rank.label,
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun VideoThumbnail(
    video: VideoItem,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    isNew: Boolean = false,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val isInspection = LocalInspectionMode.current

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(MidnightVault, VioletDeep.copy(alpha = 0.35f), ElectricCyan.copy(alpha = 0.2f)),
                ),
            )
            .border(0.75.dp, video.rank.accentColor().copy(alpha = 0.45f), shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            video.thumbnailPath != null && File(video.thumbnailPath).exists() -> {
                AsyncImage(
                    model = File(video.thumbnailPath),
                    contentDescription = "Thumbnail for ${video.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            video.mockDrawableRes != null -> {
                val previewPainter = if (isInspection) painterResource(video.mockDrawableRes) else null
                AsyncImage(
                    model = video.mockDrawableRes,
                    contentDescription = "Preview art for ${video.title}",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Filled.Movie,
                    contentDescription = null,
                    tint = ElectricCyan.copy(alpha = 0.7f),
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        // Bottom subtle vignette for duration/format readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to ObsidianVoid.copy(alpha = 0.85f),
                    ),
                ),
        )

        // Format + optional NEW badge top-left
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(ObsidianVoid.copy(alpha = 0.80f))
                    .border(0.5.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    text = video.format.ext,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = CyanBright,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (isNew) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(listOf(ShadowViolet, ElectricCyan)),
                        )
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "NEW",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = ObsidianVoid,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }

        // Resume percentage badge bottom-left when partially watched
        if (video.isResumable) {
            val pct = (video.progressFraction * 100f).toInt().coerceIn(1, 99)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 5.dp, bottom = 7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ObsidianVoid.copy(alpha = 0.86f))
                    .border(0.5.dp, ShadowViolet.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = CyanBright,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Glowing Resume Playback progress bar along bottom edge
        if (video.progressFraction > 0.02f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(ObsidianVoid.copy(alpha = 0.72f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(video.progressFraction)
                        .height(3.5.dp)
                        .background(
                            Brush.horizontalGradient(listOf(ElectricCyan, ShadowViolet)),
                        ),
                )
            }
        }
    }
}

private fun VideoRank?.xpRewardLabel(): String = when (this) {
    VideoRank.S -> "+500 MONARCH XP  •  S-RANK ARTIFACT"
    VideoRank.A -> "+280 COMMANDER XP  •  A-RANK ARTIFACT"
    VideoRank.B -> "+160 ELITE XP  •  B-RANK ARTIFACT"
    VideoRank.C -> "+95 VANGUARD XP  •  C-RANK ARTIFACT"
    VideoRank.D -> "+50 HUNTER XP  •  D-RANK ARTIFACT"
    VideoRank.E -> "+25 AWAKENED XP  •  E-RANK ARTIFACT"
    null -> "+10 VAULT XP  •  SYSTEM SYNC"
}

/**
 * Full-screen vertical Solo Leveling [SYSTEM NOTIFICATION] modal featuring:
 * - Dark stormy/misty backdrop with pulsing violet-indigo haze
 * - Thick electric violet-indigo lightning frame with flickering plasma arcs on ALL 4 sides
 * - QUEST INFO header badge and glowing `!` icon box
 * - Subtle CRT/scanline glass overlay
 * - Staggered reveal (header -> status/headline -> typewriter detail -> reward/XP line)
 * - Hold Drone audio while visible + high-voltage Closing Snap/Zap on dismiss
 */
@Composable
fun SystemNotificationPopup(
    event: SystemNotificationEvent?,
    lightningFxEnabled: Boolean,
    scanlinesEnabled: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sound = LocalSystemSound.current
    var revealStage by remember(event?.id) { mutableIntStateOf(0) }
    var typedText by remember(event?.id) { mutableStateOf("") }
    var progress by remember(event?.id) { mutableStateOf(1f) }
    var flickerTick by remember { mutableIntStateOf(0) }

    val triggerDismiss = {
        sound?.stopHoldDrone()
        sound?.play(SystemSound.DISMISS_ZAP, bypassCooldown = true)
        onDismiss()
    }

    LaunchedEffect(event?.id, lightningFxEnabled) {
        if (event != null && lightningFxEnabled) {
            while (true) {
                flickerTick = (flickerTick + 1) % 997
                delay(72L)
            }
        }
    }

    LaunchedEffect(event?.id) {
        if (event == null) {
            sound?.stopHoldDrone()
            return@LaunchedEffect
        }
        revealStage = 1
        typedText = ""
        progress = 1f
        sound?.startHoldDrone(maxDurationMs = 12_300L)

        // Stage 2: Status / headline line fade-in
        delay(220L)
        revealStage = 2

        // Stage 3: Typewriter detail line
        delay(180L)
        revealStage = 3
        val full = event.message
        val stepDelay = if (full.length > 55) 14L else 20L
        for (i in 1..full.length) {
            typedText = full.substring(0, i)
            delay(stepDelay)
        }

        // Stage 4: Reward / XP line reveal
        delay(180L)
        revealStage = 4

        // Hold cleanly while ambient drone plays underneath
        val holdSteps = 52
        val holdTotalMs = 6800L
        for (step in holdSteps downTo 0) {
            progress = step.toFloat() / holdSteps.toFloat()
            delay(holdTotalMs / holdSteps)
        }
        triggerDismiss()
    }

    DisposableEffect(event?.id) {
        onDispose {
            if (event != null) {
                sound?.stopHoldDrone()
            }
        }
    }

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(220)) + scaleIn(
            initialScale = 0.88f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        ),
        exit = fadeOut(tween(180)),
        modifier = modifier.fillMaxSize(),
    ) {
        if (event != null) {
            val indigoCore = Color(0xFF6366F1)
            val violetGlow = Color(0xFFA855F7)
            val plasmaWhite = Color(0xFFF3E8FF)
            val stormBg = Color(0xE804020B)
            val rankAccent = event.rank?.accentColor() ?: violetGlow

            val stormPulseTransition = rememberInfiniteTransition(label = "storm_backdrop")
            val stormBreath by stormPulseTransition.animateFloat(
                initialValue = 0.22f,
                targetValue = 0.42f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2200, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "stormBreath",
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(stormBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = triggerDismiss,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // Dark stormy / misty radial violet-indigo cloud backdrop
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(violetGlow.copy(alpha = stormBreath * 0.75f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.46f),
                            radius = size.width * 0.85f,
                        ),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(indigoCore.copy(alpha = stormBreath * 0.6f), Color.Transparent),
                            center = Offset(size.width * 0.18f, size.height * 0.26f),
                            radius = size.width * 0.68f,
                        ),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(indigoCore.copy(alpha = stormBreath * 0.55f), Color.Transparent),
                            center = Offset(size.width * 0.82f, size.height * 0.72f),
                            radius = size.width * 0.72f,
                        ),
                    )
                }

                // Vertical holographic [SYSTEM NOTIFICATION] card with 4-side plasma lightning frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.90f)
                        .widthIn(max = 376.dp)
                        .padding(14.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { /* consume clicks inside card body */ },
                        )
                        .testTag("system_notification_popup"),
                ) {
                    // Inner glass card surface
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xF50B0A1F),
                                        Color(0xF2120E2E),
                                        Color(0xF6070818),
                                    ),
                                ),
                            ),
                    ) {
                        if (scanlinesEnabled) {
                            ScanlineOverlay(
                                modifier = Modifier.matchParentSize(),
                                intensity = 0.085f,
                                sweepingBar = true,
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Top close button row + QUEST INFO badge
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(indigoCore.copy(alpha = 0.24f))
                                        .border(1.2.dp, violetGlow.copy(alpha = 0.9f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "QUEST INFO",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = plasmaWhite,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.6.sp,
                                    )
                                }
                                IconButton(
                                    onClick = triggerDismiss,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .testTag("dismiss_notification_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Dismiss notification",
                                        tint = plasmaWhite.copy(alpha = 0.85f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Glowing `!` icon box + [SYSTEM NOTIFICATION] header
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(violetGlow.copy(alpha = 0.14f))
                                    .border(1.dp, indigoCore.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            Brush.linearGradient(listOf(indigoCore, violetGlow)),
                                        )
                                        .border(1.5.dp, plasmaWhite.copy(alpha = 0.9f), RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PriorityHigh,
                                        contentDescription = "System alert icon",
                                        tint = plasmaWhite,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "[SYSTEM NOTIFICATION]",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = plasmaWhite,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp,
                                    )
                                    Text(
                                        text = event.type.prefix,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(
                                color = violetGlow.copy(alpha = 0.45f),
                                thickness = 1.dp,
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            // Staggered Line 2: Status / Headline
                            AnimatedVisibility(
                                visible = revealStage >= 2,
                                enter = fadeIn(tween(240)) + slideInVertically { it / 3 },
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    event.rank?.let {
                                        RankBadge(rank = it, compact = false)
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    Text(
                                        text = event.headline,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = plasmaWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Staggered Line 3: Typewriter detail message
                            AnimatedVisibility(
                                visible = revealStage >= 3,
                                enter = fadeIn(tween(180)),
                            ) {
                                Text(
                                    text = typedText + if (typedText.length < event.message.length) "▌" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CyanBright.copy(alpha = 0.94f),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Staggered Line 4: Reward / XP line
                            AnimatedVisibility(
                                visible = revealStage >= 4,
                                enter = fadeIn(tween(260)) + slideInVertically { it / 2 },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(rankAccent.copy(alpha = 0.14f))
                                        .border(1.dp, rankAccent.copy(alpha = 0.78f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = rankAccent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "REWARD: ${event.rank.xpRewardLabel()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = rankAccent,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Auto-dismiss progress drain bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(ObsidianVoid.copy(alpha = 0.8f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress)
                                        .height(3.dp)
                                        .background(
                                            Brush.horizontalGradient(listOf(indigoCore, violetGlow, ElectricCyan)),
                                        ),
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = triggerDismiss,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = indigoCore,
                                    contentColor = plasmaWhite,
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .border(1.dp, plasmaWhite.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                    .testTag("acknowledge_notification_button"),
                            ) {
                                Text(
                                    text = "ACKNOWLEDGE",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.6.sp,
                                )
                            }
                        }
                    }

                    // Thick electric violet-indigo plasma lightning wrapping ALL 4 sides
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val r = 10.dp.toPx()

                        // Wide glowing outer plasma frame halo
                        drawRoundRect(
                            color = indigoCore.copy(alpha = 0.36f),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(width = 14.dp.toPx()),
                        )
                        drawRoundRect(
                            brush = Brush.linearGradient(listOf(violetGlow, indigoCore, violetGlow)),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(width = 4.5.dp.toPx()),
                        )
                        drawRoundRect(
                            color = plasmaWhite.copy(alpha = 0.88f),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(width = 1.4.dp.toPx()),
                        )

                        // Deterministic pseudo-random jitter for crackling plasma bolts along all 4 edges
                        val tick = if (lightningFxEnabled) flickerTick else 0
                        fun jitter(seed: Int, ampPx: Float): Float {
                            var x = (seed * 374761393 + tick * 668265263)
                            x = (x xor (x ushr 13)) * 1274126177
                            x = x xor (x ushr 16)
                            val n = ((x and 0xFFFF).toFloat() / 32768f) - 1f
                            return n * ampPx
                        }

                        fun drawPlasmaEdge(start: Offset, end: Offset, normal: Offset, seedBase: Int, segs: Int) {
                            val haloPath = Path()
                            val midPath = Path()
                            val corePath = Path()
                            for (i in 0..segs) {
                                val t = i.toFloat() / segs.toFloat()
                                val taper = if (i == 0 || i == segs) 0f else 1f
                                val off = jitter(seedBase + i * 19, 8.dp.toPx()) * taper
                                val p = Offset(
                                    x = start.x + (end.x - start.x) * t + normal.x * off,
                                    y = start.y + (end.y - start.y) * t + normal.y * off,
                                )
                                if (i == 0) {
                                    haloPath.moveTo(p.x, p.y)
                                    midPath.moveTo(p.x, p.y)
                                    corePath.moveTo(p.x, p.y)
                                } else {
                                    haloPath.lineTo(p.x, p.y)
                                    midPath.lineTo(p.x, p.y)
                                    corePath.lineTo(p.x, p.y)
                                }
                            }
                            drawPath(
                                haloPath,
                                color = violetGlow.copy(alpha = 0.42f),
                                style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                            drawPath(
                                midPath,
                                color = indigoCore.copy(alpha = 0.92f),
                                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                            drawPath(
                                corePath,
                                color = plasmaWhite.copy(alpha = 0.96f),
                                style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }

                        drawPlasmaEdge(Offset(0f, 0f), Offset(w, 0f), Offset(0f, 1f), 101, 14)
                        drawPlasmaEdge(Offset(w, 0f), Offset(w, h), Offset(-1f, 0f), 202, 18)
                        drawPlasmaEdge(Offset(w, h), Offset(0f, h), Offset(0f, -1f), 303, 14)
                        drawPlasmaEdge(Offset(0f, h), Offset(0f, 0f), Offset(1f, 0f), 404, 18)
                    }
                }
            }
        }
    }
}
