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
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.LegalTopic
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.ExploreTileIllustration
import com.example.ui.components.StylishHamburgerButton
import com.example.ui.components.SubjectFolderIllustration
import com.example.ui.components.batchBannerDrawable
import com.example.ui.components.pressScaleModifier
import com.example.ui.theme.ApexTheme
import java.util.Calendar

private fun timeAwareGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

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
    selectedGoalLabel: String,
    batches: List<BatchItem>,
    enrollments: List<Enrollment>,
    hasUnreadAnnouncements: Boolean = true,
    onOpenMenu: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onChangeGoal: () -> Unit,
    onExploreBatches: () -> Unit,
    onExploreNotes: () -> Unit,
    onOpenClasses: () -> Unit,
    onOpenBatchDetail: (BatchItem) -> Unit,
    onOpenLegal: (LegalTopic) -> Unit,
) {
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

            // Top Goal-Matched Batches Horizontal Strip (single source of truth -> opens BatchDetail)
            if (topBatches.isNotEmpty()) {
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
                                HomeTopBatchCard(
                                    batch = batch,
                                    onClick = { onOpenBatchDetail(batch) },
                                )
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
}

@Composable
private fun HomeTopBar(
    greeting: String,
    firstName: String,
    streakDays: Long,
    hasUnreadAnnouncements: Boolean,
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

                // Compact Streak Badge
                Surface(
                    color = ApexTheme.colors.amber.background,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, ApexTheme.colors.border),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = "Study streak",
                            tint = ApexTheme.colors.amber.foreground,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${streakDays.coerceAtLeast(1L)}d",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ApexTheme.colors.amber.foreground,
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
private fun HomeTopBatchCard(
    batch: BatchItem,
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

                // Discount pill top-right
                if (batch.discountPercent > 0) {
                    Surface(
                        color = ApexTheme.colors.success,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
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
