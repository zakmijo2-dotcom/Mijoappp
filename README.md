# Local Android Agent

تطبيق Android أصلي مبني بلغة **Kotlin** و **Jetpack Compose**، يعمل كوكيل ذكي محلي (On-Device AI Agent) للتحكم بجهاز Android وتنفيذ الأوامر بأمان وشفافية كاملة دون الاعتماد على أي خوادم سحابية خارجية.

---

## 📱 المميزات الرئيسية

- **محلي 100% (Offline-First & Local Inference):** لا يتم إرسال أي أمر أو لقطة شاشة إلى أي خادم خارجي.
- **تفسير الأوامر باللغتين العربية والإنجليزية:** يدعم أوامر متنوعة مثل فتح التطبيقات، فتح شاشات الإعدادات، النقر على النصوص، التمرير، التقاط الشاشة، والرجوع للخلف.
- **تحكم آمن عبر AccessibilityService:** استخدام `PhoneAccessibilityService` للتفاعل مع عناصر الشاشة دون الحاجة إلى صلاحيات الروت (Root) أو أوامر ADB أو Shell.
- **حماية العمليات الحساسة (Human-in-the-Loop):** طلب تأكيد صريح قبل تنفيذ أي عملية حساسة (إرسال رسائل، حذف ملفات، إجراء شراء، تعديل أمان).
- **إيقاف فوري (Emergency Kill-Switch):** إمكانية إيقاف التنفيذ وإلغاء أي مهمة نشطة بلمسة واحدة في أي لحظة.
- **سجل محلي مشفر (Room Database):** حفظ سجل المهام محلياً مع تنقيح كلمات المرور تلقائياً وعدم حفظ أي بيانات حساسة.
- **تصميم Material Design 3:** واجهة عصرية تدعم الوضعين الفاتح والداكن (Dark / Light Theme) مع مؤشرات حالة مرئية (قيد التحليل، بانتظار التأكيد، قيد التنفيذ، اكتمل، فشل، ملغي).

---

## 🏗 المعمارية والتصميم البرمجي

```
com.example/
├── data/
│   ├── local/
│   │   ├── AgentDatabase.kt         # قاعدة بيانات Room المحلية
│   │   ├── AgentTaskDao.kt          # واجهة الاستعلامات والعمليات
│   │   └── AgentTaskEntity.kt       # كيان سجل المهام المشفر
│   └── repository/
│       └── AgentTaskRepository.kt   # مستودع حفظ واسترجاع سجل المهام
├── executor/
│   └── ActionExecutor.kt            # منفذ الأوامر التسلسلي الآمن مع المهلات الزمنية
├── model/
│   ├── ActionPlan.kt                # خطة التنفيذ المخرجة من النموذج
│   ├── AgentExecutionState.kt       # حالات دورة حياة الوكيل (IDLE, ANALYZING, etc.)
│   ├── AgentSettings.kt             # إعدادات الوكيل ومستويات التأكيد
│   ├── ChatMessage.kt               # نموذج رسائل المحادثة
│   ├── DeviceAction.kt              # الأدوات المسموحة (Sealed Class)
│   ├── LocalModel.kt                # واجهة النموذج المحلي
│   ├── MockLocalModel.kt            # محرك القواعد ونموذج المحاكاة المحلي
│   ├── ScreenContext.kt             # سياق الشاشة الحالي
│   └── StepResult.kt                # نتيجة وحالة كل خطوة
├── service/
│   └── PhoneAccessibilityService.kt # خدمة إمكانية الوصول للتفاعل الآمن مع الشاشة
├── ui/
│   ├── AgentViewModel.kt            # إدارة الحالة وتنسيق العمليات (MVVM)
│   ├── components/
│   │   ├── StatusBadge.kt           # شارات الحالات التشغيلية
│   │   └── StepItemCard.kt          # بطاقة عرض الخطوة وحالتها التفاعلية
│   ├── screens/
│   │   ├── MainAppScreen.kt         # الحاوية وشريط التنقل الرئيسي
│   │   ├── ChatScreen.kt            # شاشة المحادثة وإدخال الأوامر
│   │   ├── HistoryScreen.kt         # شاشة سجل الأوامر والمهام
│   │   ├── PermissionScreen.kt      # شاشة الصلاحيات والأمان
│   │   └── SettingsScreen.kt        # شاشة الإعدادات ومستوى التأكيد
│   └── theme/                       # منظومة ألوان وثيم Material 3
└── util/
    └── DataSanitizer.kt             # تنقيح وحجب كلمات المرور والبيانات الحساسة
```

---

## 🛠️ خريطة الأدوات المسموحة (Action Types)

| الأداة | الدالة / المعاملات | الوصف |
| :--- | :--- | :--- |
| `open_app` | `DeviceAction.OpenApp(packageName)` | تشغيل تطبيق مثبت عبر حزمته الرسمية |
| `open_settings` | `DeviceAction.OpenSettings(settingsAction)` | فتح شاشة إعدادات محددة (بلوتوث، واي فاي، عام) |
| `click_text` | `DeviceAction.ClickText(text)` | البحث عن نص محدد على الشاشة والنقر عليه |
| `type_text` | `DeviceAction.TypeText(text)` | إدخال نص في حقل الإدخال النشط |
| `swipe` | `DeviceAction.Swipe(direction)` | تنفيذ إيماءة تمرير (UP, DOWN, LEFT, RIGHT) |
| `press_back` | `DeviceAction.PressBack` | الضغط على زر الرجوع للشاشة السابقة |
| `take_screenshot` | `DeviceAction.TakeScreenshot` | التقاط صورة لشاشة الجهاز عبر Accessibility API |
| `ask_confirmation` | `DeviceAction.AskConfirmation(reason)` | إيقاف مؤقت وطلب موافقة صريحة من المستخدم |

---

## 💬 أمثلة أوامر تجريبية (Trial Commands)

### بالعربية:
- **"افتح تطبيق الإعدادات"** -> يفتح شاشة إعدادات النظام الرئيسية.
- **"افتح تطبيق يوتيوب"** -> يفتح تطبيق YouTube المثبت على الجهاز.
- **"ارجع إلى الشاشة السابقة"** -> ينفذ أمر الرجوع للخلف.
- **"مرر إلى الأسفل"** -> ينفذ حركة تمرير عمودي للأسفل.
- **"اضغط على الزر الذي يحتوي على النص Bluetooth"** -> يبحث عن نص Bluetooth ويضغط عليه.
- **"اكتب مرحبا في الحقل الحالي"** -> يكتب النص داخل حقل الإدخال النشط.
- **"التقط صورة للشاشة"** -> يلتقط لقطة شاشة عبر خدمة الوصول.
- **"احذف الملفات"** -> يحدد العملية كعملية حساسة ويطلب تأكيد المستخدم الإجباري قبل المتابعة.

### In English:
- **"open settings"** -> Opens system settings.
- **"open youtube"** -> Launches YouTube app.
- **"go back"** -> Triggers global back navigation.
- **"swipe down"** -> Performs vertical scroll down.
- **"click on Bluetooth"** -> Finds and clicks on Bluetooth item.
- **"type Hello in the current field"** -> Types text into focused input.
- **"take screenshot"** -> Takes system screenshot.
- **"delete file"** -> Triggers security confirmation gate.

---

## 🚀 طريقة البناء والتشغيل

### متطلبات النظام:
- Android Studio Ladybug أو أحدث.
- Android SDK 34 / 36 مع Minimum SDK 26 (Android 8.0+).
- JDK 17 / 21.

### خطوات البناء:
1. استنساخ المشروع أو فتحه في بيئة التطوير.
2. بناء المشروع عبر Gradle:
   ```bash
   gradle assembleDebug
   ```
3. تثبيت وتشغيل التطبيق على الهاتف أو المحاكي.

---

## ⚙️ طريقة تفعيل خدمة إمكانية الوصول (Accessibility Service)

لتنفيذ الأوامر فعلياً على شاشة الجهاز:
1. افتح شاشة **الصلاحيات** داخل التطبيق.
2. اضغط على **"تفعيل في إعدادات النظام"**.
3. سينقلك النظام إلى: **الإعدادات > إمكانية الوصول (Accessibility) > التطبيقات المثبتة**.
4. اختر **Local Agent** وقم بتفعيله والموافقة على الصلاحية.
5. ارجع للتطبيق وستلاحظ تحول الحالة إلى **"مفعلة بالكامل"**.

> **ملاحظة:** يوفر التطبيق أيضاً **"وضع الاختبار (Test Mode)"** من شاشة الإعدادات لمحاكاة تنفيذ الأوامر والخطوات دون الحاجة لتفعيل الخدمة.

---

## 🤖 أماكن ربط النماذج الحقيقية لاحقاً (LiteRT-LM / llama.cpp)

تم تصميم واجهة `LocalModel` لتكون معزولة بالكامل وقابلة للاستبدال:

```kotlin
interface LocalModel {
    val systemPrompt: String
    suspend fun generateActionPlan(
        userCommand: String,
        screenContext: ScreenContext?
    ): ActionPlan
}
```

### 1. ربط LiteRT-LM (Google AI Edge / MediaPipe GenAI):
- أضف مكتبة MediaPipe Tasks GenAI:
  ```kotlin
  implementation("com.google.mediapipe:tasks-genai:0.10.14")
  ```
- أنشئ `LiteRtLocalModel.kt` بتنفيذ `LlmInference` وتحميل نموذج مثل `Gemma-2B-IT` أو `Gemma-3-1B`.
- مرر الـ `systemPrompt` الموجود في `LocalModel` وأمر المستخدم ومحتويات الشاشة `screenContext`.
- حول الـ JSON الناتج إلى `ActionPlan` عبر `Json.decodeFromString<ActionPlan>(response)`.

### 2. ربط llama.cpp (GGUF On-Device):
- أضف مكتبة JNI لـ llama.cpp لنظام Android.
- ضع ملف النموذج (مثل `qwen2.5-1.5b-instruct-q4_k_m.gguf`) في مجلد `assets/` أو حمله إلى وحدة التخزين المحلية.
- أنشئ `LlamaCppLocalModel.kt` بتمرير مدخلات المستخدم واستلام خطة الـ JSON.

---

## 🛡️ الضوابط الأمنية والقيود الحالية

1. **لا روت ولا ADB:** يعتمد التطبيق كلياً على واجهات Android الرسمية الآمنة.
2. **عدم لمس حقول كلمات المرور:** تمنع خدمة `PhoneAccessibilityService` كتابة أي نصوص برمجياً في أي حقل يحمل وسم `isPassword`.
3. **تنقيح النصوص الحساسة:** دالة `SensitivityChecker.sanitizeText` تحذف أي كلمة مرور أو رمز سري قبل حفظه في قاعدة بيانات Room أو تسجيله.
4. **مهلة زمنية لكل خطوة:** كل خطوة محددة بمهلة 6 ثوانٍ لمنع تعليق التطبيق، مع إمكانية إلغاء المهمة فورياً عبر زر الإيقاف.
5. **القيود الحالية في MockLocalModel:** النموذج التجريبي يعتمد على قواعد وتعبيرات نمطية (Regex) للأوامر الشائعة قبل ربطه بنموذج LLM حقيقي.

---

## 🧪 تشغيل الاختبارات (Tests)

لتشغيل جميع اختبارات الـ Unit Tests واختبارات Robolectric:
```bash
gradle :app:testDebugUnitTest
```

تشمل الاختبارات التحقق من:
- تحليل الأوامر وتحويلها إلى `ActionPlan` بالترتيب الصحيح.
- طلب التأكيد الإجباري للأوامر الحساسة (حذف، إرسال، شراء).
- إلغاء التنفيذ فورياً عند طلب المستخدم.
- التعامل السليم مع حالات غياب الصلاحيات أو فشل عناصر الشاشة.
- تنقيح كلمات المرور والبيانات الحساسة.
