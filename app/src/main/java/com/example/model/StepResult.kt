package com.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class StepExecutionStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED,
    SKIPPED,
    CANCELLED
}

@Serializable
data class StepResult(
    val actionIndex: Int,
    val action: DeviceAction,
    val status: StepExecutionStatus,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)
