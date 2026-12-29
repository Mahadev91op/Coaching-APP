package com.example.data

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class LectureAttachment(
    val title: String = "",
    val type: String = "PDF",
    val url: String = "",
    val sizeLabel: String = "",
)

@Keep
@IgnoreExtraProperties
data class SubjectNode(
    @DocumentId val id: String = "",
    val batchId: String = "",
    val title: String = "",
    val iconKey: String = "notices",
    val orderIndex: Int = 0,
    val chapterCount: Int = 0,
    val lectureCount: Int = 0,
    val pdfCount: Int = 0,
    val latestUpdatedAtMillis: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class ChapterNode(
    @DocumentId val id: String = "",
    val subjectId: String = "",
    val batchId: String = "",
    val title: String = "",
    val orderIndex: Int = 0,
    val lectureCount: Int = 0,
    val pdfCount: Int = 0,
    val isNew: Boolean = false,
    val releasedAtMillis: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class LectureNode(
    @DocumentId val id: String = "",
    val chapterId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapterTitle: String = "",
    val batchId: String = "",
    val title: String = "",
    val description: String = "",
    val teacherName: String = "DevSam Faculty",
    val orderIndex: Int = 0,
    val durationSeconds: Int = 0,
    val youtubeId: String = "",
    val youtubeUrl: String = "",
    val thumbnailUrl: String = "",
    val isLive: Boolean = false,
    val isFreePreview: Boolean = false,
    val releasedAtMillis: Long = 0L,
    val attachments: List<LectureAttachment> = emptyList(),
) {
    val resolvedYoutubeId: String
        get() = extractYoutubeVideoId(youtubeId, youtubeUrl)

    val resolvedThumbnailUrl: String
        get() = thumbnailUrl.ifBlank {
            if (resolvedYoutubeId.isNotBlank()) "https://img.youtube.com/vi/$resolvedYoutubeId/hqdefault.jpg"
            else ""
        }

    val formattedDuration: String
        get() = formatLectureDuration(durationSeconds)
}

@Keep
@IgnoreExtraProperties
data class LiveSessionNode(
    @DocumentId val id: String = "",
    val batchId: String = "",
    val title: String = "",
    val subjectName: String = "",
    val teacherName: String = "DevSam Faculty",
    val youtubeId: String = "",
    val youtubeUrl: String = "",
    val thumbnailUrl: String = "",
    val status: String = "UPCOMING", // UPCOMING | LIVE | ENDED
    val scheduledStartMillis: Long = 0L,
    val isChatEnabled: Boolean = true,
) {
    val resolvedYoutubeId: String
        get() = extractYoutubeVideoId(youtubeId, youtubeUrl)

    val resolvedThumbnailUrl: String
        get() = thumbnailUrl.ifBlank {
            if (resolvedYoutubeId.isNotBlank()) "https://img.youtube.com/vi/$resolvedYoutubeId/hqdefault.jpg"
            else ""
        }

    val isLiveNow: Boolean get() = status.equals("LIVE", ignoreCase = true)
    val isUpcoming: Boolean get() = status.equals("UPCOMING", ignoreCase = true)

    fun asLectureNode(): LectureNode = LectureNode(
        id = "live_$id",
        chapterId = "live",
        subjectId = "live",
        subjectName = subjectName.ifBlank { "Live Class" },
        chapterTitle = if (isLiveNow) "Live Now" else "Scheduled Live",
        batchId = batchId,
        title = title,
        description = "Unlisted YouTube live session with $teacherName. Live chat auto-clears after the session ends (Redis backend blueprint ready).",
        teacherName = teacherName,
        durationSeconds = 0,
        youtubeId = youtubeId,
        youtubeUrl = youtubeUrl,
        thumbnailUrl = thumbnailUrl,
        isLive = true,
        isFreePreview = false,
        releasedAtMillis = scheduledStartMillis,
    )
}

data class PlaybackResumeEntry(
    val lectureId: String,
    val batchId: String,
    val subjectId: String,
    val chapterId: String,
    val lectureTitle: String,
    val subjectName: String,
    val chapterTitle: String,
    val positionSeconds: Int,
    val durationSeconds: Int,
    val isCompleted: Boolean = false,
    val updatedAtMillis: Long = 0L,
) {
    val progressFraction: Float
        get() = if (durationSeconds > 0) {
            (positionSeconds.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class ClassroomPage<T>(
    val items: List<T>,
    val lastCursor: DocumentSnapshot? = null,
    val hasMore: Boolean = false,
)

/**
 * Extracts a clean 11-character YouTube ID from an explicit ID or common YouTube/live/unlisted URLs.
 */
fun extractYoutubeVideoId(explicitId: String, rawUrl: String): String {
    val cleanId = explicitId.trim()
    if (cleanId.length == 11 && cleanId.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
        return cleanId
    }
    val url = rawUrl.trim()
    if (url.isBlank()) return ""
    val patterns = listOf(
        Regex("[?&]v=([a-zA-Z0-9_-]{11})"),
        Regex("youtu\\.be/([a-zA-Z0-9_-]{11})"),
        Regex("embed/([a-zA-Z0-9_-]{11})"),
        Regex("live/([a-zA-Z0-9_-]{11})"),
        Regex("shorts/([a-zA-Z0-9_-]{11})"),
    )
    for (p in patterns) {
        val m = p.find(url)
        if (m != null) return m.groupValues[1]
    }
    return ""
}

fun formatLectureDuration(seconds: Int): String {
    if (seconds <= 0) return "Live"
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return when {
        hrs > 0 -> String.format(java.util.Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        else -> String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
    }
}
