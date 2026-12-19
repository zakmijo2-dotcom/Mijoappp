package com.example.executor

import android.content.Context
import android.content.Intent
import com.example.model.ActionPlan
import com.example.model.AgentSettings
import com.example.model.ConfirmationLevel
import com.example.model.DeviceAction
import com.example.model.StepExecutionStatus
import com.example.model.StepResult
import com.example.service.PhoneAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeout

class ActionExecutor(
    private val context: Context
) {
    private val _stepResults = MutableStateFlow<List<StepResult>>(emptyList())
    val stepResults: StateFlow<List<StepResult>> = _stepResults.asStateFlow()

    private val _currentExecutingIndex = MutableStateFlow(-1)
    val currentExecutingIndex: StateFlow<Int> = _currentExecutingIndex.asStateFlow()

    fun reset() {
        _stepResults.value = emptyList()
        _currentExecutingIndex.value = -1
    }

    /**
     * Executes the given [ActionPlan] sequentially.
     * Throws [CancellationException] if cancelled by the user.
     * Returns true if all steps succeeded, false otherwise.
     */
    suspend fun executePlan(
        plan: ActionPlan,
        settings: AgentSettings,
        onStepUpdated: (StepResult) -> Unit = {}
    ): Boolean {
        if (plan.actions.isEmpty()) {
            return false
        }

        val initialResults = plan.actions.mapIndexed { index, action ->
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.PENDING,
                message = "بانتظار التنفيذ"
            )
        }.toMutableList()
        _stepResults.value = initialResults

        for (index in plan.actions.indices) {
            val action = plan.actions[index]
            _currentExecutingIndex.value = index

            // Mark running
            val runningResult = StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.RUNNING,
                message = "جاري تنفيذ الخطوة..."
            )
            initialResults[index] = runningResult
            _stepResults.value = initialResults.toList()
            onStepUpdated(runningResult)

            val stepOutcome = executeSingleStep(action, index, settings)

            initialResults[index] = stepOutcome
            _stepResults.value = initialResults.toList()
            onStepUpdated(stepOutcome)

            if (stepOutcome.status == StepExecutionStatus.FAILED) {
                // Mark remaining steps as SKIPPED
                for (remaining in (index + 1) until plan.actions.size) {
                    val skippedResult = StepResult(
                        actionIndex = remaining,
                        action = plan.actions[remaining],
                        status = StepExecutionStatus.SKIPPED,
                        message = "تم تخطي الخطوة بسبب فشل خطوة سابقة"
                    )
                    initialResults[remaining] = skippedResult
                    onStepUpdated(skippedResult)
                }
                _stepResults.value = initialResults.toList()
                _currentExecutingIndex.value = -1
                return false
            }

            // Small cooldown between sequential actions
            delay(500)
        }

        _currentExecutingIndex.value = -1
        return true
    }

    private suspend fun executeSingleStep(
        action: DeviceAction,
        index: Int,
        settings: AgentSettings
    ): StepResult {
        // Handle Test Mode (Dry Run)
        if (settings.confirmationLevel == ConfirmationLevel.TEST_MODE) {
            delay(400)
            return StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.SUCCESS,
                message = "[وضع الاختبار]: تمت محاكاة الإجراء بنجاح دون التأثير على النظام"
            )
        }

        return try {
            withTimeout(8000L) {
                when (action) {
                    is DeviceAction.OpenApp -> executeOpenApp(action.packageName, index)
                    is DeviceAction.ClickText -> executeClickText(action.text, index)
                    is DeviceAction.TypeText -> executeTypeText(action.text, index)
                    is DeviceAction.Swipe -> executeSwipe(action.direction, index)
                    is DeviceAction.PressBack -> executePressBack(index)
                    is DeviceAction.TakeScreenshot -> executeTakeScreenshot(index)
                    is DeviceAction.OpenSettings -> executeOpenSettings(action.settingsAction, index)
                    is DeviceAction.AskConfirmation -> StepResult(
                        actionIndex = index,
                        action = action,
                        status = StepExecutionStatus.SUCCESS,
                        message = "تم تأكيد الإجراء الحساس من قِبل المستخدم"
                    )
                }
            }
        } catch (e: TimeoutCancellationException) {
            // Step timed out: report failure so remaining steps are skipped,
            // instead of treating it as a user cancellation and continuing.
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "فشل تنفيذ الخطوة: انتهت المهلة الزمنية المحددة"
            )
        } catch (e: CancellationException) {
            // User/emergency cancellation must propagate to stop the whole plan.
            throw e
        } catch (e: Exception) {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "فشل تنفيذ الخطوة: ${e.localizedMessage ?: "انتهت المهلة الزمنية المحددة"}"
            )
        }
    }

    private fun executeOpenApp(packageName: String, index: Int): StepResult {
        val action = DeviceAction.OpenApp(packageName)
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                StepResult(
                    actionIndex = index,
                    action = action,
                    status = StepExecutionStatus.SUCCESS,
                    message = "تم فتح التطبيق بنجاح: $packageName"
                )
            } else {
                // Fallback attempt via standard market or intent
                StepResult(
                    actionIndex = index,
                    action = action,
                    status = StepExecutionStatus.FAILED,
                    message = "التطبيق غير مثبت على هذا الجهاز ($packageName)"
                )
            }
        } catch (e: Exception) {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "تعذر فتح التطبيق: ${e.message}"
            )
        }
    }

    private fun executeOpenSettings(settingsAction: String, index: Int): StepResult {
        val action = DeviceAction.OpenSettings(settingsAction)
        return try {
            val intent = Intent(settingsAction).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.SUCCESS,
                message = "تم فتح شاشة الإعدادات المطلوبة"
            )
        } catch (e: Exception) {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "تعذر فتح الإعدادات: ${e.message}"
            )
        }
    }

    private fun executeClickText(text: String, index: Int): StepResult {
        val action = DeviceAction.ClickText(text)
        val service = PhoneAccessibilityService.instance
        if (service == null) {
            return StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "خدمة إمكانية الوصول (Accessibility) غير مفعلة. يرجى تفعيلها من شاشة الصلاحيات."
            )
        }

        val clicked = service.clickNodeByText(text)
        return if (clicked) {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.SUCCESS,
                message = "تم الضغط بنجاح على العنصر: \"$text\""
            )
        } else {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "لم يتم العثور على عنصر يحتوي على النص: \"$text\""
            )
        }
    }

    private fun executeTypeText(text: String, index: Int): StepResult {
        val action = DeviceAction.TypeText(text)
        val service = PhoneAccessibilityService.instance
        if (service == null) {
            return StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "خدمة إمكانية الوصول (Accessibility) غير مفعلة."
            )
        }

        val typed = service.typeTextIntoActiveField(text)
        return if (typed) {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.SUCCESS,
                message = "تمت كتابة النص بنجاح في الحقل المحدد"
            )
        } else {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "لم يتم العثور على حقل إدخال نشط أو قابل للتعديل"
            )
        }
    }

    private fun executePressBack(index: Int): StepResult {
        val action = DeviceAction.PressBack
        val service = PhoneAccessibilityService.instance
        if (service == null) {
            return StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "خدمة إمكانية الوصول غير مفعلة للرجوع."
            )
        }

        val success = service.performBack()
        return if (success) {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.SUCCESS,
                message = "تم الرجوع للشاشة السابقة"
            )
        } else {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "تعذر تنفيذ أمر الرجوع"
            )
        }
    }

    private fun executeSwipe(direction: String, index: Int): StepResult {
        val action = DeviceAction.Swipe(direction)
        val service = PhoneAccessibilityService.instance
        if (service == null) {
            return StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "خدمة إمكانية الوصول غير مفعلة لإجراء السحب."
            )
        }

        val success = service.performSwipe(direction)
        return if (success) {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.SUCCESS,
                message = "تم تنفيذ التمرير ($direction) بنجاح"
            )
        } else {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "فشل إجراء إيماءة التمرير على الشاشة"
            )
        }
    }

    private fun executeTakeScreenshot(index: Int): StepResult {
        val action = DeviceAction.TakeScreenshot
        val service = PhoneAccessibilityService.instance
        if (service == null) {
            return StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "خدمة إمكانية الوصول غير مفعلة لالتقاط الشاشة."
            )
        }

        val success = service.performTakeScreenshot()
        return if (success) {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.SUCCESS,
                message = "تم التقاط صورة الشاشة بنجاح"
            )
        } else {
            StepResult(
                actionIndex = index,
                action = action,
                status = StepExecutionStatus.FAILED,
                message = "تعذر التقاط صورة الشاشة عبر خدمة الوصول"
            )
        }
    }
}
