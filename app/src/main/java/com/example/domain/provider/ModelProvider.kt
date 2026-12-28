package com.example.domain.provider

import com.example.domain.model.ServerStatus
import com.example.domain.model.UpdateCheckState
import kotlinx.coroutines.flow.Flow

data class ChatTurn(
    val role: String, // "user" | "model"
    val text: String,
    val imageBase64: String? = null,
    val imageMimeType: String? = null,
)

data class HealthResult(
    val status: ServerStatus,
    val model: String? = null,
    val dailyLimit: Int? = null,
    val remaining: Int? = null,
    val message: String? = null,
)

sealed interface StreamEvent {
    data class Delta(val text: String) : StreamEvent
    data class QuotaUpdated(val remaining: Int) : StreamEvent
    data class Completed(val truncated: Boolean, val remaining: Int?) : StreamEvent
    data class Failed(val message: String, val serverNotConfigured: Boolean = false) : StreamEvent
}

interface ModelProvider {
    suspend fun checkHealth(serverUrl: String, activationToken: String): HealthResult

    suspend fun checkForUpdate(
        serverUrl: String,
        currentVersionCode: Int,
        currentVersionName: String,
    ): UpdateCheckState

    fun streamChat(
        serverUrl: String,
        activationToken: String,
        model: String,
        systemInstruction: String,
        turns: List<ChatTurn>,
        webSearch: Boolean = false,
        maxOutputTokens: Int = 4096,
    ): Flow<StreamEvent>
}
