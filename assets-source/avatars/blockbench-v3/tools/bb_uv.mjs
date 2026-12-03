// node bb_uv.mjs <out.json> : dump every cube's face UV rects + project texture size
import fs from 'fs';
const list=await (await fetch('http://127.0.0.1:9333/json')).json();
const ws=new WebSocket(list.find(t=>t.type==='page').webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);
const js=`(()=>({w:Project.texture_width,h:Project.texture_height,cubes:Cube.all.map(c=>{c.updateUV?.();return {name:c.name,size:[c.size(0),c.size(1),c.size(2)],
 faces:Object.fromEntries(Object.entries(c.faces).map(([k,f])=>[k,f.uv.slice()]))}})}))()`;
ws.onmessage=e=>{const m=JSON.parse(e.data);fs.writeFileSync(process.argv[2],JSON.stringify(m.result.result.value));console.log('cubes',m.result.result.value.cubes.length);ws.close();};
ws.send(JSON.stringify({id:1,method:'Runtime.evaluate',params:{expression:js,returnByValue:true}}));
