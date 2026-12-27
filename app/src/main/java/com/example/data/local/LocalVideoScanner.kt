package com.example.data.local

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.data.model.VideoFormat
import com.example.data.model.VideoItem
import com.example.data.model.VideoTitleFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Play-Policy compliant local video scanner using Android Photo Picker and
 * Storage Access Framework (OpenDocumentTree). Never requests broad storage permissions.
 * Supports MP4, MKV, MOV, AVI, WEBM, and FLV including nested WhatsApp/Telegram/SD folders.
 */
class LocalVideoScanner(private val context: Context) {
    private val thumbDir: File by lazy {
        File(context.cacheDir, "vault_thumbs").apply { mkdirs() }
    }

    fun takePersistableReadPermission(uri: Uri) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
    }

    suspend fun scanUris(uris: List<Uri>, defaultFolder: String = "Imported"): List<VideoItem> =
        withContext(Dispatchers.IO) {
            uris.mapNotNull { uri ->
                takePersistableReadPermission(uri)
                inspectVideoUri(uri, defaultFolder)
            }
        }

    suspend fun scanDocumentTree(treeUri: Uri): List<VideoItem> = withContext(Dispatchers.IO) {
        takePersistableReadPermission(treeUri)
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootFolderName = queryFolderDisplayName(treeUri, rootDocId) ?: "Local Vault"
        val results = mutableListOf<VideoItem>()
        walkTree(treeUri, rootDocId, rootFolderName, depth = 0, out = results)
        results
    }

    suspend fun renameDocumentIfPossible(uriString: String, newFileName: String): String {
        return withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                val renamed = DocumentsContract.renameDocument(context.contentResolver, uri, newFileName)
                renamed?.toString() ?: uriString
            }.getOrDefault(uriString)
        }
    }

    suspend fun deleteDocumentIfPossible(uriString: String): Boolean {
        return withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            }.getOrDefault(false)
        }
    }

    private fun walkTree(
        treeUri: Uri,
        parentDocId: String,
        folderName: String,
        depth: Int,
        out: MutableList<VideoItem>,
    ) {
        if (depth > 5 || out.size >= 500) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )

        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: "video.mp4" else "video.mp4"
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                    val modified = if (modIdx >= 0) cursor.getLong(modIdx) else System.currentTimeMillis()

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (!name.startsWith(".") || name.equals(".statuses", ignoreCase = true)) {
                            walkTree(treeUri, docId, name, depth + 1, out)
                        }
                    } else if (!name.endsWith(".part", ignoreCase = true) &&
                        !name.endsWith(".tmp", ignoreCase = true) &&
                        !name.startsWith(".pending-", ignoreCase = true) &&
                        isSupportedVideo(name, mime)
                    ) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        inspectVideoUri(
                            uri = docUri,
                            folderName = folderName,
                            fallbackName = name,
                            fallbackMime = mime,
                            fallbackSize = size,
                            fallbackModified = modified,
                        )?.let { out.add(it) }
                    }
                }
            }
        }
    }

    private fun isSupportedVideo(name: String, mime: String?): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext in VideoFormat.supportedExtensions) return true
        return mime?.startsWith("video/") == true
    }

    private fun queryFolderDisplayName(treeUri: Uri, docId: String): String? = runCatching {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        context.contentResolver.query(
            docUri,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

    private fun inspectVideoUri(
        uri: Uri,
        folderName: String,
        fallbackName: String? = null,
        fallbackMime: String? = null,
        fallbackSize: Long = 0L,
        fallbackModified: Long = System.currentTimeMillis(),
    ): VideoItem? {
        var displayName = fallbackName
        var mediaStoreTitle: String? = null
        var sizeBytes = fallbackSize
        if (displayName == null || sizeBytes <= 0L) {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null,
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val nameCol = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeCol = c.getColumnIndex(OpenableColumns.SIZE)
                        if (nameCol >= 0 && displayName == null) displayName = c.getString(nameCol)
                        if (sizeCol >= 0 && sizeBytes <= 0L) sizeBytes = c.getLong(sizeCol)
                    }
                }
            }
        }

        // If display name is missing or looks numeric (common with Photo Picker), try MediaStore.Video TITLE
        if (displayName.isNullOrBlank() || VideoTitleFormatter.isNumericOrGeneratedTitle(displayName)) {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(MediaStore.Video.Media.TITLE, MediaStore.Video.Media.DISPLAY_NAME),
                    null,
                    null,
                    null,
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val titleCol = c.getColumnIndex(MediaStore.Video.Media.TITLE)
                        val dispCol = c.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                        if (titleCol >= 0) {
                            mediaStoreTitle = c.getString(titleCol)?.takeIf { it.isNotBlank() }
                        }
                        if (dispCol >= 0) {
                            val storeDisp = c.getString(dispCol)?.takeIf { it.isNotBlank() }
                            if (!storeDisp.isNullOrBlank() && !VideoTitleFormatter.isNumericOrGeneratedTitle(storeDisp)) {
                                displayName = storeDisp
                            }
                        }
                    }
                }
            }
        }

        val resolvedMime = fallbackMime ?: runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val format = VideoFormat.fromFileNameOrMime(displayName.orEmpty(), resolvedMime)

        var width = 0
        var height = 0
        var durationMs = 0L
        var embeddedTitle: String? = null
        var thumbPath: String? = null

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            embeddedTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
            val frameTimeUs = if (durationMs > 2000L) 1_500_000L else 0L
            val bitmap = retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (bitmap != null) {
                thumbPath = saveThumbnail(uri.toString(), bitmap)
                bitmap.recycle()
            }
        }
        runCatching { retriever.release() }

        val bestEmbedded = embeddedTitle?.takeUnless { VideoTitleFormatter.isNumericOrGeneratedTitle(it) }
            ?: mediaStoreTitle?.takeUnless { VideoTitleFormatter.isNumericOrGeneratedTitle(it) }

        val title = VideoTitleFormatter.resolveMovieTitle(
            embeddedTitle = bestEmbedded,
            rawFileName = displayName,
            folderName = folderName,
            format = format,
        )

        val resolvedFileName = displayName?.takeIf { !it.isBlank() }
            ?: "${title.replace(Regex("[/\\\\:*?\"<>|]"), "_")}.${format.ext.lowercase()}"

        val id = "local_${sha256(uri.toString()).take(16)}"
        return VideoItem(
            id = id,
            title = title,
            fileName = resolvedFileName,
            folderName = folderName,
            format = format,
            uriString = uri.toString(),
            thumbnailPath = thumbPath,
            mockDrawableRes = null,
            width = width,
            height = height,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            dateAddedMs = fallbackModified,
            isMock = false,
        )
    }

    private fun saveThumbnail(key: String, source: Bitmap): String? = runCatching {
        val outFile = File(thumbDir, "${sha256(key).take(16)}.jpg")
        val targetW = 480
        val targetH = ((source.height.toFloat() / source.width.coerceAtLeast(1)) * targetW)
            .toInt()
            .coerceIn(200, 480)
        val scaled = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        FileOutputStream(outFile).use { stream ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, stream)
        }
        if (scaled !== source) scaled.recycle()
        outFile.absolutePath
    }.getOrNull()

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
