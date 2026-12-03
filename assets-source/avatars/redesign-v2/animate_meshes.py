"""Author editable rigid-bone actions on the new Blender sources, not runtime clips.

The explicit Blender local XYZ convention is intentionally different from GeckoLib;
runtime conversion must be tested rather than silently renaming this file.
"""
import bpy, json, math
from pathlib import Path

OUT=Path(__file__).parent

def definition(wood):
    clips={}
    def clip(name,duration,keys,loop=False):
        clips[name]={'duration_ticks':duration,'loop':loop,'keys':keys}
    def pose(**parts):return {k.replace('__','_'):v for k,v in parts.items()}
    clip('idle',48,{'0':pose(chest=[-.7,0,0],arm_left=[1,0,-1],arm_right=[1,0,1]),
                    '24':pose(chest=[.7,0,0],arm_left=[-1,0,1],arm_right=[-1,0,-1]),
                    '48':pose(chest=[-.7,0,0],arm_left=[1,0,-1],arm_right=[1,0,1])},True)
    keys={}
    for t in range(0,25,3):
        f=math.sin(t/24*2*math.pi)
        keys[str(t)]=pose(leg_left=[21*f,0,0],leg_right=[-21*f,0,0],
            shin_left=[max(0,-f)*24,0,0],shin_right=[max(0,f)*24,0,0],
            arm_left=[-12*f,0,0],arm_right=[12*f,0,0],
            forearm_left=[-8,0,0],forearm_right=[-8,0,0],chest=[0,3*f,0])
    clip('walk',24,keys,True)
    for side,sgn in [('left',1),('right',-1)]:
        other='right' if side=='left' else 'left'
        clip(side+'_punch',12,{
            '0':{},'3':{'arm_'+side:[28,0,-8*sgn],'forearm_'+side:[-65,0,0],'chest':[0,-9*sgn,0]},
            '6':{'arm_'+side:[-82,0,6*sgn],'forearm_'+side:[-8,0,0],'chest':[0,9*sgn,0],'arm_'+other:[16,0,0]},
            '8':{'arm_'+side:[-78,0,4*sgn],'forearm_'+side:[-16,0,0],'chest':[0,6*sgn,0]},'12':{}})
    prep=pose(arm_left=[-145,0,-12],arm_right=[-145,0,12],forearm_left=[-35,0,0],forearm_right=[-35,0,0],chest=[-7,0,0])
    down=pose(arm_left=[-72,0,-6],arm_right=[-72,0,6],forearm_left=[-12,0,0],forearm_right=[-12,0,0],chest=[18,0,0])
    clip('dive_prepare',8,{'0':{},'4':prep,'8':prep})
    clip('dive',8,{'0':prep,'3':down,'8':down})
    clip('recover',16,{'0':down,'5':pose(chest=[12,0,0],leg_left=[-8,0,0],leg_right=[-8,0,0],shin_left=[16,0,0],shin_right=[16,0,0]),'16':{}})
    clip('jump',20,{'0':{},'5':pose(arm_left=[18,0,-7],arm_right=[18,0,7],leg_left=[-10,0,0],leg_right=[-10,0,0],shin_left=[20,0,0],shin_right=[20,0,0]),'20':{}})
    clip('wingbeat',24,{'0':pose(wing_left=[0,0,-12],wing_right=[0,0,12],wing_tip_left=[0,0,-6],wing_tip_right=[0,0,6]),
         '9':pose(wing_left=[0,0,25],wing_right=[0,0,-25],wing_tip_left=[0,0,10],wing_tip_right=[0,0,-10]),
         '14':pose(wing_left=[0,0,15],wing_right=[0,0,-15],wing_tip_left=[0,0,20],wing_tip_right=[0,0,-20]),
         '24':pose(wing_left=[0,0,-12],wing_right=[0,0,12],wing_tip_left=[0,0,-6],wing_tip_right=[0,0,6])},True)
    clip('glide',48,{'0':pose(wing_left=[0,0,3],wing_right=[0,0,-3]),'24':pose(wing_left=[0,0,6],wing_right=[0,0,-6]),'48':pose(wing_left=[0,0,3],wing_right=[0,0,-3])},True)
    clip('landing',8,{'0':{},'3':pose(chest=[8,0,0],leg_left=[-7,0,0],leg_right=[-7,0,0],shin_left=[14,0,0],shin_right=[14,0,0]),'8':{}})
    # Fists must close in contact poses; otherwise the rig reads as a palm strike.
    for side in ('left','right'):
        for time in ('3','6','8'):
            key=clips[side+'_punch']['keys'][time]
            for i in range(4):
                key['finger_'+side+'_'+str(i)]=[-82,0,0]
                key['finger_'+side+'_'+str(i)+'_tip']=[-90,0,0]
            key['thumb_'+side]=[-38,0,14 if side=='left' else -14]
    return {'schema':1,'coordinates':'blender_bone_local_xyz_degrees','fps':20,'clips':clips}

for name in ('wood_human','susanoo_6'):
    bpy.ops.wm.open_mainfile(filepath=str(OUT/(name+'.blend')))
    arm=bpy.data.objects['Avatar_rig'];arm.animation_data_create()
    data=definition(name=='wood_human')
    for label,clip in data['clips'].items():
        action=bpy.data.actions.new(label);action.use_fake_user=True;arm.animation_data.action=action
        for time,pose in clip['keys'].items():
            for bone in arm.pose.bones:
                bone.rotation_mode='XYZ';bone.rotation_euler=[math.radians(x) for x in pose.get(bone.name,[0,0,0])]
                bone.keyframe_insert(data_path='rotation_euler',frame=1+int(time),group=bone.name)
        # Linear key interpolation matches the explicit exported timing contract.
        for layer in action.layers:
            for strip in layer.strips:
                for channelbag in strip.channelbags:
                    for fcurve in channelbag.fcurves:
                        for key in fcurve.keyframe_points:key.interpolation='LINEAR'
    (OUT/(name+'.motion.json')).write_text(json.dumps(data,indent=2))
    arm.animation_data.action=bpy.data.actions['idle'];bpy.context.scene.frame_set(1)
    bpy.context.scene.render.fps=20
    bpy.ops.wm.save_as_mainfile(filepath=str(OUT/(name+'.blend')))
    arm.animation_data.action=bpy.data.actions['left_punch'];bpy.context.scene.frame_set(7)
    bpy.context.scene.render.filepath=str(OUT/(name+'_punch.png'))
    bpy.ops.render.render(write_still=True)
    print('MOTION_READY',name,len(data['clips']),flush=True)
