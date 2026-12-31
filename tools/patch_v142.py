# GOBLE 1.4.8: fast offline, full-screen HTML preview, APK files section, name/icon build.
import pathlib, re

def read(p):
    return pathlib.Path(p).read_text(encoding='utf-8')
def write(p, s):
    pathlib.Path(p).write_text(s, encoding='utf-8'); print('wrote', p)
def sub(s, pat, repl, label, flags=0):
    s2, n = re.subn(pat, lambda m: repl.replace(chr(92)+'1', (m.group(1) or '') if (m.lastindex or 0) >= 1 else '').replace(chr(92)+'2', (m.group(2) or '') if (m.lastindex or 0) >= 2 else ''), s, flags=flags)
    print(('OK  ' if n else 'MISS'), label, n)
    return s2

# ---------- version ----------
for p in ['app/build.gradle.kts']:
    s = read(p)
    s = sub(s, r'versionCode\s*=\s*\d+', 'versionCode = 13', 'versionCode')
    s = sub(s, r'versionName\s*=\s*"[^"]+"', 'versionName = "1.4.8"', 'versionName')
    write(p, s)

# ---------- native engine: keep model+context loaded, chunked prefill, KV q8, flash attn ----------
cpp = r'''// GOBLE OFFLINE native engine (llama.cpp b6100), tuned for low-end ARM phones.
#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <atomic>
#include <algorithm>
#include <thread>
#include "llama.h"

static llama_model* g_model = nullptr;
static llama_context* g_ctx = nullptr;
static std::string g_path;
static std::mutex g_mu;
static std::atomic<bool> g_stop{false};

static bool ensure_loaded(const std::string& path, std::string& err) {
    if (g_model && g_ctx && g_path == path) return true;
    if (g_ctx) { llama_free(g_ctx); g_ctx = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    g_path.clear();
    llama_backend_init();
    llama_model_params mp = llama_model_default_params();
    mp.n_gpu_layers = 0;          // CPU only: no Vulkan/NNAPI backend in this build
    mp.use_mmap = true;           // fast load, low RAM
    mp.use_mlock = false;
    g_model = llama_model_load_from_file(path.c_str(), mp);
    if (!g_model) { err = "تعذر تحميل النموذج"; return false; }
    const bool fast = path.find("0.5b") != std::string::npos;
    unsigned cores = std::thread::hardware_concurrency();
    if (cores == 0) cores = 4;
    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = fast ? 1024 : 1536;
    cp.n_batch = 256;
    cp.n_ubatch = 256;
    cp.n_threads = (int)std::min(4u, cores);                    // decode: big cores win, little cores hurt
    cp.n_threads_batch = (int)std::min(cores >= 8 ? 6u : 4u, cores); // prefill: more threads help
    cp.flash_attn = true;
    cp.type_k = GGML_TYPE_Q8_0;   // quantized KV cache: less RAM + bandwidth
    cp.type_v = GGML_TYPE_Q8_0;
    cp.offload_kqv = true;
    g_ctx = llama_init_from_model(g_model, cp);
    if (!g_ctx) { err = "تعذر إنشاء سياق النموذج"; llama_model_free(g_model); g_model = nullptr; return false; }
    llama_set_warmup(g_ctx, true);
    g_path = path;
    return true;
}

static std::string piece(llama_context* ctx, llama_token tok) {
    char buf[256];
    int n = llama_token_to_piece(llama_model_get_vocab(g_model), tok, buf, sizeof(buf), 0, true);
    if (n < 0) return "";
    return std::string(buf, n);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_extra_LlamaBridge_nativePreload(JNIEnv* env, jobject, jstring jpath) {
    const char* p = env->GetStringUTFChars(jpath, nullptr);
    std::string path = p ? p : ""; env->ReleaseStringUTFChars(jpath, p);
    std::lock_guard<std::mutex> lock(g_mu);
    std::string err;
    if (!ensure_loaded(path, err)) return env->NewStringUTF(err.c_str());
    // Warm up kernels / page in weights with one tiny decode, then clear KV.
    llama_token bos = llama_vocab_bos(llama_model_get_vocab(g_model));
    llama_batch b = llama_batch_get_one(&bos, 1);
    llama_decode(g_ctx, b);
    llama_memory_clear(llama_get_memory(g_ctx), true);
    return env->NewStringUTF("");
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_extra_LlamaBridge_nativeStop(JNIEnv*, jobject) { g_stop = true; }

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_extra_LlamaBridge_nativeGenerate(JNIEnv* env, jobject, jstring jpath, jstring jprompt, jobject callback) {
    const char* p = env->GetStringUTFChars(jpath, nullptr);
    std::string path = p ? p : ""; env->ReleaseStringUTFChars(jpath, p);
    const char* pr = env->GetStringUTFChars(jprompt, nullptr);
    std::string prompt = pr ? pr : ""; env->ReleaseStringUTFChars(jprompt, pr);
    std::lock_guard<std::mutex> lock(g_mu);
    g_stop = false;
    std::string err;
    if (!ensure_loaded(path, err)) return env->NewStringUTF(err.c_str());
    const llama_vocab* vocab = llama_model_get_vocab(g_model);
    std::vector<llama_token> tokens(prompt.size() + 16);
    int n = llama_tokenize(vocab, prompt.c_str(), (int)prompt.size(), tokens.data(), (int)tokens.size(), false, true);
    if (n < 0) { tokens.resize(-n); n = llama_tokenize(vocab, prompt.c_str(), (int)prompt.size(), tokens.data(), (int)tokens.size(), false, true); }
    if (n <= 0) return env->NewStringUTF("تعذر قراءة الرسالة");
    tokens.resize(n);
    const int n_ctx = (int)llama_n_ctx(g_ctx);
    const int max_gen = 384;
    const int budget = n_ctx - max_gen - 8;
    if ((int)tokens.size() > budget) tokens.erase(tokens.begin(), tokens.begin() + ((int)tokens.size() - budget));
    llama_memory_clear(llama_get_memory(g_ctx), true);
    // Chunked prefill (256-token batches): correct for long prompts and faster.
    for (int i = 0; i < (int)tokens.size(); i += 256) {
        if (g_stop) return env->NewStringUTF("");
        int chunk = std::min(256, (int)tokens.size() - i);
        llama_batch b = llama_batch_get_one(tokens.data() + i, chunk);
        if (llama_decode(g_ctx, b) != 0) return env->NewStringUTF("فشل معالجة الرسالة");
    }
    llama_sampler* smpl = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(smpl, llama_sampler_init_top_k(20));
    llama_sampler_chain_add(smpl, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(smpl, llama_sampler_init_temp(0.6f));
    llama_sampler_chain_add(smpl, llama_sampler_init_dist(42));
    jclass cls = env->GetObjectClass(callback);
    jmethodID on_token = env->GetMethodID(cls, "onToken", "(Ljava/lang/String;)V");
    std::string pending; // hold partial UTF-8 until it is valid, so Arabic streams cleanly
    for (int i = 0; i < max_gen && !g_stop; i++) {
        llama_token tok = llama_sampler_sample(smpl, g_ctx, -1);
        if (llama_vocab_is_eog(vocab, tok)) break;
        pending += piece(g_ctx, tok);
        bool incomplete = false;
        if (!pending.empty()) {
            size_t k = pending.size(); int cont = 0;
            while (k > 0 && (pending[k-1] & 0xC0) == 0x80 && cont < 3) { k--; cont++; }
            if (k > 0) { unsigned char lead = pending[k-1]; int need = (lead >= 0xF0) ? 4 : (lead >= 0xE0) ? 3 : (lead >= 0xC0) ? 2 : 1; if ((int)(pending.size() - (k-1)) < need) incomplete = true; }
        }
        if (!incomplete && !pending.empty() && on_token) {
            jstring js = env->NewStringUTF(pending.c_str());
            env->CallVoidMethod(callback, on_token, js);   // stream every token immediately
            env->DeleteLocalRef(js); pending.clear();
            if (env->ExceptionCheck()) { env->ExceptionClear(); break; }
        }
        llama_batch b = llama_batch_get_one(&tok, 1);
        if (llama_decode(g_ctx, b) != 0) break;
    }
    llama_sampler_free(smpl);
    return env->NewStringUTF("");
}
'''
write('app/src/main/cpp/llama_jni.cpp', cpp)

# ---------- GobleExtra.kt ----------
p = 'app/src/main/java/com/example/extra/GobleExtra.kt'
s = read(p)
if 'patch_v142' not in s:
    s = s.replace('package com.example.extra', 'package com.example.extra // patch_v142', 1)
    for imp in ['import android.graphics.Bitmap','import android.graphics.BitmapFactory','import android.util.Base64','import androidx.activity.compose.rememberLauncherForActivityResult','import androidx.activity.result.contract.ActivityResultContracts','import androidx.compose.foundation.Image','import androidx.compose.foundation.clickable','import androidx.compose.foundation.background','import androidx.compose.foundation.shape.RoundedCornerShape','import androidx.compose.ui.Alignment','import androidx.compose.ui.draw.clip','import androidx.compose.ui.graphics.Color','import androidx.compose.ui.graphics.asImageBitmap','import androidx.compose.ui.layout.ContentScale','import androidx.compose.ui.text.font.FontWeight','import java.io.ByteArrayOutputStream','import java.text.SimpleDateFormat','import java.util.Date','import java.util.Locale']:
        if imp not in s: s = s.replace('import android.content.ContentValues', imp + '\nimport android.content.ContentValues', 1)
    # fast model constants
    s = sub(s, r'(const val MODEL_SIZE = 1117320736L)', r'''\1
const val FAST_MODEL_NAME = "Qwen2.5-0.5B-Instruct Q4_K_M (GGUF)"
const val FAST_MODEL_URL = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf"
const val FAST_MODEL_SIZE = 491400032L''', 'fast constants')
    s = sub(s, r'data class OfflineState\([^)]*\)', 'data class OfflineState(val ready: Boolean = false, val downloading: Boolean = false, val progress: Float = 0f, val downloadedBytes: Long = 0, val message: String = "", val fastReady: Boolean = false, val qualityReady: Boolean = false, val fastSelected: Boolean = true)', 'OfflineState')
    manager = r'''object OfflineModelManager {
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
scope.launch { delay(1200); try { LlamaBridge.nativePreload(f.absolutePath) } catch (e: Throwable) { preloadedPath = "" } }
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

class TokenCallback'''
    s = sub(s, r'object OfflineModelManager \{.*?\n\}\n\nclass TokenCallback', manager, 'manager replace', re.S)
    s = sub(s, r'(external fun nativeGenerate[^\n]*\n)', r'''\1external fun nativePreload(modelPath: String): String
''', 'nativePreload decl')
    s = s.replace('history.takeLast(8)', 'history.takeLast(4)')
    s = s.replace('m.text.take(3000)', 'm.text.take(1200)')
    s = sub(s, r'sb\.append\("<\|im_start\|>system\\n[^"]*"\)', 'sb.append("<|im_start|>system\\nأنت GOBLE OFFLINE، مساعد يعمل على الجهاز. أجب باختصار ووضوح وبنفس لغة المستخدم.<|im_end|>\\n")', 'short system prompt')
    write(p, s)

# ---------- convert: name + icon, save into APK files ----------
s = read(p)
if 'BuiltApkStore' not in s:
    s = s.replace('suspend fun convertAndInstall(context: Context, name: String, html: String, onStatus: (String, Float) -> Unit) {', 'suspend fun convertAndInstall(context: Context, name: String, html: String, iconBase64: String = "", onStatus: (String, Float) -> Unit): File {')
    s = s.replace('val body = JSONObject().put("name", name).put("html", html).put("platform", "android")', 'val body = JSONObject().put("name", name).put("html", html).put("platform", "android").put("icon", iconBase64)')
    s = s.replace('val outFile = File(context.cacheDir, name.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".apk")', 'val outFile = File(BuiltApkStore.dir(context), name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "app" } + ".apk")')
    s = sub(s, r'(onStatus\("تم التنزيل[^"]*", 1f\))', r'''\1
return outFile''', 'convert return file')
    dialog = r'''@Composable
fun ConvertToApkDialog(name: String, html: String, onDismiss: () -> Unit) {
val context = LocalContext.current
val scope = rememberCoroutineScope()
var appName by remember { mutableStateOf(name.removeSuffix(".html").removeSuffix(".htm")) }
var icon by remember { mutableStateOf<Bitmap?>(null) }
var status by remember { mutableStateOf("") }
var progress by remember { mutableFloatStateOf(0f) }
var busy by remember { mutableStateOf(false) }
var doneFile by remember { mutableStateOf<File?>(null) }
val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
if (uri != null) { try { val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }; if (raw != null) { val side = minOf(raw.width, raw.height); val cropped = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side); icon = Bitmap.createScaledBitmap(cropped, 512, 512, true) } } catch (e: Exception) { status = "تعذر قراءة الصورة" } }
}
AlertDialog(onDismissRequest = { if (!busy) onDismiss() }, title = { Text("بناء APK") }, text = { Column {
OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("اسم التطبيق") }, singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
Spacer(Modifier.height(12.dp))
Row(verticalAlignment = Alignment.CenterVertically) {
if (icon != null) Image(bitmap = icon!!.asImageBitmap(), contentDescription = "icon", modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
else Box(modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) { Text("G", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
Spacer(Modifier.width(12.dp))
Column { Text(if (icon != null) "أيقونة من المعرض" else "الأيقونة الافتراضية", style = MaterialTheme.typography.bodyMedium); Text("اختر صورة أو اترك الافتراضية", style = MaterialTheme.typography.bodySmall) }
}
Spacer(Modifier.height(8.dp))
Row {
OutlinedButton(onClick = { picker.launch("image/*") }, enabled = !busy) { Text("🖼 من المعرض") }
Spacer(Modifier.width(8.dp))
OutlinedButton(onClick = { icon = null }, enabled = !busy && icon != null) { Text("الافتراضية") }
}
if (status.isNotEmpty()) { Spacer(Modifier.height(12.dp)); Text(status, style = MaterialTheme.typography.bodySmall) }
if (busy) { Spacer(Modifier.height(8.dp)); LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth()) }
if (doneFile != null) Text("حُفظ في Outputs ← APK files", style = MaterialTheme.typography.bodySmall)
} }, confirmButton = {
if (doneFile != null) Button(onClick = { BuiltApkStore.install(context, doneFile!!) }) { Text("تثبيت") }
else Button(enabled = !busy && appName.isNotBlank(), onClick = {
busy = true; status = "بدء البناء…"
scope.launch { try { val iconB64 = icon?.let { bmp -> val baos = ByteArrayOutputStream(); bmp.compress(Bitmap.CompressFormat.PNG, 100, baos); Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP) } ?: ""; doneFile = HtmlConvert.convertAndInstall(context, appName.trim(), html, iconB64) { st, pr -> status = st; progress = pr } } catch (e: Exception) { status = "خطأ: " + (e.message ?: e.toString()) }; busy = false }
}) { Text("بناء APK") }
}, dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("إغلاق") } })
}

object BuiltApkStore {
fun dir(context: Context): File = File(context.filesDir, "apk_files").apply { mkdirs() }
fun list(context: Context): List<File> = dir(context).listFiles { f -> f.extension.equals("apk", true) }?.sortedByDescending { it.lastModified() } ?: emptyList()
fun install(context: Context, file: File) { val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file); context.startActivity(Intent(Intent.ACTION_VIEW).apply { setDataAndType(uri, "application/vnd.android.package-archive"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK) }) }
fun share(context: Context, file: File) { val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file); val send = Intent(Intent.ACTION_SEND).apply { type = "application/vnd.android.package-archive"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }; context.startActivity(Intent.createChooser(send, file.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
fun BuiltApkSection() {
val context = LocalContext.current
var expanded by remember { mutableStateOf(false) }
var refresh by remember { mutableIntStateOf(0) }
val files = remember(expanded, refresh) { BuiltApkStore.list(context) }
Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) { Column(modifier = Modifier.padding(14.dp)) {
Row(modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
Text("📦", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.width(10.dp))
Column(modifier = Modifier.weight(1f)) { Text("APK files", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); Text("ملفات APK المبنية · " + files.size, style = MaterialTheme.typography.bodySmall) }
Text(if (expanded) "⌃" else "⌄", style = MaterialTheme.typography.titleLarge)
}
if (expanded) {
Spacer(Modifier.height(8.dp))
if (files.isEmpty()) Text("لا توجد ملفات APK بعد. افتح ملف HTML ثم اضغط «بناء APK».", style = MaterialTheme.typography.bodySmall)
files.forEach { f ->
Row(modifier = Modifier.fillMaxWidth().clickable { BuiltApkStore.install(context, f) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
Column(modifier = Modifier.weight(1f)) { Text(f.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold); Text(String.format(Locale.US, "%.1f MB", f.length() / 1048576.0) + " · " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(f.lastModified())), style = MaterialTheme.typography.bodySmall) }
TextButton(onClick = { BuiltApkStore.share(context, f) }) { Text("مشاركة") }
TextButton(onClick = { f.delete(); refresh++ }) { Text("حذف") }
}
}
}
} }
}
'''
    s = sub(s, r'@Composable\nfun ConvertToApkDialog\(.*?^\}\n', dialog, 'convert dialog replace', re.S | re.M)
    card = r'''@Composable
fun OfflineModelCard() {
val context = LocalContext.current
LaunchedEffect(Unit) { OfflineModelManager.init(context) }
val st by OfflineModelManager.state.collectAsState()
Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) { Column(modifier = Modifier.padding(16.dp)) {
Text("GOBLE OFFLINE — نموذج دون إنترنت", style = MaterialTheme.typography.titleMedium)
Text("السريع 0.5B (0.49GB) موصى به للهواتف الضعيفة: ردود أسرع بكثير. الجودة 1.5B (1.12GB) أذكى لكن أبطأ.", style = MaterialTheme.typography.bodySmall)
Spacer(Modifier.height(8.dp))
Row {
FilterChip(selected = st.fastSelected, onClick = { OfflineModelManager.setFast(context, true) }, label = { Text("⚡ سريع 0.5B" + if (st.fastReady) " ✓" else "") })
Spacer(Modifier.width(8.dp))
FilterChip(selected = !st.fastSelected, onClick = { OfflineModelManager.setFast(context, false) }, label = { Text("جودة 1.5B" + if (st.qualityReady) " ✓" else "") })
}
Spacer(Modifier.height(8.dp))
if (st.downloading || st.progress > 0f) LinearProgressIndicator(progress = { st.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
if (st.message.isNotEmpty()) Text(st.message, style = MaterialTheme.typography.bodySmall)
Row {
val needDownload = if (st.fastSelected) !st.fastReady else !st.qualityReady
if (needDownload && !st.downloading) Button(onClick = { OfflineModelManager.download(context, st.fastSelected) }) { Text(if (st.fastSelected) "تنزيل السريع 0.49GB" else "تنزيل 1.12GB") }
if (st.downloading) OutlinedButton(onClick = { OfflineModelManager.cancel() }) { Text("إيقاف مؤقت") }
if (st.ready) { Spacer(Modifier.width(8.dp)); OutlinedButton(onClick = { OfflineModelManager.delete(context) }) { Text("حذف النماذج") } }
}
} }
}
'''
    s = sub(s, r'@Composable\nfun OfflineModelCard\(\).*?^\}\n', card, 'offline card replace', re.S | re.M)
    write(p, s)

# ---------- Outputs + preview ----------
p = 'app/src/main/java/com/example/ui/screens/GobleArtifactsScreen.kt'
s = read(p)
if 'BuiltApkSection()' not in s:
    if 'import com.example.extra.BuiltApkSection' not in s:
        s = sub(s, r'(import com\.example\.extra\.ConvertToApkDialog\n)', r'''\1import com.example.extra.BuiltApkSection
''', 'import BuiltApkSection')
    s = re.sub(r'.*convertMenuArtifact.*\n', '', s)  # no convert option in Outputs list
    s = sub(s, r'(Text\("OUTPUTS[^\n]*\n)', r'''\1            BuiltApkSection()
''', 'APK files section in Outputs')
    # editor: build button state + full-bleed preview
    s = sub(s, r'(var previewMode[^\n]*\n)', r'''\1    var showConvert by remember { mutableStateOf(false) }
''', 'showConvert state')
    idx = s.find('fun ArtifactCanvasEditor')
    if idx >= 0:
        head, tail = s[:idx], s[idx:]
        tail = tail.replace('.padding(horizontal = 14.dp)', '.padding(horizontal = if (previewMode) 0.dp else 14.dp)', 1)
        s = head + tail
    preview = r'''if (previewMode) {
Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
if (isHtml) IsolatedHtmlWebView(html = draft) else MarkdownText(markdown = draft, modifier = Modifier.padding(16.dp))
}
FilledTonalButton(onClick = { previewMode = false }, modifier = Modifier.align(Alignment.TopStart).padding(10.dp)) { Text("✎ تحرير") }
if (isHtml) FilledTonalButton(onClick = { showConvert = true }, modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)) { Text("📦 بناء APK") }
}
if (showConvert) ConvertToApkDialog(name = artifact.title, html = draft, onDismiss = { showConvert = false })
}'''
    s = sub(s, r'if \(previewMode\) \{\s*Surface\(modifier = Modifier\.weight\(1f\)\.fillMaxWidth\(\), shape = RoundedCornerShape\(16\.dp\), color = Color\.White\) \{\s*if \(isHtml\) IsolatedHtmlWebView\(html = draft\)\s*else MarkdownText\(markdown = draft, modifier = Modifier\.padding\(16\.dp\)\)\s*\}\s*\}', preview, 'full-screen preview branch')
    webview = r'''fun previewHtmlDocument(html: String): String {
val inject = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">" +
"<style>html,body{margin:0!important;padding:0!important;width:100%!important;min-height:100%!important;box-sizing:border-box}*,*:before,*:after{box-sizing:border-box}body{min-height:100dvh;display:flex;flex-direction:column;align-items:center;justify-content:center;overflow-x:auto}body>*{max-width:100vw}img,canvas,video,table,iframe{max-width:100%!important}</style>"
var doc = html.replace(Regex("(?i)<meta[^>]*name\\s*=\\s*[\"']viewport[\"'][^>]*>"), "")
doc = when {
doc.contains("</head>", true) -> doc.replaceFirst(Regex("(?i)</head>"), inject + "</head>")
doc.contains("<head", true) -> doc.replaceFirst(Regex("(?i)(<head[^>]*>)"), "\$1" + inject)
doc.contains("<html", true) -> doc.replaceFirst(Regex("(?i)(<html[^>]*>)"), "\$1<head>" + inject + "</head>")
else -> "<!doctype html><html><head>" + inject + "</head><body>" + doc + "</body></html>"
}
return doc
}

@Composable
fun IsolatedHtmlWebView(html: String) {
AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
WebView(ctx).apply {
layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
setBackgroundColor(android.graphics.Color.WHITE)
settings.javaScriptEnabled = true
settings.domStorageEnabled = true
settings.allowFileAccess = false
settings.allowContentAccess = false
settings.useWideViewPort = true
settings.loadWithOverviewMode = true
settings.textZoom = 100
settings.setSupportZoom(true)
settings.builtInZoomControls = false
settings.displayZoomControls = false
settings.layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
isVerticalScrollBarEnabled = true
isHorizontalScrollBarEnabled = true
overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
webViewClient = object : WebViewClient() {
override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
val scheme = request?.url?.scheme?.lowercase() ?: return true
return scheme != "about" && scheme != "data" && scheme != "blob"
}
}
tag = 0
}
}, update = { wv ->
val doc = previewHtmlDocument(html)
val key = doc.hashCode()
if (wv.tag != key) { wv.tag = key; wv.loadDataWithBaseURL("about:blank", doc, "text/html", "UTF-8", null) }
})
}
'''
    s = sub(s, r'@Composable\nfun IsolatedHtmlWebView\(.*?^\}\n', webview, 'webview replace', re.S | re.M)
    for imp in ['import android.view.View','import android.view.ViewGroup','import android.webkit.WebResourceRequest','import android.webkit.WebSettings']:
        if imp not in s: s = s.replace('import android.webkit.WebView', imp + '\nimport android.webkit.WebView', 1)
    write(p, s)

# ---------- worker: icon pass-through + version ----------
p = 'worker/src/index.ts'
s = read(p)
if 'b.icon' not in s:
    s = sub(s, r'(const job = \{(?![^}]*icon:)[^}]*)(\};)', r'''\1, icon: typeof b.icon === "string" && b.icon.length < 700000 ? b.icon : "" \2''', 'worker icon field')
s = re.sub(r'1\.4\.[1-6]', '1.4.8', s)
s = re.sub(r'(v)1\.4(?=[/"\'])', r'\g<1>1.4.8', s)
s = re.sub(r'(GOBLE-)v?1\.4(?=\.(?:apk|ipa))', r'\g<1>v1.4.8', s)
s = s.replace('long-press any HTML output in Outputs to convert it to APK (Android) or IPA (iPhone)', 'open an HTML file and tap Build APK to choose app name and icon (gallery or default); built files appear in Outputs under APK files / IPA files')
write(p, s)
print('patch_v142 done')

# ---------- repair v1: fix literal backrefs + missed Outputs changes ----------
BS = chr(92)
p = 'app/src/main/java/com/example/extra/GobleExtra.kt'
s = read(p)
s = s.replace(BS + '1external fun nativePreload', 'external fun nativeGenerate(modelPath: String, prompt: String, callback: TokenCallback): String\nexternal fun nativePreload')
s = re.sub(r'(?m)^' + re.escape(BS) + r'1\s*\n', '', s)
if 'const val MODEL_SIZE' not in s:
    s = s.replace('const val FAST_MODEL_NAME', 'const val MODEL_SIZE = 1117320736L\nconst val FAST_MODEL_NAME', 1)
s = s.replace('withContext(Dispatchers.IO) {\nval body = JSONObject().put("name"', 'return withContext(Dispatchers.IO) {\nval body = JSONObject().put("name"')
s = s.replace('return outFile\nwithContext(Dispatchers.Main)', 'withContext(Dispatchers.Main)')
if 'outFile\n}' not in s and 'val uri = FileProvider' in s:
    s = sub(s, r'(context\.startActivity\(installIntent\)\n)(\})', r'''\1outFile
\2''', 'convert outFile return')
write(p, s)

p = 'app/src/main/java/com/example/ui/screens/GobleArtifactsScreen.kt'
s = read(p)
s = s.replace(BS + '1import com.example.extra.BuiltApkSection', 'import com.example.extra.BuiltApkSection')
s = s.replace(BS + '1    var showConvert', 'var previewMode by remember { mutableStateOf(true) }\n    var showConvert')
if 'BuiltApkSection()' not in s:
    s = s.replace('if (filteredEntries.isEmpty()) {', 'item { BuiltApkSection() }\n            if (filteredEntries.isEmpty()) {', 1)
s = re.sub(r'.*convertArtifact.*\n', '', s)
s = s.replace('.padding(horizontal = 14.dp, vertical = 10.dp)', '.padding(horizontal = if (previewMode) 0.dp else 14.dp, vertical = if (previewMode) 0.dp else 10.dp)', 1)
if 'showConvert = true' not in s:
    s = sub(s, r'(IsolatedHtmlWebView\(htmlContent = previewText, modifier = Modifier\.weight\(1f\)\.fillMaxWidth\(\)\))', r'''\1
                        Button(onClick = { showConvert = true }, modifier = Modifier.fillMaxWidth().padding(10.dp)) { Text("📦 بناء APK — الاسم والأيقونة") }
                        if (showConvert) ConvertToApkDialog(name = artifact.title, html = previewText, onDismiss = { showConvert = false })''', 'editor build button')
web2 = r'''fun previewHtmlDocument(html: String): String {
val inject = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">" + "<style>html,body{margin:0!important;padding:0!important;width:100%!important;min-height:100%!important;box-sizing:border-box}*,*:before,*:after{box-sizing:border-box}body{min-height:100dvh;display:flex;flex-direction:column;align-items:center;justify-content:center;overflow-x:auto}body>*{max-width:100vw}img,canvas,video,table,iframe{max-width:100%!important}</style>"
var doc = html.replace(Regex("(?i)<meta[^>]*name\\s*=\\s*[\"']viewport[\"'][^>]*>"), "")
doc = when {
doc.contains("</head>", true) -> doc.replaceFirst(Regex("(?i)</head>"), inject + "</head>")
doc.contains("<head", true) -> doc.replaceFirst(Regex("(?i)(<head[^>]*>)"), "$1" + inject)
doc.contains("<html", true) -> doc.replaceFirst(Regex("(?i)(<html[^>]*>)"), "$1<head>" + inject + "</head>")
else -> "<!doctype html><html><head>" + inject + "</head><body>" + doc + "</body></html>"
}
return doc
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun IsolatedHtmlWebView(htmlContent: String, modifier: Modifier = Modifier) {
AndroidView(modifier = modifier, factory = { ctx ->
WebView(ctx).apply {
layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
setBackgroundColor(android.graphics.Color.WHITE)
settings.javaScriptEnabled = true
settings.domStorageEnabled = true
settings.allowFileAccess = false
settings.allowContentAccess = false
settings.useWideViewPort = true
settings.loadWithOverviewMode = true
settings.textZoom = 100
settings.setSupportZoom(true)
settings.builtInZoomControls = false
settings.displayZoomControls = false
settings.layoutAlgorithm = WebSettings.LayoutAlgorithm.NORMAL
isVerticalScrollBarEnabled = true
isHorizontalScrollBarEnabled = true
overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
webViewClient = object : WebViewClient() {
override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
val scheme = request?.url?.scheme?.lowercase() ?: return true
return scheme != "about" && scheme != "data" && scheme != "blob"
}
}
tag = 0
}
}, update = { wv ->
val doc = previewHtmlDocument(htmlContent)
val key = doc.hashCode()
if (wv.tag != key) { wv.tag = key; wv.loadDataWithBaseURL("about:blank", doc, "text/html", "UTF-8", null) }
})
}
'''
if 'previewHtmlDocument' not in s:
    s = sub(s, r'@SuppressLint\("SetJavaScriptEnabled"\)\s*@Composable\s*private fun IsolatedHtmlWebView\(.*?^\}\n', web2, 'webview repair', re.S | re.M)
write(p, s)

p = 'worker/src/index.ts'
s = read(p)
s = s.replace(BS + '1, icon:', ', icon:').replace('" ' + BS + '2;', '" };').replace(BS + '2;', '};')
write(p, s)
print('repair v1 done')

# repair v2
for p in ['app/src/main/java/com/example/extra/GobleExtra.kt', 'app/src/main/java/com/example/ui/screens/GobleArtifactsScreen.kt']:
    s = read(p)
    s = re.sub(r'(?m)^[ \t]*' + re.escape(BS) + r'[12][ \t]*\n', '', s)
    s = s.replace(BS + '1', '').replace(BS + '2', '')
    write(p, s)
p = 'app/src/main/java/com/example/extra/GobleExtra.kt'
s = read(p)
s = re.sub(r'(suspend fun convertAndInstall[^\{]*\{\s*)withContext\(Dispatchers\.IO\)', r'\1return withContext(Dispatchers.IO)', s)
s = s.replace('return outFile\nwithContext(Dispatchers.Main)', 'withContext(Dispatchers.Main)')
if '\noutFile\n}' not in s:
    s = sub(s, r'(context\.startActivity\(intent\)\n)(\})', r'''\1outFile
\2''', 'convert return v2')
write(p, s)
print('repair v2 done')


# repair v3
p = 'app/src/main/java/com/example/ui/screens/GobleArtifactsScreen.kt'
s = read(p)
s = s.replace('var selectedGroupId by remember { mutableStateOf<String?>(null) }\n}\n}\n', 'var selectedGroupId by remember { mutableStateOf<String?>(null) }\n')
if 'import com.example.extra.BuiltApkSection' not in s:
    s = s.replace('import com.example.R\n', 'import com.example.R\nimport com.example.extra.BuiltApkSection\nimport com.example.extra.ConvertToApkDialog\n', 1)
if 'item { BuiltApkSection() }' not in s:
    anchor = '        item {\n            Column(\n                modifier = Modifier\n                    .fillMaxWidth()\n                    .widthIn(max = 720.dp),'
    s = s.replace(anchor, '        item { BuiltApkSection() }\n' + anchor, 1)
if 'ConvertToApkDialog(name = activeVersion.title' not in s:
    anchor = '                    IsolatedHtmlWebView(\n                        htmlContent = editorValue.text,\n                        modifier = Modifier.weight(1f).fillMaxWidth(),\n                    )'
    s = s.replace(anchor, anchor + '\n                    Button(onClick = { showConvert = true }, modifier = Modifier.fillMaxWidth().padding(10.dp)) { Text("📦 بناء APK — الاسم والأيقونة") }\n                    if (showConvert) ConvertToApkDialog(name = activeVersion.title, html = editorValue.text, onDismiss = { showConvert = false })', 1)
write(p, s)
print('repair v3 done')


# repair v4
p = 'app/src/main/java/com/example/ui/screens/GobleArtifactsScreen.kt'
s = read(p)
s = re.sub(r'(var selectedGroupId[^\n]*\n)\s*\}\n\s*\}\n', lambda m: m.group(1), s)
if 'import com.example.extra.ConvertToApkDialog' not in s:
    s = s.replace('import com.example.extra.BuiltApkSection\n', 'import com.example.extra.BuiltApkSection\nimport com.example.extra.ConvertToApkDialog\n', 1)
if 'ConvertToApkDialog(name = activeVersion.title' not in s:
    btn = '\n                    Button(onClick = { showConvert = true }, modifier = Modifier.fillMaxWidth().padding(10.dp)) { Text("📦 بناء APK — الاسم والأيقونة") }\n                    if (showConvert) ConvertToApkDialog(name = activeVersion.title, html = editorValue.text, onDismiss = { showConvert = false })'
    s = re.sub(r'(IsolatedHtmlWebView\(\s*htmlContent = editorValue\.text,\s*modifier = Modifier\.weight\(1f\)\.fillMaxWidth\(\),\s*\))', lambda m: m.group(1) + btn, s, count=1)
write(p, s)
p = 'app/src/main/java/com/example/extra/GobleExtra.kt'
s = read(p)
s = s.replace('return outFile\nwithContext(Dispatchers.Main)', 'withContext(Dispatchers.Main)')
if '        outFile\n    }' not in s:
    s = s.replace('context.startActivity(intent)\n        }\n', 'context.startActivity(intent)\n        }\n        outFile\n', 1)
write(p, s)
print('repair v4 done')


# repair v5
p = 'app/src/main/java/com/example/extra/GobleExtra.kt'
s = read(p)
s = re.sub(r'(?m)^return outFile\n', '', s)
if not re.search(r'(?m)^\s+outFile$', s):
    s = re.sub(r'(context\.startActivity\(intent\)\n\s*\}\n)', lambda m: m.group(1) + '        outFile\n', s, count=1)
write(p, s)
print('repair v5 done'); p='app/src/main/java/com/example/ui/screens/GobleArtifactsScreen.kt'; s=read(p); _d='    var showConvert by remember { mutableStateOf(false) }'+chr(10); s=s.replace(_d+_d,_d); s=s.replace(_d+_d,_d); write(p,s); print('repair v6 dedupe showConvert done')
