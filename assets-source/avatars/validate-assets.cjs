const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict');
const root=path.resolve(__dirname,'../../src/main/resources/assets/naruto_shinobi_nations');
let cubes=0;
for(const file of fs.readdirSync(path.join(root,'geo/avatars')).filter(f=>f.endsWith('.json'))){
 assert(JSON.parse(fs.readFileSync(path.join(root,'geo/avatars',file)))['minecraft:geometry'],'GeckoLib scans every geo JSON; metadata must not be here: '+file);
}
const metrics=JSON.parse(fs.readFileSync(path.join(root,'avatar_data/metrics.json')));
assert(Math.abs(metrics.susanoo_6.armLength-13.028985507246377)<.00001,'stage-six hand reach must match its sculpted arm');
for(const name of ['susanoo_1','susanoo_2','susanoo_3','susanoo_4','susanoo_5','susanoo_6','wood_human']){
 const geo=JSON.parse(fs.readFileSync(path.join(root,'geo/avatars/'+name+'.geo.json'))),bones=geo['minecraft:geometry'][0].bones;
 const anim=JSON.parse(fs.readFileSync(path.join(root,'animations/avatars/'+name+'.animation.json')));
 const editable=JSON.parse(fs.readFileSync(path.join(__dirname,name+'.bbmodel'))),names=new Set(bones.map(b=>b.name));
 assert.equal(names.size,bones.length,'duplicate bones');
 if(name==='wood_human')assert(names.has('pilot_seat'),'Wood Human needs an explicit nose attachment');
 assert.equal(names.has('wing_left'),name==='susanoo_6','wings must only exist at stage six');
 let count=0;
 for(const b of bones){assert(!b.parent||names.has(b.parent),'missing parent');for(const c of b.cubes||[]){count++;
  assert(c.size.every(n=>Number.isFinite(n)&&n>0),'degenerate cube');assert(c.origin.every(Number.isFinite));
  for(const face of Object.values(c.uv)){assert(face.uv[0]>=0&&face.uv[1]>=0&&face.uv[0]+face.uv_size[0]<=256&&face.uv[1]+face.uv_size[1]<=256,'UV out of atlas');}
 }}
 assert.equal(editable.elements.length,count,'editable cube drift');assert.equal(editable.groups.length,bones.length,'editable skeleton drift');
 const required=['idle','walk','left_punch','right_punch','dive_prepare','dive','recover','jump','wingbeat','glide','landing'];
 for(const clip of required){const a=anim.animations['animation.avatar.'+clip];assert(a,'missing clip');
  for(const [bone,channels] of Object.entries(a.bones)){assert(names.has(bone),'animation has unknown bone');
   const keys=Array.isArray(channels.rotation)?[['0',channels.rotation]]:Object.entries(channels.rotation);
   const group=editable.groups.find(g=>g.name===bone),ea=editable.animations.find(a=>a.name==='animation.avatar.'+clip).animators[group.uuid];
   assert(ea,'editable animator missing');assert.equal(ea.keyframes.length,keys.length);
   keys.forEach(([time,rotation],i)=>{assert(rotation.every(Number.isFinite));const k=ea.keyframes[i];assert.equal(k.time,Number(time));
    assert.deepEqual([Number(k.data_points[0].x),Number(k.data_points[0].y),Number(k.data_points[0].z)],[-rotation[0]||0,-rotation[1]||0,rotation[2]]);});
  }
 }
 cubes+=count;
}
for(const texture of ['susanoo','wood_human']){const png=fs.readFileSync(path.join(root,'textures/entity/avatars/'+texture+'.png'));assert.equal(png.readUInt32BE(16),256);assert.equal(png.readUInt32BE(20),256);}
console.log('PASS: seven editable rigs, '+cubes+' cubes, 77 animation clips, stage gating, UVs and editable/runtime pose parity');
