package com.example.model

import kotlinx.serialization.Serializable

@Serializable
data class ActionPlan(
    val explanation: String,
    val actions: List<DeviceAction>,
    val requiresConfirmation: Boolean,
    val confirmationReason: String? = null
)
