package com.example.ui.screens.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.TrackGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout

@OptIn(UnstableApi::class)
enum class PlayerFitMode(
    val label: String,
    val resizeMode: Int,
    val stageScaleY: Float = 1f,
    val stageHeightFraction: Float = 1f,
) {
    FIT("FIT", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    STRETCH("STRETCH", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    CROP("CROP", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    ZOOM_100("100%", AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH),
    HALF("HALF", AspectRatioFrameLayout.RESIZE_MODE_FIT, stageHeightFraction = 0.56f),
}

val PLAYER_SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f)

data class PlayerTrackOption(
    val id: String,
    val label: String,
    val language: String?,
    val isSelected: Boolean,
    val trackType: @C.TrackType Int,
    val group: TrackGroup?,
    val trackIndex: Int,
)

enum class GestureHudType {
    BRIGHTNESS,
    VOLUME,
    SEEK,
}

data class GestureHudState(
    val type: GestureHudType,
    val fraction: Float = 0f,
    val seekTargetMs: Long = 0L,
    val seekDeltaMs: Long = 0L,
)

data class DoubleTapRippleState(
    val isForward: Boolean,
    val accumulatedSeconds: Int,
    val token: Long,
)
