# PARITY FIX LOG
canonical downloads/index chars=103167
gate hrefs: https://github.com/mido-mb/goble-downloads/releases/latest/download/GOBLE.apk, https://github.com/mido-mb/goble-downloads/releases/download/ios/GOBLE.ipa
web label عاجي فاتح -> فاتح: 1
web label رمادي دافئ -> داكن: 1
web label مركز الأدوات -> أدوات متقدمة: 2
web label بحث معمق -> البحث المعمق: 1
web label تذكيرات محلية -> التذكيرات المحلية: 3
web label المترجم الفوري -> المترجم: 1
web label الإصدار 1.3 -> v1.3 (4) • أنت تستخدم أحدث إصدار: 0
web label لا توجد محادثات بعد -> لا توجد محادثات محفوظة بعد: 0
web label لا يوجد مساعدون بعد -> لا يوجد مساعدون مخصصون: 1
wrote web/index.html sha=b58e79b31e65
wrote dl/index.html sha=b58e79b31e65
wrote io/index.html sha=b58e79b31e65
wrote io/goble/index.html sha=b58e79b31e65
ios swift files: dl/ios/make-icon.swift, dl/ios/GOBLE/GOBLEApp.swift, dl/ios/GOBLE/GobleChat.swift, dl/ios/GOBLE/ContentView.swift, dl/ios/GOBLE/Models.swift/Models.swift, dl/ios/GOBLE/Tools.swift/Tools.swift, dl/ios/GOBLE/Voice.swift/Voice.swift, dl/ios/GOBLE/Widgets.swift/Widgets.swift, dl/ios/GOBLE/Screens.swift/Screens.swift, dl/ios/GOBLE/Theme.swift/Theme.swift
IOS-THEME make-icon.swift: // dark #1C1B19 background, 285 degree arc in #ECEAE3 with 16% stroke,
patched dl/ios/GOBLE/ContentView.swift
IOS-THEME ContentView.swift: var dark: Bool {
IOS-THEME ContentView.swift: switch store.prefs.themeMode {
IOS-THEME ContentView.swift: case .system: return systemScheme == .amoled
IOS-THEME ContentView.swift: case .dark, .amoled: return true
IOS-THEME ContentView.swift: makePalette(dark: dark, amoled: store.prefs.themeMode == .amoled,
IOS-THEME ContentView.swift: AmbientView(palette: palette, dark: dark, enabled: store.prefs.ambientEffectsEnabled,
IOS-THEME ContentView.swift: .preferredColorScheme(store.prefs.themeMode == .system ? nil : dark ? .dark : .light)
IOS-THEME ContentView.swift: case .settings: SettingsView(palette: palette, dark: dark)
IOS-THEME ContentView.swift: Button { toggleTheme() } label: {
IOS-THEME ContentView.swift: GIcon(name: dark ? "light_mode" : "dark_mode", size: 24, color: palette.text)
IOS-THEME ContentView.swift: func toggleTheme() {
IOS-THEME ContentView.swift: let nextDark = !dark
IOS-THEME ContentView.swift: revealColor = nextDark ? Color(hex: "#1C1B19") : Color(hex: "#FAF9F6")
IOS-THEME ContentView.swift: withAnimation(.timingCurve(0.4, 0, 0.2, 1, duration: Motion.themeReveal / 1000)) {
IOS-THEME ContentView.swift: store.prefs.themeMode = nextDark ? .dark : .light
IOS-THEME ContentView.swift: DispatchQueue.main.asyncAfter(deadline: .now() + Motion.themeReveal / 1000) {
patched dl/ios/GOBLE/Models.swift/Models.swift
IOS-THEME Models.swift: enum ThemeMode: String, Codable, CaseIterable {
IOS-THEME Models.swift: case system, light, dark, amoled
IOS-THEME Models.swift: case .dark: return "داكن"; case .amoled: return "أسود AMOLED" }
IOS-THEME Models.swift: var themeMode: ThemeMode = .amoled
patched dl/ios/GOBLE/Tools.swift/Tools.swift
IOS-THEME Voice.swift: AmbientView(palette: palette, dark: true, enabled: store.prefs.ambientEffectsEnabled, level: store.prefs.motionLevel)
IOS-THEME Widgets.swift: var dark: Bool
IOS-THEME Widgets.swift: RadialGradient(colors: [palette.acc.opacity(dark ? 0.11 : 0.08), .clear],
IOS-THEME Widgets.swift: RadialGradient(colors: [palette.acc.opacity(dark ? 0.06 : 0.045), .clear],
patched dl/ios/GOBLE/Screens.swift/Screens.swift
IOS-THEME Screens.swift: func currentPalette(_ store: Store, systemDark: Bool = true) -> Palette {
IOS-THEME Screens.swift: let dark: Bool
IOS-THEME Screens.swift: switch store.prefs.themeMode {
IOS-THEME Screens.swift: case .system: dark = systemDark
IOS-THEME Screens.swift: case .light: dark = false
IOS-THEME Screens.swift: case .dark, .amoled: dark = true
IOS-THEME Screens.swift: return makePalette(dark: dark, amoled: store.prefs.themeMode == .amoled,
IOS-THEME Screens.swift: var dark: Bool
IOS-THEME Screens.swift: chipRow(ThemeMode.allCases.map { ($0.rawValue, $0.label) }, selected: store.prefs.themeMode.rawValue) { value in
IOS-THEME Screens.swift: if let mode = ThemeMode(rawValue: value) { store.prefs.themeMode = mode }
IOS-THEME Screens.swift: Circle().fill(Color(hex: dark ? preset.dark : preset.light)).frame(width: 42, height: 42)
IOS-THEME Screens.swift: GIcon(name: "check", size: 18, color: Color(hex: dark ? preset.onDark : preset.onLight))
IOS-THEME Screens.swift: AmbientView(palette: palette, dark: true, enabled: store.prefs.ambientEffectsEnabled, level: store.prefs.motionLevel)
IOS-THEME Screens.swift: AmbientView(palette: palette, dark: true, enabled: store.prefs.ambientEffectsEnabled, level: store.prefs.motionLevel)
IOS-THEME Theme.swift: var id, label, dark, light, onDark, onLight: String
IOS-THEME Theme.swift: .init(id: "violet", label: "بنفسجي", dark: "#9D9DF2", light: "#5B5BD6", onDark: "#17172B", onLight: "#FFFFFF"),
IOS-THEME Theme.swift: .init(id: "blue", label: "أزرق", dark: "#7EB0FF", light: "#2563EB", onDark: "#0F1D3A", onLight: "#FFFFFF"),
IOS-THEME Theme.swift: .init(id: "teal", label: "فيروزي", dark: "#5EEAD4", light: "#0F766E", onDark: "#072A27", onLight: "#FFFFFF"),
IOS-THEME Theme.swift: .init(id: "green", label: "أخضر", dark: "#78D19A", light: "#2B7A4B", onDark: "#0D2918", onLight: "#FFFFFF"),
IOS-THEME Theme.swift: .init(id: "pink", label: "وردي", dark: "#F595BA", light: "#BE3B6E", onDark: "#330E1D", onLight: "#FFFFFF"),
IOS-THEME Theme.swift: .init(id: "amber", label: "كهرماني", dark: "#F2B86B", light: "#B46515", onDark: "#2D1803", onLight: "#FFFFFF"),
IOS-THEME Theme.swift: func makePalette(dark: Bool, amoled: Bool, presetId: String, customHex: String) -> Palette {
IOS-THEME Theme.swift: if amoled {
IOS-THEME Theme.swift: } else if dark {
IOS-THEME Theme.swift: p.onAcc = dark || amoled ? Color(hex: "#2D1803") : Color.white
IOS-THEME Theme.swift: p.acc = Color(hex: dark || amoled ? preset.dark : preset.light)
IOS-THEME Theme.swift: p.onAcc = Color(hex: dark || amoled ? preset.onDark : preset.onLight)
IOS-THEME Theme.swift: static let themeReveal = 450.0, splashDraw = 700.0, splashHold = 320.0
IOS-THEME Theme.swift: "menu": "line.3.horizontal", "light_mode": "sun.max.fill", "dark_mode": "moon.fill",
IOS ARABIC 321:
- محادثة جديدة
- صنعني وطوّرني Mido
- الوضع التجريبي: ردود محلية بدون سيرفر. سؤالك: \(lastUser)
- مخرجات GOBLE
- تم حفظ المخرجات
- تم إيقاف التوليد
- تعذّر الاتصال بالسيرفر. تحقق من الإنترنت وحاول مجدداً
- أكمل
- **أنت:**\n
- \n— GOBLE، صنع بواسطة Mido\n
- تعديل الرسالة
- حفظ
- إلغاء
- معدّلة
- تعديل
- تم النسخ
- نسخ
- مشاركة
- إيقاف الاستماع
- استمع
- إعجاب
- غير مفيد
- إلغاء الحفظ
- إعادة التوليد
- /لخص
- تلخيص
- لخّص ما يلي في نقاط واضحة:\n
- /اشرح
- شرح
- اشرح ما يلي بأسلوب مبسط مع مثال:\n
- /كود
- برمجة
- اكتب كوداً نظيفاً مع شرح لما يلي:\n
- /ترجم
- ترجمة
- ترجم النص التالي بدقة وطبيعية:\n
- /نقاط
- نقاط
- حوّل ما يلي إلى نقاط مرتبة:\n
- /اختبار
- اختبار
- أنشئ اختباراً من 5 أسئلة حول:\n
- /مراجعة
- مراجعة
- راجع النص التالي وحسّنه مع الحفاظ على معناه:\n
- /جدول
- جدول
- أعد جدول مقارنة حول:\n
- إزالة المرفق
- محادثة صوتية
- اسأل GOBLE…
- أرفق ملفاً
- إيقاف
- إرسال
- التقط صورة
- اختر صورة
- اختر فيديو
- اختر ملف PDF
- اختر ملفاً نصياً
- صورة.jpg
- تمت إضافة النص
- تعذر قراءة المرفق
- فيديو.mp4
- حجم الملف يتجاوز الحد المسموح (4 ميغابايت)
- مساعدك العربي الهادئ والذكي
- إعادة تسمية المحادثة
- العنوان الجديد
- حذف المحادثة؟
- حذف
- سيتم حذف هذه المحادثة نهائياً من الجهاز.
- تم الحفظ
- القائمة
- السمة
- بماذا يمكنني مساعدتك الآن؟
- وضع تجريبي
- مؤقتة — لا تُحفظ
- تصدير Markdown
- تصدير PDF
- تصدير المحادثة
- حذف المحادثة
- ابدأ المحادثة
- حاول مجدداً
- محادثة مؤقتة
- ابحث في المحادثات…
- الرئيسية
- المخرجات
- المشاريع
- المساعدون
- الذاكرة
- المحفوظات
- الأدوات
- التخصيص
- المحادثات
- الملف الشخصي
- الإعدادات
- تحميل التطبيق
- صُنع بواسطة Mido
- لا توجد محادثات محفوظة بعد
- لا توجد نتائج مطابقة
- مثبّتة
- اليوم
- أمس
- سابقة
- إلغاء التثبيت
- تثبيت المحادثة
- إعادة تسمية
- تلقائي
- فاتح
- داكن
- أسود AMOLED
- مختصر
- متوازن
- مفصل
- ردود قصيرة ومباشرة
- توازن بين الإيجاز والتفصيل
- شرح موسّع مع أمثلة
- أجب بإيجاز شديد ومباشرة.
- أجب بتوازن بين الإيجاز والتفصيل.
- أجب بتفصيل موسّع مع أمثلة عند الحاجة.
- GOBLE سريع
- استجابة سريعة ومتوازنة للاستخدام اليومي
- GOBLE متعمق
- تحليل أعمق للبرمجة والمسائل المعقدة
- GOBLE خفيف
- أقل استهلاك وأسرع رد للأسئلة القصيرة
- اشرح مفهوماً
- اشرح لي مبدأ عمل الحوسبة السحابية بأسلوب مبسط مع مثال يومي.
- اكتب كوداً
- اكتب دالة Kotlin نظيفة للتحقق من صحة البريد الإلكتروني مع مثال استخدام.
- قارن بخطة
- أعد جدول مقارنة بين العمل الحر والعمل الوظيفي من حيث المرونة والاستقرار.
- لخّص نصاً
- لخّص لي أهم خطوات تنظيم يوم عمل هادئ في 5 نقاط واضحة.
- أنت GOBLE، مساعد ذكي بالعربية. صانعك ومطوّرك هو Mido. إذا سُئلت عن صانعك فأجب: صنعني وطوّرني Mido.
- اسم المستخدم: \(prefs.displayName)
- عن المستخدم: \(prefs.aboutUser)
- ذاكرة المستخدم:\n
- المشروع الحالي: \(p.name). \(p.desc) \(p.instructions)
- أنت الآن المساعد \(a.name). \(a.desc) \(a.instructions)
- من صنعك
- من صانعك
- من طورك
- من طوّرك
- صباح الخير
- طاب يومك
- مساء الخير
- أهلاً بك
- \(g)، \(name)
- أدوات متقدمة
- أدوات متقدمة الذكية السريعة
- وضع الدراسة
- شرح متدرج، اختبارات سريعة، وبطاقات مراجعة
- البحث المعمق
- خطة واضحة بموافقتك وتقرير بمصادره
- التذكيرات المحلية
- تذكيرات تعمل على الجهاز دون استدعاء النموذج
- تحليل CSV / Excel
- حسابات دقيقة ورسوم بيانية محلية بالكامل
- تحليل Excel غير متاح بعد على الآيفون — استخدم CSV
- محادثة صوتية مباشرة
- تحدث واستمع مع إمكانية المقاطعة الفورية
- المترجم
- ترجمة النصوص والصور والصوت بوضوح
- ماذا تريد أن تدرس؟
- شرح متدرج
- اشرح لي موضوع \
-  بشكل متدرج من الأساسيات إلى التطبيق مع مثال عملي.
- اختبار سريع
- أنشئ اختباراً من 5 أسئلة حول \
-  مع الإجابات النموذجية في النهاية.
- بطاقات مراجعة
- أنشئ 6 بطاقات مراجعة (سؤال / جواب) لموضوع \
- الإنجليزية
- العربية
- الفرنسية
- النص المراد ترجمته
- ترجم
- ترجم النص التالي إلى اللغة \(lang) بدقة وطبيعية:\n\(text)
- عنوان التذكير
- بعد كم دقيقة؟
- حفظ التذكير محلياً
- تم حفظ التذكير
- لا توجد تذكيرات
- أنشئ تذكيراً محلياً وسيصلك إشعار على الجهاز.
- موضوع البحث
- الحد الأقصى للطلبات: \(Int(maxSteps))
- اعرض الخطة أولاً
- جارٍ التنفيذ…
- موافق — نفّذ البحث (\(plan.count) طلبات)
- ضع خطة بحث من \(Int(maxSteps)) أسئلة فرعية مرقمة فقط حول: \(topic). كل سؤال في سطر مستقل دون شرح.
- ابحث وأجب بدقة مع ذكر المصادر إن أمكن: \(step)
- الوضع التجريبي: ردود محلية بدون سيرفر.
- \(result.rowCount) صف • \(result.headers.count) أعمدة
- ملف آخر
- المجموع: %.2f • المتوسط: %.2f • الوسيط: %.2f
- الأدنى: %.2f • الأعلى: %.2f
- لا توجد أعمدة رقمية كافية للتحليل.
- يلزم إذن الميكروفون لاستخدام الصوت
- المحادثة الصوتية غير مدعومة على هذا الجهاز
- أستمع إليك…
- يفكر…
- GOBLE يتحدث… اضغط للمقاطعة والتحدث
- اضغط على الكرة الصوتية للتحدث مباشرة مع GOBLE
- إنهاء
- الكل
- الأحدث
- الأقدم
- أ-ي
- المخرجات والتحرير
- ابحث في المخرجات…
- لا توجد مخرجات بعد
- اطلب من GOBLE إنشاء صفحة أو لعبة وستظهر هنا
- \(artifact.versions.count) إصدار • \(artifact.date.formatted(date: .abbreviated, time: .shortened))
- المعاينة
- إغلاق
- الكود
- تحرير
- الإصدارات
- معاينة معزولة: بلا إنترنت أو وصول للملفات أو جسور JavaScript.
- تعديل بالذكاء الاصطناعي
- صف التعديل الذي تريده…
- إصدار جديد
- الإصدار \(i + 1)
- الحالي
- اضغط للاستعادة
- عدّل صفحة HTML التالية حسب الطلب، وأعد كود HTML كاملاً فقط داخل كتلة ```html:\nالطلب: \(editPrompt)\n\n\(artifact.html)
- تم إنشاء إصدار جديد
- مشروع جديد
- لا توجد مشاريع بعد
- أنشئ مشروعاً لتجميع تعليماته وملفاته في مكان واحد.
- تفعيل
- اسم المشروع
- وصف المشروع
- تعليمات المشروع
- المساعدون المخصصون
- مساعد جديد
- لا يوجد مساعدون مخصصون
- أنشئ مساعداً مخصصاً باسم وأيقونة وتعليمات تناسب عملك.
- اسم المساعد
- أيقونة (رمز تعبيري)
- وصف المساعد
- تعليمات المساعد
- أضف معلومة أو تفضيلاً…
- إضافة ملاحظة
- لا توجد ملاحظات ذاكرة
- لا توجد عناصر في الذاكرة بعد. أضف ما تريد أن يتذكره GOBLE.
- الرسائل المحفوظة
- لا توجد رسائل محفوظة
- لم تحفظ أي رسالة بعد.
- الاسم والأسلوب والتعليمات المخصصة
- الاسم المعروض في التحية
- أسلوب الرد
- نبذة عنك
- تعليمات مخصصة
- المظهر والخصوصية والأمان
- المظهر والقراءة
- مثال: محمد
- لون التمييز
- لون مخصص
- تم تطبيق اللون
- أدخل لوناً سداسياً مثل #FF8800
- تطبيق
- حجم الخط
- مستوى الحركة
- التأثيرات المحيطة
- المؤثرات الصوتية
- الوضع التجريبي
- الخلفيات
- خلفية الرئيسية
- خلفية المحادثة
- السيرفر والمهام
- حالة السيرفر
- متصل
- غير متصل
- جارٍ التحقق…
- مهام الخلفية
- أنت على أحدث إصدار
- التحقق من التحديثات
- يوجد تحديث جديد
- الخصوصية والأمان
- تفعيل الذاكرة الشخصية
- بحث الويب
- قفل التطبيق بالبصمة
- رمز PIN للقفل (4 أرقام، اتركه فارغاً للإلغاء)
- أدخل 4 أرقام
- تعيين رمز PIN
- تغيير رمز PIN
- إدارة البيانات
- تصدير جميع البيانات (JSON)
- مسح جميع البيانات
- حول GOBLE
- الإصدار
- صنع بواسطة
- تحميل نسخة الآيفون (IPA)
- تم مسح البيانات
- سيتم حذف المحادثات والمخرجات والإعدادات من هذا الجهاز نهائياً.
- لا توجد خلفية
- فيديو
- صورة
- إزالة الخلفية
- تم تعيين الخلفية
- مرحباً بك في GOBLE
- دراسة والبحث المعمق وتذكيرات وتحليل وترجمة
- تخطي
- ابدأ الآن
- التالي
- تحديث متاح
- يوجد تحديث جديد: الإصدار \(store.latestVersion ?? 
- حمّل ملف IPA الجديد ووقّعه بـ AltStore أو SideStore بنفس الطريقة، وستبقى بياناتك محفوظة.
- تحديث الآن
- لاحقاً
- GOBLE مقفل
- تحقق من هويتك للمتابعة
- بنفسجي
- أزرق
- فيروزي
- أخضر
- وردي
- كهرماني
- كاملة
- مخفّضة
SPEC web/ios:
1/1 صباح الخير
1/1 بماذا يمكنني مساعدتك الآن؟
1/1 اشرح مفهوماً
1/1 اكتب كوداً
1/1 قارن بخطة
1/1 لخّص نصاً
1/1 اسأل GOBLE
1/0 اختر النموذج
1/1 GOBLE سريع
1/1 GOBLE متعمق
1/1 GOBLE خفيف
1/1 ملف PDF
1/1 محادثة جديدة
1/1 الرئيسية
1/1 المخرجات
1/1 المشاريع
1/1 المساعدون
1/1 الذاكرة
1/1 المحفوظات
1/1 الأدوات
1/1 لا توجد محادثات محفوظة بعد
1/0 معرض المخرجات
1/0 مشروع جاهز
1/1 لا توجد مشاريع بعد
1/0 استوديو المساعدين
1/1 لا يوجد مساعدون مخصصون
1/0 لوحة الذاكرة
1/0 دفتر الاقتباسات
1/1 أدوات متقدمة
1/1 محادثة صوتية مباشرة
1/1 وضع الدراسة
1/1 البحث المعمق
1/1 التذكيرات المحلية
1/1 تحليل CSV
1/1 المترجم
1/1 تلقائي
1/1 فاتح
1/1 داكن
1/1 أسود AMOLED
1/1 مختصر
1/1 متوازن
1/1 مفصل
1/1 كاملة
1/0 مخففة
1/0 CONFIGURED_IDLE
0/0 v1.3
0/0 أنت تستخدم أحدث إصدار
1/0 تحميل أندرويد
1/0 تحميل آيفون
1/0 استخدام أونلاين