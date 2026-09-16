package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.executor.ActionExecutor
import com.example.model.ActionPlan
import com.example.model.AgentSettings
import com.example.model.ConfirmationLevel
import com.example.model.DeviceAction
import com.example.model.MockLocalModel
import com.example.model.StepExecutionStatus
import com.example.util.DataSanitizer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AgentLogicUnitTest {

    private lateinit var context: Context
    private lateinit var localModel: MockLocalModel
    private lateinit var executor: ActionExecutor

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        localModel = MockLocalModel()
        executor = ActionExecutor(context)
    }

    @Test
    fun testCommandParsingToPlanForStandardCommands() = runBlocking {
        // 1. Open Settings
        val settingsPlan = localModel.generateActionPlan("افتح الإعدادات", null)
        assertTrue(settingsPlan.actions.isNotEmpty())
        assertTrue(settingsPlan.actions.first() is DeviceAction.OpenSettings)

        // 2. Press Back
        val backPlan = localModel.generateActionPlan("ارجع", null)
        assertTrue(backPlan.actions.isNotEmpty())
        assertEquals(DeviceAction.PressBack, backPlan.actions.first())

        // 3. Swipe down
        val swipePlan = localModel.generateActionPlan("مرر للأسفل", null)
        assertTrue(swipePlan.actions.isNotEmpty())
        val swipeAction = swipePlan.actions.first() as DeviceAction.Swipe
        assertEquals("DOWN", swipeAction.direction)

        // 4. Click text
        val clickPlan = localModel.generateActionPlan("اضغط على Bluetooth", null)
        assertTrue(clickPlan.actions.isNotEmpty())
        val clickAction = clickPlan.actions.first() as DeviceAction.ClickText
        assertEquals("Bluetooth", clickAction.text)

        // 5. Take screenshot
        val shotPlan = localModel.generateActionPlan("خذ لقطة شاشة", null)
        assertTrue(shotPlan.actions.isNotEmpty())
        assertEquals(DeviceAction.TakeScreenshot, shotPlan.actions.first())

        // 6. Open YouTube
        val ytPlan = localModel.generateActionPlan("افتح يوتيوب", null)
        assertTrue(ytPlan.actions.isNotEmpty())
        val openAction = ytPlan.actions.first() as DeviceAction.OpenApp
        assertEquals("com.google.android.youtube", openAction.packageName)
    }

    @Test
    fun testUnknownCommandReturnsEmptyActionsAndClearExplanation() = runBlocking {
        val unknownPlan = localModel.generateActionPlan("xyzabc random gibberish 12345", null)
        assertTrue(unknownPlan.actions.isEmpty())
        assertFalse(unknownPlan.requiresConfirmation)
        assertTrue(unknownPlan.explanation.isNotBlank())
    }

    @Test
    fun testSensitiveCommandsRequireExplicitConfirmation() = runBlocking {
        val deletePlan = localModel.generateActionPlan("احذف الملف المهم الآن", null)
        assertTrue("Sensitive delete action must require confirmation", deletePlan.requiresConfirmation)
        assertNotNull(deletePlan.confirmationReason)

        val sendMsgPlan = localModel.generateActionPlan("ارسل رسالة خاصة إلى المدير", null)
        assertTrue("Send message action must require confirmation", sendMsgPlan.requiresConfirmation)
    }

    @Test
    fun testSensitiveDataRedactionPreventsLoggingPasswords() {
        val input = "Please set password: mySecretPassword123 for user"
        val sanitized = DataSanitizer.sanitize(input)
        assertFalse(sanitized.contains("mySecretPassword123"))
        assertTrue(sanitized.contains("[REDACTED]"))

        val inputArabic = "كلمة المرور: secret999"
        val sanitizedArabic = DataSanitizer.sanitize(inputArabic)
        assertFalse(sanitizedArabic.contains("secret999"))
        assertTrue(sanitizedArabic.contains("[REDACTED]"))
    }

    @Test
    fun testEmptyPlanDoesNotExecute() = runBlocking {
        val emptyPlan = ActionPlan("خطة فارغة", emptyList(), false)
        val success = executor.executePlan(emptyPlan, AgentSettings())
        assertFalse(success)
        assertTrue(executor.stepResults.value.isEmpty())
    }

    @Test
    fun testActionsExecuteInTestMode() = runBlocking {
        val plan = ActionPlan(
            explanation = "خطة متعددة الخطوات",
            actions = listOf(
                DeviceAction.OpenSettings("android.settings.BLUETOOTH_SETTINGS"),
                DeviceAction.ClickText("Bluetooth"),
                DeviceAction.PressBack
            ),
            requiresConfirmation = false
        )

        val testSettings = AgentSettings(confirmationLevel = ConfirmationLevel.TEST_MODE)
        val success = executor.executePlan(plan, testSettings)
        assertTrue(success)
        assertEquals(3, executor.stepResults.value.size)
        assertEquals(StepExecutionStatus.SUCCESS, executor.stepResults.value[0].status)
        assertEquals(StepExecutionStatus.SUCCESS, executor.stepResults.value[1].status)
        assertEquals(StepExecutionStatus.SUCCESS, executor.stepResults.value[2].status)
    }

    @Test
    fun testAccessibilityServiceMissingProvidesClearErrorMessage() = runBlocking {
        // When PhoneAccessibilityService is not connected and not in test mode, ClickText fails gracefully
        val plan = ActionPlan(
            explanation = "نقر بدون خدمة",
            actions = listOf(DeviceAction.ClickText("WiFi")),
            requiresConfirmation = false
        )
        val standardSettings = AgentSettings(confirmationLevel = ConfirmationLevel.CONFIRM_SENSITIVE_ONLY)
        val success = executor.executePlan(plan, standardSettings)
        assertFalse(success)
        assertEquals(StepExecutionStatus.FAILED, executor.stepResults.value.first().status)
        assertTrue(executor.stepResults.value.first().message.contains("Accessibility"))
    }
}

