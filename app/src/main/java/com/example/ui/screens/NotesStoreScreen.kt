package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.config.WhiteLabelConfig
import com.example.data.StandaloneNote
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NotesStoreSkeletonList
import com.example.ui.components.StylishHamburgerButton
import com.example.ui.components.pressScaleModifier
import com.example.ui.theme.ApexTheme

/**
 * Meta Astryx Database-Driven Notes Store.
 * - ZERO hardcoded mediums, subjects, groupings, or price ranges (e.g., no Bengali unless in active DB notes).
 * - Price ₹0 notes open directly in NoteReaderScreen; paid notes show Buy Now only (no Sample button).
 * - Paid Buy Now reuses the exact Batches Order Summary → Coupon → Pay With UPI QR flow.
 */
@Composable
fun NotesStoreScreen(
    allNotes: List<StandaloneNote>,
    selectedSubject: String,
    selectedMedium: String,
    searchQuery: String,
    bookmarkedIds: Set<String>,
    ownedNoteIds: Set<String>,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    demoBuyingNoteId: String? = null,
    hasUnreadAnnouncements: Boolean = true,
    onOpenMenu: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onSubjectSelected: (String) -> Unit,
    onMediumSelected: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onBookmarkToggle: (StandaloneNote) -> Unit,
    onOpenNote: (StandaloneNote) -> Unit,
    onBuyClick: (StandaloneNote) -> Unit,
    onDemoBuyClick: ((StandaloneNote) -> Unit)? = null,
    onResetFilters: () -> Unit,
    onRetry: (() -> Unit)? = null,
) {
    var selectedGrouping by remember { mutableStateOf("All") }

    // 100% DB-derived filters from active notes only
    val activeNotes = remember(allNotes) { allNotes.filter { it.isEnabled } }

    val availableGroupings = remember(activeNotes) {
        val preferredOrder = listOf("Chapter-wise", "Syllabus-wise", "Others")
        val derived = activeNotes
            .map { it.groupType.trim().ifBlank { "Others" } }
            .distinct()
        val ordered = preferredOrder.filter { it in derived } + derived.filterNot { it in preferredOrder }.sorted()
        listOf("All") + ordered
    }

    val availableSubjects = remember(activeNotes) {
        val derived = activeNotes
            .map { it.subject.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        listOf("All") + derived
    }

    val availableMediums = remember(activeNotes) {
        val derived = activeNotes
            .map { it.medium.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        listOf("All") + derived
    }

    // Safely guard against stale selection if Admin removes a medium/subject/group
    val effectiveGrouping = if (selectedGrouping in availableGroupings) selectedGrouping else "All"
    val effectiveSubject = if (selectedSubject in availableSubjects) selectedSubject else "All"
    val effectiveMedium = if (selectedMedium in availableMediums) selectedMedium else "All"

    val filteredNotes = remember(activeNotes, effectiveGrouping, effectiveSubject, effectiveMedium, searchQuery) {
        val q = searchQuery.trim().lowercase()
        activeNotes.filter { note ->
            val groupMatch = effectiveGrouping == "All" ||
                note.groupType.trim().ifBlank { "Others" }.equals(effectiveGrouping, ignoreCase = true)
            val subjMatch = effectiveSubject == "All" || note.subject.equals(effectiveSubject, ignoreCase = true)
            val mediumMatch = effectiveMedium == "All" || note.medium.equals(effectiveMedium, ignoreCase = true)
            val queryMatch = q.isEmpty() ||
                note.title.lowercase().contains(q) ||
                note.subject.lowercase().contains(q) ||
                note.chapterTitle.lowercase().contains(q) ||
                note.board.lowercase().contains(q) ||
                note.medium.lowercase().contains(q) ||
                note.authorName.lowercase().contains(q) ||
                note.groupType.lowercase().contains(q)
            groupMatch && subjMatch && mediumMatch && queryMatch
        }
    }

    val hasActiveFilters = effectiveGrouping != "All" ||
        effectiveSubject != "All" ||
        effectiveMedium != "All" ||
        searchQuery.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // 1. Unified Astryx Top Bar: Stylish Hamburger + Slim 42dp Neutral Search + Square Bell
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
                        testTag = "notes_menu_button",
                    )

                    Surface(
                        color = ApexTheme.colors.tint,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("notes_search_input"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search notes",
                                tint = ApexTheme.colors.slateText,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search chapter, subject, teacher…",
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
                                        .minimumInteractiveComponentSize()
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
                        modifier = Modifier.testTag("notes_bell_button"),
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

        // 2. Smooth 60fps Scrollable Notes Catalog with Auto-Derived Filters
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Grouping Tabs Row (Chapter-wise / Syllabus-wise / Others — dynamically derived!)
            if (availableGroupings.size > 2) {
                item(key = "notes_group_filters", contentType = "filter_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(availableGroupings, key = { "grp_$it" }) { group ->
                            AstryxFilterPill(
                                label = if (group == "All") "All Notes" else group,
                                selected = group == effectiveGrouping,
                                isDarkActive = true,
                                testTag = "note_group_${group.lowercase().replace(" ", "_")}",
                                onClick = { selectedGrouping = group },
                            )
                        }
                    }
                }
            }

            // Dynamic Subject Row (only subjects present in active Firestore notes)
            if (availableSubjects.size > 2) {
                item(key = "notes_subject_filters", contentType = "filter_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(availableSubjects, key = { "subj_$it" }) { subject ->
                            AstryxFilterPill(
                                label = if (subject == "All") "All Subjects" else subject,
                                selected = subject == effectiveSubject,
                                isDarkActive = false,
                                testTag = "note_subject_${subject.lowercase().replace(" ", "_")}",
                                onClick = { onSubjectSelected(subject) },
                            )
                        }
                    }
                }
            }

            // Dynamic Medium Row (only mediums actually published by teachers — zero unused languages!)
            if (availableMediums.size > 2) {
                item(key = "notes_medium_filters", contentType = "filter_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(availableMediums, key = { "med_$it" }) { medium ->
                            AstryxFilterPill(
                                label = if (medium == "All") "All Mediums" else medium,
                                selected = medium == effectiveMedium,
                                isDarkActive = false,
                                testTag = "note_medium_${medium.lowercase().replace(" ", "_")}",
                                onClick = { onMediumSelected(medium) },
                            )
                        }
                    }
                }
            }

            // Live Result Count + Reset Action (Zero hardcoded price range copy!)
            item(key = "notes_count_row", contentType = "count_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${filteredNotes.size} ${if (filteredNotes.size == 1) "note" else "notes"} available",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (hasActiveFilters) {
                        Text(
                            text = "Reset filters",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    selectedGrouping = "All"
                                    onResetFilters()
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                .testTag("notes_reset_filters"),
                        )
                    }
                }
            }

            if (isLoading) {
                item(key = "notes_skeleton", contentType = "skeleton") {
                    NotesStoreSkeletonList()
                }
            } else if (errorMessage != null && activeNotes.isEmpty()) {
                item(key = "notes_error_state", contentType = "error_state") {
                    EmptyStateCard(
                        icon = Icons.Outlined.AutoStories,
                        title = "Unable to load live notes",
                        description = errorMessage,
                        actionLabel = if (onRetry != null) "Retry" else null,
                        onActionClick = onRetry,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .testTag("notes_retry_card"),
                    )
                }
            } else if (activeNotes.isEmpty()) {
                item(key = "notes_db_empty_state", contentType = "empty_state") {
                    EmptyStateCard(
                        icon = Icons.Outlined.AutoStories,
                        title = "No notes published yet",
                        description = "Notes added in the Admin Panel will appear here automatically.",
                        actionLabel = if (onRetry != null) "Refresh" else null,
                        onActionClick = onRetry,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .testTag("notes_refresh_card"),
                    )
                }
            } else if (filteredNotes.isEmpty()) {
                item(key = "notes_empty_state", contentType = "empty_state") {
                    EmptyStateCard(
                        icon = Icons.Outlined.AutoStories,
                        title = "No matching notes found",
                        description = "Try switching medium, subject, or clearing your search query.",
                        actionLabel = "Show All Notes",
                        onActionClick = {
                            selectedGrouping = "All"
                            onResetFilters()
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            } else {
                items(
                    items = filteredNotes,
                    key = { it.id },
                    contentType = { "note_store_card" },
                ) { note ->
                    val isOwned = note.id in ownedNoteIds
                    AstryxNoteCard(
                        note = note,
                        isBookmarked = note.id in bookmarkedIds,
                        isOwned = isOwned,
                        isDemoBuying = demoBuyingNoteId == note.id,
                        onBookmarkToggle = { onBookmarkToggle(note) },
                        onOpenNote = { onOpenNote(note) },
                        onBuyClick = { onBuyClick(note) },
                        onDemoBuyClick = onDemoBuyClick?.let { handler -> { handler(note) } },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AstryxFilterPill(
    label: String,
    selected: Boolean,
    isDarkActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val bgColor = when {
        selected && isDarkActive -> MaterialTheme.colorScheme.onBackground
        selected -> ApexTheme.colors.primarySoft
        else -> ApexTheme.colors.cardSurface
    }
    val fgColor = when {
        selected && isDarkActive -> ApexTheme.colors.cardSurface
        selected -> MaterialTheme.colorScheme.primary
        else -> ApexTheme.colors.slateText
    }
    val borderColor = when {
        selected && isDarkActive -> MaterialTheme.colorScheme.onBackground
        selected -> MaterialTheme.colorScheme.primary
        else -> ApexTheme.colors.borderStrong
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, borderColor),
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = fgColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AstryxNoteCard(
    note: StandaloneNote,
    isBookmarked: Boolean,
    isOwned: Boolean,
    isDemoBuying: Boolean,
    onBookmarkToggle: () -> Unit,
    onOpenNote: () -> Unit,
    onBuyClick: () -> Unit,
    onDemoBuyClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val canOpenDirectly = note.isFree || isOwned

    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
        modifier = modifier
            .fillMaxWidth()
            .pressScaleModifier(interaction, pressedScale = 0.985f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = { if (canOpenDirectly) onOpenNote() else onBuyClick() },
            )
            .testTag("note_card_${note.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                // Crisp Vector PDF / Image File Badge Tile
                val badgeBg = if (note.isImagePack) ApexTheme.colors.teal.background else ApexTheme.colors.rose.background
                val badgeFg = if (note.isImagePack) ApexTheme.colors.teal.foreground else ApexTheme.colors.rose.foreground
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.16f)),
                    modifier = Modifier.size(width = 58.dp, height = 66.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(4.dp),
                    ) {
                        Icon(
                            imageVector = if (note.isImagePack) Icons.Rounded.Image else Icons.Outlined.PictureAsPdf,
                            contentDescription = if (note.isImagePack) "Image note pack" else "PDF note",
                            tint = badgeFg,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (note.isImagePack) "IMG" else "PDF",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeFg,
                            letterSpacing = 0.4.sp,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // Metadata Pills Row (Subject • Medium • GroupType)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (note.subject.isNotBlank()) {
                            SmallNoteTag(
                                text = note.subject,
                                bg = ApexTheme.colors.primarySoft,
                                fg = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (note.medium.isNotBlank()) {
                            SmallNoteTag(
                                text = note.medium,
                                bg = ApexTheme.colors.tint,
                                fg = ApexTheme.colors.slateText,
                            )
                        }
                    }

                    Text(
                        text = note.title,
                        fontSize = 15.5.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = buildList {
                            add(note.groupType.ifBlank { "Others" })
                            if (note.pageCount > 0L) {
                                add(if (note.isImagePack) "${note.pageCount} sheets" else "${note.pageCount} pages")
                            }
                            if (note.board.isNotBlank()) add(note.board)
                        }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = ApexTheme.colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (note.authorName.isNotBlank()) {
                        Text(
                            text = "By ${note.authorName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ApexTheme.colors.slateText,
                            maxLines = 1,
                        )
                    }
                }

                // Bookmark IconButton (full 48.dp touch target)
                IconButton(
                    onClick = onBookmarkToggle,
                    modifier = Modifier.testTag("note_bookmark_${note.id}"),
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark note",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else ApexTheme.colors.mutedText,
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.border)

            // Bottom Pricing & Action Row (NO Sample button — Free opens directly, Paid shows Buy Now only)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                when {
                    isOwned -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = ApexTheme.colors.success,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "OWNED",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.success,
                            )
                        }
                    }

                    note.isFree -> {
                        Surface(
                            color = ApexTheme.colors.successSoft,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "FREE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.success,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    else -> {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "₹${note.priceInr}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (note.mrpInr > note.priceInr) {
                                Text(
                                    text = "₹${note.mrpInr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = TextDecoration.LineThrough,
                                    color = ApexTheme.colors.mutedText,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                            if (note.discountPercent > 0) {
                                Surface(
                                    color = ApexTheme.colors.successSoft,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.padding(bottom = 2.dp),
                                ) {
                                    Text(
                                        text = "${note.discountPercent}% OFF",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ApexTheme.colors.success,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!canOpenDirectly && WhiteLabelConfig.ENABLE_DEMO_ENROLL && onDemoBuyClick != null) {
                        OutlinedButton(
                            onClick = onDemoBuyClick,
                            enabled = !isDemoBuying,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ApexTheme.colors.amber.foreground.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(40.dp)
                                .testTag("note_demo_buy_${note.id}"),
                        ) {
                            if (isDemoBuying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = ApexTheme.colors.amber.foreground,
                                )
                            } else {
                                Text(
                                    text = "Demo Buy",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ApexTheme.colors.amber.foreground,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { if (canOpenDirectly) onOpenNote() else onBuyClick() },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canOpenDirectly) ApexTheme.colors.success else MaterialTheme.colorScheme.onBackground,
                            contentColor = ApexTheme.colors.cardSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag(if (canOpenDirectly) "note_open_${note.id}" else "note_buy_${note.id}"),
                    ) {
                        if (canOpenDirectly) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = when {
                                isOwned -> "Read Note"
                                note.isFree -> "Read & Save"
                                else -> "Buy Now"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallNoteTag(
    text: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}
