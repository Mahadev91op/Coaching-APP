package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MenuBook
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.BatchItem
import com.example.data.Enrollment
import com.example.data.NoteBookmark
import com.example.data.OrderRecord
import com.example.data.StandaloneNote
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.ClassroomSkeletonList
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StylishHamburgerButton
import com.example.ui.components.batchBannerDrawable
import com.example.ui.components.formatInr
import com.example.ui.components.pressScaleModifier
import com.example.ui.theme.ApexTheme

/**
 * Meta Astryx My Classroom Hub.
 * - Strictly purchase-gated for Batches & Notes tabs; dedicated Saved tab surfaces saved Batches + Notes.
 * - 4 clean sub-tabs: Batches | Notes | Orders | Saved.
 * - Tapping a joined Batch enters the dedicated unlocked BatchClassroomScreen.
 * - Tapping an owned Note opens NoteReaderScreen (read, zoom, save/download, screenshots allowed).
 */
@Composable
fun MyClassesScreen(
    batches: List<BatchItem>,
    notes: List<StandaloneNote>,
    enrollments: List<Enrollment>,
    orders: List<OrderRecord>,
    bookmarks: List<NoteBookmark> = emptyList(),
    isLoading: Boolean = false,
    initialTabIndex: Int = 0,
    hasUnreadAnnouncements: Boolean = true,
    onOpenMenu: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onBrowseBatches: () -> Unit,
    onBrowseNotes: () -> Unit,
    onEnterBatchClassroom: (BatchItem) -> Unit,
    onOpenOwnedNote: (StandaloneNote) -> Unit,
    onOpenBatchDetail: (BatchItem) -> Unit = onEnterBatchClassroom,
    onOpenNoteBuy: (StandaloneNote) -> Unit = onOpenOwnedNote,
    onRemoveBookmark: (String) -> Unit = {},
) {
    var selectedTab by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex.coerceIn(0, 3)) }

    val approvedBatchIds = remember(orders) {
        orders.filter { it.itemType == "COURSE" && it.status == "APPROVED" }.map { it.itemId }.toSet()
    }
    val enrolledBatchIds = remember(enrollments) {
        enrollments.filter { it.itemType == "COURSE" }.map { it.itemId }.toSet()
    }
    val enrollmentById = remember(enrollments) {
        enrollments.associateBy { it.itemId }
    }
    val joinedBatches = remember(batches, enrolledBatchIds, approvedBatchIds) {
        val ownedIds = enrolledBatchIds + approvedBatchIds
        batches.filter { it.id in ownedIds }
    }

    // Strictly owned-only notes (no unpurchased bookmarks, no unopened free catalog notes)
    val ownedNoteIds = remember(enrollments, orders) {
        val fromEnroll = enrollments.filter { it.itemType == "NOTE" }.map { it.itemId }.toSet()
        val fromOrders = orders.filter { it.itemType == "NOTE" && it.status == "APPROVED" }.map { it.itemId }.toSet()
        fromEnroll + fromOrders
    }
    val ownedNotes = remember(notes, ownedNoteIds) {
        notes.filter { it.id in ownedNoteIds }
    }

    val sortedOrders = remember(orders) {
        orders.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // 1. Unified Astryx Header (matching Home, Batches & Notes)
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
                        testTag = "classroom_menu_button",
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "My Classroom",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = "${joinedBatches.size} joined • ${ownedNotes.size} notes • ${bookmarks.size} saved",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ApexTheme.colors.mutedText,
                            maxLines = 1,
                        )
                    }
                    IconButton(
                        onClick = onOpenAnnouncements,
                        modifier = Modifier.testTag("classroom_bell_button"),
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

                // 2. Crisp 4-Tab Pill Bar (Batches | Notes | Orders | Saved)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ClassroomTabPill(
                        label = "Batches ${joinedBatches.size}",
                        selected = selectedTab == 0,
                        modifier = Modifier.weight(1f),
                        testTag = "classes_segment_0",
                        onClick = { selectedTab = 0 },
                    )
                    ClassroomTabPill(
                        label = "Notes ${ownedNotes.size}",
                        selected = selectedTab == 1,
                        modifier = Modifier.weight(1f),
                        testTag = "classes_segment_1",
                        onClick = { selectedTab = 1 },
                    )
                    ClassroomTabPill(
                        label = "Orders ${sortedOrders.size}",
                        selected = selectedTab == 2,
                        modifier = Modifier.weight(1f),
                        testTag = "classes_segment_2",
                        onClick = { selectedTab = 2 },
                    )
                    ClassroomTabPill(
                        label = "Saved ${bookmarks.size}",
                        selected = selectedTab == 3,
                        modifier = Modifier.weight(1f),
                        testTag = "classes_segment_3",
                        onClick = { selectedTab = 3 },
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.border)
            }
        }

        // 3. Smooth Tab Content with Shimmer Skeleton on Slow Networks
        if (isLoading && batches.isEmpty() && enrollments.isEmpty() && orders.isEmpty()) {
            ClassroomSkeletonList()
        } else {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "my_classroom_tabs",
                modifier = Modifier.fillMaxSize(),
            ) { tab ->
                when (tab) {
                    0 -> JoinedBatchesTab(
                        batches = joinedBatches,
                        enrollmentById = enrollmentById,
                        onBrowseBatches = onBrowseBatches,
                        onEnterClassroom = onEnterBatchClassroom,
                    )
                    1 -> OwnedNotesTab(
                        notes = ownedNotes,
                        onBrowseNotes = onBrowseNotes,
                        onOpenNote = onOpenOwnedNote,
                    )
                    2 -> ClassroomOrdersTab(orders = sortedOrders)
                    else -> SavedItemsTab(
                        bookmarks = bookmarks,
                        batches = batches,
                        notes = notes,
                        ownedBatchIds = enrolledBatchIds + approvedBatchIds,
                        ownedNoteIds = ownedNoteIds,
                        onBrowseBatches = onBrowseBatches,
                        onBrowseNotes = onBrowseNotes,
                        onEnterClassroom = onEnterBatchClassroom,
                        onOpenBatchDetail = onOpenBatchDetail,
                        onOpenOwnedNote = onOpenOwnedNote,
                        onOpenNoteBuy = onOpenNoteBuy,
                        onRemoveBookmark = onRemoveBookmark,
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassroomTabPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.tint,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.border,
        ),
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (selected) ApexTheme.colors.cardSurface else ApexTheme.colors.slateText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun JoinedBatchesTab(
    batches: List<BatchItem>,
    enrollmentById: Map<String, Enrollment>,
    onBrowseBatches: () -> Unit,
    onEnterClassroom: (BatchItem) -> Unit,
) {
    if (batches.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            EmptyStateCard(
                icon = Icons.Outlined.School,
                title = "No joined batches yet",
                description = "Enroll in a batch or complete payment — your classroom, lectures, PDFs, and tests will unlock right here.",
                actionLabel = "Explore Batches",
                onActionClick = onBrowseBatches,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(batches, key = { it.id }, contentType = { "joined_batch_card" }) { batch ->
            val enrollment = enrollmentById[batch.id]
            val progress = ((enrollment?.progressPercent ?: 0L).coerceIn(0L, 100L) / 100f)
            val fallbackBanner = remember(batch.bannerKey, batch.board, batch.classTag) {
                batchBannerDrawable(batch.bannerKey, batch.board, batch.classTag)
            }
            val interaction = remember { MutableInteractionSource() }

            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScaleModifier(interaction, pressedScale = 0.985f)
                    .clickable(interactionSource = interaction, indication = null) {
                        onEnterClassroom(batch)
                    }
                    .testTag("classroom_joined_batch_${batch.id}"),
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
                        Surface(
                            color = ApexTheme.colors.success,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
                        Surface(
                            color = ApexTheme.colors.cardSurface.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                        ) {
                            Text(
                                text = batch.medium,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        Text(
                            text = listOf(batch.board, batch.classTag, batch.validityLabel)
                                .filter { it.isNotBlank() }
                                .joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = ApexTheme.colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        if (progress > 0f) {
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
                                    color = ApexTheme.colors.success,
                                    trackColor = ApexTheme.colors.tint,
                                    strokeCap = StrokeCap.Round,
                                )
                                Text(
                                    text = "${enrollment?.progressPercent ?: 0}% done",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ApexTheme.colors.success,
                                )
                            }
                        }

                        Button(
                            onClick = { onEnterClassroom(batch) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onBackground,
                                contentColor = ApexTheme.colors.cardSurface,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("enter_classroom_${batch.id}"),
                        ) {
                            Text(
                                text = "Enter Classroom",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnedNotesTab(
    notes: List<StandaloneNote>,
    onBrowseNotes: () -> Unit,
    onOpenNote: (StandaloneNote) -> Unit,
) {
    if (notes.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            EmptyStateCard(
                icon = Icons.Outlined.AutoStories,
                title = "No purchased notes yet",
                description = "Only notes you have bought appear in your Classroom library for instant reading and downloading.",
                actionLabel = "Browse Notes",
                onActionClick = onBrowseNotes,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(notes, key = { it.id }, contentType = { "owned_note_card" }) { note ->
            val interaction = remember { MutableInteractionSource() }
            val badgeBg = if (note.isImagePack) ApexTheme.colors.teal.background else ApexTheme.colors.rose.background
            val badgeFg = if (note.isImagePack) ApexTheme.colors.teal.foreground else ApexTheme.colors.rose.foreground

            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScaleModifier(interaction, pressedScale = 0.985f)
                    .clickable(interactionSource = interaction, indication = null) { onOpenNote(note) }
                    .testTag("classroom_owned_note_${note.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(width = 52.dp, height = 60.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (note.isImagePack) Icons.Rounded.Image else Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = if (note.isImagePack) "IMG" else "PDF",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeFg,
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = listOf(note.subject, note.medium, note.groupType)
                                .filter { it.isNotBlank() }
                                .joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = ApexTheme.colors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ApexTheme.colors.success,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "OWNED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.success,
                            )
                        }
                    }

                    Button(
                        onClick = { onOpenNote(note) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ApexTheme.colors.success,
                            contentColor = ApexTheme.colors.cardSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp),
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassroomOrdersTab(orders: List<OrderRecord>) {
    if (orders.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            EmptyStateCard(
                icon = Icons.Outlined.ReceiptLong,
                title = "No orders yet",
                description = "Your UPI order codes, UTR submissions, and approval statuses will appear here.",
                actionLabel = null,
                onActionClick = null,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(orders, key = { it.id }, contentType = { "order_card" }) { order ->
            val (statusLabel, statusBg, statusFg, statusIcon) = when (order.status) {
                "APPROVED" -> StatusMeta(
                    "Approved",
                    ApexTheme.colors.successSoft,
                    ApexTheme.colors.success,
                    Icons.Rounded.CheckCircle,
                )
                "REJECTED" -> StatusMeta(
                    "Rejected",
                    ApexTheme.colors.dangerSoft,
                    ApexTheme.colors.danger,
                    Icons.Rounded.Cancel,
                )
                else -> StatusMeta(
                    "Pending Verification",
                    ApexTheme.colors.amber.background,
                    ApexTheme.colors.amber.foreground,
                    Icons.Outlined.HourglassTop,
                )
            }

            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Surface(
                            color = ApexTheme.colors.tint,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = if (order.itemType == "NOTE") "NOTE" else "BATCH",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.slateText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Surface(
                            color = statusBg,
                            shape = CircleShape,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(statusIcon, contentDescription = null, tint = statusFg, modifier = Modifier.size(13.dp))
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = statusFg,
                                )
                            }
                        }
                    }

                    Text(
                        text = order.itemTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.border)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "UTR: ${order.utrNumber.ifBlank { "—" }}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ApexTheme.colors.mutedText,
                        )
                        Text(
                            text = formatInr(order.finalAmountInr),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedItemsTab(
    bookmarks: List<NoteBookmark>,
    batches: List<BatchItem>,
    notes: List<StandaloneNote>,
    ownedBatchIds: Set<String>,
    ownedNoteIds: Set<String>,
    onBrowseBatches: () -> Unit,
    onBrowseNotes: () -> Unit,
    onEnterClassroom: (BatchItem) -> Unit,
    onOpenBatchDetail: (BatchItem) -> Unit,
    onOpenOwnedNote: (StandaloneNote) -> Unit,
    onOpenNoteBuy: (StandaloneNote) -> Unit,
    onRemoveBookmark: (String) -> Unit,
) {
    if (bookmarks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            EmptyStateCard(
                icon = Icons.Outlined.BookmarkBorder,
                title = "Nothing saved yet",
                description = "Tap the bookmark icon on any Batch or Note to keep your favorites ready right here.",
                actionLabel = "Explore Batches",
                onActionClick = onBrowseBatches,
            )
        }
        return
    }

    val batchById = remember(batches) { batches.associateBy { it.id } }
    val noteById = remember(notes) { notes.associateBy { it.id } }
    val savedBatchBookmarks = remember(bookmarks) { bookmarks.filter { it.isBatch } }
    val savedNoteBookmarks = remember(bookmarks) { bookmarks.filterNot { it.isBatch } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("classroom_saved_list"),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (savedBatchBookmarks.isNotEmpty()) {
            item(key = "saved_batches_header") {
                Text(
                    text = "Saved Batches (${savedBatchBookmarks.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(savedBatchBookmarks, key = { "sb_${it.itemId}" }) { bm ->
                val batch = batchById[bm.itemId]
                val isOwned = bm.itemId in ownedBatchIds
                Surface(
                    color = ApexTheme.colors.cardSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (batch != null) {
                                if (isOwned) onEnterClassroom(batch) else onOpenBatchDetail(batch)
                            } else {
                                onBrowseBatches()
                            }
                        }
                        .testTag("saved_batch_card_${bm.itemId}"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 72.dp, height = 52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ApexTheme.colors.primarySoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (batch != null) {
                                val fallbackBanner = batchBannerDrawable(batch.bannerKey, batch.board, batch.classTag)
                                AsyncDrawableImage(
                                    drawableRes = fallbackBanner,
                                    contentDescription = batch.title,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = batch?.title ?: bm.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = bm.subtitle.ifBlank { bm.subject },
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isOwned) "Enrolled • Enter Classroom" else "Saved Batch • View",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isOwned) ApexTheme.colors.success else MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = { onRemoveBookmark(bm.itemId) },
                            modifier = Modifier.testTag("saved_remove_${bm.itemId}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove from saved",
                                tint = ApexTheme.colors.mutedText,
                            )
                        }
                    }
                }
            }
        }

        if (savedNoteBookmarks.isNotEmpty()) {
            item(key = "saved_notes_header") {
                Spacer(Modifier.height(if (savedBatchBookmarks.isNotEmpty()) 6.dp else 0.dp))
                Text(
                    text = "Saved Notes (${savedNoteBookmarks.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(savedNoteBookmarks, key = { "sn_${it.itemId}" }) { bm ->
                val note = noteById[bm.itemId]
                val canRead = note != null && (note.isFree || note.id in ownedNoteIds)
                Surface(
                    color = ApexTheme.colors.cardSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (note != null) {
                                if (canRead) onOpenOwnedNote(note) else onOpenNoteBuy(note)
                            } else {
                                onBrowseNotes()
                            }
                        }
                        .testTag("saved_note_card_${bm.itemId}"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val badgeBg = if (note?.isImagePack == true) ApexTheme.colors.teal.background else ApexTheme.colors.rose.background
                        val badgeFg = if (note?.isImagePack == true) ApexTheme.colors.teal.foreground else ApexTheme.colors.rose.foreground
                        Surface(
                            color = badgeBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (note?.isImagePack == true) Icons.Rounded.Image else Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    tint = badgeFg,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = note?.title ?: bm.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = bm.subtitle.ifBlank { bm.subject },
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when {
                                    note != null && note.id in ownedNoteIds -> "Owned • Read Note"
                                    note != null && note.isFree -> "Free • Read Note"
                                    else -> "Saved Note • View"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (canRead) ApexTheme.colors.success else MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = { onRemoveBookmark(bm.itemId) },
                            modifier = Modifier.testTag("saved_remove_${bm.itemId}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove from saved",
                                tint = ApexTheme.colors.mutedText,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class StatusMeta(
    val label: String,
    val bg: androidx.compose.ui.graphics.Color,
    val fg: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)
