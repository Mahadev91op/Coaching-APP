package com.example.data

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import androidx.compose.runtime.getValue

/**
 * Safe Android DownloadManager helper for offline chapter PDFs / DPPs
 * paired with external PDF viewer launch + browser fallback.
 */
object PdfDownloadHelper {

    data class EnqueueResult(
        val downloadId: Long,
        val fileName: String,
    )

    fun enqueuePdfDownload(
        context: Context,
        title: String,
        url: String,
    ): Result<EnqueueResult> {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank() || (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://"))) {
            return Result.failure(IllegalArgumentException("PDF download link is not valid yet."))
        }
        return runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val sanitizedTitle = title
                .replace(Regex("[^a-zA-Z0-9._\\- ]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .take(64)
                .ifBlank { "DevSam_Note" }
            val guessed = URLUtil.guessFileName(cleanUrl, null, "application/pdf")
            val finalFileName = if (sanitizedTitle.endsWith(".pdf", ignoreCase = true)) {
                sanitizedTitle
            } else if (guessed.endsWith(".pdf", ignoreCase = true)) {
                "${sanitizedTitle}.pdf"
            } else {
                "${sanitizedTitle}.pdf"
            }

            val request = DownloadManager.Request(Uri.parse(cleanUrl)).apply {
                setTitle(title.ifBlank { "DevSam PDF Note" })
                setDescription("Saving offline study note…")
                setMimeType("application/pdf")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(false)
                setDestinationInExternalFilesDir(
                    context,
                    Environment.DIRECTORY_DOWNLOADS,
                    "DevSamAcademy/$finalFileName",
                )
            }
            val id = dm.enqueue(request)
            EnqueueResult(downloadId = id, fileName = finalFileName)
        }
    }

    /**
     * Opens a previously downloaded PDF via DownloadManager URI or streams via external PDF/browser viewer.
     */
    fun openPdfExternal(
        context: Context,
        url: String,
        downloadId: Long? = null,
    ): Result<String> {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        val localUri: Uri? = if (downloadId != null && downloadId > 0L && dm != null) {
            runCatching { dm.getUriForDownloadedFile(downloadId) }.getOrNull()
        } else null

        if (localUri != null) {
            val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(localUri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(pdfIntent)
                Result.success("Opening offline PDF…")
            } catch (_: ActivityNotFoundException) {
                openRemoteFallback(context, url)
            } catch (_: Exception) {
                openRemoteFallback(context, url)
            }
        }
        return openRemoteFallback(context, url)
    }

    private fun openRemoteFallback(context: Context, url: String): Result<String> {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("PDF link is missing."))
        }
        return runCatching {
            val pdfIntent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(pdfIntent)
            "Opening PDF…"
        }
    }
}

/**
 * Lifecycle-safe BroadcastReceiver notifying when a tracked DownloadManager PDF finishes saving offline.
 */
@androidx.compose.runtime.Composable
fun DownloadCompletionObserver(
    trackedDownloadIds: Set<Long>,
    onDownloadComplete: (downloadId: Long) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val latestIds by androidx.compose.runtime.rememberUpdatedState(trackedDownloadIds)
    val latestCallback by androidx.compose.runtime.rememberUpdatedState(onDownloadComplete)

    androidx.compose.runtime.DisposableEffect(context) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                if (id > 0L && id in latestIds) {
                    latestCallback(id)
                }
            }
        }
        val filter = android.content.IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        androidx.core.content.ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_EXPORTED,
        )
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
}
