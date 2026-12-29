package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class BatchBundle(
    val batches: List<BatchItem>,
    val chapters: List<BatchSubjectFolder>,
    val announcements: List<AnnouncementItem>,
    val coupons: List<CouponItem>,
    val paymentConfig: PaymentConfig,
)

class BatchRepository(private val context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    private val auth = Firebase.auth

    @Volatile
    private var cachedSeed: BatchBundle? = null

    private suspend fun loadSeedBundle(): BatchBundle = withContext(Dispatchers.IO) {
        cachedSeed?.let { return@withContext it }
        val jsonText = context.applicationContext.resources
            .openRawResource(R.raw.batches_seed)
            .bufferedReader()
            .use { it.readText() }
        val root = JSONObject(jsonText)

        val payObj = root.optJSONObject("paymentConfig")
        val enabledArr = payObj?.optJSONArray("enabledMethods")
        val paymentConfig = PaymentConfig(
            upiId = payObj?.optString("upiId").orEmpty().ifBlank { "devsamacademy@upi" },
            merchantName = payObj?.optString("merchantName").orEmpty().ifBlank { "DevSam Academy" },
            whatsappNumber = payObj?.optString("whatsappNumber").orEmpty().ifBlank { "+919876543210" },
            supportPhone = payObj?.optString("supportPhone").orEmpty().ifBlank { "+91 98765 43210" },
            timerSeconds = payObj?.optInt("timerSeconds", 600)?.coerceIn(60, 1800) ?: 600,
            enabledMethods = enabledArr.toStringList().ifEmpty {
                listOf("phonepe", "gpay", "paytm", "upi_other", "upi_qr")
            },
        )

        val coupons = buildList {
            val arr = root.optJSONArray("coupons") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    CouponItem(
                        code = o.optString("code").uppercase(Locale.US),
                        discountPercent = o.optInt("discountPercent", 0),
                        flatDiscountInr = o.optLong("flatDiscountInr", 0L),
                        minOrderInr = o.optLong("minOrderInr", 0L),
                        isActive = o.optBoolean("isActive", true),
                        description = o.optString("description"),
                    )
                )
            }
        }

        val batches = buildList {
            val arr = root.optJSONArray("batches") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val demoArr = o.optJSONArray("demoVideos") ?: JSONArray()
                val demos = buildList {
                    for (j in 0 until demoArr.length()) {
                        val d = demoArr.optJSONObject(j) ?: continue
                        val attArr = d.optJSONArray("attachments") ?: JSONArray()
                        val attachments = buildList {
                            for (k in 0 until attArr.length()) {
                                val a = attArr.optJSONObject(k) ?: continue
                                add(
                                    VideoAttachment(
                                        title = a.optString("title"),
                                        type = a.optString("type").ifBlank { "PDF" },
                                        url = a.optString("url"),
                                    )
                                )
                            }
                        }
                        add(
                            BatchDemoVideo(
                                id = d.optString("id"),
                                title = d.optString("title"),
                                subject = d.optString("subject"),
                                durationLabel = d.optString("durationLabel"),
                                youtubeUrl = d.optString("youtubeUrl"),
                                youtubeId = d.optString("youtubeId"),
                                thumbnailUrl = d.optString("thumbnailUrl"),
                                channelName = d.optString("channelName").ifBlank { "DevSam Academy" },
                                description = d.optString("description"),
                                attachments = attachments,
                            )
                        )
                    }
                }
                val teacherArr = o.optJSONArray("teachers") ?: JSONArray()
                val teachers = buildList {
                    for (j in 0 until teacherArr.length()) {
                        val t = teacherArr.optJSONObject(j) ?: continue
                        add(
                            BatchTeacher(
                                id = t.optString("id"),
                                name = t.optString("name"),
                                subject = t.optString("subject"),
                                experienceLabel = t.optString("experienceLabel"),
                                initials = t.optString("initials").ifBlank { "DS" },
                            )
                        )
                    }
                }
                val testArr = o.optJSONArray("tests") ?: JSONArray()
                val tests = buildList {
                    for (j in 0 until testArr.length()) {
                        val t = testArr.optJSONObject(j) ?: continue
                        add(
                            BatchTestItem(
                                id = t.optString("id"),
                                title = t.optString("title"),
                                questionsCount = t.optInt("questionsCount", 50),
                                durationMinutes = t.optInt("durationMinutes", 45),
                                isFree = t.optBoolean("isFree", false),
                                dateLabel = t.optString("dateLabel"),
                            )
                        )
                    }
                }
                val otherArr = o.optJSONArray("otherDetails") ?: JSONArray()
                val otherDetails = buildList {
                    for (j in 0 until otherArr.length()) {
                        val od = otherArr.optJSONObject(j) ?: continue
                        add(
                            BatchOtherDetail(
                                label = od.optString("label"),
                                value = od.optString("value"),
                            )
                        )
                    }
                }
                val faqArr = o.optJSONArray("faqs") ?: JSONArray()
                val faqs = buildList {
                    for (j in 0 until faqArr.length()) {
                        val f = faqArr.optJSONObject(j) ?: continue
                        add(BatchFaq(question = f.optString("question"), answer = f.optString("answer")))
                    }
                }
                add(
                    BatchItem(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        subtitle = o.optString("subtitle"),
                        classTag = o.optString("classTag"),
                        medium = o.optString("medium").ifBlank { "Hindi" },
                        board = o.optString("board"),
                        goalTags = o.optJSONArray("goalTags").toStringList(),
                        startDateLabel = o.optString("startDateLabel"),
                        statusLabel = o.optString("statusLabel").ifBlank { "Ongoing" },
                        durationLabel = o.optString("durationLabel"),
                        validityLabel = o.optString("validityLabel"),
                        supportContact = o.optString("supportContact").ifBlank { paymentConfig.supportPhone },
                        subjectsSummary = o.optString("subjectsSummary"),
                        bannerUrl = o.optString("bannerUrl"),
                        bannerKey = o.optString("bannerKey"),
                        accentToken = o.optString("accentToken").ifBlank { "lavender" },
                        termsSummary = o.optString("termsSummary"),
                        mrpInr = o.optLong("mrpInr", 0L),
                        salePriceInr = o.optLong("salePriceInr", 0L),
                        offerBannerText = o.optString("offerBannerText"),
                        highlights = o.optJSONArray("highlights").toStringList(),
                        demoVideos = demos,
                        teachers = teachers,
                        tests = tests,
                        otherDetails = otherDetails,
                        faqs = faqs,
                        isEnabled = o.optBoolean("isEnabled", true),
                    )
                )
            }
        }

        val chapters = buildList {
            val arr = root.optJSONArray("batchChapters") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val chArr = o.optJSONArray("chapters") ?: JSONArray()
                val items = buildList {
                    for (j in 0 until chArr.length()) {
                        val c = chArr.optJSONObject(j) ?: continue
                        add(
                            BatchChapterItem(
                                id = c.optString("id"),
                                title = c.optString("title"),
                                lectureCount = c.optInt("lectureCount", 0),
                                pdfCount = c.optInt("pdfCount", 0),
                                videoUrl = c.optString("videoUrl"),
                                pdfUrl = c.optString("pdfUrl"),
                            )
                        )
                    }
                }
                add(
                    BatchSubjectFolder(
                        id = o.optString("id"),
                        batchId = o.optString("batchId"),
                        subjectName = o.optString("subjectName"),
                        iconKey = o.optString("iconKey").ifBlank { "notices" },
                        chapterCount = o.optInt("chapterCount", items.size),
                        chapters = items,
                    )
                )
            }
        }

        val announcements = buildList {
            val arr = root.optJSONArray("announcements") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    AnnouncementItem(
                        id = o.optString("id"),
                        batchId = o.optString("batchId").ifBlank { "all" },
                        authorName = o.optString("authorName").ifBlank { "DevSam Academy" },
                        message = o.optString("message"),
                        liveLink = o.optString("liveLink"),
                        bannerUrl = o.optString("bannerUrl"),
                        postedLabel = o.optString("postedLabel"),
                    )
                )
            }
        }

        BatchBundle(batches, chapters, announcements, coupons, paymentConfig).also { cachedSeed = it }
    }

    suspend fun loadBatches(): List<BatchItem> {
        val seed = loadSeedBundle().batches
        return try {
            val snap = db.collection("batches").get().await()
            val remote = snap.toObjects(BatchItem::class.java).filter { it.isEnabled && it.title.isNotBlank() }
            remote.ifEmpty { seed }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            seed
        }
    }

    suspend fun loadBatchChapters(batchId: String): List<BatchSubjectFolder> {
        val seed = loadSeedBundle().chapters
        val remote = try {
            val snap = db.collection("batch_chapters").whereEqualTo("batchId", batchId).get().await()
            snap.toObjects(BatchSubjectFolder::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        if (remote.isNotEmpty()) return remote
        val matchingSeed = seed.filter { it.batchId == batchId }
        return matchingSeed.ifEmpty { seed.filter { it.batchId == "jeet_bihar_12_arts" } }
    }

    fun observeAnnouncements(): Flow<List<AnnouncementItem>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.documents
                    .mapNotNull(::parseAnnouncementDocument)
                    .filter { it.message.isNotBlank() && !it.isExpired(now) }
                    .sortedWith(
                        compareByDescending<AnnouncementItem> { it.isPinned }
                            .thenByDescending { it.priorityRank }
                            .thenByDescending { it.createdAtMillis }
                    )
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }

    suspend fun loadAnnouncements(batchId: String? = null): List<AnnouncementItem> {
        val now = System.currentTimeMillis()
        val all = try {
            val snap = db.collection("announcements").get().await()
            snap.documents
                .mapNotNull(::parseAnnouncementDocument)
                .filter { it.message.isNotBlank() && !it.isExpired(now) }
                .sortedWith(
                    compareByDescending<AnnouncementItem> { it.isPinned }
                        .thenByDescending { it.priorityRank }
                        .thenByDescending { it.createdAtMillis }
                )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        if (batchId.isNullOrBlank()) return all
        return all.filter { it.batchId == batchId || it.batchId.equals("all", ignoreCase = true) }
    }

    private fun parseAnnouncementDocument(doc: DocumentSnapshot): AnnouncementItem? {
        val data = doc.data ?: return null
        val message = (data["message"] as? String)?.trim()
            ?: (data["body"] as? String)?.trim()
            ?: ""
        if (message.isBlank()) return null
        val createdAtMillis = parseFlexibleEpochMillis(data["createdAt"])
            ?: parseFlexibleEpochMillis(data["postedAt"])
            ?: 0L
        val expiresAtMillis = parseFlexibleEpochMillis(data["expiresAt"])
            ?: parseFlexibleEpochMillis(data["validUntil"])
            ?: parseFlexibleEpochMillis(data["deleteAt"])
            ?: 0L
        val isActive = (data["isActive"] as? Boolean) ?: (data["isEnabled"] as? Boolean) ?: true
        val isPinned = (data["isPinned"] as? Boolean) ?: (data["pinned"] as? Boolean) ?: false
        return AnnouncementItem(
            id = doc.id,
            batchId = (data["batchId"] as? String)?.trim().orEmpty().ifBlank { "all" },
            authorName = (data["authorName"] as? String)?.trim().orEmpty().ifBlank { "DevSam Academy" },
            title = (data["title"] as? String)?.trim().orEmpty(),
            message = message,
            category = (data["category"] as? String)?.trim().orEmpty().ifBlank { "Updates" },
            priority = (data["priority"] as? String)?.trim().orEmpty().ifBlank { "NORMAL" },
            isPinned = isPinned,
            liveLink = (data["liveLink"] as? String)?.trim().orEmpty(),
            ctaLabel = (data["ctaLabel"] as? String)?.trim().orEmpty(),
            bannerUrl = (data["bannerUrl"] as? String)?.trim().orEmpty(),
            postedLabel = (data["postedLabel"] as? String)?.trim().orEmpty(),
            targetAudience = (data["targetAudience"] as? String)?.trim().orEmpty().ifBlank { "All Students" },
            createdAtMillis = createdAtMillis,
            expiresAtMillis = expiresAtMillis,
            isActive = isActive,
        )
    }

    private fun parseFlexibleEpochMillis(raw: Any?): Long? {
        if (raw == null) return null
        return when (raw) {
            is Timestamp -> raw.toDate().time
            is Date -> raw.time
            is Number -> {
                val value = raw.toLong()
                when {
                    value <= 0L -> null
                    value < 1_000_000_000_000L -> value * 1000L // seconds -> millis
                    else -> value
                }
            }
            is String -> {
                val trimmed = raw.trim()
                if (trimmed.isBlank()) return null
                trimmed.toLongOrNull()?.let { n ->
                    return if (n < 1_000_000_000_000L) n * 1000L else n
                }
                val patterns = listOf(
                    "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                    "yyyy-MM-dd'T'HH:mm:ssXXX",
                    "yyyy-MM-dd'T'HH:mm:ss'Z'",
                    "yyyy-MM-dd'T'HH:mm:ss",
                    "yyyy-MM-dd'T'HH:mm",
                    "yyyy-MM-dd HH:mm:ss",
                    "yyyy-MM-dd",
                )
                for (pattern in patterns) {
                    val parsed = runCatching {
                        SimpleDateFormat(pattern, Locale.US).apply {
                            isLenient = false
                            timeZone = if (pattern.endsWith("'Z'")) TimeZone.getTimeZone("UTC")
                            else IstStreakCalculator.istTimeZone()
                        }.parse(trimmed)?.time
                    }.getOrNull()
                    if (parsed != null) return parsed
                }
                null
            }
            else -> null
        }
    }

    suspend fun loadCoupons(): List<CouponItem> {
        val seed = loadSeedBundle().coupons
        return try {
            val snap = db.collection("coupons").get().await()
            val remote = snap.toObjects(CouponItem::class.java).filter { it.isActive && it.code.isNotBlank() }
            remote.ifEmpty { seed }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            seed
        }
    }

    suspend fun loadPaymentConfig(): PaymentConfig {
        val seed = loadSeedBundle().paymentConfig
        return try {
            val snap = db.collection("payment_config").document("main").get().await()
            if (!snap.exists()) {
                seed
            } else {
                val remote = snap.toObject(PaymentConfig::class.java) ?: seed
                remote.copy(
                    merchantName = remote.merchantName.ifBlank { seed.merchantName },
                    whatsappNumber = remote.whatsappNumber.ifBlank { seed.whatsappNumber },
                    supportPhone = remote.supportPhone.ifBlank { seed.supportPhone },
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            seed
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

    suspend fun validateCouponOrReferral(
        rawCode: String,
        orderAmountInr: Long,
        availableCoupons: List<CouponItem>,
        referralConfig: ReferralConfig? = null,
    ): Result<Pair<String, Long>> {
        val code = rawCode.trim().uppercase(Locale.US)
        if (code.length < 4 || code.length > 24 || !code.matches(Regex("^[A-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid coupon or referral code."))
        }

        val matchingCoupon = availableCoupons.firstOrNull { it.code.equals(code, ignoreCase = true) && it.isActive }
        if (matchingCoupon != null) {
            if (orderAmountInr < matchingCoupon.minOrderInr) {
                return Result.failure(IllegalArgumentException("Minimum order ₹${matchingCoupon.minOrderInr} required for $code."))
            }
            return Result.success(matchingCoupon.code to matchingCoupon.discountFor(orderAmountInr))
        }

        // Check Firestore coupons/{code} directly
        try {
            val couponSnap = db.collection("coupons").document(code).get().await()
            if (couponSnap.exists()) {
                val coupon = couponSnap.toObject(CouponItem::class.java)
                if (coupon != null && coupon.isActive) {
                    if (orderAmountInr < coupon.minOrderInr) {
                        return Result.failure(IllegalArgumentException("Minimum order ₹${coupon.minOrderInr} required for $code."))
                    }
                    return Result.success(code to coupon.discountFor(orderAmountInr))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Fall through to referral check
        }

        // Live admin-controlled referral rules from Firestore referral_config/main
        val cfg = referralConfig ?: loadReferralConfig()
        if (!cfg.isEnabled || cfg.discountPercent <= 0) {
            return Result.failure(IllegalArgumentException("Code '$code' is invalid, or referral discounts are paused by the admin."))
        }
        if (orderAmountInr < cfg.minOrderInr) {
            return Result.failure(IllegalArgumentException("Minimum order ₹${cfg.minOrderInr} required for referral discount."))
        }

        // Admin-configured promo code inside referral_config/main
        if (cfg.promoCode.isNotBlank() && code == cfg.promoCode) {
            return Result.success(code to cfg.computeDiscount(orderAmountInr))
        }

        // Check Firestore referrals/{code} (friend referral code)
        return try {
            val refSnap = db.collection("referrals").document(code).get().await()
            if (!refSnap.exists()) {
                Result.failure(IllegalArgumentException("Code '$code' is invalid or expired."))
            } else {
                val ownerId = refSnap.getString("ownerUserId")
                if (ownerId == auth.currentUser?.uid) {
                    Result.failure(IllegalArgumentException("You can't use your own referral code."))
                } else {
                    val discount = cfg.computeDiscount(orderAmountInr)
                    Result.success(code to discount)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "referrals/$code")
            Result.failure(IllegalArgumentException("Unable to verify code right now. Please try again."))
        }
    }

    /**
     * Temporary dev/testing helper gated by WhiteLabelConfig.ENABLE_DEMO_ENROLL.
     * Writes a valid owner-isolated enrollment document under users/{uid}/enrollments/{batchId}
     * matching existing firestore.rules without altering security policy.
     */
    suspend fun demoEnrollBatch(batch: BatchItem): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in with Google first to test Demo Enroll."))
        val safeId = batch.id.ifBlank { "demo_batch" }
        val docRef = db.collection("users").document(user.uid)
            .collection("enrollments").document(safeId)
        val payload = hashMapOf<String, Any>(
            "itemId" to safeId,
            "itemType" to "COURSE",
            "title" to batch.title.take(160),
            "completedLessonIds" to emptyList<String>(),
            "completedDppIds" to emptyList<String>(),
            "progressPercent" to 0L,
            "enrolledAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        return try {
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Temporary dev/testing helper gated by the SAME single WhiteLabelConfig.ENABLE_DEMO_ENROLL flag.
     * Writes a valid owner-isolated enrollment document under users/{uid}/enrollments/{noteId}
     * with itemType = "NOTE" matching existing firestore.rules without altering security policy.
     */
    suspend fun demoEnrollNote(note: StandaloneNote): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in with Google first to test Demo Buy."))
        val safeId = note.id.ifBlank { "demo_note" }
        val docRef = db.collection("users").document(user.uid)
            .collection("enrollments").document(safeId)
        val payload = hashMapOf<String, Any>(
            "itemId" to safeId,
            "itemType" to "NOTE",
            "title" to note.title.take(160),
            "completedLessonIds" to emptyList<String>(),
            "completedDppIds" to emptyList<String>(),
            "progressPercent" to 0L,
            "enrolledAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        return try {
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Submits a manual UPI order with 12-digit UTR for Admin verification.
     * Strictly uses status = "PENDING_VERIFICATION" (never self-approves real orders).
     */
    suspend fun submitUpiOrder(
        draft: OrderDraft,
        userProfile: UserProfile?,
        upiIdUsed: String,
        utrNumber: String,
    ): Result<SubmittedOrderReceipt> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in with Google first."))
        val cleanUtr = utrNumber.trim().uppercase(Locale.US)
        if (cleanUtr.length < 6 || cleanUtr.length > 40 || !cleanUtr.matches(Regex("^[A-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid UTR / Transaction ID (6–40 letters or digits)."))
        }

        val orderRef = db.collection("orders").document()
        val resolvedName = userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: "Student"
        val resolvedEmail = userProfile?.email?.takeIf { it.isNotBlank() }
            ?: user.email?.takeIf { it.isNotBlank() }
            ?: "student@devsamacademy.in"

        val payload = hashMapOf<String, Any>(
            "userId" to user.uid,
            "userName" to resolvedName.take(100),
            "userEmail" to resolvedEmail.take(120),
            "itemId" to draft.batch.id.ifBlank { "item" }.take(128),
            "itemType" to if (draft.itemType == "NOTE") "NOTE" else "COURSE",
            "itemTitle" to draft.batch.title.take(160),
            "mrpInr" to draft.batch.mrpInr.coerceAtLeast(0L),
            "salePriceInr" to draft.batch.salePriceInr.coerceAtLeast(0L),
            "discountInr" to draft.couponDiscountInr.coerceAtLeast(0L),
            "finalAmountInr" to draft.finalAmountInr.coerceAtLeast(0L),
            "orderCode" to draft.orderCode.take(32),
            "upiIdUsed" to upiIdUsed.trim().take(120),
            "paymentMethod" to "UPI_MANUAL",
            "utrNumber" to cleanUtr,
            "status" to "PENDING_VERIFICATION",
            "createdAt" to FieldValue.serverTimestamp(),
        )
        draft.appliedCouponCode?.trim()?.uppercase(Locale.US)?.takeIf { it.isNotBlank() }?.let {
            payload["couponCode"] = it.take(32)
        }
        if (draft.batch.bannerUrl.isNotBlank()) {
            payload["batchBannerUrl"] = draft.batch.bannerUrl.take(500)
        }

        return try {
            orderRef.set(payload).await()
            Result.success(
                SubmittedOrderReceipt(
                    orderId = orderRef.id,
                    orderCode = draft.orderCode,
                    batchTitle = draft.batch.title,
                    finalAmountInr = draft.finalAmountInr,
                    utrNumber = cleanUtr,
                    status = "PENDING_VERIFICATION",
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orderRef.path)
            Result.failure(IllegalArgumentException(e.message ?: "Could not submit UPI order. Please try again."))
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val value = optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    }
}
