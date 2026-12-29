package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.onboardingDataStore by preferencesDataStore(name = "gurukul_onboarding_prefs")

data class OnboardingSnapshot(
    val completed: Boolean = false,
    val studentName: String = "",
    val phoneE164: String = "",
    val preferredLanguage: String = "en",
    val selectedGoalLabel: String = "",
    val selectedGoalPath: List<String> = emptyList(),
    val selectedCategory: String = "All",
    val notificationConsent: Boolean = false,
)

class OnboardingPreferences(private val context: Context) {
    private val completedKey = booleanPreferencesKey("onboarding_completed")
    private val nameKey = stringPreferencesKey("student_name")
    private val phoneKey = stringPreferencesKey("phone_e164")
    private val langKey = stringPreferencesKey("preferred_lang")
    private val goalLabelKey = stringPreferencesKey("selected_goal_label")
    private val goalPathKey = stringPreferencesKey("selected_goal_path")
    private val categoryKey = stringPreferencesKey("selected_category")
    private val notifKey = booleanPreferencesKey("notification_consent")

    val snapshot: Flow<OnboardingSnapshot> = context.onboardingDataStore.data.map { prefs ->
        OnboardingSnapshot(
            completed = prefs[completedKey] ?: false,
            studentName = prefs[nameKey].orEmpty(),
            phoneE164 = prefs[phoneKey].orEmpty(),
            preferredLanguage = prefs[langKey] ?: "en",
            selectedGoalLabel = prefs[goalLabelKey].orEmpty(),
            selectedGoalPath = prefs[goalPathKey]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                .orEmpty(),
            selectedCategory = prefs[categoryKey] ?: "All",
            notificationConsent = prefs[notifKey] ?: false,
        )
    }

    suspend fun saveProfilePreview(name: String, phoneE164: String, language: String) {
        context.onboardingDataStore.edit { prefs ->
            prefs[nameKey] = name.trim()
            prefs[phoneKey] = phoneE164.trim()
            prefs[langKey] = language
        }
    }

    suspend fun saveGoalSelection(result: GoalSelectionResult, markCompleted: Boolean = true) {
        context.onboardingDataStore.edit { prefs ->
            prefs[goalLabelKey] = result.formattedLabel
            prefs[goalPathKey] = result.pathIds.joinToString(",")
            prefs[categoryKey] = result.categoryGroup
            if (markCompleted) prefs[completedKey] = true
        }
    }

    suspend fun saveNotificationConsent(granted: Boolean) {
        context.onboardingDataStore.edit { prefs ->
            prefs[notifKey] = granted
        }
    }

    suspend fun resetOnboarding() {
        context.onboardingDataStore.edit { prefs ->
            prefs[completedKey] = false
        }
    }

    suspend fun clearSession() {
        context.onboardingDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
