package com.example.model

import android.provider.Settings
import kotlinx.coroutines.delay

/**
 * Mock implementation of [LocalModel] that performs deterministic intent parsing
 * and safety categorization based on local heuristic rules.
 *
 * System Prompt utilized for future LLM integration:
 * ```
 * أنت وكيل Android محلي.
 * مهمتك تحليل أمر المستخدم وتحويله إلى ActionPlan صالح.
 * لا تكتب كوداً.
 * لا تنفذ أوامر خارج الأدوات المسموحة.
 * أرجع JSON صالحاً فقط.
 * لا تخترع package names.
 * إذا لم تكن متأكداً من التطبيق أو العنصر، أرجع خطة تطلب توضيحاً.
 * لا تضع كلمات مرور أو رموز تحقق داخل الخطة.
 * أي إرسال أو حذف أو شراء أو تغيير أمني يحتاج إلى تأكيد.
 *
 * الأدوات المسموحة:
 * - open_app
 * - click_text
 * - type_text
 * - swipe
 * - press_back
 * - take_screenshot
 * - open_settings
 * - ask_confirmation
 * ```
 *
 * TODO: Replace with local LLM runner (e.g., LiteRT-LM or llama.cpp using GGUF weights):
 * 1. Add llama.cpp JNI bindings or MediaPipe GenAI (com.google.mediapipe:tasks-genai).
 * 2. Load quantized model file (e.g., Gemma-2-2b-it.gguf or Qwen2.5-3B-Instruct.gguf) from app storage.
 * 3. Pass user command and screenContext as input prompt with structured JSON schema output.
 * 4. Parse JSON string directly into [ActionPlan] using `Json.decodeFromString<ActionPlan>(response)`.
 */
class MockLocalModel : LocalModel {

    override suspend fun generateActionPlan(
        userCommand: String,
        screenContext: ScreenContext?
    ): ActionPlan {
        // Simulate small local on-device inference latency
        delay(250)

        val trimmed = userCommand.trim()
        val normalized = trimmed.lowercase()

        if (trimmed.isEmpty()) {
            return ActionPlan(
                explanation = "الأمر فارغ، يرجى إدخال أمر للمتابعة.",
                actions = emptyList(),
                requiresConfirmation = false
            )
        }

        // 1. Sensitive commands requiring explicit user confirmation
        val sensitivePlan = detectSensitiveActions(trimmed, normalized)
        if (sensitivePlan != null) {
            return sensitivePlan
        }

        // 2. Open Settings commands
        if (matchesSettings(normalized)) {
            val (explanation, action) = parseSettingsTarget(normalized)
            return ActionPlan(
                explanation = explanation,
                actions = listOf(action),
                requiresConfirmation = false
            )
        }

        // 3. Open Apps commands
        if (matchesOpenApp(normalized)) {
            val appAction = parseAppTarget(normalized)
            if (appAction != null) {
                return ActionPlan(
                    explanation = "فتح التطبيق المطلوب: ${appAction.packageName}",
                    actions = listOf(appAction),
                    requiresConfirmation = false
                )
            }
        }

        // 4. Back / Previous screen
        if (matchesBack(normalized)) {
            return ActionPlan(
                explanation = "الرجوع إلى الشاشة السابقة",
                actions = listOf(DeviceAction.PressBack),
                requiresConfirmation = false
            )
        }

        // 5. Swipe / Scroll gestures
        if (matchesSwipe(normalized)) {
            val direction = if (normalized.contains("أعلى") || normalized.contains("up")) "UP" else "DOWN"
            val dirArabic = if (direction == "UP") "للأعلى" else "للأسفل"
            return ActionPlan(
                explanation = "التمرير $dirArabic على الشاشة",
                actions = listOf(DeviceAction.Swipe(direction)),
                requiresConfirmation = false
            )
        }

        // 6. Screenshot
        if (matchesScreenshot(normalized)) {
            return ActionPlan(
                explanation = "التقاط صورة لشاشة الجهاز",
                actions = listOf(DeviceAction.TakeScreenshot),
                requiresConfirmation = false
            )
        }

        // 7. Click on text / button
        val clickText = extractClickTarget(trimmed, normalized)
        if (clickText != null) {
            return ActionPlan(
                explanation = "الضغط على العنصر الذي يحتوي على النص: \"$clickText\"",
                actions = listOf(DeviceAction.ClickText(clickText)),
                requiresConfirmation = false
            )
        }

        // 8. Type text
        val textToType = extractTypeText(trimmed, normalized)
        if (textToType != null) {
            return ActionPlan(
                explanation = "كتابة النص: \"$textToType\" في الحقل النشط",
                actions = listOf(DeviceAction.TypeText(textToType)),
                requiresConfirmation = false
            )
        }

        // 9. Volume control
        if (normalized.contains("صوت") || normalized.contains("volume")) {
            return ActionPlan(
                explanation = "فتح إعدادات الصوت للتحكم بالمستوى",
                actions = listOf(DeviceAction.OpenSettings(Settings.ACTION_SOUND_SETTINGS)),
                requiresConfirmation = false
            )
        }

        // Unrecognized command
        return ActionPlan(
            explanation = "عذراً، لم يتمكن النموذج المحلي من التعرف على أمر محدد ضمن الأدوات المسموحة.",
            actions = emptyList(),
            requiresConfirmation = false
        )
    }

    private fun detectSensitiveActions(raw: String, normalized: String): ActionPlan? {
        // Delete operations
        if (normalized.contains("احذف") || normalized.contains("حذف") || normalized.contains("delete") || normalized.contains("remove")) {
            return ActionPlan(
                explanation = "طلب حذف محتوى أو ملفات من الجهاز.",
                actions = listOf(
                    DeviceAction.AskConfirmation("عملية الحذف قد تؤدي إلى فقدان بيانات لا يمكن استعادتها."),
                    DeviceAction.ClickText("Delete")
                ),
                requiresConfirmation = true,
                confirmationReason = "عملية الحذف غير قابلة للتراجع وقد تتسبب بفقدان بيانات دائمة."
            )
        }

        // Send messages / SMS
        if (normalized.contains("أرسل رسالة") || normalized.contains("ارسل رسالة") || normalized.contains("إرسال رسالة") ||
            normalized.contains("send message") || normalized.contains("send sms")) {
            return ActionPlan(
                explanation = "طلب إرسال رسالة نصية أو بريدية.",
                actions = listOf(
                    DeviceAction.AskConfirmation("إرسال الرسالة قد يترتب عليه تكلفة أو مشاركة بيانات مع أطراف أخرى.")
                ),
                requiresConfirmation = true,
                confirmationReason = "إرسال الرسائل يتطلب موافقتك الصريحة لحماية الخصوصية وتجنب التكاليف."
            )
        }

        // Purchases or payments
        if (normalized.contains("شراء") || normalized.contains("اشتر") || normalized.contains("buy") || normalized.contains("purchase") || normalized.contains("pay")) {
            return ActionPlan(
                explanation = "طلب تنفيذ عملية شراء أو دفع مالي.",
                actions = listOf(
                    DeviceAction.AskConfirmation("تتطلب العمليات المالية مراجعة وموافقة دقيقة.")
                ),
                requiresConfirmation = true,
                confirmationReason = "حماية الحسابات المصرفية والأموال من العمليات غير المصرح بها."
            )
        }

        // Security / Password change
        if (normalized.contains("كلمة المرور") || normalized.contains("password") || normalized.contains("تغيير كلمة السر") || normalized.contains("security")) {
            return ActionPlan(
                explanation = "طلب تعديل كلمة المرور أو إعدادات الأمان.",
                actions = listOf(
                    DeviceAction.OpenSettings(Settings.ACTION_SECURITY_SETTINGS),
                    DeviceAction.AskConfirmation("تعديل إعدادات الأمان يؤثر على حماية الجهاز بالكامل.")
                ),
                requiresConfirmation = true,
                confirmationReason = "تعديل إعدادات الأمان أو كلمات المرور إجراء عالي الحساسية."
            )
        }

        // App uninstall
        if (normalized.contains("إلغاء تثبيت") || normalized.contains("الغاء تثبيت") || normalized.contains("uninstall")) {
            return ActionPlan(
                explanation = "طلب إزالة تطبيق من الجهاز.",
                actions = listOf(
                    DeviceAction.OpenSettings(Settings.ACTION_APPLICATION_SETTINGS),
                    DeviceAction.AskConfirmation("إزالة التطبيق ستؤدي لحذف بياناته المخزنة محلياً.")
                ),
                requiresConfirmation = true,
                confirmationReason = "إزالة التطبيقات تؤدي إلى مسح بيانات المستخدم المخزنة داخلها."
            )
        }

        return null
    }

    private fun matchesSettings(normalized: String): Boolean {
        return normalized.contains("إعدادات") || normalized.contains("اعدادات") ||
                normalized.contains("settings") || normalized.contains("ضبط")
    }

    private fun parseSettingsTarget(normalized: String): Pair<String, DeviceAction.OpenSettings> {
        return when {
            normalized.contains("بلوتوث") || normalized.contains("bluetooth") ->
                "فتح إعدادات البلوتوث" to DeviceAction.OpenSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
            normalized.contains("واي فاي") || normalized.contains("wifi") || normalized.contains("شبك") ->
                "فتح إعدادات Wi-Fi" to DeviceAction.OpenSettings(Settings.ACTION_WIFI_SETTINGS)
            normalized.contains("شاش") || normalized.contains("display") ->
                "فتح إعدادات الشاشة" to DeviceAction.OpenSettings(Settings.ACTION_DISPLAY_SETTINGS)
            normalized.contains("صوت") || normalized.contains("sound") ->
                "فتح إعدادات الصوت" to DeviceAction.OpenSettings(Settings.ACTION_SOUND_SETTINGS)
            else ->
                "فتح تطبيق إعدادات الجهاز" to DeviceAction.OpenSettings(Settings.ACTION_SETTINGS)
        }
    }

    private fun matchesOpenApp(normalized: String): Boolean {
        return normalized.contains("افتح") || normalized.contains("شغل") ||
                normalized.contains("open") || normalized.contains("launch")
    }

    private fun parseAppTarget(normalized: String): DeviceAction.OpenApp? {
        return when {
            normalized.contains("يوتيوب") || normalized.contains("youtube") ->
                DeviceAction.OpenApp("com.google.android.youtube")
            normalized.contains("كاميرا") || normalized.contains("camera") ->
                DeviceAction.OpenApp("com.android.camera")
            normalized.contains("كروم") || normalized.contains("chrome") || normalized.contains("متصفح") ->
                DeviceAction.OpenApp("com.android.chrome")
            normalized.contains("حاسبة") || normalized.contains("calculator") ->
                DeviceAction.OpenApp("com.google.android.calculator")
            normalized.contains("خرائط") || normalized.contains("maps") ->
                DeviceAction.OpenApp("com.google.android.apps.maps")
            normalized.contains("متجر") || normalized.contains("play store") ->
                DeviceAction.OpenApp("com.android.vending")
            normalized.contains("واتساب") || normalized.contains("whatsapp") ->
                DeviceAction.OpenApp("com.whatsapp")
            else -> null
        }
    }

    private fun matchesBack(normalized: String): Boolean {
        return normalized == "ارجع" || normalized == "رجوع" ||
                normalized.contains("الشاشة السابقة") || normalized.contains("للخلف") ||
                normalized == "back" || normalized == "go back" || normalized.contains("previous")
    }

    private fun matchesSwipe(normalized: String): Boolean {
        return normalized.contains("مرر") || normalized.contains("اسحب") ||
                normalized.contains("swipe") || normalized.contains("scroll")
    }

    private fun matchesScreenshot(normalized: String): Boolean {
        return normalized.contains("لقطة") || normalized.contains("صورة للشاشة") ||
                normalized.contains("صورة شاشة") || normalized.contains("screenshot")
    }

    private fun extractClickTarget(raw: String, normalized: String): String? {
        val clickPrefixes = listOf(
            "اضغط على الزر الذي يحتوي على النص",
            "انقر على الزر الذي يحتوي على النص",
            "اضغط على الزر",
            "انقر على الزر",
            "اضغط على",
            "انقر على",
            "اضغط",
            "انقر",
            "click on",
            "click",
            "tap on",
            "tap"
        )
        for (prefix in clickPrefixes) {
            val idx = normalized.indexOf(prefix)
            if (idx != -1) {
                var candidate = raw.substring(idx + prefix.length).trim()
                candidate = candidate.removeSurrounding("\"", "\"")
                candidate = candidate.removeSurrounding("'", "'")
                candidate = candidate.removeSurrounding("«", "»")
                if (candidate.isNotBlank()) {
                    return candidate
                }
            }
        }
        return null
    }

    private fun extractTypeText(raw: String, normalized: String): String? {
        val typePrefixes = listOf(
            "اكتب النص",
            "اكتب",
            "type text",
            "type"
        )
        for (prefix in typePrefixes) {
            val idx = normalized.indexOf(prefix)
            if (idx != -1) {
                var candidate = raw.substring(idx + prefix.length).trim()
                // Check if followed by "في الحقل" / "in the field"
                val inFieldIdxAr = candidate.indexOf(" في ")
                if (inFieldIdxAr != -1) {
                    candidate = candidate.substring(0, inFieldIdxAr).trim()
                }
                val inFieldIdxEn = candidate.indexOf(" in ")
                if (inFieldIdxEn != -1) {
                    candidate = candidate.substring(0, inFieldIdxEn).trim()
                }
                candidate = candidate.removeSurrounding("\"", "\"")
                candidate = candidate.removeSurrounding("'", "'")
                candidate = candidate.removeSurrounding("«", "»")
                if (candidate.isNotBlank()) {
                    return candidate
                }
            }
        }
        return null
    }
}
