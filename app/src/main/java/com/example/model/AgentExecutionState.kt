package com.example.model

enum class AgentStatus {
    IDLE,
    ANALYZING,
    AWAITING_CONFIRMATION,
    EXECUTING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class CurrentTaskState(
    val command: String = "",
    val status: AgentStatus = AgentStatus.IDLE,
    val plan: ActionPlan? = null,
    val stepResults: List<StepResult> = emptyList(),
    val currentStepIndex: Int = -1,
    val errorMessage: String? = null,
    val startTime: Long = 0L,
    val endTime: Long = 0L
)
