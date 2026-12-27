package com.example.data.model

import java.util.Locale

/**
 * Ensures every movie/video shows a clean, human-readable name instead of
 * raw numeric IDs, Photo Picker numbers (e.g. 1000048291.mp4), timestamps
 * (VID_20261227_143022), or generated labels (captured_1798371661291).
 */
object VideoTitleFormatter {

    private val generatedPrefixRegex = Regex(
        pattern = "^(captured|vid|video|mov|img|pxl|screenrecord|screen_record|document|doc|file|media|wa|telegram|msg|temp|tmp|clip)[_\\-\\s.]*\\d[\\d_\\-\\s.]*$",
        option = RegexOption.IGNORE_CASE,
    )

    private val numericOnlyRegex = Regex("^[\\d_\\-\\s.#()\\[\\]]+$")

    private val leadingDigitsRegex = Regex("^[\\d_\\-.\\s]{2,}(?=[A-Za-z])")

    private val trailingCopyNumberRegex = Regex("\\s*(#\\d+|\\(\\d+\\))$")

    private val releaseTagNoiseRegex = Regex(
        pattern = "\\b(480p|540p|720p|1080p|1440p|2160p|4k|uhd|fhd|hd|sd|hdr10\\+?|hdr|bluray|blu-ray|bdrip|brrip|web-dl|webdl|webrip|hdrip|dvdrip|hdtv|camrip|hdcam|hevc|avc|x264|x265|h264|h265|10bit|8bit|aac|ac3|eac3|dts|ddp5\\.1|5\\.1|2\\.0|esub|msub|dual[\\s._-]*audio|multi[\\s._-]*audio|hindi|english|org|extended|unrated|remastered)\\b",
        option = RegexOption.IGNORE_CASE,
    )

    private val bracketNoiseRegex = Regex("[\\[\\(][^\\]\\)]{0,40}(?:1080p|720p|480p|2160p|4k|web|rip|mkv|mp4|t\\.me|telegram|www\\.|\\.com|\\.in|\\.net|\\.org|hd|bluray|hevc|x264|x265)[^\\]\\)]{0,40}[\\]\\)]", RegexOption.IGNORE_CASE)

    private val urlPrefixRegex = Regex("(?:@\\w+|www\\.[\\w.-]+|t\\.me/\\w+)[\\s._\\-]*", RegexOption.IGNORE_CASE)

    private val multiSpaceRegex = Regex("\\s{2,}")

    /**
     * Returns true when a title looks like raw numbers, a timestamp, or an auto-generated camera/picker ID
     * instead of an actual movie/video name.
     */
    fun isNumericOrGeneratedTitle(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return true
        val noExt = trimmed.substringBeforeLast('.').trim()
        if (noExt.isBlank()) return true
        if (numericOnlyRegex.matches(noExt)) return true
        if (generatedPrefixRegex.matches(noExt)) return true

        val letters = noExt.count { it.isLetter() }
        val digits = noExt.count { it.isDigit() }
        // No letters or mostly digits with very short tag (e.g. "20261227_1430_V2", "00124_x")
        if (letters == 0) return true
        if (letters <= 2 && digits >= 4) return true
        return false
    }

    /**
     * Resolves the best human-readable movie name from embedded metadata, file name, and folder context.
     */
    fun resolveMovieTitle(
        embeddedTitle: String?,
        rawFileName: String?,
        folderName: String,
        format: VideoFormat,
    ): String {
        // 1. Prefer embedded movie title (from MKV/MP4/MOV metadata) when meaningful
        if (!embeddedTitle.isNullOrBlank() && !isNumericOrGeneratedTitle(embeddedTitle)) {
            val cleanedEmbedded = polishName(embeddedTitle)
            if (!isNumericOrGeneratedTitle(cleanedEmbedded)) {
                return cleanedEmbedded
            }
        }

        // 2. Clean the raw filename (strip extension, site tags, leading numeric IDs, release noise)
        val withoutExt = rawFileName
            ?.trim()
            ?.substringBeforeLast('.')
            .orEmpty()

        if (withoutExt.isNotBlank() && !isNumericOrGeneratedTitle(withoutExt)) {
            val cleanedFile = polishName(withoutExt)
            if (!isNumericOrGeneratedTitle(cleanedFile)) {
                return cleanedFile
            }
        }

        // 3. Fallback when OS/Photo Picker returned only a numeric ID (e.g. "1000048291.mp4")
        val cleanFolder = folderName
            .replace('_', ' ')
            .replace('.', ' ')
            .trim()
            .takeIf { it.isNotBlank() && !isNumericOrGeneratedTitle(it) }
            ?: "Vault"

        return when {
            cleanFolder.contains("whatsapp", ignoreCase = true) -> "WhatsApp Video"
            cleanFolder.contains("telegram", ignoreCase = true) -> "Telegram Movie"
            cleanFolder.contains("download", ignoreCase = true) -> "Downloaded Movie"
            cleanFolder.contains("movie", ignoreCase = true) -> "Local Movie"
            cleanFolder.contains("dcim", ignoreCase = true) || cleanFolder.contains("camera", ignoreCase = true) -> "Camera Clip"
            cleanFolder.contains("screen", ignoreCase = true) -> "Screen Recording"
            cleanFolder.equals("Opened Files", ignoreCase = true) -> "Shared ${format.ext} Movie"
            else -> "$cleanFolder Movie"
        }
    }

    /**
     * Guarantees a clean name for display even for records previously saved with numeric titles.
     */
    fun displayTitle(video: VideoItem): String {
        if (!isNumericOrGeneratedTitle(video.title)) {
            val polished = video.title.replace(trailingCopyNumberRegex, "").trim()
            return polished.ifBlank { video.title }
        }
        return resolveMovieTitle(
            embeddedTitle = null,
            rawFileName = video.fileName,
            folderName = video.folderName,
            format = video.format,
        )
    }

    private fun polishName(input: String): String {
        var s = input
            .replace(urlPrefixRegex, " ")
            .replace(bracketNoiseRegex, " ")
            .replace('_', ' ')
            .replace('.', ' ')
            .replace('-', ' ')
            .replace(leadingDigitsRegex, "")
            .replace(releaseTagNoiseRegex, " ")
            .replace(trailingCopyNumberRegex, "")
            .replace(multiSpaceRegex, " ")
            .trim(' ', '-', '_', '.', '•', '|', ',')

        // If release-tag stripping emptied it, fall back to simple separator cleanup
        if (s.isBlank() || s.count { it.isLetter() } == 0) {
            s = input
                .replace('_', ' ')
                .replace('.', ' ')
                .replace(leadingDigitsRegex, "")
                .replace(multiSpaceRegex, " ")
                .trim(' ', '-', '_', '.')
        }

        // Convert ALL-CAPS or all-lowercase names into neat Title Case while keeping mixed case
        val lettersOnly = s.filter { it.isLetter() }
        if (lettersOnly.isNotEmpty() && (lettersOnly.all { it.isLowerCase() } || lettersOnly.all { it.isUpperCase() })) {
            s = s.lowercase(Locale.ROOT)
                .split(' ')
                .filter { it.isNotBlank() }
                .joinToString(" ") { word ->
                    word.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString()
                    }
                }
        }
        return s.trim()
    }
}
