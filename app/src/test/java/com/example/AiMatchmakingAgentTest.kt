package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.MapboxLocationRepository
import com.example.data.OrynDemoSeedData
import com.example.data.OrynRepository
import com.example.data.PhoneVerificationHelper
import com.example.data.ai.AiMatchmakerGateway
import com.example.data.ai.FirebaseAiMatchmakerService
import com.example.domain.ai.AiAgentTurnResponse
import com.example.domain.ai.AiChatMessage
import com.example.domain.ai.AiIntent
import com.example.domain.ai.AiMatchRecommendation
import com.example.domain.ai.AiProfileMemory
import com.example.domain.ai.AiRecommendationCoordinator
import com.example.domain.ai.ExtractedPreferenceUpdate
import com.example.domain.ai.GroundedCandidateBrief
import com.example.domain.ai.WeightedPreferenceTrait
import com.example.domain.model.DemoPersona
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UiState
import com.example.domain.model.UserAccount
import com.example.ui.viewmodel.OrynViewModel
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiMatchmakingAgentTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeAiGateway(
        var nextTurn: Result<AiAgentTurnResponse>,
        var nextExplanations: Map<String, String> = emptyMap()
    ) : AiMatchmakerGateway {
        var lastCandidateBriefs: List<GroundedCandidateBrief> = emptyList()
        var callCount: Int = 0

        override suspend fun processTurnStream(
            userMessage: String,
            history: List<AiChatMessage>,
            userAccount: UserAccount,
            userProfile: DiscoveryProfile,
            currentMemory: AiProfileMemory,
            candidateBriefs: List<GroundedCandidateBrief>,
            preferredLanguageTag: String,
            onPartialReply: (String) -> Unit
        ): AiAgentTurnResponse {
            callCount++
            lastCandidateBriefs = candidateBriefs
            val response = nextTurn.getOrThrow()
            onPartialReply(response.assistantReply)
            return response
        }

        override suspend fun generateCandidateExplanations(
            userMessage: String,
            userProfile: DiscoveryProfile,
            currentMemory: AiProfileMemory,
            recommendations: List<AiMatchRecommendation>,
            detectedLanguage: String
        ): Map<String, String> = nextExplanations
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `parseTurnJson extracts Egyptian Arabic preferences clarifying question and weighted traits`() {
        val rawJson = """
            {
              "assistantReply": "فهمتك جداً، بتدور على شريكة متوازنة بتحترم المساحة الشخصية وعايزة علاقة جادة.",
              "intent": "REFINE_PREFERENCES",
              "detectedLanguage": "ar-EG",
              "needsClarification": true,
              "clarifyingQuestion": "هل السن أو المدينة ليهم أولوية معينة عندك؟",
              "shouldRecommendMatches": false,
              "containsSensitiveInsight": false,
              "recommendationFocus": "balanced values personal freedom marriage",
              "summaryForUser": "Balanced faith, personal freedom, serious marriage intent",
              "personalityPreferences": ["Calm communicator", "Respects personal freedom"],
              "relationshipGoals": ["Serious marriage"],
              "lifestylePreferences": ["Non-smoking"],
              "religiousPreferences": ["Religious but moderate"],
              "languagePreferences": ["Arabic", "English"],
              "preferredPartnerTraits": ["Kindness", "Emotional maturity"],
              "dealBreakers": ["Smoking"],
              "flexiblePreferences": ["City flexibility"],
              "conversationInsights": ["Values spiritual balance without rigidity"],
              "structuredTraits": [
                {"key": "religiosity", "preference": "moderate", "importance": "high"}
              ],
              "proposedMinAge": 24,
              "proposedMaxAge": 34,
              "proposedMaxDistanceKm": 120,
              "proposedAcceptedTraditions": ["Muslim"],
              "proposedAcceptedBranches": ["Sunni"],
              "proposedAcceptedSchools": ["Hanafi"],
              "proposedRequireSameReligion": true,
              "proposedRequireSameBranch": false,
              "proposedDatingIntentions": ["Marriage-minded"]
            }
        """.trimIndent()

        val parsed = FirebaseAiMatchmakerService.parseTurnJson(rawJson)
        assertEquals(AiIntent.REFINE_PREFERENCES, parsed.intent)
        assertEquals("ar-EG", parsed.detectedLanguage)
        assertTrue(parsed.needsClarification)
        assertTrue(parsed.clarifyingQuestion.contains("المدينة"))
        assertEquals(WeightedPreferenceTrait("moderate", "high"), parsed.extractedUpdate.structuredTraits["religiosity"])
        assertEquals(24, parsed.extractedUpdate.proposedMinAge)
        assertEquals(listOf("Hanafi"), parsed.extractedUpdate.proposedAcceptedSchools)
    }

    @Test
    fun `extractPartialReplyField streams partial assistantReply from incomplete JSON`() {
        val partial = """{"intent":"DISCOVER_MATCHES","assistantReply":"Understood! Looking for someone warm"""
        val extracted = FirebaseAiMatchmakerService.extractPartialReplyField(partial)
        assertEquals("Understood! Looking for someone warm", extracted)
    }

    @Test
    fun `coordinator enforces strict Man-Woman partition blocked exclusions and real pool grounding`() {
        val maya = OrynDemoSeedData.mayaProfile()
        val acc = UserAccount(
            userId = maya.userId,
            minAge = 24,
            maxAge = 45,
            maxDistanceKm = 150,
            openToAllTraditions = true,
            blockedUids = listOf("demo_omar")
        )
        val sameGender = DiscoveryProfile(
            userId = "fake_woman_pool",
            displayName = "Soraya",
            age = 27,
            gender = "Woman",
            latitude = maya.latitude,
            longitude = maya.longitude
        )
        val pool = OrynDemoSeedData.allDemoCandidates() + sameGender
        val ranked = AiRecommendationCoordinator.computeGroundedCandidates(
            account = acc,
            myProfile = maya,
            rawPool = pool,
            memory = AiProfileMemory(userId = maya.userId)
        )

        assertTrue(ranked.all { it.profile.gender == "Man" })
        assertTrue(ranked.none { it.profile.userId == "demo_omar" })

        val cards = AiRecommendationCoordinator.buildGroundedRecommendations(
            account = acc,
            myProfile = maya,
            rankedCandidates = ranked,
            explanationsByUid = mapOf("hallucinated_uid_999" to "Fake user explanation"),
            maxCards = 3
        )
        assertTrue(cards.none { it.profile.userId == "hallucinated_uid_999" })
        assertTrue(cards.size <= 3)
    }

    @Test
    fun `applyUpdateToAccount resolves Arabic worldview terminology via ontology`() {
        val base = UserAccount(userId = "u1", minAge = 25, maxAge = 35, openToAllTraditions = true)
        val update = ExtractedPreferenceUpdate(
            proposedMinAge = 26,
            proposedMaxAge = 38,
            proposedAcceptedTraditions = listOf("مسلم"),
            proposedAcceptedBranches = listOf("سني"),
            proposedAcceptedSchools = listOf("حنفي"),
            dealBreakers = listOf("No smoking please")
        )
        val updated = AiRecommendationCoordinator.applyUpdateToAccount(base, update)
        assertEquals(26L, updated.minAge)
        assertEquals(38L, updated.maxAge)
        assertFalse(updated.openToAllTraditions)
        assertTrue("Muslim" in updated.acceptedTraditions)
        assertTrue("Sunni" in updated.acceptedBranches)
        assertTrue("Hanafi" in updated.acceptedSchools)
        assertTrue(updated.datingPreferences.smoking.dealbreaker)
    }

    @Test
    fun `viewModel recommendation approval and error retry workflows behave deterministically`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fakeGateway = FakeAiGateway(
            nextTurn = Result.success(
                AiAgentTurnResponse(
                    assistantReply = "Here are values-aligned ORYN matches for you.",
                    intent = AiIntent.DISCOVER_MATCHES,
                    detectedLanguage = "en",
                    needsClarification = false,
                    clarifyingQuestion = "",
                    shouldRecommendMatches = true,
                    containsSensitiveInsight = false,
                    recommendationFocus = "Muslim Sunni architecture",
                    extractedUpdate = ExtractedPreferenceUpdate(
                        religiousPreferences = listOf("Balanced religious practice"),
                        dealBreakers = listOf("Smoking"),
                        proposedMinAge = 27,
                        summaryForUser = "Age 27+, Non-smoking, Balanced faith"
                    )
                )
            )
        )

        val vm = OrynViewModel(
            repository = OrynRepository(context),
            mapboxRepository = MapboxLocationRepository(),
            phoneHelper = PhoneVerificationHelper(),
            initialUserId = DemoPersona.MAYA.userId,
            userEmail = "maya@oryn.app",
            initialDisplayName = "Maya",
            isLocalSession = true,
            initialDemoPersona = DemoPersona.MAYA,
            aiGateway = fakeGateway
        )

        vm.sendAiMatchmakerMessage("Find me compatible partners who value family and don't smoke.")
        val messages = vm.aiMessages.first { it.size == 2 }
        val botMsg = messages[1]
        assertEquals("assistant", botMsg.role)
        assertTrue(botMsg.recommendedCards.isNotEmpty())
        assertTrue(botMsg.recommendedCards.all { it.profile.gender == "Man" })
        assertNotNull(botMsg.pendingUpdate)

        // Before approval, memory stays empty
        assertFalse(vm.aiProfileMemory.value.hasAnyStoredPreferences())

        // User approves proposal
        vm.approvePreferenceProposal(botMsg.id)
        val memAfterApprove = vm.aiProfileMemory.value
        assertTrue("Smoking" in memAfterApprove.dealBreakers)
        assertTrue("Balanced religious practice" in memAfterApprove.religiousPreferences)
        val updatedAccount = (vm.accountState.first { it is UiState.Success } as UiState.Success).data!!
        assertEquals(27L, updatedAccount.minAge)

        // Error propagation & retry
        fakeGateway.nextTurn = Result.failure(IllegalStateException("App Check token rejected"))
        vm.sendAiMatchmakerMessage("Another question")
        assertTrue(vm.aiInferenceState.value is UiState.Error)
        assertEquals("Another question", vm.lastFailedAiPrompt.value)

        fakeGateway.nextTurn = Result.success(
            AiAgentTurnResponse(
                assistantReply = "Recovered reply!",
                intent = AiIntent.GENERAL_SUPPORT,
                detectedLanguage = "en",
                needsClarification = false,
                clarifyingQuestion = "",
                shouldRecommendMatches = false,
                containsSensitiveInsight = false,
                recommendationFocus = "",
                extractedUpdate = ExtractedPreferenceUpdate()
            )
        )
        vm.retryLastAiPrompt()
        assertTrue(vm.aiInferenceState.value is UiState.Success)
        assertNull(vm.lastFailedAiPrompt.value)

        // Memory clear & conversation reset
        vm.clearAiMemoryOnly()
        assertFalse(vm.aiProfileMemory.value.hasAnyStoredPreferences())
        vm.resetAiConversation()
        assertTrue(vm.aiMessages.value.isEmpty())
    }
}
