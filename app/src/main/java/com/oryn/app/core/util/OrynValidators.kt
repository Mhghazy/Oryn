package com.oryn.app.core.util

/**
 * Input formatting and validation helpers for onboarding, auth, and recovery flows.
 */
object OrynValidators {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val E164_REGEX = Regex("^\\+[1-9]\\d{6,14}$")

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    /**
     * Normalizes local or international phone numbers into strict E.164 format.
     */
    fun normalizeToE164(rawInput: String, defaultCountryCode: String = "+1"): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        val cleanPrefix = if (defaultCountryCode.startsWith("+")) {
            defaultCountryCode.filterIndexed { index, ch -> index == 0 || ch.isDigit() }
        } else {
            "+" + defaultCountryCode.filter(Char::isDigit)
        }

        val digitsOnly = trimmed.filter(Char::isDigit)
        if (trimmed.startsWith("+")) {
            return "+$digitsOnly"
        }
        if (trimmed.startsWith("00") && digitsOnly.length > 2) {
            return "+" + digitsOnly.drop(2)
        }
        val localDigits = digitsOnly.trimStart('0')
        return cleanPrefix + localDigits
    }

    fun isValidE164(phoneE164: String): Boolean = E164_REGEX.matches(phoneE164.trim())

    data class PasswordCheckResult(
        val hasMinLength: Boolean,
        val hasMixedCase: Boolean,
        val hasDigitOrSymbol: Boolean
    ) {
        val isValid: Boolean get() = hasMinLength && hasMixedCase && hasDigitOrSymbol
        val strengthScore: Int
            get() = listOf(hasMinLength, hasMixedCase, hasDigitOrSymbol).count { it }
    }

    fun evaluatePassword(password: String): PasswordCheckResult {
        val hasMinLength = password.length >= 8
        val hasUpper = password.any(Char::isUpperCase)
        val hasLower = password.any(Char::isLowerCase)
        val hasDigitOrSymbol = password.any { it.isDigit() || !it.isLetterOrDigit() }
        return PasswordCheckResult(
            hasMinLength = hasMinLength,
            hasMixedCase = hasUpper && hasLower,
            hasDigitOrSymbol = hasDigitOrSymbol
        )
    }
}
