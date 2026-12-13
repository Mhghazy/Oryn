package com.example.domain.matching.ontology

import com.example.domain.matching.semantic.MultilingualNormalizer
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

enum class ConceptCategory {
    RELIGION,
    BRANCH,
    SCHOOL,
    BELIEF,
    PRACTICE,
    FAMILY_EXPECTATION,
    RELATIONSHIP_GOAL,
    META_UNKNOWN
}

enum class OntologyRelationType {
    IS_A,
    HAS_BRANCH,
    HAS_SCHOOL,
    RELATED_TO,
    SAME_TRADITION,
    HAS_BELIEF,
    HAS_PRACTICE,
    DIFFERS_IN,
    SEMANTICALLY_SIMILAR_TO
}

enum class ResolutionMatchType {
    EXACT_CANONICAL,
    ALIAS_EXACT,
    TRANSLITERATED_OR_ARABIZI,
    FUZZY_MATCH,
    AMBIGUOUS_MULTIPLE,
    UNSPECIFIED_META,
    UNRESOLVED
}

data class OntologyConcept(
    val id: String,
    val category: ConceptCategory,
    val canonicalLabel: String,
    val arabicLabel: String = "",
    val parentId: String? = null,
    val aliases: Set<String> = emptySet(),
    val description: String = "",
    val isUnknownOrUnspecified: Boolean = false
)

data class OntologyEdge(
    val sourceId: String,
    val targetId: String,
    val relation: OntologyRelationType,
    val weight: Double = 1.0,
    val note: String = ""
)

data class CandidateInterpretation(
    val conceptId: String,
    val canonicalLabel: String,
    val category: ConceptCategory,
    val parentId: String?,
    val parentLabel: String?,
    val confidence: Double,
    val matchedAlias: String
)

data class CanonicalResolutionResult(
    val rawInput: String,
    val normalizedInput: String,
    val resolvedConceptId: String?,
    val canonicalLabel: String?,
    val category: ConceptCategory?,
    val confidence: Double,
    val matchType: ResolutionMatchType,
    val isAmbiguous: Boolean = false,
    val candidateInterpretations: List<CandidateInterpretation> = emptyList(),
    val clarificationPrompt: String? = null
) {
    val requiresClarification: Boolean
        get() = isAmbiguous && candidateInterpretations.size > 1
}

/**
 * Flexible, extensible Religious Knowledge Graph / Ontology.
 *
 * Uses language-independent canonical concept IDs, supports multiple semantic
 * relationship types without forcing a single rigid tree, and avoids assigning
 * moral, theological, or cultural superiority to any tradition.
 */
class ReligiousOntologyRegistry(
    initialVersion: String = "oryn.ontology.v1"
) {
    private val lock = ReentrantReadWriteLock()
    private val concepts = linkedMapOf<String, OntologyConcept>()
    private val edges = mutableListOf<OntologyEdge>()
    private val aliasIndex = linkedMapOf<String, LinkedHashSet<String>>()
    private val translitIndex = linkedMapOf<String, LinkedHashSet<String>>()
    private val explicitAmbiguityMap = linkedMapOf<String, LinkedHashSet<String>>()

    @Volatile
    var version: String = initialVersion
        private set

    private var mutationCount: Int = 0

    init {
        seedDefaultOntology()
    }

    fun registerConcept(concept: OntologyConcept, bumpVersion: Boolean = true) {
        lock.write {
            val existing = concepts[concept.id]
            val mergedAliases = LinkedHashSet<String>()
            existing?.aliases?.let { mergedAliases.addAll(it) }
            mergedAliases.add(concept.canonicalLabel)
            if (concept.arabicLabel.isNotBlank()) mergedAliases.add(concept.arabicLabel)
            mergedAliases.addAll(concept.aliases)

            val stored = concept.copy(aliases = mergedAliases)
            concepts[concept.id] = stored
            indexConceptAliases(stored)
            if (bumpVersion) {
                mutationCount++
                version = "oryn.ontology.v1.$mutationCount"
            }
        }
    }

    fun addAliases(conceptId: String, newAliases: Collection<String>, bumpVersion: Boolean = true): Boolean {
        return lock.write {
            val existing = concepts[conceptId] ?: return@write false
            val merged = LinkedHashSet<String>(existing.aliases)
            merged.addAll(newAliases.map { it.trim() }.filter { it.isNotEmpty() })
            val updated = existing.copy(aliases = merged)
            concepts[conceptId] = updated
            indexConceptAliases(updated)
            if (bumpVersion) {
                mutationCount++
                version = "oryn.ontology.v1.$mutationCount"
            }
            true
        }
    }

    fun addRelationship(edge: OntologyEdge, bumpVersion: Boolean = true) {
        lock.write {
            val duplicate = edges.any {
                it.sourceId == edge.sourceId &&
                    it.targetId == edge.targetId &&
                    it.relation == edge.relation
            }
            if (!duplicate) {
                edges += edge
            } else {
                val idx = edges.indexOfFirst {
                    it.sourceId == edge.sourceId &&
                        it.targetId == edge.targetId &&
                        it.relation == edge.relation
                }
                if (idx >= 0) edges[idx] = edge
            }
            if (bumpVersion) {
                mutationCount++
                version = "oryn.ontology.v1.$mutationCount"
            }
        }
    }

    fun registerAmbiguousAlias(alias: String, candidateConceptIds: List<String>) {
        lock.write {
            val norm = MultilingualNormalizer.normalize(alias)
            if (norm.isBlank()) return@write
            val bucket = explicitAmbiguityMap.getOrPut(norm) { LinkedHashSet() }
            bucket.addAll(candidateConceptIds)
        }
    }

    fun getConcept(conceptId: String): OntologyConcept? = lock.read { concepts[conceptId] }

    fun allConcepts(): List<OntologyConcept> = lock.read { concepts.values.toList() }

    fun allEdges(): List<OntologyEdge> = lock.read { edges.toList() }

    fun edgesFor(conceptId: String): List<OntologyEdge> = lock.read {
        edges.filter { it.sourceId == conceptId || it.targetId == conceptId }
    }

    /**
     * Applies dynamic Firestore `/religious_ontology/{conceptId}` document overlays
     * without requiring app recompilation.
     */
    fun loadFromDocumentMap(conceptId: String, data: Map<String, Any?>) {
        val label = (data["canonicalLabel"] as? String)?.trim().orEmpty()
        if (conceptId.isBlank() || label.isBlank()) return
        val catName = (data["category"] as? String)?.trim().orEmpty()
        val category = ConceptCategory.entries.firstOrNull {
            it.name.equals(catName, ignoreCase = true)
        } ?: ConceptCategory.SCHOOL
        val arabic = (data["arabicLabel"] as? String)?.trim().orEmpty()
        val parentId = (data["parentId"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val aliases = (data["aliases"] as? List<*>)?.mapNotNull { (it as? String)?.trim() }?.toSet() ?: emptySet()
        val description = (data["description"] as? String)?.trim().orEmpty()
        val isUnknown = data["isUnknownOrUnspecified"] as? Boolean ?: false

        registerConcept(
            OntologyConcept(
                id = conceptId.trim(),
                category = category,
                canonicalLabel = label,
                arabicLabel = arabic,
                parentId = parentId,
                aliases = aliases,
                description = description,
                isUnknownOrUnspecified = isUnknown
            ),
            bumpVersion = true
        )

        if (parentId != null) {
            val rel = when (category) {
                ConceptCategory.BRANCH -> OntologyRelationType.HAS_BRANCH
                ConceptCategory.SCHOOL -> OntologyRelationType.HAS_SCHOOL
                else -> OntologyRelationType.IS_A
            }
            addRelationship(OntologyEdge(parentId, conceptId.trim(), rel, 1.0), bumpVersion = false)
        }
        val related = (data["relatedConceptIds"] as? List<*>)?.mapNotNull { (it as? String)?.trim() }.orEmpty()
        for (target in related) {
            if (target.isNotBlank()) {
                addRelationship(
                    OntologyEdge(conceptId.trim(), target, OntologyRelationType.RELATED_TO, 0.7),
                    bumpVersion = false
                )
            }
        }
    }

    fun cloneMutable(): ReligiousOntologyRegistry {
        return lock.read {
            val copy = ReligiousOntologyRegistry(initialVersion = version)
            copy.lock.write {
                copy.concepts.clear()
                copy.edges.clear()
                copy.aliasIndex.clear()
                copy.translitIndex.clear()
                copy.explicitAmbiguityMap.clear()
                concepts.values.forEach { copy.concepts[it.id] = it; copy.indexConceptAliases(it) }
                copy.edges.addAll(edges)
                explicitAmbiguityMap.forEach { (k, v) ->
                    copy.explicitAmbiguityMap[k] = LinkedHashSet(v)
                }
                copy.mutationCount = mutationCount
                copy.version = version
            }
            copy
        }
    }

    /**
     * Resolves multilingual user input (Arabic, English, transliteration, Arabizi, abbreviations,
     * slang) into canonical concept IDs, preserving ambiguity and returning clarification options
     * instead of silently collapsing distinct traditions.
     */
    fun resolve(
        rawInput: String,
        expectedCategory: ConceptCategory? = null,
        parentContextId: String? = null
    ): CanonicalResolutionResult = lock.read {
        val trimmed = rawInput.trim()
        val normalized = MultilingualNormalizer.normalize(trimmed)
        if (normalized.isBlank()) {
            val meta = concepts[META_NOT_SPECIFIED]
            return@read CanonicalResolutionResult(
                rawInput = rawInput,
                normalizedInput = "",
                resolvedConceptId = META_NOT_SPECIFIED,
                canonicalLabel = meta?.canonicalLabel ?: "Not specified",
                category = ConceptCategory.META_UNKNOWN,
                confidence = 1.0,
                matchType = ResolutionMatchType.UNSPECIFIED_META
            )
        }

        // 1. Direct canonical concept ID lookup
        concepts[trimmed]?.let { exactId ->
            return@read CanonicalResolutionResult(
                rawInput = rawInput,
                normalizedInput = normalized,
                resolvedConceptId = exactId.id,
                canonicalLabel = exactId.canonicalLabel,
                category = exactId.category,
                confidence = 1.0,
                matchType = if (exactId.isUnknownOrUnspecified) ResolutionMatchType.UNSPECIFIED_META else ResolutionMatchType.EXACT_CANONICAL
            )
        }

        // 2. Check explicit ambiguity table BEFORE single-concept heuristics unless context disambiguates
        val explicitAmbiguousIds = explicitAmbiguityMap[normalized]?.mapNotNull { concepts[it] }.orEmpty()
        if (explicitAmbiguousIds.size > 1) {
            val filteredByContext = filterCandidatesByContext(explicitAmbiguousIds, expectedCategory, parentContextId)
            if (filteredByContext.size == 1) {
                val chosen = filteredByContext.first()
                return@read CanonicalResolutionResult(
                    rawInput = rawInput,
                    normalizedInput = normalized,
                    resolvedConceptId = chosen.id,
                    canonicalLabel = chosen.canonicalLabel,
                    category = chosen.category,
                    confidence = 0.94,
                    matchType = ResolutionMatchType.ALIAS_EXACT
                )
            }
            val options = (if (filteredByContext.size > 1) filteredByContext else explicitAmbiguousIds).map { c ->
                CandidateInterpretation(
                    conceptId = c.id,
                    canonicalLabel = c.canonicalLabel,
                    category = c.category,
                    parentId = c.parentId,
                    parentLabel = c.parentId?.let { concepts[it]?.canonicalLabel },
                    confidence = 0.5,
                    matchedAlias = normalized
                )
            }
            return@read CanonicalResolutionResult(
                rawInput = rawInput,
                normalizedInput = normalized,
                resolvedConceptId = null,
                canonicalLabel = null,
                category = null,
                confidence = 0.5,
                matchType = ResolutionMatchType.AMBIGUOUS_MULTIPLE,
                isAmbiguous = true,
                candidateInterpretations = options,
                clarificationPrompt = buildClarificationPrompt(trimmed, options)
            )
        }

        // 3. Exact normalized alias match
        val exactIds = aliasIndex[normalized]?.mapNotNull { concepts[it] }.orEmpty()
        if (exactIds.isNotEmpty()) {
            val resolved = disambiguateOrReturn(
                rawInput = trimmed,
                normalized = normalized,
                candidates = exactIds,
                expectedCategory = expectedCategory,
                parentContextId = parentContextId,
                matchType = ResolutionMatchType.ALIAS_EXACT,
                confidence = 0.98
            )
            if (resolved != null) return@read resolved
        }

        // 4. Arabizi / transliteration / definite-article stripped lookup
        val arabiziNorm = MultilingualNormalizer.normalizeArabiziAndTransliteration(trimmed)
        val translitIds = translitIndex[arabiziNorm]?.mapNotNull { concepts[it] }.orEmpty()
        if (translitIds.isNotEmpty()) {
            val resolved = disambiguateOrReturn(
                rawInput = trimmed,
                normalized = normalized,
                candidates = translitIds,
                expectedCategory = expectedCategory,
                parentContextId = parentContextId,
                matchType = ResolutionMatchType.TRANSLITERATED_OR_ARABIZI,
                confidence = 0.92
            )
            if (resolved != null) return@read resolved
        }

        // 5. Substring token match for descriptive inputs (e.g. "أهل السنة المذهب الحنفي")
        val inputStems = MultilingualNormalizer.tokenizeNormalizedWithStems(trimmed).toSet()
        if (inputStems.size > 1) {
            val tokenMatchedConcepts = LinkedHashSet<OntologyConcept>()
            for (stem in inputStems) {
                if (stem.length < 3) continue
                aliasIndex[stem]?.forEach { id -> concepts[id]?.let { tokenMatchedConcepts += it } }
                translitIndex[stem]?.forEach { id -> concepts[id]?.let { tokenMatchedConcepts += it } }
            }
            val scoped = filterCandidatesByContext(tokenMatchedConcepts.toList(), expectedCategory, parentContextId)
            val effective = if (scoped.isNotEmpty()) scoped else tokenMatchedConcepts.toList()
            if (effective.size == 1) {
                val single = effective.first()
                return@read CanonicalResolutionResult(
                    rawInput = rawInput,
                    normalizedInput = normalized,
                    resolvedConceptId = single.id,
                    canonicalLabel = single.canonicalLabel,
                    category = single.category,
                    confidence = 0.86,
                    matchType = ResolutionMatchType.TRANSLITERATED_OR_ARABIZI
                )
            } else if (effective.size > 1) {
                // If one is a child of another in the same matched set (e.g. Sunni + Hanafi), prefer specificity when expectedCategory aligns
                val specificMatches = if (expectedCategory != null) {
                    effective.filter { it.category == expectedCategory }
                } else emptyList()
                if (specificMatches.size == 1) {
                    val chosen = specificMatches.first()
                    return@read CanonicalResolutionResult(
                        rawInput = rawInput,
                        normalizedInput = normalized,
                        resolvedConceptId = chosen.id,
                        canonicalLabel = chosen.canonicalLabel,
                        category = chosen.category,
                        confidence = 0.88,
                        matchType = ResolutionMatchType.TRANSLITERATED_OR_ARABIZI
                    )
                }
            }
        }

        // 6. Bounded Damerau-Levenshtein fuzzy match on transliterated aliases
        if (arabiziNorm.length >= 4) {
            val fuzzyMatches = LinkedHashMap<String, Pair<OntologyConcept, Int>>()
            for ((aliasKey, ids) in translitIndex) {
                if (MultilingualNormalizer.isBoundedFuzzyMatch(arabiziNorm, aliasKey)) {
                    val dist = MultilingualNormalizer.damerauLevenshteinDistance(arabiziNorm, aliasKey)
                    for (id in ids) {
                        val concept = concepts[id] ?: continue
                        val prev = fuzzyMatches[id]
                        if (prev == null || dist < prev.second) {
                            fuzzyMatches[id] = concept to dist
                        }
                    }
                }
            }
            if (fuzzyMatches.isNotEmpty()) {
                val minDist = fuzzyMatches.values.minOf { it.second }
                val bestConcepts = fuzzyMatches.values.filter { it.second == minDist }.map { it.first }
                val resolved = disambiguateOrReturn(
                    rawInput = trimmed,
                    normalized = normalized,
                    candidates = bestConcepts,
                    expectedCategory = expectedCategory,
                    parentContextId = parentContextId,
                    matchType = ResolutionMatchType.FUZZY_MATCH,
                    confidence = if (minDist <= 1) 0.83 else 0.74
                )
                if (resolved != null) return@read resolved
            }
        }

        return@read CanonicalResolutionResult(
            rawInput = rawInput,
            normalizedInput = normalized,
            resolvedConceptId = null,
            canonicalLabel = null,
            category = null,
            confidence = 0.0,
            matchType = ResolutionMatchType.UNRESOLVED
        )
    }

    /**
     * Resolves full three-tier worldview (religion, branch, school) sequentially so higher tiers
     * provide context to disambiguate lower tiers (e.g., Muslim + Orthodox vs Christian + Orthodox).
     */
    fun resolveWorldviewHierarchy(
        rawReligion: String,
        rawBranch: String,
        rawSchool: String
    ): Triple<CanonicalResolutionResult, CanonicalResolutionResult, CanonicalResolutionResult> {
        val relRes = resolve(rawReligion, expectedCategory = ConceptCategory.RELIGION)
        val branchRes = resolve(
            rawBranch,
            expectedCategory = ConceptCategory.BRANCH,
            parentContextId = relRes.resolvedConceptId
        )
        val schoolContext = branchRes.resolvedConceptId ?: relRes.resolvedConceptId
        val schoolRes = resolve(
            rawSchool,
            expectedCategory = ConceptCategory.SCHOOL,
            parentContextId = schoolContext
        )
        return Triple(relRes, branchRes, schoolRes)
    }

    /**
     * Computes symmetric graph compatibility between two canonical concepts using
     * parent-child hierarchy and multi-relation ontology edges.
     *
     * Returns `null` when either concept is missing or explicitly Unknown / Not specified /
     * No particular school, allowing the scorer to handle missing/unspecified signals fairly.
     * Never encodes moral or theological superiority across traditions.
     */
    fun relationshipScore(
        conceptIdA: String?,
        conceptIdB: String?,
        allowPartialHierarchy: Boolean = true
    ): Double? = lock.read {
        if (conceptIdA.isNullOrBlank() || conceptIdB.isNullOrBlank()) return@read null
        val a = concepts[conceptIdA] ?: return@read null
        val b = concepts[conceptIdB] ?: return@read null
        if (a.isUnknownOrUnspecified || b.isUnknownOrUnspecified) return@read null
        if (a.id == b.id) return@read 1.0

        // Strict mode when partial hierarchy compatibility is disabled by preferences
        if (!allowPartialHierarchy) {
            return@read 0.0
        }

        // Direct ontology edge between A and B
        val directEdges = edges.filter {
            (it.sourceId == a.id && it.targetId == b.id) ||
                (it.sourceId == b.id && it.targetId == a.id)
        }
        if (directEdges.isNotEmpty()) {
            val bestEdge = directEdges.maxByOrNull { relationBaseScore(it.relation, it.weight) }!!
            return@read relationBaseScore(bestEdge.relation, bestEdge.weight)
        }

        // Same immediate parent (e.g. Hanafi & Shafi'i under Sunni)
        if (a.parentId != null && a.parentId == b.parentId) {
            return@read 0.80
        }

        // Same root religion ancestor (e.g. Sunni & Shia under Islam, or Catholic & Protestant under Christianity)
        val rootA = rootReligionId(a.id)
        val rootB = rootReligionId(b.id)
        if (rootA != null && rootA == rootB) {
            return@read when {
                a.category == ConceptCategory.SCHOOL && b.category == ConceptCategory.SCHOOL -> 0.64
                a.category == ConceptCategory.BRANCH && b.category == ConceptCategory.BRANCH -> 0.68
                else -> 0.72
            }
        }

        // Cross-tradition explicit RELATED_TO or SEMANTICALLY_SIMILAR_TO on root religions
        if (rootA != null && rootB != null) {
            val rootEdge = edges.firstOrNull {
                (it.sourceId == rootA && it.targetId == rootB) ||
                    (it.sourceId == rootB && it.targetId == rootA)
            }
            if (rootEdge != null) {
                return@read relationBaseScore(rootEdge.relation, rootEdge.weight)
            }
        }

        // Distinct traditions without negative bias: neutral cross-tradition baseline
        0.24
    }

    fun rootReligionId(conceptId: String?): String? = lock.read {
        var cursorId = conceptId ?: return@read null
        var safety = 0
        while (safety < 8) {
            val c = concepts[cursorId] ?: return@read null
            if (c.category == ConceptCategory.RELIGION) return@read c.id
            cursorId = c.parentId ?: return@read null
            safety++
        }
        null
    }

    private fun relationBaseScore(relation: OntologyRelationType, weight: Double): Double {
        val base = when (relation) {
            OntologyRelationType.SAME_TRADITION -> 0.90
            OntologyRelationType.SEMANTICALLY_SIMILAR_TO -> 0.82
            OntologyRelationType.HAS_BRANCH, OntologyRelationType.HAS_SCHOOL, OntologyRelationType.IS_A -> 0.86
            OntologyRelationType.HAS_BELIEF, OntologyRelationType.HAS_PRACTICE -> 0.78
            OntologyRelationType.RELATED_TO -> 0.56
            OntologyRelationType.DIFFERS_IN -> 0.34
        }
        return (base * weight.coerceIn(0.4, 1.15)).coerceIn(0.10, 0.98)
    }

    private fun disambiguateOrReturn(
        rawInput: String,
        normalized: String,
        candidates: List<OntologyConcept>,
        expectedCategory: ConceptCategory?,
        parentContextId: String?,
        matchType: ResolutionMatchType,
        confidence: Double
    ): CanonicalResolutionResult? {
        if (candidates.isEmpty()) return null
        val filtered = filterCandidatesByContext(candidates, expectedCategory, parentContextId)
        val pool = if (filtered.isNotEmpty()) filtered else candidates

        if (pool.size == 1) {
            val chosen = pool.first()
            val effectiveType = if (chosen.isUnknownOrUnspecified) {
                ResolutionMatchType.UNSPECIFIED_META
            } else {
                matchType
            }
            return CanonicalResolutionResult(
                rawInput = rawInput,
                normalizedInput = normalized,
                resolvedConceptId = chosen.id,
                canonicalLabel = chosen.canonicalLabel,
                category = chosen.category,
                confidence = confidence,
                matchType = effectiveType
            )
        }

        // Multiple distinct interpretations remain -> preserve ambiguity & ask clarification
        val options = pool.map { c ->
            CandidateInterpretation(
                conceptId = c.id,
                canonicalLabel = c.canonicalLabel,
                category = c.category,
                parentId = c.parentId,
                parentLabel = c.parentId?.let { concepts[it]?.canonicalLabel },
                confidence = 1.0 / pool.size.toDouble(),
                matchedAlias = normalized
            )
        }
        return CanonicalResolutionResult(
            rawInput = rawInput,
            normalizedInput = normalized,
            resolvedConceptId = null,
            canonicalLabel = null,
            category = null,
            confidence = 1.0 / pool.size.toDouble(),
            matchType = ResolutionMatchType.AMBIGUOUS_MULTIPLE,
            isAmbiguous = true,
            candidateInterpretations = options,
            clarificationPrompt = buildClarificationPrompt(rawInput, options)
        )
    }

    private fun filterCandidatesByContext(
        candidates: List<OntologyConcept>,
        expectedCategory: ConceptCategory?,
        parentContextId: String?
    ): List<OntologyConcept> {
        var result = candidates
        if (!parentContextId.isNullOrBlank()) {
            val byParent = result.filter { c ->
                c.parentId == parentContextId ||
                    rootReligionIdInternal(c.id) == parentContextId ||
                    c.id == parentContextId
            }
            if (byParent.isNotEmpty()) result = byParent
        }
        if (expectedCategory != null) {
            val byCategory = result.filter { it.category == expectedCategory || it.isUnknownOrUnspecified }
            if (byCategory.isNotEmpty()) result = byCategory
        }
        return result
    }

    private fun rootReligionIdInternal(conceptId: String): String? {
        var cursorId: String? = conceptId
        var safety = 0
        while (cursorId != null && safety < 8) {
            val c = concepts[cursorId] ?: return null
            if (c.category == ConceptCategory.RELIGION) return c.id
            cursorId = c.parentId
            safety++
        }
        return null
    }

    private fun buildClarificationPrompt(raw: String, options: List<CandidateInterpretation>): String {
        val labels = options.joinToString(" or ") { opt ->
            if (!opt.parentLabel.isNullOrBlank()) "${opt.canonicalLabel} (${opt.parentLabel})" else opt.canonicalLabel
        }
        return "\"$raw\" can refer to multiple traditions: $labels. Please select the exact tradition you mean."
    }

    private fun indexConceptAliases(concept: OntologyConcept) {
        val allTerms = LinkedHashSet<String>()
        allTerms += concept.canonicalLabel
        if (concept.arabicLabel.isNotBlank()) allTerms += concept.arabicLabel
        allTerms.addAll(concept.aliases)
        for (term in allTerms) {
            val norm = MultilingualNormalizer.normalize(term)
            if (norm.isNotBlank()) {
                aliasIndex.getOrPut(norm) { LinkedHashSet() }.add(concept.id)
            }
            val translit = MultilingualNormalizer.normalizeArabiziAndTransliteration(term)
            if (translit.isNotBlank()) {
                translitIndex.getOrPut(translit) { LinkedHashSet() }.add(concept.id)
            }
        }
    }

    private fun seedDefaultOntology() {
        // Explicit Unknown / Unspecified Meta Concepts (never silently merged into a religion)
        registerConcept(
            OntologyConcept(
                id = META_UNKNOWN,
                category = ConceptCategory.META_UNKNOWN,
                canonicalLabel = "Prefer not to disclose",
                arabicLabel = "أفضل عدم الإفصاح",
                aliases = setOf(
                    "unknown", "unsure", "not sure", "prefer not to say", "prefer not to disclose",
                    "undisclosed", "private", "غير معروف", "لا اعلم", "مجهول", "أفضل عدم الإفصاح", "عدم الإفصاح"
                ),
                isUnknownOrUnspecified = true
            ),
            bumpVersion = false
        )
        registerConcept(
            OntologyConcept(
                id = META_NOT_SPECIFIED,
                category = ConceptCategory.META_UNKNOWN,
                canonicalLabel = "Not specified",
                arabicLabel = "غير محدد",
                aliases = setOf("not specified", "unspecified", "none specified", "غير محدد", "لم يحدد"),
                isUnknownOrUnspecified = true
            ),
            bumpVersion = false
        )
        registerConcept(
            OntologyConcept(
                id = META_NO_PARTICULAR_SCHOOL,
                category = ConceptCategory.META_UNKNOWN,
                canonicalLabel = "No particular school",
                arabicLabel = "لا مذهب محدد",
                aliases = setOf(
                    "no particular school", "balanced / unaffiliated", "unaffiliated", "general",
                    "no school", "not applicable", "none", "بدون مذهب", "لا مذهب محدد", "غير منتسب", "عام"
                ),
                isUnknownOrUnspecified = true
            ),
            bumpVersion = false
        )

        // Core Religions
        val islam = OntologyConcept(
            id = "rel_islam",
            category = ConceptCategory.RELIGION,
            canonicalLabel = "Muslim",
            arabicLabel = "الإسلام",
            aliases = setOf("islam", "muslim", "islamic", "moslem", "إسلام", "اسلام", "مسلم", "مسلمة", "الإسلام", "deen", "islami")
        )
        val christian = OntologyConcept(
            id = "rel_christianity",
            category = ConceptCategory.RELIGION,
            canonicalLabel = "Christian",
            arabicLabel = "المسيحية",
            aliases = setOf("christian", "christianity", "christ", "مسيحي", "مسيحية", "المسيحية", "نصراني", "masihi", "masi7i")
        )
        val jewish = OntologyConcept(
            id = "rel_judaism",
            category = ConceptCategory.RELIGION,
            canonicalLabel = "Jewish",
            arabicLabel = "اليهودية",
            aliases = setOf("jewish", "judaism", "يهودي", "يهودية", "اليهودية", "yahudi")
        )
        val hindu = OntologyConcept(
            id = "rel_hinduism",
            category = ConceptCategory.RELIGION,
            canonicalLabel = "Hindu",
            arabicLabel = "الهندوسية",
            aliases = setOf("hindu", "hinduism", "sanatana dharma", "هندوسي", "هندوسية", "الهندوسية")
        )
        val buddhist = OntologyConcept(
            id = "rel_buddhism",
            category = ConceptCategory.RELIGION,
            canonicalLabel = "Buddhist",
            arabicLabel = "البوذية",
            aliases = setOf("buddhist", "buddhism", "بوذي", "بوذية", "البوذية")
        )
        val sikh = OntologyConcept(
            id = "rel_sikhism",
            category = ConceptCategory.RELIGION,
            canonicalLabel = "Sikh",
            arabicLabel = "السيخية",
            aliases = setOf("sikh", "sikhism", "sikhi", "سيخي", "السيخية")
        )
        val spiritual = OntologyConcept(
            id = "rel_spiritual",
            category = ConceptCategory.RELIGION,
            canonicalLabel = "Spiritual",
            arabicLabel = "روحاني",
            aliases = setOf("spiritual", "spirituality", "interfaith", "روحاني", "روحانية")
        )
        val agnostic = OntologyConcept(
            id = "rel_agnostic",
            category = ConceptCategory.RELIGION,
            canonicalLabel = "Agnostic",
            arabicLabel = "لاأدري",
            aliases = setOf("agnostic", "agnosticism", "لا أدري", "لاادري")
        )
        val atheist = OntologyConcept(
            id = "rel_atheist",
            category = ConceptCategory.RELIGION,
            canonicalLabel = "Atheist",
            arabicLabel = "ملحد",
            aliases = setOf("atheist", "atheism", "secular", "ملحد", "إلحاد", "الحاد")
        )
        val otherRel = OntologyConcept(
            id = "rel_other",
            category = ConceptCategory.RELIGION,
            canonicalLabel = "Other",
            arabicLabel = "أخرى",
            aliases = setOf("other", "أخرى", "اخرى")
        )
        listOf(islam, christian, jewish, hindu, buddhist, sikh, spiritual, agnostic, atheist, otherRel).forEach {
            registerConcept(it, bumpVersion = false)
        }

        // Islam Branches
        val sunni = OntologyConcept(
            id = "branch_islam_sunni",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Sunni",
            arabicLabel = "سني",
            parentId = "rel_islam",
            aliases = setOf("sunni", "ahl al-sunnah", "ahlul sunnah", "sunnah", "sonni", "سني", "سنة", "أهل السنة", "أهل السنة والجماعة")
        )
        val shia = OntologyConcept(
            id = "branch_islam_shia",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Shia",
            arabicLabel = "شيعي",
            parentId = "rel_islam",
            aliases = setOf("shia", "shi'a", "shii", "shiite", "shi3i", "shee3i", "شيعي", "شيعة", "الشيعة")
        )
        val sufi = OntologyConcept(
            id = "branch_islam_sufi",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Sufi / Contemplative",
            arabicLabel = "صوفي",
            parentId = "rel_islam",
            aliases = setOf("sufi", "sufi / contemplative", "tasawwuf", "9ufi", "sofi", "صوفي", "تصوف", "الصوفية")
        )
        val muslimNonDenom = OntologyConcept(
            id = "branch_islam_nondenom",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Non-denominational Muslim",
            arabicLabel = "مسلم غير طائفي",
            parentId = "rel_islam",
            aliases = setOf("non-denominational muslim", "just muslim", "quranic", "مسلم بدون طائفة")
        )
        val islamOther = OntologyConcept(
            id = "branch_islam_other",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Other Islamic traditions",
            arabicLabel = "تقاليد إسلامية أخرى",
            parentId = "rel_islam",
            aliases = setOf("other islamic traditions", "other muslim", "تقاليد إسلامية أخرى", "مذاهب إسلامية أخرى")
        )
        listOf(sunni, shia, sufi, muslimNonDenom, islamOther).forEach { registerConcept(it, bumpVersion = false) }

        // Islam Schools (Sunni, Shia, Sufi)
        val hanafi = OntologyConcept(
            id = "school_islam_hanafi",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Hanafi",
            arabicLabel = "حنفي",
            parentId = "branch_islam_sunni",
            aliases = setOf(
                "hanafi", "hanafy", "7anafi", "7anafy", "hanafi school", "abu hanifa",
                "حنفي", "الحنفي", "المذهب الحنفي", "مذهب ابي حنيفة", "احناف", "maturidi", "deobandi", "barelvi"
            )
        )
        val shafii = OntologyConcept(
            id = "school_islam_shafii",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Shafi'i",
            arabicLabel = "شافعي",
            parentId = "branch_islam_sunni",
            aliases = setOf(
                "shafi'i", "shafii", "shafei", "shafi", "shaf3i", "shaf3y", "al-shafii",
                "شافعي", "الشافعي", "المذهب الشافعي", "الشافعية", "ashari"
            )
        )
        val maliki = OntologyConcept(
            id = "school_islam_maliki",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Maliki",
            arabicLabel = "مالكي",
            parentId = "branch_islam_sunni",
            aliases = setOf("maliki", "maleki", "maliky", "malikite", "مالكي", "المالكي", "المذهب المالكي", "المالكية")
        )
        val hanbali = OntologyConcept(
            id = "school_islam_hanbali",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Hanbali",
            arabicLabel = "حنبلي",
            parentId = "branch_islam_sunni",
            aliases = setOf("hanbali", "hanbaly", "7anbali", "حنبلي", "الحنبلي", "المذهب الحنبلي", "الحنابلة", "athari")
        )
        val jafari = OntologyConcept(
            id = "school_islam_jafari",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Ja'fari",
            arabicLabel = "جعفري",
            parentId = "branch_islam_shia",
            aliases = setOf("ja'fari", "jafari", "twelver", "ithna ashari", "ithna 3ashari", "جعفري", "الجعفري", "اثنا عشري", "إثنا عشرية")
        )
        val ismaili = OntologyConcept(
            id = "school_islam_ismaili",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Ismaili",
            arabicLabel = "إسماعيلي",
            parentId = "branch_islam_shia",
            aliases = setOf("ismaili", "nizari", "bohra", "إسماعيلي", "اسماعيلي", "الإسماعيلية")
        )
        val zaydi = OntologyConcept(
            id = "school_islam_zaydi",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Zaydi",
            arabicLabel = "زيدي",
            parentId = "branch_islam_shia",
            aliases = setOf("zaydi", "zaidi", "زيدي", "الزيدية")
        )
        val naqshbandi = OntologyConcept(
            id = "school_islam_naqshbandi",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Naqshbandi",
            arabicLabel = "نقشبندي",
            parentId = "branch_islam_sufi",
            aliases = setOf("naqshbandi", "نقشبندي", "النقشبندية")
        )
        val mevlevi = OntologyConcept(
            id = "school_islam_mevlevi",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Mevlevi",
            arabicLabel = "مولوي",
            parentId = "branch_islam_sufi",
            aliases = setOf("mevlevi", "mawlavi", "مولوي", "المولوية")
        )
        val chishti = OntologyConcept(
            id = "school_islam_chishti",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Chishti",
            arabicLabel = "جشتي",
            parentId = "branch_islam_sufi",
            aliases = setOf("chishti", "جشتي")
        )
        listOf(hanafi, shafii, maliki, hanbali, jafari, ismaili, zaydi, naqshbandi, mevlevi, chishti).forEach {
            registerConcept(it, bumpVersion = false)
        }

        // Christian Branches & Schools
        val catholic = OntologyConcept(
            id = "branch_christian_catholic",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Catholic",
            arabicLabel = "كاثوليكي",
            parentId = "rel_christianity",
            aliases = setOf("catholic", "roman catholic", "maronite", "كاثوليك", "كاثوليكي", "الكاثوليكية", "ماروني")
        )
        val protestant = OntologyConcept(
            id = "branch_christian_protestant",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Protestant",
            arabicLabel = "بروتستانتي",
            parentId = "rel_christianity",
            aliases = setOf("protestant", "evangelical", "بروتستانت", "بروتستانتي", "إنجيلي")
        )
        val christianOrthodox = OntologyConcept(
            id = "branch_christian_orthodox",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Orthodox",
            arabicLabel = "أرثوذكسي",
            parentId = "rel_christianity",
            aliases = setOf("christian orthodox", "greek orthodox", "eastern christian orthodox")
        )
        val anglican = OntologyConcept(
            id = "branch_christian_anglican",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Anglican",
            arabicLabel = "أنجليكاني",
            parentId = "rel_christianity",
            aliases = setOf("anglican", "episcopal", "church of england", "أنجليكان")
        )
        val christianNonDenom = OntologyConcept(
            id = "branch_christian_nondenom",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Non-denominational",
            arabicLabel = "مسيحي عام",
            parentId = "rel_christianity",
            aliases = setOf("non-denominational christian", "non-denominational")
        )
        val easternOrthodox = OntologyConcept(
            id = "school_christian_eastern_orthodox",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Eastern Orthodox",
            arabicLabel = "أرثوذكس شرقيون",
            parentId = "rel_christianity",
            aliases = setOf("eastern orthodox", "greek orthodox", "russian orthodox", "antiochian", "أرثوذكس شرقيون", "أرثوذكس روم")
        )
        val orientalOrthodox = OntologyConcept(
            id = "school_christian_oriental_orthodox",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Oriental Orthodox",
            arabicLabel = "أرثوذكس مشرقيون",
            parentId = "rel_christianity",
            aliases = setOf("oriental orthodox", "coptic", "coptic orthodox", "syriac orthodox", "قبطي", "أقباط", "أقباط أرثوذكس", "أرثوذكس مشرقيون")
        )
        val otherChristian = OntologyConcept(
            id = "branch_christian_other",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Other Christian denominations",
            arabicLabel = "طوائف مسيحية أخرى",
            parentId = "rel_christianity",
            aliases = setOf("other christian denominations", "other christian", "طوائف مسيحية أخرى")
        )
        val greekOrthodox = OntologyConcept(
            id = "school_christian_greek_orthodox",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Greek Orthodox",
            arabicLabel = "أرثوذكس روم",
            parentId = "school_christian_eastern_orthodox",
            aliases = setOf("greek orthodox", "rum orthodox", "روم أرثوذكس")
        )
        val antiochianOrthodox = OntologyConcept(
            id = "school_christian_antiochian",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Antiochian Orthodox",
            arabicLabel = "أرثوذكس أنطاكية",
            parentId = "school_christian_eastern_orthodox",
            aliases = setOf("antiochian orthodox", "أنطاكي أرثوذكسي")
        )
        val copticOrthodox = OntologyConcept(
            id = "school_christian_coptic",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Coptic Orthodox",
            arabicLabel = "أقباط أرثوذكس",
            parentId = "school_christian_oriental_orthodox",
            aliases = setOf("coptic orthodox", "coptic", "أقباط أرثوذكس", "قبطي أرثوذكسي")
        )
        val syriacOrthodox = OntologyConcept(
            id = "school_christian_syriac",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Syriac Orthodox",
            arabicLabel = "سريان أرثوذكس",
            parentId = "school_christian_oriental_orthodox",
            aliases = setOf("syriac orthodox", "سريان أرثوذكس")
        )
        val romanCatholic = OntologyConcept(
            id = "school_christian_roman_catholic",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Roman Catholic",
            arabicLabel = "كاثوليك لاتين",
            parentId = "branch_christian_catholic",
            aliases = setOf("roman catholic", "latin catholic", "كاثوليكي لاتيني")
        )
        val maroniteCatholic = OntologyConcept(
            id = "school_christian_maronite",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Maronite / Eastern Catholic",
            arabicLabel = "ماروني / كاثوليكي شرقي",
            parentId = "branch_christian_catholic",
            aliases = setOf("maronite", "eastern catholic", "melkite", "ماروني", "ملكي كاثوليك")
        )
        val reformed = OntologyConcept(
            id = "school_christian_reformed",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Reformed",
            arabicLabel = "إصلاحي بروتستانتي",
            parentId = "branch_christian_protestant",
            aliases = setOf("protestant reformed", "calvinist", "presbyterian", "إصلاحي")
        )
        val evangelical = OntologyConcept(
            id = "school_christian_evangelical",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Evangelical",
            arabicLabel = "إنجيلي",
            parentId = "branch_christian_protestant",
            aliases = setOf("evangelical", "إنجيلي", "الكنيسة الإنجيلية")
        )
        val methodist = OntologyConcept(
            id = "school_christian_methodist",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Methodist",
            parentId = "branch_christian_protestant",
            aliases = setOf("methodist", "wesleyan")
        )
        val baptist = OntologyConcept(
            id = "school_christian_baptist",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Baptist",
            arabicLabel = "معمداني",
            parentId = "branch_christian_protestant",
            aliases = setOf("baptist", "معمداني")
        )
        val ignatian = OntologyConcept(
            id = "school_christian_ignatian",
            category = ConceptCategory.SCHOOL,
            canonicalLabel = "Ignatian Contemplative",
            parentId = "branch_christian_catholic",
            aliases = setOf("ignatian contemplative", "jesuit", "ignatian")
        )
        listOf(
            catholic, protestant, christianOrthodox, anglican, christianNonDenom,
            easternOrthodox, orientalOrthodox, otherChristian,
            greekOrthodox, antiochianOrthodox, copticOrthodox, syriacOrthodox,
            romanCatholic, maroniteCatholic,
            reformed, evangelical, methodist, baptist, ignatian
        ).forEach { registerConcept(it, bumpVersion = false) }

        // Jewish Branches
        val jewishOrthodox = OntologyConcept(
            id = "branch_jewish_orthodox",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Modern Orthodox",
            arabicLabel = "يهودية أرثوذكسية",
            parentId = "rel_judaism",
            aliases = setOf("modern orthodox", "orthodox judaism", "orthodox jewish", "haredi", "أرثوذكسية يهودية")
        )
        val jewishConservative = OntologyConcept(
            id = "branch_jewish_conservative",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Conservative",
            arabicLabel = "يهودية محافظة",
            parentId = "rel_judaism",
            aliases = setOf("conservative judaism", "masorti", "يهودية محافظة")
        )
        val jewishReform = OntologyConcept(
            id = "branch_jewish_reform",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Reform",
            arabicLabel = "يهودية إصلاحية",
            parentId = "rel_judaism",
            aliases = setOf("reform judaism", "progressive judaism", "يهودية إصلاحية")
        )
        val jewishReconstructionist = OntologyConcept(
            id = "branch_jewish_reconstructionist",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Reconstructionist",
            parentId = "rel_judaism",
            aliases = setOf("reconstructionist", "reconstructionist judaism")
        )
        val jewishCultural = OntologyConcept(
            id = "branch_jewish_cultural",
            category = ConceptCategory.BRANCH,
            canonicalLabel = "Cultural",
            parentId = "rel_judaism",
            aliases = setOf("cultural jewish", "secular jewish")
        )
        listOf(jewishOrthodox, jewishConservative, jewishReform, jewishReconstructionist, jewishCultural).forEach {
            registerConcept(it, bumpVersion = false)
        }

        // Hindu, Buddhist, Sikh, Spiritual, Agnostic, Atheist key branches
        listOf(
            OntologyConcept("branch_hindu_vaishnavism", ConceptCategory.BRANCH, "Vaishnavism", parentId = "rel_hinduism", aliases = setOf("vaishnavism", "vaishnava")),
            OntologyConcept("branch_hindu_shaivism", ConceptCategory.BRANCH, "Shaivism", parentId = "rel_hinduism", aliases = setOf("shaivism", "shaiva")),
            OntologyConcept("branch_hindu_shaktism", ConceptCategory.BRANCH, "Shaktism", parentId = "rel_hinduism", aliases = setOf("shaktism", "shakta")),
            OntologyConcept("branch_hindu_advaita", ConceptCategory.BRANCH, "Advaita Vedanta", parentId = "rel_hinduism", aliases = setOf("advaita vedanta", "vedanta")),
            OntologyConcept("branch_buddhist_theravada", ConceptCategory.BRANCH, "Theravada", parentId = "rel_buddhism", aliases = setOf("theravada")),
            OntologyConcept("branch_buddhist_mahayana", ConceptCategory.BRANCH, "Mahayana", parentId = "rel_buddhism", aliases = setOf("mahayana")),
            OntologyConcept("branch_buddhist_zen", ConceptCategory.BRANCH, "Zen / Chan", parentId = "rel_buddhism", aliases = setOf("zen", "chan", "zen / chan")),
            OntologyConcept("branch_buddhist_vajrayana", ConceptCategory.BRANCH, "Vajrayana", parentId = "rel_buddhism", aliases = setOf("vajrayana", "tibetan buddhist")),
            OntologyConcept("branch_sikh_khalsa", ConceptCategory.BRANCH, "Khalsa / Amritdhari", parentId = "rel_sikhism", aliases = setOf("khalsa", "amritdhari", "khalsa / amritdhari")),
            OntologyConcept("branch_sikh_sahajdhari", ConceptCategory.BRANCH, "Sahajdhari", parentId = "rel_sikhism", aliases = setOf("sahajdhari")),
            OntologyConcept("branch_spiritual_interfaith", ConceptCategory.BRANCH, "Interfaith Roots", parentId = "rel_spiritual", aliases = setOf("interfaith roots", "interfaith")),
            OntologyConcept("branch_spiritual_contemplative", ConceptCategory.BRANCH, "Contemplative Living", parentId = "rel_spiritual", aliases = setOf("contemplative living")),
            OntologyConcept("branch_agnostic_humanism", ConceptCategory.BRANCH, "Secular Humanism", parentId = "rel_agnostic", aliases = setOf("secular humanism", "humanist")),
            OntologyConcept("branch_atheist_naturalism", ConceptCategory.BRANCH, "Scientific Naturalism", parentId = "rel_atheist", aliases = setOf("scientific naturalism", "naturalism"))
        ).forEach { registerConcept(it, bumpVersion = false) }

        // Ambiguous terms MUST NOT be blindly merged
        registerAmbiguousAlias("orthodox", listOf("branch_christian_orthodox", "branch_jewish_orthodox"))
        registerAmbiguousAlias("أرثوذكس", listOf("branch_christian_orthodox", "branch_jewish_orthodox"))
        registerAmbiguousAlias("ارثوذكس", listOf("branch_christian_orthodox", "branch_jewish_orthodox"))
        registerAmbiguousAlias("أرثوذكسي", listOf("branch_christian_orthodox", "branch_jewish_orthodox"))
        registerAmbiguousAlias("reformed", listOf("school_christian_reformed", "branch_jewish_reform"))
        registerAmbiguousAlias("reform", listOf("branch_jewish_reform", "school_christian_reformed"))
        registerAmbiguousAlias("contemplative", listOf("branch_islam_sufi", "branch_spiritual_contemplative", "school_christian_ignatian"))
        registerAmbiguousAlias("conservative", listOf("branch_jewish_conservative", "branch_christian_catholic"))

        // Structured Beliefs & Practices
        listOf(
            OntologyConcept("belief_monotheism", ConceptCategory.BELIEF, "Monotheistic Faith", aliases = setOf("monotheism", "tawhid", "belief in god", "التوحيد", "الإيمان بالله")),
            OntologyConcept("belief_scripture_centered", ConceptCategory.BELIEF, "Scripture-Centered Guidance", aliases = setOf("quran centered", "bible centered", "torah centered", "scripture guidance", "القرآن", "الكتاب المقدس")),
            OntologyConcept("belief_family_sacred", ConceptCategory.BELIEF, "Marriage & Family Covenant", aliases = setOf("sacred marriage", "nikah", "marriage covenant", "الزواج", "تكوين أسرة", "ميثاق غليظ")),
            OntologyConcept("belief_interfaith_respect", ConceptCategory.BELIEF, "Interfaith Mutual Respect", aliases = setOf("interfaith", "interfaith respect", "pluralism", "تسامح ديني", "احترام الأديان")),
            OntologyConcept("belief_charity_service", ConceptCategory.BELIEF, "Charity & Social Justice", aliases = setOf("zakat", "sadaqah", "tzedakah", "seva", "charity", "الزكاة", "الصدقة", "العمل الخيري")),
            OntologyConcept("belief_ethical_humanism", ConceptCategory.BELIEF, "Ethical & Reason-Led Values", aliases = setOf("ethical humanism", "secular ethics", "reason", "قيم إنسانية")),

            OntologyConcept("practice_regular_prayer", ConceptCategory.PRACTICE, "Daily Prayer", aliases = setOf("daily prayer", "praying regularly", "5 daily prayers", "salah", "الصلاة اليومية", "أصلي يوميا", "practicing regularly")),
            OntologyConcept("practice_halal_dining", ConceptCategory.PRACTICE, "Halal / Zabiha Dining", aliases = setOf("halal", "halal / conscious dining", "zabiha", "طعام حلال", "حلال")),
            OntologyConcept("practice_kosher_dining", ConceptCategory.PRACTICE, "Kosher Dining", aliases = setOf("kosher", "kosher / mindful", "كوشير")),
            OntologyConcept("practice_alcohol_free", ConceptCategory.PRACTICE, "Alcohol-Free Lifestyle", aliases = setOf("no alcohol", "alcohol free", "sober", "لا أشرب الكحول", "بدون كحول")),
            OntologyConcept("practice_modesty", ConceptCategory.PRACTICE, "Modesty & Mindful Conduct", aliases = setOf("modesty", "hijab", "haya", "الحشمة", "الحجاب")),
            OntologyConcept("practice_fasting", ConceptCategory.PRACTICE, "Seasonal Fasting", aliases = setOf("fasting", "ramadan", "yom kippur", "lent", "صيام", "رمضان")),
            OntologyConcept("practice_contemplative_reflection", ConceptCategory.PRACTICE, "Mindful Reflection & Gratitude", aliases = setOf("meditation", "dhikr", "gratitude", "contemplative", "الذكر", "التأمل", "quiet & personal"))
        ).forEach { registerConcept(it, bumpVersion = false) }

        // Hierarchical & Semantic Graph Relationships
        concepts.values.forEach { concept ->
            val pId = concept.parentId
            if (pId != null) {
                val rel = when (concept.category) {
                    ConceptCategory.BRANCH -> OntologyRelationType.HAS_BRANCH
                    ConceptCategory.SCHOOL -> OntologyRelationType.HAS_SCHOOL
                    else -> OntologyRelationType.IS_A
                }
                addRelationship(OntologyEdge(pId, concept.id, rel, 1.0), bumpVersion = false)
            }
        }

        // Cross-branch / school semantic relationships (without hierarchy superiority)
        addRelationship(OntologyEdge("branch_islam_sunni", "branch_islam_sufi", OntologyRelationType.SAME_TRADITION, 0.90), bumpVersion = false)
        addRelationship(OntologyEdge("branch_islam_sunni", "branch_islam_shia", OntologyRelationType.RELATED_TO, 0.92), bumpVersion = false)
        addRelationship(OntologyEdge("branch_islam_sunni", "branch_islam_nondenom", OntologyRelationType.SAME_TRADITION, 0.90), bumpVersion = false)
        addRelationship(OntologyEdge("branch_islam_shia", "branch_islam_nondenom", OntologyRelationType.SAME_TRADITION, 0.84), bumpVersion = false)
        addRelationship(OntologyEdge("school_islam_hanafi", "school_islam_shafii", OntologyRelationType.SAME_TRADITION, 0.94), bumpVersion = false)
        addRelationship(OntologyEdge("school_islam_hanafi", "school_islam_maliki", OntologyRelationType.SAME_TRADITION, 0.94), bumpVersion = false)
        addRelationship(OntologyEdge("school_islam_hanafi", "school_islam_hanbali", OntologyRelationType.SAME_TRADITION, 0.92), bumpVersion = false)
        addRelationship(OntologyEdge("school_islam_shafii", "school_islam_maliki", OntologyRelationType.SAME_TRADITION, 0.94), bumpVersion = false)
        addRelationship(OntologyEdge("school_islam_shafii", "school_islam_hanbali", OntologyRelationType.SAME_TRADITION, 0.92), bumpVersion = false)
        addRelationship(OntologyEdge("school_islam_maliki", "school_islam_hanbali", OntologyRelationType.SAME_TRADITION, 0.92), bumpVersion = false)

        addRelationship(OntologyEdge("branch_christian_catholic", "branch_christian_orthodox", OntologyRelationType.SAME_TRADITION, 0.88), bumpVersion = false)
        addRelationship(OntologyEdge("branch_christian_protestant", "branch_christian_anglican", OntologyRelationType.SAME_TRADITION, 0.92), bumpVersion = false)
        addRelationship(OntologyEdge("branch_christian_protestant", "branch_christian_nondenom", OntologyRelationType.SAME_TRADITION, 0.90), bumpVersion = false)
        addRelationship(OntologyEdge("school_christian_eastern_orthodox", "school_christian_oriental_orthodox", OntologyRelationType.SAME_TRADITION, 0.92), bumpVersion = false)

        // Abrahamic / Philosophical related roots (moderate cross-tradition bridge)
        addRelationship(OntologyEdge("rel_islam", "rel_christianity", OntologyRelationType.RELATED_TO, 0.65), bumpVersion = false)
        addRelationship(OntologyEdge("rel_islam", "rel_judaism", OntologyRelationType.RELATED_TO, 0.65), bumpVersion = false)
        addRelationship(OntologyEdge("rel_christianity", "rel_judaism", OntologyRelationType.RELATED_TO, 0.65), bumpVersion = false)
        addRelationship(OntologyEdge("rel_hinduism", "rel_buddhism", OntologyRelationType.RELATED_TO, 0.62), bumpVersion = false)
        addRelationship(OntologyEdge("rel_hinduism", "rel_sikhism", OntologyRelationType.RELATED_TO, 0.62), bumpVersion = false)
        addRelationship(OntologyEdge("rel_agnostic", "rel_atheist", OntologyRelationType.SEMANTICALLY_SIMILAR_TO, 0.85), bumpVersion = false)
        addRelationship(OntologyEdge("rel_spiritual", "rel_agnostic", OntologyRelationType.RELATED_TO, 0.72), bumpVersion = false)
        addRelationship(OntologyEdge("rel_islam", "rel_spiritual", OntologyRelationType.RELATED_TO, 0.62), bumpVersion = false)
        addRelationship(OntologyEdge("rel_islam", "rel_atheist", OntologyRelationType.DIFFERS_IN, 0.50), bumpVersion = false)
        addRelationship(OntologyEdge("rel_christianity", "rel_atheist", OntologyRelationType.DIFFERS_IN, 0.50), bumpVersion = false)
        addRelationship(OntologyEdge("rel_judaism", "rel_atheist", OntologyRelationType.DIFFERS_IN, 0.50), bumpVersion = false)

        // Link religion/branch -> characteristic beliefs & practices
        addRelationship(OntologyEdge("rel_islam", "belief_monotheism", OntologyRelationType.HAS_BELIEF, 1.0), bumpVersion = false)
        addRelationship(OntologyEdge("rel_islam", "practice_halal_dining", OntologyRelationType.HAS_PRACTICE, 0.9), bumpVersion = false)
        addRelationship(OntologyEdge("rel_christianity", "belief_monotheism", OntologyRelationType.HAS_BELIEF, 1.0), bumpVersion = false)
        addRelationship(OntologyEdge("rel_judaism", "belief_monotheism", OntologyRelationType.HAS_BELIEF, 1.0), bumpVersion = false)
        addRelationship(OntologyEdge("rel_judaism", "practice_kosher_dining", OntologyRelationType.HAS_PRACTICE, 0.9), bumpVersion = false)
        addRelationship(OntologyEdge("rel_agnostic", "belief_ethical_humanism", OntologyRelationType.HAS_BELIEF, 1.0), bumpVersion = false)
        addRelationship(OntologyEdge("rel_atheist", "belief_ethical_humanism", OntologyRelationType.HAS_BELIEF, 1.0), bumpVersion = false)
    }

    companion object {
        const val META_UNKNOWN = "meta_unknown"
        const val META_NOT_SPECIFIED = "meta_not_specified"
        const val META_NO_PARTICULAR_SCHOOL = "meta_no_particular_school"

        val defaultRegistry: ReligiousOntologyRegistry = ReligiousOntologyRegistry()
    }
}
