package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.GobleRepository
import com.example.data.demo.DemoReplyProvider
import com.example.data.local.ArtifactEntity
import com.example.data.local.AssistantEntity
import com.example.data.local.AssistantMemoryEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SessionEntity
import com.example.data.util.ArtifactExtractor
import com.example.data.util.AttachmentProcessor
import com.example.data.util.GobleSpeechManager
import com.example.data.util.ReminderScheduler
import com.example.data.util.SpreadsheetAnalyzer
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.domain.action.GobleAppAction
import com.example.domain.action.GobleAppController
import com.example.domain.action.GobleUiAction
import com.example.domain.model.AccentPreset
import com.example.domain.model.AppUpdateInfo
import com.example.domain.model.ChatSection
import com.example.domain.model.GenerationState
import com.example.domain.model.GoblePreferences
import com.example.domain.model.MotionMode
import com.example.domain.model.PendingAttachment
import com.example.domain.model.ResearchStep
import com.example.domain.model.ResponseStyle
import com.example.domain.model.ServerStatus
import com.example.domain.model.SpreadsheetAnalysis
import com.example.domain.model.ThemeMode
import com.example.domain.model.UpdateCheckState
import com.example.domain.provider.ChatTurn
import com.example.domain.provider.StreamEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class GobleViewModel(
    application: Application,
    private val repository: GobleRepository,
    val speechManager: GobleSpeechManager,
) : AndroidViewModel(application) {

    val preferences: StateFlow<GoblePreferences> = repository.preferences
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            com.example.ui.theme.GobleFastThemePrefs.read(application).applyTo(GoblePreferences()),
        )

    val sessions: StateFlow<List<SessionEntity>> = repository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedMessages: StateFlow<List<MessageEntity>> = repository.savedMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val artifacts: StateFlow<List<ArtifactEntity>> = repository.artifacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val projects: StateFlow<List<ProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val assistants: StateFlow<List<AssistantEntity>> = repository.assistants
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val assistantMemories: StateFlow<List<AssistantMemoryEntity>> = repository.assistantMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _drawerSearch = MutableStateFlow("")
    val drawerSearch: StateFlow<String> = _drawerSearch.asStateFlow()

    val groupedSessions: StateFlow<Map<ChatSection, List<SessionEntity>>> = combine(
        sessions,
        _drawerSearch,
    ) { list, query ->
        val filtered = if (query.isBlank()) list else list.filter { it.title.contains(query, ignoreCase = true) }
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val startOfYesterday = startOfToday - 86_400_000L

        val map = linkedMapOf<ChatSection, MutableList<SessionEntity>>()
        filtered.forEach { s ->
            val section = when {
                s.isPinned -> ChatSection.PINNED
                s.updatedAt >= startOfToday -> ChatSection.TODAY
                s.updatedAt >= startOfYesterday -> ChatSection.YESTERDAY
                else -> ChatSection.EARLIER
            }
            map.getOrPut(section) { mutableListOf() }.add(s)
        }
        map
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // Active chat state (supports temporary non-persisted chat!)
    private val _activeSessionId = MutableStateFlow<Long?>(null)
    val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()

    private val _isTemporaryChat = MutableStateFlow(false)
    val isTemporaryChat: StateFlow<Boolean> = _isTemporaryChat.asStateFlow()

    private val _temporaryMessages = MutableStateFlow<List<MessageEntity>>(emptyList())

    val activeMessages: StateFlow<List<MessageEntity>> = combine(
        _isTemporaryChat,
        _activeSessionId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        },
        _temporaryMessages,
    ) { isTemp, persisted, temp ->
        if (isTemp) temp else persisted
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeProjectId = MutableStateFlow<Long?>(null)
    val activeProjectId: StateFlow<Long?> = _activeProjectId.asStateFlow()

    private val _activeAssistantId = MutableStateFlow<Long?>(null)
    val activeAssistantId: StateFlow<Long?> = _activeAssistantId.asStateFlow()

    private val _draftText = MutableStateFlow("")
    val draftText: StateFlow<String> = _draftText.asStateFlow()

    private val _inChatSearch = MutableStateFlow("")
    val inChatSearch: StateFlow<String> = _inChatSearch.asStateFlow()

    private val _pendingAttachment = MutableStateFlow<PendingAttachment?>(null)
    val pendingAttachment: StateFlow<PendingAttachment?> = _pendingAttachment.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationState>(GenerationState.Idle)
    val generationState: StateFlow<GenerationState> = _generationState.asStateFlow()

    private val _serverStatus = MutableStateFlow(ServerStatus.NOT_CONFIGURED)
    val serverStatus: StateFlow<ServerStatus> = _serverStatus.asStateFlow()

    private val _serverStatusMessage = MutableStateFlow<String?>(null)
    val serverStatusMessage: StateFlow<String?> = _serverStatusMessage.asStateFlow()

    private val _snackbar = MutableStateFlow<String?>(null)
    val snackbar: StateFlow<String?> = _snackbar.asStateFlow()

    private val _uiActions = MutableSharedFlow<GobleUiAction>(extraBufferCapacity = 8)
    val uiActions: SharedFlow<GobleUiAction> = _uiActions.asSharedFlow()

    // Phase 9 states
    private val _spreadsheetAnalysis = MutableStateFlow<SpreadsheetAnalysis?>(null)
    val spreadsheetAnalysis: StateFlow<SpreadsheetAnalysis?> = _spreadsheetAnalysis.asStateFlow()

    private val _researchPlan = MutableStateFlow<List<ResearchStep>>(emptyList())
    val researchPlan: StateFlow<List<ResearchStep>> = _researchPlan.asStateFlow()

    private val _researchReport = MutableStateFlow("")
    val researchReport: StateFlow<String> = _researchReport.asStateFlow()

    private val _isRunningResearch = MutableStateFlow(false)
    val isRunningResearch: StateFlow<Boolean> = _isRunningResearch.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _pendingUndoSession = MutableStateFlow<Pair<SessionEntity, List<MessageEntity>>?>(null)
    val pendingUndoSession: StateFlow<Pair<SessionEntity, List<MessageEntity>>?> = _pendingUndoSession.asStateFlow()

    private val _updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateCheckState: StateFlow<UpdateCheckState> = _updateCheckState.asStateFlow()

    private val _activeUpdateSheet = MutableStateFlow<AppUpdateInfo?>(null)
    val activeUpdateSheet: StateFlow<AppUpdateInfo?> = _activeUpdateSheet.asStateFlow()

    private var dismissedUpdateVersionCode: Int? = null
    private var didAutoCheckUpdate = false

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val _lastSentPrompt = MutableStateFlow<String?>(null)
    private var streamJob: Job? = null
    private var draftSaveJob: Job? = null

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                if (_serverStatus.value != ServerStatus.CHECKING && _serverStatus.value != ServerStatus.ONLINE) {
                    _serverStatus.value = if (prefs.isServerConfigured) {
                        ServerStatus.CONFIGURED_IDLE
                    } else {
                        ServerStatus.NOT_CONFIGURED
                    }
                }
                if (!didAutoCheckUpdate && prefs.serverUrl.isNotBlank()) {
                    didAutoCheckUpdate = true
                    checkForUpdate(silent = true)
                }
            }
        }
        viewModelScope.launch {
            val saved = repository.preferencesRepository.preferences.stateIn(viewModelScope).value.lastDraft
            if (saved.isNotEmpty() && _draftText.value.isEmpty()) {
                _draftText.value = saved
            }
        }
        registerConnectivityMonitor()
    }

    private fun registerConnectivityMonitor() {
        runCatching {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            fun checkNow(): Boolean {
                val active = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(active) ?: return false
                return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
            _isOffline.value = !checkNow()
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { _isOffline.value = false }
                override fun onLost(network: Network) { _isOffline.value = !checkNow() }
            }
            networkCallback = cb
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(req, cb)
        }
    }

    fun consumeSnackbar() {
        _snackbar.value = null
    }

    fun showMessage(msg: String) {
        _snackbar.value = msg
    }

    fun setDrawerSearch(query: String) {
        _drawerSearch.value = query
    }

    fun setInChatSearch(query: String) {
        _inChatSearch.value = query
    }

    fun updateDraft(text: String) {
        _draftText.value = text
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(450)
            repository.preferencesRepository.saveDraft(text)
        }
    }

    fun selectProjectContext(projectId: Long?) {
        _activeProjectId.value = projectId
    }

    fun selectAssistantContext(assistantId: Long?) {
        _activeAssistantId.value = assistantId
    }

    fun startNewChat(temporary: Boolean = false) {
        stopGeneration()
        _isTemporaryChat.value = temporary
        _temporaryMessages.value = emptyList()
        _activeSessionId.value = null
        _inChatSearch.value = ""
        _generationState.value = GenerationState.Idle
    }

    fun openSession(sessionId: Long) {
        stopGeneration()
        _isTemporaryChat.value = false
        _activeSessionId.value = sessionId
        _inChatSearch.value = ""
        _generationState.value = GenerationState.Idle
        viewModelScope.launch {
            repository.getSession(sessionId)?.let { s ->
                _activeAssistantId.value = s.assistantId
                if (s.projectId != null) _activeProjectId.value = s.projectId
            }
        }
    }

    fun togglePin(session: SessionEntity) = viewModelScope.launch {
        repository.togglePinSession(session)
    }

    fun renameSession(session: SessionEntity, newTitle: String) = viewModelScope.launch {
        repository.renameSession(session, newTitle)
    }

    fun deleteSession(session: SessionEntity) = viewModelScope.launch {
        val snapshot = repository.getMessagesOnce(session.id)
        _pendingUndoSession.value = session to snapshot
        if (_activeSessionId.value == session.id) {
            _activeSessionId.value = null
        }
        repository.deleteSession(session)
    }

    fun undoDeleteSession() = viewModelScope.launch {
        val pair = _pendingUndoSession.value ?: return@launch
        _pendingUndoSession.value = null
        val (session, messages) = pair
        val newId = repository.createSession(session.title, session.projectId, session.assistantId)
        if (session.isPinned) {
            repository.sessions.stateIn(viewModelScope).value.firstOrNull { it.id == newId }?.let {
                repository.togglePinSession(it)
            }
        }
        messages.forEach { m ->
            repository.addMessage(
                sessionId = newId,
                role = m.role,
                content = m.content,
                isTruncated = m.isTruncated,
                attachmentName = m.attachmentName,
                attachmentKind = m.attachmentKind,
                attachmentPath = m.attachmentPath,
            )
        }
    }

    fun clearUndoSession() {
        _pendingUndoSession.value = null
    }

    // Attachments
    fun attachPhoto(uri: Uri) = viewModelScope.launch {
        AttachmentProcessor.processImageUri(getApplication(), uri)
            .onSuccess { _pendingAttachment.value = it }
            .onFailure { _snackbar.value = it.message ?: "تعذر قراءة الصورة" }
    }

    fun attachVideo(uri: Uri) = viewModelScope.launch {
        AttachmentProcessor.processVideoUri(getApplication(), uri)
            .onSuccess { _pendingAttachment.value = it }
            .onFailure { _snackbar.value = it.message ?: "تعذر قراءة الفيديو" }
    }

    fun attachCameraBitmap(bitmap: Bitmap) = viewModelScope.launch {
        AttachmentProcessor.processCameraBitmap(getApplication(), bitmap)
            .onSuccess { _pendingAttachment.value = it }
            .onFailure { _snackbar.value = it.message ?: "تعذر معالجة الصورة" }
    }

    fun sendCameraBitmapImmediately(
        bitmap: Bitmap,
        onSessionReady: ((Long) -> Unit)? = null,
    ) = viewModelScope.launch {
        AttachmentProcessor.processCameraBitmap(getApplication(), bitmap)
            .onSuccess { attachment ->
                _pendingAttachment.value = attachment
                val prompt = _draftText.value.trim().ifBlank { "حلّل وصف هذه الصورة بإيجاز ووضوح." }
                sendPrompt(
                    overrideText = prompt,
                    onSessionReady = onSessionReady,
                )
            }
            .onFailure { _snackbar.value = it.message ?: "تعذر معالجة الصورة" }
    }

    fun attachDocument(uri: Uri) = viewModelScope.launch {
        AttachmentProcessor.processDocumentUri(getApplication(), uri)
            .onSuccess { _pendingAttachment.value = it }
            .onFailure { _snackbar.value = it.message ?: "تعذر قراءة الملف" }
    }

    fun clearAttachment() {
        _pendingAttachment.value = null
    }

    // Server Configuration (empty by default; encrypted token via Keystore!)
    fun saveServerConfig(url: String, tokenInput: String?, modelName: String) = viewModelScope.launch {
        repository.preferencesRepository.saveServerConfig(url, tokenInput, modelName)
        _snackbar.value = "تم حفظ إعدادات الخادم بأمان"
        val cleanUrl = url.trim()
        val hasToken = if (tokenInput != null) tokenInput.isNotBlank() else preferences.value.hasActivationToken
        _serverStatus.value = if (cleanUrl.isNotEmpty() && hasToken) {
            ServerStatus.CONFIGURED_IDLE
        } else {
            ServerStatus.NOT_CONFIGURED
        }
        _serverStatusMessage.value = null
    }

    fun clearActivationToken() = viewModelScope.launch {
        repository.preferencesRepository.clearServerToken()
        _serverStatus.value = ServerStatus.NOT_CONFIGURED
        _serverStatusMessage.value = "الخادم لم يُجهّز بعد"
        _snackbar.value = "تم حذف رمز التفعيل"
    }

    fun testServerConnection() = viewModelScope.launch {
        _serverStatus.value = ServerStatus.CHECKING
        val result = repository.checkServerHealth()
        _serverStatus.value = result.status
        _serverStatusMessage.value = result.message
        if (result.model != null && preferences.value.modelName.isBlank()) {
            repository.preferencesRepository.saveServerConfig(preferences.value.serverUrl, null, result.model)
        }
    }

    fun checkForUpdate(silent: Boolean = false) = viewModelScope.launch {
        if (!silent) {
            _updateCheckState.value = UpdateCheckState.Checking
        }
        val state = repository.checkForUpdate()
        _updateCheckState.value = state
        when (state) {
            is UpdateCheckState.UpdateAvailable -> {
                val shouldShow = !silent || state.info.isForceUpdate || dismissedUpdateVersionCode != state.info.latestVersionCode
                if (shouldShow) {
                    _activeUpdateSheet.value = state.info
                }
            }
            is UpdateCheckState.UpToDate -> {
                if (!silent) {
                    _snackbar.value = "أنت على أحدث إصدار (v${state.currentVersionName})"
                }
            }
            UpdateCheckState.NotConfigured -> {
                if (!silent) {
                    _snackbar.value = "أضف رابط الخادم أولاً للتحقق من التحديثات"
                }
            }
            is UpdateCheckState.Error -> {
                if (!silent) {
                    _snackbar.value = state.message
                }
            }
            else -> {}
        }
    }

    fun openUpdateSheet(info: AppUpdateInfo) {
        _activeUpdateSheet.value = info
    }

    fun dismissUpdateSheet() {
        val current = _activeUpdateSheet.value
        if (current != null && !current.isForceUpdate) {
            dismissedUpdateVersionCode = current.latestVersionCode
            _activeUpdateSheet.value = null
        }
    }

    // Preferences
    fun setUserName(name: String) = viewModelScope.launch {
        repository.preferencesRepository.setUserName(name)
    }

    fun setModelName(modelId: String) = viewModelScope.launch {
        repository.preferencesRepository.setModelName(modelId)
    }

    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch {
        repository.preferencesRepository.setAccentPreset(preset)
    }

    fun setCustomAccentHex(hex: String) = viewModelScope.launch {
        repository.preferencesRepository.setCustomAccentHex(hex)
    }

    fun setDemoModeEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferencesRepository.setDemoModeEnabled(enabled)
    }

    fun setMotionMode(mode: MotionMode) = viewModelScope.launch {
        repository.preferencesRepository.setMotionMode(mode)
    }

    fun setAmbientEffectsEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferencesRepository.setAmbientEffectsEnabled(enabled)
    }

    fun setBackgrounds(homeUri: String, chatUri: String, chatIsVideo: Boolean) { viewModelScope.launch { repository.preferencesRepository.setBackgrounds(homeUri, chatUri, chatIsVideo) } }

    fun setSoundEffectsEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferencesRepository.setSoundEffectsEnabled(enabled)
    }

    fun setLiquidGlassEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferencesRepository.setLiquidGlassEnabled(enabled)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        repository.setThemeMode(mode)
    }

    fun cycleQuickTheme(isCurrentlyDark: Boolean? = null) = viewModelScope.launch {
        val next = when {
            isCurrentlyDark != null -> if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
            preferences.value.themeMode == ThemeMode.LIGHT -> ThemeMode.DARK
            else -> ThemeMode.LIGHT
        }
        repository.setThemeMode(next)
    }

    fun cycleResponseStyle() = viewModelScope.launch {
        val all = ResponseStyle.entries
        val next = all[(all.indexOf(preferences.value.responseStyle) + 1) % all.size]
        repository.preferencesRepository.setResponseStyle(next)
    }

    fun setResponseStyle(style: ResponseStyle) = viewModelScope.launch {
        repository.preferencesRepository.setResponseStyle(style)
    }

    fun setResponseStyleBarEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferencesRepository.setResponseStyleBarEnabled(enabled)
    }

    fun setFontScale(scale: Float) = viewModelScope.launch {
        repository.preferencesRepository.setFontScale(scale)
    }

    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferencesRepository.setBiometricEnabled(enabled)
    }

    fun setMemoryEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferencesRepository.setMemoryEnabled(enabled)
    }

    fun setWebSearchEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.preferencesRepository.setWebSearchEnabled(enabled)
    }

    fun executeAppActions(
        actions: List<GobleAppAction>,
        notify: Boolean = true,
    ) {
        if (actions.isEmpty()) return
        actions.distinct().forEach { action ->
            when (action) {
                is GobleAppAction.SetTheme -> setThemeMode(action.mode)
                is GobleAppAction.SetAccent -> setAccentPreset(action.preset)
                is GobleAppAction.SetCustomAccent -> setCustomAccentHex(action.hex)
                is GobleAppAction.SetResponseStyle -> setResponseStyle(action.style)
                is GobleAppAction.SetFontScale -> setFontScale(action.scale)
                is GobleAppAction.SetMotionMode -> setMotionMode(action.mode)
                is GobleAppAction.SetModel -> setModelName(action.modelId)
                is GobleAppAction.ToggleMemory -> setMemoryEnabled(action.enabled)
                is GobleAppAction.ToggleWebSearch -> setWebSearchEnabled(action.enabled)
                is GobleAppAction.ToggleBiometric -> setBiometricEnabled(action.enabled)
                is GobleAppAction.ToggleAmbient -> setAmbientEffectsEnabled(action.enabled)
                is GobleAppAction.ToggleSound -> setSoundEffectsEnabled(action.enabled)
                is GobleAppAction.SetUserName -> setUserName(action.name)
                is GobleAppAction.Navigate -> _uiActions.tryEmit(GobleUiAction.Navigate(action.route))
                is GobleAppAction.StartNewChat -> {
                    startNewChat(action.temporary)
                    _uiActions.tryEmit(GobleUiAction.Navigate("home"))
                }
                is GobleAppAction.AddMemory -> addMemory(action.content)
                is GobleAppAction.AddReminder -> addReminder(action.title, action.minutes)
                GobleAppAction.CheckForUpdate -> checkForUpdate(silent = false)
                GobleAppAction.OpenCamera -> _uiActions.tryEmit(GobleUiAction.OpenCamera)
                GobleAppAction.OpenVoice -> _uiActions.tryEmit(GobleUiAction.OpenVoice)
            }
        }
        if (notify) {
            val summary = GobleAppController.describeActionsAr(actions)
            if (summary.isNotBlank()) _snackbar.value = summary
        }
    }

    // Send & SSE Stream
    fun sendPrompt(
        overrideText: String? = null,
        targetAssistantId: Long? = null,
        onSessionReady: ((Long) -> Unit)? = null,
        onVoiceReply: ((String) -> Unit)? = null,
        onVoiceSentence: ((text: String, isFirst: Boolean, isFinal: Boolean) -> Unit)? = null,
    ) {
        val text = (overrideText ?: _draftText.value).trim()
        val attachment = _pendingAttachment.value
        if (text.isEmpty() && attachment == null) return

        val prefs = preferences.value
        _lastSentPrompt.value = text
        if (overrideText == null) {
            _draftText.value = ""
            viewModelScope.launch { repository.preferencesRepository.saveDraft("") }
        }
        _pendingAttachment.value = null

        val routedAssistantId = targetAssistantId ?: _activeAssistantId.value
        if (targetAssistantId != null) {
            _activeAssistantId.value = targetAssistantId
            val targetName = assistants.value.firstOrNull { it.id == targetAssistantId }?.name
            if (!targetName.isNullOrBlank()) {
                _snackbar.value = "تم إرسال الرسالة إلى $targetName"
            }
        }

        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            val userContent = buildString {
                if (text.isNotEmpty()) append(text)
                if (attachment?.extractedText != null) {
                    if (isNotEmpty()) append("\n\n")
                    append(attachment.extractedText)
                }
            }.ifBlank { "حلل المرفق التالي." }

            val isTemp = _isTemporaryChat.value
            val sessionId = if (isTemp) {
                -1L
            } else {
                val existingId = _activeSessionId.value
                val existingSession = existingId?.let { repository.getSession(it) }
                // If user held Send to route to a DIFFERENT assistant, start a clean session for that assistant
                if (existingSession != null && (targetAssistantId == null || existingSession.assistantId == targetAssistantId)) {
                    existingSession.id
                } else {
                    val titlePrefix = if (routedAssistantId != null) {
                        val aName = assistants.value.firstOrNull { it.id == routedAssistantId }?.name
                        if (!aName.isNullOrBlank()) "$aName: " else ""
                    } else ""
                    val title = (titlePrefix + text.ifBlank { attachment?.fileName ?: "محادثة جديدة" }).take(48)
                    val newId = repository.createSession(title, _activeProjectId.value, routedAssistantId)
                    _activeSessionId.value = newId
                    newId
                }
            }
            onSessionReady?.invoke(sessionId)

            if (routedAssistantId != null && !isTemp && text.isNotBlank()) {
                repository.autoRememberForAssistant(routedAssistantId, text)
            }

            if (isTemp) {
                _temporaryMessages.value = _temporaryMessages.value + MessageEntity(
                    id = System.nanoTime(),
                    sessionId = -1L,
                    role = "user",
                    content = text.ifBlank { "مرفق: ${attachment?.fileName}" },
                    attachmentName = attachment?.fileName,
                    attachmentKind = attachment?.kind?.id,
                    attachmentPath = attachment?.localPath,
                )
            } else {
                repository.addMessage(
                    sessionId = sessionId,
                    role = "user",
                    content = text.ifBlank { "مرفق: ${attachment?.fileName}" },
                    attachmentName = attachment?.fileName,
                    attachmentKind = attachment?.kind?.id,
                    attachmentPath = attachment?.localPath,
                )
            }

            val localActions = GobleAppController.parseLocalIntents(text)
            if (localActions.isNotEmpty()) {
                executeAppActions(localActions, notify = true)
            }

            if (prefs.demoModeEnabled || !prefs.isServerConfigured) {
                if (!prefs.demoModeEnabled) {
                    _generationState.value = GenerationState.Error(
                        message = "الخادم لم يُجهّز بعد. افتح الإعدادات لإضافة رابط الخادم ورمز التفعيل.",
                        canRetry = true,
                    )
                    return@launch
                }
                // Clearly labeled temporary demo streaming response (no network call)
                _generationState.value = GenerationState.Connecting
                val demoBuf = StringBuilder()
                DemoReplyProvider.streamDemoReply(text, prefs.responseStyle.id).collect { delta ->
                    demoBuf.append(delta)
                    _generationState.value = GenerationState.Streaming(sessionId, demoBuf.toString())
                }
                val finalDemo = if (localActions.isNotEmpty()) {
                    "تم تنفيذ طلبك فوراً: ${GobleAppController.describeActionsAr(localActions)}."
                } else {
                    demoBuf.toString().trim()
                }
                if (finalDemo.isNotEmpty()) {
                    if (isTemp) {
                        _temporaryMessages.value = _temporaryMessages.value + MessageEntity(
                            id = System.nanoTime(),
                            sessionId = -1L,
                            role = "assistant",
                            content = finalDemo,
                        )
                    } else {
                        repository.addMessage(sessionId, "assistant", finalDemo)
                        ArtifactExtractor.extract(sessionId, finalDemo).forEach {
                            repository.saveArtifact(it)
                        }
                    }
                    if (onVoiceSentence != null) {
                        onVoiceSentence.invoke(finalDemo, true, true)
                    } else {
                        onVoiceReply?.invoke(finalDemo)
                    }
                }
                _generationState.value = GenerationState.Idle
                return@launch
            }

            val history = if (isTemp) _temporaryMessages.value else repository.getMessagesOnce(sessionId)
            val turns = history.mapIndexed { idx, m ->
                val isLastUser = idx == history.lastIndex && m.role == "user"
                ChatTurn(
                    role = if (m.role == "user") "user" else "model",
                    text = if (isLastUser) userContent else m.content,
                    imageBase64 = if (isLastUser) attachment?.imageBase64 else null,
                    imageMimeType = if (isLastUser && attachment?.imageBase64 != null) attachment.mimeType else null,
                )
            }

            executeStream(
                sessionId = sessionId,
                isTemp = isTemp,
                turns = turns,
                alreadyExecutedActions = localActions.toSet(),
                onVoiceReply = onVoiceReply,
                onVoiceSentence = onVoiceSentence,
            )
        }
    }

    private suspend fun executeStream(
        sessionId: Long,
        isTemp: Boolean,
        turns: List<ChatTurn>,
        alreadyExecutedActions: Set<GobleAppAction> = emptySet(),
        onVoiceReply: ((String) -> Unit)? = null,
        onVoiceSentence: ((text: String, isFirst: Boolean, isFinal: Boolean) -> Unit)? = null,
    ) {
        _generationState.value = GenerationState.Connecting
        val prefs = preferences.value
        val projectInst = _activeProjectId.value?.let { pid -> projects.value.firstOrNull { it.id == pid }?.instructions }
        val activeAssistant = _activeAssistantId.value?.let { aid ->
            assistants.value.firstOrNull { it.id == aid } ?: repository.getAssistantById(aid)
        }
        val sysInst = repository.buildSystemInstruction(
            baseStyle = prefs.responseStyle,
            memoryEnabled = prefs.memoryEnabled,
            projectInstructions = projectInst,
            assistantInstructions = activeAssistant?.instructions,
            assistant = activeAssistant,
        )

        val accumulated = StringBuilder()
        var spokenCursor = 0
        var sentFirstVoiceChunk = false
        var truncated = false

        repository.streamAssistantReply(sysInst, turns).collect { event ->
            when (event) {
                is StreamEvent.Delta -> {
                    accumulated.append(event.text)
                    val visibleCurrent = GobleAppController.stripActionTagsForDisplay(accumulated.toString())
                    _generationState.value = GenerationState.Streaming(sessionId, visibleCurrent)
                    if (onVoiceSentence != null && visibleCurrent.length - spokenCursor >= 18) {
                        val slice = visibleCurrent.substring(spokenCursor)
                        val boundaryIdx = slice.indexOfFirst { it == '.' || it == '؟' || it == '!' || it == '\n' }
                        if (boundaryIdx >= 0) {
                            val sentence = slice.substring(0, boundaryIdx + 1).trim()
                            spokenCursor += boundaryIdx + 1
                            if (sentence.isNotEmpty()) {
                                onVoiceSentence.invoke(sentence, !sentFirstVoiceChunk, false)
                                sentFirstVoiceChunk = true
                            }
                        }
                    }
                }
                is StreamEvent.QuotaUpdated -> {
                    repository.preferencesRepository.setRemainingQuota(event.remaining)
                }
                is StreamEvent.Completed -> {
                    truncated = event.truncated
                    if (event.remaining != null) {
                        repository.preferencesRepository.setRemainingQuota(event.remaining)
                    }
                    val (cleanFinal, tagActions) = GobleAppController.extractAndStripActionTags(accumulated.toString())
                    val newActions = tagActions.filterNot { it in alreadyExecutedActions }
                    if (newActions.isNotEmpty()) {
                        executeAppActions(newActions, notify = true)
                    }
                    val finalText = cleanFinal.ifBlank {
                        if (newActions.isNotEmpty()) "تم تنفيذ الأمر: ${GobleAppController.describeActionsAr(newActions)}" else ""
                    }
                    if (finalText.isNotEmpty()) {
                        if (isTemp) {
                            _temporaryMessages.value = _temporaryMessages.value + MessageEntity(
                                id = System.nanoTime(),
                                sessionId = -1L,
                                role = "assistant",
                                content = finalText,
                                isTruncated = truncated,
                            )
                        } else {
                            repository.addMessage(
                                sessionId = sessionId,
                                role = "assistant",
                                content = finalText,
                                isTruncated = truncated,
                            )
                            // Extract editable Artifacts from code/HTML/doc blocks
                            ArtifactExtractor.extract(sessionId, finalText).forEach {
                                repository.saveArtifact(it)
                            }
                        }
                        if (onVoiceSentence != null) {
                            val tail = if (spokenCursor < finalText.length) finalText.substring(spokenCursor).trim() else ""
                            onVoiceSentence.invoke(tail, !sentFirstVoiceChunk, true)
                        } else {
                            onVoiceReply?.invoke(finalText)
                        }
                    } else if (onVoiceSentence != null) {
                        onVoiceSentence.invoke("", !sentFirstVoiceChunk, true)
                    }
                    _generationState.value = GenerationState.Idle
                }
                is StreamEvent.Failed -> {
                    val partial = GobleAppController.stripActionTagsForDisplay(accumulated.toString()).trim()
                    if (partial.isNotEmpty() && !isTemp) {
                        repository.addMessage(sessionId, "assistant", partial, isTruncated = true)
                    }
                    _generationState.value = GenerationState.Error(event.message, canRetry = true)
                }
            }
        }
    }

    fun stopGeneration() {
        streamJob?.cancel()
        val current = _generationState.value
        if (current is GenerationState.Streaming && current.partialText.isNotBlank()) {
            val isTemp = _isTemporaryChat.value
            viewModelScope.launch {
                if (isTemp) {
                    _temporaryMessages.value = _temporaryMessages.value + MessageEntity(
                        id = System.nanoTime(),
                        sessionId = -1L,
                        role = "assistant",
                        content = current.partialText,
                        isTruncated = true,
                    )
                } else {
                    repository.addMessage(current.sessionId, "assistant", current.partialText, isTruncated = true)
                }
            }
        }
        _generationState.value = GenerationState.Idle
    }

    fun retryLastPrompt() {
        val last = _lastSentPrompt.value ?: return
        sendPrompt(overrideText = last)
    }

    fun continueTruncatedReply() {
        sendPrompt(overrideText = "أكمل من حيث توقفت بالضبط دون تكرار ما سبق.")
    }

    fun regenerateFromLastUser() {
        val messages = activeMessages.value
        val lastUserIdx = messages.indexOfLast { it.role == "user" }
        if (lastUserIdx == -1) return
        val lastUser = messages[lastUserIdx]
        val isTemp = _isTemporaryChat.value
        viewModelScope.launch {
            if (isTemp) {
                _temporaryMessages.value = _temporaryMessages.value.take(lastUserIdx + 1)
            } else {
                repository.deleteMessagesAfter(lastUser.sessionId, lastUser.id)
            }
            val turns = (if (isTemp) _temporaryMessages.value else repository.getMessagesOnce(lastUser.sessionId))
                .map { ChatTurn(if (it.role == "user") "user" else "model", it.content) }
            executeStream(lastUser.sessionId, isTemp, turns)
        }
    }

    fun editUserMessage(message: MessageEntity, newText: String) {
        val clean = newText.trim()
        if (clean.isEmpty()) return
        val isTemp = _isTemporaryChat.value
        viewModelScope.launch {
            if (isTemp) {
                val idx = _temporaryMessages.value.indexOfFirst { it.id == message.id }
                if (idx >= 0) {
                    _temporaryMessages.value = _temporaryMessages.value.take(idx) + message.copy(content = clean)
                }
            } else {
                repository.updateMessage(message.copy(content = clean))
                repository.deleteMessagesAfter(message.sessionId, message.id)
            }
            val turns = (if (isTemp) _temporaryMessages.value else repository.getMessagesOnce(message.sessionId))
                .map { ChatTurn(if (it.role == "user") "user" else "model", it.content) }
            executeStream(message.sessionId, isTemp, turns)
        }
    }

    fun toggleSaveMessage(msg: MessageEntity) = viewModelScope.launch {
        repository.updateMessage(msg.copy(isSaved = !msg.isSaved))
    }

    fun setMessageFeedback(msg: MessageEntity, feedback: Int) = viewModelScope.launch {
        val next = if (msg.feedback == feedback) 0 else feedback
        repository.updateMessage(msg.copy(feedback = next))
    }

    // Artifacts
    fun saveArtifactNewVersion(base: ArtifactEntity, newContent: String) = viewModelScope.launch {
        val versions = repository.getArtifactVersions(base.groupId)
        val nextVersion = (versions.maxOfOrNull { it.version } ?: base.version) + 1
        repository.saveArtifact(
            base.copy(
                id = 0,
                content = newContent,
                version = nextVersion,
                createdAt = System.currentTimeMillis(),
            )
        )
        _snackbar.value = "تم حفظ الإصدار $nextVersion"
    }

    fun createArtifact(title: String, kind: String, language: String, content: String) = viewModelScope.launch {
        repository.saveArtifact(
            ArtifactEntity(
                sessionId = _activeSessionId.value,
                title = title.trim().ifBlank { "مستند جديد" },
                kind = kind,
                language = language,
                content = content,
                version = 1,
                groupId = UUID.randomUUID().toString(),
            )
        )
    }

    fun deleteArtifactGroup(groupId: String) = viewModelScope.launch {
        repository.deleteArtifactGroup(groupId)
    }

    // Projects / Assistants / Memory / Reminders
    fun addProject(name: String, instructions: String) = viewModelScope.launch {
        if (name.isNotBlank()) repository.saveProject(name, instructions)
    }

    fun deleteProject(project: ProjectEntity) = viewModelScope.launch {
        if (_activeProjectId.value == project.id) _activeProjectId.value = null
        repository.deleteProject(project)
    }

    fun addAssistant(
        name: String,
        iconKey: String,
        instructions: String,
        avatarPath: String? = null,
    ) = viewModelScope.launch {
        if (assistants.value.size >= com.example.ui.components.MAX_CUSTOM_ASSISTANTS) {
            _snackbar.value = "يمكنك إنشاء 3 مساعدين كحد أقصى"
            return@launch
        }
        if (name.isNotBlank()) {
            repository.saveAssistant(name, iconKey, instructions, avatarPath)
            _snackbar.value = "تم إنشاء المساعد «${name.trim()}»"
        }
    }

    fun updateAssistant(
        assistant: AssistantEntity,
        name: String,
        iconKey: String,
        instructions: String,
        avatarPath: String?,
    ) = viewModelScope.launch {
        if (name.isNotBlank()) {
            repository.updateAssistant(
                assistant.copy(
                    name = name.trim(),
                    iconKey = iconKey,
                    instructions = instructions.trim(),
                    avatarPath = avatarPath,
                )
            )
            _snackbar.value = "تم تحديث المساعد «${name.trim()}»"
        }
    }

    fun deleteAssistant(assistant: AssistantEntity) = viewModelScope.launch {
        if (_activeAssistantId.value == assistant.id) _activeAssistantId.value = null
        repository.deleteAssistant(assistant)
        _snackbar.value = "تم حذف المساعد «${assistant.name}»"
    }

    fun addAssistantMemory(assistantId: Long, content: String) = viewModelScope.launch {
        if (content.isNotBlank()) {
            repository.addAssistantMemory(assistantId, content)
            _snackbar.value = "تمت الإضافة لذاكرة المساعد"
        }
    }

    fun updateAssistantMemory(memory: AssistantMemoryEntity, newContent: String) = viewModelScope.launch {
        if (newContent.isNotBlank()) repository.updateAssistantMemory(memory, newContent)
    }

    fun deleteAssistantMemory(memory: AssistantMemoryEntity) = viewModelScope.launch {
        repository.deleteAssistantMemory(memory)
    }

    fun clearAssistantMemories(assistantId: Long) = viewModelScope.launch {
        repository.clearAssistantMemories(assistantId)
        _snackbar.value = "تم مسح ذاكرة المساعد"
    }

    fun addMemory(content: String) = viewModelScope.launch {
        if (content.isNotBlank()) repository.addMemory(content)
    }

    fun updateMemory(memory: MemoryEntity, newContent: String) = viewModelScope.launch {
        if (newContent.isNotBlank()) repository.updateMemory(memory, newContent)
    }

    fun deleteMemory(memory: MemoryEntity) = viewModelScope.launch {
        repository.deleteMemory(memory)
    }

    fun addReminder(title: String, minutesFromNow: Int) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val triggerAt = System.currentTimeMillis() + minutesFromNow.coerceAtLeast(1) * 60_000L
        val id = repository.addReminder(title, triggerAt)
        ReminderScheduler.schedule(getApplication(), id, title.trim(), triggerAt)
        _snackbar.value = "تم ضبط التذكير محلياً بعد $minutesFromNow دقيقة"
    }

    fun toggleReminder(reminder: ReminderEntity) = viewModelScope.launch {
        repository.toggleReminderDone(reminder)
        if (!reminder.isDone) ReminderScheduler.cancel(getApplication(), reminder.id)
    }

    fun deleteReminder(reminder: ReminderEntity) = viewModelScope.launch {
        ReminderScheduler.cancel(getApplication(), reminder.id)
        repository.deleteReminder(reminder)
    }

    // Phase 9: Spreadsheet Local Analysis
    fun analyzeSpreadsheetUri(uri: Uri) = viewModelScope.launch {
        val name = AttachmentProcessor.queryFileName(getApplication(), uri) ?: "sheet.csv"
        SpreadsheetAnalyzer.analyzeUri(getApplication(), uri, name)
            .onSuccess { _spreadsheetAnalysis.value = it }
            .onFailure { _snackbar.value = it.message ?: "تعذر تحليل الملف" }
    }

    // Phase 9: Deep Research (explicit plan + approval + bounded step count!)
    fun buildResearchPlan(topic: String, maxSteps: Int) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        val bounded = maxSteps.coerceIn(2, 5)
        val template = listOf(
            "تعريف شامل وحدود موضوع: $clean",
            "أهم الحقائق والأرقام والمقارنات الأساسية حول $clean",
            "التحديات والمخاطر والآراء المختلفة حول $clean",
            "أمثلة وتطبيقات عملية متعلقة بـ $clean",
            "خلاصة تنفيذية وتوصيات واضحة حول $clean",
        ).take(bounded)
        _researchPlan.value = template.mapIndexed { i, q -> ResearchStep(i + 1, q, false) }
        _researchReport.value = ""
    }

    fun approveAndRunResearch(topic: String) {
        if (!preferences.value.isServerConfigured) {
            _snackbar.value = "الخادم لم يُجهّز بعد"
            return
        }
        val plan = _researchPlan.value
        if (plan.isEmpty()) return
        viewModelScope.launch {
            _isRunningResearch.value = true
            val reportBuilder = StringBuilder("# تقرير بحث: $topic\n\n")
            for (step in plan) {
                val sys = "أنت باحث موضوعي صادق. أجب بالعربية بوضوح، ولا تختلق مصادر أو روابط أبداً."
                val stepText = StringBuilder()
                repository.streamAssistantReply(
                    systemInstruction = sys,
                    turns = listOf(ChatTurn("user", step.question)),
                    overrideWebSearch = preferences.value.webSearchEnabled,
                ).collect { ev ->
                    if (ev is StreamEvent.Delta) stepText.append(ev.text)
                }
                reportBuilder.append("## ${step.index}. ${step.question}\n")
                reportBuilder.append(stepText.toString().trim()).append("\n\n")
                _researchReport.value = reportBuilder.toString()
                _researchPlan.value = _researchPlan.value.map {
                    if (it.index == step.index) it.copy(completed = true) else it
                }
            }
            _isRunningResearch.value = false
        }
    }

    // Export & Clear
    suspend fun buildAllDataJson(): String = repository.exportAllAsJson()

    fun clearAllData() = viewModelScope.launch {
        stopGeneration()
        _activeSessionId.value = null
        _temporaryMessages.value = emptyList()
        repository.clearAllLocalData()
        _snackbar.value = "تم مسح جميع البيانات المحلية"
    }

    override fun onCleared() {
        super.onCleared()
        networkCallback?.let { cb ->
            runCatching {
                val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                cm?.unregisterNetworkCallback(cb)
            }
        }
        speechManager.release()
    }

    class Factory(
        private val application: Application,
        private val repository: GobleRepository,
        private val speechManager: GobleSpeechManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GobleViewModel(application, repository, speechManager) as T
        }
    }
}
