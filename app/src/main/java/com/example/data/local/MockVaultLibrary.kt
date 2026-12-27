package com.example.data.local

import com.example.R
import com.example.data.model.VideoFormat
import com.example.data.model.VideoItem

/**
 * Provides clearly labeled Preview/Simulation video records for emulator/browser preview
 * environments where local storage contains no downloaded video files yet.
 */
object MockVaultLibrary {
    fun initialItems(nowMs: Long = System.currentTimeMillis()): List<VideoItem> = listOf(
        VideoItem(
            id = "mock_shadow_monarch_4k",
            title = "Shadow Monarch Awakening",
            fileName = "Shadow_Monarch_Awakening_4K_HDR.mkv",
            folderName = "S-Rank Raids",
            format = VideoFormat.MKV,
            uriString = "mock://shadow_monarch_awakening",
            mockDrawableRes = R.drawable.img_thumb_monarch_1798371663160,
            width = 3840,
            height = 2160,
            durationMs = 2_845_000L, // 47:25
            sizeBytes = 3_420_000_000L, // ~3.19 GB
            dateAddedMs = nowMs - 1_200_000L,
            lastPositionMs = 910_000L,
            isFavorite = true,
            isMock = true,
        ),
        VideoItem(
            id = "mock_double_dungeon_gate",
            title = "Double Dungeon Gate Breach",
            fileName = "Double_Dungeon_Gate_Breach_4K.mp4",
            folderName = "S-Rank Raids",
            format = VideoFormat.MP4,
            uriString = "mock://double_dungeon_gate",
            mockDrawableRes = R.drawable.img_vault_hero_1798371661170,
            width = 3840,
            height = 2160,
            durationMs = 1_512_000L, // 25:12
            sizeBytes = 2_180_000_000L, // ~2.03 GB
            dateAddedMs = nowMs - 4_600_000L,
            lastPositionMs = 0L,
            isFavorite = true,
            isMock = true,
        ),
        VideoItem(
            id = "mock_neo_kyoto_rain",
            title = "Neo-Kyoto Night Recon",
            fileName = "Neo_Kyoto_Night_Recon_1440p.mov",
            folderName = "Downloads",
            format = VideoFormat.MOV,
            uriString = "mock://neo_kyoto_recon",
            mockDrawableRes = R.drawable.img_thumb_raid_1798371662405,
            width = 2560,
            height = 1440,
            durationMs = 742_000L, // 12:22
            sizeBytes = 948_000_000L,
            dateAddedMs = nowMs - 18_000_000L,
            lastPositionMs = 215_000L,
            isFavorite = false,
            isMock = true,
        ),
        VideoItem(
            id = "mock_ice_cavern_expedition",
            title = "Frost Cavern Boss Run",
            fileName = "Frost_Cavern_Boss_Run_1080p.mp4",
            folderName = "Gate Captures",
            format = VideoFormat.MP4,
            uriString = "mock://frost_cavern_boss",
            mockDrawableRes = R.drawable.img_thumb_dungeon_1798371664376,
            width = 1920,
            height = 1080,
            durationMs = 1_108_000L, // 18:28
            sizeBytes = 512_000_000L,
            dateAddedMs = nowMs - 52_000_000L,
            lastPositionMs = 0L,
            isFavorite = false,
            isMock = true,
        ),
        VideoItem(
            id = "mock_midnight_intercept",
            title = "Midnight District Intercept",
            fileName = "Midnight_Intercept_720p.mkv",
            folderName = "Downloads",
            format = VideoFormat.MKV,
            uriString = "mock://midnight_intercept",
            mockDrawableRes = R.drawable.img_thumb_raid_1798371662405,
            width = 1280,
            height = 720,
            durationMs = 398_000L, // 06:38
            sizeBytes = 142_000_000L,
            dateAddedMs = nowMs - 140_000_000L,
            lastPositionMs = 190_000L,
            isFavorite = false,
            isMock = true,
        ),
        VideoItem(
            id = "mock_gate_briefing_sd",
            title = "Guild Briefing Tape 04",
            fileName = "Guild_Briefing_Tape_04.avi",
            folderName = "Archives",
            format = VideoFormat.AVI,
            uriString = "mock://guild_briefing_04",
            mockDrawableRes = R.drawable.img_vault_hero_1798371661170,
            width = 854,
            height = 480,
            durationMs = 264_000L, // 04:24
            sizeBytes = 46_000_000L,
            dateAddedMs = nowMs - 290_000_000L,
            lastPositionMs = 0L,
            isFavorite = false,
            isMock = true,
        ),
        VideoItem(
            id = "mock_training_clip",
            title = "E-Rank Calibration Clip",
            fileName = "Calibration_Clip_360p.mp4",
            folderName = "Archives",
            format = VideoFormat.MP4,
            uriString = "mock://calibration_clip",
            mockDrawableRes = R.drawable.img_thumb_dungeon_1798371664376,
            width = 640,
            height = 360,
            durationMs = 89_000L, // 01:29
            sizeBytes = 14_500_000L,
            dateAddedMs = nowMs - 510_000_000L,
            lastPositionMs = 0L,
            isFavorite = false,
            isMock = true,
        ),
    )

    private val simulatedDrops = listOf(
        Triple("Jeju Island Red Gate", VideoFormat.MKV, Pair(3840, 2160) to 2_890_000_000L),
        Triple("Igris Duel Cut", VideoFormat.MP4, Pair(2560, 1440) to 980_000_000L),
        Triple("Abyssal Subway Scout", VideoFormat.MOV, Pair(1920, 1080) to 410_000_000L),
        Triple("Demon Castle Floor 75", VideoFormat.MKV, Pair(1280, 720) to 168_000_000L),
        Triple("Hunter Exam Archive", VideoFormat.AVI, Pair(854, 480) to 38_000_000L),
    )

    private val drawables = listOf(
        R.drawable.img_thumb_monarch_1798371663160,
        R.drawable.img_vault_hero_1798371661170,
        R.drawable.img_thumb_raid_1798371662405,
        R.drawable.img_thumb_dungeon_1798371664376,
    )

    fun createSimulatedDownload(counter: Int): VideoItem {
        val template = simulatedDrops[counter % simulatedDrops.size]
        val title = "${template.first} #${counter + 1}"
        val format = template.second
        val (dims, size) = template.third
        val safeFile = "${title.replace(' ', '_').replace("#", "")}.${format.ext.lowercase()}"
        return VideoItem(
            id = "mock_drop_${System.currentTimeMillis()}_$counter",
            title = title,
            fileName = safeFile,
            folderName = if (dims.first >= 2560) "S-Rank Raids" else "Downloads",
            format = format,
            uriString = "mock://drop_$counter",
            mockDrawableRes = drawables[counter % drawables.size],
            width = dims.first,
            height = dims.second,
            durationMs = 420_000L + (counter % 5) * 185_000L,
            sizeBytes = size,
            dateAddedMs = System.currentTimeMillis(),
            lastPositionMs = 0L,
            isFavorite = false,
            isMock = true,
        )
    }
}
