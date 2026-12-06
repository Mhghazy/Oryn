package com.example.domain.matching

import java.util.ArrayDeque
import kotlin.math.abs

/**
 * Cohort-level bipartite matching solver supporting:
 *  - Hopcroft-Karp Maximum-Cardinality Bipartite Matching O(E * sqrt(V))
 *  - Kuhn DFS Augmenting-Path Maximum-Cardinality Matching O(V * E)
 *  - Successive Shortest Augmenting Path (SPFA Min-Cost Max-Flow) Maximum-Weight Matching
 *  - Successive Shortest Augmenting Path Maximum-Cardinality Maximum-Weight Matching
 *  - Deterministic Greedy Baseline (benchmark comparison)
 *  - Constructive O(V + E) Hall Feasibility & Violator Witness Extractor
 */
object BipartiteCohortMatcher {

    private const val WEIGHT_EPS = 1e-9

    fun match(
        graph: BipartiteCompatibilityGraph,
        algorithm: MatchingAlgorithm = MatchingAlgorithm.MAX_CARDINALITY_MAX_WEIGHT
    ): MatchingResult {
        val startNanos = System.nanoTime()
        val mCount = graph.men.size
        val wCount = graph.women.size

        if (mCount == 0 || wCount == 0 || graph.edges.isEmpty()) {
            val emptyHall = HallFeasibilityReport(
                hallSatisfied = mCount == 0,
                maxMatchableMen = 0,
                totalMenCount = mCount,
                blockingWitnessSetM = graph.men.map { it.userId }.toSet(),
                blockingNeighborhoodW = emptySet()
            )
            return MatchingResult(
                algorithm = algorithm,
                matchedEdges = emptyList(),
                unmatchedMenIds = graph.men.map { it.userId },
                unmatchedWomenIds = graph.women.map { it.userId },
                totalMatchedPairs = 0,
                cardinalityUtilizationRatio = 0.0,
                totalCompatibilityScore = 0.0,
                averageCompatibilityScore = 0.0,
                hallReport = emptyHall,
                diagnostics = MatchingDiagnostics(
                    algorithm = algorithm,
                    menCount = mCount,
                    womenCount = wCount,
                    eligibleEdgeCount = graph.edges.size,
                    rejectedPairCount = graph.rejectedPairsDiagnostics.size,
                    excludedParticipantCount = graph.excludedParticipants.size,
                    augmentingPathsExplored = 0,
                    executionTimeNanos = System.nanoTime() - startNanos
                )
            )
        }

        val manIndex = graph.men.withIndex().associate { it.value.userId to it.index }
        val womanIndex = graph.women.withIndex().associate { it.value.userId to it.index }

        val (selectedEdges, augmentingSteps) = when (algorithm) {
            MatchingAlgorithm.HOPCROFT_KARP_MAX_CARDINALITY -> solveHopcroftKarp(graph, womanIndex)
            MatchingAlgorithm.KUHN_MAX_CARDINALITY -> solveKuhn(graph, womanIndex)
            MatchingAlgorithm.MAX_WEIGHT_BIPARTITE -> solveSuccessiveShortestPathMcmf(
                graph = graph,
                manIndex = manIndex,
                womanIndex = womanIndex,
                enforceMaxCardinality = false
            )
            MatchingAlgorithm.MAX_CARDINALITY_MAX_WEIGHT -> solveSuccessiveShortestPathMcmf(
                graph = graph,
                manIndex = manIndex,
                womanIndex = womanIndex,
                enforceMaxCardinality = true
            )
            MatchingAlgorithm.GREEDY_BASELINE -> solveGreedy(graph)
        }

        val matchedMen = selectedEdges.map { it.manId }.toSet()
        val matchedWomen = selectedEdges.map { it.womanId }.toSet()
        val unmatchedMen = graph.men.map { it.userId }.filterNot { it in matchedMen }
        val unmatchedWomen = graph.women.map { it.userId }.filterNot { it in matchedWomen }
        val maxPossible = minOf(mCount, wCount)
        val totalScore = ReciprocalCompatibilityAggregator.round2Unclamped(selectedEdges.sumOf { it.score })
        val avgScore = if (selectedEdges.isEmpty()) 0.0 else ReciprocalCompatibilityAggregator.round2(totalScore / selectedEdges.size)
        val hallReport = analyzeHallFeasibility(graph)

        return MatchingResult(
            algorithm = algorithm,
            matchedEdges = selectedEdges.sortedWith(compareBy({ it.manId }, { it.womanId })),
            unmatchedMenIds = unmatchedMen,
            unmatchedWomenIds = unmatchedWomen,
            totalMatchedPairs = selectedEdges.size,
            cardinalityUtilizationRatio = if (maxPossible == 0) 0.0 else ReciprocalCompatibilityAggregator.round2((selectedEdges.size.toDouble() / maxPossible.toDouble()) * 100.0) / 100.0,
            totalCompatibilityScore = totalScore,
            averageCompatibilityScore = avgScore,
            hallReport = hallReport,
            diagnostics = MatchingDiagnostics(
                algorithm = algorithm,
                menCount = mCount,
                womenCount = wCount,
                eligibleEdgeCount = graph.edges.size,
                rejectedPairCount = graph.rejectedPairsDiagnostics.size,
                excludedParticipantCount = graph.excludedParticipants.size,
                augmentingPathsExplored = augmentingSteps,
                executionTimeNanos = System.nanoTime() - startNanos
            )
        )
    }

    /**
     * Checks Hall's Marriage Condition on M: every S ⊆ M satisfies |N(S)| >= |S|.
     * Uses Hopcroft-Karp followed by alternating-path BFS from unmatched vertices in M
     * to construct a witness set S ⊆ M with |N(S)| < |S| in O(V + E) time (no 2^|M| enumeration).
     */
    fun analyzeHallFeasibility(graph: BipartiteCompatibilityGraph): HallFeasibilityReport {
        val mCount = graph.men.size
        val wCount = graph.women.size
        if (mCount == 0) {
            return HallFeasibilityReport(
                hallSatisfied = true,
                maxMatchableMen = 0,
                totalMenCount = 0,
                blockingWitnessSetM = emptySet(),
                blockingNeighborhoodW = emptySet()
            )
        }
        val manIndex = graph.men.withIndex().associate { it.value.userId to it.index }
        val womanIndex = graph.women.withIndex().associate { it.value.userId to it.index }

        val adj = Array(mCount) { IntArray(0) }
        for (m in 0 until mCount) {
            val manId = graph.men[m].userId
            adj[m] = graph.neighborsOfMan(manId).mapNotNull { womanIndex[it.womanId] }.toIntArray()
        }

        val pairM = IntArray(mCount) { -1 }
        val pairW = IntArray(wCount) { -1 }
        val dist = IntArray(mCount)
        runHopcroftKarpArrays(mCount, adj, pairM, pairW, dist)

        val matchedCount = pairM.count { it != -1 }
        if (matchedCount == mCount) {
            return HallFeasibilityReport(
                hallSatisfied = true,
                maxMatchableMen = matchedCount,
                totalMenCount = mCount,
                blockingWitnessSetM = emptySet(),
                blockingNeighborhoodW = emptySet()
            )
        }

        // Alternating-path BFS from all unmatched vertices in M constructs exact violator witness S ⊆ M.
        val visitedM = BooleanArray(mCount)
        val visitedW = BooleanArray(wCount)
        val queue = ArrayDeque<Int>()
        for (m in 0 until mCount) {
            if (pairM[m] == -1) {
                visitedM[m] = true
                queue.add(m)
            }
        }
        while (queue.isNotEmpty()) {
            val m = queue.removeFirst()
            for (w in adj[m]) {
                if (!visitedW[w]) {
                    visitedW[w] = true
                    val nextM = pairW[w]
                    if (nextM != -1 && !visitedM[nextM]) {
                        visitedM[nextM] = true
                        queue.add(nextM)
                    }
                }
            }
        }

        val witnessM = (0 until mCount).filter { visitedM[it] }.map { graph.men[it].userId }.toSet()
        val neighborhoodW = (0 until wCount).filter { visitedW[it] }.map { graph.women[it].userId }.toSet()

        return HallFeasibilityReport(
            hallSatisfied = false,
            maxMatchableMen = matchedCount,
            totalMenCount = mCount,
            blockingWitnessSetM = witnessM,
            blockingNeighborhoodW = neighborhoodW
        )
    }

    private fun solveGreedy(graph: BipartiteCompatibilityGraph): Pair<List<CompatibilityEdge>, Int> {
        val usedMen = mutableSetOf<String>()
        val usedWomen = mutableSetOf<String>()
        val matched = mutableListOf<CompatibilityEdge>()

        val sorted = graph.edges.sortedWith(
            compareByDescending<CompatibilityEdge> { it.score }
                .thenBy { it.distanceKm }
                .thenBy { it.manId }
                .thenBy { it.womanId }
        )
        for (edge in sorted) {
            if (edge.manId !in usedMen && edge.womanId !in usedWomen) {
                usedMen += edge.manId
                usedWomen += edge.womanId
                matched += edge
            }
        }
        return matched to sorted.size
    }

    private fun solveKuhn(
        graph: BipartiteCompatibilityGraph,
        womanIndex: Map<String, Int>
    ): Pair<List<CompatibilityEdge>, Int> {
        val mCount = graph.men.size
        val wCount = graph.women.size
        val adj = Array(mCount) { m ->
            graph.neighborsOfMan(graph.men[m].userId).mapNotNull { womanIndex[it.womanId] }.toIntArray()
        }
        val pairW = IntArray(wCount) { -1 }
        var steps = 0

        fun dfs(u: Int, visited: BooleanArray): Boolean {
            for (v in adj[u]) {
                if (visited[v]) continue
                visited[v] = true
                steps++
                if (pairW[v] == -1 || dfs(pairW[v], visited)) {
                    pairW[v] = u
                    return true
                }
            }
            return false
        }

        for (u in 0 until mCount) {
            dfs(u, BooleanArray(wCount))
        }

        val result = mutableListOf<CompatibilityEdge>()
        for (w in 0 until wCount) {
            val m = pairW[w]
            if (m != -1) {
                graph.edgeBetween(graph.men[m].userId, graph.women[w].userId)?.let { result += it }
            }
        }
        return result to steps
    }

    private fun solveHopcroftKarp(
        graph: BipartiteCompatibilityGraph,
        womanIndex: Map<String, Int>
    ): Pair<List<CompatibilityEdge>, Int> {
        val mCount = graph.men.size
        val wCount = graph.women.size
        val adj = Array(mCount) { m ->
            graph.neighborsOfMan(graph.men[m].userId).mapNotNull { womanIndex[it.womanId] }.toIntArray()
        }
        val pairM = IntArray(mCount) { -1 }
        val pairW = IntArray(wCount) { -1 }
        val dist = IntArray(mCount)
        val steps = runHopcroftKarpArrays(mCount, adj, pairM, pairW, dist)

        val result = mutableListOf<CompatibilityEdge>()
        for (m in 0 until mCount) {
            val w = pairM[m]
            if (w != -1) {
                graph.edgeBetween(graph.men[m].userId, graph.women[w].userId)?.let { result += it }
            }
        }
        return result to steps
    }

    private fun runHopcroftKarpArrays(
        mCount: Int,
        adj: Array<IntArray>,
        pairM: IntArray,
        pairW: IntArray,
        dist: IntArray
    ): Int {
        val inf = Int.MAX_VALUE / 4
        var steps = 0

        fun bfs(): Boolean {
            val queue = ArrayDeque<Int>()
            var foundAugmenting = false
            for (m in 0 until mCount) {
                if (pairM[m] == -1) {
                    dist[m] = 0
                    queue.add(m)
                } else {
                    dist[m] = inf
                }
            }
            while (queue.isNotEmpty()) {
                val m = queue.removeFirst()
                for (w in adj[m]) {
                    val nextM = pairW[w]
                    if (nextM == -1) {
                        foundAugmenting = true
                    } else if (dist[nextM] == inf) {
                        dist[nextM] = dist[m] + 1
                        queue.add(nextM)
                    }
                }
            }
            return foundAugmenting
        }

        fun dfs(m: Int): Boolean {
            for (w in adj[m]) {
                steps++
                val nextM = pairW[w]
                if (nextM == -1 || (dist[nextM] == dist[m] + 1 && dfs(nextM))) {
                    pairM[m] = w
                    pairW[w] = m
                    return true
                }
            }
            dist[m] = inf
            return false
        }

        while (bfs()) {
            for (m in 0 until mCount) {
                if (pairM[m] == -1) {
                    dfs(m)
                }
            }
        }
        return steps
    }

    private data class FlowEdge(
        val to: Int,
        val rev: Int,
        var cap: Int,
        val cost: Double,
        val domainEdge: CompatibilityEdge? = null
    )

    /**
     * Exact Minimum-Cost Max-Flow (SPFA successive shortest augmenting path) on bipartite network:
     *   Source -> M (cap 1, cost 0) -> W (cap 1, cost = -edge.score) -> Sink (cap 1, cost 0)
     * - When enforceMaxCardinality == false: stops when shortest augmenting path cost >= 0
     *   (maximizing total weight regardless of pair count).
     * - When enforceMaxCardinality == true: augments until Sink is unreachable,
     *   guaranteeing strict Maximum Cardinality first and Maximum Total Weight second.
     */
    private fun solveSuccessiveShortestPathMcmf(
        graph: BipartiteCompatibilityGraph,
        manIndex: Map<String, Int>,
        womanIndex: Map<String, Int>,
        enforceMaxCardinality: Boolean
    ): Pair<List<CompatibilityEdge>, Int> {
        val mCount = graph.men.size
        val wCount = graph.women.size
        val source = 0
        val manOffset = 1
        val womanOffset = 1 + mCount
        val sink = womanOffset + wCount
        val totalNodes = sink + 1

        val network = Array(totalNodes) { mutableListOf<FlowEdge>() }

        fun addEdge(from: Int, to: Int, cap: Int, cost: Double, domainEdge: CompatibilityEdge? = null) {
            val fwd = FlowEdge(to = to, rev = network[to].size, cap = cap, cost = cost, domainEdge = domainEdge)
            val bwd = FlowEdge(to = from, rev = network[from].size, cap = 0, cost = -cost, domainEdge = null)
            network[from] += fwd
            network[to] += bwd
        }

        for (m in 0 until mCount) {
            addEdge(source, manOffset + m, 1, 0.0)
        }
        for (edge in graph.edges) {
            val m = manIndex[edge.manId] ?: continue
            val w = womanIndex[edge.womanId] ?: continue
            addEdge(manOffset + m, womanOffset + w, 1, -edge.score, edge)
        }
        for (w in 0 until wCount) {
            addEdge(womanOffset + w, sink, 1, 0.0)
        }

        val dist = DoubleArray(totalNodes)
        val prevNode = IntArray(totalNodes)
        val prevEdgeIdx = IntArray(totalNodes)
        val inQueue = BooleanArray(totalNodes)
        var augmentingSteps = 0

        while (true) {
            dist.fill(Double.POSITIVE_INFINITY)
            prevNode.fill(-1)
            prevEdgeIdx.fill(-1)
            inQueue.fill(false)

            val queue = ArrayDeque<Int>()
            dist[source] = 0.0
            inQueue[source] = true
            queue.add(source)

            while (queue.isNotEmpty()) {
                val u = queue.removeFirst()
                inQueue[u] = false
                val edgesFromU = network[u]
                for (i in edgesFromU.indices) {
                    val e = edgesFromU[i]
                    if (e.cap > 0) {
                        val candidateCost = dist[u] + e.cost
                        if (candidateCost + WEIGHT_EPS < dist[e.to]) {
                            dist[e.to] = candidateCost
                            prevNode[e.to] = u
                            prevEdgeIdx[e.to] = i
                            if (!inQueue[e.to]) {
                                inQueue[e.to] = true
                                queue.add(e.to)
                            }
                        }
                    }
                }
            }

            if (!dist[sink].isFinite()) break
            if (!enforceMaxCardinality && dist[sink] >= -WEIGHT_EPS) break

            augmentingSteps++
            var cur = sink
            while (cur != source) {
                val p = prevNode[cur]
                val idx = prevEdgeIdx[cur]
                val fwd = network[p][idx]
                fwd.cap -= 1
                network[cur][fwd.rev].cap += 1
                cur = p
            }
        }

        val matched = mutableListOf<CompatibilityEdge>()
        for (m in 0 until mCount) {
            for (e in network[manOffset + m]) {
                val domain = e.domainEdge
                if (domain != null && e.cap == 0 && e.to in womanOffset until sink) {
                    matched += domain
                }
            }
        }
        return matched to augmentingSteps
    }
}
