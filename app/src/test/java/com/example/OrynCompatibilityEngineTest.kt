package com.example

import com.example.data.OrynDemoSeedData
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.model.DatingPreferenceCategory
import com.example.domain.model.DatingPreferences
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.PreferenceCategoryFilter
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

    @Test
    fun `height and education dealbreakers filter mismatches while flexible keeps them`() {
        val myProfile = DiscoveryProfile(
            userId = "custom_man_prefs",
            displayName = "Zayd",
            age = 30L,
            gender = "Man",
            interestedIn = listOf("Woman"),
            latitude = 51.5203,
            longitude = -0.1554
        )
        val tallPostgradWoman = DiscoveryProfile(
            userId = "w_match",
            displayName = "Nadia",
            age = 28L,
            gender = "Woman",
            interestedIn = listOf("Man"),
            heightCm = 172,
            education = "Master's Degree",
            latitude = 51.5203,
            longitude = -0.1554,
            discoverable = true
        )
        val shorterUndergradWoman = DiscoveryProfile(
            userId = "w_mismatch",
            displayName = "Lina",
            age = 27L,
            gender = "Woman",
            interestedIn = listOf("Man"),
            heightCm = 158,
            education = "Bachelor of Arts",
            latitude = 51.5203,
            longitude = -0.1554,
            discoverable = true
        )

        val strictPrefs = DatingPreferences()
            .withHeightUpdated(openToAll = false, minCm = 165, maxCm = 185, dealbreaker = true)
            .withCategoryUpdated(
                category = DatingPreferenceCategory.EDUCATION,
                selectedValues = listOf("Postgrad"),
                dealbreaker = true
            )
        val strictAccount = UserAccount(
            userId = myProfile.userId,
            minAge = 20,
            maxAge = 45,
            maxDistanceKm = 100,
            openToAllTraditions = true,
            datingPreferences = strictPrefs
        )

        val strictRanked = OrynCompatibilityEngine.filterAndRank(
            account = strictAccount,
            myProfile = myProfile,
            candidates = listOf(tallPostgradWoman, shorterUndergradWoman),
            excludedUids = emptySet()
        )
        assertEquals(listOf("w_match"), strictRanked.map { it.userId })

        val flexibleAccount = strictAccount.copy(
            datingPreferences = strictPrefs.copy(
                heightDealbreaker = false,
                education = PreferenceCategoryFilter(selectedValues = listOf("Postgrad"), dealbreaker = false)
            )
        )
        val flexibleRanked = OrynCompatibilityEngine.filterAndRank(
            account = flexibleAccount,
            myProfile = myProfile,
            candidates = listOf(tallPostgradWoman, shorterUndergradWoman),
            excludedUids = emptySet()
        )
        assertEquals(setOf("w_match", "w_mismatch"), flexibleRanked.map { it.userId }.toSet())
    }

    @Test
    fun `dating intentions, drinking, and politics dealbreakers filter generated pool candidates`() {
        val myProfile = DiscoveryProfile(
            userId = "custom_man_lifestyle",
            displayName = "Zayd",
            age = 30L,
            gender = "Man",
            interestedIn = listOf("Woman"),
            latitude = 51.5203,
            longitude = -0.1554
        )
        val generatedWomen = com.example.data.OrynFakePoolSeedData
            .default100Records()
            .map { it.profile }
            .filter { it.gender == "Woman" }

        val openAccount = UserAccount(
            userId = myProfile.userId,
            minAge = 18,
            maxAge = 77,
            maxDistanceKm = 500,
            reachMode = "worldwide",
            openToAllTraditions = true
        )
        val openRanked = OrynCompatibilityEngine.filterAndRank(
            account = openAccount,
            myProfile = myProfile,
            candidates = generatedWomen,
            excludedUids = emptySet()
        )
        assertTrue(openRanked.isNotEmpty())

        val strictPrefs = DatingPreferences()
            .withCategoryUpdated(
                category = DatingPreferenceCategory.FAMILY_PLANS,
                selectedValues = listOf("Want children"),
                dealbreaker = true
            )
            .withCategoryUpdated(
                category = DatingPreferenceCategory.DRINKING,
                selectedValues = listOf("No"),
                dealbreaker = true
            )
        val strictRanked = OrynCompatibilityEngine.filterAndRank(
            account = openAccount.copy(datingPreferences = strictPrefs),
            myProfile = myProfile,
            candidates = generatedWomen,
            excludedUids = emptySet()
        )
        assertTrue(strictRanked.isNotEmpty())
        assertTrue(strictRanked.size < openRanked.size)
        assertTrue(strictRanked.all { it.familyPlans == "Want children" && it.drinking == "No" })
    }

    @Test
    fun `ethnicity preference supports multi-select, open to all exclusivity, and dealbreaker filtering`() {
        assertFalse(DatingPreferenceCategory.ETHNICITY.singleSelect)
        assertEquals(
            listOf(
                "White",
                "Black",
                "Arab & North African",
                "Asian",
                "Indian",
                "Latino",
                "Mixed",
                "Other",
                "Open to all"
            ),
            DatingPreferenceCategory.ETHNICITY.options
        )

        val multiPrefs = DatingPreferences()
            .withCategoryUpdated(
                category = DatingPreferenceCategory.ETHNICITY,
                selectedValues = listOf("Arab & North African", "Asian"),
                dealbreaker = true
            )
        assertEquals(listOf("Arab & North African", "Asian"), multiPrefs.ethnicity.selectedValues)

        val openToAllPrefs = multiPrefs.withCategoryUpdated(
            category = DatingPreferenceCategory.ETHNICITY,
            selectedValues = listOf("Arab & North African", "Asian", "Open to all"),
            dealbreaker = true
        )
        assertEquals(listOf("Open to all"), openToAllPrefs.ethnicity.selectedValues)

        val specificAfterOpenPrefs = openToAllPrefs.withCategoryUpdated(
            category = DatingPreferenceCategory.ETHNICITY,
            selectedValues = listOf("Open to all", "Latino", "Mixed"),
            dealbreaker = true
        )
        assertEquals(listOf("Latino", "Mixed"), specificAfterOpenPrefs.ethnicity.selectedValues)

        val myProfile = DiscoveryProfile(
            userId = "man_ethnicity_tester",
            displayName = "Zayd",
            age = 30L,
            gender = "Man",
            interestedIn = listOf("Woman"),
            latitude = 51.5203,
            longitude = -0.1554
        )
        val arabWoman = DiscoveryProfile(
            userId = "w_arab",
            displayName = "Salma",
            age = 27L,
            gender = "Woman",
            interestedIn = listOf("Man"),
            heritage = "Egyptian Arab & North African",
            latitude = 51.5203,
            longitude = -0.1554,
            discoverable = true
        )
        val asianWoman = DiscoveryProfile(
            userId = "w_asian",
            displayName = "Hana",
            age = 28L,
            gender = "Woman",
            interestedIn = listOf("Man"),
            heritage = "Japanese Asian",
            latitude = 51.5203,
            longitude = -0.1554,
            discoverable = true
        )
        val latinoWoman = DiscoveryProfile(
            userId = "w_latino",
            displayName = "Sofia",
            age = 28L,
            gender = "Woman",
            interestedIn = listOf("Man"),
            heritage = "Colombian Latino",
            latitude = 51.5203,
            longitude = -0.1554,
            discoverable = true
        )

        val strictAccount = UserAccount(
            userId = myProfile.userId,
            minAge = 20,
            maxAge = 45,
            maxDistanceKm = 100,
            openToAllTraditions = true,
            datingPreferences = multiPrefs
        )
        val strictRanked = OrynCompatibilityEngine.filterAndRank(
            account = strictAccount,
            myProfile = myProfile,
            candidates = listOf(arabWoman, asianWoman, latinoWoman),
            excludedUids = emptySet()
        )
        assertEquals(setOf("w_arab", "w_asian"), strictRanked.map { it.userId }.toSet())

        val openToAllAccount = strictAccount.copy(datingPreferences = openToAllPrefs)
        val openToAllRanked = OrynCompatibilityEngine.filterAndRank(
            account = openToAllAccount,
            myProfile = myProfile,
            candidates = listOf(arabWoman, asianWoman, latinoWoman),
            excludedUids = emptySet()
        )
        assertEquals(setOf("w_arab", "w_asian", "w_latino"), openToAllRanked.map { it.userId }.toSet())

        val flexibleAccount = strictAccount.copy(
            datingPreferences = multiPrefs.copy(
                ethnicity = multiPrefs.ethnicity.copy(dealbreaker = false)
            )
        )
        val flexibleRanked = OrynCompatibilityEngine.filterAndRank(
            account = flexibleAccount,
            myProfile = myProfile,
            candidates = listOf(arabWoman, asianWoman, latinoWoman),
            excludedUids = emptySet()
        )
        assertEquals(setOf("w_arab", "w_asian", "w_latino"), flexibleRanked.map { it.userId }.toSet())
    }
}
