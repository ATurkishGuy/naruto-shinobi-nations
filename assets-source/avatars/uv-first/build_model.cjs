// Authoring source: deliberately simple geometry, painted per-face UVs, articulated weapons.
// Outputs are generated together so the editable project and GeckoLib exports cannot drift.
const fs=require('fs'),path=require('path'),crypto=require('crypto');
const dir=__dirname,layout=JSON.parse(fs.readFileSync(path.join(dir,'uv-layout-painted.json')));
const bones=[];
const uid=s=>{const h=crypto.createHash('sha256').update('uv-first-v1:'+s).digest('hex');return `${h.slice(0,8)}-${h.slice(8,12)}-4${h.slice(13,16)}-a${h.slice(17,20)}-${h.slice(20,32)}`};
function region(name,strip=false){const [x,y,x2,y2]=layout.regions[name].rect;return {uv:[x+(strip?(x2-x)*.35:0),y],uv_size:[(x2-x)*(strip?.3:1),y2-y]};}
function cube(name,origin,size,front,back=front,side=front,extra={}){
 const uv={};for(const face of ['north','south','east','west','up','down'])uv[face]=region(face==='north'?front:face==='south'?back:side,face!=='north'&&face!=='south');
 return {origin,size,uv,...extra,_name:name};
}
function bone(name,parent,pivot,cubes=[],rotation){const b={name,pivot,cubes};if(parent)b.parent=parent;if(rotation)b.rotation=rotation;bones.push(b);return b;}
// Crop a continuous image over adjacent physical panels; never repeat a whole face per strip.
function crop(c,face,tile,u0,v0,u1,v1){const r=region(tile),[u,v]=r.uv,[w,h]=r.uv_size;c.uv[face]={uv:[u+w*u0,v+h*v0],uv_size:[w*(u1-u0),h*(v1-v0)]};return c;}
function panel(name,center,size,tile,rotation,range=[0,0,1,1]){
 const c=cube(name,center.map((v,i)=>v-size[i]/2),size,tile,tile,'joint',{pivot:center,rotation});
 crop(c,'north',tile,...range);return c;
}
bone('root',null,[0,0,0]);
const chest=bone('chest','root',[0,61,0],[cube('ribcage_core',[-13,77,-5],[26,26,13],'joint','chest_back','joint')]);
for(let i=0;i<7;i++){
 const x=(i-3)*4.7,angle=-Math.atan(.047*x)*180/Math.PI;
 chest.cubes.push(panel('breastplate_arc_'+i,[x,90,-10+.0235*x*x],[5.8,27,3.5],'chest_front',[0,angle,0],[i/7,0,(i+1)/7,1]));
}
for(let i=0;i<3;i++)chest.cubes.push(panel('abdomen_lamella_'+i,[0,65+i*5,-6.8],[23+i*2,6,3],'pelvis_front',[-7+i*4,0,0],[0,i/3,1,(i+1)/3]));
const head=bone('head','chest',[0,103,0],[
 cube('mask',[-9,104,-10],[18,23,3],'head_front','head_back','head_back'),
 cube('neck',[-5,99,-4],[10,5,8],'joint'),
]);
// Rounded helmet silhouette: decreasing widths at crown, projecting cheek guards.
for(let i=0;i<4;i++)head.cubes.push(cube('helmet_band_'+i,[-(11-i*.8),104+i*6,-6],[22-i*1.6,6,15-i*.9],'head_back','head_back','head_back'));
head.cubes.push(panel('mask_nose',[0,115,-12],[3.3,9,4],'head_front',[-12,0,0],[.42,.3,.58,.7]));
for(const k of [-1,1]){
 head.cubes.push(panel('cheek_'+k,[k*9,109,-8],[4,12,6],'head_back',[0,k*20,k*12]));
 let hx=k*7.5,hy=124;
 for(let i=0;i<4;i++){
  const angle=(12+i*15)*Math.PI/180,len=7,dx=k*Math.sin(angle)*len,dy=Math.cos(angle)*len;
  head.cubes.push(panel('horn_'+k+'_'+i,[hx+dx/2,hy+dy/2,-1],[4.5-i*.95,len+1,4.3-i*.9],'sword',[0,0,k*(12+i*15)],[.25,.05+i*.2,.75,.25+i*.2]));hx+=dx;hy+=dy;
 }
}
const pelvis=bone('pelvis','root',[0,56,0],[cube('waist',[-14,51,-6],[28,12,12],'pelvis_front','pelvis_back','joint')]);
for(const k of [-1,1])for(let i=0;i<3;i++)pelvis.cubes.push(panel('flared_hip_'+k+'_'+i,[k*(13+i*1.1),54-i*4,-.3],[8,5.5,15],'pelvis_front',[0,0,k*14],[k===1?.5:0,i/3,k===1?1:.5,(i+1)/3]));
for(const [s,k]of [['left',1],['right',-1]]){
 const x=26*k,hip=8*k;
 const arm=bone('arm_'+s,'chest',[x,96,0],[cube('upper_arm_'+s,[x-5.5,72,-5.5],[11,17,11],'upper_arm','upper_arm','joint'),cube('shoulder_joint_'+s,[x-6,86,-6],[12,11,12],'joint')]);
 // Seven tangent slabs form an arched pauldron rather than a rectangular shoulder box.
 for(let i=0;i<7;i++){
  const dx=(i-3)*2.7,t=dx/11,y=94+6*Math.sqrt(Math.max(0,1-t*t));
  const angle=Math.atan(6*dx/(121*Math.sqrt(Math.max(.1,1-t*t))))*180/Math.PI;
  arm.cubes.push(panel('shoulder_arc_'+s+'_'+i,[x+dx,y,-.5],[3.6,5,20],'shoulder',[0,0,angle],[i/7,0,(i+1)/7,1]));
 }
 arm.cubes.push(panel('shoulder_flare_'+s,[x+k*7,88,-.5],[6,12,18],'shoulder',[0,0,-k*18],[.65,.1,.98,.95]));
 const forearm=bone('forearm_'+s,'arm_'+s,[x,72,0],[
  cube('elbow_'+s,[x-5,68,-5],[10,5,10],'joint'),
  cube('bracer_core_'+s,[x-5.5,50,-4],[11,18,10],'joint')
 ]);
 for(let i=0;i<5;i++){
  const dx=(i-2)*2.6;
  forearm.cubes.push(panel('bracer_arc_'+s+'_'+i,[x+dx,59,-7+.055*dx*dx],[3.2,18,3],'forearm',[0,-Math.atan(.11*dx)*180/Math.PI,0],[i/5,0,(i+1)/5,1]));
 }
 bone('hand_'+s,'forearm_'+s,[x,49,0],[cube('hand_'+s,[x-5,40,-5],[10,10,10],'hand','hand','joint')]);
 const sword=bone('sword_'+s,'hand_'+s,[x,45,-1],[
  cube('grip_'+s,[x-1.5,37,-2.5],[3,16,3],'joint'),
  cube('guard_'+s,[x-8,35,-4],[16,3,6],'shoulder'),
 ],[0,0,-25*k]);
 // A shallow katana/chakra blade arc, not a ruler-straight rectangle.
 for(let i=0;i<6;i++){
  const f=i/5,cx=x+k*4*f*f,cy=32-i*6,w=5.5-2*f;
  sword.cubes.push(panel('curved_blade_'+s+'_'+i,[cx,cy,-1],[w,7.3,2.5],'sword',[0,0,-k*(3+12*f)],[0,i/6,1,(i+1)/6]));
 }
 sword.cubes.push(panel('blade_tip_'+s,[x+k*4.8,-3,-1],[1.7,7,2],'sword',[0,0,-k*20],[.3,.84,.7,1]));
 bone('leg_'+s,'pelvis',[hip,53,0],[cube('thigh_'+s,[hip-6.5,30,-6],[13,21,12],'thigh','thigh','joint')]);
 bone('shin_'+s,'leg_'+s,[hip,30,0],[
  cube('knee_'+s,[hip-7,24,-8],[14,9,15],'knee','joint','joint'),
  cube('shin_'+s,[hip-5.5,5,-5.5],[11,19,11],'shin','shin','joint'),
  cube('foot_'+s,[hip-7,0,-12],[14,5,19],'foot','foot','joint'),
 ]);
}
// Runtime coordinates; Blockbench editable Euler X/Y are converted below.
const animations={};
function clip(name,length,loop,b){animations['animation.avatar.'+name]={loop,animation_length:length,bones:b};}
const rot=(...keys)=>({rotation:Object.fromEntries(keys)});
clip('idle',2.4,true,{
 chest:rot(['0',[0,-1,0]],['1.2',[0,1,0]],['2.4',[0,-1,0]]),
 arm_left:rot(['0',[0,0,-4]],['1.2',[-1,0,-5]],['2.4',[0,0,-4]]),
 arm_right:rot(['0',[0,0,4]],['1.2',[-1,0,5]],['2.4',[0,0,4]]),
});
clip('walk',1,true,{
 leg_left:rot(['0',[16,0,0]],['.5',[-16,0,0]],['1',[16,0,0]]),
 leg_right:rot(['0',[-16,0,0]],['.5',[16,0,0]],['1',[-16,0,0]]),
 shin_left:rot(['0',[0,0,0]],['.25',[14,0,0]],['.5',[0,0,0]],['1',[0,0,0]]),
 shin_right:rot(['0',[0,0,0]],['.5',[0,0,0]],['.75',[14,0,0]],['1',[0,0,0]]),
 arm_left:rot(['0',[-8,0,-4]],['.5',[8,0,-4]],['1',[-8,0,-4]]),
 arm_right:rot(['0',[8,0,4]],['.5',[-8,0,4]],['1',[8,0,4]]),
});
function slash(s,k){return {
 chest:rot(['0',[0,0,0]],['.2',[0,-12*k,0]],['.38',[0,14*k,0]],['.85',[0,0,0]]),
 ['arm_'+s]:rot(['0',[0,0,-4*k]],['.2',[-110,-18*k,-22*k]],['.38',[-65,28*k,-16*k]],['.5',[-30,22*k,-10*k]],['.85',[0,0,-4*k]]),
 ['forearm_'+s]:rot(['0',[0,0,0]],['.2',[-30,0,0]],['.38',[-12,0,0]],['.5',[-6,0,0]],['.85',[0,0,0]]),
 ['sword_'+s]:rot(['0',[0,0,-25*k]],['.2',[-10,0,-35*k]],['.38',[20,0,-15*k]],['.5',[10,0,-20*k]],['.85',[0,0,-25*k]]),
};}
clip('left_slash',.85,false,slash('left',1));
clip('right_slash',.85,false,slash('right',-1));
clip('cross_slash',1.05,false,{
 chest:rot(['0',[0,0,0]],['.25',[-6,0,0]],['.47',[9,0,0]],['1.05',[0,0,0]]),
 ...Object.fromEntries(['left','right'].flatMap((s,i)=>{const k=i===0?1:-1;return [
  ['arm_'+s,rot(['0',[0,0,-4*k]],['.25',[-125,-28*k,-18*k]],['.47',[-70,35*k,-24*k]],['.65',[-25,18*k,-12*k]],['1.05',[0,0,-4*k]])],
  ['forearm_'+s,rot(['0',[0,0,0]],['.25',[-20,0,0]],['.47',[-5,0,0]],['1.05',[0,0,0]])],
  ['sword_'+s,rot(['0',[0,0,-25*k]],['.25',[-15,0,-35*k]],['.47',[25,0,-15*k]],['1.05',[0,0,-25*k]])],
 ];})),
});
const geo={format_version:'1.12.0','minecraft:geometry':[{description:{identifier:'geometry.susanoo_dual_sword',texture_width:1254,texture_height:1254,visible_bounds_width:12,visible_bounds_height:12,visible_bounds_offset:[0,4,0]},bones:bones.map(b=>({...b,cubes:b.cubes.map(({_name,...c})=>c)}))}]};
const reflect=p=>[-p[0],p[1],p[2]],editRot=r=>[-r[0],-r[1],r[2]];
const groups=bones.map(b=>({name:b.name,uuid:uid(b.name),origin:reflect(b.pivot),rotation:editRot(b.rotation||[0,0,0]),export:true,visibility:true,children:[],isOpen:true}));
const elements=[];
for(const b of bones)for(const c of b.cubes){
 const faces={};for(const[f,u]of Object.entries(c.uv)){
  const corners=[...u.uv,u.uv[0]+u.uv_size[0],u.uv[1]+u.uv_size[1]];
  faces[f]={uv:f==='up'||f==='down'?[corners[2],corners[3],corners[0],corners[1]]:corners,texture:0};
 }
 const from=[-c.origin[0]-c.size[0],c.origin[1],c.origin[2]];
 elements.push({name:c._name,uuid:uid(c._name+':cube'),type:'cube',from,to:from.map((v,i)=>v+c.size[i]),origin:reflect(c.pivot||b.pivot),rotation:editRot(c.rotation||[0,0,0]),box_uv:false,export:true,faces});
}
const tree=b=>({uuid:uid(b.name),isOpen:true,children:[...b.cubes.map(c=>uid(c._name+':cube')),...bones.filter(x=>x.parent===b.name).map(tree)]});
const editable={meta:{format_version:'5.0',model_format:'geckolib_model',box_uv:false},name:'Susanoo — Dual Swords / UV First',model_identifier:'susanoo_dual_sword',geckolib_modid:'naruto_shinobi_nations',geckolib_model_type:'Entity',resolution:{width:1254,height:1254},groups,elements,outliner:bones.filter(b=>!b.parent).map(tree),textures:[{uuid:uid('atlas'),name:'susanoo-atlas-generated.png',id:'0',width:1254,height:1254,uv_width:1254,uv_height:1254,source:'data:image/png;base64,'+fs.readFileSync(path.join(dir,'susanoo-atlas-generated.png')).toString('base64')}],animations:Object.entries(animations).map(([name,a])=>({uuid:uid(name),name,loop:a.loop===true?'loop':'once',length:a.animation_length,snapping:20,animators:Object.fromEntries(Object.entries(a.bones).map(([bn,channels])=>[uid(bn),{name:bn,type:'bone',keyframes:Object.entries(channels.rotation).map(([t,v])=>({uuid:uid(name+bn+t),channel:'rotation',time:Number(t),interpolation:'linear',data_points:[{x:String(-v[0]),y:String(-v[1]),z:String(v[2])}]}))}]))}))};
for(const[name,obj]of [['susanoo_dual_sword.geo.json',geo],['susanoo_dual_sword.animation.json',{format_version:'1.8.0',animations}],['susanoo_dual_sword.bbmodel',editable]])fs.writeFileSync(path.join(dir,name),JSON.stringify(obj,null,2));
console.log(`Built ${elements.length} cubes, ${bones.length} bones, ${Object.keys(animations).length} authored clips; original 1254px atlas embedded.`);
