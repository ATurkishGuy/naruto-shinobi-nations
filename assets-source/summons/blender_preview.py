"""Blender background render of a glow-weapon part list (json: [[from,to,paint],...], Blockbench px, 16 px = 1 block).
usage: blender -b --python render_parts.py -- parts.json out_prefix"""
import bpy, json, sys, math
from mathutils import Vector
argv = sys.argv[sys.argv.index("--") + 1:]
parts = json.load(open(argv[0]))
out = argv[1]
bpy.ops.wm.read_factory_settings(use_empty=True)
sc = bpy.context.scene
sc.render.engine = "BLENDER_EEVEE_NEXT" if "BLENDER_EEVEE_NEXT" in [e.identifier for e in bpy.types.RenderSettings.bl_rna.properties["engine"].enum_items] else "BLENDER_EEVEE"
sc.render.resolution_x, sc.render.resolution_y = 900, 900
sc.render.film_transparent = False
sc.view_settings.view_transform = "Standard"
COL = {"core": ((1.0, 0.9, 0.95), 1.6, 1.0), "neon": ((1.0, 0.1, 0.38), 1.2, 1.0), "deep": ((0.75, 0.02, 0.2), 1.0, 1.0),
       "halo": ((1.0, 0.15, 0.45), 1.0, 0.35), "skin": ((0.85, 0.82, 0.78), 0.0, 1.0), "cloth": ((0.75, 0.82, 0.9), 0.0, 1.0)}
mats = {}
for k, (c, s, a) in COL.items():
    m = bpy.data.materials.new(k); m.use_nodes = True
    nt = m.node_tree; nt.nodes.clear()
    o = nt.nodes.new("ShaderNodeOutputMaterial")
    if s > 0:
        e = nt.nodes.new("ShaderNodeEmission"); e.inputs[0].default_value = (*c, 1); e.inputs[1].default_value = s
        if a < 1:
            t = nt.nodes.new("ShaderNodeBsdfTransparent"); mx = nt.nodes.new("ShaderNodeMixShader"); mx.inputs[0].default_value = a
            nt.links.new(t.outputs[0], mx.inputs[1]); nt.links.new(e.outputs[0], mx.inputs[2]); nt.links.new(mx.outputs[0], o.inputs[0])
            try: m.surface_render_method = "BLENDED"
            except Exception: m.blend_method = "BLEND"
        else:
            nt.links.new(e.outputs[0], o.inputs[0])
    else:
        b = nt.nodes.new("ShaderNodeBsdfPrincipled"); b.inputs[0].default_value = (*c, 1); nt.links.new(b.outputs[0], o.inputs[0])
    mats[k] = m
S = 1 / 16
for i, (f, t, p) in enumerate(parts):
    bpy.ops.mesh.primitive_cube_add(size=1)
    ob = bpy.context.object
    # Blockbench x,y,z (y up, -z front) -> Blender x, -z, y
    ob.location = ((f[0] + t[0]) / 2 * S, -(f[2] + t[2]) / 2 * S, (f[1] + t[1]) / 2 * S)
    ob.scale = ((t[0] - f[0]) * S, (t[2] - f[2]) * S, (t[1] - f[1]) * S)
    ob.data.materials.append(mats[p])
for f, t, c in (((-14, -5, -2), (-6, 7, 2), (0.25, 0.35, 0.6)), ((-14, 7, -2), (-6, 19, 2), (0.3, 0.6, 0.7)), ((-14, 19, -4), (-6, 27, 4), (0.8, 0.65, 0.5))):
    bpy.ops.mesh.primitive_cube_add(size=1); ob = bpy.context.object
    ob.location = ((f[0] + t[0]) / 2 * S, -(f[2] + t[2]) / 2 * S, (f[1] + t[1]) / 2 * S); ob.scale = ((t[0] - f[0]) * S, (t[2] - f[2]) * S, (t[1] - f[1]) * S)
    mm = bpy.data.materials.new("fig"); mm.use_nodes = True; mm.node_tree.nodes["Principled BSDF"].inputs[0].default_value = (*c, 1); ob.data.materials.append(mm)
# a ground plane and the world: dusk, so the glow reads; a Steve-size box for scale
bpy.ops.mesh.primitive_plane_add(size=20, location=(0, 0, -6 * S))
g = bpy.data.materials.new("ground"); g.use_nodes = True; g.node_tree.nodes["Principled BSDF"].inputs[0].default_value = (0.18, 0.2, 0.16, 1)
bpy.context.object.data.materials.append(g)
w = bpy.data.worlds.new("w"); sc.world = w; w.use_nodes = True; w.node_tree.nodes["Background"].inputs[0].default_value = (0.05, 0.06, 0.1, 1); w.node_tree.nodes["Background"].inputs[1].default_value = 1.0
bpy.ops.object.light_add(type="SUN", location=(3, -3, 6)); bpy.context.object.data.energy = 1.5
lo = Vector((min(p[0][0] for p in parts), min(p[0][2] for p in parts), min(p[0][1] for p in parts))) * S
hi = Vector((max(p[1][0] for p in parts), max(p[1][2] for p in parts), max(p[1][1] for p in parts))) * S
cen = Vector(((lo.x + hi.x) / 2, -(lo.y + hi.y) / 2, (lo.z + hi.z) / 2)); size = max(hi - lo)
cam = bpy.data.cameras.new("c"); co = bpy.data.objects.new("c", cam); sc.collection.objects.link(co); sc.camera = co
cam.lens = 50
for name, d in (("iso", Vector((0.9, -1.4, 0.5))), ("front", Vector((0, -1, 0.05))), ("side", Vector((1, 0, 0.05)))):
    co.location = cen + d.normalized() * size * 2.4
    co.rotation_euler = (cen - co.location).to_track_quat("-Z", "Y").to_euler()
    sc.render.filepath = out + "_" + name + ".png"
    bpy.ops.render.render(write_still=True)
