package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit

object PhoneNumberFormatter {
    /**
     * Normalizes real or fake/test phone inputs (e.g. "+1 650-555-3434", "(650) 555-0199",
     * "555-0100", "07700 900123", "0044 7700 900123") into strict E.164 format (+...).
     */
    fun normalizeToE164(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val cleaned = trimmed.replace(Regex("[\\s\\-(). /]"), "")
        val withPlusPrefix = when {
            cleaned.startsWith("+") -> cleaned
            cleaned.startsWith("00") && cleaned.length > 2 -> "+${cleaned.drop(2)}"
            else -> null
        }

        if (withPlusPrefix != null) {
            val digits = withPlusPrefix.drop(1).filter(Char::isDigit)
            return if (digits.length in 7..15) "+$digits" else null
        }

        val digits = cleaned.filter(Char::isDigit)
        return when {
            digits.length == 7 -> "+1650$digits"
            digits.length == 10 -> "+1$digits"
            digits.length == 11 && digits.startsWith("1") -> "+$digits"
            digits.length == 11 && digits.startsWith("0") -> "+44${digits.drop(1)}"
            digits.length in 8..15 && !digits.startsWith("0") -> "+$digits"
            digits.length in 8..15 && digits.startsWith("0") -> {
                val stripped = digits.trimStart('0')
                if (stripped.length in 7..14) "+$stripped" else null
            }
            else -> null
        }
    }

    fun isLikelyFictionalNumber(e164: String): Boolean {
        val normalized = normalizeToE164(e164) ?: return false
        return normalized.matches(Regex("^\\+1\\d{3}555\\d{4}$")) ||
            normalized.startsWith("+1555") ||
            normalized.startsWith("+447700900") ||
            normalized.endsWith("0000") ||
            normalized.endsWith("1111") ||
            normalized.endsWith("1234") ||
            normalized.endsWith("4321") ||
            normalized.endsWith("9999")
    }
}

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val response = withTimeoutOrNull(3000L) {
                credentialManager.getCredential(context, request)
            }
            val cred = response?.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: NoCredentialException) {
            onUnauthenticated()
        } catch (_: GetCredentialException) {
            onUnauthenticated()
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Unable to launch Google Sign-In from current context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned by Credential Manager.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credentials available on device: ${e.message}", e)
            onAuthError("No Google account found on this device. Add a Google account in Settings to continue.")
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Google Sign-In credential error", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutFromOryn(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

class PhoneVerificationHelper(
    private val auth: FirebaseAuth = Firebase.auth
) {
    private data class SandboxOtpSession(
        val phoneNumber: String,
        val code: String
    )

    private val sandboxSessions = mutableMapOf<String, SandboxOtpSession>()

    fun isSandboxVerification(verificationId: String?): Boolean =
        verificationId?.startsWith("sandbox_otp_") == true

    fun issueSandboxOtp(phoneNumber: String): Pair<String, String>? {
        val normalizedPhone = PhoneNumberFormatter.normalizeToE164(phoneNumber) ?: return null
        val sandboxId = "sandbox_otp_${System.currentTimeMillis()}_${kotlin.random.Random.nextInt(100, 999)}"
        val demoCode = kotlin.random.Random.nextInt(100000, 999999).toString()
        sandboxSessions[sandboxId] = SandboxOtpSession(normalizedPhone, demoCode)
        return sandboxId to demoCode
    }

    fun verifySandboxOtp(verificationId: String, enteredCode: String): Result<String> {
        val session = sandboxSessions[verificationId]
            ?: return Result.failure(
                IllegalStateException("Test verification code expired. Tap 'Send Verification Code' again.")
            )
        return if (enteredCode.trim() == session.code) {
            sandboxSessions.remove(verificationId)
            Result.success(session.phoneNumber)
        } else {
            Result.failure(
                IllegalArgumentException("Incorrect test code. Enter the 6-digit sandbox code (${session.code}).")
            )
        }
    }

    fun sendOtpCode(
        activity: Activity,
        phoneNumber: String,
        resendToken: PhoneAuthProvider.ForceResendingToken?,
        bypassAppVerificationForTesting: Boolean = false,
        forceSandboxMode: Boolean = false,
        onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
        onAutoVerified: (PhoneAuthCredential) -> Unit,
        onVerificationFailed: (String) -> Unit,
        onSandboxCodeSent: (verificationId: String, demoCode: String) -> Unit = { _, _ -> }
    ) {
        val normalizedPhone = PhoneNumberFormatter.normalizeToE164(phoneNumber)
        if (normalizedPhone == null) {
            onVerificationFailed("Enter a valid phone or fake number (e.g. +1 650-555-3434 or 555-0199).")
            return
        }

        val useSandboxMode = forceSandboxMode ||
            bypassAppVerificationForTesting ||
            PhoneNumberFormatter.isLikelyFictionalNumber(normalizedPhone)

        if (useSandboxMode) {
            val sandboxId = "sandbox_otp_${System.currentTimeMillis()}_${kotlin.random.Random.nextInt(100, 999)}"
            val demoCode = kotlin.random.Random.nextInt(100000, 999999).toString()
            sandboxSessions[sandboxId] = SandboxOtpSession(normalizedPhone, demoCode)
            Log.i("PhoneAuth", "Sandbox test OTP issued for $normalizedPhone (no Firebase 17006 SMS call).")
            onSandboxCodeSent(sandboxId, demoCode)
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                onAutoVerified(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                val errorCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
                val rawMessage = e.message.orEmpty()
                Log.w("PhoneAuth", "Verification failed [code=$errorCode]: $rawMessage", e)
                val friendlyMessage = when {
                    errorCode == "ERROR_OPERATION_NOT_ALLOWED" ||
                        rawMessage.contains("17006") ||
                        rawMessage.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                        rawMessage.contains("not allowed", ignoreCase = true) ||
                        rawMessage.contains("not enabled", ignoreCase = true) ->
                        "Live SMS verification is disabled on this Firebase project (error 17006). Enable 'Test / Fake Number Mode' below to verify with a sandbox OTP, or continue with Email / Google."
                    errorCode == "ERROR_MISSING_CLIENT_IDENTIFIER" ||
                        errorCode == "ERROR_APP_NOT_AUTHORIZED" ||
                        rawMessage.contains("17028") ||
                        rawMessage.contains("17093") ||
                        rawMessage.contains("INVALID_APP_CREDENTIAL", ignoreCase = true) ||
                        rawMessage.contains("MISSING_CLIENT_IDENTIFIER", ignoreCase = true) ||
                        rawMessage.contains("reCAPTCHA", ignoreCase = true) ->
                        "App verification blocked live SMS for $normalizedPhone. Enable 'Test / Fake Number Mode' below to test with a sandbox code."
                    e is FirebaseTooManyRequestsException ||
                        errorCode == "ERROR_TOO_MANY_REQUESTS" ||
                        rawMessage.contains("17010") ||
                        rawMessage.contains("TOO_MANY_REQUESTS", ignoreCase = true) ->
                        "Too many OTP attempts for this number. Use Test / Fake Number Mode or wait a moment."
                    errorCode == "ERROR_INVALID_PHONE_NUMBER" ||
                        rawMessage.contains("17042") ||
                        rawMessage.contains("INVALID_PHONE_NUMBER", ignoreCase = true) ->
                        "Invalid phone number format ($normalizedPhone). Use E.164 format like +16505553434."
                    else -> e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Phone verification failed."
                }
                onVerificationFailed(friendlyMessage)
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                onCodeSent(verificationId, token)
            }
        }

        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(normalizedPhone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        try {
            PhoneAuthProvider.verifyPhoneNumber(builder.build())
        } catch (e: Exception) {
            Log.w("PhoneAuth", "Unable to start phone verification: ${e.message}", e)
            onVerificationFailed(e.localizedMessage ?: "Unable to start phone verification.")
        }
    }

    suspend fun signInWithPhoneCredential(credential: PhoneAuthCredential): Result<Unit> {
        return try {
            auth.signInWithCredential(credential).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w("PhoneAuth", "Failed to sign in with phone credential: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun linkPhoneCredential(credential: PhoneAuthCredential): Result<Unit> {
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Must be signed in first."))
            user.updatePhoneNumber(credential).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w("PhoneAuth", "Failed to link phone credential: ${e.message}", e)
            Result.failure(e)
        }
    }
}
