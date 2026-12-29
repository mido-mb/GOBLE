# PARITY V2
[data-theme=light]{--bg:#FAF9F6;--surface:#FFFFFF;--alt:#F1EFE9;--border:#E4E1D8;--text:#1F1E1B;--sec:#6B6860}
[data-theme=amoled]{--bg:#000000;--surface:#0A0A0A;--alt:#141414;--border:#262626;--text:#F5F5F5;--sec:#9A9A9A}
:root{--ease:cubic-bezier(.4,0,.2,1);--press:120ms;--enter:220ms;--screen:300ms;--sheet:350ms;--trans:250ms;--stagger:60ms}body[data-motion=reduced]{--press:72ms;--enter:132ms;--screen:180ms;--sheet:210ms;--trans:150ms;--stagger:30ms}body[d
let prefs=Object.assign({userName:'',modelName:'gemini-3.5-flash-lite',themeMode:'dark',accentPreset:'custom',customAccentHex:'#E8762D',responseStyle:'balanced',fontScale:1,biometricEnabled:false,pin:'',memoryEnabled:true,webSearchEnabled:f
let store=Object.assign({convs:[],projects:[],assistants:[],memory:[],saved:[],outputs:[],reminders:[]},JSON.parse(localStorage.getItem('goble_store')||'{}'));
function savePrefs(){localStorage.setItem('goble_prefs',JSON.stringify(prefs))}
function saveStore(){try{localStorage.setItem('goble_store',JSON.stringify(store))}catch(e){}}
function applyPrefs(){const t=prefs.themeMode==='system'?(isDark()?'dark':'light'):prefs.themeMode;document.documentElement.dataset.theme=t;document.documentElement.style.setProperty('--acc',accentHex());document.documentElement.style.setPr
window.checkUpdate=async(manual)=>{await loadVersion();if(latestVersion&&localStorage.getItem('goble_seen_version')!==latestVersion){openSheet('<div style="text-align:center">'+logo(60,false)+'<h3>يوجد تحديث جديد</h3><p style="color:var(--s
window.clearAll=()=>{openSheet('<h3>مسح جميع البيانات؟</h3><p style="color:var(--sec)">سيتم حذف المحادثات والمخرجات والإعدادات من هذا المتصفح نهائياً.</p><button class="btn primary" style="width:100%;background:#E5484D;color:#fff" onclick="
html:not([data-theme="light"]) body{background:#000!important}
html:not([data-theme="light"]) #ambient,html:not([data-theme="light"]) .ambient{display:none!important}
if(document.documentElement.dataset.theme!=='light')document.documentElement.dataset.theme='amoled';