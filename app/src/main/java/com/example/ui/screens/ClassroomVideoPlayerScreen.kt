package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.BatchItem
import com.example.data.DownloadCompletionObserver
import com.example.data.LectureAttachment
import com.example.data.LectureNode
import com.example.data.PdfDownloadHelper
import com.example.data.PlaybackResumeEntry
import com.example.data.formatLectureDuration
import com.example.ui.components.batchBannerDrawable
import com.example.ui.theme.ApexTheme
import com.example.ui.theme.LightCanvas
import com.example.ui.theme.LightInk
import com.example.data.findActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private class YouTubeBridge(
    private val onProgressUpdate: (positionSec: Int, durationSec: Int) -> Unit,
    private val onVideoEnded: () -> Unit,
) {
    @JavascriptInterface
    fun onTime(posSeconds: Double, durSeconds: Double) {
        onProgressUpdate(posSeconds.toInt().coerceAtLeast(0), durSeconds.toInt().coerceAtLeast(0))
    }

    @JavascriptInterface
    fun onEnded() {
        onVideoEnded()
    }
}

/**
 * Dedicated in-app unlisted YouTube IFrame JS API player with:
 * - Zero-reload landscape fullscreen toggle (paired with Activity configChanges)
 * - Exact second resume restored from local DataStore
 * - Quick -10s / +10s seek, playback speed selector (0.75x - 2x), mark complete & Next lecture
 * - Below-player tabs: Up Next & Chapter Notes/DPPs (DownloadManager offline save)
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ClassroomVideoPlayerScreen(
    batch: BatchItem,
    initialLecture: LectureNode,
    playlist: List<LectureNode>,
    completedLectureIds: Set<String>,
    resumeMap: Map<String, PlaybackResumeEntry>,
    downloadedPdfIds: Map<String, Long>,
    onBack: () -> Unit,
    onSaveResume: (lecture: LectureNode, positionSec: Int, durationSec: Int, forceComplete: Boolean?) -> Unit,
    onToggleComplete: (lecture: LectureNode, complete: Boolean) -> Unit,
    onPdfDownloaded: (url: String, downloadId: Long) -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()

    DownloadCompletionObserver(
        trackedDownloadIds = downloadedPdfIds.values.toSet(),
        onDownloadComplete = {
            onNotify("PDF saved offline! Tap Open to read.")
        },
    )

    var currentLecture by remember(initialLecture.id) { mutableStateOf(initialLecture) }
    var isFullscreen by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    var livePositionSec by remember(currentLecture.id) {
        mutableIntStateOf(resumeMap[currentLecture.id]?.positionSeconds ?: 0)
    }
    var liveDurationSec by remember(currentLecture.id) {
        mutableIntStateOf(
            (resumeMap[currentLecture.id]?.durationSeconds ?: 0)
                .coerceAtLeast(currentLecture.durationSeconds)
        )
    }
    var lastSavedSec by remember(currentLecture.id) { mutableIntStateOf(livePositionSec) }
    var autoCompletedFired by remember(currentLecture.id) { mutableStateOf(false) }

    val startSeconds = remember(currentLecture.id) {
        if (currentLecture.isLive) 0
        else resumeMap[currentLecture.id]?.positionSeconds?.takeIf { it >= 5 } ?: 0
    }
    val videoId = currentLecture.resolvedYoutubeId
    val isCompleted = currentLecture.id in completedLectureIds
    val fallbackBanner = remember(batch.bannerKey, batch.board, batch.classTag) {
        batchBannerDrawable(batch.bannerKey, batch.board, batch.classTag)
    }

    val nextLecture = remember(playlist, currentLecture.id) {
        val idx = playlist.indexOfFirst { it.id == currentLecture.id }
        if (idx >= 0 && idx + 1 < playlist.size) playlist[idx + 1] else null
    }

    // Live references prevent stale closures inside the WebView JS bridge & DisposableEffect
    val latestLecture by rememberUpdatedState(currentLecture)
    val latestNextLecture by rememberUpdatedState(nextLecture)
    val latestCompleted by rememberUpdatedState(isCompleted)
    val latestPositionSec by rememberUpdatedState(livePositionSec)
    val latestDurationSec by rememberUpdatedState(liveDurationSec)
    val latestOnSaveResume by rememberUpdatedState(onSaveResume)
    val latestOnToggleComplete by rememberUpdatedState(onToggleComplete)

    fun persistCurrent(forceComplete: Boolean? = null) {
        val lec = latestLecture
        val pos = latestPositionSec
        val dur = latestDurationSec
        if (!lec.isLive && (pos > 0 || forceComplete != null)) {
            latestOnSaveResume(lec, pos, dur, forceComplete)
            lastSavedSec = pos
        }
    }

    fun setFullscreenMode(enable: Boolean) {
        isFullscreen = enable
        activity?.requestedOrientation = if (enable) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    fun switchToLecture(target: LectureNode) {
        persistCurrent()
        currentLecture = target
    }

    fun exitPlayer() {
        persistCurrent()
        if (isFullscreen) setFullscreenMode(false)
        onBack()
    }

    BackHandler {
        if (isFullscreen) setFullscreenMode(false) else exitPlayer()
    }

    DisposableEffect(Unit) {
        onDispose {
            persistCurrent()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            webViewRef?.destroy()
        }
    }

    // Save resume position gently every ~8 seconds while video progresses
    LaunchedEffect(currentLecture.id, livePositionSec) {
        if (!currentLecture.isLive && livePositionSec - lastSavedSec >= 8) {
            persistCurrent()
        }
        if (
            !currentLecture.isLive &&
            !autoCompletedFired &&
            !isCompleted &&
            liveDurationSec > 30 &&
            (livePositionSec.toFloat() / liveDurationSec.toFloat()) >= 0.90f
        ) {
            autoCompletedFired = true
            onToggleComplete(currentLecture, true)
            onNotify("Lecture marked complete!")
        }
    }

    val embedHtml = remember(videoId, startSeconds) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
          <style>
            * { margin:0; padding:0; box-sizing:border-box; }
            html, body, #player { width:100%; height:100%; background:#000; overflow:hidden; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://www.youtube.com/iframe_api"></script>
          <script>
            var ytPlayer = null;
            var timerId = null;
            function onYouTubeIframeAPIReady() {
              ytPlayer = new YT.Player('player', {
                videoId: '$videoId',
                host: 'https://www.youtube-nocookie.com',
                playerVars: {
                  rel: 0,
                  modestbranding: 1,
                  playsinline: 1,
                  start: $startSeconds,
                  enablejsapi: 1
                },
                events: {
                  onReady: function() {
                    startTicker();
                  },
                  onStateChange: function(e) {
                    if (e.data === 0 && window.AndroidBridge) {
                      window.AndroidBridge.onEnded();
                    }
                  }
                }
              });
            }
            function startTicker() {
              if (timerId) clearInterval(timerId);
              timerId = setInterval(function() {
                if (ytPlayer && typeof ytPlayer.getCurrentTime === 'function' && window.AndroidBridge) {
                  var pos = ytPlayer.getCurrentTime() || 0;
                  var dur = ytPlayer.getDuration() || 0;
                  window.AndroidBridge.onTime(pos, dur);
                }
              }, 2000);
            }
            function seekBy(delta) {
              if (ytPlayer && typeof ytPlayer.getCurrentTime === 'function') {
                var target = Math.max(0, (ytPlayer.getCurrentTime() || 0) + delta);
                ytPlayer.seekTo(target, true);
              }
            }
            function setSpeed(rate) {
              if (ytPlayer && typeof ytPlayer.setPlaybackRate === 'function') {
                ytPlayer.setPlaybackRate(rate);
              }
            }
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    fun handleDownloadPdf(att: LectureAttachment) {
        PdfDownloadHelper.enqueuePdfDownload(context, att.title, att.url)
            .onSuccess { res ->
                onPdfDownloaded(att.url, res.downloadId)
                onNotify("Saving \"${res.fileName}\" offline…")
            }
            .onFailure { onNotify(it.message ?: "Could not start download.") }
    }

    fun handleOpenPdf(att: LectureAttachment) {
        val dlId = downloadedPdfIds[att.url.trim().hashCode().toString()]
        PdfDownloadHelper.openPdfExternal(context, att.url, dlId)
            .onFailure { onNotify(it.message ?: "No PDF viewer installed.") }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isFullscreen) LightInk else MaterialTheme.colorScheme.background),
    ) {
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
                        onClick = { exitPlayer() },
                        modifier = Modifier.testTag("classroom_player_back"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentLecture.subjectName.ifBlank { batch.title },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (currentLecture.chapterTitle.isNotBlank()) {
                            Text(
                                text = currentLecture.chapterTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = { setFullscreenMode(true) },
                        modifier = Modifier.testTag("classroom_player_fullscreen"),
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

        // Video Player Surface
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
                            addJavascriptInterface(
                                YouTubeBridge(
                                    onProgressUpdate = { pos, dur ->
                                        scope.launch(Dispatchers.Main) {
                                            livePositionSec = pos
                                            if (dur > 0) liveDurationSec = dur
                                        }
                                    },
                                    onVideoEnded = {
                                        scope.launch(Dispatchers.Main) {
                                            val lec = latestLecture
                                            if (!lec.isLive && !latestCompleted) {
                                                latestOnToggleComplete(lec, true)
                                            }
                                            latestNextLecture?.let { switchToLecture(it) }
                                        }
                                    },
                                ),
                                "AndroidBridge",
                            )
                            webViewClient = WebViewClient()
                            webChromeClient = object : WebChromeClient() {
                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    setFullscreenMode(true)
                                }

                                override fun onHideCustomView() {
                                    setFullscreenMode(false)
                                }
                            }
                            webViewRef = this
                        }
                    },
                    update = { webView ->
                        val loadKey = "${videoId}_$startSeconds"
                        if (webView.tag != loadKey) {
                            webView.tag = loadKey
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
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = currentLecture.resolvedThumbnailUrl.ifBlank { fallbackBanner },
                        contentDescription = currentLecture.title,
                        placeholder = painterResource(fallbackBanner),
                        error = painterResource(fallbackBanner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(60.dp)
                            .clickable {
                                if (currentLecture.youtubeUrl.isNotBlank()) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentLecture.youtubeUrl)))
                                    }
                                }
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Open video externally",
                                tint = LightCanvas,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }
            }

            if (isFullscreen) {
                Surface(
                    color = LightInk.copy(alpha = 0.72f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .minimumInteractiveComponentSize()
                        .clickable { setFullscreenMode(false) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FullscreenExit,
                            contentDescription = "Exit fullscreen",
                            tint = LightCanvas,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Exit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = LightCanvas,
                        )
                    }
                }
            }
        }

        if (isFullscreen) return@Column

        // Quick Control Strip (-10s, +10s, Speed, Complete, Next)
        Surface(
            color = ApexTheme.colors.cardSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (!currentLecture.isLive) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { webViewRef?.evaluateJavascript("seekBy(-10);", null) },
                                modifier = Modifier.testTag("player_rewind_10"),
                            ) {
                                Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10 seconds")
                            }
                            IconButton(
                                onClick = { webViewRef?.evaluateJavascript("seekBy(10);", null) },
                                modifier = Modifier.testTag("player_forward_10"),
                            ) {
                                Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds")
                            }
                            Box {
                                Surface(
                                    color = ApexTheme.colors.tint,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { showSpeedMenu = true }
                                        .testTag("player_speed_chip"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "${playbackSpeed}x",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showSpeedMenu,
                                    onDismissRequest = { showSpeedMenu = false },
                                ) {
                                    listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                                        DropdownMenuItem(
                                            text = { Text("${speed}x", fontWeight = if (speed == playbackSpeed) FontWeight.ExtraBold else FontWeight.Normal) },
                                            onClick = {
                                                playbackSpeed = speed
                                                showSpeedMenu = false
                                                webViewRef?.evaluateJavascript("setSpeed($speed);", null)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = ApexTheme.colors.dangerSoft,
                            shape = CircleShape,
                            modifier = Modifier.padding(start = 8.dp),
                        ) {
                            Text(
                                text = "● LIVE STREAM",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.danger,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!currentLecture.isLive) {
                            IconButton(
                                onClick = {
                                    onToggleComplete(currentLecture, !isCompleted)
                                    persistCurrent(forceComplete = !isCompleted)
                                },
                                modifier = Modifier.testTag("player_mark_complete"),
                            ) {
                                Icon(
                                    imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                    contentDescription = if (isCompleted) "Completed" else "Mark Complete",
                                    tint = if (isCompleted) ApexTheme.colors.success else ApexTheme.colors.mutedText,
                                )
                            }
                        }
                        if (nextLecture != null) {
                            IconButton(
                                onClick = { switchToLecture(nextLecture) },
                                modifier = Modifier.testTag("player_next_lecture"),
                            ) {
                                Icon(Icons.Outlined.SkipNext, contentDescription = "Next lecture")
                            }
                        }
                    }
                }
                HorizontalDivider(color = ApexTheme.colors.border)
            }
        }

        // Metadata Block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = currentLecture.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = buildString {
                    append(currentLecture.teacherName)
                    if (!currentLecture.isLive) {
                        append(" • ${currentLecture.formattedDuration}")
                        if (livePositionSec >= 5) {
                            append(" • Saved ${formatLectureDuration(livePositionSec)}")
                        }
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = ApexTheme.colors.mutedText,
            )
            if (currentLecture.description.isNotBlank()) {
                Text(
                    text = currentLecture.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = ApexTheme.colors.mutedText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            if (currentLecture.isLive) {
                Surface(
                    color = ApexTheme.colors.tint,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.border),
                    modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Ephemeral Live Chat (Redis Pub/Sub + auto-clear after class) activates in Live Phase B.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Tabs: Up Next | Notes & DPPs
        val tabTitles = listOf(
            "Up Next (${playlist.size})",
            "Notes & DPPs (${currentLecture.attachments.size})",
        )
        PrimaryTabRow(
            selectedTabIndex = activeTab,
            containerColor = ApexTheme.colors.cardSurface,
            indicator = {
                TabRowDefaults.PrimaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(activeTab),
                    width = 48.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            },
            divider = { HorizontalDivider(color = ApexTheme.colors.border) },
        ) {
            tabTitles.forEachIndexed { idx, label ->
                val selected = activeTab == idx
                Tab(
                    selected = selected,
                    onClick = { activeTab = idx },
                    modifier = Modifier.testTag("player_tab_$idx"),
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (selected) MaterialTheme.colorScheme.primary else ApexTheme.colors.mutedText,
                        )
                    },
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (activeTab == 0) {
                items(playlist, key = { it.id }) { lec ->
                    val isCurrent = lec.id == currentLecture.id
                    val done = lec.id in completedLectureIds
                    Surface(
                        color = if (isCurrent) ApexTheme.colors.tint else ApexTheme.colors.cardSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isCurrent) MaterialTheme.colorScheme.primary else ApexTheme.colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { if (!isCurrent) switchToLecture(lec) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = when {
                                    isCurrent -> MaterialTheme.colorScheme.primary
                                    done -> ApexTheme.colors.success
                                    else -> ApexTheme.colors.mutedText
                                },
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lec.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isCurrent) "Playing now • ${lec.formattedDuration}" else "${lec.teacherName} • ${lec.formattedDuration}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else ApexTheme.colors.mutedText,
                                )
                            }
                        }
                    }
                }
            } else {
                if (currentLecture.attachments.isEmpty()) {
                    item {
                        Text(
                            text = "No PDF notes attached to this lecture yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApexTheme.colors.mutedText,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                } else {
                    items(currentLecture.attachments, key = { it.title + it.url }) { att ->
                        val isSaved = downloadedPdfIds.containsKey(att.url.trim().hashCode().toString())
                        SyllabusPdfAttachmentRow(
                            attachment = att,
                            isSavedOffline = isSaved,
                            onDownload = { handleDownloadPdf(att) },
                            onOpen = { handleOpenPdf(att) },
                        )
                    }
                }
            }
        }
    }
}
