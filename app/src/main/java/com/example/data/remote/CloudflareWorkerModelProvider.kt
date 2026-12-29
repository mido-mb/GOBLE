package com.example.data.remote
import com.example.extra.offlineStream

import com.example.domain.model.AppUpdateInfo
import com.example.domain.model.ServerStatus
import com.example.domain.model.UpdateCheckState
import com.example.domain.provider.ChatTurn
import com.example.domain.provider.HealthResult
import com.example.domain.provider.ModelProvider
import com.example.domain.provider.StreamEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/**
 * OkHttp + SSE implementation communicating exclusively with the user's Cloudflare Worker.
 * Never embeds any API key and never logs tokens or message contents.
 */
class CloudflareWorkerModelProvider : ModelProvider {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun checkHealth(serverUrl: String, activationToken: String): HealthResult =
        withContext(Dispatchers.IO) {
            val cleanUrl = serverUrl.trim().trimEnd('/')
            if (cleanUrl.isEmpty()) {
                return@withContext HealthResult(
                    status = ServerStatus.NOT_CONFIGURED,
                    message = "الخادم لم يُجهّز بعد",
                )
            }
            if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
                return@withContext HealthResult(
                    status = ServerStatus.UNREACHABLE,
                    message = "الرابط يجب أن يبدأ بـ https://",
                )
            }

            val req = Request.Builder()
                .url("$cleanUrl/health")
                .addHeader("Authorization", "Bearer ${activationToken.trim()}")
                .get()
                .build()

            runCatching {
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext if (resp.code == 401) {
                            HealthResult(ServerStatus.UNAUTHORIZED, message = "تعذر الاتصال بالخادم")
                        } else {
                            HealthResult(ServerStatus.UNREACHABLE, message = "استجاب الخادم برمز ${resp.code}")
                        }
                    }
                    val json = JSONObject(bodyStr.ifBlank { "{}" })
                    val hasKey = json.optBoolean("hasKey", false)
                    val hasTokens = json.optBoolean("hasTokens", false)
                    val model = json.optString("model").ifBlank { null }
                    val dailyLimit = if (json.has("dailyLimit")) json.optInt("dailyLimit") else null
                    val remaining = if (json.has("remaining")) json.optInt("remaining") else null
                    val status = when {
                        !hasKey -> ServerStatus.KEY_MISSING
                        !hasTokens -> ServerStatus.UNAUTHORIZED
                        remaining == null -> ServerStatus.UNAUTHORIZED
                        else -> ServerStatus.ONLINE
                    }
                    HealthResult(
                        status = status,
                        model = model,
                        dailyLimit = dailyLimit,
                        remaining = remaining,
                        message = json.optString("message").ifBlank { null },
                    )
                }
            }.getOrElse {
                HealthResult(
                    status = ServerStatus.UNREACHABLE,
                    message = "تعذر الوصول إلى الخادم. تأكد من الرابط واتصال الإنترنت.",
                )
            }
        }

    override suspend fun checkForUpdate(
        serverUrl: String,
        currentVersionCode: Int,
        currentVersionName: String,
    ): UpdateCheckState = withContext(Dispatchers.IO) {
        val cleanUrl = serverUrl.trim().trimEnd('/')
        if (cleanUrl.isEmpty()) {
            return@withContext UpdateCheckState.NotConfigured
        }
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
            return@withContext UpdateCheckState.Error("رابط الخادم غير صالح للتحقق من التحديثات")
        }
        val req = Request.Builder()
            .url("$cleanUrl/version")
            .get()
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext UpdateCheckState.Error("تعذر التحقق من التحديثات (HTTP ${resp.code})")
                }
                val bodyStr = resp.body?.string().orEmpty()
                val json = JSONObject(bodyStr.ifBlank { "{}" })
                val latestCode = json.optInt("latestVersionCode", 0)
                val minCode = json.optInt("minVersionCode", 0)
                val latestName = json.optString("latestVersionName").ifBlank { "$latestCode" }
                val updateUrl = json.optString("updateUrl").trim()
                val releaseNotes = json.optString("releaseNotes").trim()

                val info = AppUpdateInfo(
                    latestVersionCode = latestCode,
                    latestVersionName = latestName,
                    minVersionCode = minCode,
                    updateUrl = updateUrl,
                    releaseNotes = releaseNotes,
                    currentVersionCode = currentVersionCode,
                    currentVersionName = currentVersionName,
                )
                if (info.isUpdateAvailable) {
                    UpdateCheckState.UpdateAvailable(info)
                } else {
                    UpdateCheckState.UpToDate(currentVersionName)
                }
            }
        }.getOrElse {
            UpdateCheckState.Error("تعذر الوصول للخادم للتحقق من التحديثات")
        }
    }

    override fun streamChat(
        serverUrl: String,
        activationToken: String,
        model: String,
        systemInstruction: String,
        turns: List<ChatTurn>,
        webSearch: Boolean,
        maxOutputTokens: Int,
    ): Flow<StreamEvent> = callbackFlow {
        if (model == "goble-offline") { offlineStream(turns).collect { trySend(it) }; close(); return@callbackFlow }
        val cleanUrl = serverUrl.trim().trimEnd('/')
        if (cleanUrl.isEmpty()) {
            trySend(StreamEvent.Failed("الخادم لم يُجهّز بعد", serverNotConfigured = true))
            close()
            return@callbackFlow
        }

        val contentsArray = JSONArray()
        turns.forEach { turn ->
            val parts = JSONArray()
            if (turn.imageBase64 != null && turn.imageMimeType != null) {
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", turn.imageMimeType)
                            .put("data", turn.imageBase64),
                    )
                )
            }
            if (turn.text.isNotEmpty() || parts.length() == 0) {
                parts.put(JSONObject().put("text", turn.text))
            }
            contentsArray.put(
                JSONObject()
                    .put("role", turn.role)
                    .put("parts", parts),
            )
        }

        val payload = JSONObject()
            .put("model", model.trim().ifBlank { "gemini-2.5-flash" })
            .put("systemInstruction", systemInstruction)
            .put("contents", contentsArray)
            .put("webSearch", webSearch)
            .put("maxOutputTokens", maxOutputTokens)

        val request = Request.Builder()
            .url("$cleanUrl/v1/chat/stream")
            .addHeader("Authorization", "Bearer ${activationToken.trim()}")
            .addHeader("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        val call: Call = client.newCall(request)
        var completed = false

        try {
            call.execute().use { response ->
                val remainingHeader = response.header("X-Remaining-Quota")?.toIntOrNull()
                if (remainingHeader != null) {
                    trySend(StreamEvent.QuotaUpdated(remainingHeader))
                }

                if (!response.isSuccessful) {
                    val errText = response.body?.string().orEmpty()
                    val parsedMsg = runCatching {
                        JSONObject(errText).optString("message").ifBlank { null }
                    }.getOrNull()
                    val friendly = when (response.code) {
                        503 -> parsedMsg ?: "الخادم لم يُجهّز بعد"
                        401 -> parsedMsg ?: "تعذر الاتصال بالخادم. أعد المحاولة لاحقاً."
                        429 -> parsedMsg ?: "وصلت للحد اليومي للطلبات. حاول غداً."
                        else -> parsedMsg ?: "حدث خطأ من الخادم (HTTP ${response.code})."
                    }
                    trySend(StreamEvent.Failed(friendly, serverNotConfigured = response.code == 503))
                    completed = true
                    return@use
                }

                val source = response.body?.source()
                if (source == null) {
                    trySend(StreamEvent.Failed("لم يصل رد من الخادم."))
                    completed = true
                    return@use
                }

                var truncated = false
                val sourcesCollected = linkedSetOf<String>()

                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val dataStr = line.removePrefix("data:").trim()
                    if (dataStr.isEmpty() || dataStr == "[DONE]") continue

                    val chunk = runCatching { JSONObject(dataStr) }.getOrNull() ?: continue
                    val candidates = chunk.optJSONArray("candidates") ?: continue
                    if (candidates.length() == 0) continue
                    val cand = candidates.optJSONObject(0) ?: continue

                    val finishReason = cand.optString("finishReason")
                    if (finishReason == "MAX_TOKENS") truncated = true

                    val parts = cand.optJSONObject("content")?.optJSONArray("parts")
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            val t = parts.optJSONObject(i)?.optString("text").orEmpty()
                            if (t.isNotEmpty()) {
                                trySend(StreamEvent.Delta(t))
                            }
                        }
                    }

                    // Capture real grounding sources when web search returns them
                    val groundingChunks = cand.optJSONObject("groundingMetadata")
                        ?.optJSONArray("groundingChunks")
                    if (groundingChunks != null) {
                        for (i in 0 until groundingChunks.length()) {
                            val web = groundingChunks.optJSONObject(i)?.optJSONObject("web")
                            val uri = web?.optString("uri").orEmpty()
                            val title = web?.optString("title").orEmpty().ifBlank { uri }
                            if (uri.startsWith("http")) {
                                sourcesCollected.add("- [$title]($uri)")
                            }
                        }
                    }
                }

                if (sourcesCollected.isNotEmpty()) {
                    trySend(StreamEvent.Delta("\n\n**المصادر:**\n" + sourcesCollected.joinToString("\n")))
                }
                trySend(StreamEvent.Completed(truncated = truncated, remaining = remainingHeader))
                completed = true
            }
        } catch (e: SocketTimeoutException) {
            if (!call.isCanceled()) {
                trySend(StreamEvent.Failed("انتهت مهلة الاتصال بالخادم. أعد المحاولة."))
            }
        } catch (e: IOException) {
            if (!call.isCanceled()) {
                trySend(StreamEvent.Failed("انقطع الاتصال بالخادم. تحقق من الإنترنت وأعد المحاولة."))
            }
        } catch (e: Exception) {
            if (!call.isCanceled() && !completed) {
                trySend(StreamEvent.Failed(e.localizedMessage ?: "حدث خطأ غير متوقع."))
            }
        } finally {
            close()
        }

        awaitClose {
            call.cancel()
        }
    }.flowOn(Dispatchers.IO)
}
