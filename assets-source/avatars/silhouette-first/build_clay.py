"""Silhouette study, not a Minecraft export. Original continuous meshes, no UV or texture.
Fresh background Blender scene only. Previous designs and runtime assets are untouched.
"""
import bpy,math,pathlib,json
from mathutils import Vector
D=pathlib.Path(__file__).resolve().parent
bpy.ops.object.select_all(action='SELECT');bpy.ops.object.delete(use_global=False)
scene=bpy.context.scene;scene.render.engine='CYCLES';scene.cycles.samples=24;scene.cycles.use_denoising=True
scene.render.resolution_x=1000;scene.render.resolution_y=1200;scene.render.resolution_percentage=100
scene.world.color=(.14,.14,.14);scene.view_settings.view_transform='AgX'
clay=bpy.data.materials.new('Single neutral clay — no image texture');clay.diffuse_color=(.38,.38,.38,1);clay.use_nodes=True
bs=clay.node_tree.nodes.get('Principled BSDF');bs.inputs['Base Color'].default_value=(.38,.38,.38,1);bs.inputs['Roughness'].default_value=.74
parts=[];attachments={}
def mesh(name,verts,faces,bone='root',bevel=0,smooth=False):
 me=bpy.data.meshes.new(name);me.from_pydata(verts,[],faces);me.update();ob=bpy.data.objects.new(name,me);scene.collection.objects.link(ob);ob.data.materials.append(clay);parts.append(ob);attachments[name]=bone
 if bevel:
  mod=ob.modifiers.new('Small physical edge bevel','BEVEL');mod.width=bevel;mod.segments=2
  mod=ob.modifiers.new('Weighted surface normals','WEIGHTED_NORMAL');mod.keep_sharp=True
 for p in me.polygons:p.use_smooth=smooth
 return ob
def loft(name,rings,bone='root',n=12,bevel=.025,power=.65):
 # rings: center x/y/z and two cross-sectional radii. Continuous closed quad skin.
 verts=[]
 for x,y,z,rx,ry in rings:
  for j in range(n):
   a=2*math.pi*j/n;c,s=math.cos(a),math.sin(a)
   verts.append((x+rx*math.copysign(abs(c)**power,c),y+ry*math.copysign(abs(s)**power,s),z))
 faces=[tuple(reversed(range(n)))]
 for i in range(len(rings)-1):
  for j in range(n):a=i*n+j;b=i*n+(j+1)%n;faces.append((a,b,b+n,a+n))
 faces.append(tuple((len(rings)-1)*n+j for j in range(n)))
 return mesh(name,verts,faces,bone,bevel)
def sweep(name,centers,widths,depths,bone='root',n=8):
 # Parallel frames: one connected tapered curved solid, not overlapping rotated boxes.
 verts=[]
 for i,p in enumerate(centers):
  p=Vector(p);t=(Vector(centers[min(i+1,len(centers)-1)])-Vector(centers[max(i-1,0)])).normalized()
  u=Vector((0,1,0)).cross(t).normalized();v=t.cross(u).normalized()
  for j in range(n):a=2*math.pi*j/n;verts.append(tuple(p+u*math.cos(a)*widths[i]+v*math.sin(a)*depths[i]))
 faces=[tuple(reversed(range(n)))]
 for i in range(len(centers)-1):
  for j in range(n):a=i*n+j;b=i*n+(j+1)%n;faces.append((a,b,b+n,a+n))
 faces.append(tuple((len(centers)-1)*n+j for j in range(n)))
 return mesh(name,verts,faces,bone,.012)
def plate(name,outline,depth=.08,bone='chest'):
 # outline is ordered 3D, using a faceted fan so the middle ridge is real volume.
 c=sum((Vector(v)for v in outline),Vector())/len(outline);c.y-=.045
 verts=list(outline)+[tuple(c)]+[(x,y+depth,z)for x,y,z in outline]
 n=len(outline);faces=[]
 for i in range(n):j=(i+1)%n;faces.extend([(i,j,n),(i,n+1+i,n+1+j,j)])
 faces.append(tuple(n+1+i for i in reversed(range(n))))
 return mesh(name,verts,faces,bone,.018)
def shell(name,xrows,yrows,zfunc,xfunc,bone):
 # Curved shoulder armor surface with a closed inner skin.
 verts=[]
 for inner in [0,1]:
  for i,t in enumerate(xrows):
   for y in yrows:verts.append((xfunc(t,y),y,zfunc(t,y)-inner*.09))
 nx,ny=len(xrows),len(yrows);N=nx*ny;faces=[]
 for i in range(nx-1):
  for j in range(ny-1):a=i*ny+j;b=a+ny;faces.extend([(a,b,b+1,a+1),(N+a+1,N+b+1,N+b,N+a)])
 for i in [0,nx-1]:
  for j in range(ny-1):a=i*ny+j;faces.append((a,a+1,N+a+1,N+a))
 for j in [0,ny-1]:
  for i in range(nx-1):a=i*ny+j;b=a+ny;faces.append((a,N+a,N+b,b))
 return mesh(name,verts,faces,bone,.02)

# Proportions: 8.0 tall, 4.25 wide across armor; weapons excluded from body width.
loft('Torso foundation',[(0,.08,3.85,.64,.34),(0,.07,4.35,.60,.35),(0,.08,4.9,.82,.43),(0,.11,5.55,1.02,.48),(0,.10,5.98,.94,.43),(0,.1,6.19,.61,.32)],'chest')
loft('Neck',[(0,.08,6.06,.3,.27),(0,.08,6.55,.28,.25)],'head',n=10)
for k,s in [(-1,'right'),(1,'left')]:
 # Sweeping pectoral edges converge into a downward V instead of a rectangular breastplate.
 plate('Pectoral '+s,[(k*.035,-.49,5.12),(k*.84,-.35,5.43),(k*1.01,-.22,5.88),(k*.61,-.40,6.09),(k*.06,-.56,5.75)],.09)
 plate('Collar '+s,[(k*.03,-.56,5.84),(k*.72,-.37,6.19),(k*.89,-.25,6.05),(k*.27,-.57,5.66)],.07)
for i in range(3):
 z=4.28+i*.25;r=.62+i*.065
 plate('Abdominal lamella '+str(i),[(-r,-.35,z+.23),(-r*.85,-.45,z-.01),(0,-.51,z-.16),(r*.85,-.45,z-.01),(r,-.35,z+.23),(0,-.48,z+.10)],.07)
loft('Pelvis',[(0,.08,3.37,.74,.39),(0,.08,3.93,.68,.35)],'pelvis',n=12)
loft('Obi belt',[(0,.06,3.88,.72,.40),(0,.06,4.10,.69,.38)],'pelvis',n=12)
# Skirt panels flare from the waist, with long tapering edges rather than stacked bricks.
for k,s in [(-1,'right'),(1,'left')]:
 plate('Front hip tasset '+s,[(k*.05,-.42,3.86),(k*.65,-.36,3.84),(k*.98,-.40,2.97),(k*.30,-.59,2.80),(k*.06,-.49,3.20)],.11,'pelvis')
 plate('Side hip tasset '+s,[(k*.64,-.22,3.81),(k*.79,.28,3.78),(k*1.18,.33,3.01),(k*1.22,-.24,2.91)],.10,'pelvis')
 plate('Rear hip tasset '+s,[(k*.05,.42,3.86),(k*.65,.36,3.84),(k*.98,.44,2.97),(k*.3,.59,2.8),(k*.06,.49,3.2)],-.11,'pelvis')
 # Anatomical shoulder, elbow, wrist spans remain continuous under armor.
 loft('Upper arm '+s,[(k*1.27,.07,5.96,.29,.31),(k*1.43,.04,5.62,.32,.30),(k*1.52,0,4.94,.25,.24)],'arm_'+s,n=10)
 loft('Elbow '+s,[(k*1.52,0,4.88,.25,.25),(k*1.55,-.01,4.72,.24,.24)],'forearm_'+s,n=10)
 loft('Forearm bracer '+s,[(k*1.55,-.01,4.81,.28,.29),(k*1.60,-.04,4.54,.34,.33),(k*1.63,-.07,3.94,.25,.24),(k*1.64,-.08,3.84,.20,.20)],'forearm_'+s,n=10)
 # A narrow raised forearm ridge gives a shaped face without depending on artwork.
 plate('Bracer ridge '+s,[(k*1.43,-.31,4.69),(k*1.63,-.44,4.82),(k*1.80,-.31,4.61),(k*1.66,-.31,3.95)],.04,'forearm_'+s)
 loft('Gauntlet palm '+s,[(k*1.64,-.02,3.9,.19,.18),(k*1.65,-.01,3.68,.21,.18),(k*1.65,0,3.53,.16,.12)],'hand_'+s,n=8)
 # Single curved upper shell and two broad hanging layers; no strip-by-strip texture trick.
 for layer in range(3):
  aa=[math.radians(a)for a in ([0,18,36,54,72,90]if layer==0 else [55,70,85,100,115])]
  base=5.98-layer*.18
  shell('Pauldron '+s+' '+str(layer),aa,[-.52,-.38,0,.38,.52],lambda t,y,b=base:b+.42*math.cos(t)-.15*(abs(y)/.52)**2,lambda t,y,k=k,l=layer:k*(1.12+(.75+.04*l)*math.sin(t)*(1-.1*(abs(y)/.52)**2)),'arm_'+s)
 # Slim articulated legs, protected at knee and shin, stable broad toes.
 loft('Thigh '+s,[(k*.46,.08,3.48,.37,.35),(k*.53,.06,2.7,.34,.33),(k*.58,.03,2.12,.28,.28)],'leg_'+s,n=10)
 loft('Knee '+s,[(k*.58,-.02,2.16,.32,.32),(k*.59,-.09,1.94,.35,.35),(k*.60,-.02,1.79,.28,.27)],'shin_'+s,n=10)
 plate('Knee shield '+s,[(k*.34,-.27,2.15),(k*.59,-.47,2.30),(k*.85,-.27,2.12),(k*.61,-.39,1.72)],.08,'shin_'+s)
 loft('Shin greave '+s,[(k*.60,.04,1.83,.29,.28),(k*.62,.08,1.20,.32,.29),(k*.64,.06,.53,.25,.23),(k*.64,.02,.31,.23,.23)],'shin_'+s,n=10)
 plate('Shin ridge '+s,[(k*.37,-.21,1.68),(k*.61,-.35,1.85),(k*.87,-.21,1.62),(k*.67,-.25,.43)],.04,'shin_'+s)
 loft('Foot '+s,[(k*.64,-.19,.05,.32,.59),(k*.64,-.22,.20,.34,.62),(k*.64,-.14,.36,.28,.45),(k*.64,.02,.46,.23,.28)],'shin_'+s,n=12)

# Tengu helmet: crown, recessed eyes and short beak are geometry, not a painted face.
loft('Helmet crown',[(0,.10,6.45,.36,.31),(0,.11,6.72,.48,.38),(0,.12,7.25,.48,.40),(0,.16,7.50,.34,.33),(0,.19,7.64,.14,.18)],'head',n=12,power=.78)
for k,s in [(-1,'right'),(1,'left')]:
 plate('Angled brow '+s,[(k*.025,-.43,7.20),(k*.46,-.28,7.29),(k*.47,-.34,7.12),(k*.12,-.55,7.00)],.10,'head')
 plate('Cheek and jaw '+s,[(k*.46,-.32,6.94),(k*.23,-.52,6.92),(k*.07,-.53,6.62),(k*.25,-.37,6.39),(k*.52,-.15,6.66)],.09,'head')
 plate('Cheek flare '+s,[(k*.43,-.20,7.06),(k*.60,.0,7.22),(k*.66,.14,6.86),(k*.43,-.1,6.58)],.09,'head')
 sweep('Swept temple crest '+s,[(k*.34,.11,7.36),(k*.53,.16,7.59),(k*.72,.30,7.81),(k*.87,.51,7.95)],[.20,.17,.11,.015],[.17,.13,.08,.012],'head',n=6)
plate('Central beak',[(0,-.59,7.16),(-.10,-.49,6.95),(0,-.77,6.74),(.10,-.49,6.95)],.12,'head')
plate('Forehead crest',[(-.12,-.38,7.32),(0,-.38,7.72),(.12,-.38,7.32),(0,-.56,7.09)],.10,'head')

# Two continuous blades. Restrained curve and sharp edges, not cylinders or boxes.
for k,s in [(-1,'right'),(1,'left')]:
 # Blade runs across the closed fist rather than along the hanging arm.
 # Elbow pose below brings this local transverse grip forward and points its tip up.
 p0=Vector((k*1.65,-.12,3.58));direction=Vector((k*.08,-.989,-.12)).normalized()
 grip_u=Vector((0,0,1)).cross(direction).normalized();grip_v=direction.cross(grip_u).normalized()
 for finger in range(3):
  center=p0+direction*((finger-1)*.105)
  points=[tuple(center+grip_u*math.cos(math.radians(a))*.142+grip_v*math.sin(math.radians(a))*.142)for a in [-40,15,70,125,180,235]]
  sweep('Finger '+s+' '+str(finger),points,[.06]*6,[.055]*6,'hand_'+s,n=6)
 thumb=[tuple(p0+grip_u*.19+grip_v*.14-direction*.10),tuple(p0+grip_u*.19-direction*.10),tuple(p0+grip_u*.09-grip_v*.12-direction*.06)]
 sweep('Thumb '+s,thumb,[.075,.07,.055],[.07,.065,.05],'hand_'+s,n=6)
 sweep('Sword grip '+s,[tuple(p0-direction*.24),tuple(p0+direction*.24)],[.085,.085],[.085,.085],'sword_'+s,n=8)
 guard=p0+direction*.28
 u=Vector((0,1,0)).cross(direction).normalized();v=direction.cross(u).normalized();verts=[];N=12
 for h in [-.035,.035]:
  for j in range(N):a=j/N*2*math.pi;verts.append(tuple(guard+direction*h+u*math.cos(a)*.32+v*math.sin(a)*.14))
 faces=[tuple(reversed(range(N))),tuple(range(N,2*N))]+[(j,(j+1)%N,(j+1)%N+N,j+N)for j in range(N)]
 mesh('Sword guard '+s,verts,faces,'sword_'+s,.018)
 centers=[];widths=[];depths=[]
 for i in range(13):
  t=i/12;p=guard+direction*(t*2.9+.06)+Vector((k*.17*t*t,0,.07*t*t));centers.append(tuple(p));widths.append(.115*(1-.35*t)if i<12 else .005);depths.append(.027 if i<12 else .005)
 sweep('Curved blade '+s,centers,widths,depths,'sword_'+s,n=4)

# Non-destructive articulation markers for the next rigging stage.
rig={
 'root':(None,(0,0,0)),'chest':('root',(0,.08,4.1)),'pelvis':('root',(0,.08,3.9)),'head':('chest',(0,.08,6.3)),
}
for k,s in [(-1,'right'),(1,'left')]:
 rig.update({'arm_'+s:('chest',(k*1.27,.07,5.96)),'forearm_'+s:('arm_'+s,(k*1.52,0,4.88)),'hand_'+s:('forearm_'+s,(k*1.64,-.08,3.84)),'sword_'+s:('hand_'+s,(k*1.65,-.12,3.58)),'leg_'+s:('pelvis',(k*.46,.08,3.48)),'shin_'+s:('leg_'+s,(k*.58,.03,2.12))})
empties={}
for name,(parent,origin)in rig.items():
 ob=bpy.data.objects.new(name,None);scene.collection.objects.link(ob);ob.location=origin;ob.empty_display_size=.15;empties[name]=ob
 if parent:world=ob.matrix_basis.copy();ob.parent=empties[parent];ob.matrix_world=world
for ob in parts:
 world=ob.matrix_world.copy();ob.parent=empties[attachments[ob.name]];ob.matrix_world=world

# Combat-ready guard: elbows bent, both fists in front, blades pointing forward/up.
# Hands and weapons follow the same articulated chain, not independent world rotations.
bpy.context.view_layer.update()
for k,s in [(-1,'right'),(1,'left')]:
 empties['arm_'+s].rotation_euler.x=math.radians(-12)
 empties['forearm_'+s].rotation_euler.x=math.radians(-60)
 empties['hand_'+s].rotation_euler.y=math.radians(k*8)
bpy.context.view_layer.update()

floorMat=bpy.data.materials.new('Review floor');floorMat.diffuse_color=(.11,.11,.11,1)
bpy.ops.mesh.primitive_plane_add(size=200,location=(0,0,-.01));floor=bpy.context.object;floor.data.materials.append(floorMat)
def light(loc,power,size):
 bpy.ops.object.light_add(type='AREA',location=loc);ob=bpy.context.object;ob.data.energy=power;ob.data.size=size;ob.rotation_euler=(Vector((0,0,4))-ob.location).to_track_quat('-Z','Y').to_euler()
light((4,-7,12),1100,7);light((-6,-2,7),550,6);light((3,7,10),1300,6)
bpy.ops.object.camera_add();cam=bpy.context.object;cam.data.type='ORTHO';cam.data.ortho_scale=10;scene.camera=cam
def render(name,loc):
 cam.location=loc;cam.rotation_euler=(Vector((0,0,4))-cam.location).to_track_quat('-Z','Y').to_euler();scene.render.filepath=str(D/(name+'.png'));bpy.ops.render.render(write_still=True)
# Save first so an interrupted render still leaves the editable sculpt study.
bpy.ops.wm.save_as_mainfile(filepath=str(D/'susanoo_clay.blend'))
render('clay-front',(0,-25,4));render('clay-side',(25,0,4));render('clay-iso',(13,-23,9))
render('clay-back',(0,25,4))
# Export only our model and articulation markers, excluding floor/camera/lights.
bpy.ops.object.select_all(action='DESELECT')
for ob in parts+list(empties.values()):ob.select_set(True)
bpy.ops.export_scene.gltf(filepath=str(D/'susanoo_clay.glb'),use_selection=True,export_format='GLB',export_animations=False)
deps=bpy.context.evaluated_depsgraph_get();report={'stage':'silhouette-study-not-runtime-ready','meshParts':len(parts),'singleClayMaterial':True,'textureImages':len(bpy.data.images),'meshes':{}}
for ob in parts:
 ev=ob.evaluated_get(deps);me=ev.to_mesh();report['meshes'][ob.name]={'vertices':len(me.vertices),'faces':len(me.polygons),'bone':attachments[ob.name]};ev.to_mesh_clear()
(D/'validation.json').write_text(json.dumps(report,indent=2),encoding='utf-8')
print('CLAY_STUDY_SAVED',len(parts),'parts, one untextured clay material; no Minecraft resources modified')
