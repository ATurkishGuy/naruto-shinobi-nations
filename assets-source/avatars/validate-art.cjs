// Art pipeline contracts, not a substitute for visual review.
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const assets=path.resolve(__dirname,'../../src/main/resources/assets/naruto_shinobi_nations');
const read=p=>JSON.parse(fs.readFileSync(path.join(assets,p)));
const geo=n=>read('geo/avatars/'+n+'.geo.json')['minecraft:geometry'][0].bones;
for(const n of ['susanoo_5','susanoo_6','wood_human']){
 const bones=geo(n), arm=bones.find(b=>b.name==='arm_left');
 const span=Math.max(...arm.cubes.map(c=>c.origin[0]+c.size[0]));
 const torso=bones.filter(b=>['root','chest'].includes(b.name)).flatMap(b=>b.cubes).filter(c=>c.origin[1]>45&&c.origin[1]<80);
 assert(span/Math.max(...torso.map(c=>c.size[0]/2))>=1.9,n+': shoulder silhouette must extend beyond the torso');
}
const wing=geo('susanoo_6');
assert(wing.some(b=>b.parent==='wing_left'&&b.name==='wing_tip_left'),'Outer feathers need an articulated joint');
const clips=read('animations/avatars/susanoo_6.animation.json').animations;
assert(clips['animation.avatar.wingbeat'].bones.wing_tip_left,'Outer wing must participate in flight');
for(const n of ['susanoo_1','susanoo_2','susanoo_3','susanoo_4','susanoo_5','susanoo_6','wood_human']){
 const animation=read('animations/avatars/'+n+'.animation.json').animations;
 for(const [name,clip] of Object.entries(animation))if(clip.loop===true){
  for(const channel of Object.values(clip.bones)){
   const r=channel.rotation;if(Array.isArray(r))continue;
   const keys=Object.keys(r).sort((a,b)=>a-b);
   assert.deepEqual(r[keys[0]],r[keys.at(-1)],n+': '+name+' must loop without a pose jump');
  }
 }
}
console.log('PASS: broad armored silhouettes, articulated wing flight and seamless animation loops');
