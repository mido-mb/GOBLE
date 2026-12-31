package com.example.extra // patch_v142

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.example.data.local.GoblePreferencesRepository
import com.example.domain.provider.ChatTurn
import com.example.domain.provider.StreamEvent
import com.example.domain.model.MotionMode
import com.example.ui.theme.LocalGobleColors
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import org.json.JSONArray
import org.json.JSONObject

// GOBLE 1.4 additions by Mido: GOBLE OFFLINE, Google sync, HTML -> APK.
object GobleExtraConfig {
    // Web OAuth client ID (public identifier, not a secret). Replaced by patch script if needed.
    const val GOOGLE_WEB_CLIENT_ID = "623451271808-up9ai6581u51hjsgtl18onck6pe9bna4.apps.googleusercontent.com"
    const val WORKER = "https://goble.mido11mb.workers.dev"
    const val OFFLINE_MODEL_ID = "goble-offline"
    const val MODEL_NAME = "Qwen2.5-1.5B-Instruct Q4_K_M (GGUF)"
    const val MODEL_URL = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf"
const val MODEL_SIZE = 1117320736L
const val FAST_MODEL_NAME = "Qwen2.5-0.5B-Instruct Q4_K_M (GGUF)"
const val FAST_MODEL_URL = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf"
const val FAST_MODEL_SIZE = 491400032L
}

data class OfflineState(val ready: Boolean = false, val downloading: Boolean = false, val progress: Float = 0f, val downloadedBytes: Long = 0, val message: String = "", val fastReady: Boolean = false, val qualityReady: Boolean = false, val fastSelected: Boolean = true)

object OfflineModelManager {
val state = MutableStateFlow(OfflineState())
private var job: Job? = null
private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
@Volatile var modelFile: File? = null
@Volatile private var preloadedPath: String = ""
fun fastSelected(context: Context): Boolean = context.getSharedPreferences("goble_extra", Context.MODE_PRIVATE).getBoolean("offline_fast", true)
fun setFast(context: Context, fast: Boolean) { context.getSharedPreferences("goble_extra", Context.MODE_PRIVATE).edit().putBoolean("offline_fast", fast).apply(); init(context) }
private fun dir(context: Context) = File(context.filesDir, "models").apply { mkdirs() }
fun fastFile(context: Context) = File(dir(context), "qwen2.5-0.5b-instruct-q4_k_m.gguf")
fun qualityFile(context: Context) = File(dir(context), "qwen2.5-1.5b-instruct-q4_k_m.gguf")
private fun readyFile(f: File, size: Long) = f.exists() && f.length() >= size - 1024
fun init(context: Context) {
val fast = fastFile(context); val quality = qualityFile(context)
val fastReady = readyFile(fast, GobleExtraConfig.FAST_MODEL_SIZE)
val qualityReady = readyFile(quality, GobleExtraConfig.MODEL_SIZE)
val selFast = fastSelected(context)
modelFile = when { selFast && fastReady -> fast; !selFast && qualityReady -> quality; fastReady -> fast; qualityReady -> quality; selFast -> fast; else -> quality }
val ready = fastReady || qualityReady
val part = File(modelFile!!.parentFile, modelFile!!.name + ".part")
if (!state.value.downloading) state.value = OfflineState(ready = ready, downloadedBytes = if (part.exists()) part.length() else 0, message = when { ready && selFast && !fastReady -> "النموذج الكبير جاهز. نزّل النموذج السريع (0.49GB) لردود أسرع بكثير."; ready -> "النموذج جاهز على الجهاز."; else -> "" }, fastReady = fastReady, qualityReady = qualityReady, fastSelected = selFast)
if (ready) preload(context)
}
fun isReady(): Boolean = state.value.ready
fun preload(context: Context) {
val f = modelFile ?: return
if (!f.exists() || preloadedPath == f.absolutePath || !LlamaBridge.loaded) return
preloadedPath = f.absolutePath
scope.launch { delay(150); try { LlamaBridge.nativePreload(f.absolutePath) } catch (e: Throwable) { preloadedPath = "" } }
}
fun download(context: Context, fast: Boolean = fastSelected(context)) {
if (state.value.downloading) return
context.getSharedPreferences("goble_extra", Context.MODE_PRIVATE).edit().putBoolean("offline_fast", fast).apply()
val target = if (fast) fastFile(context) else qualityFile(context)
val url = if (fast) GobleExtraConfig.FAST_MODEL_URL else GobleExtraConfig.MODEL_URL
val size = if (fast) GobleExtraConfig.FAST_MODEL_SIZE else GobleExtraConfig.MODEL_SIZE
if (readyFile(target, size)) { init(context); return }
job = scope.launch {
try {
target.parentFile?.mkdirs()
val part = File(target.parentFile, target.name + ".part")
var existing = if (part.exists()) part.length() else 0L
val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 30000; readTimeout = 60000; instanceFollowRedirects = true; if (existing > 0) setRequestProperty("Range", "bytes=$existing-") }
conn.connect()
if (conn.responseCode == 200) existing = 0L else if (conn.responseCode != 206) throw Exception("HTTP " + conn.responseCode)
state.value = state.value.copy(downloading = true, message = "جارٍ التنزيل…")
var done = existing; var lastUi = 0L
conn.inputStream.use { input -> FileOutputStream(part, existing > 0).use { out -> val buf = ByteArray(256 * 1024); while (true) { if (!isActive) { state.value = state.value.copy(downloading = false, message = "تم الإيقاف — يمكن الاستئناف لاحقًا"); return@launch }; val n = input.read(buf); if (n < 0) break; out.write(buf, 0, n); done += n; val now = System.currentTimeMillis(); if (now - lastUi > 400) { lastUi = now; state.value = state.value.copy(downloading = true, progress = done.toFloat() / size.toFloat(), downloadedBytes = done) } } } }
if (part.length() < size - 1024) throw Exception("اكتمل الاتصال قبل انتهاء التنزيل")
if (target.exists()) target.delete()
if (!part.renameTo(target)) { part.copyTo(target, true); part.delete() }
preloadedPath = ""; init(context); preload(context)
state.value = state.value.copy(downloading = false, progress = 1f, message = "النموذج جاهز — اختر GOBLE OFFLINE من قائمة النماذج")
} catch (e: Exception) { state.value = state.value.copy(downloading = false, message = "خطأ: " + (e.message ?: e.toString())) }
}
}
fun cancel() { job?.cancel() }
fun delete(context: Context) { cancel(); fastFile(context).delete(); qualityFile(context).delete(); File(dir(context), fastFile(context).name + ".part").delete(); File(dir(context), qualityFile(context).name + ".part").delete(); preloadedPath = ""; init(context) }
}

class TokenCallback(private val f: (String) -> Unit) { fun onToken(s: String) { f(s) } }

object LlamaBridge {
    @Volatile var loaded = false
    init { try { System.loadLibrary("goble_llama"); loaded = true } catch (e: Throwable) { loaded = false } }
    external fun nativeGenerate(modelPath: String, prompt: String, callback: TokenCallback): String
external fun nativePreload(modelPath: String): String
    external fun nativeStop()
}

fun offlineStream(history: List<ChatTurn>): Flow<StreamEvent> = callbackFlow {
    val file = OfflineModelManager.modelFile
    if (file == null || !file.exists()) { trySend(StreamEvent.Delta("نموذج GOBLE OFFLINE غير منزّل بعد. نزّله من قسم الميزات/الأدوات أولًا.")); close(); return@callbackFlow }
    if (!LlamaBridge.loaded) { trySend(StreamEvent.Delta("محرك التشغيل دون اتصال غير متاح على هذا الجهاز (يلزم معالج 64-bit).")); close(); return@callbackFlow }
    val sb = StringBuilder()
    sb.append("<|im_start|>system\nأنت GOBLE OFFLINE. أجب باختصار شديد وسرعة وبنفس لغة المستخدم.<|im_end|>\n")
    history.takeLast(2).forEach { m ->
        val role = if (m.role == "user") "user" else "assistant"
        sb.append("<|im_start|>").append(role).append("\n").append(m.text.take(600)).append("<|im_end|>\n")
    }
    sb.append("<|im_start|>assistant\n")
    val job = launch(Dispatchers.IO) {
        try {
            val err = LlamaBridge.nativeGenerate(file.absolutePath, sb.toString(), TokenCallback { t -> trySend(StreamEvent.Delta(t)) })
            if (err.isNotEmpty()) trySend(StreamEvent.Delta("\n[" + err + "]"))
        } catch (e: Exception) { trySend(StreamEvent.Delta("\nخطأ في التشغيل دون اتصال: " + e.message)) }
        trySend(StreamEvent.Completed(false, 0)); close()
    }
    awaitClose { try { LlamaBridge.nativeStop() } catch (e: Throwable) {}; job.cancel() }
}

// ---------- Google sign-in + sync ----------
object GoogleSync {
    val account = MutableStateFlow<String>("")
    val status = MutableStateFlow<String>("")
    fun restore(context: Context) {
        val p = context.getSharedPreferences("goble_extra", Context.MODE_PRIVATE)
        account.value = p.getString("google_email", "") ?: ""
    }
    private fun token(context: Context): String = context.getSharedPreferences("goble_extra", Context.MODE_PRIVATE).getString("google_id_token", "") ?: ""
    suspend fun signIn(context: Context) {
        if (GobleExtraConfig.GOOGLE_WEB_CLIENT_ID.startsWith("__")) { status.value = "تسجيل Google يحتاج إضافة Web Client ID من Mido في Google Cloud (انظر التقرير)."; return }
        try {
            val option = GetGoogleIdOption.Builder().setFilterByAuthorizedAccounts(false).setServerClientId(GobleExtraConfig.GOOGLE_WEB_CLIENT_ID).setAutoSelectEnabled(false).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val result = CredentialManager.create(context).getCredential(context, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val g = GoogleIdTokenCredential.createFrom(cred.data)
                val email = g.id
                context.getSharedPreferences("goble_extra", Context.MODE_PRIVATE).edit().putString("google_email", email).putString("google_id_token", g.idToken).apply()
                account.value = email; status.value = "تم تسجيل الدخول: $email"
                syncNow(context)
            } else status.value = "نوع بيانات اعتماد غير متوقع"
        } catch (e: Exception) { status.value = "تعذر تسجيل الدخول: " + (e.message ?: e.toString()) }
    }
    suspend fun signOut(context: Context) {
        try { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) } catch (e: Exception) {}
        context.getSharedPreferences("goble_extra", Context.MODE_PRIVATE).edit().remove("google_email").remove("google_id_token").apply()
        account.value = ""; status.value = "تم تسجيل الخروج. بياناتك المحلية محفوظة على الجهاز."
    }
    private fun httpPost(path: String, body: JSONObject): JSONObject {
        val conn = (URL(GobleExtraConfig.WORKER + path).openConnection() as HttpURLConnection).apply { requestMethod = "POST"; doOutput = true; setRequestProperty("Content-Type", "application/json"); connectTimeout = 20000; readTimeout = 60000 }
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val text = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: "{}"
        if (conn.responseCode !in 200..299) throw Exception("HTTP " + conn.responseCode + ": " + text.take(200))
        return JSONObject(text)
    }
    private suspend fun exportData(context: Context): JSONObject {
        val root = JSONObject(); root.put("updatedAt", System.currentTimeMillis()); root.put("device", "android")
        val sessions = JSONArray(); val messages = JSONArray()
        val dbFile = context.getDatabasePath("goble.db")
        if (dbFile.exists()) {
            val db = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            try {
                db.rawQuery("SELECT id,title,createdAt,updatedAt FROM sessions", null).use { c -> while (c.moveToNext()) sessions.put(JSONObject().put("id", c.getLong(0).toString()).put("title", c.getString(1)).put("createdAt", c.getLong(2)).put("updatedAt", c.getLong(3))) }
                db.rawQuery("SELECT id,sessionId,role,content,createdAt FROM messages", null).use { c -> while (c.moveToNext()) messages.put(JSONObject().put("id", c.getLong(0).toString()).put("sessionId", c.getLong(1).toString()).put("role", c.getString(2)).put("content", c.getString(3)).put("createdAt", c.getLong(4))) }
            } finally { db.close() }
        }
        root.put("sessions", sessions); root.put("messages", messages)
        val prefs = GoblePreferencesRepository(context).preferences.first()
        root.put("settings", JSONObject().put("userName", prefs.userName).put("modelName", prefs.modelName).put("customAccentHex", prefs.customAccentHex).put("webSearchEnabled", prefs.webSearchEnabled).put("demoModeEnabled", prefs.demoModeEnabled).put("motionMode", prefs.motionMode.id).put("ambientEffectsEnabled", prefs.ambientEffectsEnabled).put("soundEffectsEnabled", prefs.soundEffectsEnabled))
        return root
    }
    private suspend fun importData(context: Context, root: JSONObject) {
        val dbFile = context.getDatabasePath("goble.db")
        if (dbFile.exists()) {
            val db = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
            try {
                db.beginTransaction()
                val sessions = root.optJSONArray("sessions") ?: JSONArray()
                for (i in 0 until sessions.length()) { val s = sessions.getJSONObject(i); val v = ContentValues().apply { put("id", s.optString("id").toLongOrNull() ?: (s.optString("id").hashCode().toLong() and 0x7fffffffL)); put("title", s.optString("title")); put("createdAt", s.optLong("createdAt")); put("updatedAt", s.optLong("updatedAt")) }; if (true) db.insertWithOnConflict("sessions", null, v, SQLiteDatabase.CONFLICT_REPLACE) }
                val messages = root.optJSONArray("messages") ?: JSONArray()
                for (i in 0 until messages.length()) { val m = messages.getJSONObject(i); val v = ContentValues().apply { put("id", m.optString("id").toLongOrNull() ?: (m.optString("id").hashCode().toLong() and 0x7fffffffL)); put("sessionId", m.optString("sessionId").toLongOrNull() ?: (m.optString("sessionId").hashCode().toLong() and 0x7fffffffL)); put("role", m.optString("role")); put("content", m.optString("content")); put("createdAt", m.optLong("createdAt")) }; if (true) db.insertWithOnConflict("messages", null, v, SQLiteDatabase.CONFLICT_REPLACE) }
                db.setTransactionSuccessful()
            } finally { try { db.endTransaction() } catch (e: Exception) {}; db.close() }
        }
        val s = root.optJSONObject("settings")
        if (s != null) {
            val repo = GoblePreferencesRepository(context)
            if (s.has("userName")) repo.setUserName(s.optString("userName"))
            if (s.has("modelName") && s.optString("modelName") != GobleExtraConfig.OFFLINE_MODEL_ID) repo.setModelName(s.optString("modelName"))
            if (s.optString("customAccentHex").isNotEmpty()) repo.setCustomAccentHex(s.optString("customAccentHex"))
            repo.setDemoModeEnabled(s.optBoolean("demoModeEnabled"))
            repo.setMotionMode(MotionMode.fromId(s.optString("motionMode", "full")))
            repo.setAmbientEffectsEnabled(s.optBoolean("ambientEffectsEnabled", true))
        }
    }
    suspend fun syncNow(context: Context) {
        val t = token(context); if (t.isEmpty()) { status.value = "سجّل الدخول بـ Google أولًا"; return }
        withContext(Dispatchers.IO) {
            try {
                status.value = "جارٍ المزامنة…"
                val pulled = httpPost("/v1/sync/pull", JSONObject().put("idToken", t))
                val remote = pulled.optJSONObject("data")
                if (remote != null) importData(context, remote)
                val local = exportData(context)
                httpPost("/v1/sync/push", JSONObject().put("idToken", t).put("data", local))
                status.value = "تمت مزامنة المحادثات والإعدادات مع حساب Google (Android + iPhone)."
            } catch (e: Exception) { status.value = "فشلت المزامنة: " + (e.message ?: e.toString()) + " — قد يلزم تسجيل الدخول مجددًا." }
        }
    }
}

// ---------- HTML -> APK ----------
sealed class ApkInstallResult {
    data object Launched : ApkInstallResult()
    data object NeedsPermission : ApkInstallResult()
    data class Error(val message: String) : ApkInstallResult()
}

object HtmlConvert {
    suspend fun convertAndInstall(
        context: Context,
        name: String,
        html: String,
        iconBase64: String = "",
        onInstallResult: (ApkInstallResult) -> Unit = {},
        onStatus: (String, Float) -> Unit,
    ): File {
        return withContext(Dispatchers.IO) {
            onStatus("جارٍ إرسال الملف للتحويل…", 0.05f)
            val conn = (URL(GobleExtraConfig.WORKER + "/v1/convert").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 20000
                readTimeout = 60000
            }
            val body = JSONObject()
                .put("name", name)
                .put("html", html)
                .put("platform", "android")
                .put("icon", iconBase64)
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val respText = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: "{}"
            if (conn.responseCode !in 200..299) throw Exception("HTTP " + conn.responseCode + ": " + respText.take(200))
            val id = JSONObject(respText).getString("id")
            var url = ""
            for (attempt in 0 until 120) {
                onStatus("جارٍ بناء APK على الخادم… قد يستغرق بضع دقائق (" + (attempt * 10) + " ث)", (0.1f + attempt * 0.0055f).coerceAtMost(0.76f))
                delay(10000)
                val c2 = (URL(GobleExtraConfig.WORKER + "/v1/convert/status?id=" + Uri.encode(id)).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000
                    readTimeout = 30000
                }
                val txt = (if (c2.responseCode in 200..299) c2.inputStream else c2.errorStream)?.bufferedReader()?.readText() ?: "{}"
                val obj = JSONObject(txt)
                if (obj.optString("status") == "done") {
                    url = obj.optString("url")
                    break
                }
                if (obj.optString("status") == "error") throw Exception(obj.optString("error", "فشل التحويل"))
            }
            if (url.isEmpty()) throw Exception("انتهت مهلة التحويل — حاول مجددًا لاحقًا")
            onStatus("جارٍ تنزيل ملف APK…", 0.82f)
            val safeName = name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "app" }
            val targetDir = BuiltApkStore.dir(context)
            val tempFile = File(targetDir, "$safeName.tmp")
            val outFile = File(targetDir, "$safeName.apk")
            val c3 = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 30000
                readTimeout = 120000
            }
            if (c3.responseCode !in 200..299) {
                throw Exception("فشل تنزيل APK (HTTP ${c3.responseCode})")
            }
            c3.inputStream.use { input -> FileOutputStream(tempFile).use { input.copyTo(it) } }
            if (!BuiltApkStore.isValidApk(tempFile)) {
                tempFile.delete()
                throw Exception("ملف APK الناتج غير صالح أو غير مكتمل. أعد المحاولة.")
            }
            if (outFile.exists()) outFile.delete()
            if (!tempFile.renameTo(outFile)) {
                tempFile.copyTo(outFile, overwrite = true)
                tempFile.delete()
            }
            onStatus("تم تنزيل APK بنجاح، جارٍ تجهيز التثبيت…", 0.96f)
            val installResult = withContext(Dispatchers.Main) {
                BuiltApkStore.install(context, outFile)
            }
            withContext(Dispatchers.Main) {
                onInstallResult(installResult)
                when (installResult) {
                    ApkInstallResult.Launched -> onStatus("تم فتح مثبت Android — اضغط «تثبيت» لإكمال التثبيت.", 1f)
                    ApkInstallResult.NeedsPermission -> onStatus("تم حفظ APK بنجاح. اسمح بالتثبيت من هذا المصدر لإكمال التثبيت بنقرة واحدة.", 1f)
                    is ApkInstallResult.Error -> onStatus("تم حفظ APK بنجاح، لكن تعذر فتح المثبت تلقائياً: ${installResult.message}", 1f)
                }
            }
            outFile
        }
    }
}

@Composable
fun OfflineModelCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tokens = LocalGobleColors.current
    LaunchedEffect(Unit) { OfflineModelManager.init(context) }
    val st by OfflineModelManager.state.collectAsState()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("نموذج دون إنترنت (GOBLE OFFLINE)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
            Text(
                "النموذج السريع 0.5B (0.49GB) موصى به لردود فورية على الهاتف. الجودة 1.5B (1.12GB) أذكى لكن أبطأ.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = st.fastSelected,
                    onClick = { OfflineModelManager.setFast(context, true) },
                    label = { Text("⚡ سريع 0.5B" + if (st.fastReady) " ✓" else "", maxLines = 1) },
                )
                FilterChip(
                    selected = !st.fastSelected,
                    onClick = { OfflineModelManager.setFast(context, false) },
                    label = { Text("جودة 1.5B" + if (st.qualityReady) " ✓" else "", maxLines = 1) },
                )
            }
            if (st.downloading || st.progress > 0f) {
                LinearProgressIndicator(progress = { st.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
            }
            if (st.message.isNotEmpty()) {
                Text(st.message, style = MaterialTheme.typography.bodySmall, color = tokens.accent)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val needDownload = if (st.fastSelected) !st.fastReady else !st.qualityReady
                if (needDownload && !st.downloading) {
                    Button(
                        shape = RoundedCornerShape(12.dp),
                        onClick = { OfflineModelManager.download(context, st.fastSelected) },
                    ) { Text(if (st.fastSelected) "تنزيل السريع 0.49GB" else "تنزيل 1.12GB") }
                }
                if (st.downloading) {
                    OutlinedButton(shape = RoundedCornerShape(12.dp), onClick = { OfflineModelManager.cancel() }) { Text("إيقاف مؤقت") }
                }
                if (st.ready) {
                    OutlinedButton(shape = RoundedCornerShape(12.dp), onClick = { OfflineModelManager.delete(context) }) { Text("حذف النماذج") }
                }
            }
        }
    }
}

@Composable
fun GoogleAccountCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val tokens = LocalGobleColors.current
    LaunchedEffect(Unit) { GoogleSync.restore(context) }
    val account by GoogleSync.account.collectAsState()
    val status by GoogleSync.status.collectAsState()
    val scope = rememberCoroutineScope()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("حساب Google — مزامنة المحادثات", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = tokens.textPrimary)
            Text(
                "سجّل الدخول بنفس حساب Google على Android وiPhone لمزامنة محادثاتك وإعداداتك بأمان.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.textSecondary,
            )
            if (account.isNotEmpty()) {
                Text("الحساب المتصل: $account", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = tokens.textPrimary)
            }
            if (status.isNotEmpty()) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = tokens.accent)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (account.isEmpty()) {
                    Button(
                        shape = RoundedCornerShape(12.dp),
                        onClick = { scope.launch { GoogleSync.signIn(context) } },
                    ) { Text("تسجيل الدخول بـ Google") }
                } else {
                    Button(
                        shape = RoundedCornerShape(12.dp),
                        onClick = { scope.launch { GoogleSync.syncNow(context) } },
                    ) { Text("مزامنة الآن") }
                    OutlinedButton(
                        shape = RoundedCornerShape(12.dp),
                        onClick = { scope.launch { GoogleSync.signOut(context) } },
                    ) { Text("تسجيل الخروج") }
                }
            }
        }
    }
}

@Composable
fun ConvertToApkDialog(
    name: String,
    html: String,
    onDismiss: () -> Unit,
    onApkSaved: () -> Unit = {},
) {
    val context = LocalContext.current
    val tokens = LocalGobleColors.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var appName by remember { mutableStateOf(name.removeSuffix(".html").removeSuffix(".htm").ifBlank { "تطبيقي" }) }
    var icon by remember { mutableStateOf<Bitmap?>(null) }
    var status by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var busy by remember { mutableStateOf(false) }
    var doneFile by remember { mutableStateOf<File?>(null) }
    var canInstall by remember { mutableStateOf(BuiltApkStore.canInstallUnknownApps(context)) }
    var needsPermissionPrompt by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val nowAllowed = BuiltApkStore.canInstallUnknownApps(context)
                canInstall = nowAllowed
                if (nowAllowed && needsPermissionPrompt) {
                    needsPermissionPrompt = false
                    doneFile?.let { file ->
                        when (val res = BuiltApkStore.install(context, file)) {
                            ApkInstallResult.Launched -> status = "تم فتح مثبت Android — اضغط «تثبيت»."
                            ApkInstallResult.NeedsPermission -> needsPermissionPrompt = true
                            is ApkInstallResult.Error -> {
                                isError = true
                                status = res.message
                            }
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                if (raw != null) {
                    val side = minOf(raw.width, raw.height)
                    val cropped = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side)
                    icon = Bitmap.createScaledBitmap(cropped, 512, 512, true)
                }
            } catch (_: Exception) {
                status = "تعذر قراءة الصورة"
                isError = true
            }
        }
    }

    fun triggerInstall(file: File) {
        isError = false
        when (val res = BuiltApkStore.install(context, file)) {
            ApkInstallResult.Launched -> {
                needsPermissionPrompt = false
                status = "تم فتح مثبت Android — اضغط «تثبيت» لإكمال التثبيت."
            }
            ApkInstallResult.NeedsPermission -> {
                needsPermissionPrompt = true
                status = "للتثبيت المباشر، فعّل «السماح بتثبيت التطبيقات من هذا المصدر» ثم عد."
            }
            is ApkInstallResult.Error -> {
                isError = true
                status = res.message
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = if (tokens.liquidGlass) tokens.surface.copy(alpha = 0.92f) else tokens.surface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (doneFile != null) tokens.success.copy(alpha = 0.16f) else tokens.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (doneFile != null) Icons.Rounded.CheckCircle else Icons.Rounded.Android,
                    contentDescription = null,
                    tint = if (doneFile != null) tokens.success else tokens.accent,
                    modifier = Modifier.size(26.dp),
                )
            }
        },
        title = {
            Text(
                text = if (doneFile != null) "التطبيق جاهز للتثبيت" else "تحويل HTML إلى APK",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (doneFile == null) {
                    OutlinedTextField(
                        value = appName,
                        onValueChange = { appName = it },
                        label = { Text("اسم التطبيق") },
                        singleLine = true,
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (icon != null) {
                            Image(
                                bitmap = icon!!.asImageBitmap(),
                                contentDescription = "أيقونة التطبيق",
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tokens.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("G", color = tokens.onAccent, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (icon != null) "أيقونة مخصصة" else "الأيقونة الافتراضية", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("اختر صورة من المعرض أو اترك الافتراضية", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { picker.launch("image/*") },
                            enabled = !busy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("اختيار أيقونة", maxLines = 1)
                        }
                        if (icon != null) {
                            OutlinedButton(
                                onClick = { icon = null },
                                enabled = !busy,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("الافتراضية", maxLines = 1)
                            }
                        }
                    }
                } else {
                    val file = doneFile!!
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.surfaceAlt,
                        border = BorderStroke(1.dp, tokens.glassBorderBrush()),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(file.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                            Text(
                                String.format(Locale.US, "%.1f MB", file.length() / 1048576.0) + " · محفوظ في المخرجات",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                            )
                        }
                    }
                }

                if (!canInstall || needsPermissionPrompt) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.warning.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, tokens.warning.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Security, null, tint = tokens.warning, modifier = Modifier.size(18.dp))
                                Text("مطلوب إذن التثبيت لمرة واحدة", style = MaterialTheme.typography.labelLarge, color = tokens.textPrimary)
                            }
                            Text(
                                "اسمح لـ GOBLE بتثبيت التطبيقات لتثبيت APK بضغطة واحدة مباشرة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textSecondary,
                            )
                            OutlinedButton(
                                onClick = { BuiltApkStore.openInstallPermissionSettings(context) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("فتح إعداد السماح بالتثبيت")
                            }
                        }
                    }
                }

                if (status.isNotEmpty()) {
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) tokens.error else tokens.textSecondary,
                    )
                }
                if (busy) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)),
                    )
                }
            }
        },
        confirmButton = {
            if (doneFile != null) {
                Button(
                    onClick = {
                        if (!BuiltApkStore.canInstallUnknownApps(context)) {
                            needsPermissionPrompt = true
                            BuiltApkStore.openInstallPermissionSettings(context)
                        } else {
                            triggerInstall(doneFile!!)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Rounded.InstallMobile, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (canInstall) "تثبيت الآن" else "السماح والتثبيت")
                }
            } else {
                Button(
                    enabled = !busy && appName.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        busy = true
                        isError = false
                        status = "جارٍ تجهيز البناء…"
                        progress = 0.04f
                        scope.launch {
                            try {
                                val iconB64 = icon?.let { bmp ->
                                    val baos = ByteArrayOutputStream()
                                    bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
                                    Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                                } ?: ""
                                val file = HtmlConvert.convertAndInstall(
                                    context = context,
                                    name = appName.trim(),
                                    html = html,
                                    iconBase64 = iconB64,
                                    onInstallResult = { res ->
                                        needsPermissionPrompt = res == ApkInstallResult.NeedsPermission
                                        if (res is ApkInstallResult.Error) isError = true
                                    },
                                ) { st, pr ->
                                    status = st
                                    progress = pr
                                }
                                doneFile = file
                                onApkSaved()
                            } catch (e: Exception) {
                                isError = true
                                status = "تعذر البناء: " + (e.message ?: e.toString())
                            }
                            busy = false
                        }
                    },
                ) {
                    Text("تحويل إلى APK")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (doneFile != null) {
                    TextButton(onClick = { BuiltApkStore.share(context, doneFile!!) }) {
                        Text("مشاركة")
                    }
                }
                TextButton(onClick = onDismiss, enabled = !busy) {
                    Text("إغلاق")
                }
            }
        },
    )
}

object BuiltApkStore {
    fun dir(context: Context): File = File(context.filesDir, "apk_files").apply { mkdirs() }

    fun list(context: Context): List<File> =
        dir(context).listFiles { f -> f.isFile && f.extension.equals("apk", true) && f.length() > 0L }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    fun isValidApk(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        return try {
            file.inputStream().use { input ->
                val header = ByteArray(2)
                input.read(header) == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun canInstallUnknownApps(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun install(context: Context, file: File): ApkInstallResult {
        if (!isValidApk(file)) {
            return ApkInstallResult.Error("ملف APK تالف أو غير مكتمل")
        }
        if (!canInstallUnknownApps(context)) {
            return ApkInstallResult.NeedsPermission
        }
        return try {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ApkInstallResult.Launched
        } catch (e: Exception) {
            ApkInstallResult.Error(e.message ?: "تعذر فتح مثبت التطبيقات")
        }
    }

    fun share(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, file.name)
            if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (_: Exception) {
        }
    }
}

@Composable
fun BuiltApkSection(refreshKey: Int = 0) {
    val context = LocalContext.current
    val tokens = LocalGobleColors.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var expanded by remember { mutableStateOf(false) }
    var internalRefresh by remember { mutableIntStateOf(0) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var pendingPermissionFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(refreshKey) {
        if (refreshKey > 0) {
            internalRefresh++
            expanded = true
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                internalRefresh++
                val file = pendingPermissionFile
                if (file != null && BuiltApkStore.canInstallUnknownApps(context)) {
                    pendingPermissionFile = null
                    feedbackMessage = null
                    val res = BuiltApkStore.install(context, file)
                    if (res is ApkInstallResult.Error) feedbackMessage = res.message
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val files = remember(expanded, internalRefresh, refreshKey) { BuiltApkStore.list(context) }

    Surface(
        shape = RoundedCornerShape(if (tokens.liquidGlass) 20.dp else 18.dp),
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.glassBorderBrush()),
        shadowElevation = if (tokens.liquidGlass) 6.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tokens.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Android, null, tint = tokens.accent, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("تطبيقات APK المبنية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = tokens.textPrimary)
                    Text("${files.size} ملف جاهز للتثبيت", style = MaterialTheme.typography.bodySmall, color = tokens.textSecondary)
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "طي" else "توسيع",
                    tint = tokens.textSecondary,
                )
            }

            if (expanded) {
                if (pendingPermissionFile != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.warning.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, tokens.warning.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                "اسمح بتثبيت التطبيقات من GOBLE أولاً",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { BuiltApkStore.openInstallPermissionSettings(context) }) {
                                Text("السماح")
                            }
                        }
                    }
                }
                feedbackMessage?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = tokens.error)
                }
                if (files.isEmpty()) {
                    Text(
                        "لا توجد تطبيقات APK بعد. اضغط مطولاً على أي ملف HTML ثم اختر «تحويل إلى APK».",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textSecondary,
                    )
                }
                files.forEachIndexed { idx, f ->
                    if (idx > 0) HorizontalDivider(color = tokens.border.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = tokens.textPrimary)
                            Text(
                                String.format(Locale.US, "%.1f MB", f.length() / 1048576.0) + " · " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(f.lastModified())),
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textSecondary,
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                feedbackMessage = null
                                when (val res = BuiltApkStore.install(context, f)) {
                                    ApkInstallResult.Launched -> pendingPermissionFile = null
                                    ApkInstallResult.NeedsPermission -> pendingPermissionFile = f
                                    is ApkInstallResult.Error -> feedbackMessage = res.message
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("تثبيت", maxLines = 1)
                        }
                        IconButton(onClick = { BuiltApkStore.share(context, f) }) {
                            Icon(Icons.Rounded.Share, "مشاركة", modifier = Modifier.size(18.dp), tint = tokens.textSecondary)
                        }
                        IconButton(onClick = { f.delete(); internalRefresh++ }) {
                            Icon(Icons.Rounded.Delete, "حذف", modifier = Modifier.size(18.dp), tint = tokens.error)
                        }
                    }
                }
            }
        }
    }
}
