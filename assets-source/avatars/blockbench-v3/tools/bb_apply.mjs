// node bb_apply.mjs <batch.json> : replaces all geometry in the open Blockbench project (via DevTools port 9333)
import fs from 'fs';
const batch=JSON.parse(fs.readFileSync(process.argv[2],'utf8'));
const list=await (await fetch('http://127.0.0.1:9333/json')).json();
const ws=new WebSocket(list.find(t=>t.type==='page').webSocketDebuggerUrl);
await new Promise(r=>ws.onopen=r);
const js=`(()=>{const b=${JSON.stringify(batch)};
 Undo.initEdit({outliner:true,elements:[...Outliner.elements]});
 [...Outliner.elements].forEach(e=>e.remove()); [...Group.all].forEach(g=>g.remove(false));
 const G={};
 for(const g of b.create_groups){const grp=new Group({name:g.name,origin:g.origin,rotation:g.rotation||[0,0,0]});
   grp.addTo(g.parent?G[g.parent]:undefined); grp.init(); G[g.name]=grp;}
 let n=0; for(const c of b.create_cubes){const cube=new Cube({name:c.name,from:c.from,to:c.to,origin:c.origin,rotation:c.rotation||[0,0,0],inflate:c.inflate||0,box_uv:true});
   cube.addTo(c.parent?G[c.parent]:undefined); cube.init(); n++;}
 Undo.finishEdit('${batch.undo_label}'); Canvas.updateAll(); return Object.keys(G).length+' groups, '+n+' cubes';})()`;
ws.onmessage=e=>{const m=JSON.parse(e.data);console.log(m.result?.result?.value??JSON.stringify(m.result).slice(0,800));ws.close();};
ws.send(JSON.stringify({id:1,method:'Runtime.evaluate',params:{expression:js,returnByValue:true}}));
