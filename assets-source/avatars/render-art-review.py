"""Texture-aware, posed review renders in a fresh background Blender process."""
import bpy, json, math, pathlib, sys
from mathutils import Vector, Matrix
ROOT=pathlib.Path(__file__).resolve().parents[2]
ASSET=ROOT/'src/main/resources/assets/naruto_shinobi_nations'
OUT=pathlib.Path(__file__).parent
bpy.ops.object.select_all(action='SELECT');bpy.ops.object.delete(use_global=False)
scene=bpy.context.scene;scene.render.engine='CYCLES';scene.cycles.samples=8
scene.cycles.use_denoising=True;scene.world.color=(.12,.12,.17)
scene.render.resolution_percentage=100
MATS={}
for name in ['susanoo','wood_human']:
 m=bpy.data.materials.new(name);m.use_nodes=True
 bs=m.node_tree.nodes.get('Principled BSDF');bs.inputs['Roughness'].default_value=.65
 im=m.node_tree.nodes.new('ShaderNodeTexImage');im.image=bpy.data.images.load(str(ASSET/'textures/entity/avatars'/f'{name}.png'));im.interpolation='Closest'
 m.node_tree.links.new(im.outputs['Color'],bs.inputs['Base Color'])
 # Opaque review isolates silhouette/pose/UVs; game alpha is checked separately.
 MATS[name]=m

def sample(r,t):
 if r is None:return [0,0,0]
 if isinstance(r,list):return r
 keys=sorted((float(k),v) for k,v in r.items())
 if t<=keys[0][0]:return keys[0][1]
 for (a,x),(b,y) in zip(keys,keys[1:]):
  if t<=b:return [x[i]+(y[i]-x[i])*(t-a)/(b-a) for i in range(3)]
 return keys[-1][1]

def local(p,r):
 p=Vector((-p[0],p[1],p[2]));x,y,z=[math.radians(a) for a in r]
 return Matrix.Translation(p)@Matrix.Rotation(z,4,'Z')@Matrix.Rotation(-y,4,'Y')@Matrix.Rotation(-x,4,'X')@Matrix.Translation(-p)

def make(name,offset,clip=None,t=0):
 bones=json.loads((ASSET/'geo/avatars'/f'{name}.geo.json').read_text())['minecraft:geometry'][0]['bones'];lookup={b['name']:b for b in bones};cache={}
 animation=json.loads((ASSET/'animations/avatars'/f'{name}.animation.json').read_text())['animations']
 channels=animation['animation.avatar.'+clip]['bones'] if clip else {}
 def matrix(n):
  if n not in cache:
   b=lookup[n];r=sample(channels.get(n,{}).get('rotation',b.get('rotation')),t)
   cache[n]=(matrix(b['parent']) if b.get('parent') else Matrix.Identity(4))@local(b['pivot'],r)
  return cache[n]
 verts=[];faces=[];uvs=[]
 definitions={'north':[0,1,2,3],'south':[5,4,7,6],'west':[4,0,3,7],'east':[1,5,6,2],'up':[3,2,6,7],'down':[4,5,1,0]}
 for b in bones:
  for c in b.get('cubes',[]):
   m=matrix(b['name'])
   if c.get('rotation'):m=m@local(c.get('pivot',b['pivot']),c['rotation'])
   x,y,z=c['origin'];w,h,d=c['size'];raw=[(x,y,z),(x+w,y,z),(x+w,y+h,z),(x,y+h,z),(x,y,z+d),(x+w,y,z+d),(x+w,y+h,z+d),(x,y+h,z+d)]
   start=len(verts)
   for a in raw:
    p=m@Vector((-a[0],a[1],a[2]));verts.append((offset[0]+p.x/16,offset[1]+p.z/16,offset[2]+p.y/16))
   for face,indices in definitions.items():
    faces.append([start+i for i in indices]);uv=c['uv'][face];u,v=uv['uv'];du,dv=uv['uv_size']
    uvs.append([(u/256,1-(v+dv)/256),((u+du)/256,1-(v+dv)/256),((u+du)/256,1-v/256),(u/256,1-v/256)])
 mesh=bpy.data.meshes.new(name);mesh.from_pydata(verts,[],faces);mesh.update();uv=mesh.uv_layers.new()
 for poly,coords in zip(mesh.polygons,uvs):
  for li,xy in zip(poly.loop_indices,coords):uv.data[li].uv=xy
 obj=bpy.data.objects.new(name,mesh);scene.collection.objects.link(obj);obj.data.materials.append(MATS['wood_human' if name=='wood_human' else 'susanoo']);return obj

def light(loc,power,size,target):
 bpy.ops.object.light_add(type='AREA',location=loc);o=bpy.context.object;o.data.energy=power;o.data.shape='DISK';o.data.size=size;o.rotation_euler=(Vector(target)-o.location).to_track_quat('-Z','Y').to_euler();return o
def camera(loc,target,scale):
 bpy.ops.object.camera_add(location=loc);o=bpy.context.object;o.rotation_euler=(Vector(target)-o.location).to_track_quat('-Z','Y').to_euler();o.data.type='ORTHO';o.data.ortho_scale=scale;scene.camera=o;return o
def label(text,x,y,z):
 bpy.ops.object.text_add(location=(x,y,z),rotation=(math.radians(78),0,0));o=bpy.context.object;o.data.body=text;o.data.size=.48;o.data.align_x='CENTER';return o
def render(file,w,h):
 scene.render.resolution_x=w;scene.render.resolution_y=h;scene.render.filepath=str(OUT/file);bpy.ops.render.render(write_still=True)

if '--motion' in sys.argv:
 scene.cycles.samples=2
 light((7,-15,20),3500,15,(7,0,4));light((10,12,16),2200,12,(7,0,4))
 camera((10,-32,14),(7.5,0,4),29)
 label('SUSANOO VI',0,-2,.08);label('WOOD HUMAN',15,-2,.08)
 phase=label('',7.5,-2,10)
 poses=[('walk',i/20) for i in range(24)]+[('left_punch',i/20) for i in range(13)]+[('wingbeat',i/20) for i in range(23)]
 for i,(clip,t) in enumerate(poses):
  for o in list(scene.objects):
   if o.type=='MESH':bpy.data.objects.remove(o,do_unlink=True)
  phase.data.body=clip.replace('_',' ').upper()
  make('susanoo_6',(0,0,0),clip,t)
  make('wood_human',(15,0,0),'dive' if clip=='wingbeat' else clip,min(t,.4) if clip=='wingbeat' else t)
  render('motion-frames/frame_%03d.png'%i,960,600)
 sys.exit(0)

names=['susanoo_'+str(i) for i in range(1,7)]+['wood_human']
for i,n in enumerate(names):make(n,(i*14,0,0));label(n.replace('_',' ').upper(),i*14,-2,.08)
bpy.ops.mesh.primitive_plane_add(size=250,location=(40,0,-.12));floor=bpy.context.object
floor.data.materials.append(bpy.data.materials.new('floor'));floor.data.materials[0].diffuse_color=(.035,.027,.05,1)
floor.data.materials[0].use_nodes=True;floor.data.materials[0].node_tree.nodes.get('Principled BSDF').inputs['Base Color'].default_value=(.035,.027,.05,1)
light((35,-26,32),21000,45,(40,0,4));light((45,15,30),16000,42,(40,0,4));camera((47,-78,31),(42,0,3.5),100)
scene.view_settings.view_transform='AgX';render('art-gallery.png',2400,900)
# Remove only our generated model/text objects in this new isolated process.
for o in list(scene.objects):
 if o.type in {'MESH','FONT'} and o!=floor:bpy.data.objects.remove(o,do_unlink=True)
poses=[('idle',0),('left_punch',.2),('left_punch',.3),('recover',.15),('wingbeat',.45)]
for row,n in enumerate(['susanoo_6','wood_human']):
 for col,(clip,t) in enumerate(poses):
  if n=='wood_human' and clip=='wingbeat':clip,t='dive',.3
  make(n,(col*17,row*18,0),clip,t);label(n.replace('_',' ').upper()+' / '+clip.replace('_',' ').upper(),col*17,row*18-3,.08)
camera((40,-85,64),(34,9,3),94);render('art-motion-review.png',2400,1300)
