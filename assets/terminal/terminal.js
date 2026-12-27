'use strict';
(() => {
  const names=['page','case','line','accent','light','fill','mark','ink'], look={page:'#0b0c0e',mark:'#ffb020'};
  if(typeof Cyberdeck.skin==='function')Cyberdeck.skin().split(',').forEach((c,i)=>{look[names[i]]=c;document.documentElement.style.setProperty('--'+names[i],c);});
  const term = new Terminal({fontSize:14,scrollback:1200,cursorBlink:true,
    allowProposedApi:false,allowTransparency:false,linkHandler:{activate:()=>{}},
    theme:{background:look.page,foreground:'#f0f3fa',cursor:look.mark}});
  const fit = new FitAddon.FitAddon(); term.loadAddon(fit);
  const el = document.getElementById('term'); term.open(el); fit.fit();
  const nav = document.querySelector('nav');
  const send = s => {if(!Cyberdeck.send(s)) term.write('\r\n[Input not sent]\r\n');};
  term.onData(send);
  for(const [label,value] of [['Esc','\x1b'],['Tab','\t'],['Ctrl-C','\x03'],['Ctrl-D','\x04'],['Ctrl-Z','\x1a'],['Ctrl-L','\x0c'],['↑','A'],['↓','B'],['←','D'],['→','C']]) {
    const b=document.createElement('button'); b.textContent=label; b.onpointerdown=e=>e.preventDefault();
    b.onclick=()=>{send('↑↓←→'.includes(label)?(term.modes.applicationCursorKeysMode?'\x1bO':'\x1b[')+value:value);term.focus();}; nav.appendChild(b);
  }
  fit.fit(); Cyberdeck.ready(term.cols,term.rows);
  term.onResize(s=>Cyberdeck.resize(s.cols,s.rows));
  if(window.ResizeObserver)new ResizeObserver(()=>fit.fit()).observe(el);
  window.addEventListener('resize',()=>fit.fit());
  function pump(){
    const s=Cyberdeck.read();
    if(s==='!'){term.write('\r\n[SSH shell closed]\r\n');return;}
    if(!s){setTimeout(pump,35);return;}
    const raw=atob(s), bytes=new Uint8Array(raw.length); for(let i=0;i<raw.length;i++)bytes[i]=raw.charCodeAt(i);
    term.write(bytes,()=>setTimeout(pump,0));
  }
  pump();
})();
