import fs from 'fs';
// node bb_mcp.mjs <tool> <args.json | inline-json> : call a Blockbench MCP plugin tool (127.0.0.1:39741, bearer dev-local-secret)
const [tool,arg]=process.argv.slice(2);
const args=arg? (fs.existsSync(arg)?JSON.parse(fs.readFileSync(arg,'utf8')):JSON.parse(arg)) : {};
const r=await fetch('http://127.0.0.1:39741/mcp',{method:'POST',headers:{'Authorization':'Bearer dev-local-secret','Content-Type':'application/json','Accept':'application/json, text/event-stream'},
 body:JSON.stringify({jsonrpc:'2.0',id:1,method:'tools/call',params:{name:tool,arguments:args}})});
const t=await r.text();let j;try{j=JSON.parse(t)}catch{console.log(t.slice(0,2000));process.exit(1)}
const c=j.result?.content||[];for(const x of c){ if(x.type==='text')console.log(x.text.slice(0,+process.env.MAX||3000)); else if(x.type==='image'){const f=process.env.IMG||'out';const p=`${f}_${c.indexOf(x)}.${x.mimeType.split('/')[1]}`;fs.writeFileSync(p,Buffer.from(x.data,'base64'));console.log('image ->',p);} }
if(j.error)console.log(JSON.stringify(j.error));
