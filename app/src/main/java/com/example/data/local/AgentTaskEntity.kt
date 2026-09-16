package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "agent_tasks")
data class AgentTaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val userCommand: String,
    val timestamp: Long = System.currentTimeMillis(),
    val planExplanation: String,
    val actionsJson: String,
    val status: String,
    val stepResultsJson: String,
    val errorMessage: String? = null
)
