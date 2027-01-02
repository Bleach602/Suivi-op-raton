(() => {
"use strict";
const reference=document.getElementById("tracking-reference");
const copyButton=document.querySelector("[data-copy-reference]");
const feedback=document.querySelector(".copy-feedback");
copyButton?.addEventListener("click",async()=>{
 try{await navigator.clipboard.writeText(reference.textContent.trim());feedback.textContent="Référence copiée";copyButton.setAttribute("aria-label","Référence copiée");}
 catch{feedback.textContent="Copie indisponible";}
});
document.querySelectorAll("[data-reveal]").forEach(button=>{
 button.addEventListener("click",()=>{
  const value=button.previousElementSibling;if(!value)return;
  const visible=button.getAttribute("aria-expanded")==="true";
  value.textContent=visible?value.dataset.masked:value.dataset.full;
  button.setAttribute("aria-expanded",String(!visible));
  button.textContent=visible?"Afficher":"Masquer";
  button.setAttribute("aria-label",(visible?"Afficher ":"Masquer ")+button.closest(".detail-row").querySelector("dt").textContent.toLowerCase());
 });
});
const block=document.getElementById("estimated-block");if(!block)return;
const deadline=new Date(block.dataset.deadline).getTime();const output=block.querySelector("[data-countdown]");
if(!output||Number.isNaN(deadline)||deadline<=Date.now()){block.remove();return;}
const pad=n=>String(n).padStart(2,"0");let timer;
const tick=()=>{
 const remaining=deadline-Date.now();
 if(remaining<=0){block.remove();window.clearInterval(timer);return;}
 const total=Math.floor(remaining/1000),days=Math.floor(total/86400),hours=Math.floor(total%86400/3600),minutes=Math.floor(total%3600/60),seconds=total%60,parts=[];
 if(days>0)parts.push(days+"j");if(days>0||hours>0)parts.push(hours+"h");if(days>0||hours>0||minutes>0)parts.push(minutes+"min");parts.push(pad(seconds)+"s");output.textContent=parts.join(" ");
};
tick();timer=window.setInterval(tick,1000);
})();