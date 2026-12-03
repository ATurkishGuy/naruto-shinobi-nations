"""Headless model-only studio preview. Never attaches to or captures the user's desktop."""
import bpy, json, math, pathlib
from mathutils import Vector, Matrix, Euler
root=pathlib.Path(__file__).resolve().parents[2]
assets=root/'src/main/resources/assets/naruto_shinobi_nations'
bpy.ops.object.select_all(action='SELECT'); bpy.ops.object.delete(use_global=False)
scene=bpy.context.scene
scene.render.engine='CYCLES'; scene.cycles.samples=12
scene.render.resolution_x=2100; scene.render.resolution_y=750; scene.render.resolution_percentage=100
scene.world.color=(.15,.15,.2)
palette=[(.38,.16,.72),(.19,.06,.34),(.65,.37,.95),(.07,.02,.13),(.85,.6,1),(.025,.01,.04),(.33,.1,.63),(.96,.82,1)]
wood=[(.38,.22,.08),(.19,.09,.03),(.58,.39,.15),(.06,.03,.01),(.8,.65,.3),(1,.76,.2),(.28,.14,.04),(.68,.49,.22)]
materials={}
def material(tile,iswood):
    key=(tile,iswood)
    if key not in materials:
        m=bpy.data.materials.new(str(key)); m.diffuse_color=(*(wood if iswood else palette)[tile%8],1)
        m.use_nodes=True; bs=m.node_tree.nodes.get('Principled BSDF');bs.inputs['Base Color'].default_value=m.diffuse_color;bs.inputs['Roughness'].default_value=.52
        if tile%8==7 and not iswood or tile%8==5 and iswood:
            bs.inputs['Emission Color'].default_value=m.diffuse_color;bs.inputs['Emission Strength'].default_value=2
        materials[key]=m
    return materials[key]
def convert(v):return Vector((v[0]/16,v[2]/16,v[1]/16))
names=['susanoo_1','susanoo_2','susanoo_3','susanoo_4','susanoo_5','susanoo_6','wood_human']
for index,name in enumerate(names):
    data=json.loads((assets/'geo/avatars'/f'{name}.geo.json').read_text())['minecraft:geometry'][0]['bones']
    transforms={}; offset=Vector((index*11,0,0))
    for b in data:
        pivot=convert(b['pivot']); r=b.get('rotation',[0,0,0]); rotation=Euler((math.radians(r[0]),math.radians(r[2]),math.radians(r[1]))).to_matrix().to_4x4()
        local=Matrix.Translation(pivot)@rotation@Matrix.Translation(-pivot)
        transforms[b['name']]=transforms.get(b.get('parent'),Matrix.Identity(4))@local
        for c in b.get('cubes',[]):
            center=convert([c['origin'][i]+c['size'][i]/2 for i in range(3)])
            transform=transforms[b['name']]
            if 'rotation' in c:
                cp=convert(c.get('pivot',b['pivot']));r=c['rotation'];cr=Euler((math.radians(r[0]),math.radians(r[2]),math.radians(r[1]))).to_matrix().to_4x4();transform=transform@Matrix.Translation(cp)@cr@Matrix.Translation(-cp)
            bpy.ops.mesh.primitive_cube_add(size=1,location=offset+transform@center)
            obj=bpy.context.object;obj.name=name+'/'+b['name'];obj.rotation_euler=transform.to_euler();obj.scale=convert(c['size'])
            uv=next(iter(c['uv'].values()))['uv'];tile=int(uv[0]//64)+4*int(uv[1]//64)
            obj.data.materials.append(material(tile,name=='wood_human'))
    bpy.ops.object.text_add(location=(index*11,-1,-.8),rotation=(math.radians(90),0,0))
    label=bpy.context.object;label.data.body='WOOD HUMAN' if index==6 else f'SUSANOO {index+1}';label.data.size=.7;label.data.align_x='CENTER'
bpy.ops.mesh.primitive_plane_add(size=200,location=(30,0,-.1));floor=bpy.context.object
floor.data.materials.append(material(5,False))
def area(name,loc,energy,size):
    bpy.ops.object.light_add(type='AREA',location=loc);light=bpy.context.object;light.name=name;light.data.energy=energy;light.data.shape='DISK';light.data.size=size;light.rotation_euler=(Vector((30,0,4))-light.location).to_track_quat('-Z','Y').to_euler()
area('key',(25,-30,35),14000,45);area('rim',(35,20,25),11000,40)
bpy.ops.object.camera_add(location=(37,-72,30));camera=bpy.context.object
camera.rotation_euler=(Vector((33,0,3.5))-camera.location).to_track_quat('-Z','Y').to_euler();camera.data.type='ORTHO';camera.data.ortho_scale=78;scene.camera=camera
scene.view_settings.view_transform='AgX'
scene.render.filepath=str(pathlib.Path(__file__).with_name('avatar-preview.png'));bpy.ops.render.render(write_still=True)
