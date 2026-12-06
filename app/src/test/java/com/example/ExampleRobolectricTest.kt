package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.OrynDemoSeedData
import com.example.domain.OrynCompatibilityEngine
import com.example.domain.catalog.FaithTierSelection
import com.example.domain.catalog.OrynCountriesCatalog
import com.example.domain.game.BoardSquare
import com.example.domain.game.ChessColor
import com.example.domain.game.ChessGameState
import com.example.domain.game.OrynChessEngine
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount
import com.example.domain.model.defaultInterestedInForGender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Oryn", appName)
  }

  @Test
  fun `haversine distance calculation is accurate`() {
    val london = com.example.domain.model.DiscoveryProfile(
      userId = "u1",
      displayName = "Maya",
      latitude = 51.5074,
      longitude = -0.1278
    )
    // Oxford ~83 km from London
    val distanceKm = london.distanceKmFrom(51.7520, -1.2577)
    assertTrue("Expected 75..95 km, got $distanceKm", distanceKm in 75..95)
  }

  @Test
  fun `fake phone number uses sandbox OTP without triggering 17006`() {
    val activity = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).create().get()
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
      com.google.firebase.FirebaseApp.initializeApp(context)
    }
    val helper = com.example.data.PhoneVerificationHelper()
    var issuedId: String? = null
    var issuedCode: String? = null
    var failedMsg: String? = null

    helper.sendOtpCode(
      activity = activity,
      phoneNumber = "555-0199",
      resendToken = null,
      bypassAppVerificationForTesting = false,
      onCodeSent = { _, _ -> },
      onAutoVerified = { },
      onVerificationFailed = { failedMsg = it },
      onSandboxCodeSent = { vId, code ->
        issuedId = vId
        issuedCode = code
      }
    )

    assertNull(failedMsg)
    assertTrue(helper.isSandboxVerification(issuedId))
    assertEquals(6, issuedCode?.length)

    val wrongAttempt = helper.verifySandboxOtp(issuedId!!, "000000")
    assertTrue(wrongAttempt.isFailure)

    val validAttempt = helper.verifySandboxOtp(issuedId.orEmpty(), issuedCode.orEmpty())
    assertTrue(validAttempt.isSuccess)
    assertEquals("+16505550199", validAttempt.getOrNull())
  }

  @Test
  fun `countries catalog includes at least 196 sovereign countries and dial search`() {
    assertTrue(OrynCountriesCatalog.allCountries.size >= 196)
    val uk = OrynCountriesCatalog.findByIsoOrName("GBR")
    assertNotNull(uk)
    assertEquals("+44", uk?.dialCode)
    assertTrue(OrynCountriesCatalog.search("+971").any { it.iso3 == "ARE" })
  }

  @Test
  fun `three tier faith selection enforces mandatory write in when Other chosen`() {
    val invalid = FaithTierSelection(
      tradition = "Muslim",
      branch = "Sunni",
      schoolOfThought = "Other",
      customSchoolWriteIn = "   "
    )
    assertNotNull(invalid.validate())

    val valid = invalid.copy(customSchoolWriteIn = "Contemplative Ethics")
    assertNull(valid.validate())
    assertEquals("Muslim • Sunni • Contemplative Ethics", valid.summaryBadge())
  }

  @Test
  fun `chess engine parses initial FEN and executes legal opening move`() {
    val state = ChessGameState(fen = ChessGameState.INITIAL_FEN, turn = ChessColor.WHITE)
    val board = OrynChessEngine.parseFenBoard(state.fen)
    val e2 = BoardSquare(6, 4)
    val e4 = BoardSquare(4, 4)
    val legal = OrynChessEngine.legalMovesFor(board, e2)
    assertTrue(e4 in legal)

    val next = OrynChessEngine.applyMove(state, e2, e4, "Maya")
    assertNotNull(next)
    assertEquals(ChessColor.BLACK, next?.turn)
    assertTrue(next!!.moveHistory.contains("e2→e4"))
  }

  @Test
  fun `compatibility engine filters and scores candidates accurately`() {
    val maya = OrynDemoSeedData.mayaProfile()
    val acc = UserAccount(userId = maya.userId, minAge = 24, maxAge = 40, maxDistanceKm = 80, openToAllTraditions = true)
    val ranked = OrynCompatibilityEngine.filterAndRank(
      account = acc,
      myProfile = maya,
      candidates = OrynDemoSeedData.allDemoCandidates(),
      excludedUids = emptySet()
    )
    assertTrue(ranked.isNotEmpty())
    assertTrue(ranked.none { it.userId == maya.userId })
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
  fun `non-binary profile produces zero matches under strict Man-Woman bipartition`() {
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
  fun `rule based genderMatch returns 1 only for strict Man-Woman pairs and 0 otherwise`() {
    assertEquals(1, OrynCompatibilityEngine.genderMatch("Man", "Woman"))
    assertEquals(1, OrynCompatibilityEngine.genderMatch("Woman", "Man"))
    assertEquals(1, OrynCompatibilityEngine.genderMatch(" man ", "WOMAN"))

    assertEquals(0, OrynCompatibilityEngine.genderMatch("Non-binary", "Woman"))
    assertEquals(0, OrynCompatibilityEngine.genderMatch("Man", "Man"))
    assertEquals(0, OrynCompatibilityEngine.genderMatch("Woman", "Woman"))
    assertEquals(0, OrynCompatibilityEngine.genderMatch(" woman ", "Woman"))
    assertEquals(0, OrynCompatibilityEngine.genderMatch("", "Woman"))
    assertEquals(0, OrynCompatibilityEngine.genderMatch("Man", "  "))
  }

  @Test
  fun `isGenderCompatible rejects Everyone and enforces strict binary preference`() {
    val manWithEveryone = DiscoveryProfile(
      userId = "man_everyone",
      gender = "Man",
      interestedIn = listOf("Everyone")
    )
    val manSeekingWoman = DiscoveryProfile(
      userId = "man_woman",
      gender = "Man",
      interestedIn = listOf("Woman")
    )
    val womanCandidate = DiscoveryProfile(userId = "w1", gender = "Woman")
    val manCandidate = DiscoveryProfile(userId = "m1", gender = "Man")

    assertEquals(1, OrynCompatibilityEngine.genderMatch(manWithEveryone, womanCandidate))
    assertEquals(0, OrynCompatibilityEngine.genderMatch(manWithEveryone, manCandidate))
    assertTrue(!OrynCompatibilityEngine.isGenderCompatible(manWithEveryone, womanCandidate))
    assertTrue(!OrynCompatibilityEngine.isGenderCompatible(manWithEveryone, manCandidate))
    assertTrue(OrynCompatibilityEngine.isGenderCompatible(manSeekingWoman, womanCandidate))
    assertTrue(!OrynCompatibilityEngine.isGenderCompatible(manSeekingWoman, manCandidate))
  }
}
