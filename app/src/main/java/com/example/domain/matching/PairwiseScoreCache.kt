package com.example.domain.matching

import java.util.LinkedHashMap

/**
 * Thread-safe pairwise compatibility score cache keyed by ordered user pair signatures,
 * scoring configuration version, and ontology version.
 *
 * Automatically supports selective per-user invalidation whenever a member edits their
 * profile, religious identity, dating preferences, or when runtime ontology rules update.
 */
class PairwiseScoreCache(
    private val maxEntries: Int = 1024
) {
    private val cache = object : LinkedHashMap<String, ReciprocalScoreResult>(maxEntries + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ReciprocalScoreResult>?): Boolean =
            size > maxEntries
    }
    private val keysByUser = hashMapOf<String, MutableSet<String>>()

    @Synchronized
    fun get(
        manId: String,
        womanId: String,
        manHash: Int,
        womanHash: Int,
        configHash: Int,
        ontologyVersion: String
    ): ReciprocalScoreResult? {
        val key = buildKey(manId, womanId, manHash, womanHash, configHash, ontologyVersion)
        return cache[key]
    }

    @Synchronized
    fun put(
        manId: String,
        womanId: String,
        manHash: Int,
        womanHash: Int,
        configHash: Int,
        ontologyVersion: String,
        result: ReciprocalScoreResult
    ) {
        val key = buildKey(manId, womanId, manHash, womanHash, configHash, ontologyVersion)
        cache[key] = result
        keysByUser.getOrPut(manId) { hashSetOf() }.add(key)
        keysByUser.getOrPut(womanId) { hashSetOf() }.add(key)
    }

    @Synchronized
    fun invalidateForUser(userId: String) {
        val keys = keysByUser.remove(userId) ?: return
        for (k in keys) {
            cache.remove(k)
        }
    }

    @Synchronized
    fun invalidateAll() {
        cache.clear()
        keysByUser.clear()
    }

    @Synchronized
    fun size(): Int = cache.size

    private fun buildKey(
        manId: String,
        womanId: String,
        manHash: Int,
        womanHash: Int,
        configHash: Int,
        ontologyVersion: String
    ): String = "$manId|$womanId|$manHash|$womanHash|$configHash|$ontologyVersion"

    companion object {
        val shared: PairwiseScoreCache = PairwiseScoreCache()
    }
}
