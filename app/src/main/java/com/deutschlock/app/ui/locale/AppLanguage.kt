package com.deutschlock.app.ui.locale

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Small on-device language preference shared by the app's Compose activities. */
object AppLanguage {
    var code by mutableStateOf("en")
        private set

    val isArabic: Boolean get() = code == "ar"

    fun update(language: String) {
        code = if (language == "ar") "ar" else "en"
    }
}

internal fun localized(value: String): String {
    if (!AppLanguage.isArabic) return value
    arabic[value]?.let { return it }
    Regex("Question (\\d+) of (\\d+)").matchEntire(value)?.let { return "السؤال ${it.groupValues[1]} من ${it.groupValues[2]}" }
    Regex("Take the (.+) quiz").matchEntire(value)?.let { return "اختبار ${it.groupValues[1]}" }
    Regex("Quick peek in (.+)").matchEntire(value)?.let { return "نظرة سريعة خلال ${it.groupValues[1]}" }
    Regex("Continue to (.+)").matchEntire(value)?.let { return "المتابعة إلى ${it.groupValues[1]}" }
    Regex("Preview (.+) challenge").matchEntire(value)?.let { return "معاينة تحدي ${it.groupValues[1]}" }
    Regex("(.+) · challenge (\\d+/5)").matchEntire(value)?.let { return "${it.groupValues[1]} · مستوى التحدي ${it.groupValues[2]}" }
    Regex("(\\d+) of (\\d+) quiz tries left this hour").matchEntire(value)?.let { return "تبقت ${it.groupValues[1]} من ${it.groupValues[2]} محاولات الاختبار لهذه الساعة" }
    Regex("(.+) hit its daily limit\\.\\nPass a German quiz for 15 more minutes\\.").matchEntire(value)?.let { return "وصل ${it.groupValues[1]} إلى حده اليومي.\\nاجتز اختبارًا ألمانيًا لتحصل على ١٥ دقيقة إضافية." }
    Regex("(.+) hit its daily limit\\.\\nPass a short (.+) challenge for 15 more minutes\\.").matchEntire(value)?.let { return "وصل ${it.groupValues[1]} إلى حده اليومي.\\nأكمل تحدي ${it.groupValues[2]} لتحصل على ١٥ دقيقة إضافية." }
    Regex("(.+) stays locked until (.+)\\.\\nNo quizzes now - get some rest\\.").matchEntire(value)?.let { return "سيظل ${it.groupValues[1]} مقفلًا حتى ${it.groupValues[2]}.\\nلا توجد اختبارات الآن، خذ قسطًا من الراحة." }
    Regex("Correct: (\\d+) / (\\d+)").matchEntire(value)?.let { return "الإجابات الصحيحة: ${it.groupValues[1]} / ${it.groupValues[2]}" }
    Regex("Pass with (\\d+) of (\\d+) correct").matchEntire(value)?.let { return "اجتز الاختبار بالإجابة الصحيحة عن ${it.groupValues[1]} من ${it.groupValues[2]}" }
    Regex("(\\d+) selected").matchEntire(value)?.let { return "تم تحديد ${it.groupValues[1]}" }
    Regex("(\\d+) apps?").matchEntire(value)?.let { return "${it.groupValues[1]} تطبيقات" }
    Regex("Version (.+)").matchEntire(value)?.let { return "الإصدار ${it.groupValues[1]}" }
    Regex("Answer: (.+)").matchEntire(value)?.let { return "الإجابة: ${it.groupValues[1]}" }
    Regex("Continue to (.+)").matchEntire(value)?.let { return "المتابعة إلى ${it.groupValues[1]}" }
    Regex("Limit (.+)\\?").matchEntire(value)?.let { return "تحديد وقت ${it.groupValues[1]}؟" }
    Regex("of (.+)").matchEntire(value)?.let { return "من ${it.groupValues[1]}" }
    Regex("(\\d+) of (\\d+) questions answered correctly").matchEntire(value)?.let { return "أجبت بشكل صحيح عن ${it.groupValues[1]} من ${it.groupValues[2]} سؤالًا" }
    Regex("(\\d+) min used").matchEntire(value)?.let { return "استخدمت ${it.groupValues[1]} دقيقة" }
    Regex("(\\d+) / (\\d+)").matchEntire(value)?.let { return "${it.groupValues[1]} / ${it.groupValues[2]}" }
    Regex("(\\d+) of (\\d+) correct\\. Enjoy your (\\d+) minutes\\.").matchEntire(value)?.let { return "أجبت عن ${it.groupValues[1]} من ${it.groupValues[2]} بشكل صحيح. استمتع بـ ${it.groupValues[3]} دقيقة إضافية." }
    return value
}

private val arabic = mapOf(
    "Today" to "اليوم", "Apps" to "التطبيقات", "Limits" to "الحدود", "Stats" to "الإحصاءات", "Settings" to "الإعدادات",
    "Home" to "الرئيسية", "Appearance" to "المظهر", "Theme" to "السمة", "Dark" to "داكن", "Light" to "فاتح", "Glass" to "زجاجي",
    "German practice" to "تعلّم الألمانية", "English practice" to "تعلّم الإنجليزية", "Quiz difficulty" to "مستوى الاختبار", "Mixed" to "متنوع",
    "Quiet hours" to "وقت الراحة", "Sleep schedule" to "جدول النوم", "Required access" to "الأذونات المطلوبة", "About" to "حول التطبيق",
    "Make StudyLock work for your day." to "اضبط StudyLock ليناسب يومك.", "Choose how StudyLock looks." to "اختر مظهر StudyLock.",
    "Choose the app language." to "اختر لغة التطبيق.", "App language" to "لغة التطبيق", "English" to "الإنجليزية", "العربية" to "العربية",
    "Quiz direction" to "اتجاه الاختبار", "Choose which language you want to practice." to "اختر اللغة التي تريد التدرّب عليها.",
    "Used when an app reaches its limit." to "يُستخدم عند بلوغ التطبيق حده اليومي.", "Pause selected apps overnight." to "إيقاف التطبيقات المحددة خلال الليل.",
    "Quizzes pause during quiet hours." to "تتوقف الاختبارات خلال وقت الراحة.", "Usage access" to "إذن استخدام التطبيقات", "Connected" to "متصل",
    "Needed to measure app time" to "مطلوب لقياس وقت استخدام التطبيقات", "App blocking" to "حظر التطبيقات", "Service is on" to "الخدمة مفعّلة",
    "Needed to show the lock screen" to "مطلوب لإظهار شاشة القفل", "Manage" to "إدارة", "Set up" to "إعداد", "From" to "من", "Until" to "حتى",
    "Focus well. Learn a little German." to "ركّز جيدًا وتعلّم بعض الألمانية.",
    "Build healthier screen-time habits with thoughtful app limits and quick German practice." to "أنشئ عادات صحية لوقت الشاشة مع حدود للتطبيقات وتدريب سريع على الألمانية.",
    "Your choices, limits and progress stay on this device." to "تبقى اختياراتك وحدودك وتقدّمك على هذا الجهاز.",
    "Today" to "اليوم", "Preview lock" to "معاينة القفل", "Question level" to "مستوى الأسئلة", "CURRENT STREAK" to "سلسلة الأيام الحالية",
    "Study practice" to "التدريب الدراسي", "Choose a subject for your next challenge" to "اختر مادة للتحدي التالي", "Your routine" to "روتينك", "Make room for focused time" to "خصص وقتًا للتركيز",
    "Questions adjust gradually as you answer. Missed ideas return in later rounds." to "تتدرج الأسئلة حسب إجاباتك، وتعود الأسئلة التي أخطأت فيها لاحقًا.",
    "Take a break" to "خذ استراحة", "Daily limit" to "الحد اليومي", "Break between phases" to "استراحة بين المراحل", "Sleep mode" to "وضع النوم", "Time's up" to "انتهى الوقت",
    "Quick peek · 5 min" to "نظرة سريعة · ٥ دقائق", "No quick peeks left today" to "لا توجد نظرات سريعة متبقية اليوم", "No quiz tries left this hour" to "لا توجد محاولات اختبار متبقية لهذه الساعة",
    "Override: go home without unlocking" to "تجاوز: العودة إلى الشاشة الرئيسية دون فتح التطبيق", "No quizzes now - get some rest." to "لا توجد اختبارات الآن، خذ قسطًا من الراحة.",
    "Choose a subject" to "اختر مادة", "Preview only · no app limit changed" to "معاينة فقط · لم يتغير حد التطبيق", "TEST" to "اختبار",
    "Screen time" to "وقت الشاشة", " min used" to " دقيقة مستخدمة", "Words practiced" to "كلمات تدربت عليها", "Choose apps to see their daily use and set limits." to "اختر التطبيقات لعرض استخدامك اليومي وتعيين حدودها.",
    "Choose apps" to "اختر التطبيقات", "Sleep hours" to "ساعات النوم", "Daily limits" to "الحدود اليومية", "Choose a daily allowance for each app" to "اختر وقتًا يوميًا لكل تطبيق",
    "Done" to "تم", "No apps selected yet. Open Apps to choose what you want to limit." to "لم تختر أي تطبيق بعد. افتح التطبيقات لتحديد ما تريد تقييده.",
    "Each app gets its own daily allowance." to "لكل تطبيق حد يومي خاص.", "Stats" to "الإحصاءات", "App use and German progress" to "استخدام التطبيقات وتقدّمك في الألمانية",
    "App use" to "استخدام التطبيقات", "Select a day to compare each app with its limit." to "اختر يومًا لمقارنة استخدام كل تطبيق بحده.", "Selected apps" to "التطبيقات المحددة",
    "Bars show how much of each daily limit was used." to "توضح الأشرطة مقدار الوقت المستخدم من الحد اليومي.", "Your practice will appear here" to "سيظهر تدريبك هنا",
    "Complete a quiz to start your weekly chart." to "أكمل اختبارًا لبدء مخططك الأسبوعي.", "Recent answers" to "الإجابات الأخيرة",
    "The correct answer is shown for each question." to "تظهر الإجابة الصحيحة لكل سؤال.", "Your quiz words and sentences will appear here after your first practice." to "ستظهر كلماتك وجملك هنا بعد أول تدريب.",
    "Search installed apps" to "ابحث في التطبيقات المثبتة", "Clear search" to "مسح البحث", "System app" to "تطبيق نظام", "System apps selected" to "تطبيقات نظام محددة", "Cancel" to "إلغاء", "Add app" to "إضافة تطبيق",
    "Unconfirmed changes" to "تغييرات غير مؤكدة", "You didn't confirm your app changes. Do you want to discard them or confirm them?" to "لم تؤكد تغييرات التطبيقات. هل تريد تجاهلها أم تأكيدها؟", "Confirm" to "تأكيد", "Discard" to "تجاهل",
    "Daily allowance" to "الوقت اليومي", "Spread access through the day" to "وزّع الوقت خلال اليوم", "Notify me" to "أرسل تنبيهًا", "Notification settings" to "إعدادات الإشعارات",
    "Settings" to "الإعدادات", "Next" to "التالي", "Back" to "رجوع", "Skip" to "تخطي", "Finish setup" to "إنهاء الإعداد", "Welcome to StudyLock" to "مرحبًا بك في StudyLock",
    "Build a calmer screen-time routine, one small choice at a time." to "أنشئ عادات أهدأ لوقت الشاشة، خطوة صغيرة في كل مرة.",
    "Choose the language you want to read in." to "اختر اللغة التي تريد استخدامها.", "Pick a look that feels comfortable." to "اختر مظهرًا يناسبك.",
    "Choose the direction for your short language quizzes." to "اختر اتجاه اختبارات اللغة القصيرة.", "English to German" to "من الإنجليزية إلى الألمانية",
    "German to English" to "من الألمانية إلى الإنجليزية", "Arabic to German" to "من العربية إلى الألمانية", "Arabic to English" to "من العربية إلى الإنجليزية",
    "Practice English with Arabic" to "تدرّب على الإنجليزية بالعربية", "Practice German with English" to "تدرّب على الألمانية بالإنجليزية",
    "Practice German with Arabic" to "تدرّب على الألمانية بالعربية", "Choose the English meaning of an Arabic word." to "اختر معنى الكلمة العربية بالإنجليزية.",
    "Practice English words" to "تدرّب على كلمات إنجليزية", "Practice German words" to "تدرّب على كلمات ألمانية",
    "Practice German words from Arabic prompts." to "تدرّب على كلمات ألمانية انطلاقًا من أسئلة بالعربية.",
    "Practice English words from Arabic prompts." to "تدرّب على كلمات إنجليزية انطلاقًا من أسئلة بالعربية.",
    "Choose apps" to "اختر التطبيقات", "Question" to "سؤال", "Correct" to "صحيح", "Check" to "تحقق", "Clear" to "مسح", "Passed" to "اجتزت الاختبار",
    "Try again" to "حاول مرة أخرى", "Keep practicing" to "واصل التدريب", "A little more time" to "وقت إضافي قليلًا", "Open the app" to "افتح التطبيق",
    "Back to the lock" to "العودة إلى شاشة القفل", "Correct answer" to "الإجابة الصحيحة", "Correct!" to "إجابة صحيحة!", "Not quite" to "ليست صحيحة تمامًا",
    "Continue" to "متابعة", "Unlock language" to "لغة الاختبار", "German" to "الألمانية", "English" to "الإنجليزية",
    "Language" to "اللغة", "Language practice" to "تدريب لغوي", "Choose what you want to limit" to "اختر ما تريد تقييده",
    "Choose which language you want to practice." to "اختر اللغة التي تريد التدرّب عليها.", "Choose a daily allowance for each app" to "اختر وقتًا يوميًا لكل تطبيق",
    "Used when an app reaches its limit." to "يُستخدم عند بلوغ التطبيق حده اليومي.", "Select a day to compare each app with its limit." to "اختر يومًا لمقارنة استخدام كل تطبيق بحده.",
    "Preview only · no app limit changed" to "معاينة فقط · لم يتغير حد أي تطبيق", "This app came with your phone. Limiting a system app may affect core features. You can remove it later from Apps → Selected." to "هذا التطبيق مثبت على هاتفك. قد يؤثر تقييد تطبيق النظام على وظائف أساسية. يمكنك إزالته لاحقًا من التطبيقات ← المحددة.",
    "Choose apps to see their daily use and set limits." to "اختر التطبيقات لعرض استخدامها اليومي وتعيين حدودها.", "Question level" to "مستوى الأسئلة",
    "CURRENT STREAK" to "سلسلة الأيام الحالية", "Words practiced" to "كلمات تدربت عليها", "System apps selected" to "تطبيقات نظام محددة",
    "Your quiz accuracy this week" to "دقة إجاباتك هذا الأسبوع", "Search installed apps" to "ابحث في التطبيقات المثبتة",
    "Quizzes pause during quiet hours." to "تتوقف الاختبارات خلال وقت الراحة.", "Recent answers" to "الإجابات الأخيرة",
    "The correct answer is shown for each question." to "تظهر الإجابة الصحيحة لكل سؤال.", "Quiz difficulty" to "مستوى الاختبار",
    "German practice" to "تدريب اللغة", "App use and German progress" to "استخدام التطبيقات وتقدّمك في الألمانية", "App use" to "استخدام التطبيقات",
    "Selected apps" to "التطبيقات المحددة", "Last 7 days" to "آخر 7 أيام", "ACCURACY" to "الدقة", "PER DAY" to "يوميًا",
    "MIN USED / LIMIT" to "الدقائق المستخدمة / الحد", "Daily limits" to "الحدود اليومية", "Daily allowance" to "الوقت اليومي",
    "Spread access through the day" to "وزّع الوقت خلال اليوم", "Notification settings" to "إعدادات الإشعارات", "Notify me" to "أرسل تنبيهًا",
    "App language" to "لغة التطبيق", "Dark" to "داكن", "Light" to "فاتح", "Glass" to "زجاجي", "Selected" to "محدد",
    "No apps selected yet. Open Apps to choose what you want to limit." to "لم تختر أي تطبيق بعد. افتح التطبيقات لتحديد ما تريد تقييده.",
    "Your practice will appear here" to "سيظهر تدريبك هنا", "Complete a quiz to start your weekly chart." to "أكمل اختبارًا لبدء مخططك الأسبوعي.",
    "Bars show how much of each daily limit was used." to "توضح الأشرطة مقدار الوقت المستخدم من الحد اليومي.",
    "Your quiz words and sentences will appear here after your first practice." to "ستظهر كلماتك وجملك هنا بعد أول تدريب.",
    "Usage history reflects the last week retained by Android." to "يعرض سجل الاستخدام بيانات الأسبوع الماضي المتاحة في Android.",
    "From" to "من", "Until" to "حتى", "App blocking" to "حظر التطبيقات", "Usage access" to "إذن استخدام التطبيقات",
    "Needed to measure app time" to "مطلوب لقياس وقت استخدام التطبيقات", "Needed to show the lock screen" to "مطلوب لإظهار شاشة القفل", "Service is on" to "الخدمة مفعّلة",
    "Welcome to StudyLock" to "مرحبًا بك في StudyLock", "Pick a look that feels comfortable." to "اختر مظهرًا يناسبك.", "Choose the direction for your short language quizzes." to "اختر اتجاه اختبارات اللغة القصيرة.",
    "Build a calmer screen-time routine, one small choice at a time." to "أنشئ عادات أهدأ لوقت الشاشة، خطوة صغيرة في كل مرة.", "Practice German words from English prompts." to "تدرّب على كلمات ألمانية انطلاقًا من الإنجليزية.", "Practice English words from German prompts." to "تدرّب على كلمات إنجليزية انطلاقًا من الألمانية."
    ,"Language practice" to "تدريب لغوي", "Settings" to "الإعدادات", "Make StudyLock work for your day." to "اضبط StudyLock ليناسب يومك.",
    "Choose how StudyLock looks. You can change this any time in Settings." to "اختر مظهر StudyLock. يمكنك تغييره في أي وقت من الإعدادات.",
    "Practice German words from English prompts." to "تدرّب على كلمات ألمانية انطلاقًا من الإنجليزية.",
    "Practice English words from German prompts." to "تدرّب على كلمات إنجليزية انطلاقًا من الألمانية.",
    "Choose a look that feels comfortable." to "اختر مظهرًا يناسبك.",
    "Choose the direction for your short language quizzes." to "اختر اتجاه اختبارات اللغة القصيرة.",
    "Build a calmer screen-time routine, one small choice at a time." to "أنشئ عادات أهدأ لوقت الشاشة، خطوة صغيرة في كل مرة.",
    "Choose the app language." to "اختر لغة التطبيق.", "Choose the language you want to read in." to "اختر اللغة التي تريد استخدامها.",
    "Theme" to "السمة", "Selected" to "محدد", "Finish setup" to "إنهاء الإعداد", "Skip" to "تخطي", "Back" to "رجوع", "Next" to "التالي",
    "Dark" to "داكن", "Light" to "فاتح", "Glass" to "زجاجي", "English" to "الإنجليزية", "Arabic" to "العربية",
    "English to German" to "من الإنجليزية إلى الألمانية", "German to English" to "من الألمانية إلى الإنجليزية",
    "Question level" to "مستوى الأسئلة", "Preview lock" to "معاينة القفل", "CURRENT STREAK" to "سلسلة الأيام الحالية",
    "Daily allowance" to "الوقت اليومي", "Notify me" to "أرسل تنبيهًا", "Background clarity" to "وضوح الخلفية",
    "Frosted" to "ضبابي", "Clear" to "واضح", "Distortion" to "التشويه", "Subtle" to "خفيف", "Liquid" to "سائل",
    "AMOLED black" to "أسود AMOLED", "Use a pure black background." to "استخدم خلفية سوداء تمامًا.",
    "How strongly the glass bends light" to "مدى انحناء الضوء في الزجاج", "German practice" to "تعلّم الألمانية",
    "Choose a daily allowance for each app" to "اختر وقتًا يوميًا لكل تطبيق", "No apps selected yet. Open Apps to choose what you want to limit." to "لم تختر أي تطبيق بعد. افتح التطبيقات لتحديد ما تريد تقييده.",
    "Usage history reflects the last week retained by Android." to "يعرض سجل الاستخدام بيانات الأسبوع الماضي المتاحة في Android.",
    "Select a day to compare each app with its limit." to "اختر يومًا لمقارنة استخدام كل تطبيق بحده.",
    "Your quiz accuracy this week" to "دقة إجاباتك هذا الأسبوع", "Last 7 days" to "آخر 7 أيام", "ACCURACY" to "الدقة",
    "PER DAY" to "يوميًا", "MIN USED / LIMIT" to "الدقائق المستخدمة / الحد", "Screen time" to "وقت الشاشة",
    "Set your daily allowance" to "حدّد وقتك اليومي", "Each app gets its own daily allowance." to "لكل تطبيق حد يومي خاص.",
    "App use and German progress" to "استخدام التطبيقات وتقدّمك في الألمانية", "Your practice will appear here" to "سيظهر تدريبك هنا",
    "Complete a quiz to start your weekly chart." to "أكمل اختبارًا لبدء مخططك الأسبوعي.",
    "The correct answer is shown for each question." to "تظهر الإجابة الصحيحة لكل سؤال.",
    "Your quiz words and sentences will appear here after your first practice." to "ستظهر كلماتك وجملك هنا بعد أول تدريب.",
    "Bars show how much of each daily limit was used." to "توضح الأشرطة مقدار الوقت المستخدم من الحد اليومي.",
    "System apps selected" to "تطبيقات نظام محددة", "System app" to "تطبيق نظام", "Search installed apps" to "ابحث في التطبيقات المثبتة",
    "Add app" to "إضافة تطبيق", "Cancel" to "إلغاء", "Done" to "تم", "Clear" to "مسح", "Check" to "تحقق",
    "Daily limits" to "الحدود اليومية", "No apps selected" to "لم يتم اختيار تطبيقات", "Quiet hours" to "وقت الراحة",
    "Sleep schedule" to "جدول النوم", "Pause selected apps overnight." to "إيقاف التطبيقات المحددة خلال الليل.",
    "Quizzes pause during quiet hours." to "تتوقف الاختبارات خلال وقت الراحة.", "Required access" to "الأذونات المطلوبة",
    "Usage access" to "إذن استخدام التطبيقات", "App blocking" to "حظر التطبيقات", "Connected" to "متصل", "Manage" to "إدارة", "Set up" to "إعداد",
    "Needed to measure app time" to "مطلوب لقياس وقت استخدام التطبيقات", "Service is on" to "الخدمة مفعّلة", "Needed to show the lock screen" to "مطلوب لإظهار شاشة القفل",
    "Focus well. Learn a little German." to "ركّز جيدًا وتعلّم بعض الألمانية.",
    "Build healthier screen-time habits with thoughtful app limits and quick German practice." to "أنشئ عادات صحية لوقت الشاشة مع حدود للتطبيقات وتدريب سريع على الألمانية.",
    "Your choices, limits and progress stay on this device." to "تبقى اختياراتك وحدودك وتقدّمك على هذا الجهاز.",
    "Made by Oussama Hattan" to "صنعه أسامة حطان", "About" to "حول التطبيق", "From" to "من", "Until" to "حتى",
    "Today" to "اليوم", "Apps" to "التطبيقات", "Limits" to "الحدود", "Stats" to "الإحصاءات", "Settings" to "الإعدادات",
    "What's new" to "ما الجديد", "New" to "الجديد", "NEW" to "الجديد", "Fixed" to "الإصلاحات", "FIXED" to "الإصلاحات",
    "Search apps from a compact bottom bar that expands when focused." to "ابحث في التطبيقات من شريط سفلي مدمج يتوسّع عند التركيز عليه.",
    "Leaving Apps with unconfirmed selections now asks you to confirm or discard them." to "عند مغادرة التطبيقات مع تغييرات غير مؤكدة، يسألك التطبيق الآن هل تريد تأكيدها أم تجاهلها.",
    "Language quizzes keep questions and answers in the practiced language; explanations follow your guidance language." to "تحافظ اختبارات اللغة على الأسئلة والإجابات بلغة التدرّب، وتتبع الشروحات لغة التوجيه المختارة.",
    "Arabic guidance no longer flips quiz questions, answers, or word-order chips." to "لم يعد التوجيه بالعربية يقلب اتجاه الأسئلة أو الإجابات أو شرائح ترتيب الكلمات.",
    "Recent answers in Stats now render with the correct text direction." to "تُعرض الإجابات الأخيرة في الإحصاءات الآن بالاتجاه الصحيح للنص.",
    "The app list no longer shifts when the keyboard opens; Enter or Search closes the keyboard." to "لم تعد قائمة التطبيقات تتحرك عند فتح لوحة المفاتيح؛ ويغلق Enter أو بحث لوحة المفاتيح.",
    "Status bar icons stay visible in Liquid Glass AMOLED with dark phone mode." to "تبقى أيقونات شريط الحالة ظاهرة في زجاج Liquid Glass بوضع AMOLED مع الوضع الداكن للهاتف.",
    "Star StudyLock on GitHub" to "امنح StudyLock نجمة على GitHub",
    "Enjoying the app? A star helps others find it." to "هل يعجبك التطبيق؟ النجمة تساعد الآخرين في العثور عليه.",
    "Have a question or an idea?" to "لديك سؤال أو فكرة؟",
    "Send feedback or request a feature." to "أرسل ملاحظاتك أو اطلب ميزة جديدة.",
    "Send feedback" to "إرسال الملاحظات",
    "Share a question, bug, or feature idea." to "شارك سؤالًا أو مشكلة أو فكرة ميزة.",
    "Your email" to "بريدك الإلكتروني",
    "Optional — so I can reply to you." to "اختياري — لأتمكن من الرد عليك.",
    "Enter a valid email address or leave it empty." to "أدخل بريدًا إلكترونيًا صالحًا أو اتركه فارغًا.",
    "Message" to "الرسالة",
    "Describe your question or feature idea…" to "صف سؤالك أو فكرة الميزة…",
    "Send via email" to "الإرسال عبر البريد",
    "Post on GitHub" to "النشر على GitHub",
    "Email opens your email app with your message ready to send." to "يفتح البريد تطبيق البريد لديك ورسالتك جاهزة للإرسال.",
    "GitHub opens a new issue with your message filled in." to "يفتح GitHub بلاغًا جديدًا مع تعبئة رسالتك.",
    "No email app found. Opening GitHub Issues instead." to "لم يُعثر على تطبيق بريد. سيتم فتح GitHub Issues بدلًا منه.",
    "No app found to open GitHub." to "لم يُعثر على تطبيق لفتح GitHub.",
    "No browser found to open GitHub." to "لم يُعثر على متصفح لفتح GitHub."
)
