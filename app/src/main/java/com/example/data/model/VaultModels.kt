package com.example.data.model

import androidx.annotation.DrawableRes
import java.util.Locale
import kotlin.math.max

enum class VideoRank(
    val code: String,
    val label: String,
    val weight: Int,
    val auraTitle: String,
) {
    S("S", "S-RANK", 6, "MONARCH"),
    A("A", "A-RANK", 5, "COMMANDER"),
    B("B", "B-RANK", 4, "ELITE"),
    C("C", "C-RANK", 3, "VANGUARD"),
    D("D", "D-RANK", 2, "HUNTER"),
    E("E", "E-RANK", 1, "AWAKENED");

    companion object {
        fun calculate(width: Int, height: Int, sizeBytes: Long): VideoRank {
            val longSide = max(width, height)
            val shortSide = minOf(width, height)
            val mb = sizeBytes / (1024.0 * 1024.0)
            return when {
                shortSide >= 2160 || longSide >= 3840 || mb >= 2048 -> S
                shortSide >= 1440 || longSide >= 2560 || mb >= 750 -> A
                shortSide >= 1080 || longSide >= 1920 || mb >= 250 -> B
                shortSide >= 720 || longSide >= 1280 || mb >= 90 -> C
                shortSide >= 480 || longSide >= 854 || mb >= 30 -> D
                else -> E
            }
        }

        fun fromCode(code: String): VideoRank = entries.firstOrNull { it.code == code } ?: E
    }
}

enum class VideoFormat(val ext: String) {
    MP4("MP4"),
    MKV("MKV"),
    MOV("MOV"),
    AVI("AVI"),
    WEBM("WEBM"),
    FLV("FLV");

    companion object {
        val supportedExtensions = setOf("mp4", "mkv", "mov", "avi", "webm", "flv")

        fun fromFileNameOrMime(fileName: String, mimeType: String?): VideoFormat {
            val lower = fileName.lowercase(Locale.ROOT)
            return when {
                lower.endsWith(".mkv") || mimeType?.contains("matroska") == true -> MKV
                lower.endsWith(".mov") || mimeType?.contains("quicktime") == true -> MOV
                lower.endsWith(".avi") || mimeType?.contains("x-msvideo") == true -> AVI
                lower.endsWith(".webm") || mimeType?.contains("webm") == true -> WEBM
                lower.endsWith(".flv") || mimeType?.contains("x-flv") == true -> FLV
                else -> MP4
            }
        }
    }
}

enum class NotificationType(val prefix: String) {
    ACQUIRED("NEW VIDEO ACQUIRED"),
    DETECTED("NEW VIDEO DETECTED"),
    OPENED("GATE STREAM OPENED"),
    RENAMED("ARTIFACT RENAMED"),
    DELETED("SHADOW EXTRACTED"),
    DOWNLOADED("DOWNLOAD ACQUIRED"),
    SCAN("VAULT SCAN COMPLETE"),
    SYSTEM("SYSTEM PROTOCOL"),
}

enum class LibraryViewTab(val label: String) {
    ALL("ALL VIDEOS"),
    RECENT("RECENT"),
    FOLDERS("FOLDERS"),
    RESUME("RESUME"),
}

enum class SortMode(val label: String) {
    DATE_DESC("RECENT"),
    RANK_DESC("RANK"),
    SIZE_DESC("SIZE"),
    DURATION_DESC("DURATION"),
    NAME_ASC("NAME"),
}

enum class ViewMode {
    GRID,
    LIST,
}

data class VideoItem(
    val id: String,
    val title: String,
    val fileName: String,
    val folderName: String,
    val format: VideoFormat,
    val uriString: String,
    val thumbnailPath: String? = null,
    @DrawableRes val mockDrawableRes: Int? = null,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedMs: Long,
    val lastPositionMs: Long = 0L,
    val isFavorite: Boolean = false,
    val isMock: Boolean = false,
    val customRank: VideoRank? = null,
) {
    val rank: VideoRank
        get() = customRank ?: VideoRank.calculate(width, height, sizeBytes)

    val resolutionLabel: String
        get() {
            if (width <= 0 || height <= 0) return "SD"
            val short = minOf(width, height)
            val long = max(width, height)
            return when {
                short >= 2160 || long >= 3840 -> "4K UHD"
                short >= 1440 || long >= 2560 -> "2K QHD"
                short >= 1080 || long >= 1920 -> "1080p"
                short >= 720 || long >= 1280 -> "720p"
                short >= 480 || long >= 854 -> "480p"
                else -> "${width}×${height}"
            }
        }

    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val isResumable: Boolean
        get() = progressFraction in 0.02f..0.96f

    val isRecentlyAdded: Boolean
        get() = (System.currentTimeMillis() - dateAddedMs) in 0L..(24L * 60L * 60L * 1000L)
}

data class VaultFolder(
    val name: String,
    val count: Int,
    val totalSizeBytes: Long,
    val highestRank: VideoRank,
    val coverThumbnailPath: String?,
    @DrawableRes val coverDrawableRes: Int?,
    val hasMockItems: Boolean,
)

data class SystemNotificationEvent(
    val id: Long = System.nanoTime(),
    val type: NotificationType,
    val headline: String,
    val message: String,
    val rank: VideoRank? = null,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class VaultPreferences(
    val isMuted: Boolean = false,
    val sfxVolume: Float = 0.85f,
    val customSfxFileName: String? = null,
    val hapticsEnabled: Boolean = true,
    val scanlinesEnabled: Boolean = true,
    val lightningFxEnabled: Boolean = true,
    val previewModeEnabled: Boolean = true,
    val sortMode: SortMode = SortMode.DATE_DESC,
    val viewMode: ViewMode = ViewMode.LIST,
    val savedFolderUris: Set<String> = emptySet(),
    val autoWatchEnabled: Boolean = true,
)

object VaultFormatters {
    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatBytes(bytes: Long): String {
        val b = bytes.coerceAtLeast(0L).toDouble()
        return when {
            b >= 1024.0 * 1024.0 * 1024.0 -> String.format(Locale.US, "%.2f GB", b / (1024.0 * 1024.0 * 1024.0))
            b >= 1024.0 * 1024.0 -> String.format(Locale.US, "%.1f MB", b / (1024.0 * 1024.0))
            b >= 1024.0 -> String.format(Locale.US, "%.0f KB", b / 1024.0)
            else -> "$bytes B"
        }
    }

    fun formatRelativeTime(timestampMs: Long): String {
        val deltaSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
        return when {
            deltaSec < 60L -> "JUST NOW"
            deltaSec < 3600L -> "${deltaSec / 60L}M AGO"
            deltaSec < 86400L -> "${deltaSec / 3600L}H AGO"
            deltaSec < 604800L -> "${deltaSec / 86400L}D AGO"
            else -> "${deltaSec / 604800L}W AGO"
        }
    }
}
