"""Render the exported GeckoLib bytes, never a separately beautified replacement mesh.
Run in a fresh background Blender process; does not touch any open user project.
"""
import bpy,json,math,pathlib,sys
from mathutils import Vector,Matrix
D=pathlib.Path(__file__).resolve().parent
geo=json.loads((D/'susanoo_dual_sword.geo.json').read_text())['minecraft:geometry'][0]
animations=json.loads((D/'susanoo_dual_sword.animation.json').read_text())['animations']
scene=bpy.context.scene
bpy.ops.object.select_all(action='SELECT');bpy.ops.object.delete(use_global=False)
scene.render.engine='CYCLES';scene.cycles.samples=8;scene.cycles.use_denoising=True
scene.render.resolution_x=1000;scene.render.resolution_y=1100;scene.render.resolution_percentage=100
scene.world.color=(.14,.14,.18);scene.view_settings.view_transform='Standard'
mat=bpy.data.materials.new('Original ImageGen atlas');mat.use_nodes=True
bs=mat.node_tree.nodes.get('Principled BSDF');bs.inputs['Roughness'].default_value=.8
tex=mat.node_tree.nodes.new('ShaderNodeTexImage');tex.image=bpy.data.images.load(str(D/'susanoo-atlas-generated.png'));tex.interpolation='Linear'
mat.node_tree.links.new(tex.outputs['Color'],bs.inputs['Base Color'])
mat.node_tree.links.new(tex.outputs['Color'],bs.inputs['Emission Color']);bs.inputs['Emission Strength'].default_value=.17
def sample(ch,t):
 if not ch:return [0,0,0]
 if isinstance(ch,list):return ch
 ks=sorted((float(k),v)for k,v in ch.items())
 if t<=ks[0][0]:return ks[0][1]
 for(a,x),(b,y)in zip(ks,ks[1:]):
  if t<=b:return [x[i]+(y[i]-x[i])*(t-a)/(b-a)for i in range(3)]
 return ks[-1][1]
def local(p,r):
 p=Vector((-p[0],p[1],p[2]));x,y,z=map(math.radians,r)
 return Matrix.Translation(p)@Matrix.Rotation(z,4,'Z')@Matrix.Rotation(-y,4,'Y')@Matrix.Rotation(-x,4,'X')@Matrix.Translation(-p)
lookup={b['name']:b for b in geo['bones']}
def model(clip=None,t=0):
 for ob in list(scene.objects):
  if ob.get('generated_avatar'):bpy.data.objects.remove(ob,do_unlink=True)
 channels=animations['animation.avatar.'+clip]['bones']if clip else {};cache={}
 def matrix(n):
  if n not in cache:
   b=lookup[n];r=sample(channels.get(n,{}).get('rotation',b.get('rotation')),t)
   cache[n]=(matrix(b['parent'])if b.get('parent')else Matrix.Identity(4))@local(b['pivot'],r)
  return cache[n]
 verts=[];faces=[];uvs=[]
 defs={'north':[0,1,2,3],'south':[5,4,7,6],'west':[4,0,3,7],'east':[1,5,6,2],'up':[3,2,6,7],'down':[4,5,1,0]}
 for b in geo['bones']:
  for c in b['cubes']:
   m=matrix(b['name'])
   if c.get('rotation'):m=m@local(c.get('pivot',b['pivot']),c['rotation'])
   x,y,z=c['origin'];w,h,d=c['size'];start=len(verts)
   for a in [(x,y,z),(x+w,y,z),(x+w,y+h,z),(x,y+h,z),(x,y,z+d),(x+w,y,z+d),(x+w,y+h,z+d),(x,y+h,z+d)]:
    p=m@Vector((-a[0],a[1],a[2]));verts.append((p.x/16,p.z/16,p.y/16))
   for f,ix in defs.items():
    faces.append([start+i for i in ix]);u,v=c['uv'][f]['uv'];du,dv=c['uv'][f]['uv_size'];W=1254
    uvs.append([(u/W,1-(v+dv)/W),((u+du)/W,1-(v+dv)/W),((u+du)/W,1-v/W),(u/W,1-v/W)])
 mesh=bpy.data.meshes.new('Actual GeckoLib export');mesh.from_pydata(verts,[],faces);mesh.update();uv=mesh.uv_layers.new()
 for poly,coords in zip(mesh.polygons,uvs):
  for li,xy in zip(poly.loop_indices,coords):uv.data[li].uv=xy
 obj=bpy.data.objects.new('Export preview',mesh);scene.collection.objects.link(obj);obj.data.materials.append(mat);obj['generated_avatar']=True
 return obj
def light(loc,power,size):
 bpy.ops.object.light_add(type='AREA',location=loc);o=bpy.context.object;o.data.energy=power;o.data.size=size;o.rotation_euler=(Vector((0,0,4))-o.location).to_track_quat('-Z','Y').to_euler()
light((2,-9,13),1200,8);light((-7,-3,7),700,7);light((3,7,12),1600,6)
bpy.ops.mesh.primitive_plane_add(size=200,location=(0,0,-.12));floor=bpy.context.object
fm=bpy.data.materials.new('Slate floor');fm.diffuse_color=(.035,.04,.06,1);floor.data.materials.append(fm)
bpy.ops.object.camera_add();cam=bpy.context.object;cam.data.type='ORTHO';cam.data.ortho_scale=11.7;scene.camera=cam
def render(name,loc,clip=None,t=0):
 model(clip,t);cam.location=loc;cam.rotation_euler=(Vector((0,0,4.35))-cam.location).to_track_quat('-Z','Y').to_euler();scene.render.filepath=str(D/(name+'.png'));bpy.ops.render.render(write_still=True)
if '--motion' not in sys.argv:
 render('review-front',(0,-25,7))
 render('review-back',(0,25,7))
 render('review-side',(25,0,7))
 render('review-iso',(14,-24,11))
 render('review-left-slash',(14,-24,11),'left_slash',.38)
 render('review-cross-slash',(14,-24,11),'cross_slash',.47)
if '--motion' in sys.argv:
 scene.render.resolution_x=600;scene.render.resolution_y=660;scene.cycles.samples=4
 for i in range(36):render('motion/frame_%03d'%i,(14,-24,11),'cross_slash',i/35*1.05)
