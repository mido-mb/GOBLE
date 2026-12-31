package com.example.ui

import com.example.ui.components.GobleInAppUpdateScreen

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.ArtifactEntity
import com.example.data.local.MessageEntity
import com.example.data.local.SessionEntity
import com.example.data.util.ExportHelper
import com.example.domain.action.GobleUiAction
import com.example.domain.model.AVAILABLE_MODEL_OPTIONS
import com.example.domain.model.ArtifactKind
import com.example.domain.model.GenerationState
import com.example.domain.model.UpdateCheckState
import com.example.ui.components.GobleModalDrawer
import com.example.ui.components.GoblePermanentDrawer
import com.example.ui.components.MessageOptionsBottomSheet
import com.example.ui.components.ModelSelectorDropdown
import com.example.ui.components.ThemeRevealOverlay
import com.example.ui.components.UpdateAvailableBottomSheet
import com.example.ui.screens.FullScreenLiveVoiceOverlay
import com.example.ui.screens.GobleArtifactsScreen
import com.example.ui.screens.GobleAssistantsScreen
import com.example.ui.screens.GobleChatScreen
import com.example.ui.screens.GobleHomeScreen
import com.example.ui.screens.GobleMediaBackground
import com.example.ui.screens.GobleMemoryScreen
import com.example.ui.screens.GobleProjectsScreen
import com.example.ui.screens.GobleSavedMessagesScreen
import com.example.ui.screens.GobleSettingsScreen
import com.example.ui.screens.GobleToolsScreen
import com.example.ui.theme.GobleFeedbackEvent
import com.example.ui.theme.GobleMotion
import com.example.ui.theme.LocalGobleColors
import com.example.ui.theme.LocalGobleMotion
import com.example.ui.theme.gobleAmbientBackground
import com.example.ui.theme.goblePressScale
import com.example.ui.theme.rememberGobleFeedback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun GobleApp(
    viewModel: GobleViewModel,
    launchAction: String? = null,
    onConsumeLaunchAction: () -> Unit = {},
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "home"
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val tokens = LocalGobleColors.current
    val motion = LocalGobleMotion.current
    val feedback = rememberGobleFeedback()

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val groupedSessions by viewModel.groupedSessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val isTemporary by viewModel.isTemporaryChat.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val drawerSearch by viewModel.drawerSearch.collectAsStateWithLifecycle()
    val inChatSearch by viewModel.inChatSearch.collectAsStateWithLifecycle()
    val draftText by viewModel.draftText.collectAsStateWithLifecycle()
    val pendingAttachment by viewModel.pendingAttachment.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val serverStatus by viewModel.serverStatus.collectAsStateWithLifecycle()
    val serverStatusMessage by viewModel.serverStatusMessage.collectAsStateWithLifecycle()
    val artifacts by viewModel.artifacts.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val activeProjectId by viewModel.activeProjectId.collectAsStateWithLifecycle()
    val assistants by viewModel.assistants.collectAsStateWithLifecycle()
    val assistantMemories by viewModel.assistantMemories.collectAsStateWithLifecycle()
    val activeAssistantId by viewModel.activeAssistantId.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val savedMessages by viewModel.savedMessages.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val spreadsheetAnalysis by viewModel.spreadsheetAnalysis.collectAsStateWithLifecycle()
    val researchPlan by viewModel.researchPlan.collectAsStateWithLifecycle()
    val researchReport by viewModel.researchReport.collectAsStateWithLifecycle()
    val isRunningResearch by viewModel.isRunningResearch.collectAsStateWithLifecycle()
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
    val pendingUndoSession by viewModel.pendingUndoSession.collectAsStateWithLifecycle()
    val updateCheckState by viewModel.updateCheckState.collectAsStateWithLifecycle()
    val activeUpdateSheet by viewModel.activeUpdateSheet.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbar.collectAsStateWithLifecycle()

    val isListening by viewModel.speechManager.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.speechManager.isSpeaking.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.speechManager.speakingMessageId.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.speechManager.partialTranscript.collectAsStateWithLifecycle()
    val rmsDb by viewModel.speechManager.rmsDb.collectAsStateWithLifecycle()

    var showInChatSearch by remember { mutableStateOf(false) }
    var isContentScrolled by remember { mutableStateOf(false) }
    var showModelSheet by remember { mutableStateOf(false) }
    var liveVoiceActive by remember { mutableStateOf(false) }
    var liveVoiceOverlayOpen by remember { mutableStateOf(false) }
    var continuousVoice by remember { mutableStateOf(true) }
    var liveVoiceCaption by remember { mutableStateOf("") }
    var pendingPermissionMode by remember { mutableStateOf<String?>(null) }
    var speechFallbackMode by remember { mutableStateOf<String?>(null) }
    var liveVoiceErrorCount by remember { mutableStateOf(0) }
    var liveVoiceStarter by remember { mutableStateOf<(() -> Unit)?>(null) }
    var dictationStarter by remember { mutableStateOf<(() -> Unit)?>(null) }
    var optionsMessage by remember { mutableStateOf<MessageEntity?>(null) }
    var sessionToRename by remember { mutableStateOf<SessionEntity?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var sessionToDelete by remember { mutableStateOf<SessionEntity?>(null) }
    var pendingArtifactDownload by remember { mutableStateOf<ArtifactEntity?>(null) }
    var pendingReminderAction by remember { mutableStateOf<Pair<String, Int>?>(null) }

    // Theme circular reveal state
    var themeToggleCenter by remember { mutableStateOf(Offset.Zero) }
    var themeRevealColor by remember { mutableStateOf(Color.Transparent) }
    val themeRevealProgress = remember { Animatable(0f) }

    // Predictive back scale on secondary routes
    var predictiveBackScale by remember { mutableFloatStateOf(1f) }
    PredictiveBackHandler(enabled = drawerState.isOpen || currentRoute != "home") { progressFlow ->
        try {
            progressFlow.collect { event ->
                predictiveBackScale = 1f - (event.progress * 0.04f)
            }
            predictiveBackScale = 1f
            if (drawerState.isOpen) {
                drawerState.close()
            } else if (currentRoute != "home") {
                val popped = navController.popBackStack("home", inclusive = false)
                if (!popped) {
                    navController.navigate("home") {
                        popUpTo(navController.graph.startDestinationId) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        } catch (_: CancellationException) {
            predictiveBackScale = 1f
        }
    }

    // Launchers
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            viewModel.sendCameraBitmapImmediately(
                bitmap = bmp,
                onSessionReady = {
                    navController.navigate("chat") { launchSingleTop = true }
                },
            )
        }
    }
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.attachPhoto(uri)
    }
    val videoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.attachVideo(uri)
    }
    val docLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.attachDocument(uri)
    }
    val sheetLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.analyzeSpreadsheetUri(uri)
    }
    val saveJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.buildAllDataJson()
                ExportHelper.writeTextToUri(context, uri, json)
                    .onSuccess { viewModel.showMessage("تم تصدير جميع البيانات") }
                    .onFailure { viewModel.showMessage("تعذر حفظ الملف") }
            }
        }
    }
    val saveArtifactLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val art = pendingArtifactDownload
        if (uri != null && art != null) {
            ExportHelper.writeTextToUri(context, uri, art.content)
                .onSuccess { viewModel.showMessage("تم تنزيل المخرج") }
                .onFailure { viewModel.showMessage("تعذر التنزيل") }
        }
        pendingArtifactDownload = null
    }
    fun submitLiveVoiceTranscript(spoken: String) {
        liveVoiceErrorCount = 0
        liveVoiceCaption = ""
        viewModel.sendPrompt(
            overrideText = spoken,
            onVoiceSentence = { sentence, isFirst, isFinal ->
                if (liveVoiceActive) {
                    if (sentence.isNotBlank()) {
                        liveVoiceCaption = if (isFirst) sentence else "$liveVoiceCaption $sentence".trim()
                    }
                    viewModel.speechManager.speakChunk(
                        text = sentence,
                        flush = isFirst,
                        isFinal = isFinal,
                        onAllDone = {
                            if (liveVoiceActive && continuousVoice) {
                                viewModel.speechManager.scheduleRetry(220L) {
                                    if (liveVoiceActive && continuousVoice) liveVoiceStarter?.invoke()
                                }
                            }
                        },
                    )
                }
            },
        )
    }

    val systemSpeechFallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val mode = speechFallbackMode
        speechFallbackMode = null
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                if (mode == "live") {
                    liveVoiceActive = true
                    liveVoiceOverlayOpen = true
                    submitLiveVoiceTranscript(spoken)
                } else {
                    val existing = viewModel.draftText.value.trim()
                    viewModel.updateDraft(if (existing.isEmpty()) spoken else "$existing $spoken")
                }
            } else {
                viewModel.showMessage("لم يُلتقط كلام واضح")
            }
        }
    }

    fun launchSystemSpeechFallback(mode: String) {
        if (speechFallbackMode != null) return
        if (!viewModel.speechManager.canUseFallbackIntent()) {
            if (mode == "live") liveVoiceActive = false
            viewModel.showMessage("لا توجد خدمة تعرف على الكلام مثبّتة على هذا الجهاز")
            return
        }
        speechFallbackMode = mode
        val intent = viewModel.speechManager.buildFallbackRecognizerIntent(
            prompt = if (mode == "live") "تحدث مع GOBLE…" else "تحدث للكتابة…",
        )
        runCatching { systemSpeechFallbackLauncher.launch(intent) }
            .onFailure {
                speechFallbackMode = null
                if (mode == "live") liveVoiceActive = false
                viewModel.showMessage("تعذر فتح الميكروفون على هذا الجهاز")
            }
    }

    fun startDictationListening() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingPermissionMode = "dictation"
            return
        }
        if (!viewModel.speechManager.isDirectRecognitionAvailable()) {
            launchSystemSpeechFallback("dictation")
            return
        }
        viewModel.speechManager.startListening(
            fastTurnTaking = false,
            onResult = { spoken ->
                val existing = viewModel.draftText.value.trim()
                viewModel.updateDraft(if (existing.isEmpty()) spoken else "$existing $spoken")
            },
            onError = { error, _, shouldOfferFallback ->
                if (shouldOfferFallback) {
                    launchSystemSpeechFallback("dictation")
                } else {
                    viewModel.showMessage(error)
                }
            },
        )
    }
    dictationStarter = { startDictationListening() }

    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val mode = pendingPermissionMode
        pendingPermissionMode = null
        if (granted) {
            if (mode == "live") {
                liveVoiceStarter?.invoke()
            } else {
                dictationStarter?.invoke()
            }
        } else {
            liveVoiceActive = false
            liveVoiceOverlayOpen = false
            val activity = context as? Activity
            val permanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
            if (permanentlyDenied) {
                scope.launch {
                    val res = snackbarHostState.showSnackbar(
                        message = "تم رفض إذن الميكروفون. فعّله من إعدادات التطبيق.",
                        actionLabel = "الإعدادات",
                        duration = SnackbarDuration.Long,
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        val settingsIntent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        runCatching { context.startActivity(settingsIntent) }
                    }
                }
            } else {
                viewModel.showMessage("يلزم إذن الميكروفون لاستعمال الدردشة الصوتية")
            }
        }
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
        pendingReminderAction?.let { (t, m) -> viewModel.addReminder(t, m) }
        pendingReminderAction = null
    }

    fun startLiveVoiceListening() {
        if (!liveVoiceActive) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingPermissionMode = "live"
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (viewModel.speechManager.isListening.value) return
        if (!viewModel.speechManager.isDirectRecognitionAvailable()) {
            launchSystemSpeechFallback("live")
            return
        }
        viewModel.speechManager.startListening(
            fastTurnTaking = true,
            onResult = { spoken -> submitLiveVoiceTranscript(spoken) },
            onError = { error, recoverable, shouldOfferFallback ->
                if (liveVoiceActive && continuousVoice && recoverable) {
                    liveVoiceErrorCount += 1
                    if (liveVoiceErrorCount <= 12) {
                        viewModel.speechManager.scheduleRetry(320L) {
                            if (liveVoiceActive && continuousVoice) startLiveVoiceListening()
                        }
                    } else {
                        liveVoiceActive = false
                        viewModel.showMessage(error)
                    }
                } else if (shouldOfferFallback) {
                    launchSystemSpeechFallback("live")
                } else {
                    if (liveVoiceActive && !recoverable) liveVoiceActive = false
                    viewModel.showMessage(error)
                }
            },
        )
    }
    liveVoiceStarter = { startLiveVoiceListening() }

    fun triggerVoiceDictation(autoSendToChat: Boolean = false) {
        if (autoSendToChat) {
            liveVoiceOverlayOpen = true
            liveVoiceActive = true
            liveVoiceErrorCount = 0
            startLiveVoiceListening()
            return
        }
        if (viewModel.speechManager.isListening.value) {
            viewModel.speechManager.stopListening()
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startDictationListening()
        } else {
            pendingPermissionMode = "dictation"
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(launchAction) {
        when (launchAction) {
            "voice" -> {
                navController.navigate("tools") { launchSingleTop = true }
                triggerVoiceDictation(autoSendToChat = true)
                onConsumeLaunchAction()
            }
            "camera" -> { cameraLauncher.launch(null); onConsumeLaunchAction() }
            "chat" -> { navController.navigate("home") { launchSingleTop = true }; onConsumeLaunchAction() }
        }
    }

    LaunchedEffect(snackbarMsg) {
        val m = snackbarMsg
        if (!m.isNullOrBlank()) {
            snackbarHostState.showSnackbar(m)
            viewModel.consumeSnackbar()
        }
    }

    // Undo snackbar after swipe-to-delete
    LaunchedEffect(pendingUndoSession) {
        if (pendingUndoSession != null) {
            val res = snackbarHostState.showSnackbar(
                message = "تم حذف المحادثة",
                actionLabel = "تراجع",
                duration = SnackbarDuration.Short,
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.undoDeleteSession()
            } else {
                viewModel.clearUndoSession()
            }
        }
    }

    LaunchedEffect(currentRoute) { isContentScrolled = false }

    if (drawerState.isOpen) {
        BackHandler { scope.launch { drawerState.close() } }
    }

    val activeContextLabel = remember(activeProjectId, activeAssistantId, projects, assistants) {
        val p = projects.firstOrNull { it.id == activeProjectId }?.name
        val a = assistants.firstOrNull { it.id == activeAssistantId }?.name
        listOfNotNull(p?.let { "مشروع: $it" }, a?.let { "مساعد: $it" }).joinToString(" • ").ifBlank { null }
    }

    val activeAssistantForLabel = remember(activeAssistantId, assistants) { assistants.firstOrNull { it.id == activeAssistantId } }
    val currentModelLabel = remember(preferences.modelName, activeAssistantForLabel) {
        activeAssistantForLabel?.name
            ?: AVAILABLE_MODEL_OPTIONS.firstOrNull { it.id == preferences.modelName }?.labelAr
            ?: preferences.modelName
    }

    fun navigateTo(route: String) {
        scope.launch { drawerState.close() }
        if (route == "home") {
            val popped = navController.popBackStack("home", inclusive = false)
            if (!popped && currentRoute != "home") {
                navController.navigate("home") {
                    popUpTo(navController.graph.startDestinationId) { inclusive = true }
                    launchSingleTop = true
                }
            }
            return
        }
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo("home") {
                    inclusive = false
                    saveState = false
                }
                launchSingleTop = true
                restoreState = false
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.uiActions.collect { action ->
            when (action) {
                is GobleUiAction.Navigate -> navigateTo(action.route)
                GobleUiAction.OpenCamera -> cameraLauncher.launch(null)
                GobleUiAction.OpenVoice -> {
                    navigateTo("tools")
                    triggerVoiceDictation(autoSendToChat = true)
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp
        val drawerWidth = (maxWidth * 0.84f).coerceAtMost(360.dp)
        val drawerWidthPx = with(density) { drawerWidth.toPx() }.coerceAtLeast(1f)

        val mainContent: @Composable () -> Unit = {
            // Subtle background parallax shrink while modal drawer is dragged open
            val drawerProgress = if (!isExpanded && motion.allowDrawerParallax) {
                val offset = runCatching { drawerState.currentOffset }.getOrDefault(0f)
                if (offset.isNaN()) 0f else (1f - (kotlin.math.abs(offset) / drawerWidthPx)).coerceIn(0f, 1f)
            } else 0f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tokens.background)
                    .graphicsLayer {
                        val s = (1f - drawerProgress * (1f - GobleMotion.DRAWER_BG_SCALE)) * predictiveBackScale
                        scaleX = s
                        scaleY = s
                        if (drawerProgress > 0.01f) {
                            shape = RoundedCornerShape((drawerProgress * GobleMotion.DRAWER_BG_CORNER_DP).dp)
                            clip = true
                        }
                    },
            ) {
                val activeBgUri = when (currentRoute) {
                    "home" -> preferences.homeBackgroundUri
                    "chat" -> preferences.chatBackgroundUri
                    else -> ""
                }
                val activeBgIsVideo = when (currentRoute) {
                    "home" -> true
                    "chat" -> preferences.chatBackgroundIsVideo
                    else -> false
                }
                if (activeBgUri.isNotBlank()) {
                    GobleMediaBackground(
                        uriString = activeBgUri,
                        isVideo = activeBgIsVideo,
                        modifier = Modifier.matchParentSize().zIndex(0f),
                    )
                }
                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier
                        .zIndex(1f)
                        .gobleAmbientBackground(
                            accentColor = tokens.accent,
                            isDark = tokens.isDark,
                            enabled = motion.allowAmbient && activeBgUri.isBlank(),
                        ),
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .imePadding(),
                    ) {
                        // Offline Banner slides smoothly from top
                        AnimatedVisibility(
                            visible = isOffline && !preferences.demoModeEnabled,
                            enter = slideInVertically(tween(motion.scaleDuration(GobleMotion.ENTER_MS))) { -it } + fadeIn(),
                            exit = slideOutVertically(tween(motion.scaleDuration(GobleMotion.PRESS_MS))) { -it } + fadeOut(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(tokens.warning.copy(alpha = 0.14f))
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.CloudOff, null, tint = tokens.warning, modifier = Modifier.size(18.dp))
                                Text("لا يوجد اتصال بالإنترنت — وضع القراءة", style = MaterialTheme.typography.bodySmall, color = tokens.textPrimary)
                            }
                        }

                        // Subtle persistent bar when an update is available and the sheet was dismissed
                        val availableUpdate = (updateCheckState as? UpdateCheckState.UpdateAvailable)?.info
                        AnimatedVisibility(
                            visible = availableUpdate != null && activeUpdateSheet == null,
                            enter = slideInVertically(tween(motion.scaleDuration(GobleMotion.ENTER_MS))) { -it } + fadeIn(),
                            exit = slideOutVertically(tween(motion.scaleDuration(GobleMotion.PRESS_MS))) { -it } + fadeOut(),
                        ) {
                            if (availableUpdate != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(tokens.accentSoft)
                                        .clickable {
                                            feedback.perform(GobleFeedbackEvent.TAP)
                                            viewModel.openUpdateSheet(availableUpdate)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .testTag("top_update_available_banner"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.SystemUpdate, null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "تحديث جديد متاح (v${availableUpdate.latestVersionName})",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = tokens.textPrimary,
                                        )
                                    }
                                    Text(
                                        text = "عرض",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.accent,
                                    )
                                }
                            }
                        }

                        // Transparent Minimal Top Bar with hairline divider appearing on scroll
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                // Menu button
                                if (!isExpanded) {
                                    IconButton(
                                        onClick = {
                                            feedback.perform(GobleFeedbackEvent.TAP)
                                            scope.launch { drawerState.open() }
                                        },
                                        modifier = Modifier
                                            .goblePressScale()
                                            .testTag("top_drawer_button"),
                                    ) {
                                        Icon(Icons.Rounded.Menu, stringResource(R.string.cd_open_drawer), tint = tokens.textPrimary, modifier = Modifier.size(22.dp))
                                    }
                                } else {
                                    Box(modifier = Modifier.size(12.dp))
                                }

                                // Model name dropdown pill + anchored floating dropdown menu
                                val chevronRotation by animateFloatAsState(
                                    targetValue = if (showModelSheet) 180f else 0f,
                                    animationSpec = tween(durationMillis = motion.scaleDuration(220), easing = FastOutSlowInEasing),
                                    label = "model_pill_chevron_rot",
                                )
                                Box(contentAlignment = Alignment.Center) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = tokens.surface.copy(alpha = if (activeBgUri.isNotBlank()) 0.78f else 0.90f),
                                        border = BorderStroke(1.dp, tokens.border.copy(alpha = 0.65f)),
                                        shadowElevation = if (activeBgUri.isNotBlank()) 4.dp else 0.dp,
                                        modifier = Modifier
                                            .goblePressScale()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                feedback.perform(GobleFeedbackEvent.TAP)
                                                showModelSheet = !showModelSheet
                                            }
                                            .testTag("top_model_selector"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = currentModelLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tokens.textPrimary,
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = tokens.textSecondary,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .graphicsLayer { rotationZ = chevronRotation },
                                            )
                                        }
                                    }

                                    ModelSelectorDropdown(
                                        expanded = showModelSheet,
                                        selectedModelId = preferences.modelName,
                                        activeAssistantName = activeAssistantForLabel?.name,
                                        onSelectModel = {
                                            viewModel.selectAssistantContext(null)
                                            viewModel.setModelName(it)
                                        },
                                        onDismiss = { showModelSheet = false },
                                    )
                                }

                                // Theme toggle (circular reveal origin) + New chat
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            feedback.perform(GobleFeedbackEvent.TAP)
                                            if (motion.allowThemeReveal) {
                                                themeRevealColor = tokens.background
                                                scope.launch {
                                                    themeRevealProgress.snapTo(0.01f)
                                                    viewModel.cycleQuickTheme(tokens.isDark)
                                                    themeRevealProgress.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = tween(
                                                            durationMillis = motion.scaleDuration(GobleMotion.THEME_REVEAL_MS),
                                                            easing = FastOutSlowInEasing,
                                                        ),
                                                    )
                                                    themeRevealProgress.snapTo(0f)
                                                }
                                            } else {
                                                viewModel.cycleQuickTheme(tokens.isDark)
                                            }
                                        },
                                        modifier = Modifier
                                            .onGloballyPositioned { coords ->
                                                val p = coords.positionInRoot()
                                                themeToggleCenter = Offset(p.x + coords.size.width / 2f, p.y + coords.size.height / 2f)
                                            }
                                            .goblePressScale()
                                            .testTag("top_theme_toggle"),
                                    ) {
                                        Icon(
                                            imageVector = if (tokens.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = stringResource(R.string.cd_toggle_theme),
                                            tint = tokens.textSecondary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    if (currentRoute != "home") {
                                        IconButton(
                                            onClick = {
                                                feedback.perform(GobleFeedbackEvent.TAP)
                                                viewModel.startNewChat(false)
                                                navigateTo("home")
                                            },
                                            modifier = Modifier
                                                .goblePressScale()
                                                .testTag("top_new_chat_button"),
                                        ) {
                                            Icon(Icons.Rounded.AddComment, stringResource(R.string.drawer_new_chat), tint = tokens.textPrimary, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                            }
                            AnimatedVisibility(visible = isContentScrolled, enter = fadeIn(), exit = fadeOut()) {
                                HorizontalDivider(thickness = 1.dp, color = tokens.border)
                            }
                        }

                        // RTL-aware 300ms slide + fade NavHost
                        val slideDir = if (isRtl) -1 else 1
                        val navMs = motion.scaleDuration(GobleMotion.SCREEN_MS)
                        NavHost(
                            navController = navController,
                            startDestination = "home",
                            enterTransition = {
                                slideInHorizontally(tween(navMs, easing = FastOutSlowInEasing)) { (it * 0.14f * slideDir).toInt() } +
                                    fadeIn(tween(navMs))
                            },
                            exitTransition = {
                                slideOutHorizontally(tween(navMs, easing = FastOutSlowInEasing)) { (-it * 0.08f * slideDir).toInt() } +
                                    fadeOut(tween(navMs / 2))
                            },
                            popEnterTransition = {
                                slideInHorizontally(tween(navMs, easing = FastOutSlowInEasing)) { (-it * 0.08f * slideDir).toInt() } +
                                    fadeIn(tween(navMs))
                            },
                            popExitTransition = {
                                slideOutHorizontally(tween(navMs, easing = FastOutSlowInEasing)) { (it * 0.14f * slideDir).toInt() } +
                                    fadeOut(tween(navMs / 2))
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        ) {
                            composable("home") {
                                GobleHomeScreen(
                                    preferences = preferences,
                                    draftText = draftText,
                                    pendingAttachment = pendingAttachment,
                                    isListening = isListening,
                                    activeContextLabel = activeContextLabel,
                                    onScrolledChange = { isContentScrolled = it },
                                    onDraftChange = viewModel::updateDraft,
                                    onCycleStyle = viewModel::cycleResponseStyle,
                                    onSelectStyle = viewModel::setResponseStyle,
                                    onOpenSettings = { navigateTo("settings") },
                                    onPickCamera = { cameraLauncher.launch(null) },
                                    onPickPhoto = { photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    onPickVideo = { videoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                                    onPickPdf = { docLauncher.launch(arrayOf("application/pdf")) },
                                    onPickFile = { docLauncher.launch(arrayOf("text/*", "application/json", "text/csv", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) },
                                    onRemoveAttachment = viewModel::clearAttachment,
                                    onToggleVoice = { triggerVoiceDictation(autoSendToChat = false) },
                                    onOpenLiveVoice = { triggerVoiceDictation(autoSendToChat = true) },
                                    onSend = {
                                        viewModel.sendPrompt(
                                            onSessionReady = { navController.navigate("chat") { launchSingleTop = true } },
                                        )
                                    },
                                    assistants = assistants,
                                    activeAssistantId = activeAssistantId,
                                    onSendToAssistant = { aid ->
                                        viewModel.sendPrompt(
                                            targetAssistantId = aid,
                                            onSessionReady = { navController.navigate("chat") { launchSingleTop = true } },
                                        )
                                    },
                                )
                            }

                            composable("chat") {
                                GobleChatScreen(
                                    messages = activeMessages,
                                    preferences = preferences,
                                    isTemporary = isTemporary,
                                    draftText = draftText,
                                    inChatSearch = inChatSearch,
                                    showSearchBar = showInChatSearch,
                                    pendingAttachment = pendingAttachment,
                                    generationState = generationState,
                                    isListening = isListening,
                                    speakingMessageId = speakingMessageId,
                                    onScrolledChange = { isContentScrolled = it },
                                    onCloseSearch = { showInChatSearch = false },
                                    onInChatSearchChange = viewModel::setInChatSearch,
                                    onDraftChange = viewModel::updateDraft,
                                    onCycleStyle = viewModel::cycleResponseStyle,
                                    onSelectStyle = viewModel::setResponseStyle,
                                    onPickCamera = { cameraLauncher.launch(null) },
                                    onPickPhoto = { photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    onPickVideo = { videoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                                    onPickPdf = { docLauncher.launch(arrayOf("application/pdf")) },
                                    onPickFile = { docLauncher.launch(arrayOf("text/*", "application/json", "text/csv", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) },
                                    onRemoveAttachment = viewModel::clearAttachment,
                                    onToggleVoice = { triggerVoiceDictation(autoSendToChat = false) },
                                    onOpenLiveVoice = { triggerVoiceDictation(autoSendToChat = true) },
                                    onSend = { viewModel.sendPrompt() },
                                    onStop = viewModel::stopGeneration,
                                    onRetry = viewModel::retryLastPrompt,
                                    onContinueTruncated = viewModel::continueTruncatedReply,
                                    onRegenerate = viewModel::regenerateFromLastUser,
                                    onEditMessage = viewModel::editUserMessage,
                                    onToggleSave = viewModel::toggleSaveMessage,
                                    onFeedback = viewModel::setMessageFeedback,
                                    onSpeakToggle = { msg ->
                                        if (speakingMessageId == msg.id) viewModel.speechManager.stopSpeaking()
                                        else viewModel.speechManager.speak(msg.content, msg.id)
                                    },
                                    onOpenMessageOptions = { optionsMessage = it },
                                    onCopied = { viewModel.showMessage(it) },
                                    onOpenArtifact = { title, lang, content ->
                                        val kind = if (lang.equals("html", true)) ArtifactKind.HTML.id
                                        else if (lang.equals("md", true)) ArtifactKind.MARKDOWN.id
                                        else ArtifactKind.CODE.id
                                        viewModel.createArtifact(title, kind, lang, content)
                                        navigateTo("artifacts")
                                    },
                                    onOpenSettings = { navigateTo("settings") },
                                    assistants = assistants,
                                    activeAssistantId = activeAssistantId,
                                    onSendToAssistant = { aid ->
                                        viewModel.sendPrompt(targetAssistantId = aid)
                                    },
                                )
                            }

                            composable("artifacts") {
                                GobleArtifactsScreen(
                                    artifacts = artifacts,
                                    onSaveNewVersion = viewModel::saveArtifactNewVersion,
                                    onDeleteGroup = viewModel::deleteArtifactGroup,
                                    onDownloadArtifact = { art ->
                                        pendingArtifactDownload = art
                                        val ext = ArtifactKind.fromId(art.kind).extension
                                        saveArtifactLauncher.launch("${art.title.replace(" ", "_")}.$ext")
                                    },
                                    onCopied = viewModel::showMessage,
                                )
                            }

                            composable("projects") {
                                GobleProjectsScreen(
                                    projects = projects,
                                    activeProjectId = activeProjectId,
                                    onSelectProject = { pid ->
                                        viewModel.selectProjectContext(pid)
                                        viewModel.showMessage(if (pid != null) "تم تفعيل المشروع للمحادثات القادمة" else "تم إلغاء تحديد المشروع")
                                    },
                                    onAddProject = viewModel::addProject,
                                    onDeleteProject = viewModel::deleteProject,
                                )
                            }

                            composable("assistants") {
                                GobleAssistantsScreen(
                                    assistants = assistants,
                                    assistantMemories = assistantMemories,
                                    activeAssistantId = activeAssistantId,
                                    onSelectAssistant = { aid ->
                                        viewModel.selectAssistantContext(aid)
                                        if (aid != null) {
                                            viewModel.startNewChat(temporary = false)
                                            viewModel.selectAssistantContext(aid)
                                            viewModel.showMessage("تم تفعيل المساعد المخصص")
                                            navController.navigate("home") { launchSingleTop = true }
                                        } else {
                                            viewModel.showMessage("تم الرجوع للمساعد العام")
                                        }
                                    },
                                    onAddAssistant = viewModel::addAssistant,
                                    onUpdateAssistant = viewModel::updateAssistant,
                                    onDeleteAssistant = viewModel::deleteAssistant,
                                    onAddAssistantMemory = viewModel::addAssistantMemory,
                                    onUpdateAssistantMemory = viewModel::updateAssistantMemory,
                                    onDeleteAssistantMemory = viewModel::deleteAssistantMemory,
                                    onClearAssistantMemories = viewModel::clearAssistantMemories,
                                )
                            }

                            composable("memory") {
                                GobleMemoryScreen(
                                    memories = memories,
                                    memoryEnabled = preferences.memoryEnabled,
                                    onAddMemory = viewModel::addMemory,
                                    onUpdateMemory = viewModel::updateMemory,
                                    onDeleteMemory = viewModel::deleteMemory,
                                )
                            }

                            composable("saved") {
                                GobleSavedMessagesScreen(
                                    savedMessages = savedMessages,
                                    onOpenSession = { sid ->
                                        viewModel.openSession(sid)
                                        navController.navigate("chat") { launchSingleTop = true }
                                    },
                                    onRemoveSaved = viewModel::toggleSaveMessage,
                                )
                            }

                            composable("tools") {
                                GobleToolsScreen(
                                    reminders = reminders,
                                    spreadsheetAnalysis = spreadsheetAnalysis,
                                    researchPlan = researchPlan,
                                    researchReport = researchReport,
                                    isRunningResearch = isRunningResearch,
                                    isListeningVoice = isListening,
                                    isSpeakingVoice = isSpeaking,
                                    isThinkingVoice = liveVoiceActive && (generationState is GenerationState.Connecting || generationState is GenerationState.Streaming),
                                    voiceAmplitude = rmsDb,
                                    partialTranscript = partialTranscript,
                                    liveVoiceCaption = (generationState as? GenerationState.Streaming)?.partialText?.removePrefix("[رد تجريبي]")?.trim()
                                        ?: liveVoiceCaption,
                                    continuousVoice = continuousVoice,
                                    onToggleContinuousVoice = { continuousVoice = !continuousVoice },
                                    showLiveVoiceOverlay = liveVoiceOverlayOpen,
                                    onOpenLiveVoiceOverlay = { liveVoiceOverlayOpen = true },
                                    onDismissLiveVoiceOverlay = { liveVoiceOverlayOpen = false },
                                    onStartLiveVoice = { triggerVoiceDictation(autoSendToChat = true) },
                                    onStopLiveVoice = {
                                        liveVoiceActive = false
                                        viewModel.stopGeneration()
                                        viewModel.speechManager.stopListening()
                                        viewModel.speechManager.stopSpeaking()
                                    },
                                    onLaunchPrompt = { prompt ->
                                        viewModel.startNewChat(false)
                                        viewModel.sendPrompt(
                                            overrideText = prompt,
                                            onSessionReady = { navController.navigate("chat") { launchSingleTop = true } },
                                        )
                                    },
                                    onPickSpreadsheet = {
                                        sheetLauncher.launch(
                                            arrayOf(
                                                "text/csv",
                                                "text/comma-separated-values",
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                "application/octet-stream",
                                            )
                                        )
                                    },
                                    onAddReminder = { title, mins ->
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            pendingReminderAction = title to mins
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            viewModel.addReminder(title, mins)
                                        }
                                    },
                                    onToggleReminder = viewModel::toggleReminder,
                                    onDeleteReminder = viewModel::deleteReminder,
                                    onBuildResearchPlan = viewModel::buildResearchPlan,
                                    onApproveResearch = viewModel::approveAndRunResearch,
                                    onCopied = viewModel::showMessage,
                                )
                            }

                            composable("settings") {
                                GobleSettingsScreen(
                                    preferences = preferences,
                        onSetBackgrounds = { homeUri, chatUri, chatIsVideo -> viewModel.setBackgrounds(homeUri, chatUri, chatIsVideo) },
                                    serverStatus = serverStatus,
                                    serverStatusMessage = serverStatusMessage,
                                    onSaveServerConfig = viewModel::saveServerConfig,
                                    onClearToken = viewModel::clearActivationToken,
                                    onTestServer = viewModel::testServerConnection,
                                    onSetUserName = viewModel::setUserName,
                                    onSetThemeMode = viewModel::setThemeMode,
                                    onSetAccentPreset = viewModel::setAccentPreset,
                                    onSetCustomAccentHex = viewModel::setCustomAccentHex,
                                    onSetResponseStyleBarEnabled = viewModel::setResponseStyleBarEnabled,
                                    onSetFontScale = viewModel::setFontScale,
                                    onSetMotionMode = viewModel::setMotionMode,
                                    onSetAmbientEffectsEnabled = viewModel::setAmbientEffectsEnabled,
                                    onSetSoundEffectsEnabled = viewModel::setSoundEffectsEnabled,
                                    onSetLiquidGlassEnabled = viewModel::setLiquidGlassEnabled,
                                    onSetDemoModeEnabled = viewModel::setDemoModeEnabled,
                                    onSetBiometricEnabled = viewModel::setBiometricEnabled,
                                    onSetMemoryEnabled = viewModel::setMemoryEnabled,
                                    onSetWebSearchEnabled = viewModel::setWebSearchEnabled,
                                    onExportAllJson = { saveJsonLauncher.launch("goble_backup.json") },
                                    onClearAllData = viewModel::clearAllData,
                                    updateCheckState = updateCheckState,
                                    onCheckForUpdate = { viewModel.checkForUpdate(silent = false) },
                                    onOpenUpdateSheet = viewModel::openUpdateSheet,
                                )
                            }
                        }
                    }
                }

                // Expanding circular reveal overlay when toggling theme
                ThemeRevealOverlay(
                    revealColor = themeRevealColor,
                    origin = themeToggleCenter,
                    progress = themeRevealProgress.value,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (isExpanded) {
            PermanentNavigationDrawer(
                drawerContent = {
                    GoblePermanentDrawer(
                        userName = preferences.userName,
                        currentRoute = currentRoute,
                        groupedSessions = groupedSessions,
                        activeSessionId = activeSessionId,
                        searchQuery = drawerSearch,
                        onSearchChange = viewModel::setDrawerSearch,
                        onNavigate = ::navigateTo,
                        onNewChat = { temp -> viewModel.startNewChat(temp); navigateTo(if (temp) "chat" else "home") },
                        onOpenSession = { sid -> viewModel.openSession(sid); navigateTo("chat") },
                        onTogglePin = viewModel::togglePin,
                        onRequestRename = { s -> sessionToRename = s; renameDraft = s.title },
                        onRequestDelete = { s -> viewModel.deleteSession(s) },
                    )
                },
                content = mainContent,
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    GobleModalDrawer(
                        drawerWidth = drawerWidth,
                        userName = preferences.userName,
                        currentRoute = currentRoute,
                        groupedSessions = groupedSessions,
                        activeSessionId = activeSessionId,
                        searchQuery = drawerSearch,
                        onSearchChange = viewModel::setDrawerSearch,
                        onNavigate = ::navigateTo,
                        onNewChat = { temp -> viewModel.startNewChat(temp); navigateTo(if (temp) "chat" else "home") },
                        onOpenSession = { sid -> viewModel.openSession(sid); navigateTo("chat") },
                        onTogglePin = viewModel::togglePin,
                        onRequestRename = { s -> sessionToRename = s; renameDraft = s.title },
                        onRequestDelete = { s -> viewModel.deleteSession(s) },
                    )
                },
                content = mainContent,
            )
        }
    }

    // Bottom Sheets (28dp top corners + drag handle)
    // Note: Model selector is rendered as an anchored dropdown under the top pill.

    if (optionsMessage != null) {
        val msg = optionsMessage!!
        MessageOptionsBottomSheet(
            onCopy = {
                clipboard.setText(AnnotatedString(msg.content))
                viewModel.showMessage("تم النسخ")
            },
            onSpeak = {
                if (speakingMessageId == msg.id) viewModel.speechManager.stopSpeaking()
                else viewModel.speechManager.speak(msg.content, msg.id)
            },
            onShare = { ExportHelper.shareText(context, msg.content) },
            onSave = { viewModel.toggleSaveMessage(msg) },
            onRegenerate = { viewModel.regenerateFromLastUser() },
            onDismiss = { optionsMessage = null },
        )
    }

    if (sessionToRename != null) {
        val target = sessionToRename!!
        AlertDialog(
            onDismissRequest = { sessionToRename = null },
            title = { Text(stringResource(R.string.dialog_rename_chat)) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text(stringResource(R.string.dialog_rename_hint)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.renameSession(target, renameDraft); sessionToRename = null }) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = { TextButton(onClick = { sessionToRename = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    if (sessionToDelete != null) {
        val target = sessionToDelete!!
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            title = { Text(stringResource(R.string.dialog_delete_chat)) },
            text = { Text(stringResource(R.string.dialog_delete_chat_body)) },
            confirmButton = {
                TextButton(onClick = { viewModel.deleteSession(target); sessionToDelete = null }) {
                    Text(stringResource(R.string.action_delete), color = tokens.error)
                }
            },
            dismissButton = { TextButton(onClick = { sessionToDelete = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    if (liveVoiceOverlayOpen) {
        FullScreenLiveVoiceOverlay(
            isListening = isListening,
            isThinking = liveVoiceActive && (generationState is GenerationState.Connecting || generationState is GenerationState.Streaming),
            isSpeaking = isSpeaking,
            amplitude = rmsDb,
            partialTranscript = partialTranscript,
            liveCaption = (generationState as? GenerationState.Streaming)?.partialText?.removePrefix("[رد تجريبي]")?.trim()
                ?: liveVoiceCaption,
            continuousVoice = continuousVoice,
            onToggleContinuous = { continuousVoice = !continuousVoice },
            onStart = { triggerVoiceDictation(autoSendToChat = true) },
            onStopOrInterrupt = {
                liveVoiceActive = false
                viewModel.stopGeneration()
                viewModel.speechManager.stopListening()
                viewModel.speechManager.stopSpeaking()
            },
            onClose = {
                liveVoiceActive = false
                viewModel.stopGeneration()
                viewModel.speechManager.stopListening()
                viewModel.speechManager.stopSpeaking()
                liveVoiceOverlayOpen = false
            },
        )
    }

    activeUpdateSheet?.let { info -> GobleInAppUpdateScreen(info = info, onDismiss = viewModel::dismissUpdateSheet) }
}
