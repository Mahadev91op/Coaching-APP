package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.NoteSamplePage
import com.example.data.StandaloneNote
import com.example.ui.theme.ApexTheme
import kotlinx.coroutines.launch
import java.net.URLEncoder

/**
 * In-app PDF & Image Note Reader for Free (₹0) and Purchased notes.
 * - Zero broad storage permissions: uses Android DownloadManager to save into Downloads.
 * - Screenshots are explicitly allowed (no FLAG_SECURE).
 * - Strict Meta Astryx semantic tokens (zero inline hex codes).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NoteReaderScreen(
    note: StandaloneNote,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val hasRemotePdf = !note.isImagePack && note.pdfUrl.startsWith("http")
    val hasRemoteImages = note.isImagePack && note.imageUrls.isNotEmpty()
    val hasStructuredPages = note.samplePages.isNotEmpty()
    var showWebPdf by remember(note.id) { mutableStateOf(hasRemotePdf && !hasStructuredPages) }

    fun notify(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun downloadAsset(url: String, fileExtension: String) {
        if (!url.startsWith("http")) {
            notify("This note is available to read offline right here — take a screenshot or share anytime.")
            return
        }
        runCatching {
            val safeName = note.title
                .replace(Regex("[^a-zA-Z0-9_\\- ]"), "")
                .trim()
                .replace(Regex("\\s+"), "_")
                .take(48)
                .ifBlank { note.id }
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(note.title)
                .setDescription("Saving note to Downloads")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "$safeName.$fileExtension")
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            notify("Saving '$safeName.$fileExtension' to Downloads…")
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }.onFailure {
                notify("Unable to download right now. Please try again.")
            }
        }
    }

    fun shareNote() {
        val shareText = buildString {
            append(note.title)
            if (note.subject.isNotBlank()) append("\nSubject: ${note.subject} (${note.medium})")
            if (note.pdfUrl.startsWith("http")) append("\n${note.pdfUrl}")
            else if (note.imageUrls.isNotEmpty()) append("\n${note.imageUrls.first()}")
        }
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, note.title)
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(intent, "Share Note"))
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                color = ApexTheme.colors.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("note_reader_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = listOf(
                                    if (note.isImagePack) "Image Pack" else "PDF Note",
                                    note.subject,
                                    note.medium,
                                ).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ApexTheme.colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = ::shareNote,
                            modifier = Modifier.testTag("note_reader_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share note",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (note.allowDownload) {
                            IconButton(
                                onClick = {
                                    val targetUrl = if (note.isImagePack) {
                                        note.imageUrls.firstOrNull().orEmpty()
                                    } else {
                                        note.pdfUrl
                                    }
                                    val ext = if (note.isImagePack) "jpg" else "pdf"
                                    downloadAsset(targetUrl, ext)
                                },
                                modifier = Modifier.testTag("note_reader_download_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = "Save or download note",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.border)
                }
            }
        },
        bottomBar = {
            if (note.allowDownload) {
                Surface(
                    color = ApexTheme.colors.cardSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hasRemotePdf) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(note.pdfUrl)))
                                        }.onFailure {
                                            notify("No external PDF app found on device.")
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("note_reader_open_external"),
                                ) {
                                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open PDF", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                            Button(
                                onClick = {
                                    val targetUrl = if (note.isImagePack) {
                                        note.imageUrls.firstOrNull().orEmpty()
                                    } else {
                                        note.pdfUrl
                                    }
                                    val ext = if (note.isImagePack) "jpg" else "pdf"
                                    downloadAsset(targetUrl, ext)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.onBackground,
                                    contentColor = ApexTheme.colors.cardSurface,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("note_reader_save_bottom_button"),
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Save / Download", fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Mode Switcher if PDF has BOTH structured readable sheets and a remote PDF link
            if (hasRemotePdf && hasStructuredPages) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReaderModeChip(
                        label = "Clean Study View",
                        selected = !showWebPdf,
                        onClick = { showWebPdf = false },
                        modifier = Modifier.weight(1f),
                    )
                    ReaderModeChip(
                        label = "Full PDF Viewer",
                        selected = showWebPdf,
                        onClick = { showWebPdf = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            when {
                hasRemoteImages -> ZoomableImagePackViewer(imageUrls = note.imageUrls)

                showWebPdf && hasRemotePdf -> {
                    val viewerUrl = remember(note.pdfUrl) {
                        "https://docs.google.com/gview?embedded=true&url=${URLEncoder.encode(note.pdfUrl, "UTF-8")}"
                    }
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.domStorageEnabled = true
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                webViewClient = WebViewClient()
                                loadUrl(viewerUrl)
                            }
                        },
                        update = { webView ->
                            if (webView.url != viewerUrl) webView.loadUrl(viewerUrl)
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                hasStructuredPages -> StructuredStudyPagesViewer(
                    note = note,
                    pages = note.samplePages,
                )

                else -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = ApexTheme.colors.cardSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (note.isImagePack) Icons.Rounded.Image else Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "Ready to open",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "This note has no inline preview yet. Use Save / Download below once the teacher uploads the file link.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.mutedText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.borderStrong,
        ),
        onClick = onClick,
        modifier = modifier.height(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (selected) ApexTheme.colors.cardSurface else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ZoomableImagePackViewer(imageUrls: List<String>) {
    val pagerState = rememberPagerState(pageCount = { imageUrls.size })
    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { pageIndex ->
            var scale by remember(pageIndex) { mutableFloatStateOf(1f) }
            var offset by remember(pageIndex) { mutableStateOf(Offset.Zero) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ApexTheme.colors.tint)
                    .pointerInput(pageIndex) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            offset = if (newScale > 1f) {
                                Offset(offset.x + pan.x, offset.y + pan.y)
                            } else {
                                Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = imageUrls[pageIndex],
                    contentDescription = "Note page ${pageIndex + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                )
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.84f),
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = "Page ${pagerState.currentPage + 1} / ${imageUrls.size}  •  Pinch to zoom",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = ApexTheme.colors.cardSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun StructuredStudyPagesViewer(
    note: StandaloneNote,
    pages: List<NoteSamplePage>,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "reader_header_meta", contentType = "meta") {
            Surface(
                color = ApexTheme.colors.successSoft,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.success.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = ApexTheme.colors.success,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = buildString {
                            append(if (note.isFree) "Free study note unlocked" else "Unlocked note")
                            if (note.authorName.isNotBlank()) append(" • ${note.authorName}")
                            append(" • Screenshots allowed")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ApexTheme.colors.success,
                    )
                }
            }
        }

        items(pages, key = { it.pageNumber }, contentType = { "study_page" }) { page ->
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = ApexTheme.colors.primarySoft,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = if (note.isImagePack) "SHEET ${page.pageNumber}" else "PAGE ${page.pageNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (note.chapterTitle.isNotBlank()) {
                            Text(
                                text = note.chapterTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = page.heading,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Text(
                        text = page.body,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 22.sp,
                        color = ApexTheme.colors.slateText,
                    )

                    if (page.keyPoints.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ApexTheme.colors.tint)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "KEY POINTS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.mutedText,
                                letterSpacing = 0.5.sp,
                            )
                            page.keyPoints.forEach { point ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "•",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = point,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    if (!page.formulaBox.isNullOrBlank()) {
                        Surface(
                            color = ApexTheme.colors.amber.background,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ApexTheme.colors.amber.foreground.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = page.formulaBox,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.amber.foreground,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
