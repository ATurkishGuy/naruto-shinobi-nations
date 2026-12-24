"""Blender background preview of an art_to_geo model with its texture (glowing, as the game will draw it: full-bright).
usage: blender -b --python blender_preview_tex.py -- boxes.json texture.png out_prefix
boxes.json: [[[x0,x1,y0,y1,z0,z1], {face: [u,v,w,h]}, kind], ...] in model units (16 = 1 block), y up, -z front."""
import json
import sys

import bpy
from mathutils import Vector

argv = sys.argv[sys.argv.index("--") + 1:]
boxes, tex_path, out = json.load(open(argv[0])), argv[1], argv[2]
bpy.ops.wm.read_factory_settings(use_empty=True)
sc = bpy.context.scene
engines = [e.identifier for e in bpy.types.RenderSettings.bl_rna.properties["engine"].enum_items]
sc.render.engine = "BLENDER_EEVEE_NEXT" if "BLENDER_EEVEE_NEXT" in engines else "BLENDER_EEVEE"
sc.render.resolution_x, sc.render.resolution_y = 1000, 1000
sc.view_settings.view_transform = "Standard"
S = 1 / 16
img = bpy.data.images.load(tex_path)
T = img.size[0]


def material(name, alpha_blend, strength):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    nt = m.node_tree
    nt.nodes.clear()
    o = nt.nodes.new("ShaderNodeOutputMaterial")
    t = nt.nodes.new("ShaderNodeTexImage")
    t.image = img
    t.interpolation = "Closest"
    e = nt.nodes.new("ShaderNodeEmission")
    e.inputs[1].default_value = strength
    nt.links.new(t.outputs[0], e.inputs[0])
    tr = nt.nodes.new("ShaderNodeBsdfTransparent")
    mx = nt.nodes.new("ShaderNodeMixShader")
    nt.links.new(t.outputs[1], mx.inputs[0])
    nt.links.new(tr.outputs[0], mx.inputs[1])
    nt.links.new(e.outputs[0], mx.inputs[2])
    nt.links.new(mx.outputs[0], o.inputs[0])
    try:
        m.surface_render_method = "BLENDED" if alpha_blend else "DITHERED"
    except Exception:
        m.blend_method = "BLEND" if alpha_blend else "CLIP"
    return m


mats = {"core": material("core", False, 1.15), "halo": material("halo", True, 1.0)}
verts, faces, uvs, mids = [], [], [], []
# face: corner order (as seen from outside, counter-clockwise from bottom-left) in (x, y, z) model coords
CORNERS = {
    "north": lambda a, b, c, d, e, f: [(a, c, e), (b, c, e), (b, d, e), (a, d, e)],
    "south": lambda a, b, c, d, e, f: [(b, c, f), (a, c, f), (a, d, f), (b, d, f)],
    "west": lambda a, b, c, d, e, f: [(a, c, f), (a, c, e), (a, d, e), (a, d, f)],
    "east": lambda a, b, c, d, e, f: [(b, c, e), (b, c, f), (b, d, f), (b, d, e)],
    "up": lambda a, b, c, d, e, f: [(a, d, e), (b, d, e), (b, d, f), (a, d, f)],
    "down": lambda a, b, c, d, e, f: [(a, c, f), (b, c, f), (b, c, e), (a, c, e)],
}
for (x0, x1, y0, y1, z0, z1), fuv, kind in boxes:
    for face, (u, v, w, h) in fuv.items():
        idx = len(verts)
        for x, y, z in CORNERS[face](x0, x1, y0, y1, z0, z1):
            verts.append((x * S, z * S, y * S))   # model -z front -> Blender -y front
        faces.append((idx, idx + 1, idx + 2, idx + 3))
        u0, u1, vt, vb = u / T, (u + w) / T, 1 - v / T, 1 - (v + h) / T
        uvs.append([(u0, vb), (u1, vb), (u1, vt), (u0, vt)])
        mids.append(0 if kind == "core" else 1)
mesh = bpy.data.meshes.new("weapon")
mesh.from_pydata(verts, [], faces)
layer = mesh.uv_layers.new()
for poly, quad in zip(mesh.polygons, uvs):
    for li, uv in zip(poly.loop_indices, quad):
        layer.data[li].uv = uv
mesh.materials.append(mats["core"])
mesh.materials.append(mats["halo"])
for poly, mi in zip(mesh.polygons, mids):
    poly.material_index = mi
ob = bpy.data.objects.new("weapon", mesh)
sc.collection.objects.link(ob)

w = bpy.data.worlds.new("w")
sc.world = w
w.use_nodes = True
w.node_tree.nodes["Background"].inputs[0].default_value = (0.04, 0.05, 0.09, 1)
lo = Vector([min(v[i] for v in verts) for i in range(3)])
hi = Vector([max(v[i] for v in verts) for i in range(3)])
cen, size = (lo + hi) / 2, max(hi - lo)
cam = bpy.data.cameras.new("c")
co = bpy.data.objects.new("c", cam)
sc.collection.objects.link(co)
sc.camera = co
for name, d in (("iso", Vector((0.8, -1.3, 0.35))), ("front", Vector((0, -1, 0.02))), ("edge", Vector((1, 0, 0.02))), ("back", Vector((-0.8, 1.3, 0.35)))):
    co.location = cen + d.normalized() * size * 2.0
    co.rotation_euler = (cen - co.location).to_track_quat("-Z", "Y").to_euler()
    sc.render.filepath = out + "_" + name + ".png"
    bpy.ops.render.render(write_still=True)
