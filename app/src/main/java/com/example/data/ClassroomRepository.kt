package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.LinkedHashMap

/**
 * High-scale Classroom repository supporting:
 * - Normalized subcollections: batches/{batchId}/subjects/{subjectId}/chapters/{chapterId}/lectures/{lectureId}
 * - Cursor pagination (limit 20 + startAfter) for 1,000+ courses & 100k+ videos
 * - In-memory LRU + TTL cache (5 min) to crush redundant Firestore reads
 * - Adapts live Firestore batch_chapters documents when normalized subcollections are empty
 */
class ClassroomRepository(private val context: Context) {

    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    private val auth by lazy { Firebase.auth }

    private data class CacheEntry<T>(val value: T, val storedAtMs: Long)

    private companion object {
        const val CACHE_TTL_MS = 5 * 60 * 1000L
        const val MAX_CACHE_ENTRIES = 100
        const val DEFAULT_PAGE_SIZE = 20
    }

    private val subjectsCache = lruMap<String, CacheEntry<List<SubjectNode>>>()
    private val chaptersCache = lruMap<String, CacheEntry<ClassroomPage<ChapterNode>>>()
    private val lecturesCache = lruMap<String, CacheEntry<ClassroomPage<LectureNode>>>()
    private val liveCache = lruMap<String, CacheEntry<List<LiveSessionNode>>>()

    private fun <K, V> lruMap(): LinkedHashMap<K, V> =
        object : LinkedHashMap<K, V>(32, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean =
                size > MAX_CACHE_ENTRIES
        }

    private fun <T> CacheEntry<T>?.freshOrNull(): T? {
        if (this == null) return null
        return if (System.currentTimeMillis() - storedAtMs < CACHE_TTL_MS) value else null
    }

    suspend fun loadSubjects(
        batchId: String,
        legacyFolders: List<BatchSubjectFolder> = emptyList(),
        forceRefresh: Boolean = false,
    ): List<SubjectNode> {
        if (!forceRefresh) {
            synchronized(subjectsCache) { subjectsCache[batchId].freshOrNull() }?.let { return it }
        }
        val remote = try {
            val snap = db.collection("batches").document(batchId)
                .collection("subjects")
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .limit(50)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                runCatching {
                    doc.toObject(SubjectNode::class.java)?.copy(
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

        val resolved = when {
            remote.isNotEmpty() -> remote
            legacyFolders.isNotEmpty() -> convertLegacyFolders(batchId, legacyFolders).first
            else -> emptyList()
        }
        synchronized(subjectsCache) {
            subjectsCache[batchId] = CacheEntry(resolved, System.currentTimeMillis())
        }
        return resolved
    }

    suspend fun loadChaptersPage(
        batchId: String,
        subjectId: String,
        cursor: DocumentSnapshot? = null,
        pageSize: Int = DEFAULT_PAGE_SIZE,
        legacyFolders: List<BatchSubjectFolder> = emptyList(),
    ): ClassroomPage<ChapterNode> {
        val cacheKey = "$batchId::$subjectId"
        if (cursor == null) {
            synchronized(chaptersCache) { chaptersCache[cacheKey].freshOrNull() }?.let { return it }
        }

        val remotePage = try {
            var query: Query = db.collection("batches").document(batchId)
                .collection("subjects").document(subjectId)
                .collection("chapters")
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .limit(pageSize.toLong())
            if (cursor != null) {
                query = query.startAfter(cursor)
            }
            val snap = query.get().await()
            val list = snap.documents.mapNotNull { doc ->
                runCatching {
                    doc.toObject(ChapterNode::class.java)?.copy(
                        id = doc.id,
                        subjectId = subjectId,
                        batchId = batchId,
                    )
                }.getOrNull()
            }.filter { it.title.isNotBlank() }
            ClassroomPage(
                items = list,
                lastCursor = snap.documents.lastOrNull(),
                hasMore = snap.documents.size >= pageSize,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ClassroomPage(emptyList())
        }

        val resolved = when {
            remotePage.items.isNotEmpty() || cursor != null -> remotePage
            legacyFolders.isNotEmpty() -> {
                val adapted = convertLegacyFolders(batchId, legacyFolders)
                ClassroomPage(adapted.second[subjectId].orEmpty())
            }
            else -> ClassroomPage(emptyList())
        }
        if (cursor == null) {
            synchronized(chaptersCache) {
                chaptersCache[cacheKey] = CacheEntry(resolved, System.currentTimeMillis())
            }
        }
        return resolved
    }

    suspend fun loadLecturesPage(
        batchId: String,
        subjectId: String,
        chapterId: String,
        cursor: DocumentSnapshot? = null,
        pageSize: Int = DEFAULT_PAGE_SIZE,
        legacyFolders: List<BatchSubjectFolder> = emptyList(),
    ): ClassroomPage<LectureNode> {
        val cacheKey = "$batchId::$subjectId::$chapterId"
        if (cursor == null) {
            synchronized(lecturesCache) { lecturesCache[cacheKey].freshOrNull() }?.let { return it }
        }

        val remotePage = try {
            var query: Query = db.collection("batches").document(batchId)
                .collection("subjects").document(subjectId)
                .collection("chapters").document(chapterId)
                .collection("lectures")
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .limit(pageSize.toLong())
            if (cursor != null) {
                query = query.startAfter(cursor)
            }
            val snap = query.get().await()
            val list = snap.documents.mapNotNull { doc ->
                runCatching {
                    doc.toObject(LectureNode::class.java)?.copy(
                        id = doc.id,
                        chapterId = chapterId,
                        subjectId = subjectId,
                        batchId = batchId,
                    )
                }.getOrNull()
            }.filter { it.title.isNotBlank() }
            ClassroomPage(
                items = list,
                lastCursor = snap.documents.lastOrNull(),
                hasMore = snap.documents.size >= pageSize,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ClassroomPage(emptyList())
        }

        val resolved = when {
            remotePage.items.isNotEmpty() || cursor != null -> remotePage
            legacyFolders.isNotEmpty() -> {
                val adapted = convertLegacyFolders(batchId, legacyFolders)
                ClassroomPage(adapted.third[chapterId].orEmpty())
            }
            else -> ClassroomPage(emptyList())
        }
        if (cursor == null) {
            synchronized(lecturesCache) {
                lecturesCache[cacheKey] = CacheEntry(resolved, System.currentTimeMillis())
            }
        }
        return resolved
    }

    suspend fun loadLiveSessions(
        batchId: String,
        forceRefresh: Boolean = false,
    ): List<LiveSessionNode> {
        if (!forceRefresh) {
            synchronized(liveCache) { liveCache[batchId].freshOrNull() }?.let { return it }
        }
        val remote = try {
            val snap = db.collection("batches").document(batchId)
                .collection("live_sessions")
                .orderBy("scheduledStartMillis", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .await()
            snap.documents.mapNotNull { doc ->
                runCatching {
                    doc.toObject(LiveSessionNode::class.java)?.copy(
                        id = doc.id,
                        batchId = batchId,
                    )
                }.getOrNull()
            }.filter { it.title.isNotBlank() && !it.status.equals("ENDED", ignoreCase = true) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

        synchronized(liveCache) {
            liveCache[batchId] = CacheEntry(remote, System.currentTimeMillis())
        }
        return remote
    }

    /**
     * Converts live Firestore `batch_chapters` folder documents into normalized
     * Subject/Chapter/Lecture nodes so batches using legacy structure still open cleanly.
     */
    private fun convertLegacyFolders(
        batchId: String,
        folders: List<BatchSubjectFolder>,
    ): Triple<List<SubjectNode>, Map<String, List<ChapterNode>>, Map<String, List<LectureNode>>> {
        val subjects = mutableListOf<SubjectNode>()
        val chaptersBySubject = mutableMapOf<String, List<ChapterNode>>()
        val lecturesByChapter = mutableMapOf<String, List<LectureNode>>()

        folders.forEachIndexed { sIdx, folder ->
            val subId = folder.id.ifBlank { "sub_$sIdx" }
            val chapters = folder.chapters.mapIndexed { cIdx, ch ->
                val chId = ch.id.ifBlank { "${subId}_ch_$cIdx" }
                val attachments = if (ch.pdfUrl.isNotBlank()) {
                    listOf(
                        LectureAttachment(
                            title = "${ch.title} Notes",
                            type = "PDF",
                            url = ch.pdfUrl,
                            sizeLabel = "PDF",
                        )
                    )
                } else emptyList()
                val lecture = LectureNode(
                    id = "${chId}_lec_1",
                    chapterId = chId,
                    subjectId = subId,
                    subjectName = folder.subjectName,
                    chapterTitle = ch.title,
                    batchId = batchId,
                    title = ch.title,
                    description = "Watch lecture and download attached PDF notes inside your unlocked Classroom.",
                    teacherName = "DevSam Faculty",
                    orderIndex = 1,
                    durationSeconds = 0,
                    youtubeUrl = ch.videoUrl,
                    attachments = attachments,
                )
                lecturesByChapter[chId] = listOf(lecture)
                ChapterNode(
                    id = chId,
                    subjectId = subId,
                    batchId = batchId,
                    title = ch.title,
                    orderIndex = cIdx + 1,
                    lectureCount = ch.lectureCount.coerceAtLeast(1),
                    pdfCount = ch.pdfCount.coerceAtLeast(attachments.size),
                )
            }
            chaptersBySubject[subId] = chapters
            subjects.add(
                SubjectNode(
                    id = subId,
                    batchId = batchId,
                    title = folder.subjectName,
                    iconKey = folder.iconKey,
                    orderIndex = sIdx + 1,
                    chapterCount = chapters.size.coerceAtLeast(folder.chapterCount),
                    lectureCount = chapters.sumOf { it.lectureCount },
                    pdfCount = chapters.sumOf { it.pdfCount },
                )
            )
        }
        return Triple(subjects, chaptersBySubject, lecturesByChapter)
    }

    /**
     * Resolves a LectureNode from a saved PlaybackResumeEntry (used by Continue Watching card).
     */
    suspend fun findLectureByResumeEntry(
        entry: PlaybackResumeEntry,
        legacyFolders: List<BatchSubjectFolder> = emptyList(),
    ): Pair<LectureNode, List<LectureNode>>? {
        val page = loadLecturesPage(
            batchId = entry.batchId,
            subjectId = entry.subjectId,
            chapterId = entry.chapterId,
            legacyFolders = legacyFolders,
        )
        val found = page.items.firstOrNull { it.id == entry.lectureId } ?: return null
        return found to page.items
    }

    /**
     * Owner-scoped debounced completion sync matching firestore.rules (`enrollments/{batchId}`).
     */
    suspend fun syncLectureCompletion(
        batch: BatchItem,
        lectureId: String,
        completedIds: Set<String>,
        totalLecturesCount: Int,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in to sync progress."))
        val safeBatchId = batch.id.ifBlank { return Result.failure(IllegalArgumentException("Missing batch ID.")) }
        val docRef = db.collection("users").document(uid)
            .collection("enrollments").document(safeBatchId)
        val trimmedIds = completedIds.take(500).toList()
        val denominator = totalLecturesCount.coerceAtLeast(trimmedIds.size).coerceAtLeast(1)
        val progress = ((trimmedIds.size.toFloat() / denominator.toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 100)

        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    hashMapOf(
                        "itemId" to safeBatchId,
                        "itemType" to "COURSE",
                        "title" to batch.title.take(160),
                        "completedLessonIds" to trimmedIds,
                        "completedDppIds" to emptyList<String>(),
                        "lastLessonId" to lectureId.take(128),
                        "progressPercent" to progress.toLong(),
                        "enrolledAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "completedLessonIds" to trimmedIds,
                        "lastLessonId" to lectureId.take(128),
                        "progressPercent" to progress.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}
