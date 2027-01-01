package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TestLanguageMode(val label: String) {
    BILINGUAL("HI + EN"),
    HINDI("हिंदी"),
    ENGLISH("English"),
}

@Keep
@IgnoreExtraProperties
data class TestPaper(
    @DocumentId val id: String = "",
    val batchId: String = "",
    val title: String = "",
    val subjectName: String = "",
    val durationMinutes: Int = 15,
    val totalQuestions: Int = 10,
    val marksPerQuestion: Double = 1.0,
    val negativeMarks: Double = 0.0,
    val isFree: Boolean = false,
    val dateLabel: String = "Live Now",
    val orderIndex: Int = 0,
) {
    val maxMarks: Double get() = totalQuestions * marksPerQuestion
    val markingLabel: String
        get() = if (negativeMarks > 0.0) {
            "+${formatMarks(marksPerQuestion)} / -${formatMarks(negativeMarks)}"
        } else {
            "+${formatMarks(marksPerQuestion)} / No negative"
        }
}

@Keep
@IgnoreExtraProperties
data class McqQuestion(
    @DocumentId val id: String = "",
    val orderIndex: Int = 0,
    val questionEn: String = "",
    val questionHi: String = "",
    val optionsEn: List<String> = emptyList(),
    val optionsHi: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanationEn: String = "",
    val explanationHi: String = "",
    val subjectTag: String = "",
) {
    fun optionCount(): Int = maxOf(optionsEn.size, optionsHi.size)
}

@Keep
@IgnoreExtraProperties
data class TestAttemptRecord(
    @DocumentId val id: String = "",
    val testId: String = "",
    val batchId: String = "",
    val testTitle: String = "",
    val totalQuestions: Int = 0,
    val answeredCount: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val skippedCount: Int = 0,
    val scoreMarks: Double = 0.0,
    val maxMarks: Double = 0.0,
    val percentScore: Long = 0L,
    val timeTakenSeconds: Long = 0L,
    val selectedAnswers: List<Int> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class NewChapterAlertItem(
    val batch: BatchItem,
    val subject: SubjectNode,
    val chapter: ChapterNode,
)

fun formatMarks(value: Double): String {
    val rounded = value.toLong()
    return if (kotlin.math.abs(value - rounded.toDouble()) < 0.001) {
        rounded.toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}

fun formatExamTimer(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
}
