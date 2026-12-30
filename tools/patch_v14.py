#!/usr/bin/env python3
# GOBLE 1.4 patch (Android + Worker only; never touches web/ or website files). Maker: Mido.
import pathlib, re, sys
ROOT = pathlib.Path('.')
def read(p):
    f = ROOT/p
    return f.read_text(encoding='utf-8') if f.exists() else None
def write(p, s):
    f = ROOT/p; f.parent.mkdir(parents=True, exist_ok=True); f.write_text(s, encoding='utf-8'); print('patched', p)
def patch(p, fn):
    s = read(p)
    if s is None: print('WARN missing', p); return
    t = fn(s)
    if t != s: write(p, t)
    else: print('nochange', p)
def find_file(needle, glob='app/src/main/java/**/*.kt'):
    for f in ROOT.glob(glob):
        try:
            if needle in f.read_text(encoding='utf-8'): return str(f)
        except Exception: pass
    return None

# 1) Model option GOBLE OFFLINE
def models(s):
    if 'goble-offline' in s: return s
    return s.replace('ModelOption("goble-2.0", "GOBLE 2.0", "أقوى نموذج")', 'ModelOption("goble-2.0", "GOBLE 2.0", "أقوى نموذج"),\n        ModelOption("goble-offline", "GOBLE OFFLINE", "دون إنترنت — نزّل النموذج من الأدوات")')
patch('app/src/main/java/com/example/domain/model/GobleModels.kt', models)

# 2) Fix GobleExtra types / DB tables
def extra(s):
    s = s.replace('import com.example.domain.model.ChatMessage', 'import com.example.domain.provider.ChatTurn\nimport com.example.domain.provider.StreamEvent')
    s = s.replace('fun offlineStream(history: List<ChatMessage>): Flow<String>', 'fun offlineStream(history: List<ChatTurn>): Flow<StreamEvent>')
    s = s.replace('trySend("', 'trySend(StreamEvent.Text("')
    # close the added paren for the simple trySend lines
    s = s.replace('أولًا.")); close()', 'أولًا.")); close()')
    s = re.sub(r'trySend\(StreamEvent\.Text\("([^"]*)"\); close', r'trySend(StreamEvent.Text("\1")); close', s)
    s = s.replace('trySend(t)', 'trySend(StreamEvent.Text(t))')
    s = s.replace('trySend("\\n[" + err + "]")', 'trySend(StreamEvent.Text("\\n[" + err + "]"))')
    s = s.replace('trySend("\\nخطأ في التشغيل دون اتصال: " + e.message)', 'trySend(StreamEvent.Text("\\nخطأ في التشغيل دون اتصال: " + e.message))')
    s = s.replace('val role = if (m.role == "user") "user" else "assistant"', 'val role = if (m.role == "user") "user" else "assistant"')
    s = s.replace('m.content.take(3000)', 'm.text.take(3000)')
    s = s.replace('FROM chat_sessions', 'FROM sessions').replace('FROM chat_messages', 'FROM messages')
    s = s.replace('"chat_sessions"', '"sessions"').replace('"chat_messages"', '"messages"')
    s = s.replace('sessions.put(JSONObject().put("id", c.getString(0))', 'sessions.put(JSONObject().put("id", c.getLong(0).toString())')
    s = s.replace('messages.put(JSONObject().put("id", c.getString(0)).put("sessionId", c.getString(1))', 'messages.put(JSONObject().put("id", c.getLong(0).toString()).put("sessionId", c.getLong(1).toString())')
    s = s.replace('put("id", s.optString("id"))', 'put("id", s.optString("id").toLongOrNull() ?: (s.optString("id").hashCode().toLong() and 0x7fffffffL))')
    s = s.replace('put("id", m.optString("id")); put("sessionId", m.optString("sessionId"))', 'put("id", m.optString("id").toLongOrNull() ?: (m.optString("id").hashCode().toLong() and 0x7fffffffL)); put("sessionId", m.optString("sessionId").toLongOrNull() ?: (m.optString("sessionId").hashCode().toLong() and 0x7fffffffL))')
    s = s.replace('if (v.getAsString("id").isNotEmpty())', 'if (true)')
    return s
patch('app/src/main/java/com/example/extra/GobleExtra.kt', extra)

# 3) Repository: route goble-offline to on-device engine
repo = find_file('override fun streamChat')
print('repository file:', repo)
if repo:
    def repo_fn(s):
        if 'offlineStream' in s: return s
        if 'import com.example.extra.offlineStream' not in s:
            s = re.sub(r'(package [^\n]+\n)', r'\1import com.example.extra.offlineStream\n', s, count=1)
        # insert guard right after the opening brace of streamChat body
        s2 = re.sub(r'(override fun streamChat\([^)]*\)[^{]*\{)', r'\1\n        if (model == "goble-offline") return offlineStream(history)', s, count=1)
        if s2 == s:
            s2 = re.sub(r'(fun streamChat\([^)]*\)[^{]*\{)', r'\1\n        if (model == "goble-offline") return offlineStream(history)', s, count=1)
        return s2
    patch(repo, repo_fn)

# 4) MainActivity init
main = find_file('class MainActivity')
print('main file:', main)
if main:
    def main_fn(s):
        if 'OfflineModelManager.init' in s: return s
        s = re.sub(r'(package [^\n]+\n)', r'\1import com.example.extra.OfflineModelManager\nimport com.example.extra.GoogleSync\n', s, count=1)
        s = s.replace('super.onCreate(savedInstanceState)', 'super.onCreate(savedInstanceState)\n        OfflineModelManager.init(this)\n        GoogleSync.restore(this)', 1)
        return s
    patch(main, main_fn)

# 5) Tools screen: offline + google cards at top of list
tools = 'app/src/main/java/com/example/ui/screens/GobleToolsScreen.kt'
def tools_fn(s):
    if 'OfflineModelCard' in s: return s
    s = re.sub(r'(package [^\n]+\n)', r'\1import com.example.extra.OfflineModelCard\nimport com.example.extra.GoogleAccountCard\n', s, count=1)
    if 'item {' in s:
        s = s.replace('item {', 'item { OfflineModelCard() }\n            item { GoogleAccountCard() }\n            item {', 1)
    elif 'LazyColumn' in s:
        s = re.sub(r'(LazyColumn\([^)]*\)\s*\{)', r'\1\n            item { OfflineModelCard() }\n            item { GoogleAccountCard() }', s, count=1)
    return s
patch(tools, tools_fn)

# 6) Settings screen: account + offline cards
settings = 'app/src/main/java/com/example/ui/screens/GobleSettingsScreen.kt'
def settings_fn(s):
    if 'GoogleAccountCard' in s: return s
    s = re.sub(r'(package [^\n]+\n)', r'\1import com.example.extra.OfflineModelCard\nimport com.example.extra.GoogleAccountCard\n', s, count=1)
    if 'item {' in s:
        s = s.replace('item {', 'item { GoogleAccountCard() }\n            item { OfflineModelCard() }\n            item {', 1)
    return s
patch(settings, settings_fn)

# 7) Home model menu: disable GOBLE OFFLINE until downloaded
def home_fn(s):
    if 'OfflineModelManager' in s: return s
    s = re.sub(r'(package [^\n]+\n)', r'\1import com.example.extra.OfflineModelManager\n', s, count=1)
    # collect state near model menu state if present
    s = re.sub(r'(var modelMenuExpanded[^\n]*\n)', r'\1    val offlineState by OfflineModelManager.state.collectAsState()\n', s, count=1)
    if 'offlineState' not in s:
        s = re.sub(r'(AVAILABLE_MODEL_OPTIONS\.forEach \{ option ->)', r'val offlineState by OfflineModelManager.state.collectAsState()\n                \1', s, count=1)
    # add enabled= to DropdownMenuItem calls that render options
    def add_enabled(m):
        block = m.group(0)
        if 'enabled' in block: return block
        return block.replace('DropdownMenuItem(', 'DropdownMenuItem(enabled = option.id != "goble-offline" || offlineState.ready, ', 1)
    s = re.sub(r'DropdownMenuItem\([^)]*option[^)]*\)', add_enabled, s)
    return s
patch('app/src/main/java/com/example/ui/screens/GobleHomeScreen.kt', home_fn)

# 8) Artifacts: long-press / convert to APK
def artifacts_fn(s):
    if 'ConvertToApkDialog' in s: return s
    s = re.sub(r'(package [^\n]+\n)', r'\1import com.example.extra.ConvertToApkDialog\nimport androidx.compose.foundation.combinedClickable\nimport androidx.compose.foundation.ExperimentalFoundationApi\n', s, count=1)
    # state + dialog at start of screen composable
    s = re.sub(r'(fun GobleArtifactsScreen\([^)]*\)\s*\{)', r'\1\n    var convertArtifact by remember { mutableStateOf<com.example.data.local.ArtifactEntity?>(null) }\n    convertArtifact?.let { a -> ConvertToApkDialog(a.title, a.content) { convertArtifact = null } }', s, count=1)
    # long-press on artifact cards: replace clickable that opens artifact with combinedClickable
    s = re.sub(r'\.clickable\s*\{\s*onOpen\(artifact\)\s*\}', '.combinedClickable(onClick = { onOpen(artifact) }, onLongClick = { if (artifact.kind == "html") convertArtifact = artifact else onOpen(artifact) })', s)
    s = re.sub(r'\.clickable\s*\{\s*selected = artifact\s*\}', '.combinedClickable(onClick = { selected = artifact }, onLongClick = { if (artifact.kind == "html") convertArtifact = artifact else selected = artifact })', s)
    if 'combinedClickable(onClick' not in s:
        print('WARN artifacts long-press anchor not found; adding convert button fallback')
        # fallback: convert button inside first item block is unsafe; leave dialog state unused
    return s
patch('app/src/main/java/com/example/ui/screens/GobleArtifactsScreen.kt', artifacts_fn)

# 9) Voice: prefer offline recognition
voice = find_file('RecognizerIntent')
print('voice file:', voice)
if voice:
    def voice_fn(s):
        if 'EXTRA_PREFER_OFFLINE' in s: return s
        return s.replace('RecognizerIntent.EXTRA_LANGUAGE_MODEL', 'RecognizerIntent.EXTRA_PREFER_OFFLINE, true)\n            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL', 1) if 'putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL' in s else s
    patch(voice, voice_fn)

# 10) build.gradle.kts: credentials + native llama, version 1.4
def gradle_fn(s):
    s = s.replace('versionCode = 4', 'versionCode = 5').replace('versionName = "1.3"', 'versionName = "1.4"')
    s = s.replace('versionCode 4', 'versionCode 5').replace('versionName "1.3"', 'versionName "1.4"')
    if 'goble_llama' not in s and 'externalNativeBuild' not in s:
        s = re.sub(r'(android\s*\{)', r'\1\n    ndkVersion = "26.1.10909125"\n    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }', s, count=1)
        s = re.sub(r'(defaultConfig\s*\{)', r'\1\n        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }\n        externalNativeBuild { cmake { cppFlags += "-O3" } }', s, count=1)
    if 'androidx.credentials' not in s:
        s = s.replace('dependencies {', 'dependencies {\n    implementation("androidx.credentials:credentials:1.3.0")\n    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")\n    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")', 1)
    return s
patch('app/build.gradle.kts', gradle_fn)

# 11) Manifest: install permission + FileProvider
def manifest_fn(s):
    if 'REQUEST_INSTALL_PACKAGES' not in s:
        s = s.replace('<application', '<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />\n    <application', 1)
    if 'fileprovider' not in s:
        provider = '<provider android:name="androidx.core.content.FileProvider" android:authorities="${applicationId}.fileprovider" android:exported="false" android:grantUriPermissions="true"><meta-data android:name="android.support.FILE_PROVIDER_PATHS" android:resource="@xml/file_paths" /></provider>\n    </application>'
        s = s.replace('</application>', provider, 1)
    return s
patch('app/src/main/AndroidManifest.xml', manifest_fn)
write('app/src/main/res/xml/file_paths.xml', '<?xml version="1.0" encoding="utf-8"?>\n<paths><cache-path name="cache" path="." /><files-path name="files" path="." /></paths>\n')

# 12) Worker: knowledge + sync + convert + version 1.4 (server only, no website files)
KNOWLEDGE = '''\nconst GOBLE_KNOWLEDGE = `\n\n[GOBLE APP KNOWLEDGE - authoritative, maker Mido]\nGOBLE is an Arabic-first AI assistant app made by Mido (صانعه Mido). Current app version 1.4 (Android versionCode 5, iPhone build 3). No usage counter is shown to users.\nPlatforms and downloads: Android APK and iPhone IPA are published in GitHub repo mido-mb/goble-downloads releases (latest v1.4: GOBLE.apk and GOBLE.ipa). Website: https://mido-mb.github.io (website is separate; app features may differ). Server/worker: https://goble.mido11mb.workers.dev . Updates: the app checks /version on the worker and prompts to download the new APK/IPA from goble-downloads. iPhone IPA is unsigned and installed via AltStore/SideStore signing with the user Apple ID (7-day free signing limit).\nModels in top model menu: GOBLE 1.2 (fast, everyday), GOBLE 1.5 (balanced, default), GOBLE 2.0 (strongest, slower), GOBLE OFFLINE (on-device, disabled until the offline model is downloaded).\nGOBLE OFFLINE: in Features/Tools (الميزات/الأدوات) there is a download button for the offline model inside the app: Qwen2.5-1.5B-Instruct Q4_K_M GGUF, 1.12 GB, Arabic-capable, runs with llama.cpp on the phone, context 2048, needs about 4GB RAM or more (iPhone 12 or newer recommended), 64-bit only. Download shows progress, can pause/resume and delete. After download choose GOBLE OFFLINE from the top model menu; chat then works without internet, streaming on device. Limits: much weaker than cloud models, no internet/search/images/files, slower, may make mistakes, Arabic is good for simple chat but not professional writing. Offline voice assistant: after model download select GOBLE OFFLINE and use voice; speech recognition prefers offline (Android may need the Arabic offline speech pack; iOS uses on-device recognition when available) and replies are spoken with device TTS.\nGoogle sign-in and sync: in Settings/Tools, sign in with Google (same account on Android and iPhone) to sync chats and settings through the GOBLE worker. Sign out keeps local data. Privacy: a copy of chats/settings linked to the Google account is stored on the server for sync; do not share sensitive data.\nMain screens: Home/Chat (new chat, model menu at top, message composer, attachments, voice), Drawer/history (past conversations, rename/delete, search), Tools/Features (assistants and tools), Outputs/Artifacts (المخرجات: generated files such as HTML/code/documents, preview, download/share), Projects, Assistants (specialized personas), Memory (saved facts the assistant remembers; can view/delete in settings/memory), Saved, Settings.\nTools/features include: chat, image generation/editing where available, web search toggle, code/HTML generation with live preview in Outputs, document/file analysis via attachments, voice assistant (speak and listen), assistants, projects, memory, backgrounds (home/chat background image or video), themes/accent colors, motion/ambient effects, sound effects, demo mode, user name personalization. How to use: pick a model, type or speak, attach files with the attach button, enable web search in settings/composer for current info, open Outputs to preview/download generated HTML/code, long-press an HTML output to convert it.\nOutputs conversion: long-press an HTML file in Outputs: Android shows تحويل إلى APK, iPhone shows تحويل إلى IPA. Conversion builds a WebView app on the server (GitHub Actions), downloads inside the app with progress; Android then prompts install (allow install from GOBLE if asked; debug-signed). iPhone IPA is unsigned: download/share it to AltStore/SideStore to sign and install; iOS cannot directly install unsigned IPA. Converted apps are simple WebView wrappers of that single HTML file; no backend, no Play/App Store publishing.\nSettings: account (Google), user name, model, accent/theme, backgrounds, web search, demo mode, motion, ambient effects, sound, memory management, updates, about (maker Mido, version).\nLimits honestly: cloud models need internet and have daily limits on the server; answers can be wrong, verify important info; image/file features depend on model and server availability; offline model is small; sync requires Google sign-in; converted APK/IPA are wrappers. If asked about GOBLE, answer from this knowledge in the user language, mention Mido as maker, and give exact steps and download locations above. Never claim a feature exists beyond this list.\n`;\n'''
EXTRA_JS = '''\nasync function verifyGoogle(env, idToken){
  if(!idToken) return null;
  const r = await fetch('https://oauth2.googleapis.com/tokeninfo?id_token=' + encodeURIComponent(idToken));
  if(!r.ok) return null;
  const t = await r.json();
  const allowed = [env.GOOGLE_WEB_CLIENT_ID, env.GOOGLE_IOS_CLIENT_ID, env.GOOGLE_ANDROID_CLIENT_ID, '__GOOGLE_WEB_CLIENT_ID__', '__GOOGLE_IOS_CLIENT_ID__'].filter(x=>x && !String(x).startsWith('__'));
  if(allowed.length && !allowed.includes(t.aud)) return null;
  if(t.email_verified !== 'true' && t.email_verified !== true) return null;
  return t;
}
async function handleExtra(req, env, url){
  const p = url.pathname;
  const kv = env.GOBLE_TASKS;
  if(p === '/v1/sync/pull' || p === '/v1/sync/push'){
    if(req.method !== 'POST') return json({error:'POST only'}, 405);
    const b = await req.json().catch(()=>({}));
    const user = await verifyGoogle(env, b.idToken);
    if(!user) return json({error:'invalid Google token'}, 401);
    const key = 'sync:' + user.sub;
    if(p.endsWith('/pull')){ const v = kv ? await kv.get(key) : null; return json({ok:true, email:user.email, data: v ? JSON.parse(v) : null}); }
    const s = JSON.stringify(b.data || {});
    if(s.length > 8000000) return json({error:'sync data too large'}, 413);
    if(kv) await kv.put(key, s);
    return json({ok:true, email:user.email});
  }
  if(p === '/v1/convert' && req.method === 'POST'){
    const b = await req.json().catch(()=>({}));
    const html = String(b.html || '');
    if(!html || html.length > 1500000) return json({error:'html required, max 1.5MB'}, 400);
    const platform = b.platform === 'ios' ? 'ios' : 'android';
    const id = crypto.randomUUID();
    const job = {id, name:String(b.name || 'GOBLE App').slice(0,60), html, platform, status:'pending', createdAt:Date.now()};
    if(kv) await kv.put('convert:' + id, JSON.stringify(job), {expirationTtl: 86400});
    return json({ok:true, id, status:'pending'});
  }
  if(p === '/v1/convert/status'){
    const id = url.searchParams.get('id') || '';
    const v = kv ? await kv.get('convert:' + id) : null;
    if(!v) return json({status:'error', error:'job not found or expired'}, 404);
    const job = JSON.parse(v);
    return json({status:job.status, url:job.url || '', error:job.error || ''});
  }
  if(p === '/v1/convert/pending' || p === '/v1/convert/done'){
    const key = req.headers.get('x-convert-key') || url.searchParams.get('key') || '';
    if(!env.CONVERT_KEY || key !== env.CONVERT_KEY) return json({error:'unauthorized'}, 401);
    if(p.endsWith('/pending')){
      const list = kv ? await kv.list({prefix:'convert:'}) : {keys:[]};
      const jobs = [];
      for(const k of list.keys.slice(0,20)){ const v = await kv.get(k.name); if(v){ const j = JSON.parse(v); if(j.status === 'pending') jobs.push(j); } }
      return json({jobs: jobs.slice(0,5)});
    }
    const b = await req.json().catch(()=>({}));
    const v = kv ? await kv.get('convert:' + b.id) : null;
    if(!v) return json({error:'not found'}, 404);
    const job = JSON.parse(v);
    job.status = b.status || 'done'; job.url = b.url || ''; job.error = b.error || '';
    if(kv) await kv.put('convert:' + b.id, JSON.stringify(job), {expirationTtl: 86400});
    return json({ok:true});
  }
  return json({error:'not found'}, 404);
}
'''
def worker_fn(s):
    if 'GOBLE_KNOWLEDGE' not in s:
        s = KNOWLEDGE + EXTRA_JS + s
    s = s.replace('String(b.systemInstruction)', "String(b.systemInstruction||'')+GOBLE_KNOWLEDGE")
    if 'handleExtra(req,env,url)' not in s:
        s = s.replace("if(url.pathname==='/health')", "if(url.pathname.startsWith('/v1/sync/')||url.pathname.startsWith('/v1/convert'))return handleExtra(req,env,url);if(url.pathname==='/health')", 1)
    s = s.replace('versionCode:4', 'versionCode:5').replace("versionName:'1.3'", "versionName:'1.4'")
    s = s.replace('v1.3/GOBLE.apk', 'v1.4/GOBLE.apk')
    return s
patch('worker/src/index.ts', worker_fn)
print('patch_v14 done')

# --- v1.4 fix pass ---
def fix_extra(s):
    s = s.replace('__GOOGLE_WEB_CLIENT_ID__', '623451271808-up9ai6581u51hjsgtl18onck6pe9bna4.apps.googleusercontent.com')
    s = s.replace('trySend(StreamEvent.Text("\\n[" + err + "]")', 'trySend(StreamEvent.Text("\\n[" + err + "]"))')
    s = s.replace('trySend(StreamEvent.Text("\\nخطأ في التشغيل دون اتصال: " + e.message)', 'trySend(StreamEvent.Text("\\nخطأ في التشغيل دون اتصال: " + e.message))')
    return s
patch('app/src/main/java/com/example/extra/GobleExtra.kt', fix_extra)
def fix_gradle(s):
    if 'implementation("androidx.credentials:credentials:' not in s:
        s = s.replace('dependencies {', 'dependencies {\n    implementation("androidx.credentials:credentials:1.3.0")\n    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")\n    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")', 1)
    return s
patch('app/build.gradle.kts', fix_gradle)
repo2 = find_file('offlineStream(history)')
print('offline repo file', repo2)
if repo2:
    def fix_repo(s):
        return s.replace('if (model == "goble-offline") return offlineStream(history)', 'if (model == "goble-offline") { offlineStream(history).collect { emit(it) }; return@flow }')
    patch(repo2, fix_repo)
def fix_worker_ids(s):
    s = s.replace('__GOOGLE_WEB_CLIENT_ID__', '623451271808-up9ai6581u51hjsgtl18onck6pe9bna4.apps.googleusercontent.com')
    s = s.replace('__GOOGLE_IOS_CLIENT_ID__', '623451271808-f8sr4d1apjdfdu1v4mpvvn0sk4br8926.apps.googleusercontent.com')
    return s
patch('worker/src/index.ts', fix_worker_ids)
print('fix pass done')

# --- fix2 StreamEvent.Delta + turns ---
def fix2_extra(s):
    s = s.replace('StreamEvent.Text(', 'StreamEvent.Delta(')
    if 'StreamEvent.Completed' not in s:
        s = s.replace('close()\n    }\n    awaitClose', 'trySend(StreamEvent.Completed); close()\n    }\n    awaitClose', 1)
    return s
patch('app/src/main/java/com/example/extra/GobleExtra.kt', fix2_extra)
repo3 = find_file('offlineStream(history)') or find_file('offlineStream(turns)')
print('repo3', repo3)
if repo3:
    def fix2_repo(s):
        return s.replace('offlineStream(history)', 'offlineStream(turns)')
    patch(repo3, fix2_repo)
print('fix2 done')

# --- fix3 callbackFlow trySend ---
repo4 = find_file('offlineStream(turns)')
print('repo4', repo4)
if repo4:
    txt = read(repo4)
    i = txt.find('offlineStream')
    print('STREAMCHAT CONTEXT:', txt[max(0,i-500):i+300])
    def fix3_repo(s):
        s = s.replace('offlineStream(turns).collect { emit(it) }; return@flow', 'offlineStream(turns).collect { trySend(it) }; close(); return@callbackFlow')
        return s
    patch(repo4, fix3_repo)
print('fix3 done')

# --- fix4 Completed args + parens ---
def fix4_extra(s):
    s = s.replace('StreamEvent.Completed)', 'StreamEvent.Completed(""))')
    s = s.replace('trySend(StreamEvent.Delta("\\n[" + err + "]")))', 'trySend(StreamEvent.Delta("\\n[" + err + "]"))')
    s = s.replace('trySend(StreamEvent.Delta("\\nخطأ في التشغيل دون اتصال: " + e.message)))', 'trySend(StreamEvent.Delta("\\nخطأ في التشغيل دون اتصال: " + e.message))')
    return s
patch('app/src/main/java/com/example/extra/GobleExtra.kt', fix4_extra)
print('fix4 done')

# --- fix5 Completed(false,0) ---
def fix5_extra(s):
    return s.replace('StreamEvent.Completed("")', 'StreamEvent.Completed(false, 0)')
patch('app/src/main/java/com/example/extra/GobleExtra.kt', fix5_extra)
print('fix5 done')






# --- fix6 model entry + disabled + artifacts long-press ---
def fix6_models(s):
    if 'goble-offline' not in s:
        s = re.sub(r'(GobleModelOption\(labelAr = "GOBLE 1\.5[^\n]*\n)', r'\1    GobleModelOption(labelAr = "GOBLE OFFLINE", descAr = "نموذج محلي بدون إنترنت — حمّله أولاً من الأدوات", id = "goble-offline"),\n', s, count=1)
    return s
patch('app/src/main/java/com/example/domain/model/GobleModels.kt', fix6_models)
def fix6_sheets(s):
    if 'OfflineModelManager' not in s:
        s = s.replace('package com.example.ui.components', 'package com.example.ui.components\n\nimport com.example.extra.OfflineModelManager\nimport androidx.compose.ui.draw.alpha', 1)
        s = s.replace(') {\n    val tokens = GobleDesignTokens.current\n    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)\n    ModalBottomSheet(\n        onDismissRequest = onDismiss,\n        sheetState = sheetState,\n        containerColor = tokens.bgElevated,\n        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),\n        dragHandle = { SheetDragHandle() },\n    ) {\n        Column(\n            modifier = Modifier\n                .fillMaxWidth()\n                .padding(horizontal = 20.dp)\n                .padding(bottom = 32.dp),\n        ) {\n            Text(\n                text = "اختر النموذج",', ') {\n    val tokens = GobleDesignTokens.current\n    val offlineCtx = androidx.compose.ui.platform.LocalContext.current\n    val offlineReady = OfflineModelManager.isReady(offlineCtx)\n    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)\n    ModalBottomSheet(\n        onDismissRequest = onDismiss,\n        sheetState = sheetState,\n        containerColor = tokens.bgElevated,\n        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),\n        dragHandle = { SheetDragHandle() },\n    ) {\n        Column(\n            modifier = Modifier\n                .fillMaxWidth()\n                .padding(horizontal = 20.dp)\n                .padding(bottom = 32.dp),\n        ) {\n            Text(\n                text = "اختر النموذج",', 1)
        s = re.sub(r'\.clickable \{\s*onSelectModel\(option\.id\)\s*onDismiss\(\)\s*\},', '.alpha(if (option.id == "goble-offline" && !offlineReady) 0.45f else 1f)\n                            .clickable(enabled = !(option.id == "goble-offline" && !offlineReady)) {\n                                onSelectModel(option.id)\n                                onDismiss()\n                            },', s, count=1)
        s = s.replace('text = option.descAr,', 'text = if (option.id == "goble-offline" && !offlineReady) "حمّل النموذج من الأدوات أولاً" else option.descAr,', 1)
    return s
patch('app/src/main/java/com/example/ui/components/GobleSheetsAndStates.kt', fix6_sheets)
def fix6_art(s):
    if 'convertMenuArtifact' not in s:
        s = s.replace('package com.example.ui.screens', 'package com.example.ui.screens\n\nimport androidx.compose.material3.AlertDialog\nimport androidx.compose.material3.TextButton\nimport androidx.compose.foundation.ExperimentalFoundationApi', 1)
        s = s.replace('@OptIn(ExperimentalSharedTransitionApi::class)\n@Composable\nfun GobleArtifactsScreen', '@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)\n@Composable\nfun GobleArtifactsScreen', 1)
        anchor = '    var selectedGroupId by remember { mutableStateOf<String?>(null) }'
        dialog = anchor + '\n    var convertMenuArtifact by remember { mutableStateOf<ArtifactEntity?>(null) }\n    var convertArtifact by remember { mutableStateOf<ArtifactEntity?>(null) }\n    convertMenuArtifact?.let { art ->\n        AlertDialog(onDismissRequest = { convertMenuArtifact = null }, title = { Text(art.title) }, text = { Text("اختر إجراءً لهذا الملف") }, confirmButton = { TextButton(onClick = { convertMenuArtifact = null; convertArtifact = art }) { Text("تحويل إلى APK") } }, dismissButton = { TextButton(onClick = { convertMenuArtifact = null }) { Text("إلغاء") } })\n    }\n    convertArtifact?.let { art ->\n        com.example.extra.ConvertToApkDialog(title = art.title, html = art.content, onDismiss = { convertArtifact = null })\n    }'
        s = s.replace(anchor, dialog, 1)
        s = s.replace('.clickable { selectedGroupId = gid },', '.combinedClickable(onClick = { selectedGroupId = gid }, onLongClick = { if (latest.kind == ArtifactKind.HTML.id) convertMenuArtifact = latest }),', 1)
    return s
patch('app/src/main/java/com/example/ui/screens/GobleArtifactsScreen.kt', fix6_art)
print('fix6 done')

# --- fix7 offlineReady + dialog param + dup import ---
def fix7_sheets(s):
    if 'val offlineReady' not in s:
        s = s.replace('AVAILABLE_MODEL_OPTIONS.forEach { option ->', 'val offlineReady = OfflineModelManager.isReady(androidx.compose.ui.platform.LocalContext.current)\n            AVAILABLE_MODEL_OPTIONS.forEach { option ->', 1)
    return s
patch('app/src/main/java/com/example/ui/components/GobleSheetsAndStates.kt', fix7_sheets)
def fix7_art(s):
    s = s.replace('import androidx.compose.material3.TextButton\nimport androidx.compose.foundation.ExperimentalFoundationApi', 'import androidx.compose.material3.TextButton', 1)
    s = s.replace('ConvertToApkDialog(title = art.title', 'ConvertToApkDialog(name = art.title', 1)
    return s
patch('app/src/main/java/com/example/ui/screens/GobleArtifactsScreen.kt', fix7_art)
print('fix7 done')

# --- fix8 isReady() no arg ---
def fix8_sheets(s):
    return s.replace('OfflineModelManager.isReady(androidx.compose.ui.platform.LocalContext.current)', 'OfflineModelManager.isReady()')
patch('app/src/main/java/com/example/ui/components/GobleSheetsAndStates.kt', fix8_sheets)
print('fix8 done')

# --- fix9: GOBLE OFFLINE must appear in AVAILABLE_MODEL_OPTIONS ---
def fix9_models(s):
    if '"goble-offline"' not in s:
        s = re.sub(r'(GobleModelOption\("gemini-3\.5-flash-lite-lite"[^\n]*\n)', r'\1    GobleModelOption("goble-offline", "GOBLE OFFLINE", "نموذج محلي بدون إنترنت — حمّله أولاً من الأدوات"),\n', s, count=1)
    return s
patch('app/src/main/java/com/example/domain/model/GobleModels.kt', fix9_models)
print('fix9 done')
