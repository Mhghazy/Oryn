# ORYN Hybrid Religious & Semantic Compatibility Engine (`oryn.hybrid.v3`)

## 1. Architecture Pipeline

ORYN evaluates every potential introduction through an 8-stage modular pipeline inside `com.example.domain.matching`:

1. **Multilingual Input Normalization (`MultilingualNormalizer`)**:
   - NFKC Unicode normalization, case folding, Arabic diacritic/tashkeel & tatweel stripping, Arabic letter unification (`أ/إ/آ -> ا`, `ى -> ي`, `ة -> ه`, `ؤ -> و`, `ئ -> ي`), definite-article stripping (`ال`, `al-`, `el-`), Arabizi digit folding (`7 -> h`, `3 -> a`, `5 -> kh`, `6 -> t`, `8 -> gh`, `9 -> s`), bounded Damerau-Levenshtein typo tolerance, and multilingual negation/polarity analysis.
2. **Canonical Semantic Identity Resolution (`ReligiousOntologyRegistry.resolve`)**:
   - Resolves English, Arabic, transliteration, and Arabizi into language-independent canonical IDs (e.g., `"Hanafi"`, `"حنفي"`, `"المذهب الحنفي"`, `"Hanafy"`, `"7anafi"` -> `school_islam_hanafi`).
   - Preserves ambiguity for cross-tradition terms (`"Orthodox"`, `"Reformed"`, `"Contemplative"`, `"Conservative"`) and returns `CandidateInterpretation` choices + clarification prompt unless disambiguated by a parent tier.
   - Maps `"Unknown"`, `"Not specified"`, and `"No particular school"` to explicit `META_UNKNOWN` concepts rather than fabricating identities.
3. **Extensible Religious Knowledge Graph / Ontology (`ReligiousOntologyRegistry`)**:
   - Supports `Religion -> Branch -> School -> Beliefs -> Practices` via typed edges (`IS_A`, `HAS_BRANCH`, `HAS_SCHOOL`, `SAME_TRADITION`, `RELATED_TO`, `HAS_BELIEF`, `HAS_PRACTICE`, `DIFFERS_IN`, `SEMANTICALLY_SIMILAR_TO`).
   - Supports runtime extension via `registerConcept`, `addAliases`, `addRelationship`, and Firestore document overlays (`loadFromDocumentMap` from `/religious_ontology/{conceptId}`) without recompilation.
   - Neutral across religions with zero moral or theological superiority weighting.
4. **Multilingual Contextual Semantic Matching (`SemanticEmbeddingMatcher`)**:
   - Pluggable `SemanticEmbeddingProvider` interface (defaulting to the zero-key 96-dimensional `MultilingualLexiconEmbeddingProvider`, with optional cached profile vectors persisted on `/profiles/{uid}`).
   - Backed by `SemanticEmbeddingCache` (thread-safe LRU) and a **Commitment Polarity Conflict Guard** preventing negated practice statements (`"I never pray"`, `"لا أصلي أبدا"`) from scoring high against devout statements (`"I pray daily"`, `"أصلي يوميا"`).
5. **Mutual Hard-Constraint Eligibility (`MutualEligibilityEvaluator`)**:
   - Enforces strict `Man <-> Woman` binary bipartition (`GenderPartitioner`), safety blocks/passes, verification, age window, distance/worldwide reach, dating preference dealbreakers, rejected traditions/branches/schools, `requireSameReligion`/`Branch`/`School`, `requiredBeliefs`/`Practices`, `acceptedMarriageIntentions`, and `acceptUnknownReligiousDetails`.
   - `MutuallyEligible(A, B) = Eligible(A -> B) AND Eligible(B -> A)`.
6. **Weighted Multi-Criteria Directional & Reciprocal Scoring (`ReciprocalCompatibilityScorer`)**:
   - Computes normalized weighted combinations across `FAITH_ALIGN`, `PRACTICE_LIFESTYLE`, `SHARED_INTERESTS`, `SEMANTIC_IDENTITY`, `GEOGRAPHIC_PROXIMITY`, `LIFE_CHAPTER`, `BACKGROUND_DEPTH`, and optional `BELIEFS_VALUES`, `FAMILY_EXPECTATIONS`, `RELATIONSHIP_GOALS`.
   - Applies configurable `MissingDataPolicy` (`NEUTRAL_CONFIDENCE`, `PENALTY`, `RENORMALIZE_CONFIDENCE`), clamps `[0.0, 100.0]`, and aggregates `S(A -> B)` and `S(B -> A)` via geometric mean (default), weighted arithmetic mean, or minimum.
   - Produces grounded `explanationText` and itemized 0..100 sub-scores (`religionScore`, `branchScore`, `schoolScore`, `beliefScore`, `practiceScore`, `familyExpectationScore`, `relationshipGoalScore`, `semanticSimilarityScore`, `dataCompletenessScore`).
7. **Deterministic Ranking, Caching & Optional Bipartite Matching**:
   - `PairwiseScoreCache` caches reciprocal evaluations by ordered pair signatures + config hash + ontology version, with selective per-user invalidation on profile/preference edits.
   - `DeterministicDiscoveryRanker` sorts by reciprocal score, distance, verification, and user ID; `BipartiteCohortMatcher` supports optional cohort matching (`GREEDY_MAX_WEIGHT`, `MAX_CARDINALITY_MAX_WEIGHT`).

## 2. Firestore Schema & Security Guarantees

- **`/users/{userId}`**: Stores private partner constraints (`acceptedBranches/Schools`, `rejectedTraditions/Branches/Schools`, `requiredBeliefs/Practices`, `acceptedMarriageIntentions`, `requireSameReligion/Branch/School`, `acceptUnknownReligiousDetails`, `scoringWeights`) under strict `isOwner(userId)` + schema validation.
- **`/profiles/{userId}`**: Stores public canonical worldview IDs (`religionId`, `branchId`, `schoolId`, `secondarySchoolIds`), structured `beliefs`, `religiousPractices`, `marriageIntention`, `familyExpectations`, `languagePreferences`, and cached embedding fields (`cachedProfileEmbedding`, `embeddingTextHash`, `embeddingModelId`).
- **`/religious_ontology/{conceptId}`**: Signed-in read-only runtime ontology overlay; client writes denied (`allow write: if false`).
- **`/compatibility_scores/{scoreId}`**: Participant-scoped read access only; client writes denied (`allow write: if false`) so compatibility scores cannot be forged client-side.
