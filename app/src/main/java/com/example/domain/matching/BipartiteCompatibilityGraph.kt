package com.example.domain.matching

/**
 * Constructs G = (M ∪ W, E) from immutable participant snapshots.
 * Invariant:
 *  - Every vertex is exclusively in M (Men) or W (Women).
 *  - No M <-> M or W <-> W edge ever exists.
 *  - An edge (m, w) exists iff MutualEligibilityEvaluator.evaluateMutual(m, w) == true.
 *  - Ineligible pairs are never scored.
 */
object BipartiteGraphBuilder {

    fun build(
        participants: List<MatchingParticipant>,
        config: ScoringConfiguration = ScoringConfiguration(),
        externalExcludedByUid: Map<String, Set<String>> = emptyMap()
    ): BipartiteCompatibilityGraph {
        // Freeze defensive snapshot list before partitioning & graph construction.
        val snapshot = participants.map { it.copy() }
        val partitioned = GenderPartitioner.partition(snapshot)

        val edgeComparator = compareByDescending<CompatibilityEdge> { it.score }
            .thenBy { it.distanceKm }
            .thenBy { it.manId }
            .thenBy { it.womanId }

        val edges = mutableListOf<CompatibilityEdge>()
        val rejectedDiagnostics = linkedMapOf<Pair<String, String>, List<EligibilityFailureReason>>()

        for (man in partitioned.men) {
            val manExclusions = externalExcludedByUid[man.userId].orEmpty()
            for (woman in partitioned.women) {
                val womanExclusions = externalExcludedByUid[woman.userId].orEmpty()
                val eligibility = MutualEligibilityEvaluator.evaluateMutual(
                    man = man,
                    woman = woman,
                    policy = config.eligibilityPolicy,
                    externalExcludedByMan = manExclusions,
                    externalExcludedByWoman = womanExclusions
                )
                if (!eligibility.eligible) {
                    rejectedDiagnostics[man.userId to woman.userId] = eligibility.combinedFailures
                    continue
                }
                val reciprocal = ReciprocalCompatibilityScorer.scoreReciprocal(man, woman, config)
                edges += CompatibilityEdge(
                    manId = man.userId,
                    womanId = woman.userId,
                    score = reciprocal.score,
                    scorePercent = reciprocal.scorePercent,
                    maleToFemaleScore = reciprocal.maleToFemaleScore,
                    femaleToMaleScore = reciprocal.femaleToMaleScore,
                    distanceKm = man.distanceKmTo(woman),
                    reasons = reciprocal.reasons,
                    scoringVersion = reciprocal.scoringVersion,
                    explanationText = reciprocal.explanationText
                )
            }
        }

        val sortedEdges = edges.sortedWith(edgeComparator)
        val adjacencyByMan = sortedEdges.groupBy { it.manId }
        val adjacencyByWoman = sortedEdges.groupBy { it.womanId }

        return BipartiteCompatibilityGraph(
            men = partitioned.men,
            women = partitioned.women,
            edges = sortedEdges,
            adjacencyByMan = adjacencyByMan,
            adjacencyByWoman = adjacencyByWoman,
            rejectedPairsDiagnostics = rejectedDiagnostics,
            excludedParticipants = partitioned.excludedParticipants,
            configuration = config
        )
    }
}
