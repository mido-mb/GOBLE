# GOBLE v1.4.8 patch v4 (line-based, no flexible regex)
import os, re, shutil, sys
missing=[]
def read(p):
    with open(p,encoding='utf-8') as f: return f.read()
def write(p,s):
    with open(p,'w',encoding='utf-8') as f: f.write(s)
def lines(p): return read(p).splitlines()
def save(p,ls): write(p,'\n'.join(ls)+'\n')
def rep(p,old,new,required=True):
    s=read(p)
    if old in s: write(p,s.replace(old,new,1)); print('OK',p,old[:60])
    elif new in s or not required: print('SKIP',p,old[:60])
    else: print('MISSING',p,repr(old[:120])); missing.append(p+':'+old[:60])
def repall(p,old,new):
    if os.path.exists(p):
        s=read(p)
        if old in s: write(p,s.replace(old,new)); print('OKALL',p,old,'->',new)
def regex(p,pat,repl,required=False,flags=0):
    s=read(p); s2,n=re.subn(pat,repl,s,flags=flags)
    if n: write(p,s2); print('REGEX',p,pat[:60],n)
    elif required: print('REGEX MISSING',p,pat); missing.append(p+':'+pat[:60])
    else: print('REGEX SKIP',p,pat[:60])
def replace_line(p,keyword,new,required=True,also=None):
    ls=lines(p)
    for i,l in enumerate(ls):
        if keyword in l and (also is None or also in l):
            print('LINE',p,i+1,repr(l[:200]))
            ls[i:i+1]=new.splitlines(); save(p,ls); return True
    print('LINE MISSING',p,keyword)
    if required: missing.append(p+':line:'+keyword)
    return False
def insert_after(p,keyword,new,required=True,also=None):
    ls=lines(p)
    for i,l in enumerate(ls):
        if keyword in l and (also is None or also in l):
            ls[i+1:i+1]=new.splitlines(); save(p,ls); print('INSERT',p,i+1,keyword); return True
    print('INSERT MISSING',p,keyword)
    if required: missing.append(p+':insert:'+keyword)
    return False
def insert_before(p,keyword,new,required=True):
    ls=lines(p)
    for i,l in enumerate(ls):
        if keyword in l:
            ls[i:i]=new.splitlines(); save(p,ls); print('INSERT-BEFORE',p,i+1,keyword); return True
    print('INSERT-BEFORE MISSING',p,keyword)
    if required: missing.append(p+':insert-before:'+keyword)
    return False
COMPOSER='app/src/main/java/com/example/ui/components/GobleComposerBar.kt'
APP='app/src/main/java/com/example/ui/GobleApp.kt'
SHEETS='app/src/main/java/com/example/ui/components/GobleSheetsAndStates.kt'
MODELS='app/src/main/java/com/example/domain/model/GobleModels.kt'
PREFS='app/src/main/java/com/example/data/local/GoblePreferencesRepository.kt'
WEB='web/index.html'
BG_URI='android.resource://com.goble.app/raw/default_background'
for p,keys in [(COMPOSER,['val chosen','circleX']),(APP,['currentModelLabel','ModelSelectorBottomSheet']),(SHEETS,['fun ModelSelectorBottomSheet','isSelected']),(PREFS,['HOME_BG_URI','CHAT_BG']),(WEB,['modelLbl','modelMenu','pickModel','loadBgs','actionBtn.onclick','clearBg','homeUrl'])]:
    for line in lines(p):
        if any(k in line for k in keys): print('DIAG',p,repr(line[:260]))
# 1 Android fan fix
rep(COMPOSER,'.offset(x = circleX, y = circleY)','.offset { IntOffset(circleX.roundToPx(), circleY.roundToPx()) }\n                                            .widthIn(min = 60.dp, max = 60.dp)')
replace_line(COMPOSER,'val chosen', '''                    val chosen = if (fanOpen) {
                        var best = hoveredIdx
                        var bestDist = Float.MAX_VALUE
                        val releasePos = change?.position
                        if (releasePos != null) {
                            fanAssistants.forEachIndexed { idx, _ ->
                                val (dxDp, dyDp) = assistantFanOffsetDp(idx, fanAssistants.size, isRtl)
                                val cx = centerX + dxDp.dp.toPx()
                                val cy = centerY + dyDp.dp.toPx()
                                val dist = hypot(releasePos.x - cx, releasePos.y - cy)
                                if (dist < hitRadiusPx && dist < bestDist) { bestDist = dist; best = idx }
                            }
                        }
                        if (best >= 0) fanAssistants.getOrNull(best) else null
                    } else null''')
# 2 Android assistant in models: header label block (3 lines from val currentModelLabel)
ls=lines(APP)
for i,l in enumerate(ls):
    if 'val currentModelLabel' in l:
        print('LABEL BLOCK',ls[i:i+4])
        ls[i:i+3]=('''    val activeAssistantForLabel = remember(activeAssistantId, assistants) { assistants.firstOrNull { it.id == activeAssistantId } }
    val currentModelLabel = remember(preferences.modelName, activeAssistantForLabel) {
        activeAssistantForLabel?.let { a -> (if (a.emoji.isNotBlank()) a.emoji + " " else "") + a.name }
            ?: AVAILABLE_MODEL_OPTIONS.firstOrNull { it.id == preferences.modelName }?.labelAr
            ?: preferences.modelName
    }''').splitlines()
        save(APP,ls); break
else: missing.append('label block')
# sheet caller: replace lines from ModelSelectorBottomSheet( to its closing )
ls=lines(APP)
for i,l in enumerate(ls):
    if 'ModelSelectorBottomSheet(' in l and 'fun ' not in l:
        j=i
        while j<len(ls) and ls[j].strip() not in (')',') ,'):
            j+=1
        print('CALLER BLOCK',ls[i:j+1])
        ls[i:j+1]=('''        ModelSelectorBottomSheet(
            selectedModelId = preferences.modelName,
            activeAssistantName = activeAssistantForLabel?.name,
            activeAssistantEmoji = activeAssistantForLabel?.emoji,
            onSelectModel = { viewModel.selectAssistantContext(null); viewModel.setModelName(it) },
            onDismiss = { showModelSheet = false },
        )''').splitlines()
        save(APP,ls); break
else: missing.append('sheet caller')
# sheet signature
ls=lines(SHEETS)
for i,l in enumerate(ls):
    if 'fun ModelSelectorBottomSheet' in l:
        j=i
        while j<len(ls) and ') {' not in ls[j]: j+=1
        print('SIG BLOCK',ls[i:j+1])
        ls[i:j+1]=('''fun ModelSelectorBottomSheet(
    selectedModelId: String,
    onSelectModel: (String) -> Unit,
    onDismiss: () -> Unit,
    activeAssistantName: String? = null,
    activeAssistantEmoji: String? = null,
) {''').splitlines()
        save(SHEETS,ls); break
else: missing.append('sheet sig')
regex(SHEETS,r'val isSelected = option\.id == selectedModelId','val isSelected = activeAssistantName == null && option.id == selectedModelId',required=True)
# insert assistant row after the sheet title spacer (first Spacer after title text)
ls=lines(SHEETS); done=False
for i,l in enumerate(ls):
    if 'اختر النموذج' in l:
        for j in range(i,min(i+8,len(ls))):
            if 'Spacer' in ls[j]:
                ls[j+1:j+1]=('''            if (activeAssistantName != null) {
                Spacer(Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(16.dp), color = accentSoft, border = BorderStroke(1.5.dp, accent), modifier = Modifier.fillMaxWidth().clickable { onDismiss() }) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = accentSoft, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text(text = activeAssistantEmoji?.takeIf { it.isNotBlank() } ?: activeAssistantName.take(1), style = MaterialTheme.typography.titleMedium) }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = activeAssistantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
                            Text(text = "مساعد نشط — اختر نموذجاً للرجوع للوضع العادي", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(text = "✓", color = accent, fontWeight = FontWeight.Bold)
                    }
                }
            }''').splitlines()
                save(SHEETS,ls); done=True; break
        break
if not done: missing.append('sheet title insert')
# 3 Android defaults
rep(MODELS,'accentPreset: String = "orange"','accentPreset: String = "slate"',required=False)
rep(MODELS,'customAccentHex: String = "#FE6217"','customAccentHex: String = "#475569"',required=False)
rep(MODELS,'homeBackgroundUri: String = ""','homeBackgroundUri: String = "'+BG_URI+'"',required=False)
rep(MODELS,'chatBackgroundUri: String = ""','chatBackgroundUri: String = "'+BG_URI+'"',required=False)
rep(MODELS,'chatBackgroundIsVideo: Boolean = false','chatBackgroundIsVideo: Boolean = true',required=False)
replace_line(PREFS,'HOME_BG_URI','            homeBackgroundUri = prefs[Keys.HOME_BG_URI] ?: "'+BG_URI+'",',also='homeBackgroundUri')
replace_line(PREFS,'CHAT_BG_URI','            chatBackgroundUri = prefs[Keys.CHAT_BG_URI] ?: "'+BG_URI+'",',also='chatBackgroundUri')
replace_line(PREFS,'CHAT_BG_IS_VIDEO','            chatBackgroundIsVideo = prefs[Keys.CHAT_BG_IS_VIDEO] ?: true,',also='chatBackgroundIsVideo')
for root,_d,files in os.walk('app/src/main/java'):
    for fn in files:
        if fn.endswith('.kt'):
            p=os.path.join(root,fn)
            regex(p,r'(\?:\s*)"orange"',r'\1"slate"')
            regex(p,r'(getString\([^)]*,\s*)"orange"',r'\1"slate"')
            regex(p,r'(\?:\s*)"#FE6217"',r'\1"#475569"')
# 4 Website gray app + landing
rep(WEB,"accentPreset:'orange'","accentPreset:'slate'",required=False)
rep(WEB,"customAccentHex:'#FE6217'","customAccentHex:'#475569'",required=False)
repall(WEB,'--acc:#FE6217','--acc:#94A3B8')
repall(WEB,'--acc-soft:rgba(254,98,23,.15)','--acc-soft:rgba(148,163,184,.15)')
repall(WEB,'--acc-border:rgba(254,98,23,.38)','--acc-border:rgba(148,163,184,.38)')
repall(WEB,'#E8762D','#94A3B8')
repall(WEB,'#2D1803','#0F172A')
regex(WEB,r'#landing\{--bg:#1C1B19;--surface:#262422;--surface2:#2E2B28;--border:#3A3733;--text:#F2EFE9;--text2:#B3AEA4;','#landing{--bg:#17181A;--surface:#222327;--surface2:#2A2B2F;--border:#36373C;--text:#ECEEF1;--text2:#A6A9B0;')
# 5 Website assistant in models
regex(WEB,r"\$\('modelLbl'\)\.textContent\s*=\s*m\.label;","const aa=(store.assistants||[]).find(x=>x.id===prefs.activeAssistantId);$('modelLbl').textContent=aa?((aa.emoji?aa.emoji+' ':'')+aa.name):m.label;",required=True)
replace_line(WEB,'window.modelMenu',"""window.modelMenu=()=>{const aa=(store.assistants||[]).find(x=>x.id===prefs.activeAssistantId);const top=aa?`<button class="menuItem sel" onclick="closeMenu()">${esc(aa.emoji||'🤖')} ${esc(aa.name)} ✓<div class="menuSub">مساعد نشط — اختر نموذجاً للرجوع للوضع العادي</div></button>`:'';const items=MODELS.map(m=>`<button class="menuItem ${!aa&&prefs.modelName===m.id?'sel':''}" onclick="pickModel('${m.id}')">${m.label}${!aa&&prefs.modelName===m.id?' ✓':''}</button>`).join('');openMenu(`<div class="menuTitle">النموذج</div>${top}${items}`);};""")
replace_line(WEB,'window.pickModel',"window.pickModel=id=>{const wasAssistant=!!prefs.activeAssistantId;prefs.modelName=id;prefs.activeAssistantId='';savePrefs();applyPrefs();closeMenu();if(curView==='home')renderHome();toast(wasAssistant?'تم الرجوع للوضع العادي':('تم اختيار '+((MODELS.find(m=>m.id===id)||{}).label||id)));};")
# 6 Website default background video: replace loadBgs line, patch clearBg line in place
replace_line(WEB,'async function loadBgs',"""const DEFAULT_BG='default-background.mp4';function bgCleared(view){try{return localStorage.getItem('goble_bg_cleared_'+view)==='1';}catch(e){return false;}}async function loadBgs(){for(const view of['home','chat']){const layer=$('appBgLayer'),media=$('appBgMedia');const rec=await bgGet(view);layer.classList.remove('hasMedia');media.innerHTML='';if(!rec){if(!bgCleared(view)){media.innerHTML=`<video src="${DEFAULT_BG}" autoplay muted loop playsinline></video>`;layer.classList.add('hasMedia');}continue;}const url=URL.createObjectURL(rec.blob);media.innerHTML=rec.type==='video'?`<video src="${url}" autoplay muted loop playsinline></video>`:`<img src="${url}" alt="">`;layer.classList.add('hasMedia');}}""")
regex(WEB,r"(window\.clearBg\s*=\s*async\s*view\s*=>\s*\{)",r"\1try{localStorage.setItem('goble_bg_cleared_'+view,'1');}catch(e){}")
regex(WEB,r"const homeUrl=homeRec\?URL\.createObjectURL\(homeRec\.blob\):'';","const homeUrl=homeRec?URL.createObjectURL(homeRec.blob):(bgCleared('home')?'':DEFAULT_BG);")
regex(WEB,r"const chatUrl=chatRec\?URL\.createObjectURL\(chatRec\.blob\):'';","const chatUrl=chatRec?URL.createObjectURL(chatRec.blob):(bgCleared('chat')?'':DEFAULT_BG);")
# 7 Website fan parity
rep(WEB,'</style>','''#actionBtn{touch-action:none;-webkit-user-select:none;user-select:none}
.fanAvatar{width:54px;height:54px;margin:0 auto;border-radius:50%;background:var(--card);border:2px solid var(--line);display:flex;align-items:center;justify-content:center;font-size:24px;box-shadow:0 6px 20px rgba(0,0,0,.35)}
.fanName{margin-top:4px;font-size:11px;font-weight:700;color:var(--ink);background:var(--card);border:1px solid var(--line);border-radius:999px;padding:2px 6px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.fanHint{position:fixed;transform:translateX(-50%);background:var(--card);border:1px solid var(--line);color:var(--ink);border-radius:999px;padding:6px 14px;font-size:13px;font-weight:700;box-shadow:0 6px 20px rgba(0,0,0,.3);white-space:nowrap}
</style>''')
regex(WEB,r"actionBtn\.onclick\s*=\s*\(\)\s*=>\s*\{","actionBtn.onclick=()=>{if(window.__fanSuppressClick)return;",required=True)
FAN_JS=r'''
/* Drag-to-assistant fan, same gesture as Android. */
(function(){
  const btn=actionBtn; if(!btn)return;
  let timer=null,open=false,hover=-1,startX=0,startY=0,fanEl=null,hintEl=null,items=[];
  function offsets(i,n){const dir=document.documentElement.dir==='rtl'?1:-1;if(n<=1)return[0,-92];if(n===2)return i===0?[0,-98]:[76*dir,-76];if(i===0)return[-4*dir,-104];if(i===1)return[68*dir,-86];return[126*dir,-44];}
  function openFan(){if(open)return;const list=(store.assistants||[]).slice(0,3);if(!list.length)return;open=true;hover=-1;items=[];const r=btn.getBoundingClientRect(),cx=r.left+r.width/2,cy=r.top+r.height/2;fanEl=document.createElement('div');fanEl.style.cssText='position:fixed;inset:0;z-index:140;pointer-events:none';hintEl=document.createElement('div');hintEl.className='fanHint';hintEl.style.left=cx+'px';hintEl.style.top=Math.max(8,cy-168)+'px';hintEl.textContent='اسحب نحو المساعد ثم ارفع إصبعك';fanEl.appendChild(hintEl);list.forEach((a,i)=>{const o=offsets(i,list.length),x=cx+o[0],y=cy+o[1];const d=document.createElement('div');d.style.cssText='position:fixed;left:'+(x-30)+'px;top:'+(y-30)+'px;width:60px;text-align:center;transition:transform .15s ease';d.innerHTML='<div class="fanAvatar">'+esc(a.emoji||'🤖')+'</div><div class="fanName">'+esc((a.name||'').slice(0,10))+'</div>';fanEl.appendChild(d);items.push({a:a,el:d,x:x,y:y});});document.body.appendChild(fanEl);if(navigator.vibrate)navigator.vibrate(20);}
  function setHover(x,y){let best=-1,bd=1e9;items.forEach((it,i)=>{const dist=Math.hypot(x-it.x,y-it.y);if(dist<56&&dist<bd){bd=dist;best=i;}});hover=best;items.forEach((it,i)=>{it.el.style.transform=i===hover?'scale(1.22)':'scale(1)';it.el.querySelector('.fanAvatar').style.borderColor=i===hover?'var(--acc)':'var(--line)';});if(hintEl)hintEl.textContent=hover>=0?('إرسال إلى '+items[hover].a.name):'اسحب نحو المساعد ثم ارفع إصبعك';}
  function closeFan(){open=false;hover=-1;items=[];if(fanEl)fanEl.remove();fanEl=null;hintEl=null;}
  btn.addEventListener('pointerdown',e=>{if(generating||!inp.value.trim()||!(store.assistants||[]).length)return;startX=e.clientX;startY=e.clientY;try{btn.setPointerCapture(e.pointerId);}catch(_){}timer=setTimeout(()=>{timer=null;openFan();setHover(e.clientX,e.clientY);},350);});
  btn.addEventListener('pointermove',e=>{if(!timer&&!open)return;if(!open&&Math.hypot(e.clientX-startX,e.clientY-startY)>14){clearTimeout(timer);timer=null;openFan();}if(open){e.preventDefault();setHover(e.clientX,e.clientY);}});
  function finish(e,cancelled){if(timer){clearTimeout(timer);timer=null;}if(!open)return;e.preventDefault();window.__fanSuppressClick=true;setTimeout(()=>{window.__fanSuppressClick=false;},400);const chosen=(!cancelled&&hover>=0)?items[hover].a:null;closeFan();if(chosen){prefs.activeAssistantId=chosen.id;prefs.activeProjectId='';savePrefs();applyPrefs();if(curView==='home')renderHome();submitInput();}}
  btn.addEventListener('pointerup',e=>finish(e,false));
  btn.addEventListener('pointercancel',e=>finish(e,true));
  btn.addEventListener('contextmenu',e=>{if(open||timer)e.preventDefault();});
})();
'''
insert_before(WEB,'function submitInput',FAN_JS)
# 8 video
SRC='web/b1db6693e556eda0721d04a1a49cb6f40f602e4bf6c600069b9bf8ac0347a1f7.mp4'
if os.path.exists(SRC):
    shutil.copyfile(SRC,'web/default-background.mp4'); os.remove(SRC); print('VIDEO web')
if os.path.exists('web/default-background.mp4'):
    os.makedirs('public',exist_ok=True); shutil.copyfile('web/default-background.mp4','public/default-background.mp4')
    os.makedirs('app/src/main/res/raw',exist_ok=True); shutil.copyfile('web/default-background.mp4','app/src/main/res/raw/default_background.mp4')
    print('VIDEO copied')
else: print('VIDEO MISSING'); missing.append('video')
# 9 version
for p in ['.github/workflows/build.yml','tools/patch_v142.py','worker/src/index.js','app/build.gradle.kts',WEB,'README.md']:
    repall(p,'1.4.7','1.4.8')
regex('app/build.gradle.kts',r'versionCode\s*=\s*12','versionCode = 13')
regex('.github/workflows/build.yml',r'versionCode\s*=\s*12','versionCode = 13')
regex('tools/patch_v142.py',r'versionCode[^\n]{0,40}\b12\b',lambda m:m.group(0).replace('12','13'))
shutil.copyfile(WEB,'public/index.html'); print('SYNC public')
if missing: print('FAILED',missing); sys.exit(1)
print('patch_v148 done')
