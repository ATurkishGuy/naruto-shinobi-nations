// node shot.mjs <outprefix> [views] ; renders framed views via Blockbench's preview
import fs from 'fs';
const prefix=process.argv[2]||'shot', views=(process.argv[3]||'front,side,back,iso').split(',');
const list=await (await fetch('http://127.0.0.1:9333/json')).json();
const ws=new WebSocket(list.find(t=>t.type==='page').webSocketDebuggerUrl);
let id=0;const pend={};ws.onmessage=e=>{const m=JSON.parse(e.data);if(pend[m.id]){pend[m.id](m);delete pend[m.id];}};
await new Promise(r=>ws.onopen=r);
const ev=src=>new Promise(res=>{const i=++id;pend[i]=res;ws.send(JSON.stringify({id:i,method:'Runtime.evaluate',params:{expression:src,awaitPromise:true,returnByValue:true}}));});
const js=`(async()=>{
 const p=Preview.selected; const box=new THREE.Box3();
 Outliner.elements.forEach(e=>{ if(e.visibility!==false && e.mesh) box.expandByObject(e.mesh); });
 const c=box.getCenter(new THREE.Vector3()), s=box.getSize(new THREE.Vector3()); const r=Math.max(s.x,s.y,s.z)*0.62/Math.tan((p.camPers.fov/2)*Math.PI/180);
 const dirs={front:[0,0.12,-1],back:[0,0.12,1],side:[1,0.12,0],left:[-1,0.12,0],iso:[0.75,0.45,-0.85],top:[0,1,-0.01],low:[0.5,-0.25,-0.9]};
 const out={}; if(p.isOrtho) p.setProjectionMode(false);
 Canvas.scene.background=new THREE.Color(0x2a2d33);
 const was=[Canvas.grid?.visible]; if(Canvas.grid)Canvas.grid.visible=false;
 for(const v of ${JSON.stringify(views)}){const d=new THREE.Vector3(...dirs[v]).normalize();
  p.camera.position.copy(c.clone().add(d.multiplyScalar(r))); p.controls.target.copy(c); p.camera.lookAt(c); p.controls.update?.();
  p.render(); out[v]=p.canvas.toDataURL('image/png');}
 if(Canvas.grid)Canvas.grid.visible=was[0]; Canvas.scene.background=null;
 return {size:[s.x,s.y,s.z].map(n=>+n.toFixed(1)),out};})()`;
const r=await ev(js); const v=r.result?.result?.value;
if(!v){console.log(JSON.stringify(r.result).slice(0,1500));process.exit(1)}
console.log('model size',v.size.join(' x '));
for(const [k,d] of Object.entries(v.out)){const f=`${prefix}_${k}.png`;fs.writeFileSync(f,Buffer.from(d.split(',')[1],'base64'));console.log(f);}
ws.close();
