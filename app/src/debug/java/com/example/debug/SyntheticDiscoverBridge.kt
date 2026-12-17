package com.example.debug

import com.example.data.OrynFakePoolSeedData
import com.example.domain.model.DiscoveryProfile

/**
 * Debug-only bridge supplying the 100 local synthetic scenario cohort (for automated verification)
 * and the 1,000 randomized preference-based profiles directly into Demo Discover.
 */
object SyntheticDiscoverBridge {
    const val IS_AVAILABLE: Boolean = true

    private val defaultCohort: List<SyntheticRecordWrapper> by lazy {
        SyntheticScenarioSuite.generateLocalCohort()
    }

    private val scenarioByUserId: Map<String, String> by lazy {
        defaultCohort.associate { it.profile.userId to it.scenario }
    }

    private val cachedProfiles: List<DiscoveryProfile> by lazy {
        defaultCohort.map { it.profile }
    }

    @Volatile
    private var cachedRandom1000: List<DiscoveryProfile>? = null

    fun syntheticDiscoverProfiles(): List<DiscoveryProfile> = cachedProfiles

    fun random1000DiscoverProfiles(): List<DiscoveryProfile> =
        cachedRandom1000 ?: synchronized(this) {
            cachedRandom1000 ?: OrynFakePoolSeedData
                .allSeedableAppPoolRecords(seed = 20261217L)
                .map { it.profile }
                .also { cachedRandom1000 = it }
        }

    fun regenerateRandom1000Profiles(): List<DiscoveryProfile> =
        synchronized(this) {
            OrynFakePoolSeedData
                .allSeedableAppPoolRecords(seed = System.nanoTime())
                .map { it.profile }
                .also { cachedRandom1000 = it }
        }

    fun isSyntheticProfile(userId: String): Boolean =
        userId.startsWith("syn_") || scenarioByUserId.containsKey(userId)

    fun scenarioFor(userId: String): String? =
        if (userId.startsWith("syn_pool1000_")) "random_pool"
        else scenarioByUserId[userId]
}
