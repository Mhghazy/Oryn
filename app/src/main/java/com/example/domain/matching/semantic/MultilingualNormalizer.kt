package com.example.domain.matching.semantic

import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class CommitmentPolarity {
    AFFIRMED,
    MODERATE_OR_OPEN,
    NEGATED_OR_ABSTAIN,
    NEUTRAL
}

data class PolarityAnalysis(
    val overallPolarity: CommitmentPolarity,
    val practiceSignals: Map<String, CommitmentPolarity>,
    val negationTokensFound: List<String>
)

/**
 * Multilingual text normalization, Arabic/transliteration/Arabizi folding,
 * bounded fuzzy matching, and commitment-polarity detection.
 *
 * Designed so English, Arabic, mixed transliteration, and Arabizi forms
 * normalize deterministically without external network calls.
 */
object MultilingualNormalizer {

    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val arabicTashkeelRegex = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")
    private val arabicTatweelRegex = Regex("\\u0640+")
    private val apostropheAndHamzaMarksRegex = Regex("['’`´ʻʼʿʾˈ]")
    private val punctuationToSpaceRegex = Regex("[^\\p{L}\\p{Nd}\\s]")
    private val whitespaceRegex = Regex("\\s+")
    private val arabicCharRegex = Regex("[\\u0600-\\u06FF]")

    private val latinPrefixArticleRegex = Regex("^(al|el|ul)[\\s-]+")

    private val negationCues = setOf(
        "not", "never", "no", "none", "non", "without", "dont", "don't", "doesnt",
        "doesn't", "didnt", "didn't", "rarely", "avoid", "avoids", "avoiding",
        "abstain", "abstains", "stopped", "lapsed", "ex", "anti",
        "لا", "غير", "بدون", "ابدا", "مش", "ما", "لست", "ليس", "ترك", "متوقف", "منقطع",
        "mish", "mesh", "mafi", "bidon", "bidun", "ghayr", "la"
    )

    private val strongAffirmationCues = setOf(
        "daily", "always", "regular", "regularly", "strict", "strictly", "committed",
        "observant", "practicing", "devout", "five", "5x", "halal", "kosher",
        "دائما", "يوميا", "منتظم", "ملتزم", "محافظ", "اصلي", "حلال", "كوشير",
        "dayman", "yawmiyan", "moltazim", "multazim"
    )

    private val moderateCues = setOf(
        "sometimes", "occasionally", "moderate", "growing", "cultural", "culturally",
        "quiet", "flexible", "open", "exploring", "occasionally",
        "احيانا", "معتدل", "ثقافي", "مرن", "منفتح"
    )

    private val practiceAnchorLexicon: Map<String, Set<String>> = mapOf(
        "prayer" to setOf("pray", "prayer", "prayers", "praying", "salah", "salat", "namaz", "صلاه", "صلاة", "اصلي", "نصلي", "صلاوات", "9alat", "salah"),
        "diet_halal" to setOf("halal", "zabiha", "dhabiha", "حلال", "ذبيحه", "ذبح", "7alal"),
        "diet_kosher" to setOf("kosher", "kashrut", "كوشير"),
        "fasting" to setOf("fast", "fasting", "ramadan", "sawm", "roza", "صوم", "صيام", "رمضان"),
        "alcohol_free" to setOf("alcohol", "drink", "drinking", "wine", "beer", "خمر", "كحول", "شرب"),
        "community_worship" to setOf("mosque", "masjid", "church", "synagogue", "temple", "gurdwara", "friday", "jummah", "sunday", "shabbat", "مسجد", "جامع", "كنيسه", "معبد", "جمعه"),
        "faith_identity" to setOf("religious", "faith", "spiritual", "muslim", "christian", "jewish", "hindu", "buddhist", "sikh", "متدين", "ديني", "روحي", "مسلم", "مسيحي", "يهودي")
    )

    fun normalize(raw: String): String {
        if (raw.isBlank()) return ""
        var text = Normalizer.normalize(raw, Normalizer.Form.NFKC)
        text = text.lowercase(Locale.ROOT)
        text = arabicTatweelRegex.replace(text, "")
        text = arabicTashkeelRegex.replace(text, "")
        text = normalizeArabicLetters(text)

        // Strip Latin diacritics after NFKD decomposition without breaking Arabic letters
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        text = combiningMarksRegex.replace(decomposed, "")
        text = Normalizer.normalize(text, Normalizer.Form.NFKC)

        text = apostropheAndHamzaMarksRegex.replace(text, "")
        text = punctuationToSpaceRegex.replace(text, " ")
        text = whitespaceRegex.replace(text, " ").trim()
        return text
    }

    fun normalizeArabicLetters(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ى' -> 'ي'
                    'ؤ' -> 'و'
                    'ئ' -> 'ي'
                    'ة' -> 'ه'
                    'ک' -> 'ك'
                    'ی' -> 'ي'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun containsArabicScript(text: String): Boolean = arabicCharRegex.containsMatchIn(text)

    /**
     * Converts Arabizi / informal Latinized Arabic expressions into normalized Latin stems.
     * Example: "7anafi" -> "hanafi", "shaf3i" -> "shafi", "9ufi" -> "sufi", "al-hanafy" -> "hanafi".
     */
    fun normalizeArabiziAndTransliteration(raw: String): String {
        val base = normalize(raw)
        if (base.isBlank()) return ""
        val tokens = base.split(' ').mapNotNull { token ->
            val stripped = stripDefiniteArticle(token)
            if (stripped.isBlank()) return@mapNotNull null
            if (containsArabicScript(stripped)) {
                stripped
            } else {
                foldLatinTransliterationToken(stripped)
            }
        }
        return tokens.joinToString(" ").trim()
    }

    fun stripDefiniteArticle(token: String): String {
        var t = token.trim()
        if (t.startsWith("ال") && t.length >= 4) {
            t = t.substring(2)
        }
        t = latinPrefixArticleRegex.replace(t, "")
        if ((t.startsWith("al") || t.startsWith("el")) && t.length >= 6 &&
            t != "alcohol" && t != "always" && t != "alive"
        ) {
            // Only strip fused al-/el- if remainder looks meaningful (>= 4 chars)
            val candidate = t.substring(2)
            if (candidate.length >= 4 && !candidate.startsWith("l")) {
                t = candidate
            }
        }
        return t
    }

    private fun foldLatinTransliterationToken(token: String): String {
        val sb = StringBuilder(token.length + 2)
        for (i in token.indices) {
            val ch = token[i]
            when (ch) {
                '7' -> sb.append('h')
                '3' -> sb.append('a')
                '2' -> Unit // glottal stop hamza dropped in normalized stem
                '5' -> sb.append("kh")
                '6' -> sb.append('t')
                '8' -> sb.append("gh")
                '9' -> sb.append('s')
                else -> sb.append(ch)
            }
        }
        var folded = sb.toString()
        // Normalize trailing "y" -> "i" for Arabic nisba adjectives (hanafy -> hanafi, malky -> malki)
        if (folded.length >= 5 && folded.endsWith("y") && !folded.endsWith("ey") && !folded.endsWith("ay")) {
            folded = folded.dropLast(1) + "i"
        }
        // Collapse consecutive duplicate vowels from elongated transliteration (shafii -> shafi)
        folded = folded.replace(Regex("([aeiou])\\1+"), "$1")
        return folded
    }

    fun tokenize(raw: String): List<String> {
        val normalized = normalize(raw)
        if (normalized.isBlank()) return emptyList()
        return normalized.split(' ').filter { it.isNotBlank() }
    }

    fun tokenizeNormalizedWithStems(raw: String): List<String> {
        val tokens = tokenize(raw)
        val out = LinkedHashSet<String>(tokens.size * 2)
        for (t in tokens) {
            out += t
            val stripped = stripDefiniteArticle(t)
            if (stripped.isNotBlank()) {
                out += stripped
                if (!containsArabicScript(stripped)) {
                    out += foldLatinTransliterationToken(stripped)
                }
            }
        }
        return out.toList()
    }

    /**
     * Optimal String Alignment (restricted Damerau-Levenshtein) distance for typo tolerance.
     */
    fun damerauLevenshteinDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val lenA = a.length
        val lenB = b.length
        val dp = Array(lenA + 1) { IntArray(lenB + 1) }
        for (i in 0..lenA) dp[i][0] = i
        for (j in 0..lenB) dp[0][j] = j

        for (i in 1..lenA) {
            for (j in 1..lenB) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + cost)
                }
                dp[i][j] = best
            }
        }
        return dp[lenA][lenB]
    }

    fun isBoundedFuzzyMatch(candidate: String, alias: String): Boolean {
        if (candidate.isBlank() || alias.isBlank()) return false
        if (candidate == alias) return true
        val maxLen = max(candidate.length, alias.length)
        val minLen = min(candidate.length, alias.length)
        if (minLen < 4) return false
        if (abs(candidate.length - alias.length) > 2) return false
        val maxAllowedDistance = when {
            maxLen <= 5 -> 1
            else -> 2
        }
        return damerauLevenshteinDistance(candidate, alias) <= maxAllowedDistance
    }

    /**
     * Analyzes commitment polarity and negation cues in English, Arabic, and Arabizi
     * so negated statements ("never pray", "لا أصلي", "non-practicing") are never mistaken
     * for positive adherence ("pray daily", "أصلي يوميا").
     */
    fun analyzeCommitmentPolarity(rawText: String): PolarityAnalysis {
        if (rawText.isBlank()) {
            return PolarityAnalysis(CommitmentPolarity.NEUTRAL, emptyMap(), emptyList())
        }
        val normalized = normalize(rawText)
        val rawTokens = normalized.split(' ').filter { it.isNotBlank() }
        val expandedTokens = rawTokens.map { t ->
            if (containsArabicScript(t)) stripDefiniteArticle(t) else foldLatinTransliterationToken(stripDefiniteArticle(t))
        }

        val foundNegations = mutableListOf<String>()
        var hasGlobalNegation = false
        var hasStrongAffirm = false
        var hasModerate = false

        for (i in expandedTokens.indices) {
            val tok = expandedTokens[i]
            val rawTok = rawTokens[i]
            if (tok in negationCues || rawTok in negationCues ||
                rawTok.startsWith("non") && rawTok.length > 4 && rawTok.startsWith("non")
            ) {
                if (tok != "no" && tok != "la" || i + 1 < expandedTokens.size) {
                    hasGlobalNegation = true
                    foundNegations += rawTok
                }
            } else if (tok in strongAffirmationCues || rawTok in strongAffirmationCues) {
                hasStrongAffirm = true
            } else if (tok in moderateCues || rawTok in moderateCues) {
                hasModerate = true
            }
        }

        val practiceSignals = linkedMapOf<String, CommitmentPolarity>()
        for ((anchor, keywords) in practiceAnchorLexicon) {
            val hitIndices = expandedTokens.indices.filter { idx ->
                val t = expandedTokens[idx]
                val r = rawTokens[idx]
                t in keywords || r in keywords
            }
            if (hitIndices.isNotEmpty()) {
                var anchorNegated = false
                var anchorAffirmed = false
                var anchorModerate = false
                for (hitIdx in hitIndices) {
                    val windowStart = (hitIdx - 3).coerceAtLeast(0)
                    val windowEnd = (hitIdx + 2).coerceAtMost(expandedTokens.lastIndex)
                    for (w in windowStart..windowEnd) {
                        val wt = expandedTokens[w]
                        val wr = rawTokens[w]
                        if (wt in negationCues || wr in negationCues || wr == "not" || wr == "never") {
                            anchorNegated = true
                        } else if (wt in strongAffirmationCues || wr in strongAffirmationCues) {
                            anchorAffirmed = true
                        } else if (wt in moderateCues || wr in moderateCues) {
                            anchorModerate = true
                        }
                    }
                }
                practiceSignals[anchor] = when {
                    anchorNegated -> CommitmentPolarity.NEGATED_OR_ABSTAIN
                    anchorModerate -> CommitmentPolarity.MODERATE_OR_OPEN
                    anchorAffirmed || !hasGlobalNegation -> CommitmentPolarity.AFFIRMED
                    else -> CommitmentPolarity.NEGATED_OR_ABSTAIN
                }
            }
        }

        val overall = when {
            practiceSignals.values.any { it == CommitmentPolarity.NEGATED_OR_ABSTAIN } ->
                CommitmentPolarity.NEGATED_OR_ABSTAIN
            hasGlobalNegation && !hasStrongAffirm -> CommitmentPolarity.NEGATED_OR_ABSTAIN
            hasModerate && !hasStrongAffirm -> CommitmentPolarity.MODERATE_OR_OPEN
            hasStrongAffirm && !hasGlobalNegation -> CommitmentPolarity.AFFIRMED
            practiceSignals.isNotEmpty() -> CommitmentPolarity.AFFIRMED
            else -> CommitmentPolarity.NEUTRAL
        }

        return PolarityAnalysis(
            overallPolarity = overall,
            practiceSignals = practiceSignals,
            negationTokensFound = foundNegations.distinct()
        )
    }
}
