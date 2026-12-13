package com.example.domain.model

import androidx.annotation.Keep
import com.example.domain.catalog.OrynFaithCatalog
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlin.math.roundToInt

enum class DatingPreferenceCategory(
    val key: String,
    val title: String,
    val subtitleHint: String,
    val options: List<String>
) {
    MARRIAGE_INTENTIONS(
        key = "datingIntentions",
        title = "Marriage Intention",
        subtitleHint = "Choose preferred marriage timelines & readiness",
        options = OrynFaithCatalog.marriageIntentionOptions
    ),
    HIJAB_PREFERENCE(
        key = "preferredHijabStatus",
        title = "Hijab Preference",
        subtitleHint = "Required hijab status when viewing female profiles",
        options = listOf(
            OrynFaithCatalog.HIJAB_STATUS_HIJAB,
            OrynFaithCatalog.HIJAB_STATUS_NO_HIJAB
        )
    ),
    MARITAL_STATUS(
        key = "maritalStatus",
        title = "Marital Status",
        subtitleHint = "Preferred partner marital history",
        options = OrynFaithCatalog.maritalStatusOptions
    ),
    CHILDREN(
        key = "children",
        title = "Has Children",
        subtitleHint = "Whether candidate currently has children",
        options = listOf("No", "Yes")
    ),
    FAMILY_PLANS(
        key = "familyPlans",
        title = "Family Plans",
        subtitleHint = "Future family aspirations",
        options = listOf(
            "Want children",
            "Open to children",
            "Don't want children",
            "Not sure yet"
        )
    ),
    HEIGHT(
        key = "height",
        title = "Height",
        subtitleHint = "Choose your preferred height range",
        options = emptyList()
    ),
    SMOKING(
        key = "smoking",
        title = "Smoking",
        subtitleHint = "Cigarette & tobacco preference",
        options = listOf("No", "Sometimes", "Yes")
    ),
    DRINKING(
        key = "drinking",
        title = "Drinking",
        subtitleHint = "Alcohol preference",
        options = listOf("No", "Sometimes", "Yes")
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
    );

    companion object {
        // Alias preserved for existing callers referencing DATING_INTENTIONS
        val DATING_INTENTIONS: DatingPreferenceCategory
            get() = MARRIAGE_INTENTIONS
    }
}

@Keep
@IgnoreExtraProperties
data class PreferenceCategoryFilter(
    val selectedValues: List<String> = emptyList(),
    val dealbreaker: Boolean = false
) {
    fun summaryText(): String =
        if (selectedValues.isEmpty()) "No Preference" else selectedValues.joinToString(", ")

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
    val preferredHijabStatus: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val maritalStatus: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val children: PreferenceCategoryFilter = PreferenceCategoryFilter(),
    val willingToMarryWithChildren: PreferenceCategoryFilter = PreferenceCategoryFilter(),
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

        private val casualExcludedTokens = setOf(
            "short-term fun",
            "short-term, open to long",
            "figuring out my dating goals",
            "casual",
            "hookup",
            "hookups",
            "short term"
        )

        fun isMarriageOnlyIntention(rawIntention: String): Boolean {
            val clean = rawIntention.trim().lowercase()
            if (clean.isEmpty()) return false
            if (clean in casualExcludedTokens || clean.contains("short-term") || clean.contains("short term") ||
                clean.contains("casual") || clean.contains("hookup") || clean.contains("figuring out")
            ) {
                return false
            }
            return true
        }

        fun normalizeChildrenStatusLabel(raw: String): String {
            val clean = raw.trim().lowercase()
            return when {
                clean.isEmpty() -> ""
                clean == "yes" || clean == "have children" || clean == "has children" -> "Yes"
                clean == "no" || clean == "don't have children" || clean == "no children" -> "No"
                else -> raw.trim()
            }
        }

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
            if (raw.isEmpty()) return false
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
        DatingPreferenceCategory.MARRIAGE_INTENTIONS -> datingIntentions
        DatingPreferenceCategory.HIJAB_PREFERENCE -> preferredHijabStatus
        DatingPreferenceCategory.MARITAL_STATUS -> maritalStatus
        DatingPreferenceCategory.CHILDREN -> children
        DatingPreferenceCategory.FAMILY_PLANS -> familyPlans
        DatingPreferenceCategory.SMOKING -> smoking
        DatingPreferenceCategory.DRINKING -> drinking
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
        if (heightOpenToAll) return "No Preference"
        val min = heightMinCm.coerceIn(DEFAULT_MIN_HEIGHT_CM, DEFAULT_MAX_HEIGHT_CM)
        val max = heightMaxCm.coerceIn(min, DEFAULT_MAX_HEIGHT_CM)
        return "${formatHeightFeetInches(min)} – ${formatHeightFeetInches(max)} ($min–$max cm)"
    }

    fun withDealbreakerToggled(category: DatingPreferenceCategory): DatingPreferences = when (category) {
        DatingPreferenceCategory.HEIGHT -> copy(heightDealbreaker = !heightDealbreaker)
        DatingPreferenceCategory.MARRIAGE_INTENTIONS -> copy(datingIntentions = datingIntentions.copy(dealbreaker = !datingIntentions.dealbreaker))
        DatingPreferenceCategory.HIJAB_PREFERENCE -> copy(preferredHijabStatus = preferredHijabStatus.copy(dealbreaker = !preferredHijabStatus.dealbreaker))
        DatingPreferenceCategory.MARITAL_STATUS -> copy(maritalStatus = maritalStatus.copy(dealbreaker = !maritalStatus.dealbreaker))
        DatingPreferenceCategory.CHILDREN -> copy(children = children.copy(dealbreaker = !children.dealbreaker))
        DatingPreferenceCategory.FAMILY_PLANS -> copy(familyPlans = familyPlans.copy(dealbreaker = !familyPlans.dealbreaker))
        DatingPreferenceCategory.SMOKING -> copy(smoking = smoking.copy(dealbreaker = !smoking.dealbreaker))
        DatingPreferenceCategory.DRINKING -> copy(drinking = drinking.copy(dealbreaker = !drinking.dealbreaker))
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
            DatingPreferenceCategory.MARRIAGE_INTENTIONS -> copy(datingIntentions = updatedFilter)
            DatingPreferenceCategory.HIJAB_PREFERENCE -> copy(preferredHijabStatus = updatedFilter)
            DatingPreferenceCategory.MARITAL_STATUS -> copy(maritalStatus = updatedFilter)
            DatingPreferenceCategory.CHILDREN -> copy(children = updatedFilter)
            DatingPreferenceCategory.FAMILY_PLANS -> copy(familyPlans = updatedFilter)
            DatingPreferenceCategory.SMOKING -> copy(smoking = updatedFilter)
            DatingPreferenceCategory.DRINKING -> copy(drinking = updatedFilter)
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
            preferredHijabStatus,
            maritalStatus,
            children,
            familyPlans,
            smoking,
            drinking,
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
            configured == 0 -> "No preference set • All flexible"
            dealbreakers > 0 -> "$configured set • $dealbreakers mandatory"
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
            "preferredHijabStatus" to preferredHijabStatus.toFirestoreMap(),
            "maritalStatus" to maritalStatus.toFirestoreMap(),
            "children" to children.toFirestoreMap(),
            "willingToMarryWithChildren" to willingToMarryWithChildren.toFirestoreMap(),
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
