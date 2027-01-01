package com.example.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BatchItem
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.BatchFeedSkeletonList
import com.example.ui.components.ExploreTileIllustration
import com.example.ui.components.StylishHamburgerButton
import com.example.ui.components.batchBannerDrawable
import com.example.ui.theme.ApexTheme

@Composable
fun BatchesFeedScreen(
    batches: List<BatchItem>,
    isLoading: Boolean,
    errorMessage: String? = null,
    selectedGoalLabel: String,
    searchQuery: String,
    enrolledBatchIds: Set<String> = emptySet(),
    bookmarkedIds: Set<String> = emptySet(),
    hasUnreadAnnouncements: Boolean = false,
    onSearchChange: (String) -> Unit,
    onChangeGoal: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenNotesTab: () -> Unit,
    onOpenClassesTab: () -> Unit,
    onOpenMenu: () -> Unit,
    onBatchClick: (BatchItem) -> Unit,
    onBuyNowClick: (BatchItem) -> Unit,
    onEnterClassroom: (BatchItem) -> Unit = onBatchClick,
    onToggleBookmark: (BatchItem) -> Unit = {},
    onRetry: (() -> Unit)? = null,
) {
    var showAllGoals by remember(selectedGoalLabel) { mutableStateOf(false) }

    val visibleBatches = remember(batches, selectedGoalLabel, searchQuery, showAllGoals) {
        val q = searchQuery.trim().lowercase()
        val goalFiltered = if (showAllGoals || selectedGoalLabel.isBlank()) {
            batches
        } else {
            batches
                .map { it to it.goalMatchScore(selectedGoalLabel) }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .map { it.first }
        }
        if (q.isEmpty()) goalFiltered
        else goalFiltered.filter {
            it.title.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.board.lowercase().contains(q) ||
                it.classTag.lowercase().contains(q) ||
                it.medium.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // 1. Sleek Warm Top Header: Distinctive Hamburger + Compact 44dp Neutral Search + Bell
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
                        testTag = "batches_menu_button",
                    )

                    // Compact 44.dp Neutral Warm Search Box (ZERO blue AI tint!)
                    Surface(
                        color = ApexTheme.colors.tint,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("batches_search_input"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = ApexTheme.colors.slateText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search batches, boards, exams…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ApexTheme.colors.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable { onSearchChange("") },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear search",
                                        tint = ApexTheme.colors.mutedText,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenAnnouncements,
                        modifier = Modifier.testTag("batches_bell_button"),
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

        // 2. Smooth 60fps Scrollable Feed (Goal Bar scrolls naturally out on scroll down & back on scroll up!)
        if (isLoading && batches.isEmpty()) {
            BatchFeedSkeletonList()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Goal Bar (inside LazyColumn so it scrolls away cleanly instead of sticking like a sticker!)
                item(key = "goal_bar", contentType = "goal_bar") {
                    Surface(
                        color = ApexTheme.colors.butter.background.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .clickable(onClick = onChangeGoal)
                            .testTag("batches_goal_change_bar"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexTheme.colors.cardSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.School,
                                    contentDescription = "Active Goal",
                                    tint = ApexTheme.colors.butter.foreground,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SELECTED GOAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ApexTheme.colors.butter.foreground,
                                )
                                Text(
                                    text = selectedGoalLabel.ifBlank { "All Boards & Exams" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                color = ApexTheme.colors.cardSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                            ) {
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                // Explore DevSam Academy Illustrated Quick Strip
                item(key = "explore_strip", contentType = "explore_strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Explore DevSam Academy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExploreIllustratedCard("Notes Store", "notes", "explore_notes_tile", onOpenNotesTab)
                            ExploreIllustratedCard("Test Series", "tests", "explore_tests_tile") {
                                visibleBatches.firstOrNull()?.let(onBatchClick)
                            }
                            ExploreIllustratedCard("Free Classes", "free_classes", "explore_free_tile", onOpenClassesTab)
                            ExploreIllustratedCard("Updates", "updates", "explore_updates_tile", onOpenAnnouncements)
                        }
                    }
                }

                // All Courses Bold Header + Goal Filter Toggle
                item(key = "courses_header", contentType = "courses_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "All Courses",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${visibleBatches.size} ${if (visibleBatches.size == 1) "course" else "courses"} available",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = ApexTheme.colors.mutedText,
                            )
                        }
                        if (selectedGoalLabel.isNotBlank()) {
                            Surface(
                                color = if (showAllGoals) ApexTheme.colors.cardSurface else ApexTheme.colors.primarySoft,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (showAllGoals) ApexTheme.colors.borderStrong
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showAllGoals = !showAllGoals }
                                    .testTag("batches_toggle_all_button"),
                            ) {
                                Text(
                                    text = if (showAllGoals) "My Goal Only" else "Show All (${batches.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (showAllGoals) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null && batches.isEmpty()) {
                    item(key = "error_state", contentType = "error_state") {
                        Surface(
                            color = ApexTheme.colors.cardSurface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = "Unable to load live batches",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.slateText,
                                )
                                if (onRetry != null) {
                                    Button(
                                        onClick = onRetry,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.testTag("batches_retry_button"),
                                    ) {
                                        Text("Retry", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                } else if (batches.isEmpty()) {
                    item(key = "db_empty_state", contentType = "empty_state") {
                        Surface(
                            color = ApexTheme.colors.cardSurface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = "No batches published yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Batches added in the Admin Panel will appear here automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.slateText,
                                )
                                if (onRetry != null) {
                                    Button(
                                        onClick = onRetry,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.testTag("batches_refresh_button"),
                                    ) {
                                        Text("Refresh", fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                } else if (visibleBatches.isEmpty()) {
                    item(key = "empty_state", contentType = "empty_state") {
                        Surface(
                            color = ApexTheme.colors.cardSurface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = "No exact match for this filter",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Tap below to browse all ${batches.size} DevSam Academy batches or switch your goal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApexTheme.colors.slateText,
                                )
                                Button(
                                    onClick = { showAllGoals = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                ) {
                                    Text("View All ${batches.size} Batches", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = visibleBatches,
                        key = { it.id },
                        contentType = { "batch_card" },
                    ) { batch ->
                        val isEnrolled = batch.id in enrolledBatchIds
                        val isBookmarked = batch.id in bookmarkedIds
                        BatchFeedCard(
                            batch = batch,
                            isEnrolled = isEnrolled,
                            isBookmarked = isBookmarked,
                            onCardClick = { onBatchClick(batch) },
                            onBuyNowClick = { onBuyNowClick(batch) },
                            onEnterClassroom = { onEnterClassroom(batch) },
                            onToggleBookmark = { onToggleBookmark(batch) },
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreIllustratedCard(
    label: String,
    iconKey: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
        modifier = Modifier
            .width(96.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            ExploreTileIllustration(key = iconKey, size = 44.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BatchFeedCard(
    batch: BatchItem,
    isEnrolled: Boolean,
    isBookmarked: Boolean,
    onCardClick: () -> Unit,
    onBuyNowClick: () -> Unit,
    onEnterClassroom: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pastel = ApexTheme.colors.pastelFor(batch.accentToken)
    val bannerRes = remember(batch.bannerKey, batch.board, batch.classTag) {
        batchBannerDrawable(batch.bannerKey, batch.board, batch.classTag)
    }

    // Flat warm-ivory card + crisp sandstone border (eliminates heavy shadows for 60fps scrolling!)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ApexTheme.colors.cardSurface,
        border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("batch_card_${batch.id}"),
    ) {
        Column {
            // 16:9 Bundled Artwork Banner (instant offline decode, zero network stutter!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(pastel.background),
            ) {
                AsyncDrawableImage(
                    drawableRes = bannerRes,
                    contentDescription = batch.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = ApexTheme.colors.cardSurface.copy(alpha = 0.95f),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = batch.classTag.ifBlank { batch.board },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = pastel.foreground,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = batch.medium.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ApexTheme.colors.cardSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                // Bookmark Save Toggle (full 48.dp touch target)
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .testTag("batch_bookmark_${batch.id}"),
                ) {
                    Surface(
                        color = ApexTheme.colors.cardSurface.copy(alpha = 0.94f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Remove batch from saved" else "Save batch",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                if (isEnrolled) {
                    Surface(
                        color = ApexTheme.colors.success,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ApexTheme.colors.cardSurface,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "ENROLLED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.cardSurface,
                            )
                        }
                    }
                } else if (batch.statusLabel.isNotBlank()) {
                    Surface(
                        color = ApexTheme.colors.successSoft,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.success.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(ApexTheme.colors.success),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = batch.statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.success,
                            )
                        }
                    }
                }
            }

            // Card Body — Strict Bold Hierarchy
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Text(
                    text = batch.title,
                    fontSize = 16.5.sp,
                    lineHeight = 22.sp,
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
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = ApexTheme.colors.slateText,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = batch.board.ifBlank { batch.subtitle },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ApexTheme.colors.slateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (batch.startDateLabel.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = ApexTheme.colors.mutedText,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = batch.startDateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = ApexTheme.colors.mutedText,
                        )
                    }
                }

                // Price + Bolder Buy Now + Bordered Square `>` Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (isEnrolled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ApexTheme.colors.success,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Purchased",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ApexTheme.colors.success,
                                )
                            }
                            Text(
                                text = "Full access unlocked",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = ApexTheme.colors.mutedText,
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "₹${batch.salePriceInr}",
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (batch.mrpInr > batch.salePriceInr) {
                                    Text(
                                        text = "₹${batch.mrpInr}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = ApexTheme.colors.mutedText,
                                        textDecoration = TextDecoration.LineThrough,
                                    )
                                }
                            }
                            if (batch.discountPercent > 0) {
                                Spacer(Modifier.height(3.dp))
                                Surface(
                                    color = ApexTheme.colors.successSoft,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = "${batch.discountPercent}% OFF",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ApexTheme.colors.success,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = if (isEnrolled) onEnterClassroom else onBuyNowClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEnrolled) ApexTheme.colors.success else MaterialTheme.colorScheme.primary,
                                contentColor = ApexTheme.colors.cardSurface,
                            ),
                            contentPadding = PaddingValues(
                                horizontal = if (isEnrolled) 14.dp else 20.dp,
                                vertical = 10.dp,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag(if (isEnrolled) "batch_enter_classroom_${batch.id}" else "batch_buy_now_${batch.id}"),
                        ) {
                            Text(
                                text = if (isEnrolled) "Enter Classroom" else "Buy Now",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                            )
                            if (isEnrolled) {
                                Spacer(Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Surface(
                            color = ApexTheme.colors.tint,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.3.dp, ApexTheme.colors.borderStrong),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(46.dp)
                                .clickable(onClick = onCardClick)
                                .testTag("batch_open_arrow_${batch.id}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Open ${batch.title}",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(23.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (batch.offerBannerText.isNotBlank()) {
                Surface(
                    color = ApexTheme.colors.amber.background,
                    shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = ApexTheme.colors.amber.foreground,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = batch.offerBannerText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ApexTheme.colors.amber.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
