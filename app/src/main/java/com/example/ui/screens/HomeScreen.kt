package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.config.WhiteLabelConfig
import com.example.data.BatchItem
import com.example.data.Enrollment
import com.example.data.IstStreakCalculator
import com.example.data.LegalTopic
import com.example.data.LiveSessionNode
import com.example.data.NewChapterAlertItem
import com.example.data.PlaybackResumeEntry
import com.example.data.formatLectureDuration
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.ExploreTileIllustration
import com.example.ui.components.HomeBatchRowSkeleton
import com.example.ui.components.StylishHamburgerButton
import com.example.ui.components.SubjectFolderIllustration
import com.example.ui.components.batchBannerDrawable
import com.example.ui.components.pressScaleModifier
import com.example.ui.theme.ApexTheme

private fun timeAwareGreeting(): String = IstStreakCalculator.greetingForIst()

private data class HomeHeroSlide(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val drawableRes: Int,
    val isPrimaryAccent: Boolean,
    val onAction: () -> Unit,
)

@Composable
fun HomeScreen(
    displayName: String,
    streakDays: Long,
    lastActiveDateIst: String? = null,
    selectedGoalLabel: String,
    batches: List<BatchItem>,
    enrollments: List<Enrollment>,
    savedCount: Int = 0,
    enrolledBatchIds: Set<String> = emptySet(),
    bookmarkedIds: Set<String> = emptySet(),
    isBatchesLoading: Boolean = false,
    batchesError: String? = null,
    hasUnreadAnnouncements: Boolean = false,
    featuredLiveSession: Pair<BatchItem, LiveSessionNode>? = null,
    continueWatchingEntry: PlaybackResumeEntry? = null,
    newChapterAlert: NewChapterAlertItem? = null,
    onOpenMenu: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onChangeGoal: () -> Unit,
    onExploreBatches: () -> Unit,
    onExploreNotes: () -> Unit,
    onOpenClasses: () -> Unit,
    onOpenSaved: () -> Unit = onOpenClasses,
    onOpenBatchDetail: (BatchItem) -> Unit,
    onEnterClassroom: (BatchItem) -> Unit = onOpenBatchDetail,
    onJoinLiveSession: (BatchItem, LiveSessionNode) -> Unit = { _, _ -> },
    onResumeLecture: (PlaybackResumeEntry) -> Unit = {},
    onOpenNewChapter: (NewChapterAlertItem) -> Unit = {},
    onToggleBatchBookmark: (BatchItem) -> Unit = {},
    onRetryBatches: (() -> Unit)? = null,
    onOpenLegal: (LegalTopic) -> Unit,
) {
    var showStreakDialog by remember { mutableStateOf(false) }
    val firstName = remember(displayName) {
        displayName.trim().substringBefore(" ").ifBlank { "Student" }
    }
    val greeting = remember { timeAwareGreeting() }

    // Goal-scored Top Batches (single source of truth with Batches tab)
    val topBatches = remember(batches, selectedGoalLabel) {
        val enabled = batches.filter { it.isEnabled }
        val scored = if (selectedGoalLabel.isBlank()) {
            enabled
        } else {
            val matched = enabled
                .map { it to it.goalMatchScore(selectedGoalLabel) }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .map { it.first }
            matched.ifEmpty { enabled }
        }
        scored.take(4)
    }

    val activeEnrollment = remember(enrollments) {
        enrollments.maxByOrNull { it.updatedAt?.seconds ?: 0L }
    }

    val firstDemoBatch = remember(topBatches) {
        topBatches.firstOrNull { it.demoVideos.isNotEmpty() } ?: topBatches.firstOrNull()
    }

    val heroSlides = remember(selectedGoalLabel, firstDemoBatch) {
        listOf(
            HomeHeroSlide(
                id = "hero_study",
                badge = "LIVE BATCHES 2027",
                title = "Clear concepts.\nScore your best.",
                subtitle = "Structured live classes, crisp notes & weekly mock tests for your goal.",
                ctaLabel = "Explore Batches",
                drawableRes = R.drawable.img_home_hero_study_1798469183051,
                isPrimaryAccent = true,
                onAction = onExploreBatches,
            ),
            HomeHeroSlide(
                id = "hero_focus",
                badge = "FREE DEMO CLASSES",
                title = "Study calm,\nstay consistent.",
                subtitle = "Watch full teacher demos and syllabus breakdowns before enrolling.",
                ctaLabel = "Watch Demos",
                drawableRes = R.drawable.img_home_hero_focus_1798470387798,
                isPrimaryAccent = false,
                onAction = {
                    if (firstDemoBatch != null) onOpenBatchDetail(firstDemoBatch)
                    else onExploreBatches()
                },
            ),
        )
    }

    val pagerState = rememberPagerState(pageCount = { heroSlides.size })

    // One-shot Astryx subtle staggered entrance motion
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.045f)
    val emeraldGlow = ApexTheme.colors.success.copy(alpha = 0.04f)
    val gridLineColor = ApexTheme.colors.border.copy(alpha = 0.5f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // 1. Unified Sleek Header (matches Batches hamburger & bell chrome)
        HomeTopBar(
            greeting = greeting,
            firstName = firstName,
            streakDays = streakDays,
            hasUnreadAnnouncements = hasUnreadAnnouncements,
            onStreakClick = { showStreakDialog = true },
            onOpenMenu = onOpenMenu,
            onOpenAnnouncements = onOpenAnnouncements,
        )

        // 2. Clean Scrollable Essentials Feed (Astryx 4.dp spacing scale)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    // Subtle airy editorial geometry in top background zone
                    drawCircle(
                        color = primaryGlow,
                        radius = size.width * 0.45f,
                        center = Offset(size.width * 0.92f, 40f),
                    )
                    drawCircle(
                        color = emeraldGlow,
                        radius = size.width * 0.36f,
                        center = Offset(size.width * 0.08f, 160f),
                    )
                    drawLine(
                        color = gridLineColor,
                        start = Offset(0f, 1f),
                        end = Offset(size.width, 1f),
                        strokeWidth = 1f,
                    )
                },
            contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Goal Switcher Pill (scrolls away cleanly instead of sticking)
            item(key = "home_goal_pill", contentType = "goal_pill") {
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(260, easing = FastOutSlowInEasing)) { 14 },
                ) {
                    HomeGoalSwitcherPill(
                        selectedGoalLabel = selectedGoalLabel,
                        onChangeGoal = onChangeGoal,
                    )
                }
            }

            // Live Class Banner (when an enrolled batch has a LIVE or upcoming session)
            if (featuredLiveSession != null) {
                item(key = "home_live_banner", contentType = "live_banner") {
                    HomeLiveSessionCard(
                        batch = featuredLiveSession.first,
                        session = featuredLiveSession.second,
                        onJoinClick = { onJoinLiveSession(featuredLiveSession.first, featuredLiveSession.second) },
                        onOpenBatchClick = { onEnterClassroom(featuredLiveSession.first) },
                    )
                }
            }

            // Continue Watching Card (local DataStore resume — zero Firestore reads)
            if (continueWatchingEntry != null) {
                item(key = "home_continue_watching", contentType = "continue_watching") {
                    HomeContinueWatchingCard(
                        entry = continueWatchingEntry,
                        onClick = { onResumeLecture(continueWatchingEntry) },
                    )
                }
            }

            // Compact New Chapter Alert Pill (derived from cached syllabus — no 24h cap)
            if (newChapterAlert != null) {
                item(key = "home_new_chapter_alert", contentType = "new_chapter_alert") {
                    HomeNewChapterAlertPill(
                        alert = newChapterAlert,
                        onClick = { onOpenNewChapter(newChapterAlert) },
                    )
                }
            }

            // Editorial 2-Slide Hero Pager with fresh generated 16:9 minimal illustrations
            item(key = "home_hero_pager", contentType = "hero_pager") {
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(280, delayMillis = 40, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(300, delayMillis = 40, easing = FastOutSlowInEasing)) { 18 },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            HomeHeroCard(slide = heroSlides[page])
                        }
                        // Animated Astryx Pill Indicators
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(heroSlides.size) { index ->
                                val isSelected = pagerState.currentPage == index
                                val dotWidth by animateDpAsState(
                                    targetValue = if (isSelected) 22.dp else 6.dp,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                    label = "hero_dot_width",
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .height(6.dp)
                                        .width(dotWidth)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.onBackground
                                            else ApexTheme.colors.borderStrong,
                                        ),
                                )
                            }
                        }
                    }
                }
            }

            // 2 × 2 Quick Grid (only the 4 essentials)
            item(key = "home_quick_grid", contentType = "quick_grid") {
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(300, delayMillis = 80, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(320, delayMillis = 80, easing = FastOutSlowInEasing)) { 20 },
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Quick Access",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HomeQuickTile(
                                title = "Live Batches",
                                subtitle = "Classes & PDFs",
                                modifier = Modifier.weight(1f),
                                testTag = "home_tile_batches",
                                onClick = onExploreBatches,
                                illustration = {
                                    ExploreTileIllustration(key = "free_classes", size = 40.dp)
                                },
                            )
                            HomeQuickTile(
                                title = "Notes Store",
                                subtitle = "Handwritten",
                                modifier = Modifier.weight(1f),
                                testTag = "home_tile_notes",
                                onClick = onExploreNotes,
                                illustration = {
                                    ExploreTileIllustration(key = "notes", size = 40.dp)
                                },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HomeQuickTile(
                                title = "My Classes",
                                subtitle = if (enrollments.isNotEmpty()) "${enrollments.size} enrolled" else "Saved & active",
                                modifier = Modifier.weight(1f),
                                testTag = "home_tile_classes",
                                onClick = onOpenClasses,
                                illustration = {
                                    SubjectFolderIllustration(iconKey = "books", size = 40.dp)
                                },
                            )
                            HomeQuickTile(
                                title = "Test Series",
                                subtitle = "Mock & PYQs",
                                modifier = Modifier.weight(1f),
                                testTag = "home_tile_tests",
                                onClick = {
                                    if (firstDemoBatch != null) onOpenBatchDetail(firstDemoBatch)
                                    else onExploreBatches()
                                },
                                illustration = {
                                    ExploreTileIllustration(key = "tests", size = 40.dp)
                                },
                            )
                        }
                    }
                }
            }

            // Active Class / Continue Learning (clean, focused, actionable)
            item(key = "home_active_class", contentType = "active_class") {
                ContinueLearningCard(
                    activeEnrollment = activeEnrollment,
                    streakDays = streakDays,
                    onOpenClasses = onOpenClasses,
                    onExploreBatches = onExploreBatches,
                )
            }

            // Saved Batches & Notes Quick Shortcut (front and center per user preference)
            item(key = "home_saved_shortcut", contentType = "saved_shortcut") {
                HomeSavedShortcutCard(
                    savedCount = savedCount,
                    onOpenSaved = onOpenSaved,
                )
            }

            // Top Goal-Matched Batches Horizontal Strip (single source of truth -> opens BatchDetail/Classroom)
            if (isBatchesLoading && batches.isEmpty()) {
                item(key = "home_top_batches_skeleton", contentType = "top_batches_skeleton") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Top Batches for You",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        HomeBatchRowSkeleton()
                    }
                }
            } else if (topBatches.isNotEmpty()) {
                item(key = "home_top_batches", contentType = "top_batches") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Top Batches for You",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = if (selectedGoalLabel.isNotBlank()) "Matched to $selectedGoalLabel"
                                    else "Popular picks across boards & exams",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "View all",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onExploreBatches)
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                                    .testTag("home_view_all_batches"),
                            )
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = topBatches,
                                key = { it.id },
                                contentType = { "home_batch_card" },
                            ) { batch ->
                                val isEnrolled = batch.id in enrolledBatchIds
                                val isBookmarked = batch.id in bookmarkedIds
                                HomeTopBatchCard(
                                    batch = batch,
                                    isEnrolled = isEnrolled,
                                    isBookmarked = isBookmarked,
                                    onToggleBookmark = { onToggleBatchBookmark(batch) },
                                    onClick = {
                                        if (isEnrolled) onEnterClassroom(batch) else onOpenBatchDetail(batch)
                                    },
                                )
                            }
                        }
                    }
                }
            } else if (batchesError != null) {
                item(key = "home_batches_error", contentType = "batches_error") {
                    Surface(
                        color = ApexTheme.colors.cardSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Could not load live batches",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = batchesError,
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.slateText,
                            )
                            if (onRetryBatches != null) {
                                Button(
                                    onClick = onRetryBatches,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.testTag("home_batches_retry_button"),
                                ) {
                                    Text("Retry", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "home_batches_empty", contentType = "batches_empty") {
                    Surface(
                        color = ApexTheme.colors.cardSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "No batches published yet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Live batches added in the Admin Panel will appear here right away.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.slateText,
                            )
                            if (onRetryBatches != null) {
                                TextButton(
                                    onClick = onRetryBatches,
                                    modifier = Modifier.testTag("home_batches_refresh_button"),
                                ) {
                                    Text("Refresh", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Minimal Classic Brand & Legal Footer
            item(key = "home_footer", contentType = "footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.border)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = WhiteLabelConfig.INSTITUTE_NAME,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = WhiteLabelConfig.TAGLINE,
                        style = MaterialTheme.typography.bodySmall,
                        color = ApexTheme.colors.mutedText,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FooterLegalLink("Terms", LegalTopic.TERMS, onOpenLegal)
                        FooterLegalLink("Privacy", LegalTopic.PRIVACY, onOpenLegal)
                        FooterLegalLink("Refunds", LegalTopic.REFUND, onOpenLegal)
                        FooterLegalLink("Contact", LegalTopic.CONTACT, onOpenLegal)
                    }
                }
            }
        }
    }

    if (showStreakDialog) {
        val safeDays = streakDays.coerceAtLeast(1L)
        AlertDialog(
            onDismissRequest = { showStreakDialog = false },
            containerColor = ApexTheme.colors.cardSurface,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ApexTheme.colors.amber.background),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = ApexTheme.colors.amber.foreground,
                        modifier = Modifier.size(28.dp),
                    )
                }
            },
            title = {
                Text(
                    text = IstStreakCalculator.formatCompactStreakBadge(safeDays) + " Study Streak",
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your streak updates automatically every calendar day according to Indian Standard Time (Asia/Kolkata, 12:00 AM IST reset) and is synced safely to your account.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexTheme.colors.slateText,
                    )
                    Surface(
                        color = ApexTheme.colors.tint,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Last checked in: ${IstStreakCalculator.formatReadableIstDate(lastActiveDateIst.orEmpty())}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Today (IST): ${IstStreakCalculator.formatReadableIstDate(IstStreakCalculator.todayIstDateString())}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.mutedText,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStreakDialog = false }) {
                    Text("Got it", fontWeight = FontWeight.ExtraBold)
                }
            },
        )
    }
}

@Composable
private fun HomeTopBar(
    greeting: String,
    firstName: String,
    streakDays: Long,
    hasUnreadAnnouncements: Boolean,
    onStreakClick: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenAnnouncements: () -> Unit,
) {
    Surface(
        color = ApexTheme.colors.cardSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StylishHamburgerButton(
                    onClick = onOpenMenu,
                    testTag = "home_menu_button",
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$greeting, $firstName",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = WhiteLabelConfig.INSTITUTE_NAME,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ApexTheme.colors.mutedText,
                        maxLines = 1,
                    )
                }

                // Scalable IST Streak Badge (handles 1, 12, 365, 1200+ cleanly without clipping)
                Surface(
                    color = ApexTheme.colors.amber.background,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    onClick = onStreakClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_streak_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = "IST Study streak",
                            tint = ApexTheme.colors.amber.foreground,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${streakDays.coerceAtLeast(1L)}d",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ApexTheme.colors.amber.foreground,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                // Matching Square Bordered Announcements Bell
                IconButton(
                    onClick = onOpenAnnouncements,
                    modifier = Modifier.testTag("home_bell_button"),
                ) {
                    Surface(
                        color = ApexTheme.colors.cardSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = "Announcements",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                            if (hasUnreadAnnouncements) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 7.dp, end = 8.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(ApexTheme.colors.success),
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.border)
        }
    }
}

@Composable
private fun HomeGoalSwitcherPill(
    selectedGoalLabel: String,
    onChangeGoal: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .pressScaleModifier(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onChangeGoal,
            )
            .testTag("home_goal_change_pill"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ApexTheme.colors.primarySoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "MY GOAL",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ApexTheme.colors.mutedText,
                    letterSpacing = 0.6.sp,
                )
                Text(
                    text = selectedGoalLabel.ifBlank { "Select your class or exam" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                color = ApexTheme.colors.primarySoft,
                shape = CircleShape,
            ) {
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeHeroCard(slide: HomeHeroSlide) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(slide.drawableRes)
    } else {
        null
    }
    val interaction = remember { MutableInteractionSource() }
    val scrimColor = ApexTheme.colors.cardSurface

    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .pressScaleModifier(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = slide.onAction,
            )
            .testTag("home_${slide.id}"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Fresh minimal editorial artwork decoded asynchronously
            AsyncImage(
                model = slide.drawableRes,
                contentDescription = slide.title.replace("\n", " "),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Soft left fade scrim keeps typography crisp over warm artwork
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to scrimColor.copy(alpha = 0.92f),
                                0.48f to scrimColor.copy(alpha = 0.72f),
                                0.72f to scrimColor.copy(alpha = 0.12f),
                                1.0f to scrimColor.copy(alpha = 0.0f),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.68f)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = if (slide.isPrimaryAccent) ApexTheme.colors.primarySoft
                        else ApexTheme.colors.successSoft,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = slide.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (slide.isPrimaryAccent) MaterialTheme.colorScheme.primary
                            else ApexTheme.colors.success,
                            letterSpacing = 0.4.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = slide.title,
                        fontSize = 19.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                    )
                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = ApexTheme.colors.slateText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = slide.onAction,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = ApexTheme.colors.cardSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp),
                ) {
                    Text(
                        text = slide.ctaLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeQuickTile(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit,
    illustration: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
        modifier = modifier
            .pressScaleModifier(interaction, pressedScale = 0.97f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            illustration()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = ApexTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ContinueLearningCard(
    activeEnrollment: Enrollment?,
    streakDays: Long,
    onOpenClasses: () -> Unit,
    onExploreBatches: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val isEnrolled = activeEnrollment != null

    Surface(
        color = if (isEnrolled) ApexTheme.colors.cardSurface else ApexTheme.colors.successSoft,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isEnrolled) ApexTheme.colors.borderStrong
            else ApexTheme.colors.success.copy(alpha = 0.25f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .pressScaleModifier(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = if (isEnrolled) onOpenClasses else onExploreBatches,
            )
            .testTag("home_continue_learning_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isEnrolled) ApexTheme.colors.primarySoft
                        else ApexTheme.colors.cardSurface,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isEnrolled) Icons.Rounded.PlayArrow else Icons.Outlined.PlayCircleOutline,
                    contentDescription = null,
                    tint = if (isEnrolled) MaterialTheme.colorScheme.primary else ApexTheme.colors.success,
                    modifier = Modifier.size(26.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (isEnrolled) "CONTINUE LEARNING" else "START YOUR STREAK • ${streakDays.coerceAtLeast(1L)}D",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isEnrolled) MaterialTheme.colorScheme.primary else ApexTheme.colors.success,
                    letterSpacing = 0.5.sp,
                )
                Text(
                    text = activeEnrollment?.title?.ifBlank { "Resume your active batch" }
                        ?: "Pick a batch matched to your goal",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (activeEnrollment != null) {
                    val progress = (activeEnrollment.progressPercent.coerceIn(0L, 100L) / 100f)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = ApexTheme.colors.tint,
                            strokeCap = StrokeCap.Round,
                        )
                        Text(
                            text = "${activeEnrollment.progressPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ApexTheme.colors.slateText,
                        )
                    }
                } else {
                    Text(
                        text = "Live classes, chapter PDFs & mock tests in one place.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ApexTheme.colors.slateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.border),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSavedShortcutCard(
    savedCount: Int,
    onOpenSaved: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .pressScaleModifier(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onOpenSaved,
            )
            .testTag("home_saved_shortcut_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ApexTheme.colors.primarySoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (savedCount > 0) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Saved items",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Saved Batches & Notes",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = if (savedCount > 0) "$savedCount saved in Classroom • Tap to view"
                    else "Bookmark your favorite batches & notes",
                    style = MaterialTheme.typography.bodySmall,
                    color = ApexTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open Saved",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun HomeTopBatchCard(
    batch: BatchItem,
    isEnrolled: Boolean = false,
    isBookmarked: Boolean = false,
    onToggleBookmark: () -> Unit = {},
    onClick: () -> Unit,
) {
    val fallbackBanner = remember(batch.bannerKey, batch.board, batch.classTag) {
        batchBannerDrawable(batch.bannerKey, batch.board, batch.classTag)
    }
    val interaction = remember { MutableInteractionSource() }

    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
        modifier = Modifier
            .width(248.dp)
            .pressScaleModifier(interaction, pressedScale = 0.975f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .testTag("home_top_batch_${batch.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
            ) {
                if (batch.bannerUrl.startsWith("http")) {
                    AsyncImage(
                        model = batch.bannerUrl,
                        contentDescription = batch.title,
                        placeholder = painterResource(fallbackBanner),
                        error = painterResource(fallbackBanner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AsyncDrawableImage(
                        drawableRes = fallbackBanner,
                        contentDescription = batch.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Medium badge top-left
                Surface(
                    color = ApexTheme.colors.cardSurface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = batch.medium,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }

                // Bookmark icon top-right (full 48.dp touch target)
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("home_batch_bookmark_${batch.id}"),
                ) {
                    Surface(
                        color = ApexTheme.colors.cardSurface.copy(alpha = 0.94f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier.size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Remove bookmark" else "Save batch",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                // Enrolled OR Discount pill bottom-left
                if (isEnrolled) {
                    Surface(
                        color = ApexTheme.colors.success,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ApexTheme.colors.cardSurface,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "ENROLLED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.cardSurface,
                            )
                        }
                    }
                } else if (batch.discountPercent > 0) {
                    Surface(
                        color = ApexTheme.colors.success,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = "${batch.discountPercent}% OFF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ApexTheme.colors.cardSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = batch.title,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOf(batch.board, batch.startDateLabel)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = ApexTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.border)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (batch.salePriceInr > 0L) "₹${batch.salePriceInr}" else "Free",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (batch.mrpInr > batch.salePriceInr) {
                            Text(
                                text = "₹${batch.mrpInr}",
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = TextDecoration.LineThrough,
                                color = ApexTheme.colors.mutedText,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open batch",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterLegalLink(
    label: String,
    topic: LegalTopic,
    onOpenLegal: (LegalTopic) -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable { onOpenLegal(topic) }
            .padding(horizontal = 4.dp, vertical = 8.dp),
    )
}

@Composable
private fun HomeLiveSessionCard(
    batch: BatchItem,
    session: LiveSessionNode,
    onJoinClick: () -> Unit,
    onOpenBatchClick: () -> Unit,
) {
    val istLabel = remember(session.scheduledStartMillis) {
        if (session.scheduledStartMillis > 0L) {
            IstStreakCalculator.formatReadableIstDateTime(session.scheduledStartMillis)
        } else "Scheduled IST"
    }
    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (session.isLiveNow) ApexTheme.colors.danger else ApexTheme.colors.amber.foreground.copy(alpha = 0.5f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { if (session.isLiveNow) onJoinClick() else onOpenBatchClick() }
            .testTag("home_live_session_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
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
                            text = if (session.isLiveNow) "LIVE NOW" else "UPCOMING LIVE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (session.isLiveNow) ApexTheme.colors.danger else ApexTheme.colors.amber.foreground,
                        )
                    }
                }
                Text(
                    text = "${session.subjectName} • ${batch.classTag.ifBlank { batch.board }}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ApexTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = session.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${session.teacherName} • $istLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexTheme.colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Button(
                    onClick = { if (session.isLiveNow) onJoinClick() else onOpenBatchClick() },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (session.isLiveNow) ApexTheme.colors.danger else MaterialTheme.colorScheme.onBackground,
                        contentColor = ApexTheme.colors.cardSurface,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("home_live_join_button"),
                ) {
                    Text(
                        text = if (session.isLiveNow) "Join Live" else "View",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeContinueWatchingCard(
    entry: PlaybackResumeEntry,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.onBackground,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("home_continue_watching_card"),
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
                        letterSpacing = 0.5.sp,
                        color = ApexTheme.colors.cardSurface.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.lectureTitle.ifBlank { "Resume last lecture" },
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
                progress = { entry.progressFraction.coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = ApexTheme.colors.success,
                trackColor = ApexTheme.colors.cardSurface.copy(alpha = 0.24f),
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun HomeNewChapterAlertPill(
    alert: NewChapterAlertItem,
    onClick: () -> Unit,
) {
    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.success.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("home_new_chapter_pill"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ApexTheme.colors.successSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.MenuBook,
                    contentDescription = "New chapter uploaded",
                    tint = ApexTheme.colors.success,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "NEW CHAPTER • ${alert.subject.title.uppercase()}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    color = ApexTheme.colors.success,
                    maxLines = 1,
                )
                Text(
                    text = alert.chapter.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open syllabus",
                tint = ApexTheme.colors.success,
            )
        }
    }
}
