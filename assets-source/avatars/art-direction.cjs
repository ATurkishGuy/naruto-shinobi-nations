/* Original art pass: articulated violet guardians and a carved wooden oni. */
module.exports=function sculpt(bones,stage,wood){
 const find=n=>bones.find(b=>b.name===n),arm=find('arm_left');
 const f=arm?arm.pivot[1]/(stage===2&&!wood?91*.65:91):128/54;
 const addBone=(name,parent,pivot)=>{const b={name,parent,pivot,cubes:[]};bones.push(b);return b;};
 function box(b,x,y,z,w,h,d,t=1,r){
  const u=t%4*64+5,v=Math.floor(t/4)*64+5;
  const faces={north:[36,38],south:[36,38],east:[24,38],west:[24,38],up:[36,24],down:[36,24]};
  const c={origin:[x,y,z],size:[w,h,d],uv:Object.fromEntries(Object.entries(faces).map(([face,size])=>[face,{uv:[u,v],uv_size:size}]))};
  if(r){c.pivot=[x+w/2,y+h/2,z+d/2];c.rotation=r;}b.cubes.push(c);return c;
 }
 function raw(b,x,y,z,w,h,d,t,r){return box(b,x*f,y*f,z*f,w*f,h*f,d*f,t,r);}
 if(stage===1&&!wood){
  const root=find('root');
  // Angular crest and hooked ribs leave a generous pilot viewing opening.
  for(const s of [-1,1])for(let i=0;i<3;i++)raw(root,s>0?14+i*2:-17-i*2,40+i*3,4,3,8,4,2,[0,0,-s*22]);
  return bones;
 }
 if(stage>=4||wood){
  const root=find('root'),chest=addBone('chest','root',[0,78*f,0]);
  // Replace the old shells instead of stacking coplanar translucent armor over them.
  chest.cubes=[];root.cubes=[];
  raw(root,-15,42,-8,30,10,17,wood?0:1);
  raw(root,-18,46,-10,36,4,21,wood?1:3);
  raw(root,-4,46,-12,8,5,3,wood?4:2);
  raw(chest,-15,49,-8,30,43,17,wood?0:0);
  for(const side of ['left','right'])find('arm_'+side).parent='chest';
  if(!wood)find('head').parent='chest';
  const armored=stage>=5||wood;
  // V-shaped pectoral plates and narrow waist: silhouette before surface detail.
  raw(chest,-22,78,-11,44,17,23,wood?0:0);
  for(const s of [-1,1]){
   raw(chest,s>0?1:-19,79,-14,18,10,5,wood?2:1,[0,0,s*12]);
   raw(chest,s>0?3:-19,72,-13,16,5,4,wood?1:2,[0,0,-s*9]);
  }
  for(let i=0;i<4;i++)raw(chest,-12+i,54+i*5,-11.5,24-2*i,3,3,wood?2:3);
  raw(chest,-3,81,-16,6,9,4,wood?4:7,[0,0,45]);
  if(armored){
   for(const side of ['left','right']){
    const s=side==='left'?1:-1;
    // Translate the entire arm subtree as one articulated unit.
    for(const n of ['arm_','forearm_','hand_']){
     const b=find(n+side);b.pivot[0]+=s*5*f;
     for(const c of b.cubes){c.origin[0]+=s*5*f;if(c.pivot)c.pivot[0]+=s*5*f;}
    }
    const a=find('arm_'+side),x=s*28;a.cubes=a.cubes.slice(0,1);
    for(let i=0;i<3;i++){
     raw(a,x-17+i,85-i*5,-11-i*.5,34-2*i,7,25,wood?(i%2?1:2):(i%2?0:1),[0,0,-s*10]);
     raw(a,x-17+i,84-i*5,-12-i*.5,34-2*i,1.8,2,wood?4:4,[0,0,-s*10]);
    }
    const fore=find('forearm_'+side);fore.cubes=fore.cubes.slice(0,1);
    raw(fore,x-7,37,-8,14,22,17,wood?1:1);
    raw(fore,x-6,39,-10,12,18,3,wood?2:3);
    for(let i=0;i<3;i++)raw(fore,x-7,41+i*5,-10.5,14,1.2,2,wood?4:2);
    const flap=addBone('skirt_'+side,'root',[s*13*f,48*f,0]);
    for(let i=0;i<4;i++)raw(flap,s>0?1:-23,37-i*5,-11-i*.5,22,7,5,wood?(i%2?0:1):1,[0,0,-s*9]);
    for(let i=0;i<4;i++)raw(flap,s>0?1:-23,37-i*5,-12-i*.5,22,1.4,2,wood?4:2,[0,0,-s*9]);
   }
  }
 }
 const h=find('head'),hy=h.pivot[1]/f;
 h.cubes=[];
 const armored=stage>=5||wood,skel=stage<=3&&!wood;
 raw(h,-11,hy,-8,22,20,17,wood?0:skel?2:0);
 raw(h,-8,hy-6,-10,16,10,15,wood?1:3);
 // Recessed dark eye sockets, sloping brows and fine luminous pupils.
 for(const s of [-1,1]){
  raw(h,s>0?1:-10,hy+6,-10.5,9,4,3,5,[0,0,s*10]);
  raw(h,s>0?2:-8,hy+7,-12,6,1.7,2,wood?5:7,[0,0,s*10]);
  raw(h,s>0?0:-12,hy+10,-12.5,12,3,4,wood?2:1,[0,0,s*16]);
  raw(h,s>0?7:-12,hy-2,-12,5,10,5,wood?2:2,[0,0,-s*15]);
 }
 raw(h,-2.5,hy+1,-15,5,9,7,wood?1:2);
 raw(h,-6,hy-3,-12,12,2,3,5);
 for(let i=0;i<4;i++)raw(h,-5.5+i*3,hy-4,-13,2,3,2,wood?4:2);
 if(armored){
  raw(h,-14,hy+15,-9,28,7,20,wood?2:1);
  raw(h,-3,hy+10,-13,6,15,5,wood?4:2);
  for(const s of [-1,1]){
   raw(h,s>0?10:-15,hy+1,-5,5,20,14,wood?1:1,[0,0,s*14]);
   raw(h,s>0?13:-17,hy+20,-3,4,12,6,wood?4:2,[0,0,-s*32]);
   raw(h,s>0?7:-11,hy+27,-3,4,7,5,wood?2:4,[0,0,-s*47]);
   raw(h,s>0?10:-15,hy-1,-7,5,4,15,wood?4:3);
  }
  // The winged form is a tengu warrior, not the same skull with wings bolted on.
  if(stage===6&&!wood){raw(h,-3,hy+2,-22,6,5,14,1);raw(h,-3.5,hy+1,-22,7,1.5,14,4);}
 }
 if(wood){
  // Nose platform remains exactly under the existing [0,110,-23] pilot marker.
  raw(h,-6,hy+4,-27,12,5,19,2);raw(h,-7,hy+2,-27,14,2,5,4);
  for(const s of [-1,1]){
   raw(h,s>0?5:-9,hy-7,-17,4,12,5,4,[0,0,-s*22]);
   for(let i=0;i<3;i++)raw(h,s>0?9:-12,hy-4-i*3,-8,3,8,13,1,[0,0,s*(12+i*5)]);
  }
 }
 if(stage===3&&!wood){
  const root=find('root');for(const s of [-1,1])raw(root,s>0?8:-17,46,-6,9,5,14,2,[0,0,s*20]);
 }
 if(stage===6&&!wood){
  for(const side of ['left','right']){
   const s=side==='left'?1:-1,b=find('wing_'+side);b.cubes=[];
   raw(b,s>0?12:-56,92,10,44,6,8,1,[0,0,s*10]);
   raw(b,s>0?17:-50,87,11,33,13,5,0,[0,0,s*14]);
   for(let i=0;i<5;i++){
    raw(b,s*(25+i*6)-4,65+i*4,10,8,34-i*2,5,i%2?0:2,[0,0,-s*(8+i*3)]);
    raw(b,s*(25+i*6)-3,65+i*4,8,6,4,3,4,[0,0,-s*(8+i*3)]);
   }
   const tip=addBone('wing_tip_'+side,b.name,[s*56*f,99*f,11*f]);
   raw(tip,s>0?51:-91,99,11,40,5,6,1,[0,0,s*15]);
   for(let i=0;i<6;i++){
    const x=s*(57+i*6),len=38-i*4;
    raw(tip,x-4,103+i*2-len,11,8,len,4,i%2?0:2,[0,s*7,-s*(16+i*4)]);
    raw(tip,x-2,102+i*2-len,9,4,6,3,4,[0,s*7,-s*(16+i*4)]);
   }
  }
 }
 return bones;
};

module.exports.clips=function(){
 const p=rotation=>({rotation}),fixed=p([0,0,0]);
 const clips={
  idle:{loop:true,animation_length:2.4,bones:{root:fixed,chest:p({'0':[0,0,0],'.6':[-.7,0,.2],'1.2':[0,0,0],'1.8':[.5,0,-.2],'2.4':[0,0,0]})}},
  walk:{loop:true,animation_length:1.2,bones:{root:fixed}},
  dive_prepare:{loop:'hold_on_last_frame',animation_length:.4,bones:{root:fixed,chest:p({'0':[0,0,0],'.15':[3,0,0],'.4':[-4,0,0]}),arm_left:p({'0':[0,0,0],'.12':[35,0,-20],'.28':[125,-8,-18],'.4':[163,-8,-12]}),arm_right:p({'0':[0,0,0],'.12':[35,0,20],'.28':[125,8,18],'.4':[163,8,12]}),forearm_left:p({'0':[0,0,0],'.2':[30,0,0],'.4':[16,0,0]}),forearm_right:p({'0':[0,0,0],'.2':[30,0,0],'.4':[16,0,0]})}},
  dive:{loop:'hold_on_last_frame',animation_length:.4,bones:{root:fixed,chest:p({'0':[-4,0,0],'.25':[10,0,0],'.4':[14,0,0]}),arm_left:p({'0':[163,-8,-12],'.12':[145,-8,-12],'.28':[-58,-8,12],'.4':[-65,-8,12]}),arm_right:p({'0':[163,8,12],'.12':[145,8,12],'.28':[-58,8,-12],'.4':[-65,8,-12]}),forearm_left:p({'0':[16,0,0],'.28':[8,0,0]}),forearm_right:p({'0':[16,0,0],'.28':[8,0,0]})}},
  recover:{loop:'hold_on_last_frame',animation_length:.8,bones:{root:fixed,chest:p({'0':[14,0,0],'.12':[17,0,0],'.3':[9,0,0],'.6':[1,0,0],'.8':[0,0,0]}),arm_left:p({'0':[-65,-8,12],'.2':[-48,-5,10],'.5':[-10,0,3],'.8':[0,0,0]}),arm_right:p({'0':[-65,8,-12],'.2':[-48,5,-10],'.5':[-10,0,-3],'.8':[0,0,0]}),forearm_left:p({'0':[8,0,0],'.8':[0,0,0]}),forearm_right:p({'0':[8,0,0],'.8':[0,0,0]})}},
  jump:{loop:true,animation_length:1,bones:{root:fixed,chest:p([4,0,0]),leg_left:p([16,0,-3]),leg_right:p([16,0,3]),shin_left:p([-18,0,0]),shin_right:p([-18,0,0]),arm_left:p([12,0,-16]),arm_right:p([12,0,16])}},
  wingbeat:{loop:true,animation_length:1.1,bones:{root:fixed,wing_left:p({'0':[0,8,10],'.18':[0,23,23],'.45':[0,-38,-23],'.7':[0,-15,-8],'1.1':[0,8,10]}),wing_right:p({'0':[0,-8,-10],'.18':[0,-23,-23],'.45':[0,38,23],'.7':[0,15,8],'1.1':[0,-8,-10]}),wing_tip_left:p({'0':[0,-8,5],'.26':[0,12,18],'.54':[0,-18,-20],'.8':[0,-12,-6],'1.1':[0,-8,5]}),wing_tip_right:p({'0':[0,8,-5],'.26':[0,-12,-18],'.54':[0,18,20],'.8':[0,12,6],'1.1':[0,8,-5]})}},
  glide:{loop:true,animation_length:2.4,bones:{root:fixed,wing_left:p({'0':[0,-6,5],'1.2':[0,-2,8],'2.4':[0,-6,5]}),wing_right:p({'0':[0,6,-5],'1.2':[0,2,-8],'2.4':[0,6,-5]}),wing_tip_left:p({'0':[0,-8,-6],'1.2':[0,-4,-3],'2.4':[0,-8,-6]}),wing_tip_right:p({'0':[0,8,6],'1.2':[0,4,3],'2.4':[0,8,6]})}},
  landing:{loop:'hold_on_last_frame',animation_length:.4,bones:{root:fixed,chest:p({'0':[5,0,0],'.15':[8,0,0],'.4':[0,0,0]}),wing_left:p({'0':[0,-6,5],'.15':[0,-25,8],'.4':[0,-65,0]}),wing_right:p({'0':[0,6,-5],'.15':[0,25,-8],'.4':[0,65,0]}),wing_tip_left:p({'0':[0,-8,-6],'.4':[0,-28,0]}),wing_tip_right:p({'0':[0,8,6],'.4':[0,28,0]})}}
 };
 for(const side of ['left','right']){
  const s=side==='left'?1:-1,other=side==='left'?'right':'left';
  clips[side+'_punch']={loop:'hold_on_last_frame',animation_length:.6,bones:{root:fixed,
   chest:p({'0':[0,0,0],'.1':[0,-s*4,0],'.2':[0,-s*9,0],'.3':[0,s*5,0],'.36':[0,s*6,0],'.5':[0,s*1,0],'.6':[0,0,0]}),
   ['arm_'+side]:p({'0':[0,0,0],'.08':[8,s*5,-s*6],'.16':[28,s*18,-s*12],'.22':[30,s*20,-s*14],'.27':[-60,0,-s*4],'.3':[-88,-s*10,0],'.34':[-90,-s*10,0],'.43':[-55,-s*4,0],'.54':[-7,0,0],'.6':[0,0,0]}),
   ['forearm_'+side]:p({'0':[0,0,0],'.12':[45,0,0],'.22':[72,0,0],'.3':[0,0,0],'.36':[2,0,0],'.48':[22,0,0],'.6':[0,0,0]}),
   ['arm_'+other]:p({'0':[0,0,0],'.2':[12,-s*6,s*8],'.3':[20,-s*8,s*10],'.6':[0,0,0]}),
   ['forearm_'+other]:p({'0':[0,0,0],'.2':[35,0,0],'.36':[42,0,0],'.6':[0,0,0]})}};
  const phase=side==='left'?1:-1;
  clips.walk.bones['arm_'+side]=p({'0':[phase*10,0,-s*3],'.3':[-phase*10,0,-s*3],'.6':[phase*-10,0,-s*3],'.9':[phase*10,0,-s*3],'1.2':[phase*10,0,-s*3]});
  clips.walk.bones['forearm_'+side]=p({'0':[4,0,0],'.3':[11,0,0],'.6':[4,0,0],'.9':[11,0,0],'1.2':[4,0,0]});
  clips.walk.bones['leg_'+side]=p({'0':[-phase*14,0,0],'.3':[0,0,0],'.6':[phase*14,0,0],'.9':[0,0,0],'1.2':[-phase*14,0,0]});
  clips.walk.bones['shin_'+side]=p({'0':[0,0,0],'.3':[side==='left'?-3:-20,0,0],'.6':[0,0,0],'.9':[side==='left'?-20:-3,0,0],'1.2':[0,0,0]});
  clips.walk.bones['skirt_'+side]=p({'0':[phase*-3,0,-s*2],'.3':[phase*3,0,-s*2],'.6':[phase*3,0,-s*2],'.9':[phase*-3,0,-s*2],'1.2':[phase*-3,0,-s*2]});
 }
 clips.walk.bones.chest=p({'0':[1,-1,0],'.3':[0,1,.5],'.6':[1,1,0],'.9':[0,-1,-.5],'1.2':[1,-1,0]});
 for(const [name,clip] of Object.entries(clips)){
  if(!['wingbeat','glide','landing'].includes(name)){
   clip.bones.wing_left=p([0,-65,0]);clip.bones.wing_right=p([0,65,0]);
   clip.bones.wing_tip_left=p([0,-28,0]);clip.bones.wing_tip_right=p([0,28,0]);
  }
 }
 return clips;
};
