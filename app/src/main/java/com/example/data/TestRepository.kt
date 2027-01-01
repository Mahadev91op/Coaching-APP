package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.LinkedHashMap
import java.util.UUID
import kotlin.math.roundToLong

/**
 * High-scale MCQ Test Repository:
 * - Reads /batches/{batchId}/tests ordered by orderIndex (5-min LRU/TTL cache).
 * - Reads /batches/{batchId}/tests/{testId}/questions ordered by orderIndex (5-min LRU/TTL cache).
 * - Gracefully falls back to schema-aligned Jeet Class 12 Bihar Board bilingual demo MCQs.
 * - Observes & writes immutable owner-only /users/{uid}/test_attempts/{attemptId}.
 * - Updates enrollments/{batchId}.quizScore when a student beats their best score.
 */
class TestRepository(private val context: Context) {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    private val auth by lazy { Firebase.auth }

    private data class CacheEntry<T>(val value: T, val storedAtMs: Long)

    private companion object {
        const val CACHE_TTL_MS = 5 * 60 * 1000L
        const val MAX_CACHE_ENTRIES = 60
    }

    private val papersCache = lruMap<String, CacheEntry<List<TestPaper>>>()
    private val questionsCache = lruMap<String, CacheEntry<List<McqQuestion>>>()

    private fun <K, V> lruMap(): LinkedHashMap<K, V> =
        object : LinkedHashMap<K, V>(24, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean =
                size > MAX_CACHE_ENTRIES
        }

    private fun <T> CacheEntry<T>?.freshOrNull(): T? {
        if (this == null) return null
        return if (System.currentTimeMillis() - storedAtMs < CACHE_TTL_MS) value else null
    }

    suspend fun loadTestPapers(
        batch: BatchItem,
        forceRefresh: Boolean = false,
    ): List<TestPaper> {
        val batchId = batch.id.ifBlank { return emptyList() }
        if (!forceRefresh) {
            synchronized(papersCache) { papersCache[batchId].freshOrNull() }?.let { return it }
        }
        val remote = try {
            val snap = db.collection("batches").document(batchId)
                .collection("tests")
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .limit(50)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                runCatching {
                    doc.toObject(TestPaper::class.java)?.copy(
                        id = doc.id,
                        batchId = batchId,
                    )
                }.getOrNull()
            }.filter { it.title.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

        val resolved = remote.ifEmpty { TestDemoData.testPapersForBatch(batch) }
        synchronized(papersCache) {
            papersCache[batchId] = CacheEntry(resolved, System.currentTimeMillis())
        }
        return resolved
    }

    suspend fun loadQuestions(
        batchId: String,
        testId: String,
        forceRefresh: Boolean = false,
    ): List<McqQuestion> {
        val cacheKey = "$batchId::$testId"
        if (!forceRefresh) {
            synchronized(questionsCache) { questionsCache[cacheKey].freshOrNull() }?.let { return it }
        }
        val remote = try {
            val snap = db.collection("batches").document(batchId)
                .collection("tests").document(testId)
                .collection("questions")
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .limit(200)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                runCatching {
                    doc.toObject(McqQuestion::class.java)?.copy(id = doc.id)
                }.getOrNull()
            }.filter { it.questionEn.isNotBlank() || it.questionHi.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

        val resolved = remote.ifEmpty { TestDemoData.questionsForTest(testId) }
        synchronized(questionsCache) {
            questionsCache[cacheKey] = CacheEntry(resolved, System.currentTimeMillis())
        }
        return resolved
    }

    fun observeAttempts(): Flow<List<TestAttemptRecord>> {
        val uid = auth.currentUser?.uid ?: return flowOf(emptyList())
        val col = db.collection("users").document(uid).collection("test_attempts")
        return col
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(TestAttemptRecord::class.java)?.copy(id = doc.id)
                    }.getOrNull()
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(emptyList())
            }
    }

    suspend fun submitAttempt(
        paper: TestPaper,
        questions: List<McqQuestion>,
        selectedAnswers: List<Int>,
        timeTakenSeconds: Long,
        currentBestPercent: Long,
        batchTitle: String,
    ): Result<TestAttemptRecord> {
        val total = questions.size.coerceAtLeast(1)
        val normalizedAnswers = (0 until total).map { idx ->
            selectedAnswers.getOrNull(idx) ?: -1
        }
        var correct = 0
        var wrong = 0
        var skipped = 0
        questions.forEachIndexed { idx, q ->
            val picked = normalizedAnswers.getOrElse(idx) { -1 }
            when {
                picked < 0 -> skipped++
                picked == q.correctIndex -> correct++
                else -> wrong++
            }
        }
        val answered = correct + wrong
        val rawScore = (correct * paper.marksPerQuestion) - (wrong * paper.negativeMarks)
        val roundedScore = (rawScore * 100.0).roundToLong() / 100.0
        val maxMarks = (total * paper.marksPerQuestion).coerceAtLeast(1.0)
        val clampedPercent = ((roundedScore.coerceAtLeast(0.0) / maxMarks) * 100.0)
            .roundToLong()
            .coerceIn(0L, 100L)
        val clampedTime = timeTakenSeconds.coerceIn(0L, 28800L)
        val attemptId = "att_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        val record = TestAttemptRecord(
            id = attemptId,
            testId = paper.id.ifBlank { "test_unknown" },
            batchId = paper.batchId.ifBlank { "batch_unknown" },
            testTitle = paper.title.ifBlank { "MCQ Mock Test" }.take(160),
            totalQuestions = total,
            answeredCount = answered,
            correctCount = correct,
            wrongCount = wrong,
            skippedCount = skipped,
            scoreMarks = roundedScore,
            maxMarks = maxMarks,
            percentScore = clampedPercent,
            timeTakenSeconds = clampedTime,
            selectedAnswers = normalizedAnswers,
        )

        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in to save test results."))

        val attemptRef = db.collection("users").document(uid)
            .collection("test_attempts").document(attemptId)

        return try {
            attemptRef.set(
                hashMapOf(
                    "testId" to record.testId,
                    "batchId" to record.batchId,
                    "testTitle" to record.testTitle,
                    "totalQuestions" to record.totalQuestions.toLong(),
                    "answeredCount" to record.answeredCount.toLong(),
                    "correctCount" to record.correctCount.toLong(),
                    "wrongCount" to record.wrongCount.toLong(),
                    "skippedCount" to record.skippedCount.toLong(),
                    "scoreMarks" to record.scoreMarks,
                    "maxMarks" to record.maxMarks,
                    "percentScore" to record.percentScore,
                    "timeTakenSeconds" to record.timeTakenSeconds,
                    "selectedAnswers" to record.selectedAnswers.map { it.toLong() },
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()

            // Mirror best percentage into enrollments/{batchId}.quizScore (best-effort)
            if (clampedPercent > currentBestPercent && record.batchId.isNotBlank()) {
                runCatching {
                    val enrollRef = db.collection("users").document(uid)
                        .collection("enrollments").document(record.batchId)
                    val snap = enrollRef.get().await()
                    if (snap.exists()) {
                        enrollRef.update(
                            mapOf(
                                "quizScore" to clampedPercent,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        ).await()
                    } else if (batchTitle.isNotBlank()) {
                        enrollRef.set(
                            hashMapOf(
                                "itemId" to record.batchId,
                                "itemType" to "COURSE",
                                "title" to batchTitle.take(160),
                                "completedLessonIds" to emptyList<String>(),
                                "completedDppIds" to emptyList<String>(),
                                "progressPercent" to 0L,
                                "quizScore" to clampedPercent,
                                "enrolledAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        ).await()
                    }
                }
            }
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, attemptRef.path)
            Result.failure(e)
        }
    }
}
