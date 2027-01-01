package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class GoalCatalogRepository(
    private val context: Context,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    ),
) {
    /**
     * Loads the admin-driven goal_catalog/main document strictly from Firestore.
     * No bundled offline seed JSON is used.
     */
    suspend fun fetchGoalCatalog(): GoalCatalog = withContext(Dispatchers.IO) {
        try {
            val snap = db.collection("goal_catalog").document("main").get().await()
            val data = snap.data
            if (snap.exists() && !data.isNullOrEmpty()) {
                return@withContext parseFromFirestoreMap(data)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Fall through to empty non-cloud catalog so UI shows retry/empty state.
        }
        GoalCatalog(isFromCloud = false)
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseFromFirestoreMap(map: Map<String, Any>): GoalCatalog {
        val feat = map["featuresConfig"] as? Map<String, Any>
        val features = GoalFeaturesConfig(
            enableLocationPrompt = feat?.get("enableLocationPrompt") as? Boolean ?: true,
            enableNotificationPrompt = feat?.get("enableNotificationPrompt") as? Boolean ?: true,
            enableTruecallerSheet = feat?.get("enableTruecallerSheet") as? Boolean ?: true,
            popularExamLimit = (feat?.get("popularExamLimit") as? Number)?.toInt() ?: 4,
            defaultCountryIso = feat?.get("defaultCountryIso") as? String ?: "IN",
            defaultDialCode = feat?.get("defaultDialCode") as? String ?: "+91",
        )
        return GoalCatalog(
            schemaVersion = (map["schemaVersion"] as? Number)?.toInt() ?: 1,
            updatedAt = map["updatedAt"] as? String ?: "",
            featuresConfig = features,
            popularExams = parseCardList(map["popularExams"]),
            allExams = parseCardList(map["allExams"]),
            otherOfferings = parseCardList(map["otherOfferings"]),
            drillNodes = parseDrillList(map["drillNodes"]),
            isFromCloud = true,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseCardList(raw: Any?): List<GoalCardItem> {
        val list = raw as? List<Map<String, Any>> ?: return emptyList()
        return list.mapIndexed { idx, m ->
            GoalCardItem(
                id = m["id"] as? String ?: "",
                title = m["title"] as? String ?: "",
                subtitle = m["subtitle"] as? String ?: "",
                shortLabel = (m["shortLabel"] as? String) ?: (m["title"] as? String ?: ""),
                categoryGroup = m["categoryGroup"] as? String ?: "All",
                badgeToken = m["badgeToken"] as? String ?: "sky",
                iconKey = m["iconKey"] as? String ?: "atom",
                infoText = (m["infoText"] as? String)?.takeIf { it.isNotBlank() },
                isEnabled = m["isEnabled"] as? Boolean ?: true,
                sortOrder = (m["sortOrder"] as? Number)?.toInt() ?: (idx + 1),
                childSheetType = (m["childSheetType"] as? String)?.takeIf { it.isNotBlank() },
            )
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseDrillList(raw: Any?): List<GoalDrillNode> {
        val list = raw as? List<Map<String, Any>> ?: return emptyList()
        return list.mapIndexed { idx, m ->
            GoalDrillNode(
                id = m["id"] as? String ?: "",
                parentId = m["parentId"] as? String ?: "",
                sheetType = m["sheetType"] as? String ?: "exam",
                title = m["title"] as? String ?: "",
                shortLabel = (m["shortLabel"] as? String) ?: (m["title"] as? String ?: ""),
                badgeToken = m["badgeToken"] as? String ?: "mint",
                iconKey = m["iconKey"] as? String ?: "laurel",
                nextSheetType = (m["nextSheetType"] as? String)?.takeIf { it.isNotBlank() },
                isLeaf = m["isLeaf"] as? Boolean ?: false,
                categoryGroup = (m["categoryGroup"] as? String)?.takeIf { it.isNotBlank() },
                isEnabled = m["isEnabled"] as? Boolean ?: true,
                sortOrder = (m["sortOrder"] as? Number)?.toInt() ?: (idx + 1),
            )
        }
    }
}
