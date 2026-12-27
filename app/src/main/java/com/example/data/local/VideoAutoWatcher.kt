package com.example.data.local

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.MediaStore

/**
 * Play-Policy compliant real-time video watcher.
 * Observes MediaStore.Video changes and all user-granted SAF folder trees
 * (Downloads, Movies, WhatsApp/Telegram, DCIM, SD card) with debouncing so
 * newly finished downloads trigger an instant auto-rescan without broad storage permissions.
 */
class VideoAutoWatcher(
    private val context: Context,
    private val onChangeDetected: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var registered = false
    private var lastFolderKey: Set<String> = emptySet()

    private val debounceRunnable = Runnable {
        onChangeDetected()
    }

    private val observer = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            scheduleRescan()
        }

        override fun onChange(selfChange: Boolean, uri: Uri?) {
            scheduleRescan()
        }
    }

    private fun scheduleRescan() {
        mainHandler.removeCallbacks(debounceRunnable)
        // Wait 1.2s so chunked downloads finish writing headers before MediaMetadataRetriever runs
        mainHandler.postDelayed(debounceRunnable, 1_200L)
    }

    fun syncObservedFolders(folderUriStrings: Set<String>) {
        if (registered && folderUriStrings == lastFolderKey) return
        stop()
        lastFolderKey = folderUriStrings

        val resolver = context.contentResolver
        // Observe MediaStore video table notifications (no broad storage permission required to listen)
        runCatching {
            resolver.registerContentObserver(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        }

        // Observe every user-granted SAF folder tree for immediate file arrivals
        folderUriStrings.forEach { uriStr ->
            runCatching {
                val treeUri = Uri.parse(uriStr)
                val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
                resolver.registerContentObserver(childrenUri, true, observer)
            }
        }
        registered = true
    }

    fun stop() {
        mainHandler.removeCallbacks(debounceRunnable)
        if (registered) {
            runCatching {
                context.contentResolver.unregisterContentObserver(observer)
            }
            registered = false
        }
    }
}
