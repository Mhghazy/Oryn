package com.example

import com.example.data.OrynDemoSeedData
import com.example.debug.SyntheticDiscoverBridge
import com.example.debug.SyntheticScenarioSuite
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.model.DemoPersona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntheticScenarioSuiteTest {

    @Test
    fun `debug cohort generates 50 men and 50 women aged 18 to 77 with strict gender rules and zero verification claims`() {
        val cohort = SyntheticScenarioSuite.generateLocalCohort()
        assertEquals(100, cohort.size)

        val men = cohort.filter { it.profile.gender == "Man" }
        val women = cohort.filter { it.profile.gender == "Woman" }
        assertEquals(50, men.size)
        assertEquals(50, women.size)

        assertTrue(men.all { it.profile.interestedIn == listOf("Woman") })
        assertTrue(women.all { it.profile.interestedIn == listOf("Man") })
        assertTrue(cohort.all { it.profile.age in 18L..77L })
        assertTrue(cohort.all { it.isSynthetic })
        assertTrue(cohort.all { !it.profile.idVerified && !it.profile.photoVerified && !it.profile.phoneVerified })
        assertTrue(cohort.all { it.profile.photoUrl.isNotBlank() && it.profile.galleryPhotos.isNotEmpty() })
    }

    @Test
    fun `all nine compatibility scenarios satisfy automated expected outcomes`() {
        val cohort = SyntheticScenarioSuite.generateLocalCohort()
        val outcomes = SyntheticScenarioSuite.evaluateAllScenarios(cohort)
        assertEquals(9, outcomes.size)
        outcomes.forEach { result ->
            assertTrue("${result.title} failed: ${result.observedOutcome}", result.passed)
        }
    }

    @Test
    fun `synthetic profiles contain zero verified badges`() {
        val cohort = SyntheticScenarioSuite.generateLocalCohort(maleCount = 10, femaleCount = 10)
        assertFalse(cohort.any { it.profile.idVerified || it.profile.photoVerified || it.profile.phoneVerified })
    }

    @Test
    fun `discover bridge matches synthetic fake users against Maya and Omar virtual profiles without env vars`() {
        val combinedPool = (OrynDemoSeedData.allDemoCandidates() + SyntheticDiscoverBridge.syntheticDiscoverProfiles())
            .distinctBy { it.userId }

        val mayaProfile = OrynDemoSeedData.mayaProfile()
        val mayaAccount = OrynDemoSeedData.demoAccountFor(DemoPersona.MAYA, mayaProfile)
        val mayaMatches = OrynCompatibilityEngine.filterAndRank(mayaAccount, mayaProfile, combinedPool, emptySet())
        assertTrue(mayaMatches.isNotEmpty())
        assertTrue(mayaMatches.all { it.gender == "Man" })
        assertTrue(mayaMatches.all { OrynCompatibilityEngine.genderMatch(mayaProfile, it) == 1 })
        assertEquals(14, mayaMatches.count { SyntheticDiscoverBridge.isSyntheticProfile(it.userId) })

        val omarProfile = OrynDemoSeedData.omarProfile()
        val omarAccount = OrynDemoSeedData.demoAccountFor(DemoPersona.OMAR, omarProfile)
        val omarMatches = OrynCompatibilityEngine.filterAndRank(omarAccount, omarProfile, combinedPool, emptySet())
        assertTrue(omarMatches.isNotEmpty())
        assertTrue(omarMatches.all { it.gender == "Woman" })
        assertTrue(omarMatches.all { OrynCompatibilityEngine.genderMatch(omarProfile, it) == 1 })
        assertEquals(13, omarMatches.count { SyntheticDiscoverBridge.isSyntheticProfile(it.userId) })
    }
}

