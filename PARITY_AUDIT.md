
# FILE app/src/main/java/com/example/MainActivity.kt chars=9454
FUN: MainActivity, onCreate, onNewIntent, handleIncomingIntent
ARABIC 0:
ICONS: Lock:1
COLORS: 

# FILE app/src/main/java/com/example/widget/GobleWidgetProvider.kt chars=1479
FUN: GobleWidgetProvider, onUpdate, launchPendingIntent
ARABIC 0:
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/domain/provider/ModelProvider.kt chars=1386
FUN: ChatTurn, HealthResult, Delta, QuotaUpdated, Completed, Failed, checkHealth, checkForUpdate, streamChat
ARABIC 0:
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/domain/model/GobleModels.kt chars=9179
FUN: ThemeMode, fromId, MotionMode, fromId, AccentPreset, fromId, parseHexColorOrNull, relativeLuminance, channel, contrastRatio, bestOnColor, ResponseStyle, fromId, GobleModelOption, ServerStatus, ArtifactKind, fromId, AttachmentKind, PendingAttachment, GoblePreferences, Idle, Connecting, Streaming, Error, PromptSuggestion, SlashCommand, SpreadsheetColumnStat, SpreadsheetAnalysis, ResearchStep, ChatSection, AppUpdateInfo, Idle, Checking, UpToDate, UpdateAvailable, NotConfigured, Error
ARABIC 67:
- تلقائي
- فاتح
- داكن
- أسود AMOLED
- كاملة
- مخففة
- بلا
- بنفسجي
- أزرق
- فيروزي
- أخضر
- وردي
- كهرماني
- مخصص
- مختصر
- أجب بإيجاز ووضوح مباشر دون إطالة.
- متوازن
- أجب بتوازن بين الوضوح والتفصيل المفيد.
- مفصل
- قدّم شرحاً مفصلاً ومنظماً مع أمثلة عملية.
- GOBLE سريع
- استجابة سريعة ومتوازنة للاستخدام اليومي
- GOBLE متعمق
- تحليل أعمق للبرمجة والمسائل المعقدة
- GOBLE خفيف
- أقل استهلاك وأسرع رد للأسئلة القصيرة
- كود
- صفحة HTML
- مستند Markdown
- مستند
- صورة
- فيديو
- ملف PDF
- ملف نصي
- جدول بيانات
- اشرح مفهوماً
- اشرح لي مبدأ عمل الحوسبة السحابية بأسلوب مبسط مع مثال يومي.
- اكتب كوداً
- اكتب دالة Kotlin نظيفة للتحقق من صحة البريد الإلكتروني مع مثال استخدام.
- قارن بخطة
- أعد جدول مقارنة بين العمل الحر والعمل الوظيفي من حيث المرونة والاستقرار.
- لخّص نصاً
- لخّص لي أهم خطوات تنظيم يوم عمل هادئ في 5 نقاط واضحة.
- /لخص
- تلخيص سريع
- لخّص النص التالي في نقاط واضحة:\n
- /اشرح
- شرح مبسط
- اشرح لي بأسلوب مبسط وخطوات متدرجة:\n
- /كود
- كتابة كود
- اكتب كوداً نظيفاً ومنظماً مع تعليقات مختصرة لـ:\n
- /ترجم
- ترجمة دقيقة
- ترجم النص التالي ترجمة طبيعية مع الحفاظ على المعنى:\n
- /نقاط
- قائمة منظمة
- حوّل الفكرة التالية إلى قائمة نقاط عملية:\n
- /اختبار
- اختبار قصير
- أنشئ 3 أسئلة اختبار مع إجاباتها الصحيحة حول:\n
- /مراجعة
- تحسين وصياغة
- راجع وحسّن صياغة النص التالي ليكون أوضح وأكثر هدوءاً:\n
- /جدول
- تنسيق كجدول
- اعرض المعلومات التالية في جدول Markdown منظم:\n
ICONS: 
COLORS: 0xFF000000:1, 0xFFFFFFFF:1, 0xFF17172B:1

# FILE app/src/main/java/com/example/data/GobleRepository.kt chars=9990
FUN: GobleRepository, observeMessages, getSession, getMessagesOnce, createSession, renameSession, togglePinSession, deleteSession, touchSession, addMessage, updateMessage, deleteMessagesAfter, saveArtifact, getArtifactVersions, deleteArtifactGroup, saveProject, updateProject, deleteProject, saveAssistant, updateAssistant, deleteAssistant, addMemory, updateMemory, deleteMemory, getMemoriesOnce, addReminder, toggleReminderDone, deleteReminder, checkServerHealth, checkForUpdate, streamAssistantReply, buildSystemInstruction, exportAllAsJson, clearAllLocalData, setThemeMode
ARABIC 8:
- محادثة جديدة
- أنت GOBLE، مساعد ذكاء اصطناعي عربي ودود وصادق ومباشر.
- ترد بلغة المستخدم، بدون تملق أو مبالغة، وتقول \
-  عند الشك ولا تختلق أي مصادر.
- ترفض الطلبات الضارة بلطف ووضوح.
- \nتعليمات المساعد المخصص:\n$assistantInstructions
- \nتعليمات المشروع:\n$projectInstructions
- \nمعلومات يتذكرها GOBLE عن المستخدم:
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/util/ArtifactExtractor.kt chars=2774
FUN: ArtifactExtractor, extract
ARABIC 5:
- تطبيق HTML #${idx + 1}
- مستند Markdown #${idx + 1}
- كود ${lang.uppercase()} #${idx + 1}
- مستند #${idx + 1}
- تطبيق HTML
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/util/AttachmentProcessor.kt chars=11943
FUN: AttachmentProcessor, processImageUri, processCameraBitmap, buildImageAttachment, processDocumentUri, processVideoUri, processVideoInternal, processPdf, saveTempFile, decodeScaledBitmap, scaleBitmap, queryFileName, queryFileSize
ARABIC 15:
- تعذر قراءة الصورة
- حجم الصورة كبير جداً
- صيغة الصورة غير مدعومة
- حجم الملف يتجاوز الحد المسموح (4 ميغابايت)
- تعذر قراءة الملف النصي
- حجم الملف يتجاوز الحد المسموح
- \n… [تم اقتصاص الباقي]
- حجم الفيديو يتجاوز الحد المسموح (50 ميغابايت)
-  (المدة: $it ث، الحجم: $sizeMb MB)
-  (الحجم: $sizeMb MB)
- فيديو مرفق باسم \
- تعذر قراءة ملف PDF
- حجم ملف PDF يتجاوز 4 ميغابايت
- ملف PDF مرفق باسم \
-  (عدد الصفحات: $pageCount). الصورة المرفقة هي الصفحة الأولى للمعاينة.
ICONS: 
COLORS: Color.WHITE:1

# FILE app/src/main/java/com/example/data/util/BiometricLockHelper.kt chars=2814
FUN: BiometricLockHelper, isBiometricAvailable, authenticate, onAuthenticationSucceeded, onAuthenticationError, onAuthenticationFailed
ARABIC 3:
- تم إلغاء التحقق
- تعذر التحقق من الهوية
- تعذر فتح نافذة المصادقة الحيوية
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/util/ExportHelper.kt chars=5994
FUN: ExportHelper, formatSessionMarkdown, writeSessionPdf, newPage, drawWrapped, exportAllDataJson, writeTextToUri, shareText
ARABIC 5:
- **أنت**
- > مرفق: ${msg.attachmentName}
- أنت:
- تعذر فتح مسار الحفظ
- مشاركة من GOBLE
ICONS: 
COLORS: Color.rgb:3

# FILE app/src/main/java/com/example/data/util/GobleSpeechManager.kt chars=6901
FUN: GobleSpeechManager, onInit, onStart, onDone, onError, speak, stopSpeaking, startListening, onReadyForSpeech, onBeginningOfSpeech, onRmsChanged, onBufferReceived, onEndOfSpeech, onError, onResults, onPartialResults, onEvent, stopListening, release
ARABIC 7:
-  كود برمجي 
- التعرف على الكلام غير متوفر على هذا الجهاز
- تعذر التقاط الصوت
- لم يُلتقط كلام واضح
- يلزم إذن الميكروفون
- توقف الإملاء الصوتي
- تعذر تشغيل الميكروفون
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/util/ReminderScheduler.kt chars=3540
FUN: ReminderScheduler, ensureChannel, schedule, cancel, ReminderReceiver, onReceive
ARABIC 3:
- تذكيرات GOBLE المحلية
- تذكيرات محلية تعمل على جهازك دون استدعاء النموذج.
- تذكير من GOBLE
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/util/SpreadsheetAnalyzer.kt chars=9052
FUN: SpreadsheetAnalyzer, analyzeUri, parseCsv, parseXlsx, parseSharedStrings, parseSheetXml, buildAnalysis, formatSummaryForPrompt
ARABIC 8:
- تعذر فتح الملف
- تعذر العثور على الورقة الأولى داخل ملف Excel
- الملف فارغ
- عمود ${c + 1}
- تحليل ملف البيانات \
-  (${analysis.rowCount} صف):
- الأعمدة: ${analysis.headers.joinToString(
- - %s: عدد=%d | مجموع=%.2f | متوسط=%.2f | أدنى=%.2f | أعلى=%.2f | وسيط=%.2f
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/demo/DemoReplyProvider.kt chars=4286
FUN: DemoReplyProvider, streamDemoReply, isValidEmail, main
ARABIC 11:
- [رد تجريبي]
- كود
- بريد
- جدول
- مقارنة
- قارن
- لخّص
- تنظيم
- يوم
- فهمت طلبك بوضوح: **«${prompt.take(60)}»**. هذه معاينة مختصرة لواجهة الرد الهادئ في GOBLE.
- $extra\n\n> **$DEMO_TAG** — يُحذف هذا الرد التجريبي عند ربط الخادم.
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/security/TokenCipher.kt chars=2687
FUN: TokenCipher, getOrCreateKey, encrypt, decrypt
ARABIC 0:
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/local/GobleDao.kt chars=4583
FUN: observeSessions, getAllSessionsOnce, getSessionById, insertSession, updateSession, deleteSession, deleteAllSessions, observeMessages, getMessagesOnce, getAllMessagesOnce, observeSavedMessages, insertMessage, updateMessage, deleteMessage, deleteMessagesAfter, observeArtifacts, getArtifactVersions, insertArtifact, deleteArtifactGroup, deleteAllArtifacts, observeProjects, insertProject, updateProject, deleteProject, deleteAllProjects, observeAssistants, insertAssistant, updateAssistant, deleteAssistant, deleteAllAssistants, observeMemories, getMemoriesOnce, insertMemory, updateMemory, deleteMemory, deleteAllMemories, observeReminders, insertReminder, updateReminder, deleteReminder, deleteAllReminders
ARABIC 0:
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/local/GobleDatabase.kt chars=1001
FUN: GobleDatabase, gobleDao, getInstance
ARABIC 0:
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/local/GobleEntities.kt chars=2753
FUN: SessionEntity, MessageEntity, ArtifactEntity, ProjectEntity, AssistantEntity, MemoryEntity, ReminderEntity
ARABIC 0:
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/local/GoblePreferencesRepository.kt chars=8064
FUN: GoblePreferencesRepository, Keys, getDecryptedToken, saveServerConfig, setUserName, setModelName, setAccentPreset, setCustomAccentHex, setDemoModeEnabled, setMotionMode, setAmbientEffectsEnabled, setBackgrounds, setSoundEffectsEnabled, clearServerToken, setThemeMode, setResponseStyle, setFontScale, setBiometricEnabled, setMemoryEnabled, setWebSearchEnabled, setRemainingQuota, saveDraft, clearAllPreferencesKeepingServer
ARABIC 0:
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/data/remote/CloudflareWorkerModelProvider.kt chars=13085
FUN: CloudflareWorkerModelProvider, checkHealth, checkForUpdate, streamChat
ARABIC 16:
- الخادم لم يُجهّز بعد
- الرابط يجب أن يبدأ بـ https://
- تعذر الاتصال بالخادم
- استجاب الخادم برمز ${resp.code}
- تعذر الوصول إلى الخادم. تأكد من الرابط واتصال الإنترنت.
- رابط الخادم غير صالح للتحقق من التحديثات
- تعذر التحقق من التحديثات (HTTP ${resp.code})
- تعذر الوصول للخادم للتحقق من التحديثات
- تعذر الاتصال بالخادم. أعد المحاولة لاحقاً.
- وصلت للحد اليومي للطلبات. حاول غداً.
- حدث خطأ من الخادم (HTTP ${response.code}).
- لم يصل رد من الخادم.
- \n\n**المصادر:**\n
- انتهت مهلة الاتصال بالخادم. أعد المحاولة.
- انقطع الاتصال بالخادم. تحقق من الإنترنت وأعد المحاولة.
- حدث خطأ غير متوقع.
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/ui/GobleApp.kt chars=56599
FUN: GobleApp, startLiveVoiceListening, triggerVoiceDictation, navigateTo
ARABIC 18:
- تم تصدير جميع البيانات
- تعذر حفظ الملف
- تم تنزيل المخرج
- تعذر التنزيل
- يلزم إذن الميكروفون لاستعمال الدردشة الصوتية
- تم حذف المحادثة
- تراجع
- مشروع: $it
- مساعد: $it
- GOBLE سريع
- لا يوجد اتصال بالإنترنت — وضع القراءة
- تحديث جديد متاح (v${availableUpdate.latestVersionName})
- عرض
- تم تفعيل المشروع للمحادثات القادمة
- تم إلغاء تحديد المشروع
- تم تفعيل المساعد المخصص
- تم الرجوع للمساعد العام
- تم النسخ
ICONS: CloudOff:1, SystemUpdate:1, Menu:1, KeyboardArrowDown:1, LightMode:1, DarkMode:1, AddComment:1
COLORS: Color.Transparent:3

# FILE app/src/main/java/com/example/ui/GobleViewModel.kt chars=39546
FUN: GobleViewModel, registerConnectivityMonitor, checkNow, onAvailable, onLost, consumeSnackbar, showMessage, setDrawerSearch, setInChatSearch, updateDraft, selectProjectContext, selectAssistantContext, startNewChat, openSession, togglePin, renameSession, deleteSession, undoDeleteSession, clearUndoSession, attachPhoto, attachVideo, attachCameraBitmap, attachDocument, clearAttachment, saveServerConfig, clearActivationToken, testServerConnection, checkForUpdate, openUpdateSheet, dismissUpdateSheet, setUserName, setModelName, setAccentPreset, setCustomAccentHex, setDemoModeEnabled, setMotionMode, setAmbientEffectsEnabled, setBackgrounds, setSoundEffectsEnabled, setThemeMode, cycleQuickTheme, cycleResponseStyle, setResponseStyle, setFontScale, setBiometricEnabled, setMemoryEnabled, setWebSearchEnabled, sendPrompt, executeStream, stopGeneration, retryLastPrompt, continueTruncatedReply, regenerateFromLastUser, editUserMessage, toggleSaveMessage, setMessageFeedback, saveArtifactNewVersion, createArtifact, deleteArtifactGroup, addProject, deleteProject, addAssistant, deleteAssistant, addMemory, updateMemory, deleteMemory, addReminder, toggleReminder, deleteReminder, analyzeSpreadsheetUri, buildResearchPlan, approveAndRunResearch, buildAllDataJson, clearAllData, onCleared, Factory
ARABIC 26:
- تعذر قراءة الصورة
- تعذر قراءة الفيديو
- تعذر معالجة الصورة
- تعذر قراءة الملف
- تم حفظ إعدادات الخادم بأمان
- الخادم لم يُجهّز بعد
- تم حذف رمز التفعيل
- أنت على أحدث إصدار (v${state.currentVersionName})
- أضف رابط الخادم أولاً للتحقق من التحديثات
- حلل المرفق التالي.
- محادثة جديدة
- مرفق: ${attachment?.fileName}
- الخادم لم يُجهّز بعد. افتح الإعدادات لإضافة رابط الخادم ورمز التفعيل.
- أكمل من حيث توقفت بالضبط دون تكرار ما سبق.
- تم حفظ الإصدار $nextVersion
- مستند جديد
- تم ضبط التذكير محلياً بعد $minutesFromNow دقيقة
- تعذر تحليل الملف
- تعريف شامل وحدود موضوع: $clean
- أهم الحقائق والأرقام والمقارنات الأساسية حول $clean
- التحديات والمخاطر والآراء المختلفة حول $clean
- أمثلة وتطبيقات عملية متعلقة بـ $clean
- خلاصة تنفيذية وتوصيات واضحة حول $clean
- # تقرير بحث: $topic\n\n
- أنت باحث موضوعي صادق. أجب بالعربية بوضوح، ولا تختلق مصادر أو روابط أبداً.
- تم مسح جميع البيانات المحلية
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/ui/components/GobleBrandMark.kt chars=9855
FUN: GobleLogoMark, GobleLogoMarkAnimated, GobleThinkingLogo, ServerNotConfiguredBanner
ARABIC 0:
ICONS: CloudOff:1, Settings:1
COLORS: 

# FILE app/src/main/java/com/example/ui/components/GobleComposerBar.kt chars=35448
FUN: ComposerActionState, GobleComposerBar, closeAttachMenu, openAttachMenu, toggleAttachMenu, AboveStartPopupPositionProvider, calculatePosition, AttachPopupItem
ARABIC 5:
- $sizeLabel • ${attachment.pageCount} ص
- صورة
- فيديو
- ملف PDF
- ملف
ICONS: Videocam:2, PictureAsPdf:2, PlayArrow:1, TableChart:1, Description:1, Close:1, Add:1, Image:1, InsertDriveFile:1, Mic:1, Stop:1
COLORS: Color.Transparent:4

# FILE app/src/main/java/com/example/ui/components/GobleDrawer.kt chars=23237
FUN: GobleModalDrawer, GoblePermanentDrawer, GobleDrawerBody, DrawerNavRow, SwipeableSessionDrawerRow, SessionDrawerRow
ARABIC 1:
- الملف الشخصي
ICONS: Delete:2, PushPin:2, Add:1, VisibilityOff:1, Search:1, Home:1, Code:1, Folder:1, SmartToy:1, Psychology:1, Bookmark:1, AutoAwesome:1, Settings:1, MoreVert:1, Edit:1
COLORS: Color.Transparent:1

# FILE app/src/main/java/com/example/ui/components/GobleMarkdownRenderer.kt chars=25763
FUN: Heading, Paragraph, Bullet, Quote, Code, MathBlock, Table, Divider, GobleMarkdownText, GobleCodeBlockCard, GobleMathCard, GobleMarkdownTable, parseMarkdownBlocks, splitTableRow, buildInlineStyled, highlightCode
ARABIC 4:
- تم نسخ الكود
- كود ${block.language.uppercase()}
- طي الكود
- فتح الكود
ICONS: ExpandMore:1, OpenInNew:1, ContentCopy:1, Functions:1
COLORS: Color.Transparent:1

# FILE app/src/main/java/com/example/ui/components/GobleMotionWidgets.kt chars=14893
FUN: AnimatedCheckmark, ShimmerText, LikeBurstButton, RotatingRegenerateButton, VoiceOrbState, GobleVoiceOrb, ThemeRevealOverlay
ARABIC 1:
- يفكر...
ICONS: ThumbUp:1, Refresh:1
COLORS: Color.copy:1

# FILE app/src/main/java/com/example/ui/components/GobleSheetsAndStates.kt chars=15647
FUN: AttachmentsBottomSheet, SheetGridAction, ModelSelectorBottomSheet, MessageOptionsBottomSheet, SheetListItem, GobleSkeletonLoadingState, GobleStatusCard
ARABIC 10:
- إرفاق محتوى
- كاميرا
- صورة
- ملف نصي
- اختر النموذج
- نسخ الرد
- قراءة صوتية
- حفظ في المفضلة
- مشاركة
- إعادة التوليد
ICONS: PhotoCamera:1, Image:1, PictureAsPdf:1, Description:1, Check:1, ContentCopy:1, BookmarkBorder:1, Share:1, Refresh:1, CloudOff:1, ErrorOutline:1
COLORS: 

# FILE app/src/main/java/com/example/ui/components/GobleUpdateSheet.kt chars=10406
FUN: UpdateAvailableBottomSheet
ARABIC 7:
- تحديث مهم مطلوب
- تحديث جديد متاح
- يرجى تحديث GOBLE لمتابعة استخدام التطبيق بأمان وأفضل أداء.
- يتوفر إصدار أحدث من GOBLE بتحسينات جديدة.
- ما الجديد
- تحديث الآن
- لاحقاً
ICONS: NewReleases:1, SystemUpdate:1, Download:1
COLORS: 

# FILE app/src/main/java/com/example/ui/components/GobleInAppUpdate.kt/GobleInAppUpdate.kt chars=7989
FUN: GobleInAppUpdateScreen, install, startDownload
ARABIC 10:
- فشل تحميل التحديث. تحقق من الاتصال وحاول مرة أخرى.
- يوجد تحديث جديد
- الإصدار الحالي: 
-   •  الإصدار الجديد: 
- ما الجديد
- جارٍ التحميل داخل التطبيق: 
- تثبيت التحديث
- إعادة المحاولة
- تحديث الآن
- لاحقا
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/ui/theme/Color.kt chars=1640
FUN: 
ARABIC 0:
ICONS: 
COLORS: 0xFFFFFFFF:2, 0xFF3A3833:2, 0xFFFAF9F6:1, 0xFFF1EFE9:1, 0xFFE4E1D8:1, 0xFF1F1E1B:1, 0xFF6B6860:1, 0xFF5B5BD6:1, 0xFF237A4B:1, 0xFFA66312:1, 0xFFC0362C:1, 0xFF1C1B19:1, 0xFF262522:1, 0xFF302E2A:1, 0xFFECEAE3:1, 0xFFA8A59C:1, 0xFF9D9DF2:1, 0xFF17172B:1, 0xFF6AD095:1, 0xFFEDB464:1, 0xFFF08078:1, 0xFF000000:1, 0xFF0D0D0C:1, 0xFF191816:1, 0xFF2A2825:1, 0xFF1E1D1B:1, 0xFF282623:1, 0xFFF0ECE3:1, 0xFF8C877C:1, 0xFF98C99B:1, 0xFFA6A6F5:1, 0xFFE1E1FB:1, 0xFF3A3A70:1

# FILE app/src/main/java/com/example/ui/theme/GobleFeedback.kt chars=3079
FUN: GobleFeedbackEvent, GobleFeedbackController, perform, playShortTone, rememberGobleFeedback
ARABIC 0:
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/ui/theme/GobleMotion.kt chars=12701
FUN: GobleMotion, pressFloatSpec, enterFloatSpec, screenTween, sheetTween, GobleMotionConfig, scaleDuration, staggerDelay, readSystemReduceMotion, readPowerSaveMode, rememberLoopsActive, Modifier, Modifier, Modifier, Modifier, Modifier
ARABIC 0:
ICONS: 
COLORS: Color.copy:2, Color.Transparent:2

# FILE app/src/main/java/com/example/ui/theme/Theme.kt chars=10635
FUN: GobleColors, resolveAccentPair, GobleTheme
ARABIC 0:
ICONS: 
COLORS: Color.White:1

# FILE app/src/main/java/com/example/ui/theme/Type.kt chars=2961
FUN: 
ARABIC 0:
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/ui/screens/GobleArtifactsScreen.kt chars=31456
FUN: GobleArtifactsScreen, ArtifactCanvasEditor, IsolatedHtmlWebView, shouldOverrideUrlLoading
ARABIC 8:
- معرض المخرجات
- الأكواد والصفحات والمستندات المستخرجة
- ${grouped.size} عنصر
- الكل
- كود
- مستند
- الإصدار ${activeVersion.version} / ${versions.size}
- حفظ كإصدار جديد
ICONS: Download:2, Delete:1, Visibility:1, Edit:1, Security:1, Save:1
COLORS: 

# FILE app/src/main/java/com/example/ui/screens/GobleChatScreen.kt chars=30523
FUN: GobleChatScreen, UserChatBubble, StreamingAssistantMessage, AssistantChatMessage
ARABIC 7:
- تم النسخ
- يفكر…
- لا يوجد اتصال بالإنترنت
- حدث خطأ أثناء التوليد
- النزول لآخر رسالة
- [رد تجريبي]
- رد تجريبي
ICONS: VisibilityOff:1, Close:1, ArrowDownward:1, Description:1, Edit:1, PlayArrow:1, ContentCopy:1, Stop:1, ThumbDown:1, Bookmark:1, BookmarkBorder:1, Share:1, MoreHoriz:1
COLORS: 

# FILE app/src/main/java/com/example/ui/screens/GobleHomeScreen.kt chars=11895
FUN: GobleHomeScreen, HomeSuggestionCard
ARABIC 2:
- $baseGreeting، ${preferences.userName.trim()}
- وضع العرض التجريبي
ICONS: 
COLORS: 

# FILE app/src/main/java/com/example/ui/screens/GoblePersonalizationScreens.kt chars=48635
FUN: GobleProjectsScreen, assistantIconFor, GobleAssistantsScreen, GobleMemoryScreen, GobleSavedMessagesScreen, DistinctEmptyState
ARABIC 32:
- المشروع النشط الآن
- مساحات العمل والمشاريع
- ${projects.size} ملف مشروع جاهز
- إلغاء التفعيل
- لا توجد مشاريع بعد
- اجمع تعليماتك وملاحظاتك في ملف مشروع لتوجيه المحادثات بدقة.
- نشط
- تفعيل
- استوديو المساعدين
- اختر شخصية مخصصة بأسلوب وتعليمات جاهزة
- لا يوجد مساعدون مخصصون
- أنشئ مساعداً للبرمجة أو الكتابة أو التلخيص بنبرة تناسبك تماماً.
- مُفعّل ✓
- ذكي
- برمجة
- كتابة
- إبداع
- تحليل
- لوحة الذاكرة
- مفعّلة • ${memories.size} معلومة محفوظة
- موقوفة من الإعدادات
- ذاكرة فارغة
- أضف تفضيلاتك أو أسلوبك المفضل ليظهر هنا كبطاقات تفكير سريعة.
- دفتر الاقتباسات
- الردود التي حفظتها للرجوع إليها
- ابحث داخل المحفوظات…
- لا توجد محفوظات بعد
- لا توجد نتائج مطابقة
- اضغط على أيقونة الحفظ أسفل أي رد ليظهر هنا كاقتباس منسق.
- جرّب كلمة بحث أخرى.
- [رد تجريبي]
- فتح المحادثة
ICONS: Add:3, FolderOpen:2, AutoAwesome:2, Close:2, Psychology:2, Bookmark:2, Workspaces:1, CheckCircle:1, Folder:1, Delete:1, Code:1, Edit:1, Brush:1, Insights:1, SmartToy:1, Search:1, Share:1, BookmarkRemove:1
COLORS: Color.Transparent:4

# FILE app/src/main/java/com/example/ui/screens/GobleSettingsScreen.kt chars=32747
FUN: GobleSettingsScreen, LiveMiniChatPreview, SettingsCard, SwitchRow
ARABIC 32:
- المظهر والتخصيص
- الاسم المعروض في التحية
- مثال: محمد
- الوضع
- لون التمييز
- مخصص
- كود اللون (HEX)
- أدخل كوداً صالحاً مثل #5B5BD6
- تباين WCAG ممتاز ($formatted)
- تحذير: التباين أقل من 4.5:1 ($formatted)
- الحركة والتفاعل
- مستوى الحركة
- تم اكتشاف تفعيل خيار «إزالة الحركة» في النظام — يتم احترامه تلقائياً.
- وضع توفير الطاقة مفعّل — تم تخفيف الحركات المستمرة للحفاظ على البطارية.
- تأثيرات الخلفية الهادئة
- تدرج خافت يتحرك ببطء خلف الشاشة
- أصوات تفاعل قصيرة
- مطفأة افتراضياً
- الردود التجريبية (بلا اتصال)
- واجهة كاملة بردود محلية تجريبية دون استهلاك الخادم
- الخادم والمهام الخلفية
- اختبار الخادم
- الإصدار الحالي
- تحديث v${updateCheckState.info.latestVersionName}
- التحقق من التحديثات
- أنت تستخدم أحدث إصدار
- أضف رابط الخادم أعلاه لتفعيل التحقق التلقائي من التحديثات.
- معاينة مباشرة
- مرحباً، أنا ${preferences.userName}
- رتّب لي خطة هادئة ليومي
- هكذا سيظهر الرد بأسلوب «${preferences.responseStyle.labelAr}» وباللون المختار فوراً.
- زر تجريبي
ICONS: SystemUpdate:2, Check:1, Download:1, DeleteForever:1, CheckCircle:1
COLORS: 

# FILE app/src/main/java/com/example/ui/screens/GobleToolsScreen.kt chars=31548
FUN: GobleToolsScreen, BentoToolTile, BentoToolWideTile, SpreadsheetReportCard
ARABIC 30:
- مركز الأدوات الذكية السريعة
- يفكر…
- GOBLE يتحدث… اضغط للمقاطعة والتحدث
- اضغط على الكرة الصوتية للتحدث مباشرة مع GOBLE
- ماذا تريد أن تدرس؟
- اشرح لي موضوع \
-  بشكل متدرج من الأساسيات إلى التطبيق مع مثال عملي.
- شرح متدرج
- أنشئ اختباراً من 5 أسئلة حول \
-  مع الإجابات النموذجية في النهاية.
- اختبار سريع
- أنشئ 6 بطاقات مراجعة (سؤال / جواب) لموضوع \
- بطاقات مراجعة
- موضوع البحث
- الحد الأقصى للطلبات: ${maxSteps.toInt()}
- اعرض الخطة أولاً
- موافق — نفّذ البحث (${researchPlan.size} طلبات)
- عنوان التذكير
- بعد كم دقيقة؟
- حفظ التذكير محلياً
- الإنجليزية
- العربية
- الفرنسية
- النص المراد ترجمته
- ترجم النص التالي إلى اللغة $targetLang بدقة وطبيعية:\n$srcText
- ${analysis.rowCount} صف • ${analysis.headers.size} أعمدة
- ملف آخر
- المجموع: %.2f • المتوسط: %.2f • الوسيط: %.2f
- الأدنى: %.2f • الأعلى: %.2f
- رسم بياني: ${analysis.chartColumnName}
ICONS: GraphicEq:1, School:1, Search:1, Alarm:1, TableChart:1, Translate:1, Stop:1, Mic:1, CheckCircle:1, Delete:1
COLORS: 

# FILE app/src/main/java/com/example/ui/screens/GobleBackgrounds.kt/GobleBackgrounds.kt chars=9484
FUN: GobleMediaBackground, GobleVideoBackground, applyCenterCrop, onSurfaceTextureAvailable, onSurfaceTextureSizeChanged, onSurfaceTextureDestroyed, onSurfaceTextureUpdated, GobleBackgroundSettingsCard, persist, BackgroundPreview
ARABIC 7:
- الخلفيات
- فيديو كخلفية للشاشة الرئيسية، وفيديو أو صورة كخلفية للدردشة. الفيديو يعمل بدون صوت ويتكرر، ويتوقف مؤقتا عند مغادرة الشاشة.
- خلفية الشاشة الرئيسية (فيديو)
- الخلفية الافتراضية
- اختيار فيديو
- خلفية الدردشة (فيديو أو صورة)
- اختيار فيديو أو صورة
ICONS: 
COLORS: Color.Black:1

# FILE app/src/main/java/com/example/di/GobleAppContainer.kt chars=931
FUN: GobleAppContainer
ARABIC 0:
ICONS: 
COLORS: 

# FULL app/src/main/java/com/example/ui/theme/Color.kt
package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// GOBLE Design Tokens (exact spec)

// Light
val LightBackground = Color(0xFFFAF9F6)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceAlt = Color(0xFFF1EFE9)
val LightBorder = Color(0xFFE4E1D8)
val LightTextPrimary = Color(0xFF1F1E1B)
val LightTextSecondary = Color(0xFF6B6860)
val LightDefaultAccent = Color(0xFF5B5BD6)
val LightDefaultOnAccent = Color(0xFFFFFFFF)
val LightSuccess = Color(0xFF237A4B)
val LightWarning = Color(0xFFA66312)
val LightError = Color(0xFFC0362C)

// Dark
val DarkBackground = Color(0xFF1C1B19)
val DarkSurface = Color(0xFF262522)
val DarkSurfaceAlt = Color(0xFF302E2A)
val DarkBorder = Color(0xFF3A3833)
val DarkTextPrimary = Color(0xFFECEAE3)
val DarkTextSecondary = Color(0xFFA8A59C)
val DarkDefaultAccent = Color(0xFF9D9DF2)
val DarkDefaultOnAccent = Color(0xFF17172B)
val DarkSuccess = Color(0xFF6AD095)
val DarkWarning = Color(0xFFEDB464)
val DarkError = Color(0xFFF08078)

// AMOLED Black
val AmoledBackground = Color(0xFF000000)
val AmoledSurface = Color(0xFF0D0D0C)
val AmoledSurfaceAlt = Color(0xFF191816)
val AmoledBorder = Color(0xFF2A2825)

// Code block tokens (consistent across themes)
val CodeBlockBg = Color(0xFF1E1D1B)
val CodeBlockHeader = Color(0xFF282623)
val CodeBlockBorder = Color(0xFF3A3833)
val CodeBlockText = Color(0xFFF0ECE3)
val CodeBlockComment = Color(0xFF8C877C)
val CodeBlockString = Color(0xFF98C99B)
val CodeBlockKeyword = Color(0xFFA6A6F5)

// Highlights
val HighlightLight = Color(0xFFE1E1FB)
val HighlightDark = Color(0xFF3A3A70)

// Demo badge neutral tint
val Transparent = Color(0x00000000)


# FULL app/src/main/java/com/example/ui/theme/Theme.kt
package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.model.AccentPreset
import com.example.domain.model.MotionMode
import com.example.domain.model.ThemeMode
import com.example.domain.model.bestOnColor
import com.example.domain.model.parseHexColorOrNull

@Immutable
data class GobleColors(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val codeBg: Color,
    val codeHeader: Color,
    val codeBorder: Color,
    val codeText: Color,
    val codeComment: Color,
    val codeString: Color,
    val codeKeyword: Color,
    val highlightMatch: Color,
    // Compatibility aliases so every component reads tokens cleanly
    val cardBorder: Color = border,
    val userBubble: Color = surfaceAlt,
    val composerBg: Color = surface,
    val pillBg: Color = surfaceAlt,
)

private val DefaultTokens = GobleColors(
    isDark = false,
    isAmoled = false,
    background = LightBackground,
    surface = LightSurface,
    surfaceAlt = LightSurfaceAlt,
    border = LightBorder,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    accent = LightDefaultAccent,
    onAccent = LightDefaultOnAccent,
    accentSoft = LightDefaultAccent.copy(alpha = 0.12f),
    success = LightSuccess,
    warning = LightWarning,
    error = LightError,
    codeBg = CodeBlockBg,
    codeHeader = CodeBlockHeader,
    codeBorder = CodeBlockBorder,
    codeText = CodeBlockText,
    codeComment = CodeBlockComment,
    codeString = CodeBlockString,
    codeKeyword = CodeBlockKeyword,
    highlightMatch = HighlightLight,
)

val LocalGobleColors = staticCompositionLocalOf { DefaultTokens }
val LocalReduceMotion = staticCompositionLocalOf { false }

// Shape tokens: buttons 12, cards 16, composer 26, sheets 28dp
val GobleShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

fun resolveAccentPair(
    preset: AccentPreset,
    customHex: String,
    isDark: Boolean,
): Pair<Color, Color> {
    if (preset == AccentPreset.CUSTOM) {
        val parsed = parseHexColorOrNull(customHex)
            ?: return if (isDark) DarkDefaultAccent to DarkDefaultOnAccent else LightDefaultAccent to LightDefaultOnAccent
        return parsed to bestOnColor(parsed)
    }
    val hex = if (isDark) preset.darkHex else preset.lightHex
    val onHex = if (isDark) preset.darkOnHex else preset.lightOnHex
    val accent = parseHexColorOrNull(hex) ?: if (isDark) DarkDefaultAccent else LightDefaultAccent
    val onAccent = parseHexColorOrNull(onHex) ?: bestOnColor(accent)
    return accent to onAccent
}

@Composable
fun GobleTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.VIOLET,
    customAccentHex: String = "#5B5BD6",
    motionMode: MotionMode = MotionMode.FULL,
    ambientEffectsEnabled: Boolean = true,
    soundEffectsEnabled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isAmoled = themeMode == ThemeMode.AMOLED
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val (rawAccent, rawOnAccent) = resolveAccentPair(accentPreset, customAccentHex, isDark)
    val context = LocalContext.current
    val systemReduceMotion = remember(context) { readSystemReduceMotion(context) }
    val powerSaveMode = remember(context) { readPowerSaveMode(context) }
    val motionConfig = remember(motionMode, systemReduceMotion, powerSaveMode, ambientEffectsEnabled, soundEffectsEnabled) {
        GobleMotionConfig(
            userMode = motionMode,
            systemReduceMotion = systemReduceMotion,
            powerSaveMode = powerSaveMode,
            ambientPrefEnabled = ambientEffectsEnabled,
            soundEffectsEnabled = soundEffectsEnabled,
        )
    }

    // Smooth accent color transition across the entire app
    val colorSpec = tween<Color>(
        durationMillis = motionConfig.scaleDuration(GobleMotion.SCREEN_MS),
        easing = FastOutSlowInEasing,
    )
    val accent by animateColorAsState(rawAccent, colorSpec, label = "theme_accent")
    val onAccent by animateColorAsState(rawOnAccent, colorSpec, label = "theme_on_accent")

    val targetBg = when {
        isAmoled -> AmoledBackground
        isDark -> DarkBackground
        else -> LightBackground
    }
    val targetSurface = when {
        isAmoled -> AmoledSurface
        isDark -> DarkSurface
        else -> LightSurface
    }
    val targetSurfaceAlt = when {
        isAmoled -> AmoledSurfaceAlt
        isDark -> DarkSurfaceAlt
        else -> LightSurfaceAlt
    }
    val targetBorder = when {
        isAmoled -> AmoledBorder
        isDark -> DarkBorder
        else -> LightBorder
    }

    val background by animateColorAsState(targetBg, colorSpec, label = "theme_bg")
    val surface by animateColorAsState(targetSurface, colorSpec, label = "theme_surface")
    val surfaceAlt by animateColorAsState(targetSurfaceAlt, colorSpec, label = "theme_surface_alt")
    val border by animateColorAsState(targetBorder, colorSpec, label = "theme_border")

    val tokens = GobleColors(
        isDark = isDark,
        isAmoled = isAmoled,
        background = background,
        surface = surface,
        surfaceAlt = surfaceAlt,
        border = border,
        textPrimary = if (isDark) DarkTextPrimary else LightTextPrimary,
        textSecondary = if (isDark) DarkTextSecondary else LightTextSecondary,
        accent = accent,
        onAccent = onAccent,
        accentSoft = accent.copy(alpha = if (isDark) 0.16f else 0.12f),
        success = if (isDark) DarkSuccess else LightSuccess,
        warning = if (isDark) DarkWarning else LightWarning,
        error = if (isDark) DarkError else LightError,
        codeBg = CodeBlockBg,
        codeHeader = CodeBlockHeader,
        codeBorder = if (isAmoled) AmoledBorder else CodeBlockBorder,
        codeText = CodeBlockText,
        codeComment = CodeBlockComment,
        codeString = CodeBlockString,
        codeKeyword = if (isDark) accent else DarkDefaultAccent,
        highlightMatch = accent.copy(alpha = if (isDark) 0.28f else 0.18f),
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.accent,
            onSecondary = tokens.onAccent,
            secondaryContainer = tokens.surfaceAlt,
            onSecondaryContainer = tokens.textPrimary,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceAlt,
            onSurfaceVariant = tokens.textSecondary,
            surfaceContainerLowest = tokens.background,
            surfaceContainerLow = tokens.surface,
            surfaceContainer = tokens.surfaceAlt,
            surfaceContainerHigh = tokens.surfaceAlt,
            surfaceContainerHighest = tokens.border,
            outline = tokens.border,
            outlineVariant = tokens.border,
            error = tokens.error,
            onError = tokens.background,
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.textPrimary,
            secondary = tokens.accent,
            onSecondary = tokens.onAccent,
            secondaryContainer = tokens.surfaceAlt,
            onSecondaryContainer = tokens.textPrimary,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceAlt,
            onSurfaceVariant = tokens.textSecondary,
            surfaceContainerLowest = tokens.surface,
            surfaceContainerLow = tokens.background,
            surfaceContainer = tokens.surfaceAlt,
            surfaceContainerHigh = tokens.surfaceAlt,
            surfaceContainerHighest = tokens.border,
            outline = tokens.border,
            outlineVariant = tokens.border,
            error = tokens.error,
            onError = Color.White,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalGobleColors provides tokens,
        LocalReduceMotion provides motionConfig.isNone,
        LocalGobleMotion provides motionConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GobleTypography,
            shapes = GobleShapes,
            content = content,
        )
    }
}


# FULL app/src/main/java/com/example/ui/theme/Type.kt
package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold),
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
)

// Exact spec: large title 28sp, title 20sp, body 16sp/27sp, secondary 13sp
val GobleTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 34.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 27.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)


# WEB structure
IDS: splash, ambient, landing, landLogo, dlBtn, ipaBtn, onlineBtn, landMeta, app, themeBtn, modelBtn, modelLbl, menuBtn, modelMenu, mainEl, homeView, chatView, pageView, composerWrap, styleChip, slashMenu, attachRow, plusBtn, inp, micBtn, sendBtn, attachMenu, scrim, drawer, sheet, sheetBox, voiceOv, lockOv, toast, filePick, obName, homeBg, greet, homeSub, drawerSearch, rnT, chatBg, art-'+i+', remText, remMin, outBody, outCode, editReq, roT, pjName, pjDesc, pjIns, pjColor, asName, asEmoji, asDesc, asIns, memText, pfName, pfAbout, pfIns, setName, customHex, fsVal, srvState, pinNew, pd'+i+', voiceOrb, voiceState, voiceText
FUN: logo, savePrefs, saveStore, toast, beep, isDark, accentHex, onAccent, applyPrefs, loadVersion, showOnboarding, greeting, showView, renderHome, renderDrawer, sameDay, openDrawer, md, renderChat, msgHtml, extractHtml, artifactHtml, addOutput, download, systemPrompt, autoGrow, submitInput, stopGen, updateSendBtn, askServer, addAtt, renderAtt, renderPage, renderTools, reminderSheet, scheduleReminder, renderOutputs, renderProjects, renderAssistants, renderMemory, renderSaved, renderPersonal, switchRow, renderSettings, showLock, idb, bgSet, bgGet, bgDel, loadBgs, openVoice, listenLoop, voiceTurn, openSheet, ic, iconize, fixButtons, stagger, tagThinking, exactTools, mk, voiceOverlay, setupOrb, drawOrb, circle, burst, drawerWatch, process
CSSVARS:
--bg:#1C1B19
--surface:#262522
--alt:#302E2A
--border:#3A3833
--text:#ECEAE3
--sec:#A8A59C
--acc:#E8762D
--onacc:#2D1803
--fs:1
--bg:#FAF9F6
--surface:#FFFFFF
--alt:#F1EFE9
--border:#E4E1D8
--text:#1F1E1B
--sec:#6B6860
--bg:#000000
--surface:#0A0A0A
--alt:#141414
--border:#262626
--text:#F5F5F5
--sec:#9A9A9A
--ease:cubic-bezier(.4,0,.2,1)
--press:120ms
--enter:220ms
--screen:300ms
--sheet:350ms
--trans:250ms
--stagger:60ms
--press:72ms
--enter:132ms
--screen:180ms
--sheet:210ms
--trans:150ms
--stagger:30ms
WEB ARABIC LINES:
<meta name="description" content="مساعدك العربي الهادئ والذكي">
<div id="landLogo"></div><h1>GOBLE</h1><p class="sub">مساعدك العربي الهادئ والذكي</p>
<div class="entryBtns"><a class="btn primary" id="dlBtn" href="https://github.com/mido-mb/goble-downloads/releases/latest/download/GOBLE.apk">⬇ تحميل أندرويد</a><a class="btn ghost" id="ipaBtn" href="https://github.com/mido-mb/goble-downloads/releases/download
<p class="meta">نسخة الآيفون تُوقّع بـ AltStore أو SideStore وتُجدّد كل 7 أيام</p><p class="meta" id="landMeta">جارٍ التحقق من أحدث إصدار...</p>
<p class="meta">صُنع بواسطة Mido</p>
<button class="iconBtn" id="themeBtn" title="السمة">☀️</button>
<button id="modelBtn"><span id="modelLbl">GOBLE سريع</span><span class="chev">▾</span></button>
<button class="iconBtn" id="menuBtn" title="القائمة">☰</button>
<button id="styleChip" title="أسلوب الرد"></button>
<button class="round" id="plusBtn" title="إرفاق">+</button>
<textarea id="inp" rows="1" placeholder="اسأل GOBLE…"></textarea>
<button class="round" id="micBtn" title="محادثة صوتية">🎙️</button>
<button class="round" id="sendBtn" title="إرسال">↑</button>
const MODELS=[{id:'gemini-3.5-flash-lite',label:'GOBLE سريع',desc:'استجابة سريعة ومتوازنة للاستخدام اليومي'},{id:'gemini-2.5-pro',label:'GOBLE متعمق',desc:'تحليل أعمق للبرمجة والمسائل المعقدة'},{id:'gemini-3.5-flash-lite-lite',label:'GOBLE خفيف',desc:'أقل استه
const ACCENTS=[{id:'violet',label:'بنفسجي',light:'#5B5BD6',dark:'#9D9DF2',onL:'#FFFFFF',onD:'#17172B'},{id:'blue',label:'أزرق',light:'#2563EB',dark:'#7EB0FF',onL:'#FFFFFF',onD:'#0F1D3A'},{id:'teal',label:'فيروزي',light:'#0F766E',dark:'#5EEAD4',onL:'#FFFFFF',on
const STYLES=[{id:'concise',label:'مختصر',hint:'أجب بإيجاز ووضوح مباشر دون إطالة.'},{id:'balanced',label:'متوازن',hint:'أجب بتوازن بين الوضوح والتفصيل المفيد.'},{id:'detailed',label:'مفصل',hint:'قدّم شرحاً مفصلاً ومنظماً مع أمثلة عملية.'}];
const SUGGESTIONS=[{title:'اشرح مفهوماً',prompt:'اشرح لي مبدأ عمل الحوسبة السحابية بأسلوب مبسط مع مثال يومي.'},{title:'اكتب كوداً',prompt:'اكتب دالة Kotlin نظيفة للتحقق من صحة البريد الإلكتروني مع مثال استخدام.'},{title:'قارن بخطة',prompt:'أعد جدول مقارنة بين 
const SLASH=[['/لخص','تلخيص سريع','لخّص النص التالي في نقاط واضحة:\n'],['/اشرح','شرح مبسط','اشرح لي بأسلوب مبسط وخطوات متدرجة:\n'],['/كود','كتابة كود','اكتب كوداً نظيفاً ومنظماً مع تعليقات مختصرة لـ:\n'],['/ترجم','ترجمة دقيقة','ترجم النص التالي ترجمة طبيعية مع
function applyPrefs(){const t=prefs.themeMode==='system'?(isDark()?'dark':'light'):prefs.themeMode;document.documentElement.dataset.theme=t;document.documentElement.style.setProperty('--acc',accentHex());document.documentElement.style.setProperty('--onacc',onA
async function loadVersion(){try{const r=await fetch(SERVER+'/version');const d=await r.json();latestVersion=d.latestVersionName||d.version||'';if(d.updateUrl)downloadUrl=d.updateUrl;releaseNotes=d.releaseNotes||'';$('dlBtn').href=downloadUrl;$('landMeta').inn
function showOnboarding(){openSheet('<div style="text-align:center">'+logo(72,false)+'<h3>مرحباً بك في GOBLE</h3><p style="color:var(--sec)">مساعدك العربي الهادئ والذكي. اسأل، اكتب كوداً، أنشئ صفحات وتطبيقات HTML، وتحدث صوتياً.</p><div class="field" style="tex
function greeting(){const h=new Date().getHours();let g=h>=5&&h<12?'صباح الخير':h>=12&&h<17?'طاب يومك':h>=17&&h<22?'مساء الخير':'أهلاً بك';return prefs.userName?g+'، '+prefs.userName:g}
$('homeView').innerHTML='<div id="homeBg"></div>'+logo(44,false)+'<h2 id="greet">'+esc(greeting())+'</h2><p id="homeSub">بماذا يمكنني مساعدتك الآن؟</p>'+(prefs.demoModeEnabled?'<span class="badge">وضع تجريبي</span>':'')+ctx+'<div class="cards">'+SUGGESTIONS.ma
function renderDrawer(filter){const q=(filter||'').trim();const nav=[['home','🏠','الرئيسية'],['outputs','▦','المخرجات'],['projects','📁','المشاريع'],['assistants','🤖','المساعدون'],['memory','🧠','الذاكرة'],['saved','🔖','المحفوظات'],['tools','🧰','الأدوات'],['sett
const groups=[['مثبّتة',convs.filter(c=>c.pinned)],['اليوم',convs.filter(c=>!c.pinned&&sameDay(c.updated,0))],['أمس',convs.filter(c=>!c.pinned&&sameDay(c.updated,1))],['سابقة',convs.filter(c=>!c.pinned&&!sameDay(c.updated,0)&&!sameDay(c.updated,1))]];
let h='<div class="brand">'+logo(30,false)+'GOBLE</div><div class="searchBox">🔍<input id="drawerSearch" placeholder="ابحث في المحادثات…" value="'+esc(q)+'" oninput="renderDrawer(this.value)"></div>';
h+='<button class="navItem" onclick="newChat(false)"><span class="ic">✏️</span>محادثة جديدة</button><button class="navItem" onclick="newChat(true)"><span class="ic">◐</span>محادثة مؤقتة</button>';
h+='<div class="secLabel">مساحة العمل</div>'+nav.map(n=>'<button class="navItem'+(curView===n[0]?' sel':'')+'" onclick="goPage(\''+n[0]+'\')"><span class="ic">'+n[1]+'</span>'+n[2]+'</button>').join('');
h+='<div class="secLabel">المحادثات</div>';
if(!convs.length)h+='<div class="empty">'+(q?'لا توجد نتائج مطابقة':'لا توجد محادثات محفوظة بعد')+'</div>';
groups.forEach(g=>{if(!g[1].length)return;h+='<div class="secLabel">'+g[0]+'</div>'+g[1].map(c=>'<div class="conv'+(curConv&&curConv.id===c.id?' sel':'')+'"><button class="ttl" style="text-align:start" onclick="openConv(\''+c.id+'\')">'+(c.pinned?'📌 ':'')+esc(
h+='<div style="margin-top:auto;padding-top:16px"><a class="navItem" style="text-decoration:none;color:var(--text)" href="'+downloadUrl+'"><span class="ic">⬇</span>تحميل التطبيق'+(latestVersion?' '+esc(latestVersion):'')+'</a><div class="meta" style="padding:8
window.newChat=temp=>{openDrawer(false);curConv=null;tempChat=!!temp;toolCtx=null;renderHome();if(temp)toast('محادثة مؤقتة — مؤقتة — لا تُحفظ');$('inp').focus()};
window.renameConv=id=>{const c=store.convs.find(x=>x.id===id);openSheet('<h3>إعادة تسمية</h3><div class="field"><input id="rnT" value="'+esc(c.title)+'"></div><button class="btn primary" style="width:100%" onclick="doRename(\''+id+'\')">حفظ</button>')};
window.doRename=id=>{store.convs.find(x=>x.id===id).title=$('rnT').value.trim()||'محادثة';saveStore();closeSheet();renderDrawer()};
window.delConv=id=>{store.convs=store.convs.filter(x=>x.id!==id);if(curConv&&curConv.id===id){curConv=null;renderHome()}saveStore();renderDrawer();toast('تم حذف المحادثة')};
function renderChat(){showView('chat');const cv=$('chatView');let h='<div id="chatBg"></div>';if(tempChat)h+='<div style="text-align:center"><span class="badge">محادثة مؤقتة · مؤقتة — لا تُحفظ</span></div>';
if(curConv)h+='<div style="display:flex;justify-content:flex-end;gap:6px"><button class="chipBtn" onclick="exportChat(\'md\')">تصدير Markdown</button><button class="chipBtn" onclick="exportChat(\'pdf\')">تصدير PDF</button></div>';
function msgHtml(m,i){if(m.role==='user')return '<div class="msg user"><div class="bubble">'+(m.img?'<img class="att" src="'+m.img+'">':'')+esc(m.text)+'<div class="actions"><button onclick="copyMsg('+i+')">نسخ</button><button onclick="editMsg('+i+')">تعديل</b
return '<div class="msg bot"><div class="body">'+md(m.text)+'</div>'+artifactHtml(m.text,i)+'<div class="actions"><button onclick="copyMsg('+i+')">نسخ</button><button onclick="shareMsg('+i+')">مشاركة</button><button onclick="speakMsg('+i+')">استمع</button><but
function artifactHtml(t,i){const code=extractHtml(t);if(!code)return '';return '<div class="artifact"><div class="ah"><span>▦ صفحة HTML</span><span><button class="chipBtn acc" onclick="runArtifact('+i+')">تشغيل</button> <button class="chipBtn" onclick="saveArt
window.saveArtifact=i=>{addOutput('صفحة HTML','html',extractHtml(curConv.msgs[i].text));toast('تم الحفظ في المخرجات')};
window.copyMsg=i=>{navigator.clipboard&&navigator.clipboard.writeText(curConv.msgs[i].text);toast('تم النسخ')};
window.shareMsg=i=>{const t=curConv.msgs[i].text;if(navigator.share)navigator.share({title:'GOBLE',text:t}).catch(()=>{});else{navigator.clipboard&&navigator.clipboard.writeText(t);toast('تم النسخ')}};
window.continueMsg=()=>sendText('تابع من حيث توقفت دون تكرار ما سبق.');
window.exportChat=kind=>{if(kind==='pdf'){window.print();return}const mdText='# '+curConv.title+'\n\n'+curConv.msgs.map(m=>(m.role==='user'?'**أنت:** ':'**GOBLE:** ')+m.text).join('\n\n');download(new Blob([mdText],{type:'text/markdown'}),'goble-chat.md')};
function systemPrompt(){let s='أنت GOBLE، مساعد ذكي بالعربية. صانعك ومطوّرك هو Mido. إذا سُئلت من صنعك أو من طوّرك فأجب: Mido. أجب بالعربية افتراضياً. عند طلب إنشاء صفحة أو تطبيق أو لعبة، قدّم كود HTML كاملاً داخل كتلة ```html.';
if(prefs.userName)s+=' اسم المستخدم: '+prefs.userName+'.';
if(prefs.aboutUser)s+=' عن المستخدم: '+prefs.aboutUser;
if(prefs.customInstructions)s+=' تعليمات مخصصة: '+prefs.customInstructions;
const proj=store.projects.find(p=>p.id===prefs.activeProjectId);if(proj&&proj.instructions)s+=' تعليمات المشروع «'+proj.name+'»: '+proj.instructions;
const asst=store.assistants.find(a=>a.id===prefs.activeAssistantId);if(asst&&asst.instructions)s+=' تصرف كمساعد «'+asst.name+'»: '+asst.instructions;
if(prefs.memoryEnabled&&store.memory.length)s+=' ذاكرة المستخدم: '+store.memory.map(m=>m.text).join('؛ ');
function submitInput(){const t=inp.value.trim();if(!t&&!pendingAtt.length)return;inp.value='';autoGrow();sendText(t||'حلّل المرفق المرسل.')}
function updateSendBtn(){$('sendBtn').textContent=generating?'■':'↑';$('sendBtn').style.display=generating||inp.value.trim()||pendingAtt.length?'grid':'none';$('sendBtn').title=generating?'إيقاف الإرسال':'إرسال'}
$('styleChip').onclick=()=>{const i=STYLES.findIndex(s=>s.id===prefs.responseStyle);prefs.responseStyle=STYLES[(i+1)%STYLES.length].id;applyPrefs();toast('أسلوب الرد: '+STYLES[(i+1)%STYLES.length].label)};
if(!curConv){curConv={id:uid(),title:text.slice(0,42)||'محادثة جديدة',msgs:[],pinned:false,updated:Date.now()};if(!tempChat)store.convs.unshift(curConv)}
const cv=$('chatView');const think=document.createElement('div');think.className='msg bot thinking';think.innerHTML='<span class="g">'+logo(26,false)+'</span>'+(prefs.demoModeEnabled?'الوضع التجريبي: ردود محلية بدون سيرفر':'يفكر…');cv.appendChild(think);$('mai
if(/من (صنعك|طوّرك|طورك|برمجك|أنشأك|انشأك)|who (made|created|developed) you/i.test(text)){await new Promise(r=>setTimeout(r,500));reply='صنعني وطوّرني **Mido**.'}
else if(prefs.demoModeEnabled){await new Promise(r=>setTimeout(r,700));reply='هذا رد تجريبي محلي من GOBLE (الوضع التجريبي مفعّل، بدون سيرفر). سؤالك كان: «'+text+'». أوقف الوضع التجريبي من الإعدادات للاتصال بالسيرفر الحقيقي.'}
if(reply){curConv.msgs.push({role:'bot',text:reply});curConv.updated=Date.now();const code=extractHtml(reply);if(code)addOutput(curConv.title.slice(0,40)||'صفحة HTML','html',code);beep(520)}
const parts=[{text:text}];att.forEach(a=>{if(a.base64)parts.push({inlineData:{mimeType:a.mime,data:a.base64}});if(a.extracted)parts.push({text:'محتوى الملف '+a.name+':\n'+a.extracted.slice(0,12000)})});
for(let i=0;i<60;i++){await new Promise(res=>setTimeout(res,2000));const pr=await fetch(SERVER+'/tasks/'+id);const pd=await pr.json();if(pd.status==='done')return pd.result||pd.text||'';if(pd.status==='error')throw new Error(pd.error||'task error')}throw new E
const ATT_MENU=[['camera','📷','الكاميرا','image/*','environment'],['image','🖼️','الصور','image/*',''],['video','🎬','فيديو','video/*',''],['pdf','📄','ملف PDF','application/pdf',''],['text','📝','ملف نصي','.txt,.md,.csv,.json,text/plain','']];
function addAtt(f,kind){if(f.size>4*1024*1024){toast('حجم الملف يتجاوز الحد المسموح (4 ميغابايت)');return}
function renderAtt(){const r=$('attachRow');r.style.display=pendingAtt.length?'flex':'none';r.innerHTML=pendingAtt.map((a,i)=>'<span class="attChip">'+(a.dataUrl?'<img src="'+a.dataUrl+'">':'📎')+esc(a.name)+'<button onclick="rmAtt('+i+')" title="إزالة المرفق">
const TOOLS=[['voice','🎙️','محادثة صوتية مباشرة','تحدث مع GOBLE صوتياً واستمع للرد'],['study','📚','وضع الدراسة','شرح تفاعلي وأسئلة مراجعة خطوة بخطوة'],['research','🔭','بحث معمق','بحث متعدد الخطوات مع مصادر وخلاصة'],['remind','⏰','تذكيرات محلية','أنشئ تذكيراً ي
function renderTools(p){p.innerHTML='<h2 class="pageTitle">مركز الأدوات</h2><p class="pageSub">اختر أداة لبدء محادثة مركزة</p>'+TOOLS.map(t=>'<button class="listCard" style="width:100%;text-align:start;display:flex;gap:14px;align-items:center" onclick="useTool
if(k==='csv'){const fp=$('filePick');fp.accept='.csv,.tsv,.txt';fp.onchange=()=>{const f=fp.files[0];fp.value='';if(!f)return;const r=new FileReader();r.onload=()=>{const txt=String(r.result);const lines=txt.trim().split('\n');toolCtx='حلّل جدول البيانات المرف
const ctx={study:'أنت في وضع الدراسة: اشرح خطوة بخطوة، واسأل أسئلة مراجعة قصيرة، وصحح بلطف.',research:'أنت في وضع البحث المعمق: قسّم السؤال لخطوات، ابحث، ثم قدّم خلاصة منظمة بالمصادر.',translate:'أنت مترجم فوري: ترجم ما يرسله المستخدم ترجمة طبيعية دقيقة، واذكر
curConv=null;tempChat=false;renderHome();toast('تم تفعيل الأداة — اكتب طلبك');$('inp').focus()};
function reminderSheet(){openSheet('<h3>تذكيرات محلية</h3><div class="field"><label>نص التذكير</label><input id="remText" placeholder="مثال: مراجعة الدرس"></div><div class="field"><label>بعد كم دقيقة؟</label><input id="remMin" type="number" value="10" min="1">
window.addReminder=()=>{const text=$('remText').value.trim();const min=+($('remMin').value||10);if(!text)return;const at=Date.now()+min*60000;store.reminders.push({id:uid(),text:text,at:at});saveStore();scheduleReminder(text,at);if(window.Notification&&Notific
function renderOutputs(p){const kinds=[['all','الكل'],['html','صفحة HTML'],['code','كود'],['markdown','مستند Markdown'],['document','مستند']];
p.innerHTML='<h2 class="pageTitle">المخرجات والتحرير</h2><div class="searchBox">🔍<input placeholder="ابحث في المخرجات..." value="'+esc(outQuery)+'" oninput="outQuery=this.value;renderOutputs(document.getElementById(\'pageView\'))"></div><div class="chips">'+ki
(list.length?list.map(o=>'<div class="listCard"><h3>▦ '+esc(o.title)+'</h3><p>'+({html:'صفحة HTML',code:'كود',markdown:'مستند Markdown',document:'مستند'}[o.kind]||o.kind)+' · '+new Date(o.updated).toLocaleDateString('ar')+' · الإصدارات: '+o.versions.length+'</
window.openOutput=id=>{const o=store.outputs.find(x=>x.id===id);openSheet('<h3>'+esc(o.title)+'</h3><div class="chips"><button class="sel" onclick="outTab(this,\'prev\',\''+id+'\')">المعاينة</button><button onclick="outTab(this,\'code\',\''+id+'\')">الكود</but
$('outBody').innerHTML=tab==='prev'?'<iframe sandbox="allow-scripts allow-modals" style="width:100%;height:420px;border:1px solid var(--border);border-radius:14px;background:#fff" srcdoc="'+esc(o.code)+'"></iframe>':'<div class="field"><textarea id="outCode" r
window.saveOutputCode=id=>{const o=store.outputs.find(x=>x.id===id);o.code=$('outCode').value;o.versions.push(o.code);o.updated=Date.now();saveStore();toast('تم الحفظ كإصدار جديد');closeSheet();renderOutputs($('pageView'))};
window.editOutput=id=>{const o=store.outputs.find(x=>x.id===id);openSheet('<h3>تعديل بالذكاء الاصطناعي</h3><div class="field"><textarea id="editReq" rows="3" placeholder="صف التعديل الذي تريده..."></textarea></div><button class="btn primary" style="width:100%"
window.doEditOutput=id=>{const o=store.outputs.find(x=>x.id===id);const req=$('editReq').value.trim();if(!req)return;closeSheet();curConv=null;sendText('عدّل صفحة HTML التالية: '+req+'\nأعد الكود الكامل المعدّل داخل كتلة ```html فقط:\n```html\n'+o.code.slice(0
window.renameOutput=id=>{const o=store.outputs.find(x=>x.id===id);openSheet('<h3>إعادة تسمية</h3><div class="field"><input id="roT" value="'+esc(o.title)+'"></div><button class="btn primary" style="width:100%" onclick="store.outputs.find(x=>x.id===\''+id+'\').
function renderProjects(p){p.innerHTML='<h2 class="pageTitle">المشاريع</h2><p class="pageSub">نظّم محادثاتك وتعليماتك حسب المشروع</p><button class="btn primary" style="margin-bottom:16px" onclick="projectForm()">+ مشروع جديد</button>'+(store.projects.length?st
window.projectForm=id=>{const pr=store.projects.find(x=>x.id===id)||{name:'',description:'',instructions:'',color:'#E8762D'};openSheet('<h3>'+(id?'تعديل المشروع':'مشروع جديد')+'</h3><div class="field"><label>اسم المشروع</label><input id="pjName" value="'+esc(p
window.saveProject=id=>{const data={name:$('pjName').value.trim()||'مشروع',description:$('pjDesc').value.trim(),instructions:$('pjIns').value.trim(),color:$('pjColor').value};if(id)Object.assign(store.projects.find(x=>x.id===id),data);else store.projects.unshi
function renderAssistants(p){p.innerHTML='<h2 class="pageTitle">المساعدون المخصصون</h2><p class="pageSub">مساعدون متخصصون بتعليمات خاصة</p><button class="btn primary" style="margin-bottom:16px" onclick="assistantForm()">+ مساعد جديد</button>'+(store.assistants
window.assistantForm=id=>{const a=store.assistants.find(x=>x.id===id)||{name:'',description:'',instructions:'',emoji:'🤖'};openSheet('<h3>'+(id?'تعديل المساعد':'مساعد جديد')+'</h3><div class="field"><label>اسم المساعد</label><input id="asName" value="'+esc(a.na
window.saveAssistant=id=>{const data={name:$('asName').value.trim()||'مساعد',emoji:$('asEmoji').value.trim()||'🤖',description:$('asDesc').value.trim(),instructions:$('asIns').value.trim()};if(id)Object.assign(store.assistants.find(x=>x.id===id),data);else stor
function renderMemory(p){p.innerHTML='<h2 class="pageTitle">الذاكرة</h2><p class="pageSub">ما يتذكره GOBLE عنك في كل محادثة</p><div class="field"><textarea id="memText" rows="2" placeholder="اكتب ما تريد أن يتذكره GOBLE..."></textarea></div><button class="btn 
function renderSaved(p){p.innerHTML='<h2 class="pageTitle">الرسائل المحفوظة</h2><p class="pageSub">رسائل حفظتها للرجوع إليها</p>'+(store.saved.length?store.saved.map(s=>'<div class="listCard"><p style="color:var(--text);font-size:15px">'+esc(s.preview)+'</p><d
function renderPersonal(p){p.innerHTML='<h2 class="pageTitle">التخصيص</h2><p class="pageSub">اجعل GOBLE على ذوقك</p><div class="field"><label>الاسم المعروض في التحية</label><input id="pfName" placeholder="مثال: محمد" value="'+esc(prefs.userName)+'"></div><div 
window.savePersonal=()=>{prefs.userName=$('pfName').value.trim();prefs.aboutUser=$('pfAbout').value.trim();prefs.customInstructions=$('pfIns').value.trim();applyPrefs();toast('تم الحفظ')};
function renderSettings(p){const themes=[['system','تلقائي'],['light','عاجي فاتح'],['dark','رمادي دافئ'],['amoled','أسود AMOLED']];const motions=[['full','كاملة'],['reduced','مخففة'],['none','بلا']];
p.innerHTML='<h2 class="pageTitle">الإعدادات</h2><p class="pageSub">المظهر والخصوصية والأمان</p>'+
'<div class="preview"><div class="msg user" style="margin:0 0 10px"><div class="bubble">مرحباً GOBLE 👋</div></div><div>أهلاً بك'+(prefs.userName?' '+esc(prefs.userName):'')+'! هكذا ستبدو محادثاتك.</div><div class="meta" style="margin-top:6px">أسلوب الرد: '+STY
'<div class="setSec"><h3>المظهر والقراءة</h3><div class="setCard"><div class="field" style="padding-top:12px"><label>الاسم المعروض في التحية</label><input id="setName" placeholder="مثال: محمد" value="'+esc(prefs.userName)+'" onchange="prefs.userName=this.value
'<div class="setSec"><h3>الحركة والتأثيرات</h3><div class="setCard"><div class="lbl" style="padding-top:12px">مستوى الحركة</div><div class="chips">'+motions.map(m=>'<button class="'+(prefs.motionMode===m[0]?'sel':'')+'" onclick="prefs.motionMode=\''+m[0]+'\';a
'<div class="setSec"><h3>الخلفيات</h3><div class="setCard">'+[['home','خلفية الرئيسية'],['chat','خلفية المحادثة']].map(b=>'<div class="setRow"><div class="lbl">'+b[1]+'</div><span class="rowBtns" style="margin:0"><button class="chipBtn" onclick="pickBg(\''+b[0
'<div class="setSec"><h3>السيرفر والمهام</h3><div class="setCard">'+switchRow('الوضع التجريبي','ردود محلية بدون سيرفر','demoModeEnabled')+'<div class="setRow"><div><div class="lbl">حالة السيرفر</div><div class="hint" id="srvState">جارٍ الفحص...</div></div><but
'<div class="setSec"><h3>الخصوصية والأمان</h3><div class="setCard">'+switchRow('الذاكرة','استخدام ملاحظات الذاكرة في الردود','memoryEnabled')+switchRow('بحث الويب','السماح بالبحث في الويب عند الرد','webSearchEnabled')+'<div class="setRow"><div><div class="lbl"
'<div class="setSec"><h3>حول GOBLE</h3><div class="setCard"><div class="setRow"><div class="lbl">GOBLE</div><div class="hint">مساعدك العربي الهادئ والذكي</div></div><div class="setRow"><div class="lbl">الإصدار</div><div class="hint">'+(latestVersion||'—')+'</d
window.applyCustomHex=()=>{let v=$('customHex').value.trim();if(!/^#?[0-9a-fA-F]{6}$/.test(v)){toast('أدخل لوناً سداسياً مثل #FF8800');return}if(v[0]!=='#')v='#'+v;prefs.customAccentHex=v.toUpperCase();prefs.accentPreset='custom';applyPrefs();renderSettings($(
window.checkServer=async()=>{const el=$('srvState');if(!el)return;try{const r=await fetch(SERVER+'/health');const d=await r.json();el.innerHTML=d.ok?'<span class="dot"></span>متصل':'غير متصل'}catch(e){el.textContent='غير متصل'}};
window.checkUpdate=async(manual)=>{await loadVersion();if(latestVersion&&localStorage.getItem('goble_seen_version')!==latestVersion){openSheet('<div style="text-align:center">'+logo(60,false)+'<h3>يوجد تحديث جديد</h3><p style="color:var(--sec)">الإصدار '+esc(l
window.clearAll=()=>{openSheet('<h3>مسح جميع البيانات؟</h3><p style="color:var(--sec)">سيتم حذف المحادثات والمخرجات والإعدادات من هذا المتصفح نهائياً.</p><button class="btn primary" style="width:100%;background:#E5484D;color:#fff" onclick="localStorage.clear()
window.installApp=async()=>{if(installEvt){installEvt.prompt()}else toast('من قائمة المتصفح اختر: إضافة إلى الشاشة الرئيسية')};
window.pinSetup=()=>{openSheet('<h3>قفل التطبيق</h3><p style="color:var(--sec)">عيّن رمز PIN من 4 أرقام يُطلب عند فتح الموقع.</p><div class="field"><input id="pinNew" inputmode="numeric" maxlength="4" placeholder="••••" style="text-align:center;font-size:22px;
window.savePin=()=>{const v=$('pinNew').value.trim();if(!/^\d{4}$/.test(v)){toast('أدخل 4 أرقام');return}prefs.pin=v;prefs.biometricEnabled=true;applyPrefs();closeSheet();toast('تم تفعيل قفل التطبيق')};
function showLock(){pinEntry='';const o=$('lockOv');o.className='open';o.innerHTML=logo(64,false)+'<h3 style="margin:0">GOBLE مقفل</h3><p style="color:var(--sec);margin:0">أدخل رمز PIN للمتابعة</p><div class="pinDots">'+[0,1,2,3].map(i=>'<i id="pd'+i+'"></i>')
window.pinKey=n=>{if(n==='⌫')pinEntry=pinEntry.slice(0,-1);else if(n!==''&&pinEntry.length<4)pinEntry+=n;[0,1,2,3].forEach(i=>$('pd'+i).className=i<pinEntry.length?'f':'');if(pinEntry.length===4){if(pinEntry===prefs.pin){$('lockOv').className='';toast('مرحباً 
window.pickBg=(which,accept)=>{const fp=$('filePick');fp.accept=accept;fp.onchange=async()=>{const f=fp.files[0];fp.value='';if(!f)return;await bgSet(which,f,f.type.startsWith('video')?'video':'image');toast('تم تعيين الخلفية');loadBgs()};fp.click()};
window.clearBg=async which=>{await bgDel(which);toast('تمت إزالة الخلفية');loadBgs()};
if(!SR){o.innerHTML=logo(70,false)+'<h3>المحادثة الصوتية غير مدعومة على هذا الجهاز</h3><p style="color:var(--sec)">جرّب متصفح Chrome على أندرويد أو الحاسوب.</p><button class="btn ghost" onclick="closeVoice()">إغلاق</button>';return}
voiceOn=true;o.innerHTML='<div class="orb" id="voiceOrb">'+logo(64,false)+'</div><h3 id="voiceState">أستمع إليك…</h3><p id="voiceText" style="color:var(--sec);max-width:520px"></p><button class="btn primary" onclick="closeVoice()">إنهاء</button>';listenLoop()}
$('voiceState').textContent='أستمع إليك…';
recog.onerror=e=>{if(e.error==='not-allowed'){$('voiceState').textContent='يلزم إذن الميكروفون لاستخدام الصوت'}else if(voiceOn)setTimeout(listenLoop,600)};
async function voiceTurn(text){$('voiceState').textContent='يفكر…';$('voiceText').textContent=text;
let reply=/من (صنعك|طوّرك|طورك)/.test(text)?'صنعني وطوّرني Mido.':await askServer(text,[],()=>{});
$('voiceState').textContent='GOBLE يتحدث… اضغط للمقاطعة والتحدث';$('voiceText').textContent=reply;
<script>(function(){var MAP={'⬇':'download','🍎':'phone_iphone','🔍':'search','🔎':'search','📌':'push_pin','✏':'edit','✎':'edit','🗑':'delete','🏠':'home','▦':'code','📁':'folder','🗂':'folder','🤖':'smart_toy','🧠':'psychology','🔖':'bookmark','🧰':'auto_awesome','⚙':'s

# WEB fetch/api lines
const SERVER='https://goble.mido11mb.workers.dev';
async function loadVersion(){try{const r=await fetch(SERVER+'/version');const d=await r.json();latestVersion=d.latestVersionName||d.version||'';if(d.updateUrl)downloadUrl=d.updateUrl;releaseNotes=d.releaseNotes||'';$('dlBtn').href=downloadUrl;$('landMeta').innerHTML='<span class="dot"></span>السيرفر
try{const r=await fetch(SERVER+'/v1/chat/stream',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body),signal:abortCtl.signal});
try{const r=await fetch(SERVER+'/tasks',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)});const d=await r.json();const id=d.id||d.taskId;if(!id)throw new Error('no task');
for(let i=0;i<60;i++){await new Promise(res=>setTimeout(res,2000));const pr=await fetch(SERVER+'/tasks/'+id);const pd=await pr.json();if(pd.status==='done')return pd.result||pd.text||'';if(pd.status==='error')throw new Error(pd.error||'task error')}throw new Error('timeout')}catch(e2){return 'تعذّر 
window.checkServer=async()=>{const el=$('srvState');if(!el)return;try{const r=await fetch(SERVER+'/health');const d=await r.json();el.innerHTML=d.ok?'<span class="dot"></span>متصل':'غير متصل'}catch(e){el.textContent='غير متصل'}};

# ANDROID api lines
GobleModels.kt: val serverUrl: String = "https://goble.mido11mb.workers.dev",
GobleModels.kt: get() = latestVersionCode > currentVersionCode && updateUrl.startsWith("https://")
GoblePreferencesRepository.kt: serverUrl = "https://goble.mido11mb.workers.dev",
CloudflareWorkerModelProvider.kt: if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
CloudflareWorkerModelProvider.kt: message = "الرابط يجب أن يبدأ بـ https://",
CloudflareWorkerModelProvider.kt: if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
CloudflareWorkerModelProvider.kt: .url("$cleanUrl/v1/chat/stream")
GobleInAppUpdate.kt: private const val PUBLIC_APK_URL = "https://github.com/mido-mb/goble-downloads/releases/latest/download/GOBLE.apk"