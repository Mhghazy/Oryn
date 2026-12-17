package com.example.domain

import com.example.domain.matching.BinaryPartition
import com.example.domain.matching.BipartiteCompatibilityGraph
import com.example.domain.matching.BipartiteCohortMatcher
import com.example.domain.matching.BipartiteGraphBuilder
import com.example.domain.matching.DeterministicDiscoveryRanker
import com.example.domain.matching.DimensionId
import com.example.domain.matching.GenderPartitioner
import com.example.domain.matching.HallFeasibilityReport
import com.example.domain.matching.MatchingAlgorithm
import com.example.domain.matching.MatchingParticipant
import com.example.domain.matching.MatchingResult
import com.example.domain.matching.MutualEligibilityEvaluator
import com.example.domain.matching.MutualEligibilityResult
import com.example.domain.matching.MutualMatchStatus
import com.example.domain.matching.PaginatedDiscoveryResult
import com.example.domain.matching.PairwiseScoreCache
import com.example.domain.matching.RankedDiscoveryItem
import com.example.domain.matching.ReciprocalCompatibilityScorer
import com.example.domain.matching.ReciprocalScoreResult
import com.example.domain.matching.ScoringConfiguration
import com.example.domain.matching.ontology.CanonicalResolutionResult
import com.example.domain.matching.ontology.ConceptCategory
import com.example.domain.matching.ontology.ReligiousOntologyRegistry
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender

data class CompatibilityEvaluation(
    val scorePercent: Int,
    val reasons: List<String>,
    val scoreExact: Double = scorePercent.toDouble(),
    val maleToFemaleScore: Double = scorePercent.toDouble(),
    val femaleToMaleScore: Double = scorePercent.toDouble(),
    val scoringVersion: String = "oryn.marriage.v4",
    val religionScore: Int = 0,
    val branchScore: Int = 0,
    val schoolScore: Int = 0,
    val beliefScore: Int = 0,
    val practiceScore: Int = 0,
    val familyExpectationScore: Int = 0,
    val relationshipGoalScore: Int = 0,
    val semanticSimilarityScore: Int = 0,
    val nationalityScore: Int = 0,
    val geoHierarchyScore: Int = 0,
    val languageScore: Int = 0,
    val dataCompletenessScore: Int = 100,
    val ontologyVersion: String = ReligiousOntologyRegistry.defaultRegistry.version,
    val explanationText: String = "",
    val dimensionBreakdown: Map<DimensionId, Double> = emptyMap(),
    val mutualStatus: MutualMatchStatus = MutualMatchStatus.ONE_WAY_ELIGIBLE
)

/**
 * Facade delegating ORYN matching, strict M <-> W bipartitioning,
 * MH-SMA multilingual religious ontology scoring,
 * mutual fail-closed eligibility gating, reciprocal scoring,
 * and Hall's Marriage Theorem cohort optimization to [com.example.domain.matching].
 */
object OrynCompatibilityEngine {

    fun normalizeGender(rawGender: String): String =
        GenderPartitioner.normalizeGender(rawGender)

    fun genderMatch(genderA: String, genderB: String): Int =
        if (GenderPartitioner.isStrictOppositeBinary(genderA, genderB)) 1 else 0

    fun genderMatch(profileA: DiscoveryProfile, profileB: DiscoveryProfile): Int =
        genderMatch(profileA.gender, profileB.gender)

    fun resolveTargetGenders(profile: DiscoveryProfile): List<String> =
        GenderPartitioner.resolveBinaryPreferences(profile.interestedIn, profile.gender)
            .map { GenderPartitioner.partitionLabel(it) }

    fun resolveWorldviewConcept(
        rawInput: String,
        expectedCategory: ConceptCategory? = null,
        parentContextId: String? = null
    ): CanonicalResolutionResult =
        ReligiousOntologyRegistry.defaultRegistry.resolve(
            rawInput = rawInput,
            expectedCategory = expectedCategory,
            parentContextId = parentContextId
        )

    fun invalidateScoresForUser(userId: String) {
        if (userId.isNotBlank()) {
            PairwiseScoreCache.shared.invalidateForUser(userId)
        }
    }

    fun invalidateAllCachedScores() {
        PairwiseScoreCache.shared.invalidateAll()
    }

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
        isSynthetic: Boolean = profile.isSynthetic || profile.userId.startsWith("syn_"),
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
        config: ScoringConfiguration = ScoringConfiguration(),
        likedByCandidateUids: Set<String> = emptySet(),
        mutualMatchedUids: Set<String> = emptySet()
    ): List<DiscoveryProfile> = DeterministicDiscoveryRanker.rankCandidates(
        account = account,
        myProfile = myProfile,
        candidates = candidates,
        excludedUids = excludedUids,
        partnerAccounts = partnerAccounts,
        config = config,
        likedByCandidateUids = likedByCandidateUids,
        mutualMatchedUids = mutualMatchedUids
    ).map { it.profile }

    fun filterAndRankDetailed(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        candidates: List<DiscoveryProfile>,
        excludedUids: Set<String> = emptySet(),
        partnerAccounts: Map<String, UserAccount> = emptyMap(),
        config: ScoringConfiguration = ScoringConfiguration(),
        likedByCandidateUids: Set<String> = emptySet(),
        mutualMatchedUids: Set<String> = emptySet()
    ): List<RankedDiscoveryItem> = DeterministicDiscoveryRanker.rankCandidates(
        account = account,
        myProfile = myProfile,
        candidates = candidates,
        excludedUids = excludedUids,
        partnerAccounts = partnerAccounts,
        config = config,
        likedByCandidateUids = likedByCandidateUids,
        mutualMatchedUids = mutualMatchedUids
    )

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
    ): PaginatedDiscoveryResult = DeterministicDiscoveryRanker.rankPage(
        account = account,
        myProfile = myProfile,
        candidates = candidates,
        page = page,
        pageSize = pageSize,
        excludedUids = excludedUids,
        partnerAccounts = partnerAccounts,
        config = config,
        likedByCandidateUids = likedByCandidateUids,
        mutualMatchedUids = mutualMatchedUids
    )

    fun evaluate(
        account: UserAccount,
        myProfile: DiscoveryProfile,
        candidate: DiscoveryProfile,
        partnerAccount: UserAccount? = null,
        config: ScoringConfiguration = ScoringConfiguration(),
        isMutualMatch: Boolean = false,
        likedByCandidate: Boolean = false
    ): CompatibilityEvaluation {
        val effectiveConfig = config.withUserWeights(account.scoringWeights)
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
            ReciprocalCompatibilityScorer.scoreReciprocal(seeker, partner, effectiveConfig)
        } else {
            ReciprocalCompatibilityScorer.scoreReciprocal(partner, seeker, effectiveConfig)
        }
        val status = when {
            isMutualMatch -> MutualMatchStatus.MUTUAL_MATCH
            partnerAccount != null && MutualEligibilityEvaluator.evaluateMutual(
                man = if (partA == BinaryPartition.MAN) seeker else partner,
                woman = if (partA == BinaryPartition.WOMAN) seeker else partner,
                policy = effectiveConfig.eligibilityPolicy
            ).eligible -> MutualMatchStatus.RECIPROCAL_COMPATIBLE
            likedByCandidate -> MutualMatchStatus.RECIPROCAL_COMPATIBLE
            else -> MutualMatchStatus.ONE_WAY_ELIGIBLE
        }
        return CompatibilityEvaluation(
            scorePercent = reciprocal.scorePercent,
            reasons = reciprocal.reasons,
            scoreExact = reciprocal.score,
            maleToFemaleScore = reciprocal.maleToFemaleScore,
            femaleToMaleScore = reciprocal.femaleToMaleScore,
            scoringVersion = reciprocal.scoringVersion,
            religionScore = reciprocal.religionScore,
            branchScore = reciprocal.branchScore,
            schoolScore = reciprocal.schoolScore,
            beliefScore = reciprocal.beliefScore,
            practiceScore = reciprocal.practiceScore,
            familyExpectationScore = reciprocal.familyExpectationScore,
            relationshipGoalScore = reciprocal.relationshipGoalScore,
            semanticSimilarityScore = reciprocal.semanticSimilarityScore,
            nationalityScore = reciprocal.nationalityScore,
            geoHierarchyScore = reciprocal.geoHierarchyScore,
            languageScore = reciprocal.languageScore,
            dataCompletenessScore = reciprocal.dataCompletenessScore,
            ontologyVersion = reciprocal.ontologyVersion,
            explanationText = reciprocal.explanationText,
            dimensionBreakdown = reciprocal.dimensionBreakdown,
            mutualStatus = status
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

fun RankedDiscoveryItem.toCompatibilityEvaluation(): CompatibilityEvaluation {
    val r = reciprocalScore
    return CompatibilityEvaluation(
        scorePercent = scorePercent,
        reasons = reasons,
        scoreExact = r?.score ?: edgeScore,
        maleToFemaleScore = r?.maleToFemaleScore ?: scorePercent.toDouble(),
        femaleToMaleScore = r?.femaleToMaleScore ?: scorePercent.toDouble(),
        scoringVersion = r?.scoringVersion ?: "oryn.marriage.v4",
        religionScore = r?.religionScore ?: 0,
        branchScore = r?.branchScore ?: 0,
        schoolScore = r?.schoolScore ?: 0,
        beliefScore = r?.beliefScore ?: 0,
        practiceScore = r?.practiceScore ?: 0,
        familyExpectationScore = r?.familyExpectationScore ?: 0,
        relationshipGoalScore = r?.relationshipGoalScore ?: 0,
        semanticSimilarityScore = r?.semanticSimilarityScore ?: 0,
        nationalityScore = r?.nationalityScore ?: 0,
        geoHierarchyScore = r?.geoHierarchyScore ?: 0,
        languageScore = r?.languageScore ?: 0,
        dataCompletenessScore = r?.dataCompletenessScore ?: 100,
        ontologyVersion = r?.ontologyVersion ?: "oryn.ontology.v1",
        explanationText = explanationText.ifBlank { r?.explanationText.orEmpty() },
        dimensionBreakdown = r?.dimensionBreakdown.orEmpty(),
        mutualStatus = mutualStatus
    )
}
