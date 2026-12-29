package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.playbackResumeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "classroom_playback_resume"
)

/**
 * Local-first DataStore keeping exact second-by-second YouTube playback offsets,
 * last watched lecture per batch, and DownloadManager saved PDF IDs.
 * Eliminates high-frequency Firestore writes for 200k+ concurrent students.
 */
class PlaybackResumeStore(private val context: Context) {

    private companion object {
        val KEY_RESUME_JSON = stringPreferencesKey("resume_entries_json")
        val KEY_DOWNLOADS_JSON = stringPreferencesKey("downloaded_pdfs_json")
        const val MAX_STORED_ENTRIES = 250
    }

    val resumeEntries: Flow<Map<String, PlaybackResumeEntry>> =
        context.playbackResumeDataStore.data.map { prefs ->
            decodeResumeMap(prefs[KEY_RESUME_JSON])
        }

    val downloadedPdfs: Flow<Map<String, Long>> =
        context.playbackResumeDataStore.data.map { prefs ->
            decodeDownloadsMap(prefs[KEY_DOWNLOADS_JSON])
        }

    suspend fun saveProgress(
        lecture: LectureNode,
        positionSeconds: Int,
        durationSeconds: Int,
        isCompleted: Boolean? = null,
    ) {
        val safePos = positionSeconds.coerceAtLeast(0)
        val safeDur = durationSeconds.coerceAtLeast(lecture.durationSeconds).coerceAtLeast(0)
        val now = System.currentTimeMillis()
        context.playbackResumeDataStore.edit { prefs ->
            val current = decodeResumeMap(prefs[KEY_RESUME_JSON]).toMutableMap()
            val prev = current[lecture.id]
            val resolvedComplete = isCompleted ?: prev?.isCompleted ?: (
                safeDur > 0 && (safePos.toFloat() / safeDur.toFloat()) >= 0.90f
            )
            current[lecture.id] = PlaybackResumeEntry(
                lectureId = lecture.id,
                batchId = lecture.batchId,
                subjectId = lecture.subjectId,
                chapterId = lecture.chapterId,
                lectureTitle = lecture.title.take(120),
                subjectName = lecture.subjectName.take(60),
                chapterTitle = lecture.chapterTitle.take(100),
                positionSeconds = safePos,
                durationSeconds = safeDur,
                isCompleted = resolvedComplete,
                updatedAtMillis = now,
            )
            val trimmed = if (current.size > MAX_STORED_ENTRIES) {
                current.values
                    .sortedByDescending { it.updatedAtMillis }
                    .take(MAX_STORED_ENTRIES)
                    .associateBy { it.lectureId }
            } else {
                current
            }
            prefs[KEY_RESUME_JSON] = encodeResumeMap(trimmed)
        }
    }

    suspend fun markDownloadedPdf(url: String, downloadId: Long) {
        val key = url.trim().hashCode().toString()
        context.playbackResumeDataStore.edit { prefs ->
            val current = decodeDownloadsMap(prefs[KEY_DOWNLOADS_JSON]).toMutableMap()
            current[key] = downloadId
            prefs[KEY_DOWNLOADS_JSON] = encodeDownloadsMap(current)
        }
    }

    private fun decodeResumeMap(raw: String?): Map<String, PlaybackResumeEntry> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val o = root.optJSONObject(key) ?: continue
                    put(
                        key,
                        PlaybackResumeEntry(
                            lectureId = o.optString("lectureId", key),
                            batchId = o.optString("batchId"),
                            subjectId = o.optString("subjectId"),
                            chapterId = o.optString("chapterId"),
                            lectureTitle = o.optString("lectureTitle"),
                            subjectName = o.optString("subjectName"),
                            chapterTitle = o.optString("chapterTitle"),
                            positionSeconds = o.optInt("positionSeconds", 0),
                            durationSeconds = o.optInt("durationSeconds", 0),
                            isCompleted = o.optBoolean("isCompleted", false),
                            updatedAtMillis = o.optLong("updatedAtMillis", 0L),
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeResumeMap(map: Map<String, PlaybackResumeEntry>): String {
        val root = JSONObject()
        map.forEach { (key, entry) ->
            root.put(
                key,
                JSONObject().apply {
                    put("lectureId", entry.lectureId)
                    put("batchId", entry.batchId)
                    put("subjectId", entry.subjectId)
                    put("chapterId", entry.chapterId)
                    put("lectureTitle", entry.lectureTitle)
                    put("subjectName", entry.subjectName)
                    put("chapterTitle", entry.chapterTitle)
                    put("positionSeconds", entry.positionSeconds)
                    put("durationSeconds", entry.durationSeconds)
                    put("isCompleted", entry.isCompleted)
                    put("updatedAtMillis", entry.updatedAtMillis)
                }
            )
        }
        return root.toString()
    }

    private fun decodeDownloadsMap(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, root.optLong(key, -1L))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeDownloadsMap(map: Map<String, Long>): String {
        val root = JSONObject()
        map.forEach { (k, v) -> root.put(k, v) }
        return root.toString()
    }
}
