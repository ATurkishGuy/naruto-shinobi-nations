"""Read saved Blender bytes and verify actual editable bindings/actions, not just JSON."""
import bpy, json
from pathlib import Path

ROOT=Path(__file__).parent
receipts=[]
for name in ('wood_human','susanoo_6'):
    bpy.ops.wm.open_mainfile(filepath=str(ROOT/(name+'.blend')))
    arm=bpy.data.objects['Avatar_rig']
    meshes=[ob for ob in bpy.data.objects if ob.type=='MESH']
    assert len(bpy.data.actions)==11,(name,'Missing actions')
    assert all(len(a.layers)>0 for a in bpy.data.actions)
    assert len(arm.data.bones)==36,(name,'Finger joints missing',len(arm.data.bones))
    for ob in meshes:
        assert any(m.type=='ARMATURE' and m.object==arm for m in ob.modifiers),ob.name
        assert ob.data.uv_layers.active is not None,ob.name
        for vertex in ob.data.vertices:
            assert len(vertex.groups)==1 and abs(vertex.groups[0].weight-1)<.0001,ob.name
            group=ob.vertex_groups[vertex.groups[0].group].name
            assert group in arm.data.bones,(ob.name,group)
    arm.animation_data.action=bpy.data.actions['left_punch'];bpy.context.scene.frame_set(7)
    assert arm.pose.bones['finger_left_0'].rotation_euler.x < -.8
    assert arm.pose.bones['finger_left_0_tip'].rotation_euler.x < -.8
    bpy.context.view_layer.update()
    graph=bpy.context.evaluated_depsgraph_get()
    def center(ob):
        from mathutils import Vector
        evaluated=ob.evaluated_get(graph)
        return sum((evaluated.matrix_world@v.co for v in evaluated.data.vertices),Vector())/len(evaluated.data.vertices)
    palm=center(bpy.data.objects['Palm_left'])
    fingertip=center(bpy.data.objects['Finger_tip_left0'])
    print('CONTACT_SPACING',name,(fingertip-palm).length,tuple(palm),tuple(fingertip),flush=True)
    assert (fingertip-palm).length < 8,(name,'Fingers still too extended in evaluated geometry')
    assert 70 < palm.z < 100,(name,'Punch is overshooting above shoulder height')
    assert any(image.packed_file for image in bpy.data.images if image.size[0]==1024),name
    receipts.append({'model':name,'mesh_objects':len(meshes),'bones':len(arm.data.bones),'actions':len(bpy.data.actions),'rigid_bindings':'verified','contact_fingers':'closed','packed_atlas':'present'})
print('BLEND_AUDIT_PASS',json.dumps(receipts),flush=True)
