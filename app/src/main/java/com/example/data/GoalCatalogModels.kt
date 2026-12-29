package com.example.data

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class GoalFeaturesConfig(
    val enableLocationPrompt: Boolean = true,
    val enableNotificationPrompt: Boolean = true,
    val enableTruecallerSheet: Boolean = true,
    val popularExamLimit: Int = 4,
    val defaultCountryIso: String = "IN",
    val defaultDialCode: String = "+91",
)

@Keep
@IgnoreExtraProperties
data class GoalCardItem(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val shortLabel: String = "",
    val categoryGroup: String = "All",
    val badgeToken: String = "sky",
    val iconKey: String = "atom",
    val infoText: String? = null,
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0,
    val childSheetType: String? = null,
)

@Keep
@IgnoreExtraProperties
data class GoalDrillNode(
    val id: String = "",
    val parentId: String = "",
    val sheetType: String = "exam", // exam | class | stream | board | state_board
    val title: String = "",
    val shortLabel: String = "",
    val badgeToken: String = "mint",
    val iconKey: String = "laurel",
    val nextSheetType: String? = null,
    val isLeaf: Boolean = false,
    val categoryGroup: String? = null,
    val isEnabled: Boolean = true,
    val sortOrder: Int = 0,
)

@Keep
@IgnoreExtraProperties
data class GoalCatalog(
    val schemaVersion: Int = 1,
    val updatedAt: String = "",
    val featuresConfig: GoalFeaturesConfig = GoalFeaturesConfig(),
    val popularExams: List<GoalCardItem> = emptyList(),
    val allExams: List<GoalCardItem> = emptyList(),
    val otherOfferings: List<GoalCardItem> = emptyList(),
    val drillNodes: List<GoalDrillNode> = emptyList(),
    val isFromCloud: Boolean = false,
) {
    fun visiblePopularExams(): List<GoalCardItem> =
        popularExams.filter { it.isEnabled }
            .sortedBy { it.sortOrder }
            .take(featuresConfig.popularExamLimit.coerceIn(1, 4))

    fun visibleAllExams(): List<GoalCardItem> =
        allExams.filter { it.isEnabled }.sortedBy { it.sortOrder }

    fun visibleOtherOfferings(): List<GoalCardItem> =
        otherOfferings.filter { it.isEnabled }.sortedBy { it.sortOrder }

    fun drillChildrenFor(parentId: String, sheetType: String): List<GoalDrillNode> {
        val enabled = drillNodes.filter { it.isEnabled && it.sheetType == sheetType }
        val exact = enabled.filter { it.parentId == parentId }
        if (exact.isNotEmpty()) return exact.sortedBy { it.sortOrder }
        // Shared branches for streams, boards, and target years across multiple exam paths
        val sharedParent = when (sheetType) {
            "stream" -> "class_11"
            "board" -> "any_stream"
            "target_year" -> "any_target_year"
            else -> ""
        }
        return if (sharedParent.isNotEmpty()) {
            enabled.filter { it.parentId == sharedParent }.sortedBy { it.sortOrder }
        } else {
            emptyList()
        }
    }
}

data class CountryCodeOption(
    val iso: String,
    val name: String,
    val dialCode: String,
    val flag: String,
    val digitLength: Int = 10,
)

object CountryDirectory {
    val items: List<CountryCodeOption> = listOf(
        CountryCodeOption("IN", "India", "+91", "IN", 10),
        CountryCodeOption("NP", "Nepal", "+977", "NP", 10),
        CountryCodeOption("BD", "Bangladesh", "+880", "BD", 10),
        CountryCodeOption("AE", "United Arab Emirates", "+971", "AE", 9),
        CountryCodeOption("US", "United States", "+1", "US", 10),
        CountryCodeOption("GB", "United Kingdom", "+44", "GB", 10),
        CountryCodeOption("SG", "Singapore", "+65", "SG", 8),
    )

    fun default(): CountryCodeOption = items.first()
}

data class GoalSelectionResult(
    val pathIds: List<String>,
    val formattedLabel: String,
    val categoryGroup: String,
)
