/* X-Lunar desktop ad shield (runs in every frame).
   Removes ad iframes/scripts as they are added, stops scripted popups,
   and sends link clicks that would open a new window to the main window
   (top-level navigation to another site is then opened in the browser). */
(()=>{
 const AD=["doubleclick.net","googlesyndication.com","googleadservices.com","popads.net","popcash.net",
  "propellerads.com","propu.sh","exoclick.com","exosrv.com","juicyads.com","trafficjunky.net","adsterra.com",
  "highperformanceformat.com","profitablecpmrate.com","effectivegatecpm.com","adcash.com","clickadu.com",
  "hilltopads.net","onclickads.net","a-ads.com","monetag.com","popunder.net","taboola.com","outbrain.com",
  "adnxs.com","criteo.com","revcontent.com","histats.com","scorecardresearch.com"];
 const bad=u=>{try{const h=new URL(u,location.href).hostname.toLowerCase();return AD.some(d=>h===d||h.endsWith("."+d))}catch{return false}};
 window.open=function(){return null};
 const kill=n=>{if((n.tagName==="IFRAME"||n.tagName==="SCRIPT")&&bad(n.src))n.remove()};
 new MutationObserver(ms=>ms.forEach(m=>m.addedNodes.forEach(n=>{
  if(n.nodeType!==1)return;kill(n);n.querySelectorAll&&n.querySelectorAll("iframe,script").forEach(kill);
 }))).observe(document,{childList:true,subtree:true});
 document.addEventListener("click",e=>{
  const a=e.target.closest&&e.target.closest("a[target=_blank]");
  if(a&&/^https?:/.test(a.href)){e.preventDefault();if(!bad(a.href))location.href=a.href}
 },true);
})();
