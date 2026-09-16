package com.example.util

object DataSanitizer {

    private val SENSITIVE_PATTERNS = listOf(
        Regex("(?i)(password|passwd|pwd|secret|token|pin|otp|cvv|code)\\s*[:=]\\s*([\\S]+)"),
        Regex("(?i)(كلمة المرور|رمز المرور|رمز التأكيد|كلمة السر)\\s*[:=]\\s*([\\S]+)"),
        Regex("\\b\\d{4}[ -]?\\d{4}[ -]?\\d{4}[ -]?\\d{4}\\b"), // Credit cards
        Regex("\\b\\d{6}\\b") // Common 6-digit OTPs when associated with sensitive keywords
    )

    fun sanitize(input: String): String {
        var sanitized = input
        for (pattern in SENSITIVE_PATTERNS) {
            sanitized = pattern.replace(sanitized) { matchResult ->
                if (matchResult.groupValues.size > 2) {
                    val label = matchResult.groupValues[1]
                    "$label=[REDACTED]"
                } else {
                    "[REDACTED]"
                }
            }
        }
        return sanitized
    }
}
