package com.example.security

object SensitiveDataFilter {
    private val GEMINI_KEY_REGEX = Regex("""AIza[0-9A-Za-z\-_]{20,}""")
    private val GENERIC_API_TOKEN_REGEX = Regex(
        """\b(?:sk-[A-Za-z0-9\-_]{16,}|ghp_[A-Za-z0-9]{20,}|xox[baprs]-[A-Za-z0-9\-]{10,}|Bearer\s+[A-Za-z0-9\-._~+/]+=*)\b"""
    )
    private val SECRET_KEYWORD_REGEX = Regex(
        """(?i)\b(?:password|passcode|pin\s*(?:code|number)?|otp|one[- ]time[- ]password|cvv|cvc|secret\s*key|api\s*key|private\s*key|bank\s*(?:pin|account)|bkash\s*pin|nagad\s*pin|rocket\s*pin|mpin|atm\s*pin)\b"""
    )
    private val OTP_PATTERN_REGEX = Regex(
        """(?i)(?:otp|verification\s*code|pin|পিন|ওটিপি)\s*(?:is|হলো|হল|:|=|-)?\s*\d{4,8}\b"""
    )
    private val CARD_NUMBER_REGEX = Regex("""\b(?:\d[ -]*?){13,19}\b""")

    fun looksLikeApiKeySubmission(text: String): Boolean {
        val trimmed = text.trim()
        if (GEMINI_KEY_REGEX.containsMatchIn(trimmed) || GENERIC_API_TOKEN_REGEX.containsMatchIn(trimmed)) {
            return true
        }
        return false
    }

    fun containsSensitiveSecret(text: String): Boolean {
        if (text.isBlank()) return false
        return GEMINI_KEY_REGEX.containsMatchIn(text) ||
            GENERIC_API_TOKEN_REGEX.containsMatchIn(text) ||
            SECRET_KEYWORD_REGEX.containsMatchIn(text) ||
            OTP_PATTERN_REGEX.containsMatchIn(text) ||
            CARD_NUMBER_REGEX.containsMatchIn(text)
    }

    fun redactSensitiveSecrets(text: String): String {
        if (text.isBlank()) return text
        var redacted = text
        redacted = GEMINI_KEY_REGEX.replace(redacted, "[REDACTED_API_KEY]")
        redacted = GENERIC_API_TOKEN_REGEX.replace(redacted, "[REDACTED_TOKEN]")
        redacted = OTP_PATTERN_REGEX.replace(redacted, "[REDACTED_CODE]")
        redacted = CARD_NUMBER_REGEX.replace(redacted, "[REDACTED_CARD]")
        return redacted
    }
}
