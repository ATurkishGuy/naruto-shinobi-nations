// node bb_export.mjs <geo_out.json> <bbmodel_out> : export the open project via Blockbench's own codecs
import fs from 'fs';
const [geoOut,bbOut]=process.argv.slice(2);
const list=await (await fetch('http://127.0.0.1:9333/json')).json();
const ws=new WebSocket(list.find(t=>t.type==='page').webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);
const js=`(()=>{Modes.options.edit.select();Canvas.updateAll();const g=Codecs.bedrock.compile();return {geo:typeof g==='string'?g:JSON.stringify(g,null,1),bb:Codecs.project.compile()};})()`;
ws.onmessage=e=>{const m=JSON.parse(e.data);const v=m.result?.result?.value;if(!v){console.log('EXPORT FAILED',JSON.stringify(m.result).slice(0,600));process.exit(1);}
 const geo=JSON.parse(v.geo);Object.assign(geo['minecraft:geometry'][0].description,{identifier:'geometry.'+bbOut.split(/[\/]/).pop().replace('.bbmodel',''),visible_bounds_width:16,visible_bounds_height:16,visible_bounds_offset:[0,8,0]});
 fs.writeFileSync(geoOut,JSON.stringify(geo));fs.writeFileSync(bbOut,typeof v.bb==='string'?v.bb:JSON.stringify(v.bb));
 console.log('geo bones',geo['minecraft:geometry'][0].bones.length,'->',geoOut);ws.close();};
ws.send(JSON.stringify({id:1,method:'Runtime.evaluate',params:{expression:js,returnByValue:true}}));
