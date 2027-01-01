package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BatchItem
import com.example.data.McqQuestion
import com.example.data.TestLanguageMode
import com.example.data.TestPaper
import com.example.data.formatExamTimer
import com.example.data.formatMarks
import com.example.ui.theme.ApexTheme
import kotlinx.coroutines.delay

/**
 * Full in-app MCQ Exam Screen:
 * - Pre-exam briefing with marking scheme, duration, and HI+EN / Hindi / English selector.
 * - Active timed exam mode with auto-submit at 00:00 and danger red timer under 2 minutes.
 * - Color-coded Question Palette modal sheet (Answered, Marked, Current, Not Visited).
 * - Clear Response, Mark for Review, Save & Next, and Submit confirmation dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun McqTestScreen(
    batch: BatchItem,
    paper: TestPaper,
    questions: List<McqQuestion>,
    isSubmitting: Boolean = false,
    onSubmit: (selectedAnswers: List<Int>, timeTakenSeconds: Long) -> Unit,
    onBack: () -> Unit,
) {
    var hasStarted by remember { mutableStateOf(false) }
    var languageMode by remember { mutableStateOf(TestLanguageMode.BILINGUAL) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var showPalette by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var autoSubmitted by remember { mutableStateOf(false) }

    val totalSeconds = remember(paper.durationMinutes) {
        (paper.durationMinutes.coerceIn(1, 360) * 60)
    }
    var remainingSeconds by remember(totalSeconds) { mutableIntStateOf(totalSeconds) }

    val selectedAnswers = remember(questions) {
        mutableStateListOf<Int>().apply { repeat(questions.size) { add(-1) } }
    }
    val markedForReview = remember(questions) { mutableStateSetOf<Int>() }
    val visitedIndices = remember(questions) { mutableStateSetOf(0) }

    LaunchedEffect(currentIndex) {
        visitedIndices.add(currentIndex)
    }

    LaunchedEffect(hasStarted, remainingSeconds, isSubmitting, autoSubmitted) {
        if (!hasStarted || isSubmitting || autoSubmitted) return@LaunchedEffect
        if (remainingSeconds <= 0) {
            autoSubmitted = true
            onSubmit(selectedAnswers.toList(), totalSeconds.toLong())
            return@LaunchedEffect
        }
        delay(1_000L)
        remainingSeconds -= 1
    }

    BackHandler {
        if (hasStarted && !isSubmitting) {
            showExitDialog = true
        } else {
            onBack()
        }
    }

    val answeredCount = selectedAnswers.count { it >= 0 }
    val markedCount = markedForReview.size
    val skippedCount = (questions.size - answeredCount).coerceAtLeast(0)
    val timeUsedSeconds = (totalSeconds - remainingSeconds).coerceIn(0, totalSeconds).toLong()

    if (!hasStarted) {
        McqBriefingView(
            batch = batch,
            paper = paper,
            questionCount = questions.size,
            languageMode = languageMode,
            onSelectLanguage = { languageMode = it },
            onStartExam = { hasStarted = true },
            onBack = onBack,
        )
        return
    }

    val currentQuestion = questions.getOrNull(currentIndex)
    val isUrgentTime = remainingSeconds <= 120

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = ApexTheme.colors.cardSurface, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = { showExitDialog = true },
                            enabled = !isSubmitting,
                            modifier = Modifier.testTag("mcq_exit_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Exit exam",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = paper.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Q ${currentIndex + 1}/${questions.size} • $answeredCount answered",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.mutedText,
                            )
                        }
                        // Countdown timer pill
                        Surface(
                            color = if (isUrgentTime) ApexTheme.colors.dangerSoft else ApexTheme.colors.tint,
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                if (isUrgentTime) ApexTheme.colors.danger else ApexTheme.colors.borderStrong,
                            ),
                            modifier = Modifier.testTag("mcq_timer_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = "Time left",
                                    tint = if (isUrgentTime) ApexTheme.colors.danger else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = formatExamTimer(remainingSeconds),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isUrgentTime) ApexTheme.colors.danger else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        IconButton(
                            onClick = { showPalette = true },
                            modifier = Modifier.testTag("mcq_palette_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GridView,
                                contentDescription = "Open question palette",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    // Smooth progress line
                    LinearProgressIndicator(
                        progress = {
                            if (questions.isEmpty()) 0f
                            else (answeredCount.toFloat() / questions.size.toFloat()).coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = ApexTheme.colors.success,
                        trackColor = ApexTheme.colors.tint,
                        strokeCap = StrokeCap.Butt,
                    )

                    // Compact language toggle strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TestLanguageMode.entries.forEach { mode ->
                            val active = languageMode == mode
                            Surface(
                                color = if (active) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.tint,
                                shape = CircleShape,
                                onClick = { languageMode = mode },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("mcq_lang_${mode.name.lowercase()}"),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (active) ApexTheme.colors.cardSurface else ApexTheme.colors.slateText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = paper.markingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ApexTheme.colors.mutedText,
                            maxLines = 1,
                        )
                    }
                    HorizontalDivider(color = ApexTheme.colors.border)
                }
            }
        },
        bottomBar = {
            Surface(
                color = ApexTheme.colors.cardSurface,
                border = BorderStroke(1.dp, ApexTheme.colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (currentIndex in selectedAnswers.indices) {
                                    selectedAnswers[currentIndex] = -1
                                }
                            },
                            enabled = !isSubmitting && (selectedAnswers.getOrNull(currentIndex) ?: -1) >= 0,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mcq_clear_button"),
                        ) {
                            Text("Clear", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        val isMarked = currentIndex in markedForReview
                        OutlinedButton(
                            onClick = {
                                if (isMarked) markedForReview.remove(currentIndex)
                                else markedForReview.add(currentIndex)
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isMarked) ApexTheme.colors.amber.foreground else ApexTheme.colors.borderStrong,
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("mcq_mark_review_button"),
                        ) {
                            Icon(
                                imageVector = if (isMarked) Icons.Rounded.Flag else Icons.Outlined.Flag,
                                contentDescription = null,
                                tint = if (isMarked) ApexTheme.colors.amber.foreground else ApexTheme.colors.slateText,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isMarked) "Marked" else "Review",
                                fontWeight = FontWeight.Bold,
                                color = if (isMarked) ApexTheme.colors.amber.foreground else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { if (currentIndex > 0) currentIndex -= 1 },
                            enabled = currentIndex > 0 && !isSubmitting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("mcq_prev_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Previous question",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        val isLast = currentIndex >= questions.lastIndex
                        Button(
                            onClick = {
                                if (isLast) showSubmitDialog = true
                                else currentIndex += 1
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLast) ApexTheme.colors.success else MaterialTheme.colorScheme.onBackground,
                                contentColor = ApexTheme.colors.cardSurface,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mcq_next_or_submit_button"),
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    color = ApexTheme.colors.cardSurface,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Text(
                                    text = if (isLast) "Review & Submit" else "Save & Next",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                if (!isLast) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (currentQuestion == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text("No questions available for this test.")
            }
        } else {
            val selectedOpt = selectedAnswers.getOrNull(currentIndex) ?: -1
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Question header card
                Surface(
                    color = ApexTheme.colors.cardSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = ApexTheme.colors.primarySoft,
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = "Q${currentIndex + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            if (currentQuestion.subjectTag.isNotBlank()) {
                                Text(
                                    text = currentQuestion.subjectTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ApexTheme.colors.mutedText,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "+${formatMarks(paper.marksPerQuestion)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.success,
                            )
                        }

                        if (languageMode == TestLanguageMode.HINDI || languageMode == TestLanguageMode.BILINGUAL) {
                            val hi = currentQuestion.questionHi.ifBlank { currentQuestion.questionEn }
                            Text(
                                text = hi,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 24.sp,
                            )
                        }
                        if (languageMode == TestLanguageMode.ENGLISH ||
                            (languageMode == TestLanguageMode.BILINGUAL && currentQuestion.questionEn.isNotBlank() &&
                                currentQuestion.questionEn != currentQuestion.questionHi)
                        ) {
                            Text(
                                text = currentQuestion.questionEn.ifBlank { currentQuestion.questionHi },
                                style = if (languageMode == TestLanguageMode.BILINGUAL) MaterialTheme.typography.bodyMedium
                                else MaterialTheme.typography.titleMedium,
                                fontWeight = if (languageMode == TestLanguageMode.BILINGUAL) FontWeight.Medium else FontWeight.Bold,
                                color = if (languageMode == TestLanguageMode.BILINGUAL) ApexTheme.colors.slateText
                                else MaterialTheme.colorScheme.onSurface,
                                lineHeight = 22.sp,
                            )
                        }
                    }
                }

                // Option cards
                val optCount = currentQuestion.optionCount()
                for (optIdx in 0 until optCount) {
                    val letter = ('A' + optIdx).toString()
                    val isSelected = selectedOpt == optIdx
                    val optHi = currentQuestion.optionsHi.getOrNull(optIdx).orEmpty()
                    val optEn = currentQuestion.optionsEn.getOrNull(optIdx).orEmpty()
                    Surface(
                        color = if (isSelected) ApexTheme.colors.primarySoft else ApexTheme.colors.cardSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else ApexTheme.colors.borderStrong,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isSubmitting) {
                                selectedAnswers[currentIndex] = optIdx
                            }
                            .testTag("mcq_option_$optIdx"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primary else ApexTheme.colors.tint,
                                shape = CircleShape,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSelected) ApexTheme.colors.cardSurface else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (languageMode == TestLanguageMode.HINDI || languageMode == TestLanguageMode.BILINGUAL) {
                                    Text(
                                        text = optHi.ifBlank { optEn },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                if (languageMode == TestLanguageMode.ENGLISH ||
                                    (languageMode == TestLanguageMode.BILINGUAL && optEn.isNotBlank() && optEn != optHi)
                                ) {
                                    Text(
                                        text = optEn.ifBlank { optHi },
                                        style = if (languageMode == TestLanguageMode.BILINGUAL) MaterialTheme.typography.bodySmall
                                        else MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (languageMode == TestLanguageMode.ENGLISH && isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (languageMode == TestLanguageMode.BILINGUAL) ApexTheme.colors.mutedText
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPalette) {
        ModalBottomSheet(
            onDismissRequest = { showPalette = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ApexTheme.colors.cardSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Question Palette",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PaletteLegendDot("Answered ($answeredCount)", ApexTheme.colors.successSoft, ApexTheme.colors.success)
                    PaletteLegendDot("Marked ($markedCount)", ApexTheme.colors.amber.background, ApexTheme.colors.amber.foreground)
                    PaletteLegendDot("Left ($skippedCount)", ApexTheme.colors.tint, ApexTheme.colors.mutedText)
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 52.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                ) {
                    itemsIndexed(questions) { idx, _ ->
                        val isAns = (selectedAnswers.getOrNull(idx) ?: -1) >= 0
                        val isMark = idx in markedForReview
                        val isCurrent = idx == currentIndex
                        val bg = when {
                            isMark -> ApexTheme.colors.amber.background
                            isAns -> ApexTheme.colors.successSoft
                            idx in visitedIndices -> ApexTheme.colors.dangerSoft
                            else -> ApexTheme.colors.tint
                        }
                        val fg = when {
                            isMark -> ApexTheme.colors.amber.foreground
                            isAns -> ApexTheme.colors.success
                            idx in visitedIndices -> ApexTheme.colors.danger
                            else -> ApexTheme.colors.slateText
                        }
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isCurrent) 2.dp else 1.dp,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else ApexTheme.colors.border,
                            ),
                            onClick = {
                                currentIndex = idx
                                showPalette = false
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(48.dp)
                                .testTag("mcq_palette_item_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = fg,
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        showPalette = false
                        showSubmitDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApexTheme.colors.success,
                        contentColor = ApexTheme.colors.cardSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mcq_palette_submit"),
                ) {
                    Text("Submit Test Now", fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showSubmitDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSubmitting) showSubmitDialog = false },
            containerColor = ApexTheme.colors.cardSurface,
            title = {
                Text("Submit Test?", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Time used: ${formatExamTimer(timeUsedSeconds.toInt())} of ${paper.durationMinutes}:00",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ApexTheme.colors.slateText,
                    )
                    Surface(
                        color = ApexTheme.colors.tint,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            SubmitStat("Answered", answeredCount, ApexTheme.colors.success)
                            SubmitStat("Skipped", skippedCount, ApexTheme.colors.danger)
                            SubmitStat("Marked", markedCount, ApexTheme.colors.amber.foreground)
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSubmitDialog = false },
                    enabled = !isSubmitting,
                ) { Text("Keep Solving") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitDialog = false
                        onSubmit(selectedAnswers.toList(), timeUsedSeconds)
                    },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = ApexTheme.colors.success),
                    modifier = Modifier.testTag("mcq_confirm_submit"),
                ) { Text("Submit", fontWeight = FontWeight.ExtraBold) }
            },
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = ApexTheme.colors.cardSurface,
            title = { Text("Leave Exam?", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "Your current progress in this attempt will be lost if you exit without submitting.",
                    color = ApexTheme.colors.slateText,
                )
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text("Resume") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        onBack()
                    },
                ) { Text("Exit", color = ApexTheme.colors.danger, fontWeight = FontWeight.Bold) }
            },
        )
    }
}

@Composable
private fun McqBriefingView(
    batch: BatchItem,
    paper: TestPaper,
    questionCount: Int,
    languageMode: TestLanguageMode,
    onSelectLanguage: (TestLanguageMode) -> Unit,
    onStartExam: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = ApexTheme.colors.cardSurface, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("mcq_briefing_back")) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "Exam Instructions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    HorizontalDivider(color = ApexTheme.colors.border)
                }
            }
        },
        bottomBar = {
            Surface(color = ApexTheme.colors.cardSurface, border = BorderStroke(1.dp, ApexTheme.colors.border)) {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Button(
                        onClick = onStartExam,
                        enabled = questionCount > 0,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onBackground,
                            contentColor = ApexTheme.colors.cardSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("mcq_begin_exam_button"),
                    ) {
                        Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Begin Exam",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        color = ApexTheme.colors.amber.background,
                        shape = CircleShape,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Quiz,
                                contentDescription = null,
                                tint = ApexTheme.colors.amber.foreground,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = paper.subjectName.ifBlank { "Mock Test" }.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.amber.foreground,
                            )
                        }
                    }
                    Text(
                        text = paper.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = batch.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = ApexTheme.colors.mutedText,
                    )
                    HorizontalDivider(color = ApexTheme.colors.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        BriefingMetric("Questions", "$questionCount")
                        BriefingMetric("Duration", "${paper.durationMinutes} min")
                        BriefingMetric("Max Marks", formatMarks(questionCount * paper.marksPerQuestion))
                    }
                    Surface(
                        color = ApexTheme.colors.tint,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Marking Scheme: ${paper.markingLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Choose Question Language",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TestLanguageMode.entries.forEach { mode ->
                            val selected = mode == languageMode
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.tint,
                                shape = RoundedCornerShape(12.dp),
                                onClick = { onSelectLanguage(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("briefing_lang_${mode.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selected) ApexTheme.colors.cardSurface else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = ApexTheme.colors.cardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Rules & Tips",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    BulletLine("Timer auto-submits when it hits 00:00.")
                    BulletLine("Use the Question Palette icon to jump between questions.")
                    BulletLine("Mark tough questions for review and revisit before submitting.")
                    BulletLine("Your attempt & best score are saved securely to your account.")
                }
            }
        }
    }
}

@Composable
private fun BriefingMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ApexTheme.colors.mutedText,
        )
    }
}

@Composable
private fun BulletLine(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Text("•", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodySmall, color = ApexTheme.colors.slateText)
    }
}

@Composable
private fun PaletteLegendDot(label: String, bg: androidx.compose.ui.graphics.Color, dot: androidx.compose.ui.graphics.Color) {
    Surface(color = bg, shape = CircleShape) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(modifier = Modifier.size(8.dp).background(dot, CircleShape))
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = dot)
        }
    }
}

@Composable
private fun SubmitStat(label: String, value: Int, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ApexTheme.colors.mutedText,
        )
    }
}
