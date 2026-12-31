# GOBLE v1.4.8 patch: drag-to-assistant fix + web parity, gray default
# (app + landing), default background video, assistant in models, version.
import os, re, shutil, sys

missing = []

def read(p):
    with open(p, encoding='utf-8') as f:
        return f.read()

def write(p, s):
    with open(p, 'w', encoding='utf-8') as f:
        f.write(s)

def rep(p, old, new, required=True):
    if not os.path.exists(p):
        print('NO FILE', p); missing.append(p); return
    s = read(p)
    if old in s:
        write(p, s.replace(old, new, 1)); print('OK', p, old[:70].replace(chr(10), ' '))
    elif new in s or not required:
        print('SKIP', p, old[:70].replace(chr(10), ' '))
    else:
        print('MISSING', p, repr(old[:140])); missing.append(p + ':' + old[:70])

def repall(p, old, new):
    if os.path.exists(p):
        s = read(p)
        if old in s:
            write(p, s.replace(old, new)); print('OKALL', p, old, '->', new)

def regex(p, pat, repl, required=False, flags=0):
    if not os.path.exists(p):
        print('NO FILE', p); return
    s = read(p)
    s2, n = re.subn(pat, repl, s, flags=flags)
    if n:
        write(p, s2); print('REGEX', p, pat[:70], n)
    elif required:
        print('REGEX MISSING', p, pat); missing.append(p + ':' + pat[:70])
    else:
        print('REGEX SKIP', p, pat[:70])

COMPOSER = 'app/src/main/java/com/example/ui/components/GobleComposerBar.kt'
APP = 'app/src/main/java/com/example/ui/GobleApp.kt'
SHEETS = 'app/src/main/java/com/example/ui/components/GobleSheetsAndStates.kt'
MODELS = 'app/src/main/java/com/example/domain/model/GobleModels.kt'
PREFS = 'app/src/main/java/com/example/data/local/GoblePreferencesRepository.kt'
WEB = 'web/index.html'
BG_URI = 'android.resource://com.goble.app/raw/default_background'

# ---- 1) Android drag-to-assistant fan fix ----
# Modifier.offset(x=,y=) is layout-direction aware: in RTL the fan circles
# were mirrored visually while hit-testing used unmirrored centres, so the
# finger over an assistant (e.g. GOBLE PRO) never matched. The IntOffset
# lambda offset is absolute. Fixed 60dp width keeps the centre exact.
rep(COMPOSER, '.offset(x = circleX, y = circleY)',
    '.offset { IntOffset(circleX.roundToPx(), circleY.roundToPx()) }'
    '\n                                            .widthIn(min = 60.dp, max = 60.dp)')
rep(COMPOSER,
    'val chosen = if (fanOpen && hoveredIdx >= 0) fanAssistants.getOrNull(hoveredIdx) else null',
    '''val chosen = if (fanOpen) {
                        // Recompute from the release position so a missed
                        // last move event cannot lose the selection.
                        var best = hoveredIdx
                        var bestDist = Float.MAX_VALUE
                        val releasePos = change?.position
                        if (releasePos != null) {
                            fanAssistants.forEachIndexed { idx, _ ->
                                val (dxDp, dyDp) = assistantFanOffsetDp(idx, fanAssistants.size, isRtl)
                                val cx = centerX + dxDp.dp.toPx()
                                val cy = centerY + dyDp.dp.toPx()
                                val dist = hypot(releasePos.x - cx, releasePos.y - cy)
                                if (dist < hitRadiusPx && dist < bestDist) {
                                    bestDist = dist
                                    best = idx
                                }
                            }
                        }
                        if (best >= 0) fanAssistants.getOrNull(best) else null
                    } else null''')

# ---- 2) Android: assistant name on top in models ----
regex(APP,
      r'val currentModelLabel = remember\(preferences\.modelName\) \{.*?\n    \}',
      '''val activeAssistantForLabel = remember(activeAssistantId, assistants) {
        assistants.firstOrNull { it.id == activeAssistantId }
    }
    val currentModelLabel = remember(preferences.modelName, activeAssistantForLabel) {
        activeAssistantForLabel?.let { a ->
            (if (a.emoji.isNotBlank()) a.emoji + " " else "") + a.name
        } ?: AVAILABLE_MODEL_OPTIONS.firstOrNull { it.id == preferences.modelName }?.labelAr
            ?: preferences.modelName
    }''', required=True, flags=re.S)
rep(APP,
    '''ModelSelectorBottomSheet(
            selectedModelId = preferences.modelName,
            onSelectModel = { viewModel.setModelName(it) },
            onDismiss = { showModelSheet = false },
        )''',
    '''ModelSelectorBottomSheet(
            selectedModelId = preferences.modelName,
            activeAssistantName = activeAssistantForLabel?.name,
            activeAssistantEmoji = activeAssistantForLabel?.emoji,
            onSelectModel = {
                // Choosing a model exits the assistant back to normal chat.
                viewModel.selectAssistantContext(null)
                viewModel.setModelName(it)
            },
            onDismiss = { showModelSheet = false },
        )''')
rep(SHEETS,
    '''fun ModelSelectorBottomSheet(
    selectedModelId: String,
    onSelectModel: (String) -> Unit,
    onDismiss: () -> Unit,
) {''',
    '''fun ModelSelectorBottomSheet(
    selectedModelId: String,
    onSelectModel: (String) -> Unit,
    onDismiss: () -> Unit,
    activeAssistantName: String? = null,
    activeAssistantEmoji: String? = null,
) {''')
rep(SHEETS, 'val isSelected = option.id == selectedModelId',
    'val isSelected = activeAssistantName == null && option.id == selectedModelId')
rep(SHEETS,
    '''Text(
                text = "اختر النموذج",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))''',
    '''Text(
                text = "اختر النموذج",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            if (activeAssistantName != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = accentSoft,
                    border = BorderStroke(1.5.dp, accent),
                    modifier = Modifier.fillMaxWidth().clickable { onDismiss() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = accentSoft, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = activeAssistantEmoji?.takeIf { it.isNotBlank() }
                                        ?: activeAssistantName.take(1),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeAssistantName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Text(
                                text = "مساعد نشط — اختر نموذجاً للرجوع للوضع العادي",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(text = "✓", color = accent, fontWeight = FontWeight.Bold)
                    }
                }
            }''')

# ---- 3) Android: gray (slate) default + default background video ----
rep(MODELS, 'accentPreset: String = "orange"', 'accentPreset: String = "slate"', required=False)
rep(MODELS, 'customAccentHex: String = "#FE6217"', 'customAccentHex: String = "#475569"', required=False)
rep(MODELS, 'homeBackgroundUri: String = ""', 'homeBackgroundUri: String = "' + BG_URI + '"', required=False)
rep(MODELS, 'chatBackgroundUri: String = ""', 'chatBackgroundUri: String = "' + BG_URI + '"', required=False)
rep(MODELS, 'chatBackgroundIsVideo: Boolean = false', 'chatBackgroundIsVideo: Boolean = true', required=False)
rep(PREFS, 'homeBackgroundUri = prefs[Keys.HOME_BG_URI] ?: ""',
    'homeBackgroundUri = prefs[Keys.HOME_BG_URI] ?: "' + BG_URI + '"')
rep(PREFS, 'chatBackgroundUri = prefs[Keys.CHAT_BG_URI] ?: ""',
    'chatBackgroundUri = prefs[Keys.CHAT_BG_URI] ?: "' + BG_URI + '"')
rep(PREFS, 'chatBackgroundIsVideo = prefs[Keys.CHAT_BG_IS_VIDEO] ?: false',
    'chatBackgroundIsVideo = prefs[Keys.CHAT_BG_IS_VIDEO] ?: true')
for root, _dirs, files in os.walk('app/src/main/java'):
    for fn in files:
        if fn.endswith('.kt'):
            p = os.path.join(root, fn)
            regex(p, r'(\?:\s*)"orange"', r'\1"slate"')
            regex(p, r'(getString\([^)]*,\s*)"orange"', r'\1"slate"')
            regex(p, r'(\?:\s*)"#FE6217"', r'\1"#475569"')

# ---- 4) Website: gray default, app + landing/entry page ----
rep(WEB, "accentPreset:'orange'", "accentPreset:'slate'", required=False)
rep(WEB, "customAccentHex:'#FE6217'", "customAccentHex:'#475569'", required=False)
repall(WEB, '--acc:#FE6217', '--acc:#94A3B8')
repall(WEB, '--acc-soft:rgba(254,98,23,.15)', '--acc-soft:rgba(148,163,184,.15)')
repall(WEB, '--acc-border:rgba(254,98,23,.38)', '--acc-border:rgba(148,163,184,.38)')
# Landing/entry page: warm orange -> slate gray like the app.
repall(WEB, '#E8762D', '#94A3B8')
repall(WEB, '#2D1803', '#0F172A')
rep(WEB, '#landing{--bg:#1C1B19;--surface:#262422;--surface2:#2E2B28;--border:#3A3733;--text:#F2EFE9;--text2:#B3AEA4;--acc:#94A3B8',
    '#landing{--bg:#17181A;--surface:#222327;--surface2:#2A2B2F;--border:#36373C;--text:#ECEEF1;--text2:#A6A9B0;--acc:#94A3B8',
    required=False)
rep(WEB, "return a?a.hex:ACCENTS[0].hex;",
    "return a?a.hex:(ACCENTS.find(x=>x.id==='slate')||ACCENTS[0]).hex;", required=False)

# ---- 5) Website: assistant name in models, pick exits assistant ----
rep(WEB,
    "const m=MODELS.find(x=>x.id===prefs.modelName)||MODELS[0];$('modelLbl').textContent=m.label;",
    "const m=MODELS.find(x=>x.id===prefs.modelName)||MODELS[0];const aa=(store.assistants||[]).find(x=>x.id===prefs.activeAssistantId);$('modelLbl').textContent=aa?((aa.emoji?aa.emoji+' ':'')+aa.name):m.label;")
rep(WEB,
    """window.modelMenu=()=>{const items=MODELS.map(m=>`<button class="menuItem ${prefs.modelName===m.id?'sel':''}" onclick="pickModel('${m.id}')">${m.label}${prefs.modelName===m.id?' ✓':''}</button>`).join('');openMenu(`<div class="menuTitle">النموذج</div>${items}`);};""",
    """window.modelMenu=()=>{const aa=(store.assistants||[]).find(x=>x.id===prefs.activeAssistantId);const top=aa?`<button class="menuItem sel" onclick="closeMenu()">${esc(aa.emoji||'🤖')} ${esc(aa.name)} ✓<div class="menuSub">مساعد نشط — اختر نموذجاً للرجوع للوضع العادي</div></button>`:'';const items=MODELS.map(m=>`<button class="menuItem ${!aa&&prefs.modelName===m.id?'sel':''}" onclick="pickModel('${m.id}')">${m.label}${!aa&&prefs.modelName===m.id?' ✓':''}</button>`).join('');openMenu(`<div class="menuTitle">النموذج</div>${top}${items}`);};""")
rep(WEB,
    "window.pickModel=id=>{prefs.modelName=id;savePrefs();applyPrefs();closeMenu();toast('تم اختيار '+((MODELS.find(m=>m.id===id)||{}).label||id));};",
    "window.pickModel=id=>{const wasAssistant=!!prefs.activeAssistantId;prefs.modelName=id;prefs.activeAssistantId='';savePrefs();applyPrefs();closeMenu();if(curView==='home')renderHome();toast(wasAssistant?'تم الرجوع للوضع العادي':('تم اختيار '+((MODELS.find(m=>m.id===id)||{}).label||id)));};")

# ---- 6) Website: default background video (chat + home) ----
rep(WEB,
    """async function loadBgs(){for(const view of['home','chat']){const layer=$('appBgLayer'),media=$('appBgMedia');const rec=await bgGet(view);layer.classList.remove('hasMedia');media.innerHTML='';if(!rec)continue;const url=URL.createObjectURL(rec.blob);media.innerHTML=rec.type==='video'?`<video src="${url}" autoplay muted loop playsinline></video>`:`<img src="${url}" alt="">`;layer.classList.add('hasMedia');}}""",
    """const DEFAULT_BG='default-background.mp4';function bgCleared(view){try{return localStorage.getItem('goble_bg_cleared_'+view)==='1';}catch(e){return false;}}async function loadBgs(){for(const view of['home','chat']){const layer=$('appBgLayer'),media=$('appBgMedia');const rec=await bgGet(view);layer.classList.remove('hasMedia');media.innerHTML='';if(!rec){if(!bgCleared(view)){media.innerHTML=`<video src="${DEFAULT_BG}" autoplay muted loop playsinline></video>`;layer.classList.add('hasMedia');}continue;}const url=URL.createObjectURL(rec.blob);media.innerHTML=rec.type==='video'?`<video src="${url}" autoplay muted loop playsinline></video>`:`<img src="${url}" alt="">`;layer.classList.add('hasMedia');}}""")
regex(WEB, r"(window\.clearBg=async view=>\{)",
      r"\1try{localStorage.setItem('goble_bg_cleared_'+view,'1');}catch(e){}")
regex(WEB, r"(await bgSet\(view,\{blob:file,type:isVid\?'video':'image'\}\))",
      r"(try{localStorage.removeItem('goble_bg_cleared_'+view);}catch(e){},\1)")
# Settings preview shows the default video until the user clears it.
regex(WEB, r"const homeUrl=homeRec\?URL\.createObjectURL\(homeRec\.blob\):'';",
      "const homeUrl=homeRec?URL.createObjectURL(homeRec.blob):(bgCleared('home')?'':DEFAULT_BG);")
regex(WEB, r"const chatUrl=chatRec\?URL\.createObjectURL\(chatRec\.blob\):'';",
      "const chatUrl=chatRec?URL.createObjectURL(chatRec.blob):(bgCleared('chat')?'':DEFAULT_BG);")
regex(WEB, r"\$\{homeRec\?`<button class=\"miniBtn danger\" onclick=\"clearBg\('home'\)\">",
      "${homeUrl?`<button class=\\\"miniBtn danger\\\" onclick=\\\"clearBg('home')\\\">" )

# ---- 7) Website: drag-to-assistant fan (parity with Android) ----
rep(WEB, '</style>',
    '''#actionBtn{touch-action:none;-webkit-user-select:none;user-select:none}
.fanAvatar{width:54px;height:54px;margin:0 auto;border-radius:50%;background:var(--card);border:2px solid var(--line);display:flex;align-items:center;justify-content:center;font-size:24px;box-shadow:0 6px 20px rgba(0,0,0,.35)}
.fanName{margin-top:4px;font-size:11px;font-weight:700;color:var(--ink);background:var(--card);border:1px solid var(--line);border-radius:999px;padding:2px 6px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.fanHint{position:fixed;transform:translateX(-50%);background:var(--card);border:1px solid var(--line);color:var(--ink);border-radius:999px;padding:6px 14px;font-size:13px;font-weight:700;box-shadow:0 6px 20px rgba(0,0,0,.3);white-space:nowrap}
</style>''')
rep(WEB,
    "actionBtn.onclick=()=>{if(generating)stopGen();else submitInput();};",
    "actionBtn.onclick=()=>{if(window.__fanSuppressClick)return;if(generating)stopGen();else submitInput();};")
FAN_JS = r'''
/* Drag-to-assistant: long-press / slide the send button, drag to an
   assistant, release to send to it (same gesture as Android). */
(function(){
  const btn=actionBtn; if(!btn)return;
  let timer=null,open=false,hover=-1,startX=0,startY=0,fanEl=null,hintEl=null,items=[];
  function offsets(i,n){
    const dir=document.documentElement.dir==='rtl'?1:-1;
    if(n<=1)return[0,-92];
    if(n===2)return i===0?[0,-98]:[76*dir,-76];
    if(i===0)return[-4*dir,-104];
    if(i===1)return[68*dir,-86];
    return[126*dir,-44];
  }
  function openFan(){
    if(open)return;
    const list=(store.assistants||[]).slice(0,3); if(!list.length)return;
    open=true; hover=-1; items=[];
    const r=btn.getBoundingClientRect(),cx=r.left+r.width/2,cy=r.top+r.height/2;
    fanEl=document.createElement('div');
    fanEl.style.cssText='position:fixed;inset:0;z-index:140;pointer-events:none';
    hintEl=document.createElement('div'); hintEl.className='fanHint';
    hintEl.style.left=cx+'px'; hintEl.style.top=Math.max(8,cy-168)+'px';
    hintEl.textContent='اسحب نحو المساعد ثم ارفع إصبعك';
    fanEl.appendChild(hintEl);
    list.forEach((a,i)=>{
      const o=offsets(i,list.length),x=cx+o[0],y=cy+o[1];
      const d=document.createElement('div');
      d.style.cssText='position:fixed;left:'+(x-30)+'px;top:'+(y-30)+'px;width:60px;text-align:center;transition:transform .15s ease';
      d.innerHTML='<div class="fanAvatar">'+esc(a.emoji||'🤖')+'</div><div class="fanName">'+esc((a.name||'').slice(0,10))+'</div>';
      fanEl.appendChild(d); items.push({a:a,el:d,x:x,y:y});
    });
    document.body.appendChild(fanEl);
    if(navigator.vibrate)navigator.vibrate(20);
  }
  function setHover(x,y){
    let best=-1,bd=1e9;
    items.forEach((it,i)=>{const dist=Math.hypot(x-it.x,y-it.y);if(dist<56&&dist<bd){bd=dist;best=i;}});
    hover=best;
    items.forEach((it,i)=>{
      it.el.style.transform=i===hover?'scale(1.22)':'scale(1)';
      it.el.querySelector('.fanAvatar').style.borderColor=i===hover?'var(--acc)':'var(--line)';
    });
    if(hintEl)hintEl.textContent=hover>=0?('إرسال إلى '+items[hover].a.name):'اسحب نحو المساعد ثم ارفع إصبعك';
  }
  function closeFan(){open=false;hover=-1;items=[];if(fanEl)fanEl.remove();fanEl=null;hintEl=null;}
  btn.addEventListener('pointerdown',e=>{
    if(generating||!inp.value.trim()||!(store.assistants||[]).length)return;
    startX=e.clientX; startY=e.clientY;
    try{btn.setPointerCapture(e.pointerId);}catch(_){}
    timer=setTimeout(()=>{timer=null;openFan();setHover(e.clientX,e.clientY);},350);
  });
  btn.addEventListener('pointermove',e=>{
    if(!timer&&!open)return;
    if(!open&&Math.hypot(e.clientX-startX,e.clientY-startY)>14){
      clearTimeout(timer); timer=null; openFan();
    }
    if(open){e.preventDefault(); setHover(e.clientX,e.clientY);}
  });
  function finish(e,cancelled){
    if(timer){clearTimeout(timer);timer=null;}
    if(!open)return;
    e.preventDefault();
    window.__fanSuppressClick=true;
    setTimeout(()=>{window.__fanSuppressClick=false;},400);
    const chosen=(!cancelled&&hover>=0)?items[hover].a:null;
    closeFan();
    if(chosen){
      prefs.activeAssistantId=chosen.id; prefs.activeProjectId='';
      savePrefs(); applyPrefs();
      if(curView==='home')renderHome();
      submitInput();
    }
  }
  btn.addEventListener('pointerup',e=>finish(e,false));
  btn.addEventListener('pointercancel',e=>finish(e,true));
  btn.addEventListener('contextmenu',e=>{if(open||timer)e.preventDefault();});
})();
'''
rep(WEB, 'function submitInput(){', FAN_JS + '\nfunction submitInput(){')

# ---- 8) Video asset placement ----
SRC = 'web/b1db6693e556eda0721d04a1a49cb6f40f602e4bf6c600069b9bf8ac0347a1f7.mp4'
if os.path.exists(SRC):
    shutil.copyfile(SRC, 'web/default-background.mp4')
    os.remove(SRC)
    print('VIDEO web/default-background.mp4')
if os.path.exists('web/default-background.mp4'):
    os.makedirs('public', exist_ok=True)
    shutil.copyfile('web/default-background.mp4', 'public/default-background.mp4')
    os.makedirs('app/src/main/res/raw', exist_ok=True)
    shutil.copyfile('web/default-background.mp4',
                    'app/src/main/res/raw/default_background.mp4')
    print('VIDEO copied to public/ and res/raw')
else:
    print('VIDEO MISSING'); missing.append('video')

# ---- 9) Version 1.4.8 / code 13 ----
for p in ['.github/workflows/build.yml', 'tools/patch_v142.py',
          'worker/src/index.js', 'app/build.gradle.kts', WEB, 'README.md']:
    repall(p, '1.4.7', '1.4.8')
regex('app/build.gradle.kts', r'versionCode\s*=\s*12', 'versionCode = 13')
regex('.github/workflows/build.yml', r'versionCode\s*=\s*12', 'versionCode = 13')
regex('tools/patch_v142.py', r'versionCode[^\n]{0,40}\b12\b',
      lambda m: m.group(0).replace('12', '13'))

if os.path.exists(WEB):
    shutil.copyfile(WEB, 'public/index.html')
    print('SYNC public/index.html')

if missing:
    print('FAILED anchors:', missing)
    sys.exit(1)
print('patch_v148 done')
