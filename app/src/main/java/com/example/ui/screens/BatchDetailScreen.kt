package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.config.WhiteLabelConfig
import com.example.data.AnnouncementItem
import com.example.data.BatchDemoVideo
import com.example.data.BatchItem
import com.example.data.BatchSubjectFolder
import com.example.data.PaymentConfig
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.SubjectFolderIllustration
import com.example.ui.components.WhatsAppBrandIcon
import com.example.ui.components.batchBannerDrawable
import com.example.ui.theme.ApexTheme
import com.example.ui.theme.LightCanvas
import com.example.ui.theme.LightInk

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchDetailScreen(
    batch: BatchItem,
    subjectFolders: List<BatchSubjectFolder>,
    announcements: List<AnnouncementItem>,
    paymentConfig: PaymentConfig,
    isEnrolled: Boolean,
    isBookmarked: Boolean = false,
    isDemoEnrolling: Boolean = false,
    onBack: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onToggleBookmark: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenDemoVideo: (BatchDemoVideo) -> Unit = {},
    onDemoEnroll: () -> Unit = {},
    onBuyNow: () -> Unit,
    onOpenClasses: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val tabs = listOf("Description", "All classes", "Tests", "Community")
    var selectedTab by remember { mutableIntStateOf(0) }
    var activeFolder by remember { mutableStateOf<BatchSubjectFolder?>(null) }
    var showAllDemosSheet by remember { mutableStateOf(false) }
    var showAllTeachersSheet by remember { mutableStateOf(false) }
    var lockedPromptTitle by remember { mutableStateOf<String?>(null) }

    val fallbackBanner = remember(batch.bannerKey, batch.board, batch.classTag) {
        batchBannerDrawable(batch.bannerKey, batch.board, batch.classTag)
    }

    fun openExternalUrl(url: String) {
        if (url.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Scaffold(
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
                            modifier = Modifier.testTag("batch_detail_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = batch.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        // Authentic Green WhatsApp Brand Emblem
                        IconButton(
                            onClick = {
                                val cleanPhone = paymentConfig.whatsappNumber.filter { it.isDigit() }
                                val msg = Uri.encode("Hi DevSam Academy! I need help with ${batch.title}")
                                openExternalUrl("https://wa.me/$cleanPhone?text=$msg")
                            },
                            modifier = Modifier.testTag("batch_detail_whatsapp"),
                        ) {
                            WhatsAppBrandIcon(size = 26.dp)
                        }
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier.testTag("batch_detail_bookmark"),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isBookmarked) "Remove batch from saved" else "Save batch",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = onOpenAnnouncements,
                            modifier = Modifier.testTag("batch_detail_bell"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = "Announcements",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    PrimaryScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = ApexTheme.colors.cardSurface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        edgePadding = 14.dp,
                        indicator = {
                            TabRowDefaults.PrimaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(selectedTab),
                                height = 3.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        divider = { HorizontalDivider(color = ApexTheme.colors.borderStrong) },
                    ) {
                        tabs.forEachIndexed { index, title ->
                            val isSelected = selectedTab == index
                            Tab(
                                selected = isSelected,
                                onClick = { selectedTab = index },
                                modifier = Modifier.testTag("batch_tab_${title.lowercase().replace(" ", "_")}"),
                                text = {
                                    Text(
                                        text = title,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else ApexTheme.colors.mutedText,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = ApexTheme.colors.cardSurface,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (isEnrolled) {
                            Text(
                                text = "ENROLLED",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.success,
                            )
                            Text(
                                text = "Ready in Classroom",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.mutedText,
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ApexTheme.colors.mutedText,
                                        textDecoration = TextDecoration.LineThrough,
                                    )
                                }
                            }
                            if (batch.discountPercent > 0) {
                                Surface(
                                    color = ApexTheme.colors.successSoft,
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = "${batch.discountPercent}% OFF",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ApexTheme.colors.success,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (!isEnrolled && WhiteLabelConfig.ENABLE_DEMO_ENROLL) {
                        OutlinedButton(
                            onClick = onDemoEnroll,
                            enabled = !isDemoEnrolling,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, ApexTheme.colors.success),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .padding(end = 8.dp)
                                .testTag("batch_detail_demo_enroll"),
                        ) {
                            Text(
                                text = if (isDemoEnrolling) "Enrolling…" else "Demo Enroll",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.success,
                            )
                        }
                    }

                    Button(
                        onClick = if (isEnrolled) onOpenClasses else onBuyNow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isEnrolled) ApexTheme.colors.success else MaterialTheme.colorScheme.primary,
                            contentColor = ApexTheme.colors.cardSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("batch_detail_primary_cta"),
                    ) {
                        Text(
                            text = if (isEnrolled) "ENTER CLASSROOM" else "BUY NOW",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            label = "batch_detail_tab",
        ) { tab ->
            when (tab) {
                0 -> DescriptionTabContent(
                    batch = batch,
                    subjectFolders = subjectFolders,
                    fallbackBanner = fallbackBanner,
                    onOpenFolder = { activeFolder = it },
                    onOpenAllClasses = { selectedTab = 1 },
                    onOpenTerms = onOpenTerms,
                    onOpenDemoVideo = onOpenDemoVideo,
                    onViewAllDemos = { showAllDemosSheet = true },
                    onViewAllTeachers = { showAllTeachersSheet = true },
                )
                1 -> AllClassesTabContent(
                    subjectFolders = subjectFolders,
                    isEnrolled = isEnrolled,
                    onFolderClick = { activeFolder = it },
                )
                2 -> TestsTabContent(
                    batch = batch,
                    isEnrolled = isEnrolled,
                    onLockedClick = { lockedPromptTitle = it },
                    onStartTest = { if (isEnrolled) onOpenClasses() else onBuyNow() },
                )
                else -> CommunityTabContent(
                    announcements = announcements,
                    onOpenLink = ::openExternalUrl,
                )
            }
        }
    }

    // Subject Chapters Modal Sheet — STRICTLY LOCKED until enrolled!
    activeFolder?.let { folder ->
        ModalBottomSheet(
            onDismissRequest = { activeFolder = null },
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SubjectFolderIllustration(iconKey = folder.iconKey, size = 48.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.subjectName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${folder.chapterCount} Chapters • ${if (isEnrolled) "Unlocked" else "Purchase to Unlock"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isEnrolled) ApexTheme.colors.success else ApexTheme.colors.warning,
                        )
                    }
                    if (!isEnrolled) {
                        Surface(
                            color = ApexTheme.colors.amber.background,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = ApexTheme.colors.amber.foreground,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "LOCKED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ApexTheme.colors.amber.foreground,
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = ApexTheme.colors.borderStrong)

                if (folder.chapters.isEmpty()) {
                    Text(
                        text = "Chapters for ${folder.subjectName} will appear here as classes begin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexTheme.colors.slateText,
                    )
                } else {
                    folder.chapters.forEach { chapter ->
                        Surface(
                            color = if (isEnrolled) ApexTheme.colors.cardSurface else ApexTheme.colors.tint,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!isEnrolled) {
                                        lockedPromptTitle = chapter.title
                                    }
                                }
                                .testTag("chapter_row_${chapter.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!isEnrolled) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ApexTheme.colors.amber.background),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Locked chapter",
                                            tint = ApexTheme.colors.amber.foreground,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chapter.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${chapter.lectureCount} Lectures • ${chapter.pdfCount} PDFs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ApexTheme.colors.mutedText,
                                    )
                                }
                                if (isEnrolled) {
                                    IconButton(onClick = onOpenClasses) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayCircle,
                                            contentDescription = "Open in Classroom",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    IconButton(onClick = onOpenClasses) {
                                        Icon(
                                            imageVector = Icons.Outlined.PictureAsPdf,
                                            contentDescription = "Open Notes in Classroom",
                                            tint = ApexTheme.colors.danger,
                                        )
                                    }
                                } else {
                                    Surface(
                                        color = ApexTheme.colors.cardSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                                    ) {
                                        Text(
                                            text = "Unlock",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!isEnrolled) {
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            activeFolder = null
                            onBuyNow()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("locked_sheet_buy_now"),
                    ) {
                        Text(
                            text = "BUY NOW TO UNLOCK ALL CHAPTERS • ₹${batch.salePriceInr}",
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }

    // View All Demo Videos Modal Sheet
    if (showAllDemosSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAllDemosSheet = false },
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "All Demo Videos (${batch.demoVideos.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                HorizontalDivider(color = ApexTheme.colors.borderStrong)
                batch.demoVideos.forEach { video ->
                    Surface(
                        color = ApexTheme.colors.cardSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showAllDemosSheet = false
                                onOpenDemoVideo(video)
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 104.dp, height = 62.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexTheme.colors.tint),
                                contentAlignment = Alignment.Center,
                            ) {
                                AsyncImage(
                                    model = video.resolvedThumbnailUrl.ifBlank { fallbackBanner },
                                    contentDescription = video.title,
                                    placeholder = painterResource(fallbackBanner),
                                    error = painterResource(fallbackBanner),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(LightInk.copy(alpha = 0.78f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = LightCanvas, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${video.subject} • ${video.durationLabel} • ${video.attachments.size} PDFs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexTheme.colors.mutedText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // View All Teachers Modal Sheet
    if (showAllTeachersSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAllTeachersSheet = false },
            containerColor = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "All Faculty Teachers (${batch.teachers.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                HorizontalDivider(color = ApexTheme.colors.borderStrong)
                batch.teachers.forEachIndexed { idx, teacher ->
                    val token = listOf("sky", "mint", "lavender", "amber")[idx % 4]
                    val pastel = ApexTheme.colors.pastelFor(token)
                    Surface(
                        color = ApexTheme.colors.cardSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier.fillMaxWidth(),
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
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(pastel.foreground),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = teacher.initials,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LightCanvas,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = teacher.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = teacher.subject,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = pastel.foreground,
                                )
                                Text(
                                    text = teacher.experienceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApexTheme.colors.mutedText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Locked Content Dialog
    lockedPromptTitle?.let { lockedName ->
        AlertDialog(
            onDismissRequest = { lockedPromptTitle = null },
            containerColor = ApexTheme.colors.cardSurface,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = ApexTheme.colors.amber.foreground,
                    modifier = Modifier.size(30.dp),
                )
            },
            title = {
                Text(
                    text = "Chapter Locked",
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    text = "\"$lockedName\" is reserved for enrolled students. Purchase this batch (₹${batch.salePriceInr}) to unlock every lecture, chapter PDF, and mock test.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexTheme.colors.slateText,
                )
            },
            dismissButton = {
                TextButton(onClick = { lockedPromptTitle = null }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        lockedPromptTitle = null
                        activeFolder = null
                        onBuyNow()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Text("BUY NOW", fontWeight = FontWeight.ExtraBold)
                }
            },
        )
    }
}

@Composable
private fun DescriptionTabContent(
    batch: BatchItem,
    subjectFolders: List<BatchSubjectFolder>,
    fallbackBanner: Int,
    onOpenFolder: (BatchSubjectFolder) -> Unit,
    onOpenAllClasses: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenDemoVideo: (BatchDemoVideo) -> Unit,
    onViewAllDemos: () -> Unit,
    onViewAllTeachers: () -> Unit,
) {
    var otherDetailsExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Bundled 16:9 Hero Banner
        item(key = "hero_banner") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                ) {
                    AsyncDrawableImage(
                        drawableRes = fallbackBanner,
                        contentDescription = batch.title,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // "Regular" Highlights Box (Warm Ivory + Sandstone Border)
        if (batch.highlights.isNotEmpty()) {
            item(key = "regular_box") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Regular",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        color = ApexTheme.colors.cardSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            Surface(
                                color = ApexTheme.colors.butter.background,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "REGULAR PLAN HIGHLIGHTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ApexTheme.colors.butter.foreground,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            batch.highlights.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    pair.forEach { text ->
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Verified,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(16.dp),
                                            )
                                            Text(
                                                text = text,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // "This Batch Includes"
        item(key = "includes_box") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "This Batch Includes",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                    color = ApexTheme.colors.cardSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (batch.durationLabel.isNotBlank()) {
                            IncludeRow(Icons.Outlined.CalendarToday, "Course Duration", batch.durationLabel, ApexTheme.colors.sky.background, ApexTheme.colors.sky.foreground)
                        }
                        if (batch.validityLabel.isNotBlank()) {
                            IncludeRow(Icons.Outlined.CheckCircle, "Validity", batch.validityLabel, ApexTheme.colors.mint.background, ApexTheme.colors.mint.foreground)
                        }
                        if (batch.supportContact.isNotBlank()) {
                            IncludeRow(Icons.Outlined.SupportAgent, "Student Support", batch.supportContact, ApexTheme.colors.amber.background, ApexTheme.colors.amber.foreground)
                        }
                        if (batch.subjectsSummary.isNotBlank()) {
                            IncludeRow(Icons.Outlined.AutoStories, "Subjects Covered", batch.subjectsSummary, ApexTheme.colors.lavender.background, ApexTheme.colors.lavender.foreground)
                        }
                    }
                }
            }
        }

        // Demo Videos (Unlimited + View All + Full-Screen YouTube-Style Player!)
        if (batch.demoVideos.isNotEmpty()) {
            item(key = "demo_videos") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Demo Videos (${batch.demoVideos.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "View all",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable(onClick = onViewAllDemos)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("demo_videos_view_all"),
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        batch.demoVideos.forEach { video ->
                            Surface(
                                color = ApexTheme.colors.cardSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                                modifier = Modifier
                                    .width(226.dp)
                                    .clickable { onOpenDemoVideo(video) }
                                    .testTag("demo_video_card_${video.id}"),
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .background(ApexTheme.colors.tint),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AsyncImage(
                                            model = video.resolvedThumbnailUrl.ifBlank { fallbackBanner },
                                            contentDescription = video.title,
                                            placeholder = painterResource(fallbackBanner),
                                            error = painterResource(fallbackBanner),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(LightInk.copy(alpha = 0.80f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PlayArrow,
                                                contentDescription = "Play demo",
                                                tint = LightCanvas,
                                                modifier = Modifier.size(28.dp),
                                            )
                                        }
                                        Surface(
                                            color = LightInk.copy(alpha = 0.80f),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp),
                                        ) {
                                            Text(
                                                text = video.durationLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = LightCanvas,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = video.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${video.subject} • ${video.attachments.size} Attachments",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ApexTheme.colors.mutedText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Know Your Teachers (+ View All)
        if (batch.teachers.isNotEmpty()) {
            item(key = "teachers") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Know Your Teachers",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "View all",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable(onClick = onViewAllTeachers)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("teachers_view_all"),
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        batch.teachers.forEachIndexed { idx, teacher ->
                            val token = listOf("sky", "mint", "lavender", "amber")[idx % 4]
                            val pastel = ApexTheme.colors.pastelFor(token)
                            Surface(
                                color = ApexTheme.colors.cardSurface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                                modifier = Modifier.width(152.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(pastel.foreground),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = teacher.initials,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = LightCanvas,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                    Text(
                                        text = teacher.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        color = pastel.background,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = teacher.subject,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = pastel.foreground,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                    Text(
                                        text = teacher.experienceLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ApexTheme.colors.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Checkout Your Schedule ("View all" switches directly to All classes tab!)
        if (subjectFolders.isNotEmpty()) {
            item(key = "schedule") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Checkout Your Schedule",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "View all",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable(onClick = onOpenAllClasses)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .testTag("schedule_view_all"),
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        subjectFolders.take(6).forEach { folder ->
                            Surface(
                                color = ApexTheme.colors.cardSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                                modifier = Modifier
                                    .width(104.dp)
                                    .clickable { onOpenFolder(folder) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SubjectFolderIllustration(iconKey = folder.iconKey, size = 44.dp)
                                    Text(
                                        text = folder.subjectName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Expandable "Other Details" Accordion (100% DB / Admin Driven)
        if (batch.otherDetails.isNotEmpty()) {
            item(key = "other_details") {
                Surface(
                    color = ApexTheme.colors.cardSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { otherDetailsExpanded = !otherDetailsExpanded }
                        .testTag("batch_other_details_toggle"),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ApexTheme.colors.butter.background),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = ApexTheme.colors.butter.foreground,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Other Details",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = if (otherDetailsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        AnimatedVisibility(visible = otherDetailsExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HorizontalDivider(color = ApexTheme.colors.border)
                                batch.otherDetails.forEach { detail ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Text(
                                            text = detail.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ApexTheme.colors.mutedText,
                                            modifier = Modifier.weight(0.42f),
                                        )
                                        Text(
                                            text = detail.value,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(0.58f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Terms & Conditions Row
        item(key = "terms_row") {
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenTerms)
                    .testTag("batch_detail_terms_row"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ApexTheme.colors.primarySoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Gavel,
                            contentDescription = "Terms & Conditions",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Terms & Conditions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = batch.termsSummary.ifBlank {
                                "Tap to review batch access, refund, and student policy."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ApexTheme.colors.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = ApexTheme.colors.mutedText,
                    )
                }
            }
        }

        // FAQs Accordion
        if (batch.faqs.isNotEmpty()) {
            item(key = "faq_header") {
                Text(
                    text = "FAQ's",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            items(batch.faqs, key = { it.question }) { faq ->
                var expanded by remember { mutableStateOf(false) }
                Surface(
                    color = ApexTheme.colors.cardSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded },
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = faq.question,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Text(
                                text = faq.answer,
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.slateText,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncludeRow(
    icon: ImageVector,
    label: String,
    value: String,
    bgColor: Color,
    fgColor: Color,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = ApexTheme.colors.mutedText,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun AllClassesTabContent(
    subjectFolders: List<BatchSubjectFolder>,
    isEnrolled: Boolean,
    onFolderClick: (BatchSubjectFolder) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!isEnrolled) {
            item(key = "locked_notice") {
                Surface(
                    color = ApexTheme.colors.amber.background,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.amber.foreground.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Locked",
                            tint = ApexTheme.colors.amber.foreground,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "All chapters are locked. Purchase this batch to unlock every lecture & PDF.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = ApexTheme.colors.amber.foreground,
                        )
                    }
                }
            }
        }
        items(subjectFolders, key = { it.id }, contentType = { "subject_folder" }) { folder ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ApexTheme.colors.cardSurface,
                border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onFolderClick(folder) }
                    .testTag("subject_folder_${folder.id}"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SubjectFolderIllustration(iconKey = folder.iconKey, size = 50.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.subjectName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${folder.chapterCount} Chapters${if (!isEnrolled) " • Locked" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (!isEnrolled) ApexTheme.colors.amber.foreground else ApexTheme.colors.mutedText,
                        )
                    }
                    Surface(
                        color = if (!isEnrolled) ApexTheme.colors.amber.background else ApexTheme.colors.tint,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (!isEnrolled) Icons.Rounded.Lock else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = if (!isEnrolled) "Locked" else "Open ${folder.subjectName}",
                                tint = if (!isEnrolled) ApexTheme.colors.amber.foreground else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TestsTabContent(
    batch: BatchItem,
    isEnrolled: Boolean,
    onLockedClick: (String) -> Unit,
    onStartTest: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (batch.tests.isEmpty()) {
            item {
                Surface(
                    color = ApexTheme.colors.amber.background,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Quiz, contentDescription = null, tint = ApexTheme.colors.amber.foreground, modifier = Modifier.size(32.dp))
                        Text("Weekly Mock Tests Coming Soon", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                        Text("Live objective and subjective board tests appear here once scheduled.", style = MaterialTheme.typography.bodySmall, color = ApexTheme.colors.slateText)
                    }
                }
            }
        } else {
            items(batch.tests, key = { it.id }) { test ->
                val locked = !test.isFree && !isEnrolled
                Surface(
                    color = ApexTheme.colors.cardSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (locked) onLockedClick(test.title) else onStartTest() },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ApexTheme.colors.amber.background),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (locked) Icons.Rounded.Lock else Icons.Outlined.Quiz,
                                contentDescription = null,
                                tint = ApexTheme.colors.amber.foreground,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(test.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${test.questionsCount} Qs • ${test.durationMinutes} mins • ${test.dateLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApexTheme.colors.mutedText,
                            )
                        }
                        Surface(
                            color = if (!locked) ApexTheme.colors.successSoft else ApexTheme.colors.amber.background,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = if (test.isFree) "FREE" else if (isEnrolled) "START" else "LOCKED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!locked) ApexTheme.colors.success else ApexTheme.colors.amber.foreground,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityTabContent(
    announcements: List<AnnouncementItem>,
    onOpenLink: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(announcements, key = { it.id }) { ann ->
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.2.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(ApexTheme.colors.primarySoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(ann.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(ann.postedLabel, style = MaterialTheme.typography.labelSmall, color = ApexTheme.colors.mutedText)
                        }
                    }
                    Text(ann.message, style = MaterialTheme.typography.bodyMedium, color = ApexTheme.colors.slateText)
                    if (ann.liveLink.isNotBlank()) {
                        Surface(
                            color = ApexTheme.colors.primarySoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.clickable { onOpenLink(ann.liveLink) },
                        ) {
                            Text(
                                text = "Watch Live / Open Link →",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
