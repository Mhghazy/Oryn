package com.example.domain.matching

/**
 * Evaluates mandatory reciprocal eligibility before any compatibility score is computed.
 * Eligible(m, w) = EligibleFromPerspective(m, w) AND EligibleFromPerspective(w, m).
 */
object MutualEligibilityEvaluator {

    fun evaluateDirectional(
        seeker: MatchingParticipant,
        candidate: MatchingParticipant,
        policy: EligibilityPolicy = EligibilityPolicy(),
        externalExcludedUids: Set<String> = emptySet()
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

        if (policy.enforceMutualFaithFilters && !seeker.openToAllTraditions) {
            if (seeker.acceptedTraditions.isNotEmpty() &&
                seeker.acceptedTraditions.none { it.equals(candidate.faith, ignoreCase = true) }
            ) {
                reasons += EligibilityFailureReason.TRADITION_FILTER_MISMATCH
            }
            if (seeker.acceptedBranches.isNotEmpty() &&
                seeker.acceptedBranches.none { it.equals(candidate.faithBranch, ignoreCase = true) }
            ) {
                reasons += EligibilityFailureReason.BRANCH_FILTER_MISMATCH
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
        externalExcludedByWoman: Set<String> = emptySet()
    ): MutualEligibilityResult {
        val mToW = evaluateDirectional(man, woman, policy, externalExcludedByMan)
        val wToM = evaluateDirectional(woman, man, policy, externalExcludedByWoman)
        val combined = (mToW.failureReasons + wToM.failureReasons).distinct()
        return MutualEligibilityResult(
            eligible = mToW.eligible && wToM.eligible,
            manToWoman = mToW,
            womanToMan = wToM,
            combinedFailures = combined
        )
    }
}
