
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
const MODEL='gemini-3.5-flash-lite';const DAILY=200;const mem=new Map();
function json(o:any,s=200){return new Response(JSON.stringify(o),{status:s,headers:{'content-type':'application/json','access-control-allow-origin':'*'}})}
async function rate(env:any,ip:string){const k=ip+':'+Math.floor(Date.now()/60000);const c=(mem.get(k)||0)+1;mem.set(k,c);if(c>30)return false;if(env.GOBLE_TASKS){const key='rl:'+ip+':'+new Date().toISOString().slice(0,10);const v=parseInt(await env.GOBLE_TASKS.get(key)||'0');if(v>=DAILY)return false;await env.GOBLE_TASKS.put(key,String(v+1),{expirationTtl:90000});}return true;}
function geminiBody(b:any){const out:any={contents:b.contents||[{role:'user',parts:[{text:String(b.prompt||'')}]}],generationConfig:{maxOutputTokens:Math.min(b.maxOutputTokens||8192,8192)}};if(b.systemInstruction)out.systemInstruction={parts:[{text:String(b.systemInstruction||'')+GOBLE_KNOWLEDGE}]};/*web search (Google Search grounding) always enabled server-side, regardless of client webSearch flag*/out.tools=[{google_search:{}}];return out;}
async function searchFallback(b:any,stream:boolean,last:any){try{const q=String(b.prompt||b.contents?.[b.contents.length-1]?.parts?.map((p:any)=>p.text||'').join(' ')||'').slice(0,300);if(!q)return last;const r=await fetch('https://lite.duckduckgo.com/lite/?q='+encodeURIComponent(q),{headers:{'user-agent':'Mozilla/5.0'},signal:AbortSignal.timeout(10000)});const h=await r.text();const dec=(s:string)=>s.replace(/<[^>]+>/g,'').replace(/&amp;/g,'&').replace(/&quot;/g,'"').replace(/&lt;/g,'<').replace(/&gt;/g,'>').trim();const items:any[]=[];const links=[...h.matchAll(/href="([^"]*uddg=[^"]+)"[^>]*>(.*?)</gs)];const snips=[...h.matchAll(/result-snippet[^>]*>(.*?)</gs)];for(let i=0;i<links.length&&items.length<5;i++){let u=links[i][1];try{const uu=new URL(u.startsWith('//')?'https:'+u:u);u=uu.searchParams.get('uddg')||u;}catch{}const t=dec(links[i][2]);if(t)items.push({title:t,uri:u,snippet:dec(snips[i]?.[1]||'')});}if(!items.length){const br=await fetch('https://news.google.com/rss/search?q='+encodeURIComponent(q)+'&hl=en-US&gl=US&ceid=US:en',{headers:{'user-agent':'Mozilla/5.0'},signal:AbortSignal.timeout(10000)});const bh=await br.text();const bl=[...bh.matchAll(/<item><title>(.*?)<.*?<link>(.*?)<.*?<pubDate>(.*?)<.*?<source[^>]*>(.*?)</gs)];for(let i=0;i<bl.length&&items.length<5;i++){items.push({title:dec(bl[i][1]),uri:dec(bl[i][2]),snippet:dec(bl[i][4])+' - '+dec(bl[i][3])});}}if(!items.length)return last;const NL=String.fromCharCode(10);const text=items.map((it:any,i:number)=>(i+1)+'. '+it.title+NL+it.snippet+NL+it.uri).join(NL+NL);const payload={candidates:[{content:{parts:[{text}],role:'model'},finishReason:'STOP',groundingMetadata:{webSearchQueries:[q],groundingChunks:items.map((it:any)=>({web:{uri:it.uri,title:it.title}}))}}]};return new Response(stream?'data: '+JSON.stringify(payload)+NL+NL:JSON.stringify(payload),{status:200,headers:{'content-type':stream?'text/event-stream':'application/json','access-control-allow-origin':'*'}});}catch{return last;}}async function callGemini(env:any,b:any,stream:boolean){const models=[MODEL,'gemini-3.5'+'-flash','gemini-3.1'+'-flash-lite'];let last:any=null;for(const m of models){let r:any;try{r=await fetch('https://generativelanguage.googleapis.com/v1beta/models/'+m+(stream?':streamGenerateContent?alt=sse':':generateContent'),{method:'POST',headers:{'content-type':'application/json','x-goog-api-key':env.GEMINI_API_KEY},body:JSON.stringify(geminiBody(b)),signal:AbortSignal.timeout(20000)});}catch{continue;}if(r.ok)return r;last=r;if(r.status!==429&&r.status!==404)return r;}const nb:any=geminiBody(b);delete nb.tools;const r2=await fetch('https://generativelanguage.googleapis.com/v1beta/models/'+models[1]+(stream?':streamGenerateContent?alt=sse':':generateContent'),{method:'POST',headers:{'content-type':'application/json','x-goog-api-key':env.GEMINI_API_KEY},body:JSON.stringify(nb)});return r2.ok?r2:searchFallback(b,stream,last);}
async function saveTask(env:any,t:any){if(env.GOBLE_TASKS)await env.GOBLE_TASKS.put('task:'+t.id,JSON.stringify(t),{expirationTtl:604800});mem.set('task:'+t.id,t);}
async function getTask(env:any,id:string){if(env.GOBLE_TASKS){const v=await env.GOBLE_TASKS.get('task:'+id);if(v)return JSON.parse(v);}return mem.get('task:'+id)||null;}
async function processTask(env:any,id:string){let t=await getTask(env,id);if(!t||t.status==='done')return;t.status='running';t.updatedAt=Date.now();await saveTask(env,t);try{if(!env.GEMINI_API_KEY)throw new Error('not ready');if(t.step===0){const r=await callGemini(env,{prompt:'Plan briefly:\n'+t.prompt,systemInstruction:t.systemInstruction,contents:t.contents},false);const j:any=await r.json();t.plan=j.candidates?.[0]?.content?.parts?.map((p:any)=>p.text||'').join('')||'';t.step=1;t.updatedAt=Date.now();await saveTask(env,t);}const r=await callGemini(env,{prompt:t.prompt+'\nPlan:\n'+(t.plan||'')+'\nExecute fully, final result.',systemInstruction:t.systemInstruction,contents:t.contents,webSearch:t.webSearch},false);const j:any=await r.json();if(!r.ok)throw new Error(j.error?.message||'Gemini error');const NL=String.fromCharCode(10);const src=[...new Set((j.candidates?.[0]?.groundingMetadata?.groundingChunks||[]).map((c:any)=>c.web?.uri).filter(Boolean))];t.result=(j.candidates?.[0]?.content?.parts?.map((p:any)=>p.text||'').join('')||'')+(src.length?NL+NL+'Sources:'+NL+src.map((u:any)=>'- '+u).join(NL):'');t.status='done';t.step=2;}catch(e:any){t.status='error';t.error=String(e.message||e);}t.updatedAt=Date.now();await saveTask(env,t);}
export default{async fetch(req:Request,env:any,ctx:any){const url=new URL(req.url);const ip=req.headers.get('cf-connecting-ip')||'x';if(req.method==='OPTIONS')return new Response(null,{headers:{'access-control-allow-origin':'*','access-control-allow-headers':'*','access-control-allow-methods':'GET,POST,OPTIONS'}});if(url.pathname.startsWith('/v1/sync/')||url.pathname.startsWith('/v1/convert'))return handleExtra(req,env,url);if(url.pathname==='/health')return json({ok:true,hasKey:!!env.GEMINI_API_KEY,hasTokens:true,model:MODEL,webSearch:true,dailyLimit:DAILY,remaining:DAILY,message:env.GEMINI_API_KEY?'ready':'not ready'});if(url.pathname==='/version')return json({latestVersionCode:6,latestVersionName:'1.4.1',minVersionCode:1,updateUrl:'https://github.com/mido-mb/goble-downloads/releases/download/v1.4/GOBLE.apk',releaseNotes:'embedded server'});if(url.pathname.startsWith('/tasks/')&&req.method==='GET'){const t=await getTask(env,url.pathname.slice(7));return t?json(t):json({error:'not found'},404);}if(req.method!=='POST')return json({ok:true,service:'GOBLE',model:MODEL});const text=await req.text();if(text.length>200000)return json({error:'too large'},413);if(!(await rate(env,ip)))return json({error:'daily limit'},429);let b:any={};try{b=JSON.parse(text||'{}')}catch(e){return json({error:'bad json'},400)}if(!env.GEMINI_API_KEY)return json({error:'not ready'},503);if(url.pathname==='/tasks'||url.pathname==='/v1/chat/stream'){const prompt=b.prompt||b.contents?.slice(-1)?.[0]?.parts?.map((p:any)=>p.text||'').join('')||'';const t={id:crypto.randomUUID(),status:'pending',step:url.pathname==='/tasks'?0:1,prompt:String(prompt).slice(0,20000),contents:b.contents,systemInstruction:b.systemInstruction,webSearch:!!b.webSearch,createdAt:Date.now(),updatedAt:Date.now()};await saveTask(env,t);ctx.waitUntil(processTask(env,t.id));if(url.pathname==='/tasks')return json({id:t.id,status:t.status});const up=await callGemini(env,b,true);return new Response(up.body,{status:up.status,headers:{'content-type':'text/event-stream','cache-control':'no-cache','x-task-id':t.id,'x-model-used':MODEL,'access-control-allow-origin':'*'}});}return json({error:'not found'},404);},async scheduled(e:any,env:any,ctx:any){if(!env.GOBLE_TASKS)return;const list=await env.GOBLE_TASKS.list({prefix:'task:',limit:50});let n=0;for(const k of list.keys){if(n>=3)break;const v=await env.GOBLE_TASKS.get(k.name);if(!v)continue;const t=JSON.parse(v);if(t.status==='pending'||(t.status==='running'&&Date.now()-t.updatedAt>120000)){ctx.waitUntil(processTask(env,t.id));n++;}}}};
// GOBLE 

