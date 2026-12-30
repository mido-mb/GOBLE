
const GOBLE_KNOWLEDGE = `

[GOBLE APP KNOWLEDGE - authoritative, maker Mido]
GOBLE is an Arabic-first AI assistant app made by Mido (صانعه Mido). Current app version 1.4 (Android versionCode 5, iPhone build 3). No usage counter is shown to users.
Platforms and downloads: Android APK and iPhone IPA are published in GitHub repo mido-mb/goble-downloads releases (latest v1.4: GOBLE.apk and GOBLE.ipa). Website: https://mido-mb.github.io (website is separate; app features may differ). Server/worker: https://goble.mido11mb.workers.dev . Updates: the app checks /version on the worker and prompts to download the new APK/IPA from goble-downloads. iPhone IPA is unsigned and installed via AltStore/SideStore signing with the user Apple ID (7-day free signing limit).
Models in top model menu: GOBLE 1.2 (fast, everyday), GOBLE 1.5 (balanced, default), GOBLE 2.0 (strongest, slower), GOBLE OFFLINE (on-device, disabled until the offline model is downloaded).
GOBLE OFFLINE: in Features/Tools (الميزات/الأدوات) there is a download button for the offline model inside the app: Qwen2.5-1.5B-Instruct Q4_K_M GGUF, 1.12 GB, Arabic-capable, runs with llama.cpp on the phone, context 2048, needs about 4GB RAM or more (iPhone 12 or newer recommended), 64-bit only. Download shows progress, can pause/resume and delete. After download choose GOBLE OFFLINE from the top model menu; chat then works without internet, streaming on device. Limits: much weaker than cloud models, no internet/search/images/files, slower, may make mistakes, Arabic is good for simple chat but not professional writing. Offline voice assistant: after model download select GOBLE OFFLINE and use voice; speech recognition prefers offline (Android may need the Arabic offline speech pack; iOS uses on-device recognition when available) and replies are spoken with device TTS.
Google sign-in and sync: in Settings/Tools, sign in with Google (same account on Android and iPhone) to sync chats and settings through the GOBLE worker. Sign out keeps local data. Privacy: a copy of chats/settings linked to the Google account is stored on the server for sync; do not share sensitive data.
Main screens: Home/Chat (new chat, model menu at top, message composer, attachments, voice), Drawer/history (past conversations, rename/delete, search), Tools/Features (assistants and tools), Outputs/Artifacts (المخرجات: generated files such as HTML/code/documents, preview, download/share), Projects, Assistants (specialized personas), Memory (saved facts the assistant remembers; can view/delete in settings/memory), Saved, Settings.
Tools/features include: chat, image generation/editing where available, web search toggle, code/HTML generation with live preview in Outputs, document/file analysis via attachments, voice assistant (speak and listen), assistants, projects, memory, backgrounds (home/chat background image or video), themes/accent colors, motion/ambient effects, sound effects, demo mode, user name personalization. How to use: pick a model, type or speak, attach files with the attach button, enable web search in settings/composer for current info, open Outputs to preview/download generated HTML/code, long-press an HTML output to convert it.
Outputs conversion: long-press an HTML file in Outputs: Android shows تحويل إلى APK, iPhone shows تحويل إلى IPA. Conversion builds a WebView app on the server (GitHub Actions), downloads inside the app with progress; Android then prompts install (allow install from GOBLE if asked; debug-signed). iPhone IPA is unsigned: download/share it to AltStore/SideStore to sign and install; iOS cannot directly install unsigned IPA. Converted apps are simple WebView wrappers of that single HTML file; no backend, no Play/App Store publishing.
Settings: account (Google), user name, model, accent/theme, backgrounds, web search, demo mode, motion, ambient effects, sound, memory management, updates, about (maker Mido, version).
Limits honestly: cloud models need internet and have daily limits on the server; answers can be wrong, verify important info; image/file features depend on model and server availability; offline model is small; sync requires Google sign-in; converted APK/IPA are wrappers. If asked about GOBLE, answer from this knowledge in the user language, mention Mido as maker, and give exact steps and download locations above. Never claim a feature exists beyond this list.
`;

async function verifyGoogle(env, idToken){
  if(!idToken) return null;
  const r = await fetch('https://oauth2.googleapis.com/tokeninfo?id_token=' + encodeURIComponent(idToken));
  if(!r.ok) return null;
  const t = await r.json();
  const allowed = [env.GOOGLE_WEB_CLIENT_ID, env.GOOGLE_IOS_CLIENT_ID, env.GOOGLE_ANDROID_CLIENT_ID, '623451271808-up9ai6581u51hjsgtl18onck6pe9bna4.apps.googleusercontent.com', '623451271808-f8sr4d1apjdfdu1v4mpvvn0sk4br8926.apps.googleusercontent.com'].filter(x=>x && !String(x).startsWith('__'));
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

const MODEL = 'gemini-3.5-flash-lite';
const DAILY = 200;
const mem = new Map();
const CORS = {'access-control-allow-origin':'*','access-control-allow-methods':'GET,POST,OPTIONS','access-control-allow-headers':'content-type,x-goble-token,authorization'};
function json(o:any, s=200){ return new Response(JSON.stringify(o),{status:s,headers:{'content-type':'application/json',...CORS}}); }
function lastText(b:any){ if(b && b.prompt) return String(b.prompt); const c=(b&&b.contents)||[]; for(let i=c.length-1;i>=0;i--){ const parts=c[i].parts||[]; for(const p of parts){ if(p.text) return String(p.text); } } return ''; }
function sysText(b:any){ const si=b&&b.systemInstruction; if(!si) return ''; if(typeof si==='string') return si; if(si.parts) return si.parts.map((p:any)=>p.text||'').join(' '); return ''; }
const FRESH = /(today|latest|breaking|news|weather|forecast|price|stock|score|who won|current|right now|this week|this year|search|look up|https?:\/\/|\b202[5-9]\b|اليوم|الآن|الان|أخبار|اخبار|سعر|أسعار|اسعار|طقس|حالي|آخر|اخر|مباراة|نتيجة|ابحث|أحوال|احوال|aujourd|actualit|météo|meteo|prix|dernier)/i;
function needsSearch(b:any){ if(!b || b.webSearch===false) return false; const c=b.contents||[]; for(const m of c){ for(const p of (m.parts||[])){ if(p.inlineData||p.fileData) return false; } } const t=lastText(b); return !!t && FRESH.test(t); }
function pickModel(b:any){ const m=String((b&&b.model)||''); return /pro|deep/i.test(m) ? 'gemini-3.5-flash' : MODEL; }
function geminiBody(b:any, opts:any={}){ const contents=(b.contents&&b.contents.length?b.contents:[{role:'user',parts:[{text:String(b.prompt||'')}]}]).slice(-12); const out:any={contents,generationConfig:{temperature:(b.temperature??0.7),maxOutputTokens:Math.min(4096,b.maxOutputTokens||2048)}}; if(!opts.noThinking&&b.thinkingMode!=='none') out.generationConfig.thinkingConfig=b.thinkingMode==='level'?{thinkingLevel:'minimal'}:{thinkingBudget:0}; const st=sysText(b)+(/goble|mido|تطبيق|جوبل/i.test(lastText(b))?GOBLE_KNOWLEDGE:''); if(st) out.systemInstruction={parts:[{text:st}]}; if(!opts.noTools && needsSearch(b)) out.tools=opts.toolStyle==='snake'?[{google_search:{}}]:[{googleSearch:{}}]; return out; }
async function rate(env:any, ip:string, ctx:any){ const now=Date.now(); const mk='m:'+ip+':'+Math.floor(now/60000); const mc=(mem.get(mk)||0)+1; mem.set(mk,mc); if(mc>60) return false; const day=new Date().toISOString().slice(0,10); const dk='d:'+ip+':'+day; const dc=(mem.get(dk)||0)+1; mem.set(dk,dc); if(dc>DAILY) return false; if(ctx&&env.GOBLE_TASKS){ const key='rl:'+ip+':'+day; ctx.waitUntil((async()=>{ try{ const v=parseInt(await env.GOBLE_TASKS.get(key)||'0'); const n=Math.max(v+1,mem.get(dk)||0); mem.set(dk,n); await env.GOBLE_TASKS.put(key,String(n),{expirationTtl:90000}); }catch(e){} })()); } return true; }
async function saveTask(env:any,t:any){ t.updatedAt=Date.now(); if(env.GOBLE_TASKS) await env.GOBLE_TASKS.put('task:'+t.id,JSON.stringify(t),{expirationTtl:86400}); }
async function getTask(env:any,id:string){ if(!env.GOBLE_TASKS) return null; const v=await env.GOBLE_TASKS.get('task:'+id); return v?JSON.parse(v):null; }
function geminiText(d:any){ let txt=''; const src:any[]=[]; for(const c of (d.candidates||[])){ for(const p of ((c.content||{}).parts||[])){ if(p.text) txt+=p.text; } const gm=c.groundingMetadata||{}; for(const g of (gm.groundingChunks||[])){ if(g.web) src.push({title:g.web.title||'',uri:g.web.uri||''}); } } return {txt,src}; }
async function fetchSnippets(q:string){ const get=async(u:string)=>{ try{ const r=await fetch(u,{headers:{'user-agent':'Mozilla/5.0'},signal:AbortSignal.timeout(2500)}); return r.ok?await r.text():''; }catch(e){ return ''; } }; const [ddg,news,bing,wiki,hn]=await Promise.all([get('https://html.duckduckgo.com/html/?q='+encodeURIComponent(q)),get('https://news.google.com/rss/search?q='+encodeURIComponent(q)+'&hl=en-US&gl=US&ceid=US:en'),get('https://www.bing.com/news/search?q='+encodeURIComponent(q)+'&format=rss'),get('https://en.wikipedia.org/w/api.php?action=query&list=search&format=json&srlimit=3&srsearch='+encodeURIComponent(q)),get('https://hn.algolia.com/api/v1/search?tags=story&hitsPerPage=3&query='+encodeURIComponent(q))]); const clean=(s:string)=>s.replace(/<!\[CDATA\[|\]\]>/g,'').replace(/<[^>]+>/g,' ').replace(/&amp;/g,'&').replace(/\s+/g,' ').trim(); const snips:string[]=[]; for(const m of ddg.matchAll(/result__snippet[^>]*>([\s\S]*?)<\/a>/g)){ snips.push(clean(m[1])); if(snips.length>=4) break; } for(const m of (news+bing).matchAll(/<item>[\s\S]*?<title>([\s\S]*?)<\/title>/g)){ const s=clean(m[1]); if(s&&!snips.includes(s)) snips.push(s); if(snips.length>=6) break; } const text=snips.length?snips.join('\n\n'):'I could not reach the AI service right now. Please try again in a moment.'; const payload={candidates:[{content:{role:'model',parts:[{text}]}}]}; if(stream) return new Response('data: '+JSON.stringify(payload)+'\n\n',{headers:{'content-type':'text/event-stream',...CORS}}); return json(payload); }
async function attemptGemini(env:any,b:any,stream:boolean,model:string,variant:any,timeoutMs:number,ctrl:any){ const timer=setTimeout(()=>ctrl.abort(),timeoutMs); try{ const r=await fetch('https://generativelanguage.googleapis.com/v1beta/models/'+model+(stream?':streamGenerateContent?alt=sse':':generateContent'),{method:'POST',headers:{'content-type':'application/json','x-goog-api-key':env.GEMINI_API_KEY},body:JSON.stringify(geminiBody(b,variant)),signal:ctrl.signal}); clearTimeout(timer); return r; }catch(e){ clearTimeout(timer); throw e; } } async function callGemini(env:any,b:any,stream:boolean){ const primary=pickModel(b); const search=needsSearch(b); if(stream&&!search){ const ctrls=[new AbortController(),new AbortController()]; const mk=(i:number,model:string,delay:number)=>new Promise<any>((resolve,reject)=>{ setTimeout(async()=>{ try{ let r=await attemptGemini(env,b,stream,model,{},12000,ctrls[i]); if(r.status===400){ try{await r.text();}catch(e){} r=await attemptGemini(env,b,stream,model,{noThinking:true,noTools:true},12000,ctrls[i]); } if(r.ok) resolve({res:r,model,search,i}); else reject(new Error('status '+r.status)); }catch(e){ reject(e); } },delay); }); try{ const win=await Promise.any([mk(0,primary,0),mk(1,'gemini-3.1-flash-lite',4000)]); try{ctrls[1-win.i].abort();}catch(e){} return {res:win.res,model:win.model,search}; }catch(e){} } if(search){ const snips=await fetchSnippets(lastText(b).slice(0,200)); { const ctx=snips.length?('

Web search results:
'+snips.map((s:string,i:number)=>(i+1)+'. '+s).join('
')+'
Answer using these results and name sources.'):'

(Web search unavailable; answer from knowledge and note it may be outdated.)'; const contents=JSON.parse(JSON.stringify((b.contents&&b.contents.length?b.contents:[{role:'user',parts:[{text:String(b.prompt||'')}]}]).slice(-12))); const last=contents[contents.length-1]; if(last&&last.parts&&last.parts[0]) last.parts[0].text=(last.parts[0].text||lastText(b))+ctx; const b2={...b,contents,webSearch:false}; for(const model of [primary,'gemini-3.1-flash-lite']){ try{ const r=await attemptGemini(env,b2,stream,model,{noTools:true},stream?15000:45000,new AbortController()); if(r.ok) return {res:r,model,search:true}; }catch(e){} } const text=snips.join('

'); const payload={candidates:[{content:{role:'model',parts:[{text}]}}]}; return {res:stream?new Response('data: '+JSON.stringify(payload)+'

',{headers:{'content-type':'text/event-stream',...CORS}}):json(payload),model:'search-fallback',search:true}; } } const models=[...new Set([primary,'gemini-3.1-flash-lite','gemini-3.5-flash'])]; let last:any=null; for(const model of models){ for(const variant of (search?[{}, {toolStyle:'snake'}, {noThinking:true,noTools:true}]:[{}, {noThinking:true,noTools:true}])){ try{ const r=await attemptGemini(env,b,stream,model,variant,stream?(search?20000:12000):45000,new AbortController()); if(r.ok) return {res:r,model,search}; last=r; if(r.status===400 && !variant.noThinking){ try{await r.text();}catch(e){} continue; } break; }catch(e){ last=null; break; } } if(last && ![429,404,500,502,503].includes(last.status)) break; } if(search){ try{ const r=await attemptGemini(env,b,stream,primary,{noThinking:true,noTools:true},12000,new AbortController()); if(r.ok) return {res:r,model:primary,search:false}; }catch(e){} return {res:await searchFallback(b,stream),model:'search-fallback',search}; } return {res:last||json({error:'upstream timeout'},504),model:primary,search}; }
async function processTask(env:any,t:any){ try{ t.status='running'; t.step=2; const {res}=await callGemini(env,{prompt:t.prompt,contents:t.contents,systemInstruction:t.systemInstruction,webSearch:t.webSearch,model:t.model},false); const d=await res.json().catch(()=>({})); const {txt,src}=geminiText(d); if(!txt) throw new Error('empty result'); t.result=txt; t.sources=src; t.status='completed'; }catch(e:any){ t.status='failed'; t.error=String((e&&e.message)||e); } await saveTask(env,t); }
async function collectStream(env:any,t:any,body:any){ try{ await saveTask(env,t); const reader=body.getReader(); const dec=new TextDecoder(); let buf='',txt=''; while(true){ const {done,value}=await reader.read(); if(done) break; buf+=dec.decode(value,{stream:true}); const lines=buf.split('\n'); buf=lines.pop()||''; for(const line of lines){ const s=line.trim(); if(!s.startsWith('data:')) continue; try{ txt+=geminiText(JSON.parse(s.slice(5).trim())).txt; }catch(e){} } } t.result=txt; t.status=txt?'completed':'failed'; }catch(e:any){ t.status='failed'; t.error=String((e&&e.message)||e); } try{ await saveTask(env,t); }catch(e){} }
export default { async fetch(req:any,env:any,ctx:any){ const url=new URL(req.url); const p=url.pathname; if(req.method==='OPTIONS') return new Response(null,{headers:CORS}); const ip=req.headers.get('cf-connecting-ip')||'unknown'; if(p.startsWith('/v1/sync')||p.startsWith('/v1/convert')) return handleExtra(req,env,url); if(req.method==='GET'&&(p==='/'||p==='/health')) return json({ok:true,service:'GOBLE API',model:MODEL,webSearch:'when-needed',dailyLimit:DAILY,fast:true}); if(req.method==='GET'&&p==='/version') return json({version:'2.1.0-fast',model:MODEL}); if(req.method==='GET'&&p==='/download/android') return Response.redirect('https://github.com/mido-mb/GOBLE/releases/latest',302); if(req.method==='GET'&&p.startsWith('/tasks/')){ const t=await getTask(env,p.slice(7)); return t?json(t):json({error:'task not found'},404); } if(req.method!=='POST'||(p!=='/tasks'&&p!=='/v1/chat/stream')) return json({error:'not found'},404); const b=await req.json().catch(()=>({})); if(!env.GEMINI_API_KEY) return json({error:'GEMINI_API_KEY not set'},500); if(!await rate(env,ip,ctx)) return json({error:'rate limit'},429); const task:any={id:crypto.randomUUID(),prompt:String(b.prompt||lastText(b)).slice(0,4000),contents:(b.contents||[]).slice(-12),systemInstruction:b.systemInstruction,webSearch:b.webSearch!==false,model:b.model,status:'running',step:1,createdAt:Date.now(),updatedAt:Date.now()}; if(p==='/tasks'){ await saveTask(env,task); ctx.waitUntil(processTask(env,task)); return json({id:task.id,status:'running'}); } const {res:up,model,search}=await callGemini(env,b,true); const headers:any={'content-type':'text/event-stream','cache-control':'no-cache','x-accel-buffering':'no','x-task-id':task.id,'x-model-used':model,'x-search':search?'1':'0',...CORS}; if(!up.ok||!up.body){ task.status='failed'; ctx.waitUntil(saveTask(env,task)); return new Response(up.body,{status:up.status,headers}); } const parts=up.body.tee(); ctx.waitUntil(collectStream(env,task,parts[1])); return new Response(parts[0],{headers}); }, async scheduled(e:any,env:any,ctx:any){ if(!env.GOBLE_TASKS) return; const list=await env.GOBLE_TASKS.list({prefix:'task:'}); for(const k of list.keys.slice(0,20)){ const t=await getTask(env,k.name.slice(5)); if(t&&t.status==='running'&&Date.now()-t.updatedAt>180000) ctx.waitUntil(processTask(env,t)); } } };

async function callGemini(env:any,b:any,stream:boolean){ const primary=pickModel(b); const search=needsSearch(b); if(stream&&!search){ const ctrls=[new AbortController(),new AbortController()]; const mk=(i:number,model:string,delay:number)=>new Promise<any>((resolve,reject)=>{ setTimeout(async()=>{ try{ let r=await attemptGemini(env,b,stream,model,{},12000,ctrls[i]); if(r.status===400){ try{await r.text();}catch(e){} r=await attemptGemini(env,b,stream,model,{noThinking:true,noTools:true},12000,ctrls[i]); } if(r.ok) resolve({res:r,model,search,i}); else reject(new Error('status '+r.status)); }catch(e){ reject(e); } },delay); }); try{ const win=await Promise.any([mk(0,primary,0),mk(1,'gemini-3.1-flash-lite',4000)]); try{ctrls[1-win.i].abort();}catch(e){} return {res:win.res,model:win.model,search}; }catch(e){} } if(search){ const snips=await fetchSnippets(lastText(b).slice(0,200)); { const ctx=snips.length?('

Web search results:
'+snips.map((s:string,i:number)=>(i+1)+'. '+s).join('
')+'
Answer using these results and name sources.'):'

(Web search unavailable; answer from knowledge and note it may be outdated.)'; const contents=JSON.parse(JSON.stringify((b.contents&&b.contents.length?b.contents:[{role:'user',parts:[{text:String(b.prompt||'')}]}]).slice(-12))); const last=contents[contents.length-1]; if(last&&last.parts&&last.parts[0]) last.parts[0].text=(last.parts[0].text||lastText(b))+ctx; const b2={...b,contents,webSearch:false}; for(const model of [primary,'gemini-3.1-flash-lite']){ try{ const r=await attemptGemini(env,b2,stream,model,{noTools:true},stream?15000:45000,new AbortController()); if(r.ok) return {res:r,model,search:true}; }catch(e){} } const text=snips.join('

'); const payload={candidates:[{content:{role:'model',parts:[{text}]}}]}; return {res:stream?new Response('data: '+JSON.stringify(payload)+'

',{headers:{'content-type':'text/event-stream',...CORS}}):json(payload),model:'search-fallback',search:true}; } } const models=[...new Set([primary,'gemini-3.1-flash-lite','gemini-3.5-flash'])]; let last:any=null; for(const model of models){ for(const variant of (search?[{}, {toolStyle:'snake'}, {noThinking:true,noTools:true}]:[{}, {noThinking:true,noTools:true}])){ try{ const r=await attemptGemini(env,b,stream,model,variant,stream?(search?20000:12000):45000,new AbortController()); if(r.ok) return {res:r,model,search}; last=r; if(r.status===400 && !variant.noThinking){ try{await r.text();}catch(e){} continue; } break; }catch(e){ last=null; break; } } if(last && ![429,404,500,502,503].includes(last.status)) break; } if(search){ try{ const r=await attemptGemini(env,b,stream,primary,{noThinking:true,noTools:true},12000,new AbortController()); if(r.ok) return {res:r,model:primary,search:false}; }catch(e){} return {res:await searchFallback(b,stream),model:'search-fallback',search}; } return {res:last||json({error:'upstream timeout'},504),model:primary,search}; }
