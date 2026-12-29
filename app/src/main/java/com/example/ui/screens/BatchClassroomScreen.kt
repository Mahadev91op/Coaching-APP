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
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnnouncementItem
import com.example.data.BatchItem
import com.example.data.BatchSubjectFolder
import com.example.data.BatchTestItem
import com.example.data.PaymentConfig
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SubjectFolderIllustration
import com.example.ui.components.WhatsAppBrandIcon
import com.example.ui.components.pressScaleModifier
import com.example.ui.theme.ApexTheme

/**
 * Dedicated study-only unlocked Batch Classroom screen opened from My Classroom -> Batches.
 * - Zero purchase clutter, zero locks, zero Buy Now bars.
 * - 3 focused study tabs: Subjects | Tests | Notices.
 * - Follows DESIGN_RULES.md (Meta Astryx warm off-white tokens, zero inline hex codes).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchClassroomScreen(
    batch: BatchItem,
    subjectFolders: List<BatchSubjectFolder>,
    announcements: List<AnnouncementItem>,
    paymentConfig: PaymentConfig,
    onBack: () -> Unit,
    onOpenAnnouncements: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val tabs = listOf("Subjects", "Tests", "Notices")
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeFolder by remember { mutableStateOf<BatchSubjectFolder?>(null) }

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
                                    text = "ENROLLED • ${batch.medium}",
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
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = "Announcements",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    PrimaryTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = ApexTheme.colors.cardSurface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        indicator = {
                            TabRowDefaults.PrimaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(selectedTab),
                                width = 44.dp,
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
                                    Text(
                                        text = when (idx) {
                                            0 -> "$label (${subjectFolders.size})"
                                            1 -> "$label (${batch.tests.size})"
                                            else -> "$label (${announcements.size})"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else ApexTheme.colors.mutedText,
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
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "batch_classroom_tab",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { tab ->
            when (tab) {
                0 -> ClassroomSubjectsList(
                    folders = subjectFolders,
                    onFolderClick = { activeFolder = it },
                )
                1 -> ClassroomTestsList(
                    tests = batch.tests,
                    onStartTest = { test ->
                        openExternalUrl("https://devsamacademy.in/tests/${batch.id}/${test.id}")
                    },
                )
                else -> ClassroomNoticesList(
                    announcements = announcements,
                    onOpenLink = { url -> openExternalUrl(url) },
                )
            }
        }
    }

    activeFolder?.let { folder ->
        ModalBottomSheet(
            onDismissRequest = { activeFolder = null },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SubjectFolderIllustration(iconKey = folder.iconKey, size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.subjectName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${folder.chapters.size.coerceAtLeast(folder.chapterCount)} chapters • Fully unlocked",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ApexTheme.colors.success,
                        )
                    }
                }
                HorizontalDivider(color = ApexTheme.colors.border)

                if (folder.chapters.isEmpty()) {
                    Text(
                        text = "New lectures and PDFs for ${folder.subjectName} will appear here as classes go live.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexTheme.colors.mutedText,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(folder.chapters, key = { it.id }) { chapter ->
                            Surface(
                                color = ApexTheme.colors.cardSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = chapter.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${chapter.lectureCount} lectures • ${chapter.pdfCount} PDFs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ApexTheme.colors.mutedText,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (chapter.videoUrl.isNotBlank()) {
                                            Button(
                                                onClick = { openExternalUrl(chapter.videoUrl) },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.onBackground,
                                                    contentColor = ApexTheme.colors.cardSurface,
                                                ),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                modifier = Modifier.height(38.dp),
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Watch Lecture", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
                                            }
                                        }
                                        if (chapter.pdfUrl.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { openExternalUrl(chapter.pdfUrl) },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                modifier = Modifier.height(38.dp),
                                            ) {
                                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Open PDF", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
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
private fun ClassroomSubjectsList(
    folders: List<BatchSubjectFolder>,
    onFolderClick: (BatchSubjectFolder) -> Unit,
) {
    if (folders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Outlined.MenuBook,
                title = "Subjects syncing soon",
                description = "Your enrolled batch subjects and chapters will appear here right away.",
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
        items(folders, key = { it.id }, contentType = { "subject_folder" }) { folder ->
            val interaction = remember { MutableInteractionSource() }
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScaleModifier(interaction, pressedScale = 0.985f)
                    .clickable(interactionSource = interaction, indication = null) { onFolderClick(folder) }
                    .testTag("classroom_folder_${folder.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SubjectFolderIllustration(iconKey = folder.iconKey, size = 48.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = folder.subjectName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${folder.chapterCount} Chapters • Unlocked",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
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
                                contentDescription = "Open chapters",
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
private fun ClassroomTestsList(
    tests: List<BatchTestItem>,
    onStartTest: (BatchTestItem) -> Unit,
) {
    if (tests.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Outlined.Quiz,
                title = "No tests scheduled yet",
                description = "Weekly tests and mock papers will appear here when published.",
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
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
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
                        Text(
                            text = test.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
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
                                text = "${test.questionsCount} Qs • ${test.durationMinutes} min • ${test.dateLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.mutedText,
                            )
                        }
                    }
                    Button(
                        onClick = { onStartTest(test) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onBackground,
                            contentColor = ApexTheme.colors.cardSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(38.dp),
                    ) {
                        Text("Start", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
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
