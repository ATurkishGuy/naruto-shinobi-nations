// node bb_settex.mjs <png> <name> : replace (or create) the project texture with a PNG and apply to all cubes
import fs from 'fs';
const [png,name]=process.argv.slice(2);const data='data:image/png;base64,'+fs.readFileSync(png).toString('base64');
const list=await (await fetch('http://127.0.0.1:9333/json')).json();
const ws=new WebSocket(list.find(t=>t.type==='page').webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);
const js=`(async()=>{[...Texture.all].forEach(t=>t.remove(true));const t=new Texture({name:${JSON.stringify(name)}}).fromDataURL(${JSON.stringify(data)}).add(false);
 await new Promise(r=>{const i=t.img;if(i&&i.complete&&i.naturalWidth)r();else i.addEventListener('load',()=>r(),{once:true});}); // timers are throttled while Blockbench is in the background
 Cube.all.forEach(c=>c.applyTexture(t,true)); Canvas.updateAll(); return 'texture '+t.width+'x'+t.height;})()`;
ws.onmessage=e=>{const m=JSON.parse(e.data);console.log(m.result?.result?.value??JSON.stringify(m.result).slice(0,600));ws.close();};
ws.send(JSON.stringify({id:1,method:'Runtime.evaluate',params:{expression:js,awaitPromise:true,returnByValue:true}}));
