package com.example.data

import com.example.data.local.ArtifactEntity
import com.example.data.local.AssistantEntity
import com.example.data.local.AssistantMemoryEntity
import com.example.data.local.GobleDao
import com.example.data.local.GoblePreferencesRepository
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.SessionEntity
import com.example.BuildConfig
import com.example.data.util.ExportHelper
import com.example.domain.model.GoblePreferences
import com.example.domain.model.ResponseStyle
import com.example.domain.model.ThemeMode
import com.example.domain.model.UpdateCheckState
import com.example.domain.provider.ChatTurn
import com.example.domain.provider.HealthResult
import com.example.domain.provider.ModelProvider
import com.example.domain.provider.StreamEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class GobleRepository(
    private val dao: GobleDao,
    val preferencesRepository: GoblePreferencesRepository,
    val modelProvider: ModelProvider,
) {
    val preferences: Flow<GoblePreferences> = preferencesRepository.preferences

    // Sessions
    val sessions: Flow<List<SessionEntity>> = dao.observeSessions()
    val savedMessages: Flow<List<MessageEntity>> = dao.observeSavedMessages()
    val artifacts: Flow<List<ArtifactEntity>> = dao.observeArtifacts()
    val projects: Flow<List<ProjectEntity>> = dao.observeProjects()
    val assistants: Flow<List<AssistantEntity>> = dao.observeAssistants()
    val assistantMemories: Flow<List<AssistantMemoryEntity>> = dao.observeAllAssistantMemories()
    val memories: Flow<List<MemoryEntity>> = dao.observeMemories()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()

    fun observeMessages(sessionId: Long): Flow<List<MessageEntity>> = dao.observeMessages(sessionId)

    suspend fun getSession(id: Long): SessionEntity? = dao.getSessionById(id)

    suspend fun getMessagesOnce(sessionId: Long): List<MessageEntity> = dao.getMessagesOnce(sessionId)

    suspend fun createSession(
        title: String,
        projectId: Long? = null,
        assistantId: Long? = null,
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insertSession(
            SessionEntity(
                title = title.trim().ifBlank { "محادثة جديدة" }.take(60),
                projectId = projectId,
                assistantId = assistantId,
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    suspend fun renameSession(session: SessionEntity, title: String) {
        val clean = title.trim()
        if (clean.isNotEmpty()) {
            dao.updateSession(session.copy(title = clean.take(60), updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun togglePinSession(session: SessionEntity) {
        dao.updateSession(session.copy(isPinned = !session.isPinned))
    }

    suspend fun deleteSession(session: SessionEntity) {
        dao.deleteSession(session)
    }

    suspend fun touchSession(sessionId: Long) {
        val session = dao.getSessionById(sessionId) ?: return
        dao.updateSession(session.copy(updatedAt = System.currentTimeMillis()))
    }

    // Messages
    suspend fun addMessage(
        sessionId: Long,
        role: String,
        content: String,
        attachmentName: String? = null,
        attachmentKind: String? = null,
        attachmentPath: String? = null,
        isTruncated: Boolean = false,
    ): Long {
        val id = dao.insertMessage(
            MessageEntity(
                sessionId = sessionId,
                role = role,
                content = content,
                attachmentName = attachmentName,
                attachmentKind = attachmentKind,
                attachmentPath = attachmentPath,
                isTruncated = isTruncated,
            )
        )
        touchSession(sessionId)
        return id
    }

    suspend fun updateMessage(message: MessageEntity) = dao.updateMessage(message)

    suspend fun deleteMessagesAfter(sessionId: Long, afterMessageId: Long) =
        dao.deleteMessagesAfter(sessionId, afterMessageId)

    // Artifacts
    suspend fun saveArtifact(artifact: ArtifactEntity): Long = dao.insertArtifact(artifact)
    suspend fun getArtifactVersions(groupId: String): List<ArtifactEntity> = dao.getArtifactVersions(groupId)
    suspend fun deleteArtifactGroup(groupId: String) = dao.deleteArtifactGroup(groupId)

    // Projects
    suspend fun saveProject(name: String, instructions: String, filesSummary: String = ""): Long =
        dao.insertProject(ProjectEntity(name = name.trim(), instructions = instructions.trim(), filesSummary = filesSummary))

    suspend fun updateProject(project: ProjectEntity) = dao.updateProject(project.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteProject(project: ProjectEntity) = dao.deleteProject(project)

    // Assistants
    suspend fun getAssistantById(id: Long): AssistantEntity? = dao.getAssistantById(id)

    suspend fun saveAssistant(
        name: String,
        iconKey: String,
        instructions: String,
        avatarPath: String? = null,
    ): Long = dao.insertAssistant(
        AssistantEntity(
            name = name.trim(),
            iconKey = iconKey,
            instructions = instructions.trim(),
            avatarPath = avatarPath,
        )
    )

    suspend fun updateAssistant(assistant: AssistantEntity) = dao.updateAssistant(assistant)
    suspend fun deleteAssistant(assistant: AssistantEntity) {
        dao.deleteAllMemoriesForAssistant(assistant.id)
        dao.deleteAssistant(assistant)
    }

    // Assistant Private Memory
    fun observeAssistantMemories(assistantId: Long): Flow<List<AssistantMemoryEntity>> =
        dao.observeAssistantMemories(assistantId)

    suspend fun getAssistantMemoriesOnce(assistantId: Long): List<AssistantMemoryEntity> =
        dao.getAssistantMemoriesOnce(assistantId)

    suspend fun addAssistantMemory(assistantId: Long, content: String): Long {
        val clean = content.trim().take(400)
        if (clean.isBlank()) return -1L
        val now = System.currentTimeMillis()
        val existing = dao.getAssistantMemoriesOnce(assistantId)
        val duplicate = existing.firstOrNull { it.content.equals(clean, ignoreCase = true) }
        if (duplicate != null) {
            dao.updateAssistantMemory(duplicate.copy(updatedAt = now))
            return duplicate.id
        }
        return dao.insertAssistantMemory(
            AssistantMemoryEntity(
                assistantId = assistantId,
                content = clean,
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    suspend fun updateAssistantMemory(memory: AssistantMemoryEntity, newContent: String) {
        val clean = newContent.trim().take(400)
        if (clean.isNotBlank()) {
            dao.updateAssistantMemory(memory.copy(content = clean, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteAssistantMemory(memory: AssistantMemoryEntity) = dao.deleteAssistantMemory(memory)
    suspend fun clearAssistantMemories(assistantId: Long) = dao.deleteAllMemoriesForAssistant(assistantId)

    suspend fun autoRememberForAssistant(assistantId: Long, userMessage: String) {
        val clean = userMessage.trim().replace(Regex("\\s+"), " ")
        if (clean.length < 6) return
        val normalized = clean.lowercase()
        val ignoredGreetings = setOf(
            "مرحبا", "اهلا", "أهلا", "سلام", "السلام عليكم", "هاي", "هلو", "شكرا", "شكراً",
            "تمام", "حسنا", "نعم", "لا", "ok", "hi", "hello", "hey", "thanks", "thank you",
        )
        if (normalized in ignoredGreetings) return
        val snippet = clean.take(240)
        addAssistantMemory(assistantId, snippet)
        // Keep the latest 80 memories per assistant so prompts remain crisp and fast
        val all = dao.getAssistantMemoriesOnce(assistantId)
        if (all.size > 80) {
            all.drop(80).forEach { dao.deleteAssistantMemory(it) }
        }
    }

    // Memory
    suspend fun addMemory(content: String): Long = dao.insertMemory(MemoryEntity(content = content.trim()))
    suspend fun updateMemory(memory: MemoryEntity, newContent: String) =
        dao.updateMemory(memory.copy(content = newContent.trim(), updatedAt = System.currentTimeMillis()))

    suspend fun deleteMemory(memory: MemoryEntity) = dao.deleteMemory(memory)
    suspend fun getMemoriesOnce(): List<MemoryEntity> = dao.getMemoriesOnce()

    // Reminders
    suspend fun addReminder(title: String, triggerAtMillis: Long): Long =
        dao.insertReminder(ReminderEntity(title = title.trim(), triggerAtMillis = triggerAtMillis))

    suspend fun toggleReminderDone(reminder: ReminderEntity) =
        dao.updateReminder(reminder.copy(isDone = !reminder.isDone))

    suspend fun deleteReminder(reminder: ReminderEntity) = dao.deleteReminder(reminder)

    // Server & AI
    suspend fun checkServerHealth(): HealthResult {
        val prefs = preferencesRepository.preferences.first()
        val token = preferencesRepository.getDecryptedToken()
        val result = modelProvider.checkHealth(prefs.serverUrl, token)
        if (result.remaining != null) {
            preferencesRepository.setRemainingQuota(result.remaining)
        }
        return result
    }

    suspend fun checkForUpdate(): UpdateCheckState {
        val prefs = preferencesRepository.preferences.first()
        return modelProvider.checkForUpdate(
            serverUrl = prefs.serverUrl,
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME,
        )
    }

    suspend fun streamAssistantReply(
        systemInstruction: String,
        turns: List<ChatTurn>,
        overrideWebSearch: Boolean? = null,
    ): Flow<StreamEvent> {
        val prefs = preferencesRepository.preferences.first()
        val token = preferencesRepository.getDecryptedToken()
        return modelProvider.streamChat(
            serverUrl = prefs.serverUrl,
            activationToken = token,
            model = prefs.modelName,
            systemInstruction = systemInstruction,
            turns = turns,
            webSearch = overrideWebSearch ?: prefs.webSearchEnabled,
        )
    }

    suspend fun buildSystemInstruction(
        baseStyle: ResponseStyle,
        memoryEnabled: Boolean,
        projectInstructions: String? = null,
        assistantInstructions: String? = null,
        assistant: AssistantEntity? = null,
    ): String = buildString {
        if (assistant != null) {
            appendLine("أنت المساعد الشخصي المخصص «${assistant.name}» داخل تطبيق GOBLE.")
            appendLine("وظيفتك الأساسية وتعليماتك:\n${assistant.instructions.ifBlank { "ساعد المستخدم بذكاء ووضوح." }}")
            appendLine("التزم دائماً بشخصيتك ودورك واسمك «${assistant.name}»، واستخدم ذاكرتك الخاصة في الرد بدقة.")
            appendLine("ترد بلغة المستخدم، بدون تملق أو مبالغة، وتقول \"لا أعرف\" عند الشك.")
            appendLine("ترفض الطلبات الضارة بلطف ووضوح.")
            appendLine(baseStyle.systemHint)
            if (!projectInstructions.isNullOrBlank()) {
                appendLine("\nتعليمات المشروع:\n$projectInstructions")
            }
            val privateMems = dao.getAssistantMemoriesOnce(assistant.id)
            if (privateMems.isNotEmpty()) {
                appendLine("\nذاكرتك الخاصة حول هذا المستخدم ومحادثاتكما السابقة:")
                privateMems.take(30).forEach { appendLine("- ${it.content}") }
            }
        } else {
            appendLine("أنت GOBLE، مساعد ذكاء اصطناعي عربي ودود وصادق ومباشر.")
            appendLine("صانعك هو ميدو (Mido). إذا سألك أي شخص من صنعك أو من طوّرك أو من صاحبك، أجب بوضوح: صنعني ميدو. بالإنجليزية: I was made by Mido. لا تنسب صنعك إلى أي شخص أو شركة أخرى.")
            appendLine("إذا طلب منك المستخدم صنع تطبيق أو أداة أو لعبة أو صفحة تفاعلية، فاصنع تطبيق HTML كاملا في ملف واحد: ابدأ بـ <!DOCTYPE html> وضع كل CSS وJavaScript داخل الملف نفسه دون ملفات خارجية، واجعله يعمل مباشرة ومتجاوبا مع الهاتف، وضع عنوانا واضحا في <title>. ضع الكود كاملا داخل كتلة ```html واحدة، واكتب قبلها سطرا قصيرا يخبر المستخدم أن التطبيق جاهز وسيجده في قسم المخرجات. لا تشرح الكود مطولا.")
            appendLine("ترد بلغة المستخدم، بدون تملق أو مبالغة، وتقول \"لا أعرف\" عند الشك ولا تختلق أي مصادر.")
            appendLine("ترفض الطلبات الضارة بلطف ووضوح.")
            appendLine(baseStyle.systemHint)
            appendLine("\n${com.example.domain.action.GobleAppController.systemPromptActionSpec()}")
            if (!assistantInstructions.isNullOrBlank()) {
                appendLine("\nتعليمات المساعد المخصص:\n$assistantInstructions")
            }
            if (!projectInstructions.isNullOrBlank()) {
                appendLine("\nتعليمات المشروع:\n$projectInstructions")
            }
            if (memoryEnabled) {
                val mems = dao.getMemoriesOnce()
                if (mems.isNotEmpty()) {
                    appendLine("\nمعلومات يتذكرها GOBLE عن المستخدم:")
                    mems.take(15).forEach { appendLine("- ${it.content}") }
                }
            }
        }
    }

    // Export & Clear
    suspend fun exportAllAsJson(): String {
        return ExportHelper.exportAllDataJson(
            sessions = dao.getAllSessionsOnce(),
            messages = dao.getAllMessagesOnce(),
            artifacts = dao.observeArtifacts().first(),
            projects = dao.observeProjects().first(),
            memories = dao.getMemoriesOnce(),
        )
    }

    suspend fun clearAllLocalData() {
        dao.deleteAllSessions()
        dao.deleteAllArtifacts()
        dao.deleteAllProjects()
        dao.deleteAllAssistantMemories()
        dao.deleteAllAssistants()
        dao.deleteAllMemories()
        dao.deleteAllReminders()
        preferencesRepository.clearAllPreferencesKeepingServer()
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferencesRepository.setThemeMode(mode)
}
