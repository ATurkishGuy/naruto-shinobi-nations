// Breaks caught: missing sword, detached weapon, front face copied onto rear,
// missing distinct motion, or animation UV/schema output diverging from editable source.
const fs=require('fs'),path=require('path'),assert=require('node:assert/strict');
const dir=__dirname,file=path.join(dir,'susanoo_dual_sword.geo.json');
assert.ok(fs.existsSync(file),'Textured dual-sword model has not been built');
const geo=JSON.parse(fs.readFileSync(file))['minecraft:geometry'][0];
const bones=new Map(geo.bones.map(b=>[b.name,b]));
assert.ok(bones.get('chest').cubes.filter(c=>c.rotation?.some(x=>x!==0)).length>=5,'Chest needs real curved facets, not only a flat printed box');
for(const side of ['left','right']){
 assert.ok(bones.get('arm_'+side).cubes.filter(c=>c.rotation?.some(x=>x!==0)).length>=5,'Shoulder arc missing');
 assert.ok(bones.get('sword_'+side).cubes.filter(c=>c.rotation?.some(x=>x!==0)).length>=4,'Blade must have a segmented physical curve');
}
for(const side of ['left','right']){
  const sword=bones.get('sword_'+side);assert.ok(sword,'Missing sword '+side);
  assert.equal(sword.parent,'hand_'+side,'Weapon must follow its own hand');
  assert.ok(sword.cubes.length>=3,'Blade, guard and grip must be real geometry');
}
const head=bones.get('head').cubes[0];
assert.notDeepEqual(head.uv.north.uv,head.uv.south.uv,'A face must not appear on the back of the helmet');
for(const bone of bones.values())for(const cube of bone.cubes){
  assert.ok(cube.size.every(x=>x>0&&Number.isFinite(x)));
  for(const face of Object.values(cube.uv))for(let i=0;i<2;i++){
    assert.ok(face.uv[i]>=0&&face.uv[i]+face.uv_size[i]<=1254,'UV outside original atlas');
  }
}
const anim=JSON.parse(fs.readFileSync(path.join(dir,'susanoo_dual_sword.animation.json'))).animations;
for(const name of ['idle','walk','left_slash','right_slash','cross_slash']){
  assert.ok(anim['animation.avatar.'+name]);
  for(const bone of Object.keys(anim['animation.avatar.'+name].bones))assert.ok(bones.has(bone),'Animation references unknown bone '+bone);
}
assert.notDeepEqual(anim['animation.avatar.left_slash'].bones,anim['animation.avatar.right_slash'].bones);
const editable=JSON.parse(fs.readFileSync(path.join(dir,'susanoo_dual_sword.bbmodel')));
assert.equal(editable.elements.length,geo.bones.reduce((n,b)=>n+b.cubes.length,0));
assert.equal(editable.meta.model_format,'geckolib_model');
assert.ok(editable.textures[0].source.startsWith('data:image/png;base64,'));
assert.equal(editable.animations.length,Object.keys(anim).length);
// Match Blockbench's installed Bedrock codec: X positions reflected, X/Y Euler inverted.
const groupMap=new Map(editable.groups.map(g=>[g.name,g]));
let cursor=0;
for(const b of geo.bones){
 const clean=a=>a.map(v=>v===0?0:v);
 const g=groupMap.get(b.name);assert.deepEqual(g.origin,clean([-b.pivot[0],b.pivot[1],b.pivot[2]]),'Editable bone pivot disagrees with exported geometry');
 const r=b.rotation??[0,0,0];assert.deepEqual(g.rotation,clean([-r[0],-r[1],r[2]]));
 for(const c of b.cubes){const e=editable.elements[cursor++];assert.deepEqual(e.from,clean([-c.origin[0]-c.size[0],c.origin[1],c.origin[2]]),'Editable cube X must reflect Bedrock origin');const cr=c.rotation??[0,0,0];assert.deepEqual(e.rotation,clean([-cr[0],-cr[1],cr[2]]));}
}
console.log('MODEL_CONTRACT_PASS: two hand-bound swords, face-specific UVs, motions and editable/export parity');
