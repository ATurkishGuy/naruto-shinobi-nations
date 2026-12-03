// node bb_anim.mjs load <animation.json>            : replace all project animations with the file
// node bb_anim.mjs pose <clip> <time>                : pose the model at a clip time (for screenshots)
import fs from 'fs';
const [cmd,a,b]=process.argv.slice(2);
const list=await (await fetch('http://127.0.0.1:9333/json')).json();
const ws=new WebSocket(list.find(t=>t.type==='page').webSocketDebuggerUrl);await new Promise(r=>ws.onopen=r);
let js;
if(cmd==='load'){const content=fs.readFileSync(a,'utf8');
 js=`(async()=>{[...Animation.all].forEach(x=>x.remove(false));Animator.loadFile({path:'avatar.animation.json',content:${JSON.stringify(content)}});return Animation.all.map(x=>x.name+':'+x.length).join(', ');})()`;}
else js=`(async()=>{Modes.options.animate.select();const an=Animation.all.find(x=>x.name=='animation.avatar.${a}'||x.name.endsWith('.${a}'));an.select();Timeline.setTime(${b||0});Animator.preview();return an.name+' @'+${b||0};})()`;
ws.onmessage=e=>{const m=JSON.parse(e.data);console.log(m.result?.result?.value??JSON.stringify(m.result).slice(0,900));ws.close();};
ws.send(JSON.stringify({id:1,method:'Runtime.evaluate',params:{expression:js,awaitPromise:true,returnByValue:true}}));
