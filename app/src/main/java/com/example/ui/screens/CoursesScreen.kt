package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.config.WhiteLabelConfig
import com.example.data.Course
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.CourseCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MediumTag
import com.example.ui.components.PriceDisplay
import com.example.ui.components.RatingPill
import com.example.ui.components.resolveThumbnailDrawable
import com.example.ui.theme.ApexTheme

@Composable
fun CoursesScreen(
    courses: List<Course>,
    selectedCategory: String,
    selectedMedium: String,
    searchQuery: String,
    onCategorySelected: (String) -> Unit,
    onMediumSelected: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onCourseClick: (Course) -> Unit,
    errorMessage: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Explore Batches",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search batches or instructors...") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = ApexTheme.colors.border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("courses_search_input"),
                )
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(WhiteLabelConfig.CATEGORIES) { cat ->
                    FilterChip(
                        selected = cat == selectedCategory,
                        onClick = { onCategorySelected(cat) },
                        label = { Text(if (cat == "All") "All Classes" else cat) },
                        modifier = Modifier.testTag("course_cat_$cat"),
                    )
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(WhiteLabelConfig.MEDIUMS) { medium ->
                    FilterChip(
                        selected = medium == selectedMedium,
                        onClick = { onMediumSelected(medium) },
                        label = { Text(if (medium == "All") "All Mediums" else medium) },
                        modifier = Modifier.testTag("course_medium_$medium"),
                    )
                }
            }
        }

        if (errorMessage != null && courses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.School,
                    title = "Unable to load live courses",
                    description = errorMessage,
                    actionLabel = if (onRetry != null) "Retry" else null,
                    onActionClick = onRetry,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .testTag("courses_retry_card"),
                )
            }
        } else if (courses.isEmpty()) {
            val hasFilters = selectedCategory != "All" || selectedMedium != "All" || searchQuery.isNotBlank()
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.School,
                    title = if (hasFilters) "No batches match your filter" else "No courses published yet",
                    description = if (hasFilters) "Try clearing the search query or selecting All Classes."
                    else "Courses added in the Admin Panel will appear here automatically.",
                    actionLabel = if (hasFilters) "Reset Filters" else if (onRetry != null) "Refresh" else null,
                    onActionClick = if (hasFilters) {
                        {
                            onCategorySelected("All")
                            onMediumSelected("All")
                            onSearchChange("")
                        }
                    } else onRetry,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        } else {
            items(courses, key = { it.id }) { course ->
                CourseCard(
                    course = course,
                    onViewBatch = { onCourseClick(course) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailSheet(
    course: Course,
    onDismiss: () -> Unit,
    onStartPreview: () -> Unit,
    onEnrollClick: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var detailTab by remember { mutableIntStateOf(0) }
    var expandedChapterId by remember(course.id) {
        mutableStateOf(course.lessons.firstOrNull()?.id)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Lecture Player Preview Card (HLS / Unlisted YouTube ready)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A0A0A))
                    .clickable(onClick = onStartPreview),
            ) {
                AsyncDrawableImage(
                    drawableRes = resolveThumbnailDrawable(course.thumbnailKey),
                    remoteUrl = course.thumbnailUrl,
                    contentDescription = course.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0A0A0A).copy(alpha = 0.45f)),
                )
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play free preview lecture",
                            tint = Color(0xFF0A0A0A),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Surface(
                        color = Color(0xFF0A0A0A).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "FREE PREVIEW · HLS / UNLISTED READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediumTag(course.medium)
                RatingPill(course.rating)
                Text(
                    text = "${course.reviewCount} reviews",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApexTheme.colors.mutedText,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = course.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApexTheme.colors.mutedText,
                )
                Text(
                    text = "Faculty: ${course.instructorName} · ${course.instructorRole}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ApexTheme.colors.success,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // PW-style Batch Detail Segmented Switcher
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Overview", "Chapters (${course.lessons.size})", "DPPs & Tests").forEachIndexed { idx, label ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                        onClick = { detailTab = idx },
                        selected = detailTab == idx,
                        modifier = Modifier.testTag("batch_detail_tab_$idx"),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }

            when (detailTab) {
                0 -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ApexTheme.colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "What's included in this batch",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            course.highlights.forEach { item ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = ApexTheme.colors.success,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Expandable Subjects / Chapters Accordion
                    course.lessons.forEachIndexed { idx, lesson ->
                        val isExpanded = expandedChapterId == lesson.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ApexTheme.colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedChapterId = if (isExpanded) null else lesson.id
                                        }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${idx + 1}. ${lesson.title}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Text(
                                            text = "${lesson.durationLabel} · ${lesson.dppItems.size} DPP · ${lesson.quiz.size} Quiz Qs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ApexTheme.colors.mutedText,
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (isExpanded) "Collapse chapter" else "Expand chapter",
                                        tint = ApexTheme.colors.mutedText,
                                    )
                                }
                                AnimatedVisibility(visible = isExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp)
                                            .padding(bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        HorizontalDivider(color = ApexTheme.colors.border)
                                        Text(
                                            text = lesson.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ApexTheme.colors.mutedText,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Surface(
                                                color = ApexTheme.colors.notesTealSoft,
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Text(
                                                    text = "${lesson.dppItems.size} DPP Notes",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ApexTheme.colors.notesTeal,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                )
                                            }
                                            if (lesson.quiz.isNotEmpty()) {
                                                Surface(
                                                    color = ApexTheme.colors.warningSoft,
                                                    shape = RoundedCornerShape(6.dp),
                                                ) {
                                                    Text(
                                                        text = "Practice Test (${lesson.quiz.size} Q)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ApexTheme.colors.warning,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    val totalDpps = course.lessons.sumOf { it.dppItems.size }
                    val totalQuizQs = course.lessons.sumOf { it.quiz.size }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ApexTheme.colors.notesTealSoft,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Outlined.Description, null, tint = ApexTheme.colors.notesTeal, modifier = Modifier.size(18.dp))
                                Text("$totalDpps DPPs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ApexTheme.colors.notesTeal)
                                Text("Daily Practice Sheets", style = MaterialTheme.typography.labelSmall, color = ApexTheme.colors.mutedText)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ApexTheme.colors.warningSoft,
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Outlined.Quiz, null, tint = ApexTheme.colors.warning, modifier = Modifier.size(18.dp))
                                Text("$totalQuizQs Quiz Qs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ApexTheme.colors.warning)
                                Text("Chapter Practice Tests", style = MaterialTheme.typography.labelSmall, color = ApexTheme.colors.mutedText)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = ApexTheme.colors.border)

            PriceDisplay(priceInr = course.priceInr, mrpInr = course.mrpInr)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onStartPreview,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("start_preview_button"),
                ) {
                    Text("Open Classroom")
                }
                Button(
                    onClick = onEnrollClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 48.dp)
                        .testTag("enroll_now_button"),
                ) {
                    Text("Buy Batch")
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
