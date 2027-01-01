package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AnnouncementItem
import com.example.data.IstStreakCalculator
import com.example.data.NewChapterAlertItem
import com.example.ui.components.AnnouncementsSkeletonList
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.ApexTheme
import kotlinx.coroutines.delay

@Composable
fun AnnouncementsScreen(
    announcements: List<AnnouncementItem>,
    readIds: Set<String> = emptySet(),
    isLoading: Boolean = false,
    newChapterAlerts: List<NewChapterAlertItem> = emptyList(),
    onOpenNewChapter: (NewChapterAlertItem) -> Unit = {},
    onMarkRead: (String) -> Unit = {},
    onMarkAllRead: (List<String>) -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf("All") }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val hasExpiringItems = remember(announcements) {
        announcements.any { it.expiresAtMillis > 0L }
    }
    LaunchedEffect(hasExpiringItems) {
        if (!hasExpiringItems) return@LaunchedEffect
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    // Automatically hide expired announcements strictly using current time
    val activeAnnouncements = remember(announcements, nowMillis) {
        announcements
            .filter { it.message.isNotBlank() && !it.isExpired(nowMillis) }
            .sortedWith(
                compareByDescending<AnnouncementItem> { it.isPinned }
                    .thenByDescending { it.priorityRank }
                    .thenByDescending { it.createdAtMillis }
            )
    }

    val availableFilters = remember(activeAnnouncements, newChapterAlerts) {
        val order = listOf("Live", "Important", "Batch Updates", "Updates")
        val present = activeAnnouncements.map { it.resolvedCategory }.distinct()
        val withNew = if (newChapterAlerts.isNotEmpty()) listOf("New Chapters") else emptyList()
        listOf("All") + withNew + order.filter { it in present }
    }
    val effectiveFilter = if (selectedFilter in availableFilters) selectedFilter else "All"

    val visibleAnnouncements = remember(activeAnnouncements, effectiveFilter) {
        when (effectiveFilter) {
            "All" -> activeAnnouncements
            "New Chapters" -> emptyList()
            else -> activeAnnouncements.filter { it.resolvedCategory == effectiveFilter }
        }
    }
    val visibleChapterAlerts = remember(newChapterAlerts, effectiveFilter) {
        if (effectiveFilter == "All" || effectiveFilter == "New Chapters") newChapterAlerts else emptyList()
    }

    val unreadActiveIds = remember(activeAnnouncements, readIds) {
        activeAnnouncements.map { it.id }.filter { it !in readIds }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = Modifier.background(ApexTheme.colors.cardSurface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("announcements_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Announcements",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = if (isLoading) "Syncing live notices…"
                            else buildString {
                                append("${activeAnnouncements.size} active")
                                if (newChapterAlerts.isNotEmpty()) append(" • ${newChapterAlerts.size} new chapters")
                                else append(" • ${unreadActiveIds.size} unread")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ApexTheme.colors.mutedText,
                        )
                    }
                    if (unreadActiveIds.isNotEmpty()) {
                        TextButton(
                            onClick = { onMarkAllRead(activeAnnouncements.map { it.id }) },
                            modifier = Modifier.testTag("announcements_mark_all_read"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DoneAll,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Read all",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                HorizontalDivider(color = ApexTheme.colors.border)
            }
        },
    ) { innerPadding ->
        if (isLoading && activeAnnouncements.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                AnnouncementsSkeletonList()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("announcements_list"),
                contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (availableFilters.size > 2) {
                    item(key = "announcement_filters") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(availableFilters, key = { "af_$it" }) { filter ->
                                val selected = filter == effectiveFilter
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.cardSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.borderStrong,
                                    ),
                                    onClick = { selectedFilter = filter },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(36.dp)
                                        .testTag("announcement_filter_${filter.lowercase().replace(" ", "_")}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                    ) {
                                        Text(
                                            text = filter,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (selected) ApexTheme.colors.cardSurface else ApexTheme.colors.slateText,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (visibleChapterAlerts.isNotEmpty()) {
                    item(key = "new_chapters_header") {
                        Text(
                            text = "New Chapters Uploaded",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                    }
                    items(
                        items = visibleChapterAlerts,
                        key = { "new_ch_${it.batch.id}_${it.subject.id}_${it.chapter.id}" },
                        contentType = { "new_chapter_alert" },
                    ) { alert ->
                        NewChapterAlertCard(
                            alert = alert,
                            onClick = { onOpenNewChapter(alert) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                if (visibleAnnouncements.isEmpty() && visibleChapterAlerts.isEmpty()) {
                    item(key = "announcements_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                        ) {
                            EmptyStateCard(
                                icon = Icons.Outlined.Campaign,
                                title = "No active announcements",
                                description = "All updates from DevSam Academy appear live here. Expired notices are automatically hidden.",
                                actionLabel = if (effectiveFilter != "All") "Show All" else null,
                                onActionClick = if (effectiveFilter != "All") {
                                    { selectedFilter = "All" }
                                } else null,
                            )
                        }
                    }
                } else {
                    items(visibleAnnouncements, key = { it.id }, contentType = { "announcement_card" }) { item ->
                        val isUnread = item.id !in readIds
                        AnnouncementFeedCard(
                            item = item,
                            isUnread = isUnread,
                            nowMillis = nowMillis,
                            onCardClick = {
                                if (isUnread) onMarkRead(item.id)
                            },
                            onOpenLink = {
                                if (isUnread) onMarkRead(item.id)
                                if (item.liveLink.isNotBlank()) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.liveLink)))
                                    }
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NewChapterAlertCard(
    alert: NewChapterAlertItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, ApexTheme.colors.success.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("new_chapter_alert_${alert.chapter.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ApexTheme.colors.successSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.MenuBook,
                    contentDescription = "New chapter",
                    tint = ApexTheme.colors.success,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(color = ApexTheme.colors.successSoft, shape = CircleShape) {
                        Text(
                            text = "NEW CHAPTER",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = ApexTheme.colors.success,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = alert.subject.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = ApexTheme.colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = alert.chapter.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${alert.batch.title} • Open Syllabus",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open syllabus",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun AnnouncementFeedCard(
    item: AnnouncementItem,
    isUnread: Boolean = false,
    nowMillis: Long = System.currentTimeMillis(),
    onCardClick: () -> Unit = {},
    onOpenLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countdownText = remember(item.expiresAtMillis, nowMillis / 1000L) {
        if (item.expiresAtMillis > 0L) IstStreakCalculator.formatRemainingCountdown(item.expiresAtMillis, nowMillis)
        else ""
    }
    val validUntilLabel = remember(item.expiresAtMillis) {
        if (item.expiresAtMillis > 0L) IstStreakCalculator.formatReadableIstDateTime(item.expiresAtMillis)
        else ""
    }

    val isUrgent = item.priority.equals("HIGH", ignoreCase = true) ||
        item.priority.equals("URGENT", ignoreCase = true)
    val isLive = item.resolvedCategory == "Live"
    val borderColor = when {
        item.isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        isUnread -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        else -> ApexTheme.colors.borderStrong
    }

    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (item.isPinned || isUnread) 1.3.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("announcement_card_${item.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top badges row (Pinned, Category, Unread dot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (item.isPinned) {
                    Surface(
                        color = ApexTheme.colors.amber.background,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = ApexTheme.colors.amber.foreground,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "PINNED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.amber.foreground,
                            )
                        }
                    }
                }
                Surface(
                    color = when {
                        isLive -> ApexTheme.colors.dangerSoft
                        isUrgent -> ApexTheme.colors.amber.background
                        else -> ApexTheme.colors.primarySoft
                    },
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isLive) {
                            Icon(
                                imageVector = Icons.Rounded.LiveTv,
                                contentDescription = null,
                                tint = ApexTheme.colors.danger,
                                modifier = Modifier.size(12.dp),
                            )
                        } else if (isUrgent) {
                            Icon(
                                imageVector = Icons.Rounded.PriorityHigh,
                                contentDescription = null,
                                tint = ApexTheme.colors.amber.foreground,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                        Text(
                            text = item.resolvedCategory.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                isLive -> ApexTheme.colors.danger
                                isUrgent -> ApexTheme.colors.amber.foreground
                                else -> MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (isUnread) {
                    Surface(
                        color = ApexTheme.colors.successSoft,
                        shape = CircleShape,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(ApexTheme.colors.success),
                            )
                            Text(
                                text = "NEW",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.success,
                            )
                        }
                    }
                }
            }

            // Author + posted timestamp row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ApexTheme.colors.primarySoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (item.isPinned) Icons.Outlined.PushPin else Icons.Outlined.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOf(item.resolvedPostedLabel, item.targetAudience)
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexTheme.colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Optional Admin Banner Image
            if (item.bannerUrl.startsWith("http")) {
                AsyncImage(
                    model = item.bannerUrl,
                    contentDescription = item.title.ifBlank { "Announcement banner" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp)),
                )
            }

            if (item.title.isNotBlank()) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Text(
                text = item.message,
                style = MaterialTheme.typography.bodyMedium,
                color = ApexTheme.colors.slateText,
            )

            // Live IST Validity Countdown Pill (admin-controlled expiresAt)
            if (countdownText.isNotBlank()) {
                Surface(
                    color = ApexTheme.colors.tint,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = "Validity countdown",
                            tint = ApexTheme.colors.amber.foreground,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ApexTheme.colors.amber.foreground,
                        )
                        Spacer(Modifier.weight(1f))
                        if (validUntilLabel.isNotBlank()) {
                            Text(
                                text = "Till $validUntilLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (item.liveLink.isNotBlank()) {
                Surface(
                    color = ApexTheme.colors.primarySoft,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    onClick = onOpenLink,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("announcement_cta_${item.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = item.resolvedCtaLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Icon(
                            imageVector = Icons.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}
