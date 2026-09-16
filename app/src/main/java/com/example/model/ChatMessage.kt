package com.example.model

enum class MessageSender {
    USER,
    AGENT
}

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val sender: MessageSender,
    val timestamp: Long = System.currentTimeMillis(),
    val actionPlan: ActionPlan? = null,
    val stepResults: List<StepResult> = emptyList(),
    val agentStatus: AgentStatus = AgentStatus.IDLE,
    val isAwaitingConfirmation: Boolean = false
)
