package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.McqQuestion
import com.example.data.TestAttemptRecord
import com.example.data.TestLanguageMode
import com.example.data.TestPaper
import com.example.data.formatExamTimer
import com.example.data.formatMarks
import com.example.ui.theme.ApexTheme

private enum class SolutionFilter(val label: String) {
    ALL("All"),
    CORRECT("Correct"),
    WRONG("Wrong"),
    SKIPPED("Skipped"),
}

/**
 * Post-exam analytics & bilingual solution review screen.
 */
@Composable
fun McqResultScreen(
    paper: TestPaper,
    questions: List<McqQuestion>,
    attempt: TestAttemptRecord,
    isNewBest: Boolean,
    savedToCloud: Boolean = true,
    onReattempt: () -> Unit,
    onBackToClassroom: () -> Unit,
) {
    BackHandler(onBack = onBackToClassroom)

    var filter by remember { mutableStateOf(SolutionFilter.ALL) }
    var languageMode by remember { mutableStateOf(TestLanguageMode.BILINGUAL) }

    val filteredQuestions = remember(questions, attempt.selectedAnswers, filter) {
        questions.mapIndexed { idx, q ->
            Triple(idx, q, attempt.selectedAnswers.getOrNull(idx) ?: -1)
        }.filter { (_, q, picked) ->
            when (filter) {
                SolutionFilter.ALL -> true
                SolutionFilter.CORRECT -> picked == q.correctIndex
                SolutionFilter.WRONG -> picked >= 0 && picked != q.correctIndex
                SolutionFilter.SKIPPED -> picked < 0
            }
        }
    }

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
                        IconButton(
                            onClick = onBackToClassroom,
                            modifier = Modifier.testTag("mcq_result_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to classroom",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Test Result",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = paper.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = ApexTheme.colors.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    HorizontalDivider(color = ApexTheme.colors.border)
                }
            }
        },
        bottomBar = {
            Surface(color = ApexTheme.colors.cardSurface, border = BorderStroke(1.dp, ApexTheme.colors.border)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onReattempt,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mcq_reattempt_button"),
                    ) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reattempt", fontWeight = FontWeight.ExtraBold)
                    }
                    Button(
                        onClick = onBackToClassroom,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onBackground,
                            contentColor = ApexTheme.colors.cardSurface,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mcq_done_button"),
                    ) {
                        Text("Classroom", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "score_hero") {
                Surface(
                    color = MaterialTheme.colorScheme.onBackground,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = ApexTheme.colors.amber.background,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "${attempt.percentScore}% Accuracy",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.cardSurface,
                            )
                            Spacer(Modifier.weight(1f))
                            if (isNewBest) {
                                Surface(color = ApexTheme.colors.success, shape = CircleShape) {
                                    Text(
                                        text = "NEW BEST",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ApexTheme.colors.cardSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = formatMarks(attempt.scoreMarks),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApexTheme.colors.cardSurface,
                            )
                            Text(
                                text = "/ ${formatMarks(attempt.maxMarks)} marks",
                                style = MaterialTheme.typography.titleSmall,
                                color = ApexTheme.colors.cardSurface.copy(alpha = 0.72f),
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        Text(
                            text = if (savedToCloud) "Saved to your account • ${paper.markingLabel}"
                            else "Calculated locally • Sign in to sync history",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApexTheme.colors.cardSurface.copy(alpha = 0.78f),
                        )
                    }
                }
            }

            item(key = "stats_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ResultStatTile("Correct", "${attempt.correctCount}", ApexTheme.colors.successSoft, ApexTheme.colors.success, Modifier.weight(1f))
                    ResultStatTile("Wrong", "${attempt.wrongCount}", ApexTheme.colors.dangerSoft, ApexTheme.colors.danger, Modifier.weight(1f))
                    ResultStatTile("Skipped", "${attempt.skippedCount}", ApexTheme.colors.tint, ApexTheme.colors.mutedText, Modifier.weight(1f))
                    ResultStatTile("Time", formatExamTimer(attempt.timeTakenSeconds.toInt()), ApexTheme.colors.primarySoft, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
            }

            item(key = "solution_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Detailed Solutions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TestLanguageMode.entries.forEach { mode ->
                                val active = languageMode == mode
                                Surface(
                                    color = if (active) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.cardSurface,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.onBackground else ApexTheme.colors.borderStrong),
                                    onClick = { languageMode = mode },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (active) ApexTheme.colors.cardSurface else ApexTheme.colors.slateText,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SolutionFilter.entries, key = { it.name }) { item ->
                            val selected = item == filter
                            val count = when (item) {
                                SolutionFilter.ALL -> questions.size
                                SolutionFilter.CORRECT -> attempt.correctCount
                                SolutionFilter.WRONG -> attempt.wrongCount
                                SolutionFilter.SKIPPED -> attempt.skippedCount
                            }
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primary else ApexTheme.colors.cardSurface,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else ApexTheme.colors.borderStrong),
                                onClick = { filter = item },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("result_filter_${item.name.lowercase()}"),
                            ) {
                                Text(
                                    text = "${item.label} ($count)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) ApexTheme.colors.cardSurface else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (filteredQuestions.isEmpty()) {
                item(key = "empty_filter") {
                    Surface(
                        color = ApexTheme.colors.cardSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, ApexTheme.colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("No questions in this filter.", color = ApexTheme.colors.mutedText)
                        }
                    }
                }
            } else {
                itemsIndexed(filteredQuestions, key = { _, triple -> triple.second.id.ifBlank { "q_${triple.first}" } }) { _, (origIdx, q, picked) ->
                    SolutionCard(
                        index = origIdx,
                        question = q,
                        pickedIndex = picked,
                        paper = paper,
                        languageMode = languageMode,
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultStatTile(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
                maxLines = 1,
            )
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = fg.copy(alpha = 0.85f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SolutionCard(
    index: Int,
    question: McqQuestion,
    pickedIndex: Int,
    paper: TestPaper,
    languageMode: TestLanguageMode,
) {
    val isCorrect = pickedIndex == question.correctIndex
    val isSkipped = pickedIndex < 0
    val markLabel = when {
        isSkipped -> "0"
        isCorrect -> "+${formatMarks(paper.marksPerQuestion)}"
        paper.negativeMarks > 0.0 -> "-${formatMarks(paper.negativeMarks)}"
        else -> "0"
    }
    val statusColor = when {
        isSkipped -> ApexTheme.colors.mutedText
        isCorrect -> ApexTheme.colors.success
        else -> ApexTheme.colors.danger
    }
    val statusBg = when {
        isSkipped -> ApexTheme.colors.tint
        isCorrect -> ApexTheme.colors.successSoft
        else -> ApexTheme.colors.dangerSoft
    }

    Surface(
        color = ApexTheme.colors.cardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ApexTheme.colors.borderStrong),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(color = statusBg, shape = CircleShape) {
                    Text(
                        text = when {
                            isSkipped -> "Q${index + 1} • SKIPPED"
                            isCorrect -> "Q${index + 1} • CORRECT"
                            else -> "Q${index + 1} • WRONG"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = markLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor,
                )
            }

            if (languageMode == TestLanguageMode.HINDI || languageMode == TestLanguageMode.BILINGUAL) {
                Text(
                    text = question.questionHi.ifBlank { question.questionEn },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (languageMode == TestLanguageMode.ENGLISH ||
                (languageMode == TestLanguageMode.BILINGUAL && question.questionEn.isNotBlank() && question.questionEn != question.questionHi)
            ) {
                Text(
                    text = question.questionEn.ifBlank { question.questionHi },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (languageMode == TestLanguageMode.BILINGUAL) ApexTheme.colors.slateText else MaterialTheme.colorScheme.onSurface,
                )
            }

            val optCount = question.optionCount()
            for (optIdx in 0 until optCount) {
                val isAnsOpt = optIdx == question.correctIndex
                val isPickedWrong = optIdx == pickedIndex && !isAnsOpt
                val bg = when {
                    isAnsOpt -> ApexTheme.colors.successSoft
                    isPickedWrong -> ApexTheme.colors.dangerSoft
                    else -> ApexTheme.colors.tint.copy(alpha = 0.6f)
                }
                val optHi = question.optionsHi.getOrNull(optIdx).orEmpty()
                val optEn = question.optionsEn.getOrNull(optIdx).orEmpty()
                val text = when (languageMode) {
                    TestLanguageMode.HINDI -> optHi.ifBlank { optEn }
                    TestLanguageMode.ENGLISH -> optEn.ifBlank { optHi }
                    TestLanguageMode.BILINGUAL -> if (optHi.isNotBlank() && optEn.isNotBlank() && optHi != optEn) "$optHi / $optEn" else optHi.ifBlank { optEn }
                }
                Surface(color = bg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${'A' + optIdx}.",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                isAnsOpt -> ApexTheme.colors.success
                                isPickedWrong -> ApexTheme.colors.danger
                                else -> ApexTheme.colors.slateText
                            },
                        )
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isAnsOpt || isPickedWrong) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (isAnsOpt) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Correct option",
                                tint = ApexTheme.colors.success,
                                modifier = Modifier.size(16.dp),
                            )
                        } else if (isPickedWrong) {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = "Your wrong option",
                                tint = ApexTheme.colors.danger,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            val explText = when (languageMode) {
                TestLanguageMode.HINDI -> question.explanationHi.ifBlank { question.explanationEn }
                TestLanguageMode.ENGLISH -> question.explanationEn.ifBlank { question.explanationHi }
                TestLanguageMode.BILINGUAL -> listOf(question.explanationHi, question.explanationEn)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString("\n")
            }
            if (explText.isNotBlank()) {
                Surface(
                    color = ApexTheme.colors.primarySoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = "Explanation",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = explText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
