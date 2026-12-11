/* צ'אט מוצפן דרך ntfy.sh – ללא חשבון. הנושא והמפתח נגזרים מקוד החיבור. */
(function(){
const NT='https://ntfy.sh/',enc=new TextEncoder(),dec=new TextDecoder();
const b64=a=>{let s='';a.forEach(x=>s+=String.fromCharCode(x));return btoa(s)};
const unb=s=>Uint8Array.from(atob(s),c=>c.charCodeAt(0));
const hex=a=>[...a].map(x=>x.toString(16).padStart(2,'0')).join('');
async function derive(code){
 const base=await crypto.subtle.importKey('raw',enc.encode('wl|'+code),'PBKDF2',false,['deriveBits']);
 const b=new Uint8Array(await crypto.subtle.deriveBits({name:'PBKDF2',salt:enc.encode('wl-trip-chat-v1'),iterations:60000,hash:'SHA-256'},base,384));
 return {key:await crypto.subtle.importKey('raw',b.slice(0,32),'AES-GCM',false,['encrypt','decrypt']),topic:'wl'+hex(b.slice(32,48))};
}
async function seal(key,o){const iv=crypto.getRandomValues(new Uint8Array(12));const c=new Uint8Array(await crypto.subtle.encrypt({name:'AES-GCM',iv},key,enc.encode(JSON.stringify(o))));const r=new Uint8Array(12+c.length);r.set(iv);r.set(c,12);return b64(r)}
async function unseal(key,s){try{const r=unb(s);return JSON.parse(dec.decode(await crypto.subtle.decrypt({name:'AES-GCM',iv:r.slice(0,12)},key,r.slice(12))))}catch(e){return null}}
function devId(){let d=localStorage.getItem('wl_dev');if(!d){d=Array.from(crypto.getRandomValues(new Uint8Array(8)),x=>x.toString(16).padStart(2,'0')).join('');localStorage.setItem('wl_dev',d)}return d}
window.CHAT={
 dev:devId,
 newCode(){return Array.from(crypto.getRandomValues(new Uint8Array(6)),x=>'abcdefghjkmnpqrstuvwxyz23456789'[x%31]).join('')},
 /* open(code, onUpdate(msgs[], state)) -> {send(name,text), close()} */
 open(code,onUpdate){
  const ck='wl_chat_'+code;let M={};try{M=JSON.parse(localStorage.getItem(ck)||'{}')}catch(e){}
  let K=null,es=null,dead=false,online=false;
  const persist=()=>{try{const a=Object.values(M).sort((x,y)=>x.t-y.t).slice(-500);M={};a.forEach(x=>M[x.i]=x);localStorage.setItem(ck,JSON.stringify(M))}catch(e){}};
  const emit=()=>{if(dead)return;onUpdate(Object.values(M).sort((a,b)=>a.t-b.t),online?'online':'offline')};
  async function post(m){const body=await seal(K.key,{i:m.i,t:m.t,n:m.n,u:m.u,x:m.x});const r=await fetch(NT+K.topic,{method:'POST',body});if(!r.ok)throw 0;}
  async function flush(){for(const m of Object.values(M)){if(m.p){try{await post(m);delete m.p;persist();emit()}catch(e){break}}}}
  async function start(){
   emit();
   try{K=await derive(code)}catch(e){onUpdate([],'nocrypto');return}
   let seen=0,retry=0,timer=null;
   const connect=()=>{if(dead)return;try{es&&es.close()}catch(e){}
    es=new EventSource(NT+K.topic+'/sse?since='+(seen?seen:'all'));
    es.onopen=()=>{online=true;retry=0;emit();flush()};
    es.onerror=()=>{online=false;emit();try{es.close()}catch(e){}clearTimeout(timer);timer=setTimeout(connect,Math.min(30000,1500*Math.pow(2,retry++)))};
    es.onmessage=async ev=>{try{const d=JSON.parse(ev.data);if(d.time)seen=Math.max(seen,d.time-5);if(d.event&&d.event!=='message')return;const o=await unseal(K.key,d.message);if(o&&o.i&&!(M[o.i]&&!M[o.i].p)){M[o.i]=o;persist();emit();if(o.u!==devId()&&window.onChatIncoming)try{window.onChatIncoming(o)}catch(e){}}}catch(e){}}};
   connect();
   const wake=()=>{if(document.visibilityState==='visible'){flush();if(!es||es.readyState===2||!online){retry=0;connect()}}};
   window.addEventListener('online',wake);document.addEventListener('visibilitychange',wake);
   setInterval(()=>{if(!dead)flush()},15000);
  }
  start();
  return {
   async send(name,text){if(!K)return false;const m={i:Date.now().toString(36)+Math.random().toString(36).slice(2,6),t:Date.now(),n:name,u:devId(),x:text,p:1};M[m.i]=m;persist();emit();try{await post(m);delete m.p;persist();emit();return true}catch(e){return false}},
   close(){dead=true;try{es&&es.close()}catch(e){}}
  };
 }
};
})();
