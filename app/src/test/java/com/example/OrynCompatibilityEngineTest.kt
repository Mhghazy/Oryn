package com.example

import com.example.data.OrynDemoSeedData
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrynCompatibilityEngineTest {

    @Test
    fun `rule based genderMatch returns 1 only for strict Man and Woman pair and 0 otherwise`() {
        assertEquals(1, OrynCompatibilityEngine.genderMatch("Man", "Woman"))
        assertEquals(1, OrynCompatibilityEngine.genderMatch("Woman", "Man"))
        assertEquals(1, OrynCompatibilityEngine.genderMatch(" man ", "WOMAN"))

        assertEquals(0, OrynCompatibilityEngine.genderMatch("Non-binary", "Woman"))
        assertEquals(0, OrynCompatibilityEngine.genderMatch("Man", "Non-binary"))
        assertEquals(0, OrynCompatibilityEngine.genderMatch("Man", "Man"))
        assertEquals(0, OrynCompatibilityEngine.genderMatch("Woman", "Woman"))
        assertEquals(0, OrynCompatibilityEngine.genderMatch(" woman ", "Woman"))
        assertEquals(0, OrynCompatibilityEngine.genderMatch("", "Woman"))
        assertEquals(0, OrynCompatibilityEngine.genderMatch("Man", "  "))
    }

    @Test
    fun `isGenderCompatible rejects Everyone and enforces strict opposite binary preference`() {
        val manWithEveryone = DiscoveryProfile(
            userId = "man_everyone",
            gender = "Man",
            interestedIn = listOf("Everyone")
        )
        val manWithWoman = DiscoveryProfile(
            userId = "man_valid",
            gender = "Man",
            interestedIn = listOf("Woman")
        )
        val womanCandidate = DiscoveryProfile(userId = "w1", gender = "Woman")
        val manCandidate = DiscoveryProfile(userId = "m1", gender = "Man")

        assertEquals(1, OrynCompatibilityEngine.genderMatch(manWithEveryone, womanCandidate))
        assertFalse(OrynCompatibilityEngine.isGenderCompatible(manWithEveryone, womanCandidate))
        assertFalse(OrynCompatibilityEngine.isGenderCompatible(manWithEveryone, manCandidate))

        assertTrue(OrynCompatibilityEngine.isGenderCompatible(manWithWoman, womanCandidate))
        assertFalse(OrynCompatibilityEngine.isGenderCompatible(manWithWoman, manCandidate))
    }

    @Test
    fun `man signed in sees only profiles of women`() {
        val manProfile = DiscoveryProfile(
            userId = "custom_man_1",
            displayName = "Omar",
            age = 30L,
            gender = "Man",
            interestedIn = defaultInterestedInForGender("Man"),
            latitude = 51.5203,
            longitude = -0.1554
        )
        val acc = UserAccount(userId = manProfile.userId, minAge = 20, maxAge = 45, maxDistanceKm = 100, openToAllTraditions = true)
        val ranked = OrynCompatibilityEngine.filterAndRank(
            account = acc,
            myProfile = manProfile,
            candidates = OrynDemoSeedData.allDemoCandidates(),
            excludedUids = emptySet()
        )
        assertTrue(ranked.isNotEmpty())
        assertTrue(ranked.all { it.gender == "Woman" })
    }

    @Test
    fun `woman signed in sees only profiles of men even when interestedIn empty`() {
        val womanProfile = DiscoveryProfile(
            userId = "custom_woman_1",
            displayName = "Maya",
            age = 28L,
            gender = "Woman",
            interestedIn = emptyList(),
            latitude = 51.5203,
            longitude = -0.1554
        )
        val acc = UserAccount(userId = womanProfile.userId, minAge = 20, maxAge = 45, maxDistanceKm = 100, openToAllTraditions = true)
        val ranked = OrynCompatibilityEngine.filterAndRank(
            account = acc,
            myProfile = womanProfile,
            candidates = OrynDemoSeedData.allDemoCandidates(),
            excludedUids = emptySet()
        )
        assertTrue(ranked.isNotEmpty())
        assertTrue(ranked.all { it.gender == "Man" })
    }

    @Test
    fun `non-binary or blank gender member is excluded from strict Man-Woman bipartition`() {
        val openProfile = DiscoveryProfile(
            userId = "custom_open_1",
            displayName = "Alex",
            age = 29L,
            gender = "Non-binary",
            interestedIn = defaultInterestedInForGender("Non-binary"),
            latitude = 51.5203,
            longitude = -0.1554
        )
        val acc = UserAccount(userId = openProfile.userId, minAge = 20, maxAge = 45, maxDistanceKm = 100, openToAllTraditions = true)
        val ranked = OrynCompatibilityEngine.filterAndRank(
            account = acc,
            myProfile = openProfile,
            candidates = OrynDemoSeedData.allDemoCandidates(),
            excludedUids = emptySet()
        )
        assertTrue(ranked.isEmpty())
    }
}
