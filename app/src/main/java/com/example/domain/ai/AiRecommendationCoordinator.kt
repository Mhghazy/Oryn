package com.example.domain.ai

import com.example.domain.CompatibilityEvaluation
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.matching.RankedDiscoveryItem
import com.example.domain.matching.ontology.ConceptCategory
import com.example.domain.model.DatingPreferenceCategory
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount

/**
 * Deterministic grounding & safety coordinator separating LLM NLU from ORYN's
 * strict eligibility, gender partition, and compatibility scoring engine.
 *
 * The LLM NEVER invents candidate profiles or overrides safety/gender/dealbreaker
 * constraints. All recommendations originate strictly from [eligiblePool] via
 * [OrynCompatibilityEngine].
 */
object AiRecommendationCoordinator {

    fun mergeMemoryWithExtraction(
        existing: AiProfileMemory,
        update: ExtractedPreferenceUpdate,
        ownerUid: String
    ): AiProfileMemory {
        fun mergeList(base: List<String>, delta: List<String>, maxItems: Int): List<String> =
            (base + delta.map { it.trim() }.filter { it.isNotEmpty() })
                .distinctBy { it.lowercase() }
                .take(maxItems)

        val mergedTraits = existing.structuredTraits.toMutableMap().apply {
            update.structuredTraits.forEach { (k, v) ->
                if (k.isNotBlank() && v.preference.isNotBlank()) {
                    put(k.trim().take(48), v)
                }
            }
        }

        return existing.copy(
            userId = existing.userId.ifBlank { ownerUid },
            personalityPreferences = mergeList(existing.personalityPreferences, update.personalityPreferences, 20),
            relationshipGoals = mergeList(existing.relationshipGoals, update.relationshipGoals, 15),
            lifestylePreferences = mergeList(existing.lifestylePreferences, update.lifestylePreferences, 20),
            religiousPreferences = mergeList(existing.religiousPreferences, update.religiousPreferences, 20),
            languagePreferences = mergeList(existing.languagePreferences, update.languagePreferences, 10),
            preferredPartnerTraits = mergeList(existing.preferredPartnerTraits, update.preferredPartnerTraits, 20),
            dealBreakers = mergeList(existing.dealBreakers, update.dealBreakers, 20),
            flexiblePreferences = mergeList(existing.flexiblePreferences, update.flexiblePreferences, 20),
            conversationInsights = mergeList(existing.conversationInsights, update.conversationInsights, 20),
            structuredTraits = mergedTraits
        )
    }

    /**
     * Applies ONLY user-approved preference deltas onto [UserAccount], resolving
     * multilingual religious mentions through [OrynCompatibilityEngine.resolveWorldviewConcept].
     */
    fun applyUpdateToAccount(
        account: UserAccount,
        update: ExtractedPreferenceUpdate
    ): UserAccount {
        var next = account

        val minAge = update.proposedMinAge?.toLong()?.coerceIn(18L, 99L)
        val maxAge = update.proposedMaxAge?.toLong()?.coerceIn(minAge ?: account.minAge, 99L)
        if (minAge != null || maxAge != null) {
            val resolvedMin = minAge ?: account.minAge
            val resolvedMax = (maxAge ?: account.maxAge).coerceAtLeast(resolvedMin)
            next = next.copy(minAge = resolvedMin, maxAge = resolvedMax)
        }

        val maxDistance = update.proposedMaxDistanceKm?.toLong()?.coerceIn(5L, 500L)
        if (maxDistance != null) {
            next = next.copy(
                maxDistanceKm = maxDistance,
                distanceMiles = (maxDistance * 0.621371).toInt().coerceIn(3, 315)
            )
        }

        if (update.proposedAcceptedTraditions.isNotEmpty()) {
            val canonicalTraditions = update.proposedAcceptedTraditions.mapNotNull { raw ->
                OrynCompatibilityEngine.resolveWorldviewConcept(raw, ConceptCategory.RELIGION)
                    .canonicalLabel
                    ?.takeIf { it.isNotBlank() }
                    ?: raw.trim().takeIf { it.isNotEmpty() }
            }
            if (canonicalTraditions.isNotEmpty()) {
                next = next.copy(
                    acceptedTraditions = (next.acceptedTraditions + canonicalTraditions).distinct(),
                    openToAllTraditions = false
                )
            }
        }

        if (update.proposedAcceptedBranches.isNotEmpty()) {
            val canonicalBranches = update.proposedAcceptedBranches.mapNotNull { raw ->
                OrynCompatibilityEngine.resolveWorldviewConcept(raw, ConceptCategory.BRANCH)
                    .canonicalLabel
                    ?.takeIf { it.isNotBlank() }
                    ?: raw.trim().takeIf { it.isNotEmpty() }
            }
            if (canonicalBranches.isNotEmpty()) {
                next = next.copy(
                    acceptedBranches = (next.acceptedBranches + canonicalBranches).distinct()
                )
            }
        }

        if (update.proposedAcceptedSchools.isNotEmpty()) {
            val canonicalSchools = update.proposedAcceptedSchools.mapNotNull { raw ->
                OrynCompatibilityEngine.resolveWorldviewConcept(raw, ConceptCategory.SCHOOL)
                    .canonicalLabel
                    ?.takeIf { it.isNotBlank() }
                    ?: raw.trim().takeIf { it.isNotEmpty() }
            }
            if (canonicalSchools.isNotEmpty()) {
                next = next.copy(
                    acceptedSchools = (next.acceptedSchools + canonicalSchools).distinct()
                )
            }
        }

        if (update.proposedRequireSameReligion != null) {
            next = next.copy(requireSameReligion = update.proposedRequireSameReligion)
        }
        if (update.proposedRequireSameBranch != null) {
            next = next.copy(requireSameBranch = update.proposedRequireSameBranch)
        }

        if (update.proposedDatingIntentions.isNotEmpty()) {
            val currentPrefs = next.datingPreferences
            val currentInt = currentPrefs.datingIntentions.selectedValues
            val mergedInt = (currentInt + update.proposedDatingIntentions).distinct().take(6)
            next = next.copy(
                acceptedMarriageIntentions = (next.acceptedMarriageIntentions + update.proposedDatingIntentions).distinct(),
                datingPreferences = currentPrefs.withCategoryUpdated(
                    category = DatingPreferenceCategory.DATING_INTENTIONS,
                    selectedValues = mergedInt,
                    dealbreaker = currentPrefs.datingIntentions.dealbreaker
                )
            )
        }

        val hasNonSmoking = update.dealBreakers.any {
            it.contains("smoke", ignoreCase = true) ||
                it.contains("smoking", ignoreCase = true) ||
                it.contains("تدخين") ||
                it.contains("سجاير")
        }
        if (hasNonSmoking) {
            next = next.copy(
                datingPreferences = next.datingPreferences.withCategoryUpdated(
                    category = DatingPreferenceCategory.SMOKING,
                    selectedValues = listOf("No"),
                    dealbreaker = true
                )
            )
        }

        return next
    }

    /**
     * Ranks ONLY eligible candidates via [OrynCompatibilityEngine.filterAndRankDetailed].
     * Applies conversational preference context safely as soft re-ranking among already-eligible
     * partners without ever violating binary gender partition or safety exclusions.
     */
    fun computeGroundedCandidates(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        rawPool: List<DiscoveryProfile>,
        memory: AiProfileMemory,
        transientRefinement: ExtractedPreferenceUpdate? = null,
        focusHint: String = "",
        maxCandidates: Int = 8
    ): List<RankedDiscoveryItem> {
        val previewAccount = if (transientRefinement != null && transientRefinement.hasAnyChanges()) {
            applyUpdateToAccount(account, transientRefinement)
        } else {
            account
        }
        val excluded = (account.passedUids + account.blockedUids + account.reportedUids).toSet()
        val strictlyEligible = OrynCompatibilityEngine.filterAndRankDetailed(
            account = previewAccount,
            myProfile = myProfile,
            candidates = rawPool,
            excludedUids = excluded
        )

        val desiredTokens = buildSet {
            memory.languagePreferences.forEach { add(it.lowercase()) }
            memory.preferredPartnerTraits.forEach { add(it.lowercase()) }
            memory.lifestylePreferences.forEach { add(it.lowercase()) }
            memory.religiousPreferences.forEach { add(it.lowercase()) }
            memory.relationshipGoals.forEach { add(it.lowercase()) }
            if (focusHint.isNotBlank()) {
                focusHint.lowercase().split(Regex("[\\s,.;:!?]+"))
                    .filter { it.length >= 3 }
                    .forEach { add(it) }
            }
        }

        if (desiredTokens.isEmpty()) return strictlyEligible.take(maxCandidates)

        return strictlyEligible.sortedByDescending { item ->
            val profileText = buildString {
                append(item.profile.faithHierarchyLabel()).append(' ')
                append(item.profile.practiceLevel).append(' ')
                append(item.profile.bio).append(' ')
                append(item.profile.promptAnswer).append(' ')
                append(item.profile.occupation).append(' ')
                append(item.profile.education).append(' ')
                append(item.profile.marriageIntention).append(' ')
                append(item.profile.datingIntentions).append(' ')
                append(item.profile.lifestyleTags.joinToString(" ")).append(' ')
                append(item.profile.languagePreferences.joinToString(" ")).append(' ')
                append(item.profile.beliefs.joinToString(" ")).append(' ')
                append(item.profile.religiousPractices.joinToString(" "))
            }.lowercase()

            val tokenHits = desiredTokens.count { token -> token in profileText }
            item.scorePercent + (tokenHits * 2).coerceAtMost(10)
        }.take(maxCandidates)
    }

    fun toCandidateBriefs(items: List<RankedDiscoveryItem>): List<GroundedCandidateBrief> =
        items.map { item ->
            val p = item.profile
            GroundedCandidateBrief(
                userId = p.userId,
                displayName = p.displayName,
                age = p.age.toInt(),
                cityName = p.cityName,
                faithHierarchy = p.faithHierarchyLabel(),
                practiceLevel = p.practiceLevel,
                marriageIntention = p.marriageIntention.ifBlank { p.datingIntentions },
                occupation = p.occupation,
                education = p.education,
                languages = p.languagePreferences,
                lifestyleTags = p.lifestyleTags,
                bioSnippet = p.bio.ifBlank { p.promptAnswer }.take(180),
                computedScorePercent = item.scorePercent,
                distanceKm = item.distanceKm,
                matchReasons = item.reasons
            )
        }

    /**
     * Ensures every recommendation card shown to the user originates strictly from
     * the pre-validated deterministic [rankedCandidates] list.
     */
    fun buildGroundedRecommendations(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        rankedCandidates: List<RankedDiscoveryItem>,
        explanationsByUid: Map<String, String>,
        maxCards: Int = 3
    ): List<AiMatchRecommendation> {
        return rankedCandidates.take(maxCards).map { ranked ->
            val eval: CompatibilityEvaluation = OrynCompatibilityEngine.evaluate(
                account = account,
                myProfile = myProfile,
                candidate = ranked.profile
            )
            val fallbackExplanation = buildString {
                append("${ranked.profile.displayName} (${ranked.profile.age}, ${ranked.profile.cityName}) ")
                append("scored ${ranked.scorePercent}% compatibility. ")
                if (ranked.reasons.isNotEmpty()) {
                    append(ranked.reasons.take(2).joinToString(" • "))
                } else if (eval.explanationText.isNotBlank()) {
                    append(eval.explanationText)
                }
            }
            val customExplanation = explanationsByUid[ranked.profile.userId]?.takeIf { it.isNotBlank() }
            AiMatchRecommendation(
                profile = ranked.profile,
                scorePercent = ranked.scorePercent,
                distanceKm = ranked.distanceKm,
                evaluation = eval,
                aiExplanation = customExplanation ?: fallbackExplanation
            )
        }
    }
}
