package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
    org.junit.Assert.assertTrue("Expected 75..95 km, got $distanceKm", distanceKm in 75..95)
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

    org.junit.Assert.assertNull(failedMsg)
    org.junit.Assert.assertTrue(helper.isSandboxVerification(issuedId))
    org.junit.Assert.assertEquals(6, issuedCode?.length)

    val wrongAttempt = helper.verifySandboxOtp(issuedId!!, "000000")
    org.junit.Assert.assertTrue(wrongAttempt.isFailure)

    val validAttempt = helper.verifySandboxOtp(issuedId!!, issuedCode!!)
    org.junit.Assert.assertTrue(validAttempt.isSuccess)
    assertEquals("+16505550199", validAttempt.getOrNull())
  }
}
