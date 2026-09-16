package com.example.model

/**
 * Interface representing an on-device local model for analyzing user commands
 * and translating them into safe, structured device action plans.
 *
 * Implementations may include:
 * - [MockLocalModel] for rule-based deterministic parsing during offline/testing
 * - LiteRT-LM (formerly MediaPipe GenAI / TensorFlow Lite runtime)
 * - llama.cpp (with on-device quantized GGUF weights)
 */
interface LocalModel {
    suspend fun generateActionPlan(
        userCommand: String,
        screenContext: ScreenContext?
    ): ActionPlan
}
