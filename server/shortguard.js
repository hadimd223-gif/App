(function(){
function rr(n,x){return(n>>>x)|(n<<(32-x))}
var K=[0x428a2f98,0x71374491,0xb5c0fbcf,0xe9b5dba5,0x3956c25b,0x59f111f1,0x923f82a4,0xab1c5ed5,0xd807aa98,0x12835b01,0x243185be,0x550c7dc3,0x72be5d74,0x80deb1fe,0x9bdc06a7,0xc19bf174,0xe49b69c1,0xefbe4786,0x0fc19dc6,0x240ca1cc,0x2de92c6f,0x4a7484aa,0x5cb0a9dc,0x76f988da,0x983e5152,0xa831c66d,0xb00327c8,0xbf597fc7,0xc6e00bf3,0xd5a79147,0x06ca6351,0x14292967,0x27b70a85,0x2e1b2138,0x4d2c6dfc,0x53380d13,0x650a7354,0x766a0abb,0x81c2c92e,0x92722c85,0xa2bfe8a1,0xa81a664b,0xc24b8b70,0xc76c51a3,0xd192e819,0xd6990624,0xf40e3585,0x106aa070,0x19a4c116,0x1e376c08,0x2748774c,0x34b0bcb5,0x391c0cb3,0x4ed8aa4a,0x5b9cca4f,0x682e6ff3,0x748f82ee,0x78a5636f,0x84c87814,0x8cc70208,0x90befffa,0xa4506ceb,0xbef9a3f7,0xc67178f2];
function sha256(s){var b=unescape(encodeURIComponent(s)),l=b.length,w=[],i,j;for(i=0;i<l;i++)w[i>>2]|=b.charCodeAt(i)<<(24-(i%4)*8);w[l>>2]|=0x80<<(24-(l%4)*8);w[(((l+8)>>6)+1)*16-1]=l*8;
var H=[0x6a09e667,0xbb67ae85,0x3c6ef372,0xa54ff53a,0x510e527f,0x9b05688c,0x1f83d9ab,0x5be0cd19];
for(i=0;i<w.length;i+=16){var a=H.slice(),W=w.slice(i,i+16);for(j=16;j<64;j++){var s0=rr(W[j-15],7)^rr(W[j-15],18)^(W[j-15]>>>3),s1=rr(W[j-2],17)^rr(W[j-2],19)^(W[j-2]>>>10);W[j]=(W[j-16]+s0+W[j-7]+s1)|0}
for(j=0;j<64;j++){var S1=rr(a[4],6)^rr(a[4],11)^rr(a[4],25),ch=(a[4]&a[5])^(~a[4]&a[6]),t1=(a[7]+S1+ch+K[j]+W[j])|0,S0=rr(a[0],2)^rr(a[0],13)^rr(a[0],22),mj=(a[0]&a[1])^(a[0]&a[2])^(a[1]&a[2]),t2=(S0+mj)|0;a=[(t1+t2)|0,a[0],a[1],a[2],(a[3]+t1)|0,a[4],a[5],a[6]]}
for(j=0;j<8;j++)H[j]=(H[j]+a[j])|0}
return H.map(function(x){return('00000000'+(x>>>0).toString(16)).slice(-8)}).join('')}
var ev=0;['touchstart','pointerdown','mousedown','keydown','scroll','touchmove','click'].forEach(function(e){addEventListener(e,function(){ev++},{passive:true,capture:true})});
window.MHXG=async function(body){
  var r,j={};
  for(var i=0;i<3;i++){
    try{r=await fetch('/api/short/open',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({kind:body.kind,cid:body.cid,s:body.s})});j=await r.json()}catch(e){r=null;j={}}
    if(r&&r.status<500)break;
    await new Promise(function(f){setTimeout(f,2000)});
  }
  if(!r)r={ok:false};
  var t0=Date.now();
  if(j.done)return Object.assign({},body,{again:1});
  if(!r.ok||!j.ch)return Object.assign({},body,{guard:'x'});
  var need='0'.repeat(j.diff||4),n=0;
  for(;;n++){if(sha256(j.ch+n).indexOf(need)===0)break;if(n%1500===0)await new Promise(function(f){setTimeout(f,0)})}
  var left=((j.wait||6)+1)*1000-(Date.now()-t0);if(left>0)await new Promise(function(f){setTimeout(f,left)});
  return Object.assign({},body,{pow:n,ev:ev,ch:j.ch,wd:navigator.webdriver?1:0,sw:screen.width+'x'+screen.height,tz:(new Date()).getTimezoneOffset()});
}})();

/* Contact Admin block under every "Cheater Detected" message */
new MutationObserver(function(){
  var c=document.querySelector('.cheat');
  if(!c||document.getElementById('mhxadm'))return;
  var box=document.createElement('div');box.id='mhxadm';box.style.marginTop='16px';
  box.innerHTML='<a target="_blank" rel="noopener" style="display:flex;align-items:center;justify-content:center;gap:10px;padding:14px;border-radius:16px;background:#229ED9;color:#fff;font-weight:800;text-decoration:none"><svg width="24" height="24" viewBox="0 0 24 24" fill="#fff"><path d="M21.9 4.3 18.7 19.4c-.2 1.1-.9 1.3-1.8.8l-4.9-3.6-2.4 2.3c-.3.3-.5.5-1 .5l.4-5 9.1-8.2c.4-.4-.1-.6-.6-.2L6.2 13.1 1.4 11.6c-1-.3-1.1-1 .2-1.5L20.500 2.800c.9-.3 1.700.2 1.400 1.500z"/></svg>Contact Admin</a><p style="margin:10px 0 0">স্ক্রিনশট নিয়ে অ্যাডমিনকে পাঠান</p>';
  c.parentNode.appendChild(box);
  var a=box.querySelector('a');a.style.display='none';
  fetch('/api/guard/contact').then(function(r){return r.json()}).then(function(j){if(j.support){a.href=j.support;a.style.display='flex'}}).catch(function(){});
}).observe(document.documentElement,{childList:true,subtree:true});
