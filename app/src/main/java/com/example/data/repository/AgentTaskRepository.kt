package com.example.data.repository

import com.example.data.local.AgentTaskDao
import com.example.data.local.AgentTaskEntity
import kotlinx.coroutines.flow.Flow

class AgentTaskRepository(private val dao: AgentTaskDao) {

    val allTasks: Flow<List<AgentTaskEntity>> = dao.getAllTasks()

    suspend fun saveTask(task: AgentTaskEntity): Long = dao.insertTask(task)

    suspend fun getTaskById(id: Long): AgentTaskEntity? = dao.getTaskById(id)

    suspend fun deleteTask(id: Long) = dao.deleteTaskById(id)

    suspend fun clearHistory() = dao.clearAllTasks()
}
