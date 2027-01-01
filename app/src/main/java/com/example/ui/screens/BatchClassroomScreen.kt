package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnnouncementItem
import com.example.data.BatchItem
import com.example.data.IstStreakCalculator
import com.example.data.LiveSessionNode
import com.example.data.PaymentConfig
import com.example.data.PlaybackResumeEntry
import com.example.data.SubjectNode
import com.example.data.TestAttemptRecord
import com.example.data.TestPaper
import com.example.data.formatLectureDuration
import com.example.ui.components.ClassroomSkeletonList
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SubjectFolderIllustration
import com.example.ui.components.WhatsAppBrandIcon
import com.example.ui.components.pressScaleModifier
import com.example.ui.theme.ApexTheme

/**
 * Unified, distraction-free Batch Classroom shell shared across EVERY enrolled batch.
 * - Zero purchase clutter, zero locks.
 * - Continue Watching hero card + overall course progress bar.
 * - 4 focused study tabs: Subjects | Live | Tests | Notices.
 */
@Composable
fun BatchClassroomScreen(
    batch: BatchItem,
    subjects: List<SubjectNode>,
    liveSessions: List<LiveSessionNode>,
    announcements: List<AnnouncementItem>,
    paymentConfig: PaymentConfig,
    completedLectureIds: Set<String> = emptySet(),
    continueWatchingEntry: PlaybackResumeEntry? = null,
    isLoadingSubjects: Boolean = false,
    isLoadingLive: Boolean = false,
    isLoadingTests: Boolean = false,
    testPapers: List<TestPaper> = emptyList(),
    testAttempts: List<TestAttemptRecord> = emptyList(),
    hasUnreadAnnouncements: Boolean = false,
    onBack: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenSubject: (SubjectNode) -> Unit,
    onResumeLecture: (PlaybackResumeEntry) -> Unit,
    onJoinLiveSession: (LiveSessionNode) -> Unit,
    onStartTestPaper: (TestPaper) -> Unit = {},
    onNotify: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val tabs = listOf("Subjects", "Live", "Tests", "Notices")
    var selectedTab by remember { mutableIntStateOf(0) }

    val totalLectures = remember(subjects) { subjects.sumOf { it.lectureCount }.coerceAtLeast(0) }
    val completedCount = completedLectureIds.size.coerceAtMost(totalLectures.coerceAtLeast(completedLectureIds.size))
    val overallProgress = remember(completedCount, totalLectures) {
        if (totalLectures > 0) (completedCount.toFloat() / totalLectures.toFloat()).coerceIn(0f, 1f) else 0f
    }
    val liveNowCount = remember(liveSessions) { liveSessions.count { it.isLiveNow } }

    fun openExternalUrl(url: String) {
        if (url.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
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
                            modifier = Modifier.testTag("classroom_batch_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to My Classroom",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = batch.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ApexTheme.colors.success,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = buildString {
                                        append("ENROLLED • ${batch.medium}")
                                        if (totalLectures > 0) {
                                            append(" • ${(overallProgress * 100).toInt()}% done")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ApexTheme.colors.success,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val phone = paymentConfig.whatsappNumber.filter { it.isDigit() }
                                if (phone.isNotBlank()) {
                                    openExternalUrl("https://wa.me/$phone?text=Hi%2C+I+need+help+in+${Uri.encode(batch.title)}")
                                }
                            },
                            modifier = Modifier.testTag("classroom_whatsapp_help"),
                        ) {
                            WhatsAppBrandIcon(size = 24.dp)
                        }
                        IconButton(
                            onClick = onOpenAnnouncements,
                            modifier = Modifier.testTag("classroom_batch_bell"),
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsNone,
                                    contentDescription = "Announcements",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                                if (hasUnreadAnnouncements) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.TopEnd)
                                            .background(ApexTheme.colors.danger, CircleShape),
                                    )
                                }
                            }
                        }
                    }

                    // Course completion bar
                    LinearProgressIndicator(
                        progress = { overallProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = ApexTheme.colors.success,
                        trackColor = ApexTheme.colors.tint,
                        strokeCap = StrokeCap.Butt,
                    )

                    PrimaryTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = ApexTheme.colors.cardSurface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        indicator = {
                            TabRowDefaults.PrimaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(selectedTab),
                                width = 38.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        divider = { HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.border) },
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            val isSelected = selectedTab == idx
                            Tab(
                                selected = isSelected,
                                onClick = { selectedTab = idx },
                                modifier = Modifier.testTag("classroom_room_tab_$idx"),
                                text = {
                                    val badge = when (idx) {
                                        0 -> if (subjects.isNotEmpty()) " (${subjects.size})" else ""
                                        1 -> if (liveNowCount > 0) " ●" else if (liveSessions.isNotEmpty()) " (${liveSessions.size})" else ""
                                        2 -> if (testPapers.isNotEmpty()) " (${testPapers.size})" else ""
                                        else -> if (announcements.isNotEmpty()) " (${announcements.size})" else ""
                                    }
                                    Text(
                                        text = "$label$badge",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = when {
                                            idx == 1 && liveNowCount > 0 && !isSelected -> ApexTheme.colors.danger
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            else -> ApexTheme.colors.mutedText
                                        },
                                        maxLines = 1,
                                    )
                                },
                            )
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
            // Continue Watching Hero Card (visible on Subjects tab when student has resume history)
            if (selectedTab == 0 && continueWatchingEntry != null) {
                ContinueWatchingCard(
                    entry = continueWatchingEntry,
                    onClick = { onResumeLecture(continueWatchingEntry) },
                )
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "batch_classroom_tab",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { tab ->
                when (tab) {
                    0 -> if (isLoadingSubjects && subjects.isEmpty()) {
                        ClassroomSkeletonList(count = 5)
                    } else {
                        ClassroomSubjectsList(
                            subjects = subjects,
                            onSubjectClick = onOpenSubject,
                        )
                    }
                    1 -> if (isLoadingLive && liveSessions.isEmpty()) {
                        ClassroomSkeletonList(count = 3)
                    } else {
                        ClassroomLiveSessionsList(
                            sessions = liveSessions,
                            onJoinLive = onJoinLiveSession,
                            onRemind = { session ->
                                onNotify("Reminder noted for ${session.subjectName} live class!")
                            },
                        )
                    }
                    2 -> if (isLoadingTests && testPapers.isEmpty()) {
                        ClassroomSkeletonList(count = 3)
                    } else {
                        ClassroomTestsList(
                            tests = testPapers,
                            attempts = testAttempts,
                            onStartTest = onStartTestPaper,
                        )
                    }
                    else -> ClassroomNoticesList(
                        announcements = announcements,
                        onOpenLink = { url -> openExternalUrl(url) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    entry: PlaybackResumeEntry,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.onBackground,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("classroom_continue_watching"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Resume lecture",
                            tint = ApexTheme.colors.cardSurface,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "CONTINUE WATCHING • ${entry.subjectName.uppercase()}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = ApexTheme.colors.cardSurface.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.lectureTitle.ifBlank { "Last watched lecture" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = ApexTheme.colors.cardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatLectureDuration(entry.positionSeconds),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = ApexTheme.colors.cardSurface,
                )
            }
            LinearProgressIndicator(
                progress = { entry.progressFraction.coerceIn(0.04f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = ApexTheme.colors.success,
                trackColor = ApexTheme.colors.cardSurface.copy(alpha = 0.22f),
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun ClassroomSubjectsList(
    subjects: List<SubjectNode>,
    onSubjectClick: (SubjectNode) -> Unit,
) {
    if (subjects.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Outlined.MenuBook,
                title = "Subjects syncing soon",
                description = "Your enrolled batch subjects, chapters, and unlisted lectures will appear here automatically.",
                actionLabel = null,
                onActionClick = null,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(subjects, key = { it.id }, contentType = { "subject_node" }) { subject ->
            val interaction = remember { MutableInteractionSource() }
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScaleModifier(interaction, pressedScale = 0.985f)
                    .clickable(interactionSource = interaction, indication = null) { onSubjectClick(subject) }
                    .testTag("classroom_subject_${subject.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SubjectFolderIllustration(iconKey = subject.iconKey, size = 48.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = subject.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${subject.chapterCount} Chapters • ${subject.lectureCount} Lectures • ${subject.pdfCount} PDFs",
                            style = MaterialTheme.typography.bodySmall,
                            color = ApexTheme.colors.mutedText,
                        )
                        Text(
                            text = "Unlocked • Tap to open syllabus",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ApexTheme.colors.success,
                        )
                    }
                    Surface(
                        color = ApexTheme.colors.tint,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open syllabus",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassroomLiveSessionsList(
    sessions: List<LiveSessionNode>,
    onJoinLive: (LiveSessionNode) -> Unit,
    onRemind: (LiveSessionNode) -> Unit,
) {
    if (sessions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Outlined.LiveTv,
                title = "No live classes scheduled right now",
                description = "Upcoming unlisted YouTube live classes and doubt marathons will appear here.",
                actionLabel = null,
                onActionClick = null,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(sessions, key = { it.id }, contentType = { "live_session" }) { session ->
            val istLabel = remember(session.scheduledStartMillis) {
                if (session.scheduledStartMillis > 0L) {
                    IstStreakCalculator.formatReadableIstDateTime(session.scheduledStartMillis)
                } else "Scheduled IST"
            }
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (session.isLiveNow) ApexTheme.colors.danger else ApexTheme.colors.borderStrong,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_session_card_${session.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = if (session.isLiveNow) ApexTheme.colors.dangerSoft else ApexTheme.colors.amber.background,
                            shape = CircleShape,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LiveTv,
                                    contentDescription = null,
                                    tint = if (session.isLiveNow) ApexTheme.colors.danger else ApexTheme.colors.amber.foreground,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = if (session.isLiveNow) "LIVE NOW" else "UPCOMING",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (session.isLiveNow) ApexTheme.colors.danger else ApexTheme.colors.amber.foreground,
                                )
                            }
                        }
                        Text(
                            text = session.subjectName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ApexTheme.colors.mutedText,
                        )
                    }
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${session.teacherName} • $istLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = ApexTheme.colors.mutedText,
                    )
                    Button(
                        onClick = { if (session.isLiveNow) onJoinLive(session) else onRemind(session) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (session.isLiveNow) ApexTheme.colors.danger else MaterialTheme.colorScheme.onBackground,
                            contentColor = ApexTheme.colors.cardSurface,
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(
                            imageVector = if (session.isLiveNow) Icons.Rounded.PlayArrow else Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (session.isLiveNow) "Join Live Class" else "Notify Me (Phase B)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassroomTestsList(
    tests: List<TestPaper>,
    attempts: List<TestAttemptRecord>,
    onStartTest: (TestPaper) -> Unit,
) {
    val attemptsByTest = remember(attempts) {
        attempts.groupBy { it.testId }
    }
    if (tests.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Outlined.Quiz,
                title = "No tests scheduled yet",
                description = "Weekly MCQ mocks and board objective papers will appear here.",
                actionLabel = null,
                onActionClick = null,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(tests, key = { it.id }, contentType = { "classroom_test" }) { test ->
            val testHistory = attemptsByTest[test.id].orEmpty()
            val bestPercent = testHistory.maxOfOrNull { it.percentScore }
            val hasAttempted = testHistory.isNotEmpty()
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onStartTest(test) }
                    .testTag("classroom_test_card_${test.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            color = ApexTheme.colors.amber.background,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Quiz,
                                    contentDescription = null,
                                    tint = ApexTheme.colors.amber.foreground,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (test.subjectName.isNotBlank()) {
                                    Surface(color = ApexTheme.colors.primarySoft, shape = CircleShape) {
                                        Text(
                                            text = test.subjectName.uppercase(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                if (bestPercent != null) {
                                    Surface(color = ApexTheme.colors.successSoft, shape = CircleShape) {
                                        Text(
                                            text = "BEST $bestPercent%",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = ApexTheme.colors.success,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = test.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = ApexTheme.colors.mutedText,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${test.totalQuestions} Qs • ${test.durationMinutes} min • ${test.markingLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (hasAttempted) "${testHistory.size} attempt${if (testHistory.size > 1) "s" else ""} saved"
                            else "${test.dateLabel} • Bilingual HI/EN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ApexTheme.colors.mutedText,
                        )
                        Button(
                            onClick = { onStartTest(test) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (hasAttempted) ApexTheme.colors.primarySoft else MaterialTheme.colorScheme.onBackground,
                                contentColor = if (hasAttempted) MaterialTheme.colorScheme.primary else ApexTheme.colors.cardSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(40.dp)
                                .testTag("classroom_start_test_${test.id}"),
                        ) {
                            Text(
                                text = if (hasAttempted) "Reattempt" else "Start Test",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassroomNoticesList(
    announcements: List<AnnouncementItem>,
    onOpenLink: (String) -> Unit,
) {
    if (announcements.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Outlined.Campaign,
                title = "No classroom notices yet",
                description = "Class updates, live links, and exam reminders will appear here.",
                actionLabel = null,
                onActionClick = null,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(announcements, key = { it.id }, contentType = { "classroom_notice" }) { item ->
            AnnouncementFeedCard(
                item = item,
                onOpenLink = { onOpenLink(item.liveLink) },
            )
        }
    }
}
