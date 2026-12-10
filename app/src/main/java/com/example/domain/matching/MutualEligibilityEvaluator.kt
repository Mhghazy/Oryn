package com.example.domain.matching

import com.example.domain.matching.ontology.ConceptCategory
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.matching.semantic.MultilingualNormalizer

/**
 * Evaluates mandatory reciprocal eligibility before any compatibility score is computed.
 * Eligible(m, w) = EligibleFromPerspective(m, w) AND EligibleFromPerspective(w, m).
 *
 * Uses canonical religious concept IDs from [ReligiousOntologyRegistry] so Arabic, English,
 * transliteration, and Arabizi labels resolve to the exact same constraint checks.
 */
object MutualEligibilityEvaluator {

    fun evaluateDirectional(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant,
        policy: EligibilityPolicy = EligibilityPolicy(),
        externalExcludedUids: Set<String> = emptySet(),
        ontology: ReligiousOntologyRegistry = ReligiousOntologyRegistry.defaultRegistry
    ): DirectionalEligibility {
        val reasons = mutableListOf<EligibilityFailureReason>()

        if (seeker.userId.isNotBlank() && seeker.userId == candidate.userId) {
            reasons += EligibilityFailureReason.SELF_MATCH
        }

        val seekerPart = GenderPartitioner.parseBinaryPartition(seeker.gender)
        val candidatePart = GenderPartitioner.parseBinaryPartition(candidate.gender)
        if (seekerPart == null || candidatePart == null) {
            reasons += EligibilityFailureReason.INVALID_OR_NON_BINARY_GENDER
        } else {
            if (policy.enforceSamePartitionRejection && seekerPart == candidatePart) {
                reasons += EligibilityFailureReason.SAME_PARTITION_FORBIDDEN
            }
            if (policy.requireMutualGenderPreference) {
                val allowedTargets = GenderPartitioner.resolveBinaryPreferences(seeker.interestedIn, seeker.gender)
                if (candidatePart !in allowedTargets) {
                    reasons += EligibilityFailureReason.GENDER_PREFERENCE_MISMATCH
                }
            }
        }

        if (policy.enforceDiscoverableAndActive) {
            if (!candidate.discoverable) {
                reasons += EligibilityFailureReason.NOT_DISCOVERABLE
            }
            if (seeker.sanctuaryBreak || candidate.sanctuaryBreak) {
                reasons += EligibilityFailureReason.ACCOUNT_PAUSED
            }
            if (candidate.discreetMode &&
                seeker.userId !in candidate.likedByUids &&
                candidate.userId !in seeker.likedByUids
            ) {
                reasons += EligibilityFailureReason.DISCREET_VISIBILITY_LOCKED
            }
        }

        if (policy.enforceSafetyBlocks) {
            if (candidate.userId in seeker.blockedUids || seeker.userId in candidate.blockedUids) {
                reasons += EligibilityFailureReason.SAFETY_BLOCKED
            }
            if (candidate.userId in seeker.passedUids || candidate.userId in externalExcludedUids) {
                reasons += EligibilityFailureReason.USER_PASSED_OR_EXCLUDED
            }
        }

        if (policy.enforceVerifiedMemberGate && seeker.verifiedMembersOnly) {
            if (!candidate.isGenuineVerifiedMember()) {
                reasons += EligibilityFailureReason.VERIFICATION_REQUIRED_REJECTS_SYNTHETIC_OR_UNVERIFIED
            }
        }

        if (policy.minCompletenessThreshold > 0.0) {
            if (candidate.profileCompletenessRatio() < policy.minCompletenessThreshold) {
                reasons += EligibilityFailureReason.BELOW_COMPLETENESS_THRESHOLD
            }
        }

        if (policy.enforceMutualAgeRange) {
            if (candidate.age !in seeker.minAge..seeker.maxAge) {
                reasons += EligibilityFailureReason.AGE_OUT_OF_RANGE
            }
        }

        if (policy.enforceMutualDistanceReach) {
            val distKm = seeker.distanceKmTo(candidate)
            val withinReach = when (seeker.reachMode) {
                "worldwide" -> true
                "regional" -> distKm <= seeker.maxDistanceKm.coerceAtLeast(160)
                else -> distKm <= seeker.maxDistanceKm
            }
            if (!withinReach) {
                reasons += EligibilityFailureReason.DISTANCE_EXCEEDED
            }
        }

        val seekerRelId = seeker.resolvedReligionConceptId(ontology)
        val seekerBrId = seeker.resolvedBranchConceptId(ontology)
        val seekerSchId = seeker.resolvedSchoolConceptId(ontology)

        val candRelId = candidate.resolvedReligionConceptId(ontology)
        val candBrId = candidate.resolvedBranchConceptId(ontology)
        val candSchId = candidate.resolvedSchoolConceptId(ontology)

        val candRelUnknown = isUnknownOrMissing(candidate.faith, candRelId, ontology)
        val candBranchUnknown = isUnknownOrMissing(candidate.faithBranch, candBrId, ontology)
        val candSchoolUnknown = isUnknownOrMissing(candidate.schoolOfThought, candSchId, ontology)

        if (policy.enforceRejectedReligiousFilters) {
            if (seeker.rejectedTraditions.isNotEmpty() && !candRelUnknown &&
                matchesAnyConceptOrAlias(candidate.faith, candRelId, seeker.rejectedTraditions, ConceptCategory.RELIGION, ontology)
            ) {
                reasons += EligibilityFailureReason.REJECTED_TRADITION
            }
            if (seeker.rejectedBranches.isNotEmpty() && !candBranchUnknown &&
                matchesAnyConceptOrAlias(candidate.faithBranch, candBrId, seeker.rejectedBranches, ConceptCategory.BRANCH, ontology, candRelId)
            ) {
                reasons += EligibilityFailureReason.REJECTED_BRANCH
            }
            if (seeker.rejectedSchools.isNotEmpty() && !candSchoolUnknown &&
                matchesAnyConceptOrAlias(candidate.schoolOfThought, candSchId, seeker.rejectedSchools, ConceptCategory.SCHOOL, ontology, candBrId)
            ) {
                reasons += EligibilityFailureReason.REJECTED_SCHOOL
            }
        }

        if (policy.enforceSameReligionBranchSchool) {
            if (seeker.requireSameReligion) {
                val mismatch = if (candRelUnknown) {
                    !seeker.acceptUnknownReligiousDetails
                } else {
                    !conceptsEquivalent(seeker.faith, seekerRelId, candidate.faith, candRelId)
                }
                if (mismatch) reasons += EligibilityFailureReason.SAME_RELIGION_REQUIRED
            }
            if (seeker.requireSameBranch) {
                val mismatch = if (candBranchUnknown) {
                    !seeker.acceptUnknownReligiousDetails
                } else {
                    !conceptsEquivalent(seeker.faithBranch, seekerBrId, candidate.faithBranch, candBrId)
                }
                if (mismatch) reasons += EligibilityFailureReason.SAME_BRANCH_REQUIRED
            }
            if (seeker.requireSameSchool) {
                val mismatch = if (candSchoolUnknown) {
                    !seeker.acceptUnknownReligiousDetails
                } else {
                    val primaryEq = conceptsEquivalent(seeker.schoolOfThought, seekerSchId, candidate.schoolOfThought, candSchId)
                    val secondaryEq = seekerSchId != null && seekerSchId in candidate.secondarySchoolIds
                    !primaryEq && !secondaryEq
                }
                if (mismatch) reasons += EligibilityFailureReason.SAME_SCHOOL_REQUIRED
            }
        }

        if (policy.enforceMutualFaithFilters && !seeker.openToAllTraditions) {
            if (seeker.acceptedTraditions.isNotEmpty()) {
                val ok = if (candRelUnknown) {
                    seeker.acceptUnknownReligiousDetails
                } else {
                    matchesAnyConceptOrAlias(candidate.faith, candRelId, seeker.acceptedTraditions, ConceptCategory.RELIGION, ontology)
                }
                if (!ok) reasons += EligibilityFailureReason.TRADITION_FILTER_MISMATCH
            }
            if (seeker.acceptedBranches.isNotEmpty()) {
                val ok = if (candBranchUnknown) {
                    seeker.acceptUnknownReligiousDetails
                } else {
                    matchesAnyConceptOrAlias(candidate.faithBranch, candBrId, seeker.acceptedBranches, ConceptCategory.BRANCH, ontology, candRelId)
                }
                if (!ok) reasons += EligibilityFailureReason.BRANCH_FILTER_MISMATCH
            }
            if (seeker.acceptedSchools.isNotEmpty()) {
                val ok = if (candSchoolUnknown) {
                    seeker.acceptUnknownReligiousDetails
                } else {
                    matchesAnyConceptOrAlias(candidate.schoolOfThought, candSchId, seeker.acceptedSchools, ConceptCategory.SCHOOL, ontology, candBrId) ||
                        candidate.secondarySchoolIds.any { secId -> secId in seeker.acceptedSchools }
                }
                if (!ok) reasons += EligibilityFailureReason.SCHOOL_FILTER_MISMATCH
            }
        }

        if (policy.enforceRequiredBeliefsAndPractices) {
            if (seeker.requiredBeliefs.isNotEmpty()) {
                val candBeliefTokens = (candidate.beliefs + setOfNotNull(candidate.faith, candidate.faithBranch))
                    .map { MultilingualNormalizer.normalize(it) }.toSet()
                val missing = seeker.requiredBeliefs.any { req ->
                    val reqNorm = MultilingualNormalizer.normalize(req)
                    val reqId = ontology.resolve(req, expectedCategory = ConceptCategory.BELIEF).resolvedConceptId
                    val hasDirect = candBeliefTokens.any { it == reqNorm || it.contains(reqNorm) }
                    val hasId = reqId != null && candidate.beliefs.any {
                        it == reqId || ontology.resolve(it, ConceptCategory.BELIEF).resolvedConceptId == reqId
                    }
                    !hasDirect && !hasId
                }
                if (missing) reasons += EligibilityFailureReason.REQUIRED_BELIEF_MISSING
            }
            if (seeker.requiredPractices.isNotEmpty()) {
                val candPracticeCorpus = (candidate.religiousPractices + listOf(
                    candidate.practiceLevel, candidate.dietaryLiving, candidate.reflectionHabit
                )).map { MultilingualNormalizer.normalize(it) }.filter { it.isNotBlank() }
                val missing = seeker.requiredPractices.any { req ->
                    val reqNorm = MultilingualNormalizer.normalize(req)
                    val reqId = ontology.resolve(req, expectedCategory = ConceptCategory.PRACTICE).resolvedConceptId
                    val hasDirect = candPracticeCorpus.any { it == reqNorm || it.contains(reqNorm) }
                    val hasId = reqId != null && candidate.religiousPractices.any {
                        it == reqId || ontology.resolve(it, ConceptCategory.PRACTICE).resolvedConceptId == reqId
                    }
                    !hasDirect && !hasId
                }
                if (missing) reasons += EligibilityFailureReason.REQUIRED_PRACTICE_MISSING
            }
        }

        if (policy.enforceMarriageIntentionConstraint && seeker.acceptedMarriageIntentions.isNotEmpty()) {
            val candIntention = candidate.marriageIntention.ifBlank { candidate.datingIntentions }
            if (candIntention.isBlank()) {
                if (!seeker.acceptUnknownReligiousDetails) {
                    reasons += EligibilityFailureReason.MARRIAGE_INTENTION_MISMATCH
                }
            } else {
                val normCand = MultilingualNormalizer.normalize(candIntention)
                val matched = seeker.acceptedMarriageIntentions.any {
                    MultilingualNormalizer.normalize(it) == normCand
                }
                if (!matched) {
                    reasons += EligibilityFailureReason.MARRIAGE_INTENTION_MISMATCH
                }
            }
        }

        if (policy.enforceLifeChapterDealbreaker) {
            val conflict = when {
                seeker.acceptedLifeChapters.isNotEmpty() ->
                    seeker.acceptedLifeChapters.none { it.equals(candidate.maritalStatus, ignoreCase = true) }
                seeker.maritalStatus.isNotBlank() && candidate.maritalStatus.isNotBlank() ->
                    !seeker.maritalStatus.equals(candidate.maritalStatus, ignoreCase = true)
                else -> false
            }
            if (conflict) {
                reasons += EligibilityFailureReason.LIFE_CHAPTER_DEALBREAKER
            }
        }

        if (policy.enforceDatingPreferenceDealbreakers) {
            val prefs = seeker.datingPreferences
            if (!prefs.heightOpenToAll && prefs.heightDealbreaker && candidate.heightCm > 0) {
                val minCm = prefs.heightMinCm.coerceIn(
                    com.example.domain.model.DatingPreferences.DEFAULT_MIN_HEIGHT_CM,
                    com.example.domain.model.DatingPreferences.DEFAULT_MAX_HEIGHT_CM
                )
                val maxCm = prefs.heightMaxCm.coerceIn(
                    minCm,
                    com.example.domain.model.DatingPreferences.DEFAULT_MAX_HEIGHT_CM
                )
                if (candidate.heightCm !in minCm..maxCm) {
                    reasons += EligibilityFailureReason.HEIGHT_DEALBREAKER_MISMATCH
                }
            }
            if (prefs.datingIntentions.dealbreaker &&
                prefs.datingIntentions.selectedValues.isNotEmpty() &&
                candidate.datingIntentions.isNotBlank() &&
                prefs.datingIntentions.selectedValues.none { it.equals(candidate.datingIntentions, ignoreCase = true) }
            ) {
                reasons += EligibilityFailureReason.DATING_INTENTIONS_DEALBREAKER_MISMATCH
            }
            if (prefs.children.dealbreaker &&
                prefs.children.selectedValues.isNotEmpty() &&
                candidate.childrenStatus.isNotBlank() &&
                prefs.children.selectedValues.none { it.equals(candidate.childrenStatus, ignoreCase = true) }
            ) {
                reasons += EligibilityFailureReason.CHILDREN_DEALBREAKER_MISMATCH
            }
            if (prefs.familyPlans.dealbreaker &&
                prefs.familyPlans.selectedValues.isNotEmpty() &&
                candidate.familyPlans.isNotBlank() &&
                prefs.familyPlans.selectedValues.none { it.equals(candidate.familyPlans, ignoreCase = true) }
            ) {
                reasons += EligibilityFailureReason.FAMILY_PLANS_DEALBREAKER_MISMATCH
            }
            val substanceChecks = listOf(
                prefs.drugs to candidate.drugs,
                prefs.smoking to candidate.smoking,
                prefs.marijuana to candidate.marijuana,
                prefs.drinking to candidate.drinking
            )
            if (substanceChecks.any { (filter, candidateValue) ->
                    filter.dealbreaker &&
                        filter.selectedValues.isNotEmpty() &&
                        candidateValue.isNotBlank() &&
                        filter.selectedValues.none { it.equals(candidateValue, ignoreCase = true) }
                }
            ) {
                reasons += EligibilityFailureReason.LIFESTYLE_SUBSTANCE_DEALBREAKER_MISMATCH
            }
            if (prefs.politics.dealbreaker &&
                prefs.politics.selectedValues.isNotEmpty() &&
                candidate.politics.isNotBlank() &&
                prefs.politics.selectedValues.none { it.equals(candidate.politics, ignoreCase = true) }
            ) {
                reasons += EligibilityFailureReason.POLITICS_DEALBREAKER_MISMATCH
            }
            if (prefs.education.dealbreaker && prefs.education.selectedValues.isNotEmpty() && candidate.education.isNotBlank()) {
                if (!com.example.domain.model.DatingPreferences.matchesEducationPreference(
                        candidate.education,
                        prefs.education.selectedValues
                    )
                ) {
                    reasons += EligibilityFailureReason.EDUCATION_DEALBREAKER_MISMATCH
                }
            }
        }

        val distinctReasons = reasons.distinct()
        return DirectionalEligibility(
            eligible = distinctReasons.isEmpty(),
            failureReasons = distinctReasons
        )
    }

    fun evaluateMutual(
        man: MatchingParticipant,
        woman: MatchingParticipant,
        policy: EligibilityPolicy = EligibilityPolicy(),
        externalExcludedByMan: Set<String> = emptySet(),
        externalExcludedByWoman: Set<String> = emptySet(),
        ontology: ReligiousOntologyRegistry = ReligiousOntologyRegistry.defaultRegistry
    ): MutualEligibilityResult {
        val mToW = evaluateDirectional(man, woman, policy, externalExcludedByMan, ontology)
        val wToM = evaluateDirectional(woman, man, policy, externalExcludedByWoman, ontology)
        val combined = (mToW.failureReasons + wToM.failureReasons).distinct()
        return MutualEligibilityResult(
            eligible = mToW.eligible && wToM.eligible,
            manToWoman = mToW,
            womanToMan = wToM,
            combinedFailures = combined
        )
    }

    private fun isUnknownOrMissing(
        rawValue: String,
        resolvedConceptId: String?,
        ontology: ReligiousOntologyRegistry
    ): Boolean {
        if (rawValue.isBlank()) return true
        if (resolvedConceptId != null && ontology.getConcept(resolvedConceptId)?.isUnknownOrUnspecified == true) {
            return true
        }
        val norm = MultilingualNormalizer.normalize(rawValue)
        return norm in setOf("unknown", "not specified", "no particular school", "prefer not to say", "n/a", "none")
    }

    private fun conceptsEquivalent(
        rawA: String,
        idA: String?,
        rawB: String,
        idB: String?
    ): Boolean {
        if (!idA.isNullOrBlank() && !idB.isNullOrBlank()) return idA == idB
        val normA = MultilingualNormalizer.normalizeArabiziAndTransliteration(rawA)
        val normB = MultilingualNormalizer.normalizeArabiziAndTransliteration(rawB)
        return normA.isNotBlank() && normA == normB
    }

    private fun matchesAnyConceptOrAlias(
        candidateRaw: String,
        candidateConceptId: String?,
        allowedSet: Set<String>,
        category: ConceptCategory,
        ontology: ReligiousOntologyRegistry,
        parentContextId: String? = null
    ): Boolean {
        val candNorm = MultilingualNormalizer.normalizeArabiziAndTransliteration(candidateRaw)
        for (rule in allowedSet) {
            if (rule.equals(candidateRaw, ignoreCase = true)) return true
            if (!candidateConceptId.isNullOrBlank() && rule == candidateConceptId) return true
            val ruleNorm = MultilingualNormalizer.normalizeArabiziAndTransliteration(rule)
            if (ruleNorm.isNotBlank() && ruleNorm == candNorm) return true
            val resolvedRuleId = ontology.resolve(rule, expectedCategory = category, parentContextId = parentContextId).resolvedConceptId
            if (resolvedRuleId != null && resolvedRuleId == candidateConceptId) return true
        }
        return false
    }
}
