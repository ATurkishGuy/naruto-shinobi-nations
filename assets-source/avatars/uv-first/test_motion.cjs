// Continuous-pose safety check of actual exported oriented boxes (15-axis SAT).
const fs=require('fs'),path=require('path'),assert=require('node:assert/strict');
const read=n=>JSON.parse(fs.readFileSync(path.join(__dirname,n)));
const bones=read('susanoo_dual_sword.geo.json')['minecraft:geometry'][0].bones;
const clips=read('susanoo_dual_sword.animation.json').animations;
const byName=new Map(bones.map(b=>[b.name,b]));
const dot=(a,b)=>a.reduce((s,v,i)=>s+v*b[i],0),sub=(a,b)=>a.map((v,i)=>v-b[i]);
const cross=(a,b)=>[a[1]*b[2]-a[2]*b[1],a[2]*b[0]-a[0]*b[2],a[0]*b[1]-a[1]*b[0]];
const I=()=>[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1];
function mul(a,b){return Array.from({length:16},(_,k)=>{const r=k>>2,c=k%4;return [0,1,2,3].reduce((s,j)=>s+a[r*4+j]*b[j*4+c],0)});}
const tr=p=>[1,0,0,p[0],0,1,0,p[1],0,0,1,p[2],0,0,0,1];
const point=(m,p)=>[0,1,2].map(r=>dot(m.slice(r*4,r*4+3),p)+m[r*4+3]);
function local(p,r){
 const[x,y,z]=r.map((v,i)=>v*Math.PI/180*(i===2?1:-1)),[cx,sx,cy,sy,cz,sz]=[Math.cos(x),Math.sin(x),Math.cos(y),Math.sin(y),Math.cos(z),Math.sin(z)];
 const X=[1,0,0,0,0,cx,-sx,0,0,sx,cx,0,0,0,0,1],Y=[cy,0,sy,0,0,1,0,0,-sy,0,cy,0,0,0,0,1],Z=[cz,-sz,0,0,sz,cz,0,0,0,0,1,0,0,0,0,1];
 const q=[-p[0],p[1],p[2]];return mul(mul(tr(q),mul(Z,mul(Y,X))),tr(q.map(v=>-v)));
}
function sample(ch,t){if(!ch)return [0,0,0];if(Array.isArray(ch))return ch;const ks=Object.entries(ch).map(([k,v])=>[+k,v]).sort((a,b)=>a[0]-b[0]);if(t<=ks[0][0])return ks[0][1];for(let i=1;i<ks.length;i++){const[a,x]=ks[i-1],[b,y]=ks[i];if(t<=b)return x.map((v,j)=>v+(y[j]-v)*(t-a)/(b-a));}return ks.at(-1)[1];}
function boxes(ch,t){const cache=new Map();function matrix(n){if(!cache.has(n)){const b=byName.get(n);cache.set(n,mul(b.parent?matrix(b.parent):I(),local(b.pivot,sample(ch[n]?.rotation??b.rotation,t))));}return cache.get(n);}
 return bones.flatMap(b=>b.cubes.map((c,i)=>{const m=mul(matrix(b.name),local(c.pivot??b.pivot,c.rotation??[0,0,0]));return {bone:b.name,index:i,center:point(m,[-c.origin[0]-c.size[0]/2,c.origin[1]+c.size[1]/2,c.origin[2]+c.size[2]/2]),half:c.size.map(v=>v/2),axes:[0,1,2].map(j=>[m[j],m[4+j],m[8+j]])};}));
}
function overlap(a,b){const d=sub(a.center,b.center),axes=[...a.axes,...b.axes,...a.axes.flatMap(x=>b.axes.map(y=>cross(x,y)))];for(const ax of axes){const len=Math.sqrt(dot(ax,ax));if(len<1e-8)continue;const n=ax.map(v=>v/len),radius=o=>o.axes.reduce((s,v,i)=>s+o.half[i]*Math.abs(dot(v,n)),0);if(Math.abs(dot(d,n))>=radius(a)+radius(b)-.04)return false;}return true;}
let checked=0;const failures=[];
for(const[name,clip]of Object.entries(clips))for(let f=0;f<=Math.ceil(clip.animation_length*120);f++){
 const t=Math.min(f/120,clip.animation_length),all=boxes(clip.bones,t),swords=all.filter(x=>x.bone.startsWith('sword_')&&x.index>=2),body=all.filter(x=>/^(chest|head|pelvis|leg_|shin_)/.test(x.bone));
 for(const sword of swords)for(const target of body)if(overlap(sword,target))failures.push({clip:name,time:+t.toFixed(4),sword:sword.bone,segment:sword.index,body:target.bone});
 checked++;
}
fs.writeFileSync(path.join(__dirname,'motion-audit.json'),JSON.stringify({sampleRate:120,poses:checked,intersectionCount:failures.length,firstFailures:failures.slice(0,12)},null,2));
assert.equal(failures.length,0,JSON.stringify(failures.slice(0,8)));
console.log(`MOTION_SAFETY_PASS: ${checked} poses at 120 Hz, no blade vs head/torso/leg penetration (oriented-box SAT).`);
