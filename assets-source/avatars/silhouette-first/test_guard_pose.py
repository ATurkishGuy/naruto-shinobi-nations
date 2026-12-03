"""Check the saved editable mesh, not hand-authored expected pose metadata."""
import bpy,pathlib,json
from mathutils import Vector
D=pathlib.Path(__file__).resolve().parent
bpy.ops.wm.open_mainfile(filepath=str(D/'susanoo_clay.blend'))
bpy.context.view_layer.update()
report={}
for side in ['left','right']:
 grip=bpy.data.objects['Sword grip '+side];blade=bpy.data.objects['Curved blade '+side]
 center=sum((grip.matrix_world@v.co for v in grip.data.vertices),Vector())/len(grip.data.vertices)
 # Sweep stores the final four vertices at the true blade tip.
 tip=sum((blade.matrix_world@v.co for v in list(blade.data.vertices)[-4:]),Vector())/4
 assert tip.z>center.z+1.8,(side,'Tip must point up',list(center),list(tip))
 assert tip.y<center.y-.4,(side,'Blade must point forward, not behind player')
 assert center.y<-.85,(side,'Hand must be held in front of the body')
 assert grip.parent.name=='sword_'+side and grip.parent.parent.name=='hand_'+side
 assert len([ob for ob in bpy.data.objects if ob.name.startswith('Finger '+side)])==3
 report[side]={'grip':list(center),'tip':list(tip)}
(D/'guard-pose-validation.json').write_text(json.dumps(report,indent=2))
print('GUARD_POSE_PASS: both blades face forward/up, hands raised in front, three wrapping fingers per grip')
