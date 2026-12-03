/* Original model source. Deterministic cuboid sculpting + hand-authored animation keys.
 * No ripped meshes, external generation service or desktop automation. */
const fs=require('node:fs'),path=require('node:path'),zlib=require('node:zlib'),crypto=require('node:crypto');
const root=path.resolve(__dirname,'../..'),res=path.join(root,'src/main/resources/assets/naruto_shinobi_nations');
const write=(p,v)=>{fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,typeof v==='string'||Buffer.isBuffer(v)?v:JSON.stringify(v,null,2)+'\n');};
function crc(b){let c=~0;for(const x of b){c^=x;for(let j=0;j<8;j++)c=(c>>>1)^((c&1)?0xedb88320:0);}return(c^~0)>>>0;}
function png(w,h,pixels){const chunk=(type,data)=>{const t=Buffer.from(type),n=Buffer.alloc(4),c=Buffer.alloc(4);n.writeUInt32BE(data.length);c.writeUInt32BE(crc(Buffer.concat([t,data])));return Buffer.concat([n,t,data,c]);};
 const hdr=Buffer.alloc(13);hdr.writeUInt32BE(w);hdr.writeUInt32BE(h,4);hdr[8]=8;hdr[9]=6;
 const scan=Buffer.alloc(h*(w*4+1));for(let y=0;y<h;y++)pixels.copy(scan,y*(w*4+1)+1,y*w*4,(y+1)*w*4);
 return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',hdr),chunk('IDAT',zlib.deflateSync(scan)),chunk('IEND',Buffer.alloc(0))]);}
const purple=[[127,71,211,185],[66,33,122,245],[170,119,244,235],[35,22,64,255],[215,181,255,255],[18,13,31,255],[110,59,180,230],[246,227,255,255]];
const wood=[[116,77,40,255],[60,42,29,255],[159,113,62,255],[38,31,24,255],[204,167,100,255],[239,224,152,255],[92,65,37,255],[184,145,86,255]];
function atlas(palette){const p=Buffer.alloc(256*256*4);for(let y=0;y<256;y++)for(let x=0;x<256;x++){
 const tile=(x>>6)+4*(y>>6),base=palette[tile%palette.length],lx=x%64,ly=y%64;
 const edge=Math.min(lx,ly,63-lx,63-ly),grain=((Math.floor(lx/3)*13+Math.floor(ly/7)*7)%7)-3;
 const bevel=edge<4?-18:edge<7?12:Math.round(8-ly/5),vein=palette===wood?(((lx+Math.floor(ly/11)+Math.round(2*Math.sin(ly/8)))%13<2)?-22:0):(((lx+Math.floor(ly/3))%31===0)?12:0);
 const k=(y*256+x)*4;for(let c=0;c<3;c++)p[k+c]=Math.max(0,Math.min(255,base[c]+grain+bevel+vein));p[k+3]=base[3];}
 return png(256,256,p);}
const purplePng=atlas(purple),woodPng=atlas(wood);
write(path.join(res,'textures/entity/avatars/susanoo.png'),purplePng);write(path.join(res,'textures/entity/avatars/wood_human.png'),woodPng);
let bones=[];
function bone(name,parent,pivot=[0,0,0],rotation){const b={name,pivot,cubes:[]};if(parent)b.parent=parent;if(rotation)b.rotation=rotation;bones.push(b);return b;}
function box(b,origin,size,tile=0,rotation){let u=(tile%4)*64+8,v=Math.floor(tile/4)*64+8;
 const cube={origin,size,uv:Object.fromEntries(['north','east','south','west','up','down'].map(f=>[f,{uv:[u,v],uv_size:[32,32]}]))};
 if(rotation){cube.pivot=origin.map((n,i)=>n+size[i]/2);cube.rotation=rotation;}b.cubes.push(cube);return cube;}
function limb(side,stage,wooden){const s=side==='left'?1:-1,arm=bone('arm_'+side,'root',[s*23,91,0]);
 const skel=stage<=3&&!wooden,tex=wooden?0:skel?2:1;
 box(arm,[s*23-4,61,-4],[8,30,8],tex);box(arm,[s*23-5,79,-5],[10,11,10],wooden?2:2);
 const fore=bone('forearm_'+side,arm.name,[s*23,62,0]);box(fore,[s*23-4,34,-4],[8,28,8],tex);
 const hand=bone('hand_'+side,fore.name,[s*23,34,0]);box(hand,[s*23-6,23,-6],[12,12,12],tex);
 for(let i=0;i<3;i++)box(hand,[s*23-5+i*3.5,18,-5],[3,7,9],wooden?2:2);
 box(hand,[s*23+(s>0?-8:5),23,-3],[3,9,6],tex);
 if(stage>=5||wooden){for(let i=0;i<3;i++)box(arm,[s*23-10-i,85-i*5,-9],[20+i*2,5,19],i%2?0:1,[0,0,s*-12]);
   box(fore,[s*23-6,39,-7],[12,18,14],wooden?2:1);box(fore,[s*23-7,37,-8],[14,3,16],wooden?4:2);}
}
function legs(stage,wooden){for(const side of ['left','right']){const s=side==='left'?1:-1,b=bone('leg_'+side,'root',[s*10,49,0]);
 const skel=stage<=3&&!wooden;box(b,[s*10-5,20,-5],[10,28,10],skel?2:wooden?0:1);
 const shin=bone('shin_'+side,b.name,[s*10,22,0]);box(shin,[s*10-4,6,-4],[8,16,8],skel?2:wooden?0:1);
 box(shin,[s*10-6,0,-10],[12,7,17],wooden?2:2);
 if(stage>=5||wooden){box(b,[s*10-7,27,-7],[14,20,14],wooden?2:1);box(shin,[s*10-6,5,-7],[12,18,13],wooden?0:1);
 box(b,[s*10-6,20,-8],[12,9,5],wooden?4:2);}}}
function skull(y,armored,wooden){const h=bone('head','root',[0,y,0]);
 box(h,[-11,y,-9],[22,21,18],wooden?0:2);box(h,[-9,y-5,-11],[18,7,17],wooden?1:3);
 box(h,[-9,y+6,-10],[7,4,2],5);box(h,[2,y+6,-10],[7,4,2],5);
 box(h,[-8,y+7,-11],[5,1.5,2],wooden?5:7);box(h,[3,y+7,-11],[5,1.5,2],wooden?5:7);
 for(const s of [-1,1]){
  box(h,[s>0?2:-10,y+10,-12],[8,2,3],wooden?1:3,[0,0,s*12]);
  box(h,[s>0?7:-12,y-2,-11],[5,10,4],wooden?2:2,[0,0,-s*18]);
 }
 box(h,[-3,y-1,-15],[6,10,7],wooden?2:1);box(h,[-8,y-3,-12],[16,2,2],5);
 for(let i=0;i<5;i++)box(h,[-7+i*3,y-4,-13],[2,3,2],wooden?4:2);
 if(armored){box(h,[-13,y+14,-10],[26,8,21],wooden?2:1);box(h,[-5,y+9,-13],[10,15,5],wooden?4:2);
  for(const s of [-1,1]){box(h,[s*15-3,y+3,-6],[6,20,13],wooden?2:1,[0,0,s*10]);
   box(h,[s*12-2,y+20,-4],[4,14,6],wooden?4:2,[0,0,-s*28]);
   box(h,[s*9-2,y+29,-3],[4,8,5],wooden?2:4,[0,0,-s*42]);}}
 if(wooden){box(h,[-5,y+4,-23],[10,5,14],2);box(h,[-7,y+1,-23],[14,3,5],4);
  for(const s of [-1,1])box(h,[s*5-2,y-4,-16],[4,10,4],4,[0,0,-s*20]);}
}
function ribs(parent,stage){const bottom=stage<=2?0:48,top=stage<=2?54:94;
 box(parent,[-3,bottom,7],[6,top-bottom,5],2);
 for(let row=0;row<5;row++){const y=bottom+8+row*(top-bottom-12)/5,w=19-row*.8;
  for(const s of [-1,1]){const r=bone('rib_'+row+'_'+s,parent.name,[0,y,0]);
   box(r,[s>0?1:-w-1,y,-2],[w,2.8,5],2,[0,s*18,s*7]);
   box(r,[s*(w-2)-2,y,-12],[4,2.8,13],2,[0,s*-12,0]);
   box(r,[s>0?4:-w+2,y,-15],[w-5,2.8,4],2,[0,s*12,0]);}}
}
function wings(){for(const [side,s] of [['left',1],['right',-1]]){const b=bone('wing_'+side,'root',[s*13,91,9],[0,s*-8,s*5]);
 box(b,[s>0?10:-80,96,9],[70,8,7],1,[0,s*8,s*14]);
 box(b,[s>0?20:-62,88,10],[42,14,5],0,[0,0,s*18]);
 for(let i=0;i<7;i++){
  const x=s*(29+i*8),y=104+i*3,len=48-i*4;box(b,[x-5,y-len,10],[10,len,5],i%2?0:2,[0,s*8,-s*(8+i*2)]);
  box(b,[x-3,y-1,8],[6,5,7],4);
 }}}
function build(stage,wooden=false){bones=[];const rootBone=bone('root');
 if(stage<=3&&!wooden){ribs(rootBone,stage);if(stage>=2){skull(stage===2?65:103,false,false);limb('left',stage,false);limb('right',stage,false);}
  if(stage===3){box(rootBone,[-14,45,-7],[28,7,14],2);legs(stage,false);}}
 else {box(rootBone,[-15,49,-8],[30,43,17],wooden?0:0);box(rootBone,[-19,77,-10],[38,20,22],wooden?2:1);
  for(let i=0;i<4;i++)box(rootBone,[-13,53+i*6,-10-i%2],[26,4,4],wooden?2:2);
  skull(101,stage>=5||wooden,wooden);limb('left',stage,wooden);limb('right',stage,wooden);legs(stage,wooden);
  if(stage>=5||wooden){for(let i=0;i<4;i++)for(const s of [-1,1])box(rootBone,[s>0?1:-17,36-i*3,-10],[16,15,4],wooden?1:1,[s*6,0,s*-10]);
   box(rootBone,[-16,47,-10],[32,5,21],wooden?4:2);box(rootBone,[-4,68,-14],[8,20,4],wooden?4:4);}
  if(stage===6&&!wooden)wings();
  if(wooden){const dragon=bone('shoulder_dragon','root',[0,77,0]);for(let i=0;i<18;i++){
   const a=i/18*Math.PI*2;box(dragon,[Math.cos(a)*22-4,75+Math.sin(a)*8-4,Math.sin(a)*15-4],[8,8,8],i%3===0?2:0,[0,-a*180/Math.PI,0]);}
   box(dragon,[13,82,-15],[12,10,15],2);box(dragon,[15,85,-24],[8,5,12],0);box(dragon,[15,89,-18],[2,2,3],5);}
 }
 if(stage===2&&!wooden){for(const b of bones.filter(b=>/^(arm|forearm|hand)_/.test(b.name))){b.pivot[1]*=.65;for(const c of b.cubes){c.origin[1]*=.65;c.size[1]*=.65;if(c.pivot)c.pivot[1]*=.65;}}}
 if(wooden)bone('pilot_seat','root',[0,110,-23]);
 // Every Susanoo file has a ground-level origin and a normalized eight-block height.
 if(!wooden){let maxY=Math.max(...bones.flatMap(b=>b.cubes.flatMap(c=>[c.origin[1]+c.size[1]])));const factor=128/maxY;
  for(const b of bones){b.pivot=b.pivot.map(n=>n*factor);for(const c of b.cubes){c.origin=c.origin.map(n=>n*factor);c.size=c.size.map(n=>n*factor);if(c.pivot)c.pivot=c.pivot.map(n=>n*factor);}}}
 // Wood Human is sculpted at 142 units tall; use the same normalization, preserving the nose seat in Java independently.
 if(wooden){const maxY=Math.max(...bones.flatMap(b=>b.cubes.map(c=>c.origin[1]+c.size[1])));const f=128/maxY;
  for(const b of bones){b.pivot=b.pivot.map(n=>n*f);for(const c of b.cubes){c.origin=c.origin.map(n=>n*f);c.size=c.size.map(n=>n*f);if(c.pivot)c.pivot=c.pivot.map(n=>n*f);}}}
 return bones;
}
const pose=(rotation)=>({rotation});
const clips={
 idle:{loop:true,animation_length:2,bones:{root:pose({'0':[0,0,0],'1':[0,1,0],'2':[0,0,0]})}},
 walk:{loop:true,animation_length:1,bones:{arm_left:pose({'0':[20,0,0],'.5':[-20,0,0],'1':[20,0,0]}),arm_right:pose({'0':[-20,0,0],'.5':[20,0,0],'1':[-20,0,0]}),leg_left:pose({'0':[-20,0,0],'.5':[20,0,0],'1':[-20,0,0]}),leg_right:pose({'0':[20,0,0],'.5':[-20,0,0],'1':[20,0,0]})}},
 left_punch:{loop:'hold_on_last_frame',animation_length:.6,bones:{arm_left:pose({'0':[0,0,0],'.15':[30,20,-15],'.3':[-88,-10,0],'.6':[0,0,0]}),forearm_left:pose({'0':[0,0,0],'.15':[75,0,0],'.3':[0,0,0],'.6':[0,0,0]})}},
 right_punch:{loop:'hold_on_last_frame',animation_length:.6,bones:{arm_right:pose({'0':[0,0,0],'.15':[30,-20,15],'.3':[-88,10,0],'.6':[0,0,0]}),forearm_right:pose({'0':[0,0,0],'.15':[75,0,0],'.3':[0,0,0],'.6':[0,0,0]})}},
 dive_prepare:{loop:'hold_on_last_frame',animation_length:.4,bones:{arm_left:pose({'0':[0,0,0],'.4':[165,0,-25]}),arm_right:pose({'0':[0,0,0],'.4':[165,0,25]})}},
 dive:{loop:'hold_on_last_frame',animation_length:.4,bones:{root:pose([-20,0,0]),arm_left:pose({'0':[165,0,-25],'.3':[-15,0,25]}),arm_right:pose({'0':[165,0,25],'.3':[-15,0,-25]}),wing_left:pose([0,-55,0]),wing_right:pose([0,55,0])}},
 recover:{loop:'hold_on_last_frame',animation_length:.8,bones:{root:pose({'0':[-24,0,0],'.8':[0,0,0]}),arm_left:pose({'0':[-80,0,15],'.8':[0,0,0]}),arm_right:pose({'0':[-80,0,-15],'.8':[0,0,0]})}},
 jump:{loop:true,animation_length:.8,bones:{leg_left:pose([25,0,0]),leg_right:pose([25,0,0]),arm_left:pose([15,0,-20]),arm_right:pose([15,0,20])}},
 wingbeat:{loop:true,animation_length:.8,bones:{wing_left:pose({'0':[0,20,15],'.4':[0,-45,-25],'.8':[0,20,15]}),wing_right:pose({'0':[0,-20,-15],'.4':[0,45,25],'.8':[0,-20,-15]})}},
 glide:{loop:true,animation_length:2,bones:{wing_left:pose({'0':[0,0,10],'1':[0,5,15],'2':[0,0,10]}),wing_right:pose({'0':[0,0,-10],'1':[0,-5,-15],'2':[0,0,-10]})}},
 landing:{loop:'hold_on_last_frame',animation_length:.4,bones:{wing_left:pose({'0':[0,0,10],'.4':[0,-65,0]}),wing_right:pose({'0':[0,0,-10],'.4':[0,65,0]})}}
};
for(const [name,clip] of Object.entries(clips)){
 if(['left_punch','right_punch','dive_prepare'].includes(name))clip.bones.root=pose([0,0,0]);
 if(!['wingbeat','glide','dive','landing'].includes(name)){clip.bones.wing_left=pose([0,-65,0]);clip.bones.wing_right=pose([0,65,0]);}
}
function id(value){const s=crypto.createHash('sha256').update(value).digest('hex').slice(0,32);return `${s.slice(0,8)}-${s.slice(8,12)}-4${s.slice(13,16)}-8${s.slice(17,20)}-${s.slice(20)}`;}
function editable(name,bones,animation,texture){const groups=bones.map(b=>({name:b.name,uuid:id(name+b.name),origin:b.pivot,rotation:b.rotation||[0,0,0],export:true,visibility:true,children:[],isOpen:true}));
 const nodes=new Map(groups.map(g=>[g.name,{uuid:g.uuid,isOpen:true,children:[]}])) ,elements=[];
 for(const b of bones){const node=nodes.get(b.name);if(b.parent)nodes.get(b.parent).children.push(node);
  b.cubes.forEach((c,i)=>{const uuid=id(name+b.name+i);elements.push({name:b.name+'_'+i,uuid,type:'cube',from:c.origin,to:c.origin.map((n,k)=>n+c.size[k]),origin:c.pivot||b.pivot,rotation:c.rotation||[0,0,0],box_uv:false,export:true,faces:Object.fromEntries(Object.entries(c.uv).map(([f,t])=>[f,{uv:[...t.uv,t.uv[0]+t.uv_size[0],t.uv[1]+t.uv_size[1]],texture:0}]))});node.children.push(uuid);});}
 const animations=Object.entries(animation.animations).map(([n,clip])=>({uuid:id(name+n),name:n,loop:clip.loop===true?'loop':'hold',length:clip.animation_length,snapping:20,animators:Object.fromEntries(Object.entries(clip.bones).map(([bone,channels])=>{
  const rotation=channels.rotation;const keys=Array.isArray(rotation)?[['0',rotation]]:Object.entries(rotation);
  return[id(name+bone),{name:bone,type:'bone',keyframes:keys.map(([time,r],k)=>({uuid:id(name+n+bone+k),channel:'rotation',time:Number(time),interpolation:'linear',data_points:[{x:String(-r[0]),y:String(-r[1]),z:String(r[2])}]}))}];}))}));
 return {meta:{format_version:'5.0',model_format:'geckolib_model',box_uv:false},name,model_identifier:name,geckolib_modid:'naruto_shinobi_nations',geckolib_model_type:'Entity',resolution:{width:256,height:256},groups,elements,outliner:bones.filter(b=>!b.parent).map(b=>nodes.get(b.name)),textures:[{uuid:id(name+'texture'),name:name+'.png',id:'0',width:256,height:256,uv_width:256,uv_height:256,source:'data:image/png;base64,'+texture.toString('base64')}],animations};
}
const art=require('./art-direction.cjs');
const artClips=art.clips();
const rigMetrics={};
for(let stage=1;stage<=7;stage++){
 const wooden=stage===7,name=wooden?'wood_human':'susanoo_'+stage,rig=art(build(wooden?6:stage,wooden),wooden?6:stage,wooden),names=new Set(rig.map(b=>b.name));
 const animation={format_version:'1.8.0',animations:Object.fromEntries(Object.entries(artClips).map(([n,c])=>['animation.avatar.'+n,{...c,bones:Object.fromEntries(Object.entries(c.bones).filter(([b])=>names.has(b)))}]))};
 // The mounted pilot uses a fixed nose attachment: never tilt that attachment's root.
 // Arms and legs retain their action poses; Susanoo keeps its independent body lean.
 if(wooden)for(const clip of Object.values(animation.animations))clip.bones.root=pose([0,0,0]);
 write(path.join(res,'geo/avatars/'+name+'.geo.json'),{format_version:'1.12.0','minecraft:geometry':[{description:{identifier:'geometry.'+name,texture_width:256,texture_height:256,visible_bounds_width:32,visible_bounds_height:40,visible_bounds_offset:[0,16,0]},bones:rig}]});
 write(path.join(res,'animations/avatars/'+name+'.animation.json'),animation);
 write(path.join(__dirname,name+'.bbmodel'),editable(name,rig,animation,wooden?woodPng:purplePng));
 const arm=rig.find(b=>b.name==='arm_left'),hand=rig.find(b=>b.name==='hand_left'),height=wooden?29:[0,5.5,7.5,9.5,11,13,29][stage];
 if(arm&&hand){const handCenter=hand.cubes[0].origin[1]+hand.cubes[0].size[1]/2;
  rigMetrics[name]={shoulderHeight:arm.pivot[1]*height/128,shoulderWidth:Math.abs(arm.pivot[0])*height/128,armLength:(arm.pivot[1]-handCenter)*height/128};}
 console.log(name+': '+rig.length+' bones, '+rig.reduce((n,b)=>n+b.cubes.length,0)+' cubes');
}
write(path.join(res,'avatar_data/metrics.json'),rigMetrics);
write(path.join(res,'models/item/wood_human_jutsu.json'),{parent:'minecraft:item/generated',textures:{layer0:'naruto_shinobi_nations:item/wood_human_jutsu'}});
const icon=Buffer.alloc(16*16*4);for(let y=1;y<15;y++)for(let x=2;x<14;x++){let color=x===2||x===13||y===1||y===14?[65,39,19]:y<4||y>11?[157,109,51]:(x+y)%3===0?[218,187,121]:[191,158,94];if((y===7||y===9)&&x>5&&x<11)color=[57,46,25];let k=(y*16+x)*4;for(let c=0;c<3;c++)icon[k+c]=color[c];icon[k+3]=255;}write(path.join(res,'textures/item/wood_human_jutsu.png'),png(16,16,icon));
console.log('Original editable avatar assets generated.');
