package com.example.model

enum class ConfirmationLevel {
    CONFIRM_SENSITIVE_ONLY,
    CONFIRM_ALL,
    TEST_MODE // Dry run simulation without actual device mutation
}

enum class ModelLanguage {
    AUTO,
    ARABIC,
    ENGLISH
}

data class AgentSettings(
    val autoExecute: Boolean = true,
    val confirmationLevel: ConfirmationLevel = ConfirmationLevel.CONFIRM_SENSITIVE_ONLY,
    val modelLanguage: ModelLanguage = ModelLanguage.AUTO,
    val selectedModelEngine: String = "Mock Local Model (Rule Engine)",
    val isAgentActive: Boolean = true
)
