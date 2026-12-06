package com.example.domain

import com.example.domain.matching.BinaryPartition
import com.example.domain.matching.BipartiteCompatibilityGraph
import com.example.domain.matching.BipartiteCohortMatcher
import com.example.domain.matching.BipartiteGraphBuilder
import com.example.domain.matching.DeterministicDiscoveryRanker
import com.example.domain.matching.GenderPartitioner
import com.example.domain.matching.HallFeasibilityReport
import com.example.domain.matching.MatchingAlgorithm
import com.example.domain.matching.MatchingParticipant
import com.example.domain.matching.MatchingResult
import com.example.domain.matching.MutualEligibilityEvaluator
import com.example.domain.matching.MutualEligibilityResult
import com.example.domain.matching.PaginatedDiscoveryResult
import com.example.domain.matching.RankedDiscoveryItem
import com.example.domain.matching.ReciprocalCompatibilityScorer
import com.example.domain.matching.ReciprocalScoreResult
import com.example.domain.matching.ScoringConfiguration
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender

data class CompatibilityEvaluation(
    val scorePercent: Int,
    val reasons: List<String>,
    val scoreExact: Double = scorePercent.toDouble(),
    val maleToFemaleScore: Double = scorePercent.toDouble(),
    val femaleToMaleScore: Double = scorePercent.toDouble(),
    val scoringVersion: String = "oryn.bipartite.v2"
)

/**
 * Facade delegating ORYN matching, strict Man <-> Woman bipartitioning,
 * mutual eligibility gating, reciprocal scoring, and cohort optimization
 * to [com.example.domain.matching].
 */
object OrynCompatibilityEngine {

    fun normalizeGender(rawGender: String): String =
        GenderPartitioner.normalizeGender(rawGender)

    /**
     * Strict Bipartite Gender Rule:
     *   genderMatch(A, B) = 1  iff one member has explicit gender "Man"
     *                          and the other has explicit gender "Woman"
     *                     = 0  otherwise (same-gender, blank, Non-binary, etc.).
     */
    fun genderMatch(genderA: String, genderB: String): Int =
        if (GenderPartitioner.isStrictOppositeBinary(genderA, genderB)) 1 else 0

    fun genderMatch(profileA: DiscoveryProfile, profileB: DiscoveryProfile): Int =
        genderMatch(profileA.gender, profileB.gender)

    /**
     * Resolves a member's target binary gender preferences, falling back to
     * [defaultInterestedInForGender] when empty. Non-binary and "Everyone"
     * tokens are discarded so only explicit "Man" / "Woman" remain.
     */
    fun resolveTargetGenders(profile: DiscoveryProfile): List<String> =
        GenderPartitioner.resolveBinaryPreferences(profile.interestedIn, profile.gender)
            .map { GenderPartitioner.partitionLabel(it) }

    /**
     * Strict Reciprocal Binary Gate:
     *  - Both profiles must belong to opposite explicit binary partitions (Man vs Woman).
     *  - Seeker's resolved target preferences must include candidate's binary partition.
     *  - No "Everyone" bypass exists.
     */
    fun isGenderCompatible(
        myProfile: DiscoveryProfile,
        candidate: DiscoveryProfile
    ): Boolean {
        val seekerPart = GenderPartitioner.parseBinaryPartition(myProfile.gender) ?: return false
        val candidatePart = GenderPartitioner.parseBinaryPartition(candidate.gender) ?: return false
        if (seekerPart == candidatePart) return false
        val allowed = GenderPartitioner.resolveBinaryPreferences(myProfile.interestedIn, myProfile.gender)
        return candidatePart in allowed
    }

    fun isMutuallyGenderCompatible(
        profileA: DiscoveryProfile,
        profileB: DiscoveryProfile
    ): Boolean = isGenderCompatible(profileA, profileB) && isGenderCompatible(profileB, profileA)

    fun buildParticipant(
        account: UserAccount,
        profile: DiscoveryProfile,
        isSynthetic: Boolean = profile.userId.startsWith("syn_"),
        likedByUids: Set<String> = emptySet(),
        acceptedLifeChapters: Set<String> = emptySet()
    ): MatchingParticipant = MatchingParticipant.from(
        account = account,
        profile = profile,
        isSynthetic = isSynthetic,
        likedByUids = likedByUids,
        acceptedLifeChapters = acceptedLifeChapters
    )

    fun evaluateMutualEligibility(
        participantA: MatchingParticipant,
        participantB: MatchingParticipant,
        config: ScoringConfiguration = ScoringConfiguration()
    ): MutualEligibilityResult {
        val partA = GenderPartitioner.parseBinaryPartition(participantA.gender)
        val partB = GenderPartitioner.parseBinaryPartition(participantB.gender)
        return if (partA == BinaryPartition.MAN && partB == BinaryPartition.WOMAN) {
            MutualEligibilityEvaluator.evaluateMutual(participantA, participantB, config.eligibilityPolicy)
        } else {
            MutualEligibilityEvaluator.evaluateMutual(participantB, participantA, config.eligibilityPolicy)
        }
    }

    fun filterAndRank(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        candidates: List<DiscoveryProfile>,
        excludedUids: Set<String>,
        partnerAccounts: Map<String, UserAccount> = emptyMap(),
        config: ScoringConfiguration = ScoringConfiguration()
    ): List<DiscoveryProfile> = DeterministicDiscoveryRanker.rankCandidates(
        account = account,
        myProfile = myProfile,
        candidates = candidates,
        excludedUids = excludedUids,
        partnerAccounts = partnerAccounts,
        config = config
    ).map { it.profile }

    fun filterAndRankDetailed(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        candidates: List<DiscoveryProfile>,
        excludedUids: Set<String> = emptySet(),
        partnerAccounts: Map<String, UserAccount> = emptyMap(),
        config: ScoringConfiguration = ScoringConfiguration()
    ): List<RankedDiscoveryItem> = DeterministicDiscoveryRanker.rankCandidates(
        account = account,
        myProfile = myProfile,
        candidates = candidates,
        excludedUids = excludedUids,
        partnerAccounts = partnerAccounts,
        config = config
    )

    fun rankPage(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        candidates: List<DiscoveryProfile>,
        page: Int,
        pageSize: Int,
        excludedUids: Set<String> = emptySet(),
        partnerAccounts: Map<String, UserAccount> = emptyMap(),
        config: ScoringConfiguration = ScoringConfiguration()
    ): PaginatedDiscoveryResult = DeterministicDiscoveryRanker.rankPage(
        account = account,
        myProfile = myProfile,
        candidates = candidates,
        page = page,
        pageSize = pageSize,
        excludedUids = excludedUids,
        partnerAccounts = partnerAccounts,
        config = config
    )

    fun evaluate(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        candidate: DiscoveryProfile,
        partnerAccount: UserAccount? = null,
        config: ScoringConfiguration = ScoringConfiguration()
    ): CompatibilityEvaluation {
        val seeker = buildParticipant(account, myProfile)
        val partner = if (partnerAccount != null) {
            buildParticipant(partnerAccount, candidate)
        } else {
            buildParticipant(
                UserAccount(
                    userId = candidate.userId,
                    minAge = 18L,
                    maxAge = 99L,
                    maxDistanceKm = 50000L,
                    reachMode = "worldwide",
                    openToAllTraditions = true,
                    latitude = candidate.latitude,
                    longitude = candidate.longitude
                ),
                candidate
            )
        }
        val partA = GenderPartitioner.parseBinaryPartition(seeker.gender)
        val reciprocal: ReciprocalScoreResult = if (partA == BinaryPartition.MAN) {
            ReciprocalCompatibilityScorer.scoreReciprocal(seeker, partner, config)
        } else {
            ReciprocalCompatibilityScorer.scoreReciprocal(partner, seeker, config)
        }
        return CompatibilityEvaluation(
            scorePercent = reciprocal.scorePercent,
            reasons = reciprocal.reasons,
            scoreExact = reciprocal.score,
            maleToFemaleScore = reciprocal.maleToFemaleScore,
            femaleToMaleScore = reciprocal.femaleToMaleScore,
            scoringVersion = reciprocal.scoringVersion
        )
    }

    fun buildBipartiteGraph(
        participants: List<MatchingParticipant>,
        config: ScoringConfiguration = ScoringConfiguration(),
        externalExcludedByUid: Map<String, Set<String>> = emptyMap()
    ): BipartiteCompatibilityGraph = BipartiteGraphBuilder.build(
        participants = participants,
        config = config,
        externalExcludedByUid = externalExcludedByUid
    )

    fun matchCohort(
        graph: BipartiteCompatibilityGraph,
        algorithm: MatchingAlgorithm = MatchingAlgorithm.MAX_CARDINALITY_MAX_WEIGHT
    ): MatchingResult = BipartiteCohortMatcher.match(graph, algorithm)

    fun analyzeHallFeasibility(
        graph: BipartiteCompatibilityGraph
    ): HallFeasibilityReport = BipartiteCohortMatcher.analyzeHallFeasibility(graph)
}
