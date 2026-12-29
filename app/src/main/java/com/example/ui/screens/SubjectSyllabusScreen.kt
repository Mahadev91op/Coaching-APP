package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.BatchItem
import com.example.data.BatchSubjectFolder
import com.example.data.ChapterNode
import com.example.data.ClassroomRepository
import com.example.data.DownloadCompletionObserver
import com.example.data.LectureAttachment
import com.example.data.LectureNode
import com.example.data.PdfDownloadHelper
import com.example.data.PlaybackResumeEntry
import com.example.data.SubjectNode
import com.example.data.formatLectureDuration
import com.example.ui.components.ClassroomSkeletonList
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SubjectFolderIllustration
import com.example.ui.components.batchBannerDrawable
import com.example.ui.components.shimmerPlaceholder
import com.example.ui.theme.ApexTheme
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.launch

private enum class SyllabusFilter(val label: String) {
    ALL("All Chapters"),
    UNWATCHED("Unwatched"),
    WITH_PDFS("With PDFs"),
}

/**
 * Dedicated Subject -> Chapter -> Lecture syllabus view with cursor pagination,
 * client-side filters, resume progress bars, and DownloadManager offline PDF actions.
 */
@Composable
fun SubjectSyllabusScreen(
    batch: BatchItem,
    subject: SubjectNode,
    legacyFolders: List<BatchSubjectFolder>,
    classroomRepo: ClassroomRepository,
    completedLectureIds: Set<String>,
    resumeMap: Map<String, PlaybackResumeEntry>,
    downloadedPdfIds: Map<String, Long>,
    onBack: () -> Unit,
    onPlayLecture: (LectureNode, List<LectureNode>) -> Unit,
    onToggleComplete: (LectureNode, Boolean) -> Unit,
    onPdfDownloaded: (url: String, downloadId: Long) -> Unit,
    onNotify: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    DownloadCompletionObserver(
        trackedDownloadIds = downloadedPdfIds.values.toSet(),
        onDownloadComplete = {
            onNotify("PDF saved offline! Tap the open icon anytime to read.")
        },
    )

    var chapters by remember(batch.id, subject.id) { mutableStateOf<List<ChapterNode>>(emptyList()) }
    var chaptersCursor by remember(batch.id, subject.id) { mutableStateOf<DocumentSnapshot?>(null) }
    var chaptersHasMore by remember(batch.id, subject.id) { mutableStateOf(false) }
    var isLoadingChapters by remember(batch.id, subject.id) { mutableStateOf(true) }
    var isLoadingMoreChapters by remember(batch.id, subject.id) { mutableStateOf(false) }

    var activeFilter by remember { mutableStateOf(SyllabusFilter.ALL) }
    var expandedChapterIds by remember(subject.id) { mutableStateOf<Set<String>>(emptySet()) }

    val lecturesByChapter = remember(batch.id, subject.id) {
        mutableStateMapOf<String, List<LectureNode>>()
    }
    val lectureCursors = remember(batch.id, subject.id) {
        mutableStateMapOf<String, DocumentSnapshot?>()
    }
    val lectureHasMore = remember(batch.id, subject.id) {
        mutableStateMapOf<String, Boolean>()
    }
    val loadingChapters = remember(batch.id, subject.id) {
        mutableStateMapOf<String, Boolean>()
    }

    val fallbackBanner = remember(batch.bannerKey, batch.board, batch.classTag) {
        batchBannerDrawable(batch.bannerKey, batch.board, batch.classTag)
    }

    suspend fun fetchLecturesForChapter(chapterId: String, append: Boolean = false) {
        if (loadingChapters[chapterId] == true) return
        loadingChapters[chapterId] = true
        val cursor = if (append) lectureCursors[chapterId] else null
        val page = classroomRepo.loadLecturesPage(
            batchId = batch.id,
            subjectId = subject.id,
            chapterId = chapterId,
            cursor = cursor,
            legacyFolders = legacyFolders,
        )
        val existing = if (append) lecturesByChapter[chapterId].orEmpty() else emptyList()
        lecturesByChapter[chapterId] = (existing + page.items).distinctBy { it.id }
        lectureCursors[chapterId] = page.lastCursor
        lectureHasMore[chapterId] = page.hasMore
        loadingChapters[chapterId] = false
    }

    LaunchedEffect(batch.id, subject.id) {
        isLoadingChapters = true
        val firstPage = classroomRepo.loadChaptersPage(
            batchId = batch.id,
            subjectId = subject.id,
            legacyFolders = legacyFolders,
        )
        chapters = firstPage.items
        chaptersCursor = firstPage.lastCursor
        chaptersHasMore = firstPage.hasMore
        isLoadingChapters = false

        // Auto-expand the first chapter for instant scanability
        val firstChapter = firstPage.items.firstOrNull()
        if (firstChapter != null) {
            expandedChapterIds = setOf(firstChapter.id)
            fetchLecturesForChapter(firstChapter.id, append = false)
        }
    }

    val completedInSubject by remember(lecturesByChapter.toMap(), completedLectureIds, resumeMap) {
        derivedStateOf {
            completedLectureIds.count { id ->
                lecturesByChapter.values.flatten().any { it.id == id }
            }
        }
    }

    val filteredChapters by remember(chapters, activeFilter, lecturesByChapter.toMap(), completedLectureIds) {
        derivedStateOf {
            when (activeFilter) {
                SyllabusFilter.ALL -> chapters
                SyllabusFilter.WITH_PDFS -> chapters.filter { it.pdfCount > 0 }
                SyllabusFilter.UNWATCHED -> chapters.filter { ch ->
                    val lecs = lecturesByChapter[ch.id]
                    if (lecs.isNullOrEmpty()) true else lecs.any { it.id !in completedLectureIds }
                }
            }
        }
    }

    fun handleDownloadPdf(attachment: LectureAttachment) {
        PdfDownloadHelper.enqueuePdfDownload(context, attachment.title, attachment.url)
            .onSuccess { res ->
                onPdfDownloaded(attachment.url, res.downloadId)
                onNotify("Saving \"${res.fileName}\" offline… Check notification bar")
            }
            .onFailure { err ->
                onNotify(err.message ?: "Could not start PDF download.")
            }
    }

    fun handleOpenPdf(attachment: LectureAttachment) {
        val dlId = downloadedPdfIds[attachment.url.trim().hashCode().toString()]
        PdfDownloadHelper.openPdfExternal(context, attachment.url, dlId)
            .onFailure { err ->
                onNotify(err.message ?: "No PDF viewer app found.")
            }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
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
                            modifier = Modifier.testTag("syllabus_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Classroom",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        SubjectFolderIllustration(iconKey = subject.iconKey, size = 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = subject.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${chapters.size.coerceAtLeast(subject.chapterCount)} chapters • ${subject.lectureCount} lectures • ${subject.pdfCount} PDFs",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val progressRatio = if (subject.lectureCount > 0) {
                        (completedInSubject.toFloat() / subject.lectureCount.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = ApexTheme.colors.success,
                        trackColor = ApexTheme.colors.tint,
                        strokeCap = StrokeCap.Butt,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SyllabusFilter.entries.forEach { filter ->
                            val selected = activeFilter == filter
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.tint,
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { activeFilter = filter }
                                    .testTag("syllabus_filter_${filter.name.lowercase()}"),
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (selected) ApexTheme.colors.cardSurface else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = ApexTheme.colors.border)
                }
            }
        },
    ) { innerPadding ->
        if (isLoadingChapters) {
            ClassroomSkeletonList(
                count = 4,
                modifier = Modifier.padding(innerPadding),
            )
            return@Scaffold
        }

        if (filteredChapters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = if (activeFilter == SyllabusFilter.ALL) "Chapters uploading soon" else "No chapters match filter",
                    description = "New lectures and PDF notes will sync automatically as teachers publish them.",
                    actionLabel = if (activeFilter != SyllabusFilter.ALL) "Show All Chapters" else null,
                    onActionClick = { activeFilter = SyllabusFilter.ALL },
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(filteredChapters, key = { it.id }, contentType = { "chapter_accordion" }) { chapter ->
                val isExpanded = chapter.id in expandedChapterIds
                val chapterLectures = lecturesByChapter[chapter.id].orEmpty()
                val isChapterLoading = loadingChapters[chapter.id] == true
                val hasMoreLectures = lectureHasMore[chapter.id] == true
                val chapterCompleted = chapterLectures.count { it.id in completedLectureIds }
                val uniqueAttachments = remember(chapterLectures) {
                    chapterLectures.flatMap { it.attachments }.distinctBy { it.title + it.url }
                }

                Surface(
                    color = ApexTheme.colors.cardSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chapter_card_${chapter.id}"),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isExpanded) {
                                        expandedChapterIds = expandedChapterIds - chapter.id
                                    } else {
                                        expandedChapterIds = expandedChapterIds + chapter.id
                                        if (!lecturesByChapter.containsKey(chapter.id)) {
                                            scope.launch { fetchLecturesForChapter(chapter.id) }
                                        }
                                    }
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (chapter.isNew) {
                                        Surface(
                                            color = ApexTheme.colors.dangerSoft,
                                            shape = RoundedCornerShape(6.dp),
                                        ) {
                                            Text(
                                                text = "NEW",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = ApexTheme.colors.danger,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = chapter.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                val doneLabel = if (chapterLectures.isNotEmpty()) {
                                    " • $chapterCompleted/${chapterLectures.size} watched"
                                } else ""
                                Text(
                                    text = "${chapter.lectureCount.coerceAtLeast(chapterLectures.size)} lectures • ${chapter.pdfCount.coerceAtLeast(uniqueAttachments.size)} PDFs$doneLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.mutedText,
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse chapter" else "Expand chapter",
                                tint = ApexTheme.colors.mutedText,
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                HorizontalDivider(color = ApexTheme.colors.border)

                                if (isChapterLoading && chapterLectures.isEmpty()) {
                                    repeat(2) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .shimmerPlaceholder(),
                                        )
                                    }
                                } else if (chapterLectures.isEmpty()) {
                                    Text(
                                        text = "Lectures for this chapter will appear here as classes go live.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ApexTheme.colors.mutedText,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                } else {
                                    chapterLectures.forEach { lecture ->
                                        val isDone = lecture.id in completedLectureIds
                                        val resume = resumeMap[lecture.id]
                                        SyllabusLectureRow(
                                            lecture = lecture,
                                            fallbackBanner = fallbackBanner,
                                            isCompleted = isDone,
                                            resumeEntry = resume,
                                            onPlay = { onPlayLecture(lecture, chapterLectures) },
                                            onToggleComplete = { onToggleComplete(lecture, !isDone) },
                                        )
                                    }

                                    if (hasMoreLectures) {
                                        OutlinedButton(
                                            onClick = { scope.launch { fetchLecturesForChapter(chapter.id, append = true) } },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = if (isChapterLoading) "Loading more lectures…" else "Load More Lectures",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    if (uniqueAttachments.isNotEmpty()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "CHAPTER NOTES & DPPs",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.6.sp,
                                            color = ApexTheme.colors.mutedText,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                        uniqueAttachments.forEach { att ->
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
                }
            }

            if (chaptersHasMore) {
                item {
                    OutlinedButton(
                        onClick = {
                            if (!isLoadingMoreChapters) {
                                isLoadingMoreChapters = true
                                scope.launch {
                                    val next = classroomRepo.loadChaptersPage(
                                        batchId = batch.id,
                                        subjectId = subject.id,
                                        cursor = chaptersCursor,
                                        legacyFolders = legacyFolders,
                                    )
                                    chapters = (chapters + next.items).distinctBy { it.id }
                                    chaptersCursor = next.lastCursor
                                    chaptersHasMore = next.hasMore
                                    isLoadingMoreChapters = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(
                            text = if (isLoadingMoreChapters) "Loading chapters…" else "Load More Chapters",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyllabusLectureRow(
    lecture: LectureNode,
    fallbackBanner: Int,
    isCompleted: Boolean,
    resumeEntry: PlaybackResumeEntry?,
    onPlay: () -> Unit,
    onToggleComplete: () -> Unit,
) {
    Surface(
        color = ApexTheme.colors.tint.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isCompleted) ApexTheme.colors.success.copy(alpha = 0.35f) else ApexTheme.colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onPlay)
            .testTag("lecture_row_${lecture.id}"),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(106.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.onBackground),
            ) {
                AsyncImage(
                    model = lecture.resolvedThumbnailUrl.ifBlank { fallbackBanner },
                    contentDescription = lecture.title,
                    placeholder = painterResource(fallbackBanner),
                    error = painterResource(fallbackBanner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .align(Alignment.Center)
                        .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play lecture",
                        tint = ApexTheme.colors.cardSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(5.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp),
                ) {
                    Text(
                        text = lecture.formattedDuration,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ApexTheme.colors.cardSurface,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                if (resumeEntry != null && resumeEntry.progressFraction > 0.02f) {
                    LinearProgressIndicator(
                        progress = { if (isCompleted) 1f else resumeEntry.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter),
                        color = ApexTheme.colors.success,
                        trackColor = ApexTheme.colors.cardSurface.copy(alpha = 0.4f),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = lecture.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append(lecture.teacherName)
                        if (lecture.attachments.isNotEmpty()) append(" • ${lecture.attachments.size} PDF")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isCompleted) {
                    Text(
                        text = "Completed",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ApexTheme.colors.success,
                    )
                } else if (resumeEntry != null && resumeEntry.positionSeconds >= 10) {
                    Text(
                        text = "Resume from ${formatLectureDuration(resumeEntry.positionSeconds)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.testTag("lecture_complete_${lecture.id}"),
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = if (isCompleted) "Mark unwatched" else "Mark completed",
                    tint = if (isCompleted) ApexTheme.colors.success else ApexTheme.colors.mutedText,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
fun SyllabusPdfAttachmentRow(
    attachment: LectureAttachment,
    isSavedOffline: Boolean,
    onDownload: () -> Unit,
    onOpen: () -> Unit,
) {
    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = if (attachment.type.equals("DPP", ignoreCase = true)) {
                    ApexTheme.colors.amber.background
                } else {
                    ApexTheme.colors.dangerSoft
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.PictureAsPdf,
                        contentDescription = null,
                        tint = if (attachment.type.equals("DPP", ignoreCase = true)) {
                            ApexTheme.colors.amber.foreground
                        } else {
                            ApexTheme.colors.danger
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = attachment.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOf(attachment.type, attachment.sizeLabel, if (isSavedOffline) "Saved Offline" else "")
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSavedOffline) ApexTheme.colors.success else ApexTheme.colors.mutedText,
                )
            }
            IconButton(
                onClick = onDownload,
                modifier = Modifier.testTag("pdf_download_${attachment.title.hashCode()}"),
            ) {
                Icon(
                    imageVector = if (isSavedOffline) Icons.Rounded.DownloadDone else Icons.Outlined.Download,
                    contentDescription = if (isSavedOffline) "Download again" else "Save offline",
                    tint = if (isSavedOffline) ApexTheme.colors.success else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(
                onClick = onOpen,
                modifier = Modifier.testTag("pdf_open_${attachment.title.hashCode()}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenInNew,
                    contentDescription = "Open PDF",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
