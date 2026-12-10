package com.example.domain.matching.semantic

import java.security.MessageDigest
import java.util.LinkedHashMap
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Pluggable multilingual contextual embedding provider.
 *
 * Production backends or on-device TFLite runners (e.g. `multilingual-e5-small`,
 * `paraphrase-multilingual-MiniLM-L12-v2`) can implement this interface without modifying
 * scoring pipelines or storing credentials in client source code.
 */
interface SemanticEmbeddingProvider {
    val modelId: String
    val dimensions: Int
    fun embed(text: String, languageHint: String? = null): List<Double>
}

data class SemanticSimilarityResult(
    val rawCosine: Double,
    val adjustedCompatibility: Double,
    val polarityConflictDetected: Boolean,
    val polarityNote: String? = null,
    val sharedConceptAxes: List<String> = emptyList(),
    val modelId: String
)

/**
 * Thread-safe LRU cache storing normalized embeddings keyed by `(modelId, sha256(normalizedText))`.
 */
class SemanticEmbeddingCache(
    private val maxEntries: Int = 512
) {
    private val map = object : LinkedHashMap<String, List<Double>>(maxEntries + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Double>>?): Boolean =
            size > maxEntries
    }

    @Synchronized
    fun get(modelId: String, textHash: String): List<Double>? =
        map["$modelId:$textHash"]

    @Synchronized
    fun put(modelId: String, textHash: String, vector: List<Double>) {
        if (vector.isNotEmpty()) {
            map["$modelId:$textHash"] = vector
        }
    }

    @Synchronized
    fun clear() {
        map.clear()
    }

    @Synchronized
    fun size(): Int = map.size
}

/**
 * Zero-dependency deterministic multilingual contextual embedding provider.
 *
 * Allocates the first 48 dimensions to cross-lingual Arabic/English/Arabizi religious,
 * practice, family, and relationship concept axes so equivalent cross-lingual descriptions
 * align closely, and allocates the remaining 48 dimensions to character subword trigrams
 * for lexical nuance.
 */
class MultilingualLexiconEmbeddingProvider(
    override val modelId: String = DEFAULT_MODEL_ID
) : SemanticEmbeddingProvider {

    override val dimensions: Int = 96

    private val semanticAxes: List<Pair<String, Set<String>>> = listOf(
        "prayer_devotion" to setOf("pray", "prayer", "prayers", "praying", "salah", "salat", "namaz", "worship", "duaa", "dua", "صلاه", "صلاة", "اصلي", "نصلي", "دعاء", "9alat", "عباده"),
        "daily_practicing" to setOf("daily", "regular", "regularly", "observant", "practicing", "committed", "five", "devout", "يوميا", "دائما", "ملتزم", "منتظم", "محافظ", "متدين"),
        "halal_mindful" to setOf("halal", "zabiha", "dhabiha", "tayyib", "حلال", "ذبيحه", "7alal"),
        "kosher_mindful" to setOf("kosher", "kashrut", "shabbat", "كوشير", "سبت"),
        "fasting_observance" to setOf("fast", "fasting", "ramadan", "sawm", "lent", "yom", "صيام", "صوم", "رمضان"),
        "family_marriage" to setOf("marriage", "nikah", "spouse", "partner", "family", "children", "kids", "home", "life", "زواج", "اسره", "أسرة", "عائله", "اولاد", "اطفال", "شريك"),
        "scripture_study" to setOf("quran", "bible", "torah", "scripture", "hadith", "sunnah", "gospel", "vedas", "قران", "القران", "سنه", "انجيل", "توراه", "كتاب"),
        "charity_service" to setOf("charity", "zakat", "sadaqah", "tzedakah", "seva", "volunteer", "service", "kindness", "زكاه", "صدقه", "خير", "تطوع", "خدمه"),
        "contemplative_calm" to setOf("quiet", "stillness", "reflection", "gratitude", "meditation", "dhikr", "sufi", "mindful", "peace", "تامل", "ذكر", "شكر", "هدوء", "سكينه", "صوفي"),
        "community_gathering" to setOf("mosque", "masjid", "church", "synagogue", "temple", "community", "jummah", "congregation", "مسجد", "جامع", "كنيسه", "معبد", "جماعه"),
        "modesty_ethics" to setOf("modesty", "modest", "hijab", "haya", "integrity", "honesty", "respect", "حشمه", "حجاب", "حياء", "احترام", "صدق"),
        "interfaith_open" to setOf("interfaith", "open", "pluralism", "respect", "universal", "diverse", "منفتح", "تسامح", "تنوع"),
        "secular_humanist" to setOf("secular", "humanism", "reason", "science", "scientific", "agnostic", "atheist", "philosophy", "علماني", "انسانيه", "عقل", "فلسفه", "علم"),
        "alcohol_free" to setOf("sober", "alcohol", "avoid", "abstain", "clean", "كحول", "خمر", "ممتنع"),
        "traditional_heritage" to setOf("traditional", "heritage", "elders", "roots", "culture", "cultural", "تقليدي", "تراث", "عادات", "اهل"),
        "sunni_hanafi_axis" to setOf("sunni", "hanafi", "7anafi", "shafii", "shaf3i", "maliki", "hanbali", "سني", "حنفي", "شافعي", "مالكي", "حنبلي"),
        "shia_axis" to setOf("shia", "jafari", "twelver", "ismaili", "zaydi", "شيعي", "جعفري", "اسماعيلي", "اثنا", "زيدي"),
        "christian_axis" to setOf("christian", "catholic", "protestant", "orthodox", "anglican", "coptic", "مسيحي", "كاثوليكي", "بروتستانتي", "ارثوذكسي", "قبطي"),
        "jewish_axis" to setOf("jewish", "judaism", "conservative", "reform", "masorti", "يهودي", "يهوديه"),
        "dharmic_axis" to setOf("hindu", "buddhist", "sikh", "dharma", "karma", "yoga", "zen", "vedanta", "هندوسي", "بوذي", "سيخي"),
        "intellectual_arts" to setOf("architecture", "books", "bookshops", "literature", "history", "art", "design", "music", "عماره", "كتب", "ادب", "تاريخ", "فن"),
        "travel_nature" to setOf("travel", "nature", "walks", "tea", "coffee", "cooking", "culinary", "سفر", "طبيعه", "مشي", "شاي", "قهوه")
    )

    override fun embed(text: String, languageHint: String?): List<Double> {
        val vec = DoubleArray(dimensions)
        if (text.isBlank()) return vec.toList()

        val tokens = MultilingualNormalizer.tokenizeNormalizedWithStems(text)
        val polarity = MultilingualNormalizer.analyzeCommitmentPolarity(text)

        // Concept axes [0..47]
        for (i in semanticAxes.indices) {
            val (axisName, lexicon) = semanticAxes[i]
            val hits = tokens.count { it in lexicon }
            if (hits > 0) {
                val baseIdx = (i * 2) % 48
                val sign = if (axisName == "prayer_devotion" &&
                    polarity.practiceSignals["prayer"] == CommitmentPolarity.NEGATED_OR_ABSTAIN
                ) {
                    -1.0
                } else if (axisName == "daily_practicing" &&
                    polarity.overallPolarity == CommitmentPolarity.NEGATED_OR_ABSTAIN
                ) {
                    -0.9
                } else {
                    1.0
                }
                val mag = (1.0 + kotlin.math.ln(hits.toDouble())).coerceAtMost(2.5)
                vec[baseIdx] += sign * mag * 1.4
                vec[(baseIdx + 1) % 48] += sign * mag * 0.7
            }
        }

        // Character trigram hashing over [48..95]
        val compact = MultilingualNormalizer.normalizeArabiziAndTransliteration(text)
        val padded = " $compact "
        if (padded.length >= 3) {
            for (i in 0..padded.length - 3) {
                val trigram = padded.substring(i, i + 3)
                val bucket = 48 + (abs(trigram.hashCode()) % 48)
                vec[bucket] += 0.35
            }
        }

        return l2Normalize(vec)
    }

    private fun l2Normalize(arr: DoubleArray): List<Double> {
        var normSq = 0.0
        for (v in arr) normSq += v * v
        if (normSq <= 1e-12) return arr.toList()
        val norm = sqrt(normSq)
        return arr.map { it / norm }
    }

    companion object {
        const val DEFAULT_MODEL_ID = "oryn-multilingual-lexicon-v1"
    }
}

/**
 * Evaluates multilingual semantic similarity between rich profile worldviews/descriptions,
 * backed by embedding caching and a strict commitment-polarity conflict guard.
 */
class SemanticEmbeddingMatcher(
    val provider: SemanticEmbeddingProvider = MultilingualLexiconEmbeddingProvider(),
    private val cache: SemanticEmbeddingCache = SemanticEmbeddingCache()
) {

    fun getOrComputeEmbedding(
        rawText: String,
        cachedVector: List<Double> = emptyList(),
        cachedTextHash: String = "",
        cachedModelId: String = ""
    ): Pair<List<Double>, String> {
        val textHash = sha256(MultilingualNormalizer.normalize(rawText))
        if (cachedVector.size == provider.dimensions &&
            cachedTextHash == textHash &&
            cachedModelId == provider.modelId
        ) {
            cache.put(provider.modelId, textHash, cachedVector)
            return cachedVector to textHash
        }
        cache.get(provider.modelId, textHash)?.let { hit ->
            return hit to textHash
        }
        val computed = provider.embed(rawText)
        cache.put(provider.modelId, textHash, computed)
        return computed to textHash
    }

    fun evaluateSemanticCompatibility(
        textA: String,
        textB: String,
        cachedVecA: List<Double> = emptyList(),
        cachedHashA: String = "",
        cachedModelA: String = "",
        cachedVecB: List<Double> = emptyList(),
        cachedHashB: String = "",
        cachedModelB: String = ""
    ): SemanticSimilarityResult {
        if (textA.isBlank() || textB.isBlank()) {
            return SemanticSimilarityResult(
                rawCosine = 0.0,
                adjustedCompatibility = 0.0,
                polarityConflictDetected = false,
                modelId = provider.modelId
            )
        }

        val (vecA, _) = getOrComputeEmbedding(textA, cachedVecA, cachedHashA, cachedModelA)
        val (vecB, _) = getOrComputeEmbedding(textB, cachedVecB, cachedHashB, cachedModelB)

        val cosine = cosineSimilarity(vecA, vecB).coerceIn(-1.0, 1.0)
        // Map [-1, 1] -> [0, 1] softly for non-negated comparison, preserving 0 floor
        val baseScore = cosine.coerceIn(0.0, 1.0)

        val polA = MultilingualNormalizer.analyzeCommitmentPolarity(textA)
        val polB = MultilingualNormalizer.analyzeCommitmentPolarity(textB)

        // Check practice-specific polarity conflict (e.g. "pray daily" vs "never pray")
        val conflictingPractices = mutableListOf<String>()
        for ((practice, stateA) in polA.practiceSignals) {
            val stateB = polB.practiceSignals[practice] ?: continue
            if ((stateA == CommitmentPolarity.AFFIRMED && stateB == CommitmentPolarity.NEGATED_OR_ABSTAIN) ||
                (stateB == CommitmentPolarity.AFFIRMED && stateA == CommitmentPolarity.NEGATED_OR_ABSTAIN)
            ) {
                conflictingPractices += practice
            }
        }
        val overallPolarityClash =
            (polA.overallPolarity == CommitmentPolarity.AFFIRMED && polB.overallPolarity == CommitmentPolarity.NEGATED_OR_ABSTAIN) ||
                (polB.overallPolarity == CommitmentPolarity.AFFIRMED && polA.overallPolarity == CommitmentPolarity.NEGATED_OR_ABSTAIN)

        val polarityConflict = conflictingPractices.isNotEmpty() || overallPolarityClash
        val adjusted = if (polarityConflict) {
            (baseScore * 0.16).coerceIn(0.0, 0.18)
        } else {
            baseScore
        }

        val polarityNote = when {
            conflictingPractices.isNotEmpty() ->
                "Divergent commitment detected on ${conflictingPractices.joinToString(", ") { it.replace('_', ' ') }}"
            overallPolarityClash ->
                "Divergent religious commitment polarity detected"
            else -> null
        }

        return SemanticSimilarityResult(
            rawCosine = baseScore,
            adjustedCompatibility = adjusted,
            polarityConflictDetected = polarityConflict,
            polarityNote = polarityNote,
            modelId = provider.modelId
        )
    }

    fun cacheSize(): Int = cache.size()

    fun clearCache() = cache.clear()

    companion object {
        val defaultMatcher: SemanticEmbeddingMatcher = SemanticEmbeddingMatcher()

        fun cosineSimilarity(a: List<Double>, b: List<Double>): Double {
            if (a.isEmpty() || a.size != b.size) return 0.0
            var dot = 0.0
            var magA = 0.0
            var magB = 0.0
            for (i in a.indices) {
                dot += a[i] * b[i]
                magA += a[i] * a[i]
                magB += b[i] * b[i]
            }
            val denom = sqrt(magA) * sqrt(magB)
            return if (denom <= 1e-12) 0.0 else (dot / denom).coerceIn(-1.0, 1.0)
        }

        fun sha256(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
