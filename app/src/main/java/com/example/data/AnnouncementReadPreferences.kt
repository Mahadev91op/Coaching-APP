package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.announcementReadDataStore by preferencesDataStore(name = "announcement_read_prefs")

class AnnouncementReadPreferences(private val context: Context) {
    private val readIdsKey = stringSetPreferencesKey("read_announcement_ids")

    val readIds: Flow<Set<String>> = context.announcementReadDataStore.data.map { prefs ->
        prefs[readIdsKey] ?: emptySet()
    }

    suspend fun markRead(id: String) {
        if (id.isBlank()) return
        context.announcementReadDataStore.edit { prefs ->
            val current = prefs[readIdsKey].orEmpty()
            if (id !in current) {
                prefs[readIdsKey] = (current + id).toList().takeLast(300).toSet()
            }
        }
    }

    suspend fun markAllRead(ids: Collection<String>) {
        val clean = ids.filter { it.isNotBlank() }
        if (clean.isEmpty()) return
        context.announcementReadDataStore.edit { prefs ->
            val merged = prefs[readIdsKey].orEmpty() + clean
            prefs[readIdsKey] = merged.toList().takeLast(300).toSet()
        }
    }
}
