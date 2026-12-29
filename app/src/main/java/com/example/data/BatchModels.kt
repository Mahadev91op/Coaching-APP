package com.example.data

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class VideoAttachment(
    val title: String = "",
    val type: String = "PDF",
    val url: String = "",
)

@Keep
@IgnoreExtraProperties
data class BatchOtherDetail(
    val label: String = "",
    val value: String = "",
)

@Keep
@IgnoreExtraProperties
data class BatchDemoVideo(
    val id: String = "",
    val title: String = "",
    val subject: String = "",
    val durationLabel: String = "",
    val youtubeUrl: String = "",
    val youtubeId: String = "",
    val thumbnailUrl: String = "",
    val channelName: String = "DevSam Academy",
    val description: String = "",
    val attachments: List<VideoAttachment> = emptyList(),
) {
    /**
     * Resolves a clean 11-char YouTube video ID from explicit youtubeId or common watch/youtu.be/embed URLs.
     */
    val resolvedYoutubeId: String
        get() {
            if (youtubeId.length == 11 && youtubeId.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
                return youtubeId
            }
            val url = youtubeUrl.trim()
            val vMatch = Regex("[?&]v=([a-zA-Z0-9_-]{11})").find(url)
            if (vMatch != null) return vMatch.groupValues[1]
            val shortMatch = Regex("youtu\\.be/([a-zA-Z0-9_-]{11})").find(url)
            if (shortMatch != null) return shortMatch.groupValues[1]
            val embedMatch = Regex("embed/([a-zA-Z0-9_-]{11})").find(url)
            if (embedMatch != null) return embedMatch.groupValues[1]
            return ""
        }

    val resolvedThumbnailUrl: String
        get() = thumbnailUrl.ifBlank {
            if (resolvedYoutubeId.isNotBlank()) "https://img.youtube.com/vi/$resolvedYoutubeId/hqdefault.jpg"
            else ""
        }
}

@Keep
@IgnoreExtraProperties
data class BatchTeacher(
    val id: String = "",
    val name: String = "",
    val subject: String = "",
    val experienceLabel: String = "",
    val initials: String = "DS",
)

@Keep
@IgnoreExtraProperties
data class BatchTestItem(
    val id: String = "",
    val title: String = "",
    val questionsCount: Int = 50,
    val durationMinutes: Int = 45,
    val isFree: Boolean = false,
    val dateLabel: String = "",
)

@Keep
@IgnoreExtraProperties
data class BatchFaq(
    val question: String = "",
    val answer: String = "",
)

@Keep
@IgnoreExtraProperties
data class BatchItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val classTag: String = "",
    val medium: String = "Hindi",
    val board: String = "",
    val goalTags: List<String> = emptyList(),
    val startDateLabel: String = "",
    val statusLabel: String = "Ongoing",
    val durationLabel: String = "",
    val validityLabel: String = "",
    val supportContact: String = "",
    val subjectsSummary: String = "",
    val bannerUrl: String = "",
    val bannerKey: String = "",
    val accentToken: String = "lavender",
    val termsSummary: String = "",
    val mrpInr: Long = 0L,
    val salePriceInr: Long = 0L,
    val offerBannerText: String = "",
    val highlights: List<String> = emptyList(),
    val demoVideos: List<BatchDemoVideo> = emptyList(),
    val teachers: List<BatchTeacher> = emptyList(),
    val tests: List<BatchTestItem> = emptyList(),
    val otherDetails: List<BatchOtherDetail> = emptyList(),
    val faqs: List<BatchFaq> = emptyList(),
    val isEnabled: Boolean = true,
) {
    val discountPercent: Int
        get() = if (mrpInr > 0L && salePriceInr < mrpInr) {
            (((mrpInr - salePriceInr).toDouble() / mrpInr.toDouble()) * 100.0).toInt().coerceIn(0, 99)
        } else 0

    /**
     * Scores how closely this batch matches the student's selected goal string
     * (e.g., "12th - Arts - Bihar Board", "NEET", "JEE", "SSC GD", "Class 10 - UP Board").
     */
    fun goalMatchScore(goalLabel: String): Int {
        if (goalLabel.isBlank()) return 1
        val normalizedGoal = goalLabel.lowercase()
        val rawTokens = normalizedGoal
            .split("-", "/", ",", " ", "•")
            .map { it.trim() }
            .filter { it.length >= 2 && it !in setOf("class", "board", "exam", "medium", "my", "goal") }
        val normalizedTokens = rawTokens.map { tok ->
            when {
                tok.startsWith("10") -> "10th"
                tok.startsWith("11") -> "11th"
                tok.startsWith("12") -> "12th"
                tok == "bseb" -> "bihar"
                tok == "upmsp" -> "up"
                else -> tok
            }
        }.distinct()
        if (normalizedTokens.isEmpty()) return 1
        val tagSet = goalTags.map { it.lowercase() }
        val haystack = (tagSet.joinToString(" ") + " $classTag $board $title $subtitle").lowercase()
        val specificExam = normalizedTokens.firstOrNull { it in setOf("neet", "jee", "ssc", "bpsc", "arts", "commerce", "science") }
        if (specificExam != null && !haystack.contains(specificExam)) {
            return 0
        }
        val classToken = normalizedTokens.firstOrNull { it in setOf("10th", "11th", "12th") }
        val normalizedClass = classTag.lowercase().replace("class ", "").let { if (it.isNotBlank() && it.all(Char::isDigit)) "${it}th" else it }
        if (classToken != null && normalizedClass.contains("th") && !haystack.contains(classToken) && normalizedClass != classToken) {
            return 0
        }
        var score = 0
        for (tok in normalizedTokens) {
            if (tagSet.any { it.contains(tok) }) score += 2
            else if (haystack.contains(tok)) score += 1
        }
        return score
    }

    fun matchesGoal(goalLabel: String): Boolean = goalMatchScore(goalLabel) > 0
}

@Keep
@IgnoreExtraProperties
data class BatchChapterItem(
    val id: String = "",
    val title: String = "",
    val lectureCount: Int = 0,
    val pdfCount: Int = 0,
    val videoUrl: String = "",
    val pdfUrl: String = "",
)

@Keep
@IgnoreExtraProperties
data class BatchSubjectFolder(
    @DocumentId val id: String = "",
    val batchId: String = "",
    val subjectName: String = "",
    val iconKey: String = "notices",
    val chapterCount: Int = 0,
    val chapters: List<BatchChapterItem> = emptyList(),
)

@Keep
@IgnoreExtraProperties
data class AnnouncementItem(
    @DocumentId val id: String = "",
    val batchId: String = "all",
    val authorName: String = "DevSam Academy",
    val title: String = "",
    val message: String = "",
    val category: String = "Updates",
    val priority: String = "NORMAL",
    val isPinned: Boolean = false,
    val liveLink: String = "",
    val ctaLabel: String = "",
    val bannerUrl: String = "",
    val postedLabel: String = "",
    val targetAudience: String = "All Students",
    val createdAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L,
    val isActive: Boolean = true,
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        !isActive || (expiresAtMillis > 0L && nowMillis >= expiresAtMillis)

    val resolvedCategory: String
        get() {
            val raw = category.trim().lowercase()
            return when {
                raw.contains("live") || (liveLink.isNotBlank() && raw.isBlank()) -> "Live"
                raw.contains("important") || raw.contains("urgent") || priority.equals("HIGH", ignoreCase = true) || isPinned -> "Important"
                raw.contains("batch") -> "Batch Updates"
                else -> "Updates"
            }
        }

    val priorityRank: Int
        get() = when {
            isPinned -> 3
            priority.equals("HIGH", ignoreCase = true) || priority.equals("URGENT", ignoreCase = true) -> 2
            resolvedCategory == "Live" -> 1
            else -> 0
        }

    val resolvedPostedLabel: String
        get() = postedLabel.ifBlank {
            if (createdAtMillis > 0L) IstStreakCalculator.formatReadableIstDateTime(createdAtMillis)
            else "Academy Notice"
        }

    val resolvedCtaLabel: String
        get() = ctaLabel.ifBlank {
            if (resolvedCategory == "Live") "Join Live Class" else "Open Link"
        }
}

@Keep
@IgnoreExtraProperties
data class CouponItem(
    @DocumentId val code: String = "",
    val discountPercent: Int = 0,
    val flatDiscountInr: Long = 0L,
    val minOrderInr: Long = 0L,
    val isActive: Boolean = true,
    val description: String = "",
) {
    fun discountFor(amountInr: Long): Long {
        if (!isActive || amountInr < minOrderInr || amountInr <= 0L) return 0L
        val pctDiscount = if (discountPercent > 0) (amountInr * discountPercent) / 100L else 0L
        return maxOf(pctDiscount, flatDiscountInr).coerceAtMost(amountInr)
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentConfig(
    val upiId: String = "devsamacademy@upi",
    val merchantName: String = "DevSam Academy",
    val whatsappNumber: String = "+919876543210",
    val supportPhone: String = "+91 98765 43210",
    val timerSeconds: Int = 600,
    val enabledMethods: List<String> = listOf("phonepe", "gpay", "paytm", "upi_other", "upi_qr"),
    val razorpayKeyId: String = "",
    val backendBaseUrl: String = "",
    val razorpayEnabled: Boolean = true,
)

data class OrderDraft(
    val batch: BatchItem,
    val itemType: String = "COURSE",
    val appliedCouponCode: String? = null,
    val couponLabel: String? = null,
    val couponDiscountInr: Long = 0L,
    val orderCode: String,
) {
    val itemDiscountInr: Long get() = (batch.mrpInr - batch.salePriceInr).coerceAtLeast(0L)
    val finalAmountInr: Long get() = (batch.salePriceInr - couponDiscountInr).coerceAtLeast(0L)
}

/**
 * Adapts a StandaloneNote into the shared Batches OrderDraft pipeline (itemType = "NOTE")
 * so paid notes reuse the exact Order Summary → Coupon → Pay With UPI → Dynamic QR flow.
 */
fun StandaloneNote.toOrderDraft(orderCode: String): OrderDraft = OrderDraft(
    batch = BatchItem(
        id = id,
        title = title,
        subtitle = listOf(subject, groupType, board).filter { it.isNotBlank() }.joinToString(" • "),
        classTag = if (isImagePack) "Image Notes" else "PDF Notes",
        medium = medium,
        board = board.ifBlank { category },
        bannerUrl = coverUrl,
        bannerKey = coverKey,
        mrpInr = mrpInr,
        salePriceInr = priceInr,
    ),
    itemType = "NOTE",
    orderCode = orderCode,
)

data class SubmittedOrderReceipt(
    val orderId: String,
    val orderCode: String,
    val batchTitle: String,
    val finalAmountInr: Long,
    val utrNumber: String,
    val status: String = "PENDING_VERIFICATION",
)
