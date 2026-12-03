"""New authored polygon sources. Run with Blender --background --python this_file.

Coordinates: X width, Y depth (front negative), Z height; 128 units high.
The concepts inform silhouette; their pixels are NOT projected onto this model.
Runtime adoption is a separate, deliberately gated task.
"""
import bpy, bmesh, json, math
from mathutils import Vector
from pathlib import Path

OUT = Path(__file__).parent
PARTS = []
MAT = {}
WOOD = False

def material(name, color, grain=False):
    mat = bpy.data.materials.new(name)
    mat.use_nodes = True
    nodes = mat.node_tree.nodes
    shader = next(n for n in nodes if n.type == 'BSDF_PRINCIPLED')
    shader.inputs['Base Color'].default_value = (*color, 1)
    shader.inputs['Roughness'].default_value = .68
    if name == 'Chakra':
        coord=nodes.new('ShaderNodeTexCoord')
        cells=nodes.new('ShaderNodeTexVoronoi');cells.feature='DISTANCE_TO_EDGE';cells.inputs['Scale'].default_value=4.5
        ramp=nodes.new('ShaderNodeValToRGB');ramp.color_ramp.elements[0].position=.008
        ramp.color_ramp.elements[0].color=(.58,.29,.85,1)
        ramp.color_ramp.elements[1].position=.045;ramp.color_ramp.elements[1].color=(*color,1)
        mat.node_tree.links.new(coord.outputs['Generated'],cells.inputs['Vector'])
        mat.node_tree.links.new(cells.outputs['Distance'],ramp.inputs[0])
        mat.node_tree.links.new(ramp.outputs[0],shader.inputs['Base Color'])
    if grain:
        tex = nodes.new('ShaderNodeTexNoise')
        tex.inputs['Scale'].default_value = 2
        tex.inputs['Detail'].default_value = 2
        coord = nodes.new('ShaderNodeTexCoord')
        mapping = nodes.new('ShaderNodeVectorMath'); mapping.operation = 'MULTIPLY'
        mapping.inputs[1].default_value = (1.8, 1.8, .12)
        ramp = nodes.new('ShaderNodeValToRGB')
        ramp.color_ramp.elements[0].position = .25
        ramp.color_ramp.elements[0].color = (*(c*.55 for c in color), 1)
        ramp.color_ramp.elements[1].position = .72
        ramp.color_ramp.elements[1].color = (*(min(1,c*1.25) for c in color), 1)
        links = mat.node_tree.links
        links.new(coord.outputs['Position'] if 'Position' in coord.outputs else coord.outputs['Object'], mapping.inputs[0])
        links.new(mapping.outputs[0], tex.inputs['Vector'])
        links.new(tex.outputs['Fac'], ramp.inputs[0])
        links.new(ramp.outputs[0], shader.inputs['Base Color'])
    return mat

def attach(obj, name, bone, mat, region='body'):
    obj.name = name
    obj['bone'] = bone
    obj['region'] = region
    obj.data.materials.append(MAT[mat])
    PARTS.append(obj)
    return obj

def oval(name, center, radii, bone='chest', mat='base', segments=12, rings=8, region='body'):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=segments, ring_count=rings, location=center)
    ob = bpy.context.object
    ob.scale = radii
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    return attach(ob,name,bone,mat,region)

def limb(name, a, b, ra, rb, bone, mat='base', sides=10, region='body'):
    # Convex multi-ring surface gives limbs a designed muscle/plate taper, not a box.
    a,b = Vector(a),Vector(b)
    axis = (b-a).normalized()
    u = axis.cross(Vector((0,1,0)))
    if u.length < .1: u = axis.cross(Vector((1,0,0)))
    u.normalize(); v = axis.cross(u).normalized()
    verts=[]
    for t,m in ((0,.7),(.16,1),(.55,1),(.9,.83),(1,.62)):
        r = (ra+(rb-ra)*t)*m
        for i in range(sides):
            angle=2*math.pi*i/sides
            verts.append(a.lerp(b,t)+r*(math.cos(angle)*u+math.sin(angle)*v))
    faces=[]
    faces.append(tuple(reversed(range(sides))))
    for j in range(4):
        for i in range(sides): faces.append((j*sides+i,j*sides+(i+1)%sides,(j+1)*sides+(i+1)%sides,(j+1)*sides+i))
    faces.append(tuple(range(4*sides,5*sides)))
    return mesh(name,verts,faces,bone,mat,region)

def mesh(name,verts,faces,bone,mat,region='body'):
    data=bpy.data.meshes.new(name);data.from_pydata(verts,[],faces);data.update()
    ob=bpy.data.objects.new(name,data);bpy.context.collection.objects.link(ob)
    return attach(ob,name,bone,mat,region)

def plate(name, points, depth, bone='chest', mat='armor', region='body'):
    # Points lie on a sculpted surface, extruded backwards along Y.
    pts=[Vector(p) for p in points]; n=len(pts)
    center=sum(pts,Vector())/n;center.y-=.12
    verts=pts+[p+Vector((0,depth,0)) for p in pts]+[center]
    faces=[(n*2,i,(i+1)%n) for i in range(n)]
    faces += [tuple(reversed(range(n,n*2)))]
    faces += [(i,n+i,n+(i+1)%n,(i+1)%n) for i in range(n)]
    return mesh(name,verts,faces,bone,mat,region)

def stroke(name, points, radius, bone='chest', mat='edge', region='body'):
    for i,(a,b) in enumerate(zip(points,points[1:])):
        limb(name+str(i),a,b,radius,radius,bone,mat,6,region)

def fingers(s,wood):
    side='left' if s>0 else 'right'; bone='hand_'+side
    oval('Palm_'+side,(s*24,-1,32),(6.2,4.5,7),bone,'base' if wood else 'armor')
    # Actual separated volumes with a little curl; use one rigid hand bone for current combat.
    for i in range(4):
        x=s*(19.8+i*2.8);z=29-abs(i-1.4)*.6
        finger='finger_'+side+'_'+str(i)
        limb('Finger_'+side+str(i),(x,-2,z),(x,-2.6,z-4.2),1.4,1.05,finger,'base' if wood else 'armor',8)
        limb('Finger_tip_'+side+str(i),(x,-2.6,z-4.2),(x,-3.3,z-8),1.05,.8,finger+'_tip','base' if wood else 'armor',8)
    limb('Thumb_'+side,(s*18,-1,34),(s*16,-5,28),2,1.3,'thumb_'+side,'base' if wood else 'armor',8)

def wood_body():
    oval('Trunk',(0,2,78),(21,12,25),'chest')
    oval('Abdomen',(0,1,59),(15,9,19),'root')
    oval('Pelvis',(0,1,47),(17,10,11),'root')
    for s in (-1,1):
        side='left' if s>0 else 'right'
        limb('Pectoral_'+side,(s*3,-8,82),(s*16,-6,91),6.4,7,'chest','light',12)
        # Broad shoulder masses taper to clearly separated forearms.
        oval('Shoulder_'+side,(s*23,1,91),(8,9,10),'arm_'+side,'light')
        limb('Upper_arm_'+side,(s*23,1,88),(s*24,1,62),6.5,5.8,'arm_'+side)
        oval('Elbow_'+side,(s*24,1,62),(5.5,5.5,5.5),'forearm_'+side,'base')
        limb('Forearm_'+side,(s*24,1,61),(s*24,0,38),8,6,'forearm_'+side,'light')
        fingers(s,True)
        limb('Thigh_'+side,(s*10,1,49),(s*11,0,26),8,6.5,'leg_'+side)
        oval('Knee_'+side,(s*11,-3,27),(6,5,6),'shin_'+side,'light')
        limb('Shin_'+side,(s*11,1,24),(s*12,1,7),6,4.5,'shin_'+side)
        oval('Foot_'+side,(s*12,-4,5),(7,10,5),'shin_'+side,'light')
        # Broad carved grain grooves follow muscle flow, not repeated flat stripes.
        for j in range(3):
            stroke('Chest_grain_',[(s*(4+j*3),-13.4,91),(s*(7+j*3),-14,84),(s*(9+j*3),-12.5,78)],.22,'chest','dark')
            stroke('Forearm_grain_',[(s*(20+j*2.5),-6,58),(s*(19+j*2.8),-7,48),(s*(21+j*2.4),-5.5,40)],.21,'forearm_'+side,'dark')
        for j in range(4):
            oval('Abdominal_carving',(s*4.6,-8.5,55+j*6),(4.4,2.6,4),'chest' if j>1 else 'root','light')
    limb('Neck',(0,1,96),(0,1,111),7,6,'head','base')
    oval('Carved_cranium',(0,0,115),(10.5,8,12),'head','base',12,10)
    oval('Jaw',(0,-2,107),(8.5,6.5,5.7),'head','light')
    for s in (-1,1):
        plate('Cheek',[(s*2,-7.5,112),(s*8,-6,115),(s*7,-7,106),(s*3,-8.5,107)],1.8,'head','light')
        plate('Eye_socket',[(s*1.1,-7.4,117),(s*7,-6.8,118),(s*6.3,-7.9,114),(s*2,-8,114)],.5,'head','dark')
        stroke('Brow',[(s*.6,-7,119),(s*4,-8.4,119),(s*8,-6.5,118)],1.1,'head','light')
        stroke('Eye',[(s*2,-8.1,115.6),(s*5.9,-8.1,116.2)],.35,'head','eye')
        oval('Ear',(s*9,0,114),(2,2.8,4),'head','light')
        for j in range(3):
            # Ridge-like carved crown, not realistic human hair.
            limb('Crown_ridge',(s*(2+j*2),1,122),(s*(3+j*1.7),4+j*.4,127-j*.9),1.9,.55,'head','light',8)
    # Short stout carved nose; front face projects only 4.5 units beyond brow plane.
    plate('Short_nose',[(-2.2,-8,116),(2.2,-8,116),(2.2,-12,111),(-2.2,-12,111)],3,'head','light')
    stroke('Mouth',[(-4,-7.7,106),(0,-8.3,105.4),(4,-7.7,106)],.38,'head','dark')

def dragon():
    # Continuous coiling wooden dragon around the trunk, long rather than a block tube.
    pts=[]
    for i in range(61):
        t=i/60;angle=t*math.pi*3.8+.2
        pts.append(Vector((math.cos(angle)*(24-6*t),math.sin(angle)*13,98-61*t)))
    verts=[];faces=[];sides=12
    for i,a in enumerate(pts):
        tangent=(pts[min(i+1,len(pts)-1)]-pts[max(i-1,0)]).normalized()
        u=tangent.cross(Vector((0,0,1))).normalized();v=tangent.cross(u).normalized()
        for j in range(sides):
            angle=j*2*math.pi/sides;r=3.4-i*.035
            verts.append(a+r*(math.cos(angle)*u+math.sin(angle)*v))
        if i:
            for j in range(sides):faces.append(((i-1)*sides+j,(i-1)*sides+(j+1)%sides,i*sides+(j+1)%sides,i*sides+j))
    faces.extend([tuple(reversed(range(sides))),tuple(range((len(pts)-1)*sides,len(pts)*sides))])
    mesh('Continuous_wooden_dragon',verts,faces,'chest','dragon','dragon')
    for i,a in enumerate(pts[:-1]):
        if i%3==0:
            tip=a+Vector((math.cos(i/60*math.pi*3.8)*3,math.sin(i/60*math.pi*3.8)*3,4))
            limb('Dragon_spine',a,tip,1.5,.1,'chest','light',6,'dragon')
    oval('Dragon_skull',(23,-9,99),(5,7,4.5),'chest','dragon',12,8,'dragon')
    oval('Dragon_muzzle',(23,-15,96.5),(4,5,2.6),'chest','light',12,8,'dragon')
    oval('Dragon_jaw',(23,-13,92.8),(4,6,1.2),'chest','base',12,6,'dragon')
    for s in (-1,1):
        stroke('Dragon_horn',[(23+s*3,-6,102),(23+s*5,-3,108),(23+s*4,1,111)],.8,'chest','light','dragon')
        oval('Dragon_eye',(23+s*4.5,-10,100),(1,.5,.6),'chest','eye',8,6,'dragon')
        for j in range(3):
            limb('Dragon_tooth',(23+s*3,-11-j*2,95),(23+s*3,-11-j*2,93),.55,.05,'chest','light',6,'dragon')

def susanoo():
    oval('Chakra_torso',(0,0,80),(17,9,23),'chest','base')
    oval('Chakra_waist',(0,0,58),(12,7,13),'root','base')
    for s in (-1,1):
        side='left' if s>0 else 'right'
        plate('Breastplate',[(s*1,-9,96),(s*18,-6,95),(s*18,-9,82),(s*9,-11,77),(s*1,-10,84)],3,'chest')
        for j in range(4):
            plate('Chakra_rib',[(s*3,-8,79-j*4),(s*14,-6.5,80-j*4),(s*12,-8,77-j*4),(s*4,-9,76-j*4)],.8,'chest','edge')
        limb('Upper_arm',(s*24,0,91),(s*24,0,64),5.7,4,'arm_'+side,'base')
        oval('Elbow',(s*24,0,63),(4.7,4.7,5),'forearm_'+side,'base')
        limb('Forearm',(s*24,0,62),(s*24,0,39),5,6,'forearm_'+side,'armor')
        fingers(s,False)
        for j in range(3):
            x=s*24;z=98-j*5
            plate('Sloped_pauldron',[(x-s*7,-4,z),(x+s*6,-2,z-3),(x+s*7,-5,z-10),(x-s*5,-8,z-6)],8,'arm_'+side,'armor')
            stroke('Pauldron_rim',[(x-s*6,-4.2,z+.3),(x+s*6,-2.3,z-3),(x+s*7,-5.3,z-10)],.3,'arm_'+side)
        plate('Bracer_ridge',[(s*20,-5,60),(s*27,-6,60),(s*29,-6,41),(s*23,-7.3,37),(s*19,-5,45)],2,'forearm_'+side)
        limb('Thigh',(s*9,0,50),(s*10,0,27),6,4.3,'leg_'+side,'base')
        limb('Shin',(s*10,0,26),(s*11,0,7),4.6,3,'shin_'+side,'armor')
        oval('Foot',(s*11,-4,4),(5.4,8,4),'shin_'+side,'armor')
        plate('Kneecap',[(s*10,-7,32),(s*15,-5,27),(s*10,-7,21),(s*5,-5,27)],2,'shin_'+side)
        plate('Greave',[(s*7,-4.8,22),(s*14,-4.8,22),(s*15,-4.7,7),(s*10,-6,5),(s*7,-4.8,9)],1.4,'shin_'+side)
        for j in range(3):
            z=59-j*7
            for k in range(2):
                x=s*(3.5+k*9)
                plate('Skirt_lamella',[(x-s*4,-7-j, z),(x+s*4,-7-j,z),(x+s*5,-9-j,z-10),(x-s*5,-9-j,z-10)],1.6,'skirt_front','armor')
                plate('Rear_skirt',[(x-s*4,6+j,z),(x+s*4,6+j,z),(x+s*5,7+j,z-10),(x-s*5,7+j,z-10)],1.5,'root','armor')
    limb('Neck',(0,0,97),(0,0,111),5,5.3,'head','base')
    oval('Helmet_core',(0,0,115),(7.2,6.5,9.2),'head','armor')
    for s in (-1,1):
        plate('Face_cheek',[(s*.6,-7,116),(s*6,-6,119),(s*7,-5,110),(s*2,-8,108)],1,'head','armor')
        plate('Eye_socket',[(s*1,-7.5,117),(s*6,-7,119),(s*5,-7.5,115.5),(s*1.7,-8,115)],.5,'head','dark')
        stroke('Eye',[(s*2,-8.1,116.3),(s*5.5,-7.6,117.5)],.35,'head','eye')
        for j in range(3):
            plate('Temple_flare',[(s*5,-1,117-j*3),(s*(12-j),4,121-j*4),(s*(8-j),5,112-j*3)],1.1,'head','armor')
        limb('Horn',(s*4,0,121),(s*7,1,128),1.8,.1,'head','armor',8)
    plate('Tengu_beak',[(-1.6,-6.9,119),(1.6,-6.9,119),(.6,-15,111),(-.6,-15,111)],1.2,'head','edge')
    plate('Forehead_crest',[(-3,-5,120),(0,-6,128),(3,-5,120),(0,-7,118)],1.2,'head','edge')
    # Layered long pointed feather blades; each wing has two rigged sections.
    for s in (-1,1):
        side='left' if s>0 else 'right'; main='wing_'+side;tip='wing_tip_'+side
        limb('Wing_spar',(s*12,7,95),(s*45,9,119),3.3,1.7,main,'armor',10,'wing')
        limb('Wing_outer_spar',(s*45,9,119),(s*81,10,82),1.9,.8,tip,'armor',10,'wing')
        for row in range(3):
            for j in range(9):
                x=19+j*6;z=103+math.sin(j/8*math.pi)*12-row*11
                endx=x+15+row*2;endz=z-31-row*5-j*1.4
                bone=main if j<4 else tip
                plate('Wing_blade',[(s*(x-3),9+row*.9,z),(s*(x+3),9+row*.9,z+1),(s*endx,10+row*.9,endz),(s*(endx-5),10+row*.9,endz+4)],1.15,bone,'armor' if row%2==0 else 'base','wing')
                stroke('Feather_edge',[(s*(x+3),8.7+row*.9,z+1),(s*endx,9.7+row*.9,endz)],.24,bone,'edge','wing')

def bones():
    entries=[('root',None,(0,0,0)),('chest','root',(0,0,79)),('head','root',(0,0,105)),('skirt_front','root',(0,0,58))]
    for s in (-1,1):
        side='left' if s>0 else 'right'
        entries += [('arm_'+side,'chest',(s*24,0,91)),('forearm_'+side,'arm_'+side,(s*24,0,63)),('hand_'+side,'forearm_'+side,(s*24,0,38)),('leg_'+side,'root',(s*10,0,49)),('shin_'+side,'leg_'+side,(s*11,0,27)),('wing_'+side,'chest',(s*12,7,95)),('wing_tip_'+side,'wing_'+side,(s*45,9,119))]
        for i in range(4):
            x=s*(19.8+i*2.8);z=29-abs(i-1.4)*.6;n='finger_'+side+'_'+str(i)
            entries += [(n,'hand_'+side,(x,-2,z)),(n+'_tip',n,(x,-2.6,z-4.2))]
        entries += [('thumb_'+side,'hand_'+side,(s*18,-1,34))]
    return [{'name':n,'parent':p,'pivot':list(v)} for n,p,v in entries]

def rig_objects(defs):
    arm=bpy.data.armatures.new('Avatar_rig');ob=bpy.data.objects.new('Avatar_rig',arm);bpy.context.collection.objects.link(ob)
    bpy.context.view_layer.objects.active=ob;ob.select_set(True);bpy.ops.object.mode_set(mode='EDIT')
    for b in defs:
        eb=arm.edit_bones.new(b['name']);eb.head=b['pivot'];eb.tail=Vector(b['pivot'])+Vector((0,0,4))
        if b['parent']:eb.parent=arm.edit_bones[b['parent']]
    bpy.ops.object.mode_set(mode='OBJECT');ob.select_set(False)
    for part in PARTS:
        group=part.vertex_groups.new(name=part['bone']);group.add(list(range(len(part.data.vertices))),1,'REPLACE')
        mod=part.modifiers.new('Rigid_bone_binding','ARMATURE');mod.object=ob
    return ob

def bounds(objects):
    pts=[o.matrix_world@v.co for o in objects for v in o.data.vertices]
    return [[min(v[i] for v in pts) for i in range(3)],[max(v[i] for v in pts) for i in range(3)]]

def export(name,defs):
    for ob in PARTS:
        bm=bmesh.new();bm.from_mesh(ob.data);bmesh.ops.recalc_face_normals(bm,faces=bm.faces[:]);bm.to_mesh(ob.data);bm.free();ob.data.update()
    result={'schema':1,'coordinates':'blender_x_width_y_depth_z_up','units_per_height':128,'bones':defs,'parts':[],'body_bounds':bounds([o for o in PARTS if o['region']=='body']),'triangles':0,'attachments':{'pilot':[0,-13,112]} if WOOD else {},'nose_projection':4.5 if WOOD else 8}
    # Jointly unwrap all parts into one real non-overlapping 0..1 atlas.
    bpy.ops.object.select_all(action='DESELECT')
    for o in PARTS:o.select_set(True)
    bpy.context.view_layer.objects.active=PARTS[0]
    bpy.ops.object.mode_set(mode='EDIT');bpy.ops.mesh.select_all(action='SELECT')
    bpy.ops.uv.smart_project(angle_limit=math.radians(66),island_margin=.006,area_weight=.4)
    bpy.ops.object.mode_set(mode='OBJECT')
    for ob in PARTS:
        ob.data.calc_loop_triangles();uv=ob.data.uv_layers.active.data
        normals=ob.data.corner_normals
        part={'name':ob.name,'bone':ob['bone'],'region':ob['region'],'vertices':[]}
        for tri in ob.data.loop_triangles:
            for loopidx in tri.loops:
                p=ob.matrix_world@ob.data.vertices[ob.data.loops[loopidx].vertex_index].co
                n=normals[loopidx].vector
                part['vertices'].append([round(v,6) for v in (*p,*n,*uv[loopidx].uv)])
        result['triangles']+=len(ob.data.loop_triangles);result['parts'].append(part)
    (OUT/(name+'.mesh.json')).write_text(json.dumps(result,separators=(',',':')))
    return result

def bake_atlas(name):
    image=bpy.data.images.new(name+'_atlas',width=1024,height=1024,alpha=True)
    for mat in set(m for ob in PARTS for m in ob.data.materials):
        node=mat.node_tree.nodes.new('ShaderNodeTexImage');node.image=image
        mat.node_tree.nodes.active=node
    bpy.context.scene.render.engine='CYCLES';bpy.context.scene.cycles.samples=1
    bpy.context.scene.render.bake.use_pass_direct=False;bpy.context.scene.render.bake.use_pass_indirect=False
    bpy.context.scene.render.bake.use_pass_color=True;bpy.context.scene.render.bake.margin=3
    bpy.ops.object.select_all(action='DESELECT')
    for ob in PARTS:ob.select_set(True)
    bpy.context.view_layer.objects.active=PARTS[0]
    bpy.ops.object.bake(type='DIFFUSE')
    image.filepath_raw=str(OUT/(name+'_atlas.png'));image.file_format='PNG';image.save();image.pack()
    # Keep authoring materials in the blend; the exported map is a separate deliverable.

def scene(name):
    world=bpy.data.worlds.new('Studio');world.use_nodes=True
    world.node_tree.nodes.get('Background').inputs[0].default_value=(.18,.2,.26,1)
    world.node_tree.nodes.get('Background').inputs[1].default_value=.65
    bpy.context.scene.world=world
    for loc,power,size in [((-90,-120,180),140000,100),((110,-20,120),65000,90),((0,90,150),160000,80)]:
        bpy.ops.object.light_add(type='AREA',location=loc);l=bpy.context.object;l.data.energy=power;l.data.shape='DISK';l.data.size=size
        l.rotation_euler=(Vector((0,0,70))-l.location).to_track_quat('-Z','Y').to_euler()
    bpy.ops.object.camera_add(location=(180,-310,150));cam=bpy.context.object
    cam.rotation_euler=(Vector((0,0,65))-cam.location).to_track_quat('-Z','Y').to_euler();cam.data.type='ORTHO';cam.data.ortho_scale=210 if not WOOD else 163
    s=bpy.context.scene;s.camera=cam;s.render.engine='CYCLES';s.cycles.samples=12
    s.render.resolution_x=1100;s.render.resolution_y=1000;s.render.resolution_percentage=100
    s.render.image_settings.file_format='PNG';s.view_settings.view_transform='AgX'
    s.render.filepath=str(OUT/(name+'_front.png'))
    bpy.ops.wm.save_as_mainfile(filepath=str(OUT/(name+'.blend')))
    bpy.ops.render.render(write_still=True)
    for label,loc in [('side',(300,0,105)),('back',(160,300,130))]:
        cam.location=loc;cam.rotation_euler=(Vector((0,0,65))-cam.location).to_track_quat('-Z','Y').to_euler()
        s.render.filepath=str(OUT/(name+'_'+label+'.png'));bpy.ops.render.render(write_still=True)

for name in ('wood_human','susanoo_6'):
    bpy.ops.wm.read_factory_settings(use_empty=True);PARTS=[];WOOD=name=='wood_human'
    MAT={'base':material('Living_wood' if WOOD else 'Chakra',(.42,.27,.125) if WOOD else (.31,.095,.58),WOOD),
         'light':material('Carved_wood',(.56,.39,.2),WOOD),'dark':material('Recess',(.1,.06,.023) if WOOD else (.055,.018,.11)),
         'armor':material('Violet_armor',(.18,.055,.32)), 'edge':material('Lavender_rim',(.55,.3,.85)),
         'eye':material('Eyes',(.74,.65,.26) if WOOD else (.85,.65,1)), 'dragon':material('Dragon_wood',(.34,.23,.105),True)}
    if WOOD:wood_body();dragon()
    else:susanoo()
    defs=bones();rig_objects(defs)
    # Flush object matrices before reporting actual authored bounds.
    bpy.context.view_layer.update()
    data=export(name,defs)
    print('EXPORTED',name,data['triangles'],'triangles; body bounds',data['body_bounds'],flush=True)
    bake_atlas(name);scene(name)
