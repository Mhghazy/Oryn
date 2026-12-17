package com.example

import com.example.data.FakePoolRecord
import com.example.data.OrynFakePoolSeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakePoolSeedValidationTest {

    @Test
    fun allPoolRecordsMatchFirestoreRulesConstraints() {
        val uid = "LyF7it1XUfboyCFT8PfQ6rkgD483"
        val syntheticRecords = OrynFakePoolSeedData.default100Records()
        assertEquals(100, syntheticRecords.size)
        assertEquals(50, syntheticRecords.count { it.profile.gender == "Man" })
        assertEquals(50, syntheticRecords.count { it.profile.gender == "Woman" })

        val showcaseRecords = OrynFakePoolSeedData.demoShowcaseRecords()
        assertEquals(6, showcaseRecords.size)

        val records = OrynFakePoolSeedData.allSeedableAppPoolRecords()
        assertEquals(1000, records.size)
        assertEquals(1000, records.map { it.profile.userId }.distinct().size)

        val requiredKeys = setOf(
            "userId", "displayName", "age", "gender", "faith", "cityName",
            "latitude", "longitude", "phoneVerified", "photoVerified",
            "discoverable", "createdAt", "updatedAt"
        )
        val allowedKeys = setOf(
            "userId", "displayName", "age", "heightCm", "gender", "interestedIn", "maritalStatus", "bio",
            "faith", "faithBranch", "schoolOfThought", "practiceLevel", "dietaryLiving",
            "heritage", "occupation", "education",
            "cityName", "neighborhoodName", "latitude", "longitude", "geohash",
            "locationPrecision", "mapDiscoveryEnabled",
            "lifestyleTags", "promptQuestion", "promptAnswer", "photoUrl", "galleryPhotos",
            "phoneVerified", "photoVerified", "idVerified", "discoverable",
            "datingIntentions", "childrenStatus", "familyPlans",
            "drugs", "smoking", "marijuana", "drinking", "politics", "datingPreferences",
            "hijabStatus", "hasChildren", "childrenCount", "willingToMarryWithChildren",
            "nationalities", "originGeo", "residenceGeo", "nativeLanguage", "spokenLanguages",
            "languagePreferences", "marriageIntention",
            "isSynthetic", "seedBatchId", "syntheticScenario",
            "preferredAgeMin", "preferredAgeMax", "preferredMaxDistanceKm",
            "createdByUid", "createdAt", "updatedAt"
        )

        val idRegex = Regex("^(syn|demo)_[a-zA-Z0-9_\\-]+$")

        fun assertValidFirestoreRecord(rec: FakePoolRecord) {
            val map = rec.toFirestoreMap(uid)
            val id = map["userId"] as String
            assertTrue("ID $id must match syn_/demo_ regex", idRegex.matches(id))
            assertTrue("Missing required keys on $id", map.keys.containsAll(requiredKeys))
            assertTrue("Unexpected keys on $id: ${map.keys - allowedKeys}", allowedKeys.containsAll(map.keys))

            assertTrue((map["displayName"] as String).length in 1..60)
            assertTrue((map["age"] as Number).toLong() in 18L..99L)
            assertTrue((map["heightCm"] as Number).toLong() in 135L..220L)
            assertTrue((map["gender"] as String) in listOf("Man", "Woman"))
            assertTrue((map["faith"] as String).length in 1..60)
            assertTrue((map["faithBranch"] as String).length <= 60)
            assertTrue((map["schoolOfThought"] as String).length <= 60)
            assertTrue((map["practiceLevel"] as String).length <= 60)
            assertTrue((map["dietaryLiving"] as String).length <= 80)
            assertTrue((map["occupation"] as String).length <= 80)
            assertTrue((map["education"] as String).length <= 80)
            assertTrue((map["cityName"] as String).length in 1..100)
            assertTrue((map["neighborhoodName"] as String).length <= 100)
            assertTrue((map["latitude"] as Double) in -90.0..90.0)
            assertTrue((map["longitude"] as Double) in -180.0..180.0)
            assertTrue((map["bio"] as String).length <= 500)
            assertTrue((map["promptQuestion"] as String).length <= 120)
            assertTrue((map["promptAnswer"] as String).length <= 400)
            assertTrue((map["photoUrl"] as String).length <= 500)
            assertTrue((map["lifestyleTags"] as List<*>).size in 0..12)
            assertTrue((map["interestedIn"] as List<*>).size in 1..4)
            (map["heritage"] as? String)?.let { heritage ->
                assertTrue(heritage.length <= 100)
            }

            @Suppress("UNCHECKED_CAST")
            val gallery = map["galleryPhotos"] as List<Map<String, Any>>
            assertTrue(gallery.size in 1..6)
            assertTrue((gallery[0]["url"] as String).length <= 500)

            assertFalse(map["phoneVerified"] as Boolean)
            assertFalse(map["photoVerified"] as Boolean)
            assertFalse(map["idVerified"] as Boolean)
            assertTrue(map["discoverable"] as Boolean)
            assertTrue(map["isSynthetic"] as Boolean)
            assertEquals(uid, map["createdByUid"])
            assertTrue((map["geohash"] as String).length in 4..8)
            assertEquals("neighborhood", map["locationPrecision"])
            assertTrue(map["mapDiscoveryEnabled"] as Boolean)
            assertTrue((map["preferredAgeMin"] as Int) in 18..99)
            assertTrue((map["preferredAgeMax"] as Int) in 18..99)
            assertTrue((map["preferredMaxDistanceKm"] as Int) in 5..500)
            assertTrue((map["datingIntentions"] as String).isNotBlank())
            assertTrue((map["childrenStatus"] as String).isNotBlank())
            assertTrue((map["familyPlans"] as String).isNotBlank())
            assertTrue((map["drugs"] as String) in listOf("No", "Sometimes", "Yes"))
            assertTrue((map["smoking"] as String) in listOf("No", "Sometimes", "Yes"))
            assertTrue((map["marijuana"] as String) in listOf("No", "Sometimes", "Yes"))
            assertTrue((map["drinking"] as String) in listOf("No", "Sometimes", "Yes"))
            assertTrue((map["politics"] as String).isNotBlank())
            @Suppress("UNCHECKED_CAST")
            val prefsMap = map["datingPreferences"] as Map<String, Any>
            assertEquals(16, prefsMap.size)
            assertFalse(prefsMap.containsKey("datingIntentions"))
            assertTrue(rec.datingPreferences.configuredCount() > 0)
            assertTrue((map["hijabStatus"] as String) in listOf("", "Hijab", "No Hijab", "Undisclosed"))
            assertTrue((map["nationalities"] as List<*>).isNotEmpty())

            // Update payload must preserve immutable fields by omitting createdAt, userId, createdByUid, isSynthetic
            val updateMap = rec.toFirestoreUpdateMap()
            assertFalse(updateMap.containsKey("createdAt"))
            assertFalse(updateMap.containsKey("userId"))
            assertFalse(updateMap.containsKey("createdByUid"))
            assertFalse(updateMap.containsKey("isSynthetic"))
        }

        // Validate legacy 100 synthetic cohort remains intact for scenario tests
        syntheticRecords.forEach(::assertValidFirestoreRecord)
        assertTrue(syntheticRecords.map { it.profile.heightCm }.distinct().size >= 10)
        assertTrue(syntheticRecords.map { it.profile.datingIntentions }.distinct().size >= 4)
        assertTrue(syntheticRecords.map { it.profile.politics }.distinct().size >= 3)
        assertTrue(syntheticRecords.all { it.datingPreferences.configuredCount() >= 2 })

        // Validate the 1,000 random-preference Firebase pool
        val pool1000SeedA = OrynFakePoolSeedData.allSeedableAppPoolRecords(seed = 101L)
        assertEquals(OrynFakePoolSeedData.RANDOM_POOL_SIZE, pool1000SeedA.size)
        assertEquals(1000, pool1000SeedA.size)
        assertEquals(1000, pool1000SeedA.map { it.profile.userId }.distinct().size)
        assertEquals(500, pool1000SeedA.count { it.profile.gender == "Man" })
        assertEquals(500, pool1000SeedA.count { it.profile.gender == "Woman" })
        assertTrue(pool1000SeedA.all { it.seedBatchId == OrynFakePoolSeedData.RANDOM_POOL_BATCH_ID })
        assertTrue(pool1000SeedA.all { OrynFakePoolSeedData.isFakePoolUser(it.profile.userId) })

        pool1000SeedA.forEach(::assertValidFirestoreRecord)

        // Ensure broad coverage across randomized preferences (including all 9 Ethnicity categories)
        val distinctEthnicityPrefs = pool1000SeedA.flatMap { it.datingPreferences.ethnicity.selectedValues }.toSet()
        assertEquals(9, distinctEthnicityPrefs.size)
        assertTrue(pool1000SeedA.map { it.profile.cityName }.distinct().size >= 6)
        assertTrue(pool1000SeedA.map { it.profile.faith }.distinct().size >= 3)
        assertTrue(pool1000SeedA.map { it.profile.heightCm }.distinct().size >= 25)
        assertTrue(pool1000SeedA.all { it.datingPreferences.configuredCount() >= 2 })
        val avgConfigured = pool1000SeedA.map { it.datingPreferences.configuredCount() }.average()
        assertTrue("Expected rich random preferences on avg, got $avgConfigured", avgConfigured >= 4.0)

        // Different seeds produce randomized preferences and user attributes for the same 1,000 IDs
        val pool1000SeedB = OrynFakePoolSeedData.allSeedableAppPoolRecords(seed = 202L)
        assertEquals(1000, pool1000SeedB.size)
        val differsCount = pool1000SeedA.zip(pool1000SeedB).count { (a, b) ->
            a.profile.displayName != b.profile.displayName ||
                a.profile.age != b.profile.age ||
                a.profile.heritage != b.profile.heritage ||
                a.datingPreferences != b.datingPreferences
        }
        assertTrue("Expected distinct random pools for different seeds, got $differsCount diffs", differsCount > 950)
    }
}
