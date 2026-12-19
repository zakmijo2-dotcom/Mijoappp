package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AgentDatabase
import com.example.data.local.AgentTaskEntity
import com.example.data.repository.AgentTaskRepository
import com.example.executor.ActionExecutor
import com.example.model.ActionPlan
import com.example.model.AgentSettings
import com.example.model.AgentStatus
import com.example.model.ChatMessage
import com.example.model.ConfirmationLevel
import com.example.model.CurrentTaskState
import com.example.model.LocalModel
import com.example.model.MessageSender
import com.example.model.MockLocalModel
import com.example.model.ScreenContext
import com.example.service.PhoneAccessibilityService
import com.example.util.DataSanitizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AgentViewModel(application: Application) : AndroidViewModel(application) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val database = AgentDatabase.getInstance(application)
    private val repository = AgentTaskRepository(database.agentTaskDao())
    val actionExecutor = ActionExecutor(application)

    var localModel: LocalModel = MockLocalModel()

    // Settings state
    private val _settings = MutableStateFlow(AgentSettings())
    val settings: StateFlow<AgentSettings> = _settings.asStateFlow()

    // Chat messages stream
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "مرحباً بك! أنا وكيلك الذكي المحلي على جهاز Android. يمكنك إدخال الأوامر باللغة العربية أو الإنجليزية للتحكم بالجهاز بأمان.",
                sender = MessageSender.AGENT,
                agentStatus = AgentStatus.IDLE
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    // Active task state
    private val _currentTask = MutableStateFlow(CurrentTaskState())
    val currentTask: StateFlow<CurrentTaskState> = _currentTask.asStateFlow()

    // Room database history stream
    val taskHistory: StateFlow<List<AgentTaskEntity>> = repository.allTasks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Selected history task for viewing details in a dialog
    private val _selectedHistoryTask = MutableStateFlow<AgentTaskEntity?>(null)
    val selectedHistoryTask: StateFlow<AgentTaskEntity?> = _selectedHistoryTask.asStateFlow()

    private var executionJob: Job? = null

    val isAccessibilityActive: StateFlow<Boolean> = PhoneAccessibilityService.isServiceConnected

    fun submitCommand(rawCommand: String) {
        val trimmed = rawCommand.trim()
        if (trimmed.isEmpty()) return

        val sanitizedCommand = DataSanitizer.sanitize(trimmed)

        // Append user message
        val userMsg = ChatMessage(
            text = sanitizedCommand,
            sender = MessageSender.USER
        )
        _chatMessages.value = _chatMessages.value + userMsg

        // Check if agent is enabled
        if (!_settings.value.isAgentActive) {
            val disabledMsg = ChatMessage(
                text = "الوكيل متوقف حالياً. يمكنك إعادة تفعيله من شاشة الإعدادات.",
                sender = MessageSender.AGENT,
                agentStatus = AgentStatus.IDLE
            )
            _chatMessages.value = _chatMessages.value + disabledMsg
            return
        }

        // Begin analysis
        _currentTask.value = CurrentTaskState(
            command = sanitizedCommand,
            status = AgentStatus.ANALYZING,
            startTime = System.currentTimeMillis()
        )

        viewModelScope.launch {
            val screenContext = PhoneAccessibilityService.instance?.let { service ->
                ScreenContext(
                    visibleTexts = service.getVisibleTextsOnScreen().take(20)
                )
            }

            val plan = try {
                localModel.generateActionPlan(trimmed, screenContext)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ActionPlan(
                    explanation = "حدث خطأ أثناء تحليل الأمر محلياً: ${e.localizedMessage}",
                    actions = emptyList(),
                    requiresConfirmation = false
                )
            }

            if (plan.actions.isEmpty()) {
                val failureMsg = ChatMessage(
                    text = plan.explanation,
                    sender = MessageSender.AGENT,
                    agentStatus = AgentStatus.FAILED,
                    actionPlan = plan
                )
                _chatMessages.value = _chatMessages.value + failureMsg
                _currentTask.value = _currentTask.value.copy(
                    status = AgentStatus.FAILED,
                    plan = plan,
                    errorMessage = plan.explanation,
                    endTime = System.currentTimeMillis()
                )
                saveTaskToDatabase(_currentTask.value)
                return@launch
            }

            val shouldConfirm = when (_settings.value.confirmationLevel) {
                ConfirmationLevel.CONFIRM_ALL -> true
                ConfirmationLevel.TEST_MODE -> false
                ConfirmationLevel.CONFIRM_SENSITIVE_ONLY -> plan.requiresConfirmation
            }

            if (shouldConfirm) {
                _currentTask.value = _currentTask.value.copy(
                    status = AgentStatus.AWAITING_CONFIRMATION,
                    plan = plan
                )
                val confirmMsg = ChatMessage(
                    text = "${plan.explanation}\n\n⚠️ هذا الإجراء يتطلب تأكيدك قبل المتابعة: ${plan.confirmationReason ?: "يرجى مراجعة الخطوات أدناه."}",
                    sender = MessageSender.AGENT,
                    agentStatus = AgentStatus.AWAITING_CONFIRMATION,
                    actionPlan = plan,
                    isAwaitingConfirmation = true
                )
                _chatMessages.value = _chatMessages.value + confirmMsg
            } else {
                _currentTask.value = _currentTask.value.copy(
                    status = AgentStatus.EXECUTING,
                    plan = plan
                )
                val executingMsg = ChatMessage(
                    text = plan.explanation,
                    sender = MessageSender.AGENT,
                    agentStatus = AgentStatus.EXECUTING,
                    actionPlan = plan
                )
                _chatMessages.value = _chatMessages.value + executingMsg
                executeActivePlan(plan)
            }
        }
    }

    fun confirmPendingPlan() {
        val plan = _currentTask.value.plan ?: return
        _currentTask.value = _currentTask.value.copy(status = AgentStatus.EXECUTING)

        val executingMsg = ChatMessage(
            text = "تم التأكيد! جاري تنفيذ الخطوات...",
            sender = MessageSender.AGENT,
            agentStatus = AgentStatus.EXECUTING,
            actionPlan = plan
        )
        _chatMessages.value = _chatMessages.value + executingMsg
        executeActivePlan(plan)
    }

    fun cancelPendingPlan() {
        val plan = _currentTask.value.plan
        _currentTask.value = _currentTask.value.copy(
            status = AgentStatus.CANCELLED,
            endTime = System.currentTimeMillis()
        )
        val cancelMsg = ChatMessage(
            text = "تم إلغاء المهمة بناءً على رغبتك.",
            sender = MessageSender.AGENT,
            agentStatus = AgentStatus.CANCELLED,
            actionPlan = plan
        )
        _chatMessages.value = _chatMessages.value + cancelMsg
        saveTaskToDatabase(_currentTask.value)
    }

    fun emergencyStop() {
        executionJob?.cancel()
        actionExecutor.reset()
        _currentTask.value = _currentTask.value.copy(
            status = AgentStatus.CANCELLED,
            errorMessage = "تم الإيقاف الفوري للمهمة بواسطة زر الطوارئ.",
            endTime = System.currentTimeMillis()
        )
        val stopMsg = ChatMessage(
            text = "🛑 تم إيقاف تنفيذ المهمة الحالية فوراً.",
            sender = MessageSender.AGENT,
            agentStatus = AgentStatus.CANCELLED
        )
        _chatMessages.value = _chatMessages.value + stopMsg
        saveTaskToDatabase(_currentTask.value)
    }

    private fun executeActivePlan(plan: ActionPlan) {
        executionJob?.cancel()
        executionJob = viewModelScope.launch {
            val success = actionExecutor.executePlan(
                plan = plan,
                settings = _settings.value
            ) { updatedStep ->
                val currentResults = _currentTask.value.stepResults.toMutableList()
                val existingIdx = currentResults.indexOfFirst { it.actionIndex == updatedStep.actionIndex }
                if (existingIdx != -1) {
                    currentResults[existingIdx] = updatedStep
                } else {
                    currentResults.add(updatedStep)
                }
                _currentTask.value = _currentTask.value.copy(
                    stepResults = currentResults,
                    currentStepIndex = updatedStep.actionIndex
                )
            }

            val finalStatus = if (success) AgentStatus.COMPLETED else AgentStatus.FAILED
            val finalMessage = if (success) {
                "اكتملت جميع خطوات المهمة بنجاح ✅"
            } else {
                "توقف تنفيذ المهمة بسبب فشل إحدى الخطوات ❌"
            }

            _currentTask.value = _currentTask.value.copy(
                status = finalStatus,
                stepResults = actionExecutor.stepResults.value,
                endTime = System.currentTimeMillis()
            )

            val completionMsg = ChatMessage(
                text = finalMessage,
                sender = MessageSender.AGENT,
                agentStatus = finalStatus,
                actionPlan = plan,
                stepResults = actionExecutor.stepResults.value
            )
            _chatMessages.value = _chatMessages.value + completionMsg
            saveTaskToDatabase(_currentTask.value)
        }
    }

    private fun saveTaskToDatabase(task: CurrentTaskState) {
        if (task.command.isBlank()) return

        viewModelScope.launch {
            try {
                val entity = AgentTaskEntity(
                    userCommand = DataSanitizer.sanitize(task.command),
                    timestamp = task.startTime.takeIf { it > 0 } ?: System.currentTimeMillis(),
                    planExplanation = task.plan?.explanation ?: "",
                    actionsJson = task.plan?.let { json.encodeToString(it.actions) } ?: "[]",
                    status = task.status.name,
                    stepResultsJson = json.encodeToString(task.stepResults),
                    errorMessage = task.errorMessage
                )
                repository.saveTask(entity)
            } catch (_: Exception) {
                // Ignore database save failure gracefully without crashing agent
            }
        }
    }

    fun selectHistoryTask(task: AgentTaskEntity?) {
        _selectedHistoryTask.value = task
    }

    fun deleteHistoryTask(id: Long) {
        viewModelScope.launch {
            repository.deleteTask(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun updateSettings(newSettings: AgentSettings) {
        _settings.value = newSettings
    }
}
