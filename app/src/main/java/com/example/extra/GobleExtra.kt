package com.example.extra

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.example.data.local.GoblePreferencesRepository
import com.example.domain.provider.ChatTurn
import com.example.domain.provider.StreamEvent
import com.example.domain.model.MotionMode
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
}

data class OfflineState(val ready: Boolean = false, val downloading: Boolean = false, val progress: Float = 0f, val downloadedBytes: Long = 0L, val message: String = "")

object OfflineModelManager {
    val state = MutableStateFlow(OfflineState())
    private var job: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile var modelFile: File? = null
    fun init(context: Context) {
        val f = File(File(context.filesDir, "models"), "qwen2.5-1.5b-instruct-q4_k_m.gguf")
        modelFile = f
        val part = File(f.parentFile, f.name + ".part")
        state.value = OfflineState(ready = f.exists() && f.length() >= GobleExtraConfig.MODEL_SIZE - 1024, downloadedBytes = if (f.exists()) f.length() else if (part.exists()) part.length() else 0L, progress = if (f.exists() && f.length() >= GobleExtraConfig.MODEL_SIZE - 1024) 1f else 0f)
    }
    fun isReady(): Boolean = state.value.ready
    fun download(context: Context) {
        init(context)
        if (state.value.downloading || state.value.ready) return
        job = scope.launch {
            try {
                val target = modelFile!!; target.parentFile?.mkdirs()
                val part = File(target.parentFile, target.name + ".part")
                var existing = if (part.exists()) part.length() else 0L
                val conn = (URL(GobleExtraConfig.MODEL_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 30000; readTimeout = 60000; instanceFollowRedirects = true
                    if (existing > 0) setRequestProperty("Range", "bytes=$existing-")
                }
                conn.connect()
                if (conn.responseCode == 200) existing = 0L
                else if (conn.responseCode != 206 && conn.responseCode != 200) throw Exception("HTTP " + conn.responseCode)
                state.value = state.value.copy(downloading = true, message = "جارٍ التنزيل…")
                var done = existing
                conn.inputStream.use { input ->
                    FileOutputStream(part, existing > 0).use { out ->
                        val buf = ByteArray(256 * 1024)
                        while (true) {
                            if (!isActive) { state.value = state.value.copy(downloading = false, message = "تم الإيقاف — يمكن الاستئناف"); return@launch }
                            val n = input.read(buf); if (n < 0) break
                            out.write(buf, 0, n); done += n
                            state.value = OfflineState(false, true, done.toFloat() / GobleExtraConfig.MODEL_SIZE.toFloat(), done, "جارٍ التنزيل…")
                        }
                    }
                }
                if (part.length() < GobleExtraConfig.MODEL_SIZE - 1024) throw Exception("اكتمل الاتصال قبل انتهاء الملف — اضغط استئناف")
                if (target.exists()) target.delete()
                if (!part.renameTo(target)) { part.copyTo(target, true); part.delete() }
                state.value = OfflineState(true, false, 1f, target.length(), "النموذج جاهز — اختر GOBLE OFFLINE من قائمة النماذج")
            } catch (e: Exception) {
                state.value = state.value.copy(downloading = false, message = "خطأ: " + (e.message ?: e.toString()))
            }
        }
    }
    fun cancel() { job?.cancel() }
    fun delete(context: Context) { cancel(); init(context); modelFile?.delete(); modelFile?.let { File(it.parentFile, it.name + ".part").delete() }; state.value = OfflineState(message = "تم حذف النموذج") }
}

class TokenCallback(private val f: (String) -> Unit) { fun onToken(s: String) { f(s) } }

object LlamaBridge {
    @Volatile var loaded = false
    init { try { System.loadLibrary("goble_llama"); loaded = true } catch (e: Throwable) { loaded = false } }
    external fun nativeGenerate(modelPath: String, prompt: String, callback: TokenCallback): String
    external fun nativeStop()
}

fun offlineStream(history: List<ChatTurn>): Flow<StreamEvent> = callbackFlow {
    val file = OfflineModelManager.modelFile
    if (file == null || !file.exists()) { trySend(StreamEvent.Delta("نموذج GOBLE OFFLINE غير منزّل بعد. نزّله من قسم الميزات/الأدوات أولًا.")); close(); return@callbackFlow }
    if (!LlamaBridge.loaded) { trySend(StreamEvent.Delta("محرك التشغيل دون اتصال غير متاح على هذا الجهاز (يلزم معالج 64-bit).")); close(); return@callbackFlow }
    val sb = StringBuilder()
    sb.append("<|im_start|>system\nأنت GOBLE OFFLINE، مساعد ذكاء اصطناعي يعمل على الجهاز دون إنترنت. صانعه Mido. أجب بلغة المستخدم، وبالعربية عند الكتابة بالعربية. كن مختصرًا ومفيدًا. حدودك: نموذج صغير (Qwen2.5 1.5B)، لا إنترنت ولا صور ولا بحث. للمهام الكبيرة اقترح نماذج GOBLE السحابية.<|im_end|>\n")
    history.takeLast(8).forEach { m ->
        val role = if (m.role == "user") "user" else "assistant"
        sb.append("<|im_start|>").append(role).append("\n").append(m.text.take(3000)).append("<|im_end|>\n")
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
object HtmlConvert {
    suspend fun convertAndInstall(context: Context, name: String, html: String, onStatus: (String, Float) -> Unit) {
        withContext(Dispatchers.IO) {
            onStatus("جارٍ إرسال الملف للتحويل…", 0.05f)
            val conn = (URL(GobleExtraConfig.WORKER + "/v1/convert").openConnection() as HttpURLConnection).apply { requestMethod = "POST"; doOutput = true; setRequestProperty("Content-Type", "application/json"); connectTimeout = 20000; readTimeout = 60000 }
            val body = JSONObject().put("name", name).put("html", html).put("platform", "android")
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val respText = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: "{}"
            if (conn.responseCode !in 200..299) throw Exception("HTTP " + conn.responseCode + ": " + respText.take(200))
            val id = JSONObject(respText).getString("id")
            var url = ""
            for (attempt in 0 until 120) {
                onStatus("جارٍ بناء APK على الخادم… قد يستغرق بضع دقائق (" + (attempt * 10) + " ث)", 0.1f + attempt * 0.005f)
                delay(10000)
                val c2 = (URL(GobleExtraConfig.WORKER + "/v1/convert/status?id=" + Uri.encode(id)).openConnection() as HttpURLConnection).apply { connectTimeout = 20000; readTimeout = 30000 }
                val txt = (if (c2.responseCode in 200..299) c2.inputStream else c2.errorStream)?.bufferedReader()?.readText() ?: "{}"
                val obj = JSONObject(txt)
                if (obj.optString("status") == "done") { url = obj.optString("url"); break }
                if (obj.optString("status") == "error") throw Exception(obj.optString("error", "فشل التحويل"))
            }
            if (url.isEmpty()) throw Exception("انتهت مهلة التحويل — حاول مجددًا لاحقًا")
            onStatus("جارٍ تنزيل APK…", 0.8f)
            val outFile = File(context.cacheDir, name.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".apk")
            val c3 = (URL(url).openConnection() as HttpURLConnection).apply { instanceFollowRedirects = true; connectTimeout = 30000; readTimeout = 120000 }
            c3.inputStream.use { input -> FileOutputStream(outFile).use { input.copyTo(it) } }
            onStatus("تم التنزيل — أكّد التثبيت", 1f)
            withContext(Dispatchers.Main) {
                val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", outFile)
                val intent = Intent(Intent.ACTION_VIEW).apply { setDataAndType(uri, "application/vnd.android.package-archive"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(intent)
            }
        }
    }
}

@Composable
fun OfflineModelCard() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { OfflineModelManager.init(context) }
    val st by OfflineModelManager.state.collectAsState()
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("GOBLE OFFLINE — نموذج دون إنترنت", style = MaterialTheme.typography.titleMedium)
            Text("تنزيل نموذج ذكاء اصطناعي داخل التطبيق وتشغيله على الجهاز: " + GobleExtraConfig.MODEL_NAME + "، الحجم 1.12 GB، يدعم العربية. يحتاج هاتفًا بذاكرة 4GB RAM أو أكثر (السياق 2048). بعد التنزيل اختر GOBLE OFFLINE من قائمة النماذج في الأعلى. يعمل المساعد الصوتي دون اتصال عند اختيار هذا النموذج (قد يحتاج حزمة تعرّف صوت عربية دون اتصال من إعدادات Android). صانع التطبيق: Mido.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            if (st.downloading || st.progress > 0f) { LinearProgressIndicator(progress = { st.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth()); Text((st.progress * 100).toInt().toString() + "% — " + (st.downloadedBytes / 1048576) + " MB / 1066 MB", style = MaterialTheme.typography.bodySmall) }
            if (st.message.isNotEmpty()) Text(st.message, style = MaterialTheme.typography.bodySmall)
            Row {
                if (!st.ready && !st.downloading) Button(onClick = { OfflineModelManager.download(context) }) { Text(if (st.downloadedBytes > 0) "استئناف تنزيل النموذج" else "تنزيل النموذج دون اتصال") }
                if (st.downloading) OutlinedButton(onClick = { OfflineModelManager.cancel() }) { Text("إيقاف مؤقت") }
                if (st.ready || st.downloadedBytes > 0) { Spacer(Modifier.width(8.dp)); OutlinedButton(onClick = { OfflineModelManager.delete(context) }) { Text("حذف النموذج") } }
            }
        }
    }
}

@Composable
fun GoogleAccountCard() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { GoogleSync.restore(context) }
    val account by GoogleSync.account.collectAsState()
    val status by GoogleSync.status.collectAsState()
    val scope = rememberCoroutineScope()
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("حساب Google — مزامنة المحادثات والإعدادات", style = MaterialTheme.typography.titleMedium)
            Text("سجّل الدخول بنفس حساب Google على Android وiPhone لمزامنة محادثاتك وإعداداتك عبر خادم GOBLE. الخصوصية: تُحفظ نسخة من المحادثات والإعدادات مرتبطة بحسابك على الخادم؛ تسجيل الخروج لا يحذف بياناتك المحلية ولا نسخة الخادم.", style = MaterialTheme.typography.bodySmall)
            if (account.isNotEmpty()) Text("الحساب: $account", style = MaterialTheme.typography.bodyMedium)
            if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Row {
                if (account.isEmpty()) Button(onClick = { scope.launch { GoogleSync.signIn(context) } }) { Text("تسجيل الدخول بـ Google") }
                else {
                    Button(onClick = { scope.launch { GoogleSync.syncNow(context) } }) { Text("مزامنة الآن") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { scope.launch { GoogleSync.signOut(context) } }) { Text("تسجيل الخروج") }
                }
            }
        }
    }
}

@Composable
fun ConvertToApkDialog(name: String, html: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var status by remember { mutableStateOf("بدء التحويل…") }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        try { HtmlConvert.convertAndInstall(context, name, html) { s, p -> status = s; progress = p } }
        catch (e: Exception) { status = "خطأ: " + (e.message ?: e.toString()) }
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("تحويل إلى APK") }, text = { Column { Text(status); Spacer(Modifier.height(8.dp)); LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth()) } }, confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } })
}
