package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.BatchDemoVideo
import com.example.data.BatchItem
import com.example.ui.components.batchBannerDrawable
import com.example.ui.theme.ApexTheme
import com.example.ui.theme.LightCanvas
import com.example.ui.theme.LightInk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DemoVideoPlayerScreen(
    batch: BatchItem,
    initialVideo: BatchDemoVideo,
    allVideos: List<BatchDemoVideo>,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var currentVideo by remember(initialVideo.id) { mutableStateOf(initialVideo) }
    var isFullscreen by remember { mutableStateOf(false) }
    var fetchedTitle by remember(currentVideo.id) { mutableStateOf<String?>(null) }
    var descriptionExpanded by remember(currentVideo.id) { mutableStateOf(false) }

    val fallbackBanner = remember(batch.bannerKey, batch.board, batch.classTag) {
        batchBannerDrawable(batch.bannerKey, batch.board, batch.classTag)
    }

    // Attempt lightweight live YouTube title fetch via public oEmbed API (graceful offline fallback)
    LaunchedEffect(currentVideo.resolvedYoutubeId) {
        val vid = currentVideo.resolvedYoutubeId
        if (vid.isBlank()) {
            fetchedTitle = null
            return@LaunchedEffect
        }
        fetchedTitle = withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$vid&format=json")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4000
                    readTimeout = 4000
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    JSONObject(body).optString("title").takeIf { it.isNotBlank() }
                } else null
            }.getOrNull()
        }
    }

    // Restore portrait orientation safely when exiting fullscreen or leaving screen
    fun setFullscreenMode(enable: Boolean) {
        isFullscreen = enable
        activity?.requestedOrientation = if (enable) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    BackHandler {
        if (isFullscreen) setFullscreenMode(false) else onBack()
    }

    fun openExternal(url: String) {
        if (url.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    val displayTitle = fetchedTitle?.takeIf { it.isNotBlank() && currentVideo.title.isBlank() }
        ?: currentVideo.title.ifBlank { fetchedTitle ?: "Demo Lecture" }
    val videoId = currentVideo.resolvedYoutubeId
    val embedHtml = remember(videoId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <style>
            * { margin:0; padding:0; box-sizing:border-box; }
            html, body { width:100%; height:100%; background:#000; overflow:hidden; }
            iframe { width:100%; height:100%; border:0; }
          </style>
        </head>
        <body>
          <iframe
            src="https://www.youtube-nocookie.com/embed/$videoId?rel=0&modestbranding=1&playsinline=1&fs=1"
            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen"
            allowfullscreen>
          </iframe>
        </body>
        </html>
        """.trimIndent()
    }

    val upNextVideos = remember(allVideos, currentVideo.id) {
        allVideos.filter { it.id != currentVideo.id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isFullscreen) LightInk else MaterialTheme.colorScheme.background),
    ) {
        // 1. Top Compact Bar (hidden during landscape fullscreen)
        if (!isFullscreen) {
            Surface(
                color = ApexTheme.colors.cardSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("demo_player_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = batch.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { setFullscreenMode(true) },
                        modifier = Modifier.testTag("demo_player_fullscreen_top"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fullscreen,
                            contentDescription = "Fullscreen",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // 2. YouTube-Style Embedded Video Player Box
        Box(
            modifier = if (isFullscreen) {
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(LightInk)
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(LightInk)
            },
        ) {
            if (videoId.isNotBlank()) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.loadWithOverviewMode = true
                            settings.useWideViewPort = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            webViewClient = WebViewClient()
                            webChromeClient = object : WebChromeClient() {
                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    setFullscreenMode(true)
                                }

                                override fun onHideCustomView() {
                                    setFullscreenMode(false)
                                }
                            }
                        }
                    },
                    update = { webView ->
                        if (webView.tag != videoId) {
                            webView.tag = videoId
                            webView.loadDataWithBaseURL(
                                "https://www.youtube-nocookie.com",
                                embedHtml,
                                "text/html",
                                "utf-8",
                                null,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Fallback thumbnail with direct YouTube launch button
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = currentVideo.resolvedThumbnailUrl.ifBlank { fallbackBanner },
                        contentDescription = displayTitle,
                        placeholder = painterResource(fallbackBanner),
                        error = painterResource(fallbackBanner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(64.dp)
                            .clickable { openExternal(currentVideo.youtubeUrl) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Open video",
                                tint = LightCanvas,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }
                }
            }

            // Fullscreen Exit overlay pill when in fullscreen
            if (isFullscreen) {
                Surface(
                    color = LightInk.copy(alpha = 0.72f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .clickable { setFullscreenMode(false) }
                        .testTag("demo_player_exit_fullscreen"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FullscreenExit,
                        contentDescription = "Exit fullscreen",
                        tint = LightCanvas,
                        modifier = Modifier.padding(10.dp).size(24.dp),
                    )
                }
            }
        }

        // 3. YouTube-Style Title, Actions, Attachments & Up Next Queue
        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Title & Meta
                item(key = "meta") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = ApexTheme.colors.primarySoft,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = currentVideo.subject.ifBlank { "DEMO" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Text(
                                text = "${currentVideo.channelName} • ${currentVideo.durationLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.mutedText,
                            )
                        }
                        fetchedTitle?.let { live ->
                            if (live != displayTitle && live.isNotBlank()) {
                                Text(
                                    text = "YouTube: $live",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexTheme.colors.slateText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Quick Action Row (Fullscreen, Open YouTube, Share)
                item(key = "actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlayerActionPill(
                            icon = Icons.Outlined.Fullscreen,
                            label = "Fullscreen",
                            modifier = Modifier.weight(1f),
                            onClick = { setFullscreenMode(true) },
                        )
                        PlayerActionPill(
                            icon = Icons.Outlined.OpenInNew,
                            label = "YouTube",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val target = if (videoId.isNotBlank()) {
                                    "https://www.youtube.com/watch?v=$videoId"
                                } else currentVideo.youtubeUrl
                                openExternal(target)
                            },
                        )
                        PlayerActionPill(
                            icon = Icons.Outlined.Share,
                            label = "Share",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val shareUrl = if (videoId.isNotBlank()) {
                                    "https://youtu.be/$videoId"
                                } else currentVideo.youtubeUrl
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "$displayTitle — $shareUrl")
                                }
                                runCatching { context.startActivity(Intent.createChooser(intent, "Share demo lecture")) }
                            },
                        )
                    }
                }

                // Expandable Description Box (Warm Almond)
                item(key = "description") {
                    Surface(
                        color = ApexTheme.colors.tint,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { descriptionExpanded = !descriptionExpanded },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Description",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (descriptionExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    tint = ApexTheme.colors.slateText,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = currentVideo.description.ifBlank {
                                    "Free demo lecture from ${batch.title}. Explore complete chapters, PDFs, and weekly tests inside the batch."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.slateText,
                                maxLines = if (descriptionExpanded) Int.MAX_VALUE else 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            AnimatedVisibility(visible = descriptionExpanded) {
                                Text(
                                    text = "Board: ${batch.board} • Medium: ${batch.medium} • ${batch.validityLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ApexTheme.colors.mutedText,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                    }
                }

                // Attachments Section (PDFs / DPPs / Notes)
                item(key = "attachments_header") {
                    Text(
                        text = "Attachments (${currentVideo.attachments.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                if (currentVideo.attachments.isEmpty()) {
                    item(key = "attachments_empty") {
                        Surface(
                            color = ApexTheme.colors.cardSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ApexTheme.colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, tint = ApexTheme.colors.mutedText)
                                Text(
                                    text = "No attachments added for this demo video yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.mutedText,
                                )
                            }
                        }
                    }
                } else {
                    items(currentVideo.attachments, key = { it.title + it.url }) { att ->
                        Surface(
                            color = ApexTheme.colors.cardSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openExternal(att.url) }
                                .testTag("demo_attachment_${att.type.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ApexTheme.colors.rose.background),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PictureAsPdf,
                                        contentDescription = att.type,
                                        tint = ApexTheme.colors.rose.foreground,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = att.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${att.type} • Tap to open attachment",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ApexTheme.colors.mutedText,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = "Open ${att.title}",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Up Next / More Demo Videos Queue
                if (upNextVideos.isNotEmpty()) {
                    item(key = "up_next_header") {
                        HorizontalDivider(color = ApexTheme.colors.border, modifier = Modifier.padding(vertical = 4.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Up Next Demo Videos (${upNextVideos.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    items(upNextVideos, key = { it.id }) { next ->
                        Surface(
                            color = ApexTheme.colors.cardSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { currentVideo = next }
                                .testTag("demo_up_next_${next.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 112.dp, height = 66.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ApexTheme.colors.tint),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AsyncImage(
                                        model = next.resolvedThumbnailUrl.ifBlank { fallbackBanner },
                                        contentDescription = next.title,
                                        placeholder = painterResource(fallbackBanner),
                                        error = painterResource(fallbackBanner),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(LightInk.copy(alpha = 0.78f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = LightCanvas,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = next.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "${next.subject} • ${next.durationLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ApexTheme.colors.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
