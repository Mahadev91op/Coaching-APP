package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class GoalCatalogRepository(
    private val context: Context,
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    ),
) {
    /**
     * Loads the 100% admin-driven goal_catalog/main document from Firestore.
     * Falls back seamlessly to the bundled canonical JSON seed when offline
     * or before the admin imports seed_goal_catalog_main.json into Firestore.
     */
    suspend fun fetchGoalCatalog(): GoalCatalog = withContext(Dispatchers.IO) {
        val bundled = loadBundledSeed()
        try {
            val snap = db.collection("goal_catalog").document("main").get().await()
            val data = snap.data
            if (snap.exists() && !data.isNullOrEmpty()) {
                val parsed = parseFromFirestoreMap(data)
                if (parsed.popularExams.isNotEmpty() || parsed.allExams.isNotEmpty()) {
                    return@withContext if (parsed.schemaVersion < bundled.schemaVersion) {
                        mergeMissingDrillDowns(cloud = parsed, fallback = bundled)
                    } else {
                        parsed.copy(isFromCloud = true)
                    }
                }
            }
        } catch (_: Exception) {
            // Gracefully fall back to bundled canonical JSON seed.
        }
        bundled
    }

    private fun mergeMissingDrillDowns(cloud: GoalCatalog, fallback: GoalCatalog): GoalCatalog {
        val fallbackCardMap = (fallback.popularExams + fallback.allExams + fallback.otherOfferings)
            .associateBy { it.id }
        val existingNodeIds = cloud.drillNodes.mapTo(mutableSetOf()) { it.id }
        val mergedNodes = cloud.drillNodes + fallback.drillNodes.filter { it.id !in existingNodeIds }

        fun patchCards(cards: List<GoalCardItem>): List<GoalCardItem> = cards.map { card ->
            if (card.childSheetType.isNullOrBlank()) {
                val fb = fallbackCardMap[card.id]
                if (fb?.childSheetType != null) card.copy(childSheetType = fb.childSheetType) else card
            } else {
                card
            }
        }

        return cloud.copy(
            popularExams = patchCards(cloud.popularExams),
            allExams = patchCards(cloud.allExams),
            otherOfferings = patchCards(cloud.otherOfferings),
            drillNodes = mergedNodes,
            isFromCloud = true,
        )
    }

    private fun loadBundledSeed(): GoalCatalog {
        val raw = context.resources.openRawResource(R.raw.goal_catalog_main)
            .bufferedReader()
            .use { it.readText() }
        val json = JSONObject(raw)
        return GoalCatalog(
            schemaVersion = json.optInt("schemaVersion", 1),
            updatedAt = json.optString("updatedAt", ""),
            featuresConfig = parseFeaturesJson(json.optJSONObject("featuresConfig")),
            popularExams = parseCardItemsJson(json.optJSONArray("popularExams")),
            allExams = parseCardItemsJson(json.optJSONArray("allExams")),
            otherOfferings = parseCardItemsJson(json.optJSONArray("otherOfferings")),
            drillNodes = parseDrillNodesJson(json.optJSONArray("drillNodes")),
            isFromCloud = false,
        )
    }

    private fun parseFeaturesJson(obj: JSONObject?): GoalFeaturesConfig {
        if (obj == null) return GoalFeaturesConfig()
        return GoalFeaturesConfig(
            enableLocationPrompt = obj.optBoolean("enableLocationPrompt", true),
            enableNotificationPrompt = obj.optBoolean("enableNotificationPrompt", true),
            enableTruecallerSheet = obj.optBoolean("enableTruecallerSheet", true),
            popularExamLimit = obj.optInt("popularExamLimit", 4),
            defaultCountryIso = obj.optString("defaultCountryIso", "IN"),
            defaultDialCode = obj.optString("defaultDialCode", "+91"),
        )
    }

    private fun parseCardItemsJson(arr: JSONArray?): List<GoalCardItem> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    GoalCardItem(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        subtitle = o.optString("subtitle"),
                        shortLabel = o.optString("shortLabel", o.optString("title")),
                        categoryGroup = o.optString("categoryGroup", "All"),
                        badgeToken = o.optString("badgeToken", "sky"),
                        iconKey = o.optString("iconKey", "atom"),
                        infoText = o.optString("infoText").takeIf { it.isNotBlank() && it != "null" },
                        isEnabled = o.optBoolean("isEnabled", true),
                        sortOrder = o.optInt("sortOrder", i + 1),
                        childSheetType = o.optString("childSheetType").takeIf { it.isNotBlank() && it != "null" },
                    )
                )
            }
        }
    }

    private fun parseDrillNodesJson(arr: JSONArray?): List<GoalDrillNode> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    GoalDrillNode(
                        id = o.optString("id"),
                        parentId = o.optString("parentId"),
                        sheetType = o.optString("sheetType", "exam"),
                        title = o.optString("title"),
                        shortLabel = o.optString("shortLabel", o.optString("title")),
                        badgeToken = o.optString("badgeToken", "mint"),
                        iconKey = o.optString("iconKey", "laurel"),
                        nextSheetType = o.optString("nextSheetType").takeIf { it.isNotBlank() && it != "null" },
                        isLeaf = o.optBoolean("isLeaf", false),
                        categoryGroup = o.optString("categoryGroup").takeIf { it.isNotBlank() && it != "null" },
                        isEnabled = o.optBoolean("isEnabled", true),
                        sortOrder = o.optInt("sortOrder", i + 1),
                    )
                )
            }
        }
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
