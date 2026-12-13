package com.example.domain.matching

import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import kotlin.math.ceil

/**
 * Deterministic single-user discovery ranking & cursor/offset pagination.
 * Executes Stage 1 (gender bipartition), Stage 2 (strict fail-closed eligibility),
 * Stage 3-4 (MH-SMA + deterministic weighted scoring), and Stage 5 (one-way vs reciprocal vs mutual status).
 */
object DeterministicDiscoveryRanker {

    fun rankCandidates(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        candidates: List<DiscoveryProfile>,
        excludedUids: Set<String> = emptySet(),
        partnerAccounts: Map<String, UserAccount> = emptyMap(),
        config: ScoringConfiguration = ScoringConfiguration(),
        likedByCandidateUids: Set<String> = emptySet(),
        mutualMatchedUids: Set<String> = emptySet()
    ): List<RankedDiscoveryItem> {
        val seeker = MatchingParticipant.from(
            account = account,
            profile = myProfile,
            isSynthetic = myProfile.isSynthetic || myProfile.userId.startsWith("syn_"),
            likedByUids = likedByCandidateUids
        )
        val seekerPart = GenderPartitioner.parseBinaryPartition(seeker.gender) ?: return emptyList()

        val effectiveConfig = config.withUserWeights(account.scoringWeights)
        val ranked = mutableListOf<RankedDiscoveryItem>()
        for (candidateProfile in candidates.distinctBy { it.userId }) {
            val candidateIsSynthetic = candidateProfile.isSynthetic || candidateProfile.userId.startsWith("syn_")
            val partnerAccount = partnerAccounts[candidateProfile.userId]
            val candidate = if (partnerAccount != null) {
                MatchingParticipant.from(
                    account = partnerAccount,
                    profile = candidateProfile,
                    isSynthetic = candidateIsSynthetic,
                    likedByUids = if (candidateProfile.userId in likedByCandidateUids) setOf(seeker.userId) else emptySet()
                )
            } else {
                // Public profile projection when partner's private users/{uid} doc is owner-locked.
                // Mandatory seeker-to-candidate rules remain fail-closed; reverse checks evaluate public attributes only.
                MatchingParticipant.from(
                    account = UserAccount(
                        userId = candidateProfile.userId,
                        minAge = 18L,
                        maxAge = 99L,
                        maxDistanceKm = 50000L,
                        reachMode = "worldwide",
                        openToAllTraditions = true,
                        latitude = candidateProfile.latitude,
                        longitude = candidateProfile.longitude
                    ),
                    profile = candidateProfile,
                    isSynthetic = candidateIsSynthetic,
                    likedByUids = if (candidateProfile.userId in likedByCandidateUids) setOf(seeker.userId) else emptySet()
                )
            }

            val candPart = GenderPartitioner.parseBinaryPartition(candidate.gender) ?: continue
            if (candPart == seekerPart) continue

            val eligibility = if (partnerAccount != null) {
                MutualEligibilityEvaluator.evaluateMutual(
                    man = if (seekerPart == BinaryPartition.MAN) seeker else candidate,
                    woman = if (seekerPart == BinaryPartition.WOMAN) seeker else candidate,
                    policy = effectiveConfig.eligibilityPolicy,
                    externalExcludedByMan = if (seekerPart == BinaryPartition.MAN) excludedUids else emptySet(),
                    externalExcludedByWoman = if (seekerPart == BinaryPartition.WOMAN) excludedUids else emptySet()
                )
            } else {
                val forward = MutualEligibilityEvaluator.evaluateDirectional(
                    seeker = seeker,
                    candidate = candidate,
                    policy = effectiveConfig.eligibilityPolicy,
                    externalExcludedUids = excludedUids
                )
                val reversePublic = MutualEligibilityEvaluator.evaluateDirectional(
                    seeker = candidate,
                    candidate = seeker,
                    policy = effectiveConfig.eligibilityPolicy.copy(
                        enforceMutualAgeRange = false,
                        enforceMutualDistanceReach = false,
                        enforceMutualFaithFilters = false,
                        enforceVerifiedMemberGate = false,
                        enforceDatingPreferenceDealbreakers = false,
                        enforceRejectedReligiousFilters = false,
                        enforceSameReligionBranchSchool = false,
                        enforceRequiredBeliefsAndPractices = false,
                        enforceMarriageIntentionConstraint = false,
                        enforceHijabPreference = false,
                        enforceNationalityAndGeoFilters = false,
                        enforceLanguageFilters = false,
                        enforceMaritalAndChildrenFilters = false
                    ),
                    externalExcludedUids = emptySet()
                )
                MutualEligibilityResult(
                    eligible = forward.eligible && reversePublic.eligible,
                    manToWoman = if (seekerPart == BinaryPartition.MAN) forward else reversePublic,
                    womanToMan = if (seekerPart == BinaryPartition.WOMAN) forward else reversePublic,
                    combinedFailures = (forward.failureReasons + reversePublic.failureReasons).distinct()
                )
            }

            if (!eligibility.eligible) continue

            val man = if (seekerPart == BinaryPartition.MAN) seeker else candidate
            val woman = if (seekerPart == BinaryPartition.WOMAN) seeker else candidate
            val scoreResult = ReciprocalCompatibilityScorer.scoreReciprocal(man, woman, effectiveConfig)

            val candidateToSeekerEligible = if (seekerPart == BinaryPartition.MAN) {
                eligibility.womanToMan.eligible
            } else {
                eligibility.manToWoman.eligible
            }
            val seekerToCandidateEligible = if (seekerPart == BinaryPartition.MAN) {
                eligibility.manToWoman.eligible
            } else {
                eligibility.womanToMan.eligible
            }
            val mutualVerified = partnerAccount != null && eligibility.eligible
            val mutualStatus = when {
                candidateProfile.userId in mutualMatchedUids -> MutualMatchStatus.MUTUAL_MATCH
                mutualVerified -> MutualMatchStatus.RECIPROCAL_COMPATIBLE
                candidateProfile.userId in likedByCandidateUids -> MutualMatchStatus.RECIPROCAL_COMPATIBLE
                else -> MutualMatchStatus.ONE_WAY_ELIGIBLE
            }

            ranked += RankedDiscoveryItem(
                profile = candidateProfile,
                edgeScore = scoreResult.score,
                scorePercent = scoreResult.scorePercent,
                distanceKm = seeker.distanceKmTo(candidate),
                reasons = scoreResult.reasons,
                explanationText = scoreResult.explanationText,
                reciprocalScore = scoreResult,
                mutualStatus = mutualStatus,
                seekerToCandidateEligible = seekerToCandidateEligible,
                candidateToSeekerEligible = candidateToSeekerEligible,
                mutualPreferencesVerified = mutualVerified
            )
        }

        val comparator = if (seeker.priorityOrder == "global_first") {
            compareByDescending<RankedDiscoveryItem> { it.edgeScore }
                .thenBy { it.distanceKm }
                .thenBy { it.profile.userId }
        } else {
            compareByDescending<RankedDiscoveryItem> { it.scorePercent }
                .thenByDescending { it.edgeScore }
                .thenBy { it.distanceKm }
                .thenBy { it.profile.userId }
        }

        return ranked.sortedWith(comparator)
    }

    fun rankPage(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        candidates: List<DiscoveryProfile>,
        page: Int,
        pageSize: Int,
        excludedUids: Set<String> = emptySet(),
        partnerAccounts: Map<String, UserAccount> = emptyMap(),
        config: ScoringConfiguration = ScoringConfiguration(),
        likedByCandidateUids: Set<String> = emptySet(),
        mutualMatchedUids: Set<String> = emptySet()
    ): PaginatedDiscoveryResult {
        require(page >= 0) { "page must be >= 0" }
        require(pageSize > 0) { "pageSize must be > 0" }

        val fullRanked = rankCandidates(
            account = account,
            myProfile = myProfile,
            candidates = candidates,
            excludedUids = excludedUids,
            partnerAccounts = partnerAccounts,
            config = config,
            likedByCandidateUids = likedByCandidateUids,
            mutualMatchedUids = mutualMatchedUids
        )
        val total = fullRanked.size
        val totalPages = if (total == 0) 0 else ceil(total.toDouble() / pageSize.toDouble()).toInt()
        val fromIndex = (page * pageSize).coerceAtMost(total)
        val toIndex = ((page + 1) * pageSize).coerceAtMost(total)

        return PaginatedDiscoveryResult(
            page = page,
            pageSize = pageSize,
            totalEligibleCount = total,
            totalPages = totalPages,
            items = fullRanked.subList(fromIndex, toIndex)
        )
    }
}
