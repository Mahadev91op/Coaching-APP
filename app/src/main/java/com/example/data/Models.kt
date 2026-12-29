package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppTab(val label: String) {
    HOME("Home"),
    COURSES("Batches"),
    NOTES("Notes"),
    CLASSES("Classroom"),
    PROFILE("Profile"),
}

enum class LegalTopic(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms & Conditions"),
    REFUND("Refund Policy"),
    CONTACT("Contact Us"),
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val id: String = "",
    val prompt: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val explanation: String = "",
)

@Keep
@IgnoreExtraProperties
data class CourseLesson(
    val id: String = "",
    val title: String = "",
    val durationLabel: String = "",
    val youtubeVideoId: String = "",
    val summary: String = "",
    val dppItems: List<String> = emptyList(),
    val quiz: List<QuizQuestion> = emptyList(),
)

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = "JEE/NEET",
    val medium: String = "English",
    val instructorName: String = "",
    val instructorRole: String = "",
    val rating: Double = 4.8,
    val reviewCount: Long = 0L,
    val mrpInr: Long = 0L,
    val priceInr: Long = 0L,
    val durationLabel: String = "",
    val highlights: List<String> = emptyList(),
    val thumbnailKey: String = "science",
    val thumbnailUrl: String = "",
    val sampleVideoId: String = "",
    val featured: Boolean = false,
    val lessonCount: Long = 0L,
    val lessons: List<CourseLesson> = emptyList(),
)

@Keep
@IgnoreExtraProperties
data class NoteSamplePage(
    val pageNumber: Long = 1L,
    val heading: String = "",
    val body: String = "",
    val keyPoints: List<String> = emptyList(),
    val formulaBox: String = "",
)

@Keep
@IgnoreExtraProperties
data class StandaloneNote(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "Physics",
    val category: String = "Class 12",
    val medium: String = "English",
    val groupType: String = "Chapter-wise",   // "Chapter-wise", "Syllabus-wise", "Others"
    val fileType: String = "pdf",              // "pdf" or "image"
    val chapterTitle: String = "",
    val board: String = "",
    val authorName: String = "",
    val pageCount: Long = 40L,
    val rating: Double = 4.7,
    val mrpInr: Long = 299L,
    val priceInr: Long = 149L,
    val coverKey: String = "notes",
    val coverUrl: String = "",
    val pdfUrl: String = "",
    val imageUrls: List<String> = emptyList(),
    val allowDownload: Boolean = true,
    val isEnabled: Boolean = true,
    val samplePages: List<NoteSamplePage> = emptyList(),
) {
    val isFree: Boolean get() = priceInr <= 0L
    val isImagePack: Boolean get() = fileType.equals("image", ignoreCase = true)
    val discountPercent: Int
        get() = if (mrpInr > 0L && priceInr in 1 until mrpInr) {
            (((mrpInr - priceInr).toDouble() / mrpInr.toDouble()) * 100.0).toInt().coerceIn(0, 99)
        } else 0
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val phoneE164: String? = null,
    val preferredLanguage: String = "en",
    val selectedCategory: String = "All",
    val selectedGoalPath: List<String> = emptyList(),
    val selectedGoalLabel: String? = null,
    val notificationConsent: Boolean = false,
    val streakDays: Long = 1L,
    val lastActiveDateIst: String? = null,
    val referralCode: String = "",
    val referredByCode: String? = null,
    val referralDiscountAvailable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Enrollment(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val itemType: String = "COURSE",
    val title: String = "",
    val completedLessonIds: List<String> = emptyList(),
    val completedDppIds: List<String> = emptyList(),
    val lastLessonId: String? = null,
    val progressPercent: Long = 0L,
    val quizScore: Long? = null,
    @ServerTimestamp val enrolledAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NoteBookmark(
    @DocumentId val id: String = "",
    val noteId: String = "",
    val title: String = "",
    val subject: String = "",
    val itemType: String = "NOTE",
    val subtitle: String = "",
    val bannerUrl: String = "",
    val bannerKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val isBatch: Boolean get() = itemType.equals("BATCH", ignoreCase = true)
    val itemId: String get() = noteId.ifBlank { id }
}

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val itemId: String = "",
    val itemType: String = "COURSE",
    val itemTitle: String = "",
    val mrpInr: Long = 0L,
    val salePriceInr: Long = 0L,
    val discountInr: Long = 0L,
    val finalAmountInr: Long = 0L,
    val couponCode: String? = null,
    val orderCode: String = "",
    val razorpayOrderId: String? = null,
    val razorpayPaymentId: String? = null,
    val paymentStatus: String = "",
    val paymentMethod: String = "UPI_MANUAL",
    val utrNumber: String = "",
    val status: String = "PENDING_VERIFICATION",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReferralConfig(
    @DocumentId val id: String = "main",
    @get:com.google.firebase.firestore.PropertyName("isEnabled")
    @field:com.google.firebase.firestore.PropertyName("isEnabled")
    val isEnabled: Boolean = true,
    val discountPercent: Int = 0,
    val maxDiscountInr: Long = 0L,
    val minOrderInr: Long = 0L,
    val promoCode: String = "",
    val headline: String = "",
    val description: String = "",
    val rewardNote: String = "",
) {
    /**
     * Computes live referral discount strictly from DB config (never hardcoded).
     * Returns 0 when disabled or below minimum order amount.
     */
    fun computeDiscount(orderAmountInr: Long): Long {
        if (!isEnabled || discountPercent <= 0 || orderAmountInr <= 0L) return 0L
        if (orderAmountInr < minOrderInr) return 0L
        val raw = (orderAmountInr * discountPercent.coerceIn(1, 90)) / 100L
        val capped = if (maxDiscountInr > 0L) raw.coerceAtMost(maxDiscountInr) else raw
        return capped.coerceAtMost(orderAmountInr)
    }

    val resolvedHeadline: String
        get() = headline.ifBlank {
            if (!isEnabled) "Referral Program Paused"
            else if (discountPercent > 0) "Refer a Friend · $discountPercent% Off"
            else "Refer a Friend"
        }

    val resolvedDescription: String
        get() = description.ifBlank {
            if (!isEnabled) "Referral discounts are temporarily paused by the admin. Check back soon!"
            else buildString {
                if (discountPercent > 0) {
                    append("Share your personal code. Friends get $discountPercent% off")
                    if (maxDiscountInr > 0L) append(" (up to ₹$maxDiscountInr)")
                } else {
                    append("Share your personal code with classmates")
                }
                if (minOrderInr > 0L) append(" on orders ₹$minOrderInr+")
                append(".")
            }
        }
}

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val code: String = "",
    val ownerUserId: String = "",
    val ownerName: String = "",
    val discountPercent: Long = 50L,
    val usageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class CheckoutItem(
    val itemId: String,
    val itemType: String, // "COURSE" or "NOTE"
    val title: String,
    val subtitle: String,
    val medium: String,
    val mrpInr: Long,
    val salePriceInr: Long,
)
