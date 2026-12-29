package com.example.data

import android.content.Context
import com.example.R
import com.example.config.WhiteLabelConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class CoachingRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun generateReferralCode(user: FirebaseUser): String {
        val namePart = (user.displayName ?: user.email ?: "USER")
            .uppercase(Locale.US)
            .filter { it in 'A'..'Z' }
            .take(4)
            .ifEmpty { "DVSM" }
        val uidPart = user.uid
            .uppercase(Locale.US)
            .filter { it.isLetterOrDigit() }
            .take(4)
            .padEnd(4, '7')
        return "$namePart$uidPart".take(12)
    }

    // --- Public Catalog (Zero PII, Read-Only for students) ---

    fun observeCourses(): Flow<List<Course>> = flow {
        val uid = requireUserId()
        val path = "courses"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    val remote = snapshot.toObjects(
                        Course::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.title.isNotBlank() }
                    if (remote.isEmpty()) SeedCatalog.courses
                    else {
                        val remoteIds = remote.map { it.id }.toSet()
                        remote + SeedCatalog.courses.filterNot { it.id in remoteIds }
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    emit(SeedCatalog.courses)
                }
        )
    }

    fun observeStandaloneNotes(): Flow<List<StandaloneNote>> = flow {
        val uid = requireUserId()
        val path = "standaloneNotes"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    val remote = snapshot.toObjects(
                        StandaloneNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.title.isNotBlank() }
                    if (remote.isEmpty()) SeedCatalog.standaloneNotes
                    else {
                        val remoteIds = remote.map { it.id }.toSet()
                        remote + SeedCatalog.standaloneNotes.filterNot { it.id in remoteIds }
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    emit(SeedCatalog.standaloneNotes)
                }
        )
    }

    // --- User Profile ---

    suspend fun ensureUserProfile(
        preferredName: String? = null,
        preferredEmail: String? = null,
        preferredPhotoUrl: String? = null,
        phoneE164: String? = null,
        preferredLanguage: String? = null,
    ): Result<UserProfile?> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val code = generateReferralCode(user)
            val safeEmail = (preferredEmail?.takeIf { it.length >= 3 }
                ?: user.email?.takeIf { it.length >= 3 }
                ?: "student@devsamacademy.in").take(120)
            val safeName = (preferredName?.takeIf { it.isNotBlank() }
                ?: user.displayName?.takeIf { it.isNotBlank() }
                ?: safeEmail.substringBefore("@")
                    .replace(Regex("[._\\-]+"), " ")
                    .replace(Regex("\\d+$"), "")
                    .trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.titlecase() } }
                    .ifBlank { "Student" }).take(80)
            val cleanPhoto = (preferredPhotoUrl ?: user.photoUrl?.toString())?.take(500)
            val cleanPhone = phoneE164?.trim()?.take(20)?.takeIf { it.isNotBlank() }

            if (!snap.exists()) {
                val todayIst = IstStreakCalculator.todayIstDateString()
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to cleanPhoto,
                    "phoneE164" to cleanPhone,
                    "preferredLanguage" to if (preferredLanguage == "hi") "hi" else "en",
                    "selectedCategory" to "All",
                    "streakDays" to 1L,
                    "lastActiveDateIst" to todayIst,
                    "referralCode" to code,
                    "referralDiscountAvailable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
                ensureReferralDocument(code, uid, safeName)
                val createdSnap = docRef.get().await()
                Result.success(
                    createdSnap.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                )
            } else {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val updates = mutableMapOf<String, Any?>()
                if ((existing?.displayName.isNullOrBlank() || existing?.displayName == "Student") && safeName.isNotBlank()) {
                    updates["displayName"] = safeName
                }
                if (existing?.photoUrl.isNullOrBlank() && !cleanPhoto.isNullOrBlank()) {
                    updates["photoUrl"] = cleanPhoto
                }
                if (existing?.phoneE164.isNullOrBlank() && !cleanPhone.isNullOrBlank()) {
                    updates["phoneE164"] = cleanPhone
                }
                val streakResult = IstStreakCalculator.resolveDailyStreak(
                    currentStreak = existing?.streakDays ?: 0L,
                    lastActiveDateIst = existing?.lastActiveDateIst,
                )
                if (streakResult.didChange) {
                    updates["streakDays"] = streakResult.streakDays
                    updates["lastActiveDateIst"] = streakResult.lastActiveDateIst
                }
                if (updates.isNotEmpty()) {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    docRef.update(updates.filterValues { it != null }).await()
                }
                val mergedProfile = existing?.copy(
                    displayName = (updates["displayName"] as? String) ?: existing.displayName,
                    photoUrl = (updates["photoUrl"] as? String) ?: existing.photoUrl,
                    phoneE164 = (updates["phoneE164"] as? String) ?: existing.phoneE164,
                    streakDays = streakResult.streakDays,
                    lastActiveDateIst = streakResult.lastActiveDateIst,
                )
                Result.success(mergedProfile)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun loadReferralConfig(): ReferralConfig = try {
        val snap = db.collection("referral_config").document("main").get().await()
        if (snap.exists()) {
            val d = snap.data.orEmpty()
            ReferralConfig(
                id = "main",
                isEnabled = (d["isEnabled"] as? Boolean) ?: true,
                discountPercent = ((d["discountPercent"] as? Number)?.toInt() ?: 0).coerceIn(0, 90),
                maxDiscountInr = ((d["maxDiscountInr"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                minOrderInr = ((d["minOrderInr"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
                promoCode = (d["promoCode"] as? String).orEmpty().trim().uppercase(Locale.US),
                headline = (d["headline"] as? String).orEmpty().trim(),
                description = (d["description"] as? String).orEmpty().trim(),
                rewardNote = (d["rewardNote"] as? String).orEmpty().trim(),
            )
        } else {
            ReferralConfig(
                id = "main",
                isEnabled = false,
                discountPercent = 0,
                headline = "Referral Program",
                description = "Admin can enable and set live discount % in Firestore (referral_config/main).",
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        ReferralConfig(
            id = "main",
            isEnabled = false,
            discountPercent = 0,
            headline = "Referral Program",
            description = "Unable to load live referral settings right now.",
        )
    }

    suspend fun ensureOwnReferralCode(profile: UserProfile?): Result<String> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val code = profile?.referralCode?.trim()?.uppercase(Locale.US)
            ?.takeIf { it.length in 4..24 }
            ?: generateReferralCode(user)
        val name = profile?.displayName?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: "Student"
        ensureReferralDocument(code, user.uid, name)
        return Result.success(code)
    }

    private suspend fun ensureReferralDocument(code: String, uid: String, ownerName: String) {
        val refPath = "referrals/$code"
        try {
            val refDoc = db.collection("referrals").document(code)
            if (!refDoc.get().await().exists()) {
                val cfg = loadReferralConfig()
                val safePct = cfg.discountPercent.takeIf { it in 1..90 } ?: 10
                refDoc.set(
                    mapOf(
                        "code" to code,
                        "ownerUserId" to uid,
                        "ownerName" to ownerName.take(80),
                        "discountPercent" to safePct.toLong(),
                        "usageCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, refPath)
        }
    }

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateSelectedCategory(category: String): Result<Unit> {
        val valid = if (category in WhiteLabelConfig.CATEGORIES) category else "All"
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "selectedCategory" to valid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        phoneDigits: String,
        preferredLanguage: String,
    ): Result<Unit> {
        val cleanName = displayName.trim().take(80)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your full name."))
        }
        val cleanDigits = phoneDigits.filter { it.isDigit() }
        if (cleanDigits.isNotEmpty() && cleanDigits.length != 10) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit mobile number or leave it blank."))
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val payload = mutableMapOf<String, Any?>(
                "displayName" to cleanName,
                "preferredLanguage" to if (preferredLanguage == "hi") "hi" else "en",
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanDigits.length == 10) {
                payload["phoneE164"] = "+91$cleanDigits"
            }
            db.collection("users").document(uid).update(payload.filterValues { it != null }).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOnboardingGoal(
        studentName: String,
        phoneE164: String,
        preferredLanguage: String,
        goal: GoalSelectionResult,
        notificationConsent: Boolean,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val validCat = if (goal.categoryGroup in WhiteLabelConfig.CATEGORIES) goal.categoryGroup else "All"
        val path = "users/$uid"
        return try {
            val payload = mutableMapOf<String, Any?>(
                "displayName" to studentName.trim().take(80).ifBlank { "Student" },
                "phoneE164" to phoneE164.trim().take(20).takeIf { it.isNotBlank() },
                "preferredLanguage" to if (preferredLanguage == "hi") "hi" else "en",
                "selectedCategory" to validCat,
                "selectedGoalPath" to goal.pathIds.take(8),
                "selectedGoalLabel" to goal.formattedLabel.take(120),
                "notificationConsent" to notificationConsent,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Enrollments & Progress ---

    fun observeEnrollments(): Flow<List<Enrollment>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/enrollments"
        emitAll(
            db.collection("users").document(uid).collection("enrollments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Enrollment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertLessonProgress(
        course: Course,
        lessonId: String,
        completedLessonIds: List<String>,
        completedDppIds: List<String>,
        quizScore: Int? = null,
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/enrollments/${course.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("enrollments").document(course.id)
            path = docRef.path
            val totalLessons = course.lessons.size.coerceAtLeast(1)
            val progress = ((completedLessonIds.distinct().size.toFloat() / totalLessons) * 100f)
                .toInt()
                .coerceIn(0, 100)
            val exists = docRef.get().await().exists()
            if (!exists) {
                val payload = mutableMapOf<String, Any?>(
                    "itemId" to course.id,
                    "itemType" to "COURSE",
                    "title" to course.title.take(160),
                    "completedLessonIds" to completedLessonIds.distinct().take(200),
                    "completedDppIds" to completedDppIds.distinct().take(200),
                    "lastLessonId" to lessonId.take(128),
                    "progressPercent" to progress.toLong(),
                    "quizScore" to quizScore?.coerceIn(0, 100)?.toLong(),
                    "enrolledAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any?>(
                    "completedLessonIds" to completedLessonIds.distinct().take(200),
                    "completedDppIds" to completedDppIds.distinct().take(200),
                    "lastLessonId" to lessonId.take(128),
                    "progressPercent" to progress.toLong(),
                    "quizScore" to quizScore?.coerceIn(0, 100)?.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Bookmarks ---

    fun observeBookmarks(): Flow<List<NoteBookmark>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NoteBookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordDailyIstCheckIn(): Result<IstStreakResolution?> {
        val uid = auth.currentUser?.uid ?: return Result.success(null)
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) return Result.success(null)
            val currentStreak = (snap.getLong("streakDays") ?: 0L)
            val lastDate = snap.getString("lastActiveDateIst")
            val resolved = IstStreakCalculator.resolveDailyStreak(
                currentStreak = currentStreak,
                lastActiveDateIst = lastDate,
            )
            if (resolved.didChange) {
                docRef.update(
                    mapOf(
                        "streakDays" to resolved.streakDays,
                        "lastActiveDateIst" to resolved.lastActiveDateIst,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(resolved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(note: StandaloneNote, currentlyBookmarked: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/bookmarks/${note.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("bookmarks").document(note.id)
            path = docRef.path
            if (currentlyBookmarked) {
                docRef.delete().await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "noteId" to note.id,
                    "title" to note.title.ifBlank { "Untitled Note" }.take(160),
                    "subject" to note.subject.ifBlank { "Notes" }.take(80),
                    "itemType" to "NOTE",
                    "subtitle" to listOf(note.medium, note.groupType).filter { it.isNotBlank() }.joinToString(" • ").take(160),
                    "bannerUrl" to note.coverUrl.take(500).takeIf { it.isNotBlank() },
                    "bannerKey" to note.coverKey.take(80).takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBatchBookmark(batch: BatchItem, currentlyBookmarked: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/bookmarks/${batch.id}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("bookmarks").document(batch.id)
            path = docRef.path
            if (currentlyBookmarked) {
                docRef.delete().await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "noteId" to batch.id,
                    "title" to batch.title.ifBlank { "Batch" }.take(160),
                    "subject" to batch.classTag.ifBlank { batch.board.ifBlank { "Batch" } }.take(80),
                    "itemType" to "BATCH",
                    "subtitle" to listOf(batch.medium, batch.board).filter { it.isNotBlank() }.joinToString(" • ").take(160),
                    "bannerUrl" to batch.bannerUrl.take(500).takeIf { it.isNotBlank() },
                    "bannerKey" to batch.bannerKey.take(80).takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeBookmarkById(itemId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauth"}/bookmarks/$itemId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("bookmarks").document(itemId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Orders (Manual UPI + UTR Verification) ---

    fun observeOrders(): Flow<List<OrderRecord>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OrderRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Referral Verification ---

    suspend fun lookupReferralCode(rawCode: String): Result<Int> {
        val code = rawCode.trim().uppercase(Locale.US)
        if (code.length < 4 || code.length > 24 || !code.matches(Regex("^[A-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid coupon or referral code."))
        }
        val cfg = loadReferralConfig()
        if (!cfg.isEnabled || cfg.discountPercent <= 0) {
            return Result.failure(IllegalArgumentException("Referral discounts are currently paused by the admin."))
        }
        if (cfg.promoCode.isNotBlank() && code == cfg.promoCode) {
            return Result.success(cfg.discountPercent)
        }
        val path = "referrals/$code"
        return try {
            val snap = db.collection("referrals").document(code).get().await()
            if (!snap.exists()) {
                Result.failure(IllegalArgumentException("Code '$code' not found or expired."))
            } else {
                val ownerId = snap.getString("ownerUserId")
                if (ownerId == auth.currentUser?.uid) {
                    Result.failure(IllegalArgumentException("You can't apply your own referral code. Share it with a friend!"))
                } else {
                    Result.success(cfg.discountPercent)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }
}
