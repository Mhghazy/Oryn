package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.roundToInt

enum class DatingPreferenceCategory(
    val key: String,
    val title: String,
    val subtitleHint: String,
    val options: List<String>
) {
    HEIGHT(
        key = "height",
        title = "Height",
        subtitleHint = "Choose your preferred height range",
        options = emptyList()
    ),
    DATING_INTENTIONS(
        key = "datingIntentions",
        title = "Dating Intentions",
        subtitleHint = "What kind of connection are you looking for?",
        options = listOf(
            "Life partner",
            "Long-term relationship",
            "Long-term, open to short",
            "Short-term, open to long",
            "Short-term fun",
            "Figuring out my dating goals"
        )
    ),
    CHILDREN(
        key = "children",
        title = "Children",
        subtitleHint = "Current children preference",
        options = listOf(
            "Don't have children",
            "Have children"
        )
    ),
    FAMILY_PLANS(
        key = "familyPlans",
        title = "Family plans",
        subtitleHint = "Future family aspirations",
        options = listOf(
            "Don't want children",
            "Want children",
            "Open to children",
            "Not sure yet"
        )
    ),
    DRUGS(
        key = "drugs",
        title = "Drugs",
        subtitleHint = "Recreational substance preference",
        options = listOf("No", "Sometimes", "Yes")
    ),
    SMOKING(
        key = "smoking",
        title = "Smoking",
        subtitleHint = "Cigarette & tobacco preference",
        options = listOf("No", "Sometimes", "Yes")
    ),
    MARIJUANA(
        key = "marijuana",
        title = "Marijuana",
        subtitleHint = "Cannabis preference",
        options = listOf("No", "Sometimes", "Yes")
    ),
    DRINKING(
        key = "drinking",
        title = "Drinking",
        subtitleHint = "Alcohol preference",
        options = listOf("No", "Sometimes", "Yes")
    ),
    POLITICS(
        key = "politics",
        title = "Politics",
        subtitleHint = "Political perspective preference",
        options = listOf(
            "Liberal",
            "Moderate",
            "Conservative",
            "Not political",
            "Other"
        )
    ),
    EDUCATION(
        key = "education",
        title = "Education",
        subtitleHint = "Education background preference",
        options = listOf(
            "High school",
            "Undergrad",
            "Postgrad"
        )
    )
}

@Keep
@IgnoreExtraProperties
data class PreferenceCategoryFilter(
    val selectedValues: List<String> = emptyList(),
    val dealbreaker: Boolean = false
) {
    fun summaryText(): String =
        if (selectedValues.isEmpty()) "Open to all" else selectedValues.joinToString(", ")

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "selectedValues" to selectedValues
            .map { it.trim().take(60) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(10),
        "dealbreaker" to dealbreaker
    )
}

@Keep
@IgnoreExtraProperties
data class DatingPreferences(
    val heightOpenToAll: Boolean = true,
    val heightMinCm: Int = DEFAULT_MIN_HEIGHT_CM,
    val heightMaxCm: Int = DEFAULT_MAX_HEIGHT_CM,
    val heightDealbreaker: Boolean = false,
    val datingIntentions: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val children: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val familyPlans: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val drugs: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val smoking: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val marijuana: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val drinking: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val politics: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val education: PreferenceCategoryFilter = PreferenceCategoryFilter()
) {
    companion object {
        const val DEFAULT_MIN_HEIGHT_CM = 140
        const val DEFAULT_MAX_HEIGHT_CM = 215

        fun formatHeightFeetInches(cm: Int): String {
            val clamped = cm.coerceIn(DEFAULT_MIN_HEIGHT_CM, DEFAULT_MAX_HEIGHT_CM)
            val totalInches = (clamped / 2.54).roundToInt()
            val feet = totalInches / 12
            val inches = totalInches % 12
            return "$feet'$inches\""
        }

        fun matchesEducationPreference(candidateEducation: String, selectedTiers: List<String>): Boolean {
            if (selectedTiers.isEmpty()) return true
            val raw = candidateEducation.trim().lowercase()
            if (raw.isEmpty()) return true
            val resolvedTier = when {
                raw.contains("postgrad") || raw.contains("master") || raw.contains("msc") ||
                    raw.contains("ma ") || raw.contains("mba") || raw.contains("phd") ||
                    raw.contains("doctor") || raw.contains("dclin") || raw.contains("md") ||
                    raw.contains("jd") || raw.contains("llm") -> "Postgrad"
                raw.contains("undergrad") || raw.contains("bachelor") || raw.contains("bsc") ||
                    raw.contains("ba ") || raw.contains("ba,") || raw.contains("bfa") ||
                    raw.contains("beng") || raw.contains("llb") || raw.contains("degree") ||
                    raw.contains("university") || raw.contains("college") -> "Undergrad"
                raw.contains("high school") || raw.contains("secondary") || raw.contains("a-level") ||
                    raw.contains("ged") || raw.contains("diploma") -> "High school"
                else -> raw
            }
            return selectedTiers.any { tier ->
                tier.equals(resolvedTier, ignoreCase = true) ||
                    raw.contains(tier.lowercase())
            }
        }
    }

    fun filterFor(category: DatingPreferenceCategory): PreferenceCategoryFilter = when (category) {
        DatingPreferenceCategory.HEIGHT -> PreferenceCategoryFilter(
            selectedValues = if (heightOpenToAll) emptyList() else listOf(heightSummary()),
            dealbreaker = heightDealbreaker
        )
        DatingPreferenceCategory.DATING_INTENTIONS -> datingIntentions
        DatingPreferenceCategory.CHILDREN -> children
        DatingPreferenceCategory.FAMILY_PLANS -> familyPlans
        DatingPreferenceCategory.DRUGS -> drugs
        DatingPreferenceCategory.SMOKING -> smoking
        DatingPreferenceCategory.MARIJUANA -> marijuana
        DatingPreferenceCategory.DRINKING -> drinking
        DatingPreferenceCategory.POLITICS -> politics
        DatingPreferenceCategory.EDUCATION -> education
    }

    fun isDealbreaker(category: DatingPreferenceCategory): Boolean = when (category) {
        DatingPreferenceCategory.HEIGHT -> heightDealbreaker
        else -> filterFor(category).dealbreaker
    }

    fun summaryFor(category: DatingPreferenceCategory): String = when (category) {
        DatingPreferenceCategory.HEIGHT -> heightSummary()
        else -> filterFor(category).summaryText()
    }

    fun heightSummary(): String {
        if (heightOpenToAll) return "Open to all"
        val min = heightMinCm.coerceIn(DEFAULT_MIN_HEIGHT_CM, DEFAULT_MAX_HEIGHT_CM)
        val max = heightMaxCm.coerceIn(min, DEFAULT_MAX_HEIGHT_CM)
        return "${formatHeightFeetInches(min)} – ${formatHeightFeetInches(max)} ($min–$max cm)"
    }

    fun withDealbreakerToggled(category: DatingPreferenceCategory): DatingPreferences = when (category) {
        DatingPreferenceCategory.HEIGHT -> copy(heightDealbreaker = !heightDealbreaker)
        DatingPreferenceCategory.DATING_INTENTIONS -> copy(datingIntentions = datingIntentions.copy(dealbreaker = !datingIntentions.dealbreaker))
        DatingPreferenceCategory.CHILDREN -> copy(children = children.copy(dealbreaker = !children.dealbreaker))
        DatingPreferenceCategory.FAMILY_PLANS -> copy(familyPlans = familyPlans.copy(dealbreaker = !familyPlans.dealbreaker))
        DatingPreferenceCategory.DRUGS -> copy(drugs = drugs.copy(dealbreaker = !drugs.dealbreaker))
        DatingPreferenceCategory.SMOKING -> copy(smoking = smoking.copy(dealbreaker = !smoking.dealbreaker))
        DatingPreferenceCategory.MARIJUANA -> copy(marijuana = marijuana.copy(dealbreaker = !marijuana.dealbreaker))
        DatingPreferenceCategory.DRINKING -> copy(drinking = drinking.copy(dealbreaker = !drinking.dealbreaker))
        DatingPreferenceCategory.POLITICS -> copy(politics = politics.copy(dealbreaker = !politics.dealbreaker))
        DatingPreferenceCategory.EDUCATION -> copy(education = education.copy(dealbreaker = !education.dealbreaker))
    }

    fun withCategoryUpdated(
        category: DatingPreferenceCategory,
        selectedValues: List<String>,
        dealbreaker: Boolean
    ): DatingPreferences {
        val cleanValues = selectedValues.map { it.trim().take(60) }.filter { it.isNotEmpty() }.distinct()
        val updatedFilter = PreferenceCategoryFilter(selectedValues = cleanValues, dealbreaker = dealbreaker)
        return when (category) {
            DatingPreferenceCategory.HEIGHT -> this
            DatingPreferenceCategory.DATING_INTENTIONS -> copy(datingIntentions = updatedFilter)
            DatingPreferenceCategory.CHILDREN -> copy(children = updatedFilter)
            DatingPreferenceCategory.FAMILY_PLANS -> copy(familyPlans = updatedFilter)
            DatingPreferenceCategory.DRUGS -> copy(drugs = updatedFilter)
            DatingPreferenceCategory.SMOKING -> copy(smoking = updatedFilter)
            DatingPreferenceCategory.MARIJUANA -> copy(marijuana = updatedFilter)
            DatingPreferenceCategory.DRINKING -> copy(drinking = updatedFilter)
            DatingPreferenceCategory.POLITICS -> copy(politics = updatedFilter)
            DatingPreferenceCategory.EDUCATION -> copy(education = updatedFilter)
        }
    }

    fun withHeightUpdated(
        openToAll: Boolean,
        minCm: Int,
        maxCm: Int,
        dealbreaker: Boolean
    ): DatingPreferences {
        val clampedMin = minCm.coerceIn(DEFAULT_MIN_HEIGHT_CM, DEFAULT_MAX_HEIGHT_CM)
        val clampedMax = maxCm.coerceIn(clampedMin, DEFAULT_MAX_HEIGHT_CM)
        return copy(
            heightOpenToAll = openToAll,
            heightMinCm = if (openToAll) DEFAULT_MIN_HEIGHT_CM else clampedMin,
            heightMaxCm = if (openToAll) DEFAULT_MAX_HEIGHT_CM else clampedMax,
            heightDealbreaker = dealbreaker
        )
    }

    fun configuredCount(): Int {
        var count = if (!heightOpenToAll || heightDealbreaker) 1 else 0
        listOf(
            datingIntentions,
            children,
            familyPlans,
            drugs,
            smoking,
            marijuana,
            drinking,
            politics,
            education
        ).forEach { filter ->
            if (filter.selectedValues.isNotEmpty() || filter.dealbreaker) {
                count += 1
            }
        }
        return count
    }

    fun dealbreakerCount(): Int = DatingPreferenceCategory.entries.count { isDealbreaker(it) }

    fun compactSummaryLabel(): String {
        val configured = configuredCount()
        val dealbreakers = dealbreakerCount()
        return when {
            configured == 0 -> "Open to all • All flexible"
            dealbreakers > 0 -> "$configured set • $dealbreakers dealbreaker${if (dealbreakers == 1) "" else "s"}"
            else -> "$configured set • All flexible"
        }
    }

    fun toFirestoreMap(): Map<String, Any> {
        val clampedMin = heightMinCm.coerceIn(DEFAULT_MIN_HEIGHT_CM, DEFAULT_MAX_HEIGHT_CM)
        val clampedMax = heightMaxCm.coerceIn(clampedMin, DEFAULT_MAX_HEIGHT_CM)
        return mapOf(
            "heightOpenToAll" to heightOpenToAll,
            "heightMinCm" to clampedMin,
            "heightMaxCm" to clampedMax,
            "heightDealbreaker" to heightDealbreaker,
            "datingIntentions" to datingIntentions.toFirestoreMap(),
            "children" to children.toFirestoreMap(),
            "familyPlans" to familyPlans.toFirestoreMap(),
            "drugs" to drugs.toFirestoreMap(),
            "smoking" to smoking.toFirestoreMap(),
            "marijuana" to marijuana.toFirestoreMap(),
            "drinking" to drinking.toFirestoreMap(),
            "politics" to politics.toFirestoreMap(),
            "education" to education.toFirestoreMap()
        )
    }
}
