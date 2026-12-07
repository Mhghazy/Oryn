package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.MapboxLocationRepository
import com.example.data.OrynDemoSeedData
import com.example.data.OrynRepository
import com.example.data.PhoneVerificationHelper
import com.example.debug.SyntheticDiscoverBridge
import com.example.domain.game.BoardSquare
import com.example.domain.model.DemoPersona
import com.example.domain.model.UiState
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VirtualInteractiveConnectionTest {

    private val testDispatcher = UnconfinedTestDispatcher()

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

    private fun createLocalMayaViewModel(): OrynViewModel {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return OrynViewModel(
            repository = OrynRepository(context),
            mapboxRepository = MapboxLocationRepository(),
            phoneHelper = PhoneVerificationHelper(),
            initialUserId = DemoPersona.MAYA.userId,
            userEmail = "maya@oryn.app",
            initialDisplayName = "Maya",
            isLocalSession = true,
            initialDemoPersona = DemoPersona.MAYA
        )
    }

    @Test
    fun `connecting with synthetic fake profile creates live match and personalized opening reply`() = runTest {
        val vm = createLocalMayaViewModel()
        val maya = OrynDemoSeedData.mayaProfile()
        val syntheticTarget = SyntheticDiscoverBridge.syntheticDiscoverProfiles()
            .first { it.gender == "Man" }

        assertFalse(syntheticTarget.idVerified)

        vm.connectWithIntention(
            myProfile = maya,
            targetProfile = syntheticTarget,
            note = "Loved your architecture and quiet mornings reflection!",
            interactionType = "prompt_reply",
            promptQuestion = syntheticTarget.promptQuestion,
            responseDelayMs = 0L
        )

        val expectedMatchId = "virtual_${maya.userId}__${syntheticTarget.userId}"
        assertEquals(expectedMatchId, vm.bannerActionMatchId.value)

        val matches = (vm.matchesState.first { it is UiState.Success } as UiState.Success).data
        val createdMatch = matches.firstOrNull { it.id == expectedMatchId }
        assertNotNull("Expected MatchThread for synthetic profile", createdMatch)
        assertTrue(createdMatch!!.participantUids.contains(syntheticTarget.userId))

        vm.openMatchChat(expectedMatchId)
        val messages = (vm.activeMessagesState.first {
            it is UiState.Success && it.data.size >= 2
        } as UiState.Success).data

        assertEquals(2, messages.size)
        assertEquals(maya.userId, messages[0].senderUid)
        assertEquals(syntheticTarget.userId, messages[1].senderUid)
        assertTrue(messages[1].text.contains("Maya"))

        val likes = (vm.likesState.first { it is UiState.Success } as UiState.Success).data
        val sentLike = likes.firstOrNull { it.toUid == syntheticTarget.userId }
        assertEquals("accepted", sentLike?.status)
    }

    @Test
    fun `chatting voice note call invite chess and kind closure work interactively on fake match`() = runTest {
        val vm = createLocalMayaViewModel()
        val maya = OrynDemoSeedData.mayaProfile()
        val syntheticTarget = SyntheticDiscoverBridge.syntheticDiscoverProfiles()
            .first { it.gender == "Man" }

        vm.connectWithIntention(
            myProfile = maya,
            targetProfile = syntheticTarget,
            note = "Hello from London!",
            responseDelayMs = 0L
        )

        val matchId = vm.bannerActionMatchId.value!!
        vm.openMatchChat(matchId)

        val match = (vm.matchesState.first { it is UiState.Success } as UiState.Success)
            .data.first { it.id == matchId }

        vm.sendChatMessage(
            match = match,
            text = "What has been inspiring your week?",
            responseDelayMs = 0L
        )
        vm.sendChatMessage(
            match = match,
            text = "Voice note (0:12)",
            messageType = "voice_note",
            audioDurationSeconds = 12,
            responseDelayMs = 0L
        )
        vm.sendChatMessage(
            match = match,
            text = "Would you like a calm 15-minute Mindful Voice Call this week?",
            messageType = "call_invite",
            responseDelayMs = 0L
        )

        val messages = (vm.activeMessagesState.first {
            it is UiState.Success && it.data.size >= 8
        } as UiState.Success).data

        assertTrue(messages.any { it.senderUid == syntheticTarget.userId && it.text.contains("inspiring", ignoreCase = true) || it.text.contains(syntheticTarget.cityName) })
        assertTrue(messages.any { it.senderUid == syntheticTarget.userId && it.text.contains("voice note", ignoreCase = true) })
        assertTrue(messages.any { it.senderUid == syntheticTarget.userId && it.text.contains("Mindful Call", ignoreCase = true) })

        vm.makeChessMove(match, BoardSquare(6, 4), BoardSquare(4, 4))
        assertTrue((vm.chessByMatch.value[matchId]?.moveHistory?.size ?: 0) >= 1)

        vm.closeMatchWithKindness(match, "Thank you for the warm chat — wishing you well.")
        val updatedMatch = (vm.matchesState.first { it is UiState.Success } as UiState.Success)
            .data.first { it.id == matchId }
        assertTrue(updatedMatch.closedWithKindness)
    }

    @Test
    fun `returning to last profile in discover restores passed candidate and updates history`() = runTest {
        val vm = createLocalMayaViewModel()
        val initialBundle = (vm.discoverBundleState.first { it is UiState.Success } as UiState.Success).data
        val firstCandidate = initialBundle.candidates.first()

        vm.passCandidate(firstCandidate.userId, initialBundle.account.passedUids)
        assertEquals(listOf(firstCandidate.userId), vm.discoverHistory.value)

        val afterPassBundle = (vm.discoverBundleState.first {
            it is UiState.Success && firstCandidate.userId !in it.data.candidates.map { c -> c.userId }
        } as UiState.Success).data
        assertFalse(afterPassBundle.candidates.any { it.userId == firstCandidate.userId })

        var restoredId: String? = null
        vm.returnToLastProfile(afterPassBundle.account.passedUids) { restoredId = it }
        assertEquals(firstCandidate.userId, restoredId)
        assertTrue(vm.discoverHistory.value.isEmpty())

        val afterReturnBundle = (vm.discoverBundleState.first {
            it is UiState.Success && firstCandidate.userId in it.data.candidates.map { c -> c.userId }
        } as UiState.Success).data
        assertTrue(afterReturnBundle.candidates.any { it.userId == firstCandidate.userId })
    }
}
