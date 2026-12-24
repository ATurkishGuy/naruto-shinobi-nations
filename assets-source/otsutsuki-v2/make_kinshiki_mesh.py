"""Kinshiki Ōtsutsuki as a smooth 3D mesh (user, 13-16 Dec 2026: "not blocks, curves, real 3D; the face looked like a
helmet"). Built in Blender from rounded primitives (ellipsoids, sphere chains, tori, rounded boxes) that are fused per
body part by a voxel remesh, smoothed and decimated; every face takes the colour of the primitive it came from (anime
flat colours). The eyes, the Byakugan veins, the lids and the mouth are thin tubes laid onto the skin by ray casts.

Units are Minecraft model pixels in the mod's own axes (x = his left, y up, -z his front). Each part belongs to one
GeckoLib bone of geo/entity/kinshiki_form.geo.json and is written in model space, so the game draws it under that
bone's matrix.

Run:  blender -b --factory-startup --python make_kinshiki_mesh.py -- <assets dir> <preview dir>
Writes <assets>/models/kinshiki/<part>.nsmesh (text: c r g b / v x y z / n x y z / f v n v n v n c, 0-based) and
preview renders <preview>/mesh_<view>.png."""
import math
import os
import sys

import bmesh
import bpy
from mathutils import Euler, Matrix, Vector
from mathutils.bvhtree import BVHTree

ARGS = sys.argv[sys.argv.index("--") + 1:] if "--" in sys.argv else []
ASSETS = ARGS[0] if ARGS else "."
PREVIEW = ARGS[1] if len(ARGS) > 1 else "."

SKIN = (0.92, 0.92, 0.94)
HAIR = (0.66, 0.71, 0.80)
HAIR_LIGHT = (0.76, 0.80, 0.88)
HORN = (0.94, 0.92, 0.88)
TUNIC = (0.89, 0.91, 0.94)
EDGE = (0.62, 0.68, 0.78)
TABARD = (0.42, 0.43, 0.37)
SASH = (0.58, 0.54, 0.47)
PANTS = (0.79, 0.78, 0.72)
DARK = (0.26, 0.27, 0.25)
WHITE = (0.99, 0.99, 1.0)
LINE = (0.17, 0.16, 0.2)
VEIN = (0.62, 0.6, 0.76)
DEEP = (0.66, 0.66, 0.72)


def V(x, y, z):
    """Mod axes -> Blender axes (a rotation, no mirror): front (-z) faces Blender +Y."""
    return Vector((x, -z, y))


def back(v):
    return (v.x, v.z, -v.y)


# ------------------------------------------------------------------ primitives (each remembers its colour)
class Part:
    def __init__(self, name, voxel, tris):
        self.name, self.voxel, self.tris = name, voxel, tris
        self.prims = []      # (object, colour or fn(x, y, z) -> colour)
        self.decals = []     # finished thin pieces, (object, colour)


def _obj(mesh_fn, name):
    bm = bmesh.new()
    mesh_fn(bm)
    me = bpy.data.meshes.new(name)
    bm.to_mesh(me)
    bm.free()
    ob = bpy.data.objects.new(name, me)
    bpy.context.scene.collection.objects.link(ob)
    return ob


def ell(part, c, r, color, rot=None, seg=24):
    """Ellipsoid at c with radii r (mod axes); rot: (x, y, z) degrees about the mod axes."""
    ob = _obj(lambda bm: bmesh.ops.create_uvsphere(bm, u_segments=seg, v_segments=seg // 2, radius=1), "e")
    ob.scale = (r[0], r[2], r[1])
    if rot:
        ob.rotation_euler = Euler((math.radians(rot[0]), math.radians(-rot[2]), math.radians(rot[1])), "XYZ")
    ob.location = V(*c)
    part.prims.append((ob, color))
    return ob


def chain(part, pts, color, flat=1.0, n=6):
    """Spheres along a polyline of (x, y, z, radius): remeshed into a smooth tapering limb. flat squashes along z."""
    for (a, b) in zip(pts, pts[1:]):
        for i in range(n + 1):
            t = i / n
            p = [a[k] + (b[k] - a[k]) * t for k in range(4)]
            ell(part, p[:3], (p[3], p[3], p[3] * flat), color, seg=16)


def torus(part, c, rx, rz, minor, color, ystretch=1.0):
    def make(bm):
        segs, rings = 48, 12
        verts = []
        for i in range(segs):
            a = 2 * math.pi * i / segs
            row = []
            for j in range(rings):
                b = 2 * math.pi * j / rings
                x = (rx + minor * math.cos(b)) * math.cos(a)
                z = (rz + minor * math.cos(b)) * math.sin(a)
                y = minor * math.sin(b) * ystretch
                row.append(bm.verts.new(V(x, y, z)))
            verts.append(row)
        for i in range(segs):
            for j in range(rings):
                bm.faces.new((verts[i][j], verts[(i + 1) % segs][j], verts[(i + 1) % segs][(j + 1) % rings], verts[i][(j + 1) % rings]))
    ob = _obj(make, "t")
    ob.location = V(*c)
    part.prims.append((ob, color))


def rbox(part, c, size, color, bevel=0.8):
    ob = _obj(lambda bm: bmesh.ops.create_cube(bm, size=1), "b")
    ob.scale = (size[0], size[2], size[1])
    ob.location = V(*c)
    bpy.context.view_layer.update()
    md = ob.modifiers.new("bev", "BEVEL")
    md.width, md.segments = bevel / max(size), 4
    part.prims.append((ob, color))


def cone(part, base, tip, r, color):
    b, t = Vector(base), Vector(tip)
    ob = _obj(lambda bm: bmesh.ops.create_cone(bm, cap_ends=True, segments=10, radius1=1, radius2=0.05, depth=1), "c")
    d = V(*t) - V(*b)
    ob.scale = (r, r, d.length)
    ob.rotation_euler = d.to_track_quat("Z", "Y").to_euler()
    ob.location = (V(*b) + V(*t)) / 2
    part.prims.append((ob, color))


def tube(part, pts, radius, color, lift=0.06):
    """A thin dark/coloured line drawn on the head: each (x, y) is projected onto the skin from the front."""
    surf = part.surface
    path = []
    for x, y in pts:
        hit, normal, _, _ = surf.ray_cast(V(x, y, -40), V(0, 0, 1))
        if hit is None:
            continue
        path.append(hit + normal * lift)
    if len(path) < 2:
        return
    cu = bpy.data.curves.new("tube", "CURVE")
    cu.dimensions = "3D"
    cu.bevel_depth = radius
    cu.bevel_resolution = 2
    sp = cu.splines.new("POLY")
    sp.points.add(len(path) - 1)
    for i, p in enumerate(path):
        sp.points[i].co = (p.x, p.y, p.z, 1)
    ob = bpy.data.objects.new("tube", cu)
    bpy.context.scene.collection.objects.link(ob)
    part.decals.append((ob, color))


def eye(part, x, y, w, h, slant, color, lift=0.02):
    """A flat almond (an ellipsoid squashed into the skin) at the surface point under (x, y), tilted by slant degrees."""
    hit, normal, _, _ = part.surface.ray_cast(V(x, y, -40), V(0, 0, 1) - V(0, 0, 0))
    if hit is None:
        return
    ob = _obj(lambda bm: bmesh.ops.create_uvsphere(bm, u_segments=20, v_segments=10, radius=1), "eye")
    ob.scale = (w, 0.18, h)
    ob.rotation_euler = Euler((0, math.radians(slant), 0), "XYZ")
    ob.location = hit + normal * lift
    part.decals.append((ob, color))


# ------------------------------------------------------------------ fusing a part
def fuse(part):
    deps = bpy.context.evaluated_depsgraph_get()
    trees = []
    for ob, color in part.prims:
        ev = ob.evaluated_get(deps)
        me = ev.to_mesh()
        bm = bmesh.new()
        bm.from_mesh(me)
        bm.transform(ob.matrix_world)
        trees.append((BVHTree.FromBMesh(bm), color))
        ev.to_mesh_clear()
        bm.free()
    # join copies of everything, voxel-remesh, smooth, decimate
    bm = bmesh.new()
    for ob, _ in part.prims:
        ev = ob.evaluated_get(deps)
        me = ev.to_mesh()
        tmp = me.copy()
        tmp.transform(ob.matrix_world)
        bm.from_mesh(tmp)
        bpy.data.meshes.remove(tmp)
        ev.to_mesh_clear()
    me = bpy.data.meshes.new(part.name)
    bm.to_mesh(me)
    bm.free()
    ob = bpy.data.objects.new(part.name, me)
    bpy.context.scene.collection.objects.link(ob)
    rm = ob.modifiers.new("remesh", "REMESH")
    rm.mode, rm.voxel_size = "VOXEL", part.voxel
    sm = ob.modifiers.new("smooth", "CORRECTIVE_SMOOTH")
    sm.factor, sm.iterations, sm.use_only_smooth = 0.6, 6, True
    dc = ob.modifiers.new("dec", "DECIMATE")
    deps = bpy.context.evaluated_depsgraph_get()
    n = len(ob.evaluated_get(deps).to_mesh().polygons)
    dc.ratio = min(1.0, part.tris / max(1, n * 2))
    deps = bpy.context.evaluated_depsgraph_get()
    final = bpy.data.meshes.new_from_object(ob.evaluated_get(deps))
    bpy.data.objects.remove(ob)
    for p, _ in part.prims:
        bpy.data.objects.remove(p)
    out = bpy.data.objects.new(part.name, final)
    bpy.context.scene.collection.objects.link(out)
    bm = bmesh.new()
    bm.from_mesh(final)
    bmesh.ops.triangulate(bm, faces=bm.faces)
    bm.to_mesh(final)
    bm.free()
    # each face: the colour of the nearest primitive
    colors = []
    for poly in final.polygons:
        c = poly.center
        best, col = 1e9, None
        for tree, color in trees:
            loc, _, _, dist = tree.find_nearest(c)
            if loc is not None and dist < best:
                best, col = dist, color
        x, y, z = back(c)
        colors.append(col(x, y, z) if callable(col) else col)
    part.mesh, part.colors = out, colors
    part.surface = BVHTree.FromObject(out, bpy.context.evaluated_depsgraph_get())


def finish(part):
    """Decals become part of the mesh with their own colours."""
    deps = bpy.context.evaluated_depsgraph_get()
    for ob, color in part.decals:
        me = bpy.data.meshes.new_from_object(ob.evaluated_get(deps))
        me.transform(ob.matrix_world)
        bm = bmesh.new()
        bm.from_mesh(me)
        bmesh.ops.triangulate(bm, faces=bm.faces)
        bm.to_mesh(me)
        bm.free()
        base = len(part.mesh.data.vertices)
        bm = bmesh.new()
        bm.from_mesh(part.mesh.data)
        bm.from_mesh(me)
        bm.to_mesh(part.mesh.data)
        bm.free()
        part.colors += [color] * len(me.polygons)
        bpy.data.objects.remove(ob)
        bpy.data.meshes.remove(me)


def export(part):
    me = part.mesh.data
    os.makedirs(os.path.join(ASSETS, "models", "kinshiki"), exist_ok=True)
    palette = sorted(set(part.colors))
    idx = {c: i for i, c in enumerate(palette)}
    lines = ["# %s: %d triangles" % (part.name, len(me.polygons))]
    lines += ["c %d %d %d" % tuple(round(v * 255) for v in c) for c in palette]
    lines += ["v %.3f %.3f %.3f" % back(v.co) for v in me.vertices]
    lines += ["n %.3f %.3f %.3f" % back(v.normal) for v in me.vertices]
    for poly, color in zip(me.polygons, part.colors):
        a, b, c = poly.vertices
        lines.append("f %d %d %d %d" % (a, b, c, idx[color]))
    with open(os.path.join(ASSETS, "models", "kinshiki", part.name + ".nsmesh"), "w") as f:
        f.write("\n".join(lines) + "\n")
    print(part.name, len(me.polygons), "tris")


# ------------------------------------------------------------------ Kinshiki
def head():
    p = Part("head", 0.16, 9000)

    def skull(x, y, z):   # hair over the crown and the back of the head, skin on the face
        return HAIR if y > 51.2 or z > 0.2 or (abs(x) > 3.9 and y > 44) else SKIN
    ell(p, (0, 47.6, -2.0), (4.5, 6.0, 4.9), skull)                  # the long skull
    ell(p, (0, 44.2, -3.6), (4.2, 3.4, 3.5), SKIN)                   # cheeks and jaw
    chain(p, [(-3.8, 49.7, -5.2, 0.7), (0, 49.9, -5.9, 0.95), (3.8, 49.7, -5.2, 0.7)], SKIN, flat=0.7)   # the heavy brow
    for s in (-1, 1):
        ell(p, (s * 2.9, 46.3, -5.4), (1.5, 1.2, 1.2), SKIN)          # cheekbones
        ell(p, (s * 4.6, 46.6, -2.4), (0.7, 1.5, 1.1), SKIN)          # ears
    chain(p, [(0, 49.2, -6.6, 0.55), (0, 47.2, -7.2, 0.75), (0, 45.6, -7.7, 0.95)], SKIN)   # the nose bridge
    ell(p, (0, 45.3, -7.6), (1.15, 0.85, 0.9), SKIN)                  # its broad tip
    for s in (-1, 1):
        ell(p, (s * 0.95, 45.2, -7.15), (0.75, 0.65, 0.7), SKIN)      # the wings
    # the beard: round over the jaw and chin, sideburns up to the temples
    ell(p, (0, 41.9, -4.3), (4.5, 2.9, 3.4), HAIR)
    ell(p, (0, 40.6, -5.4), (2.8, 2.0, 2.2), HAIR)
    for s in (-1, 1):
        chain(p, [(s * 4.15, 48.0, -2.6, 0.9), (s * 4.0, 45.0, -3.4, 1.1), (s * 3.5, 42.4, -4.2, 1.4)], HAIR)
        chain(p, [(s * 0.3, 44.7, -7.4, 0.42), (s * 1.8, 44.1, -7.15, 0.5), (s * 2.8, 42.8, -6.6, 0.5), (s * 3.1, 41.4, -5.9, 0.35)], HAIR_LIGHT)   # moustache
    # the hair: a cap, then short spikes all round the crown (a sunburst, swept up and back)
    ell(p, (0, 51.4, -1.4), (4.8, 2.4, 5.2), HAIR)
    ell(p, (0, 46.6, 1.6), (4.5, 4.4, 2.6), HAIR)
    for i in range(16):
        a = 2 * math.pi * i / 16
        bx, bz = 4.3 * math.sin(a), -1.4 - 4.6 * math.cos(a)
        up = 2.2 if math.cos(a) > 0.5 else 1.6
        cone(p, (bx * 0.85, 52.2, bz * 0.85 - 0.2), (bx * 1.25, 52.6 + up, bz * 1.18 - 0.4), 1.0, HAIR)
    for bx, bz in ((-2, -2.5), (0, -3), (2, -2.5), (-1.2, 0), (1.2, 0), (0, 2)):
        cone(p, (bx, 53, bz), (bx * 1.15, 55.4, bz * 1.1 + 0.6), 1.0, HAIR)
    # the horn: flat, rising from the left of the brow, curving up and out
    chain(p, [(2.3, 50.4, -5.6, 1.15), (2.7, 52.6, -5.7, 1.1), (3.2, 54.6, -5.4, 1.0), (3.9, 56.4, -4.8, 0.82),
              (4.7, 57.7, -4.0, 0.6), (5.4, 58.5, -3.2, 0.3)], HORN, flat=0.5, n=8)
    fuse(p)
    # the face drawn on: Byakugan eyes (white, no pupils, angry), lids, bags, swollen veins, the frown
    for s in (-1, 1):
        eye(p, s * 2.15, 47.55, 1.25, 0.5, s * -16, WHITE)
        tube(p, [(s * 3.55, 48.25), (s * 2.3, 48.1), (s * 1.0, 47.45)], 0.15, LINE)            # the heavy upper lid
        tube(p, [(s * 3.4, 47.35), (s * 2.2, 47.05), (s * 1.15, 47.15)], 0.07, LINE)           # the lower lid
        tube(p, [(s * 3.3, 46.75), (s * 2.2, 46.45), (s * 1.3, 46.65)], 0.11, DEEP)            # the bag under it
        for pts in (((s * 3.7, 48.0), (s * 4.25, 48.7), (s * 4.4, 49.4)),
                    ((s * 3.75, 47.5), (s * 4.35, 47.2), (s * 4.45, 46.5)),
                    ((s * 1.0, 47.75), (s * 0.75, 48.4), (s * 0.85, 48.9)),
                    ((s * 1.9, 46.5), (s * 2.25, 45.9))):
            tube(p, pts, 0.1, VEIN)
        tube(p, [(s * 1.55, 45.5), (s * 2.25, 44.6), (s * 2.5, 43.8)], 0.07, DEEP)            # nose-to-beard line
        tube(p, [(s * 0.55, 45.0), (s * 0.95, 44.9)], 0.13, LINE)                               # a nostril
    tube(p, [(-1.6, 42.85), (-0.7, 43.25), (0, 43.35), (0.7, 43.25), (1.6, 42.85)], 0.13, LINE)  # the frown
    finish(p)
    return p


def body():
    p = Part("body", 0.3, 7000)

    def torso(x, y, z):   # the dark overlayer front and back, cut in a V at the neck; the shirt everywhere else
        if abs(x) < 8.6 and y < 37.5 and (z > 3.2 or (z < -3.2 and y < 31 + abs(x) * 1.1)):
            return TABARD
        return TUNIC
    ell(p, (0, 31, 0), (10.6, 10.2, 7.6), torso)
    ell(p, (0, 22.5, -0.4), (10.0, 7.2, 7.4), torso)
    for s in (-1, 1):
        ell(p, (s * 8.6, 36.2, 0), (4.6, 4.0, 5.6), TUNIC)             # round shoulders
    torus(p, (0, 39.3, -1.2), 5.4, 5.4, 1.35, lambda x, y, z: EDGE if y > 41.6 else TUNIC, ystretch=2.4)   # the tall collar
    for s in (-1, 1):
        rbox(p, (0, 14.4, s * 7.2), (16.4, 8.0, 1.3), TABARD, 0.9)     # the overlayer's skirt, front and back
    for y, rx, rz in ((17.8, 10.3, 7.9), (19.75, 10.1, 7.75), (21.7, 9.9, 7.6)):
        torus(p, (0, y, -0.3), rx, rz, 1.05, SASH)                     # the rope sash, three turns
    ell(p, (-2.2, 17.6, -8.5), (1.3, 1.1, 0.9), SASH)                  # the knot and its hanging end
    chain(p, [(-2.2, 17, -8.6, 0.75), (-2.8, 13.6, -8.4, 0.6)], SASH)
    fuse(p)
    finish(p)
    return p


def arm(s, name):
    up = Part(name + "_arm", 0.28, 2200)
    chain(up, [(s * 12, 35.8, 0, 3.7), (s * 12.3, 26.8, 0, 3.35)], TUNIC)
    fuse(up)
    finish(up)
    fo = Part(name + "_forearm", 0.25, 3200)
    chain(fo, [(s * 12.3, 26.6, 0, 3.3), (s * 12.3, 19.8, -0.1, 3.15)], TUNIC)
    torus(fo, (s * 12.3, 18.7, -0.1), 2.7, 2.7, 1.0, DARK, ystretch=1.4)   # the cuff
    ell(fo, (s * 12.3, 15.3, -0.4), (2.9, 2.7, 3.0), SKIN)                 # the big fist
    for i in range(4):
        ell(fo, (s * 12.3 + (i - 1.5) * 1.25 * s, 13.8, -2.5), (0.8, 0.75, 0.85), SKIN, seg=12)   # knuckles
    ell(fo, (s * 12.3 - s * 2.6, 15.6, -1.6), (0.9, 1.4, 0.9), SKIN, seg=12)   # the thumb
    fuse(fo)
    finish(fo)
    return [up, fo]


def leg(s, name):
    th = Part(name + "_leg", 0.3, 2400)
    ell(th, (s * 5, 12.6, 0), (4.9, 6.3, 5.0), PANTS)
    fuse(th)
    finish(th)
    sh = Part(name + "_shin", 0.26, 3000)
    ell(sh, (s * 5, 5.4, -0.2), (4.6, 3.7, 4.6), PANTS)                  # the baggy trouser end
    torus(sh, (s * 5, 2.7, -0.3), 2.9, 2.9, 0.8, PANTS)
    rbox(sh, (s * 5, 1.15, -1.3), (6.2, 2.3, 8.8), DARK, 1.0)            # the flat shoe
    ell(sh, (s * 5, 1.9, -5.7), (2.3, 1.15, 1.3), DARK)                  # its turned-up toe
    fuse(sh)
    finish(sh)
    return [th, sh]


# ------------------------------------------------------------------ preview: anime toon shading with an outline
def preview(parts):
    sc = bpy.context.scene
    for eng in ("BLENDER_EEVEE_NEXT", "BLENDER_EEVEE", "BLENDER_WORKBENCH"):
        try:
            sc.render.engine = eng
            break
        except TypeError:
            pass
    sc.render.resolution_x, sc.render.resolution_y = 560, 900
    sc.view_settings.view_transform = "Standard"   # the colours as given, no filmic greying
    sc.render.film_transparent = False
    world = bpy.data.worlds.new("w")
    world.use_nodes = True
    bg = next(n for n in world.node_tree.nodes if n.type == "BACKGROUND")
    bg.inputs[0].default_value = (0.16, 0.17, 0.21, 1)
    sc.world = world
    toon = bpy.data.materials.new("toon")
    toon.use_nodes = True
    nt = toon.node_tree
    for n in list(nt.nodes):
        nt.nodes.remove(n)
    out = nt.nodes.new("ShaderNodeOutputMaterial")
    attr = nt.nodes.new("ShaderNodeAttribute")
    attr.attribute_name = "col"
    diff = nt.nodes.new("ShaderNodeBsdfDiffuse")
    try:
        s2r = nt.nodes.new("ShaderNodeShaderToRGB")
        ramp = nt.nodes.new("ShaderNodeValToRGB")
        ramp.color_ramp.interpolation = "CONSTANT"
        ramp.color_ramp.elements[0].color = (0.72, 0.72, 0.78, 1)
        ramp.color_ramp.elements[1].position = 0.25
        ramp.color_ramp.elements[1].color = (1, 1, 1, 1)
        mul = nt.nodes.new("ShaderNodeMix")
        mul.data_type, mul.blend_type = "RGBA", "MULTIPLY"
        mul.inputs["Factor"].default_value = 1
        emit = nt.nodes.new("ShaderNodeEmission")
        nt.links.new(diff.outputs[0], s2r.inputs[0])
        nt.links.new(s2r.outputs[0], ramp.inputs[0])
        nt.links.new(attr.outputs["Color"], mul.inputs[6])
        nt.links.new(ramp.outputs[0], mul.inputs[7])
        nt.links.new(mul.outputs[2], emit.inputs[0])
        nt.links.new(emit.outputs[0], out.inputs[0])
    except Exception:
        nt.links.new(attr.outputs["Color"], diff.inputs[0])
        nt.links.new(diff.outputs[0], out.inputs[0])
    ink = bpy.data.materials.new("ink")
    ink.use_backface_culling = True
    ink.diffuse_color = (0.08, 0.08, 0.1, 1)
    ink.use_nodes = True
    e = ink.node_tree.nodes.new("ShaderNodeEmission")
    e.inputs[0].default_value = (0.08, 0.08, 0.1, 1)
    ink.node_tree.links.new(e.outputs[0], next(n for n in ink.node_tree.nodes if n.type == "OUTPUT_MATERIAL").inputs[0])
    for part in parts:
        me = part.mesh.data
        ca = me.color_attributes.new("col", "FLOAT_COLOR", "CORNER")
        for poly, c in zip(me.polygons, part.colors):
            for li in poly.loop_indices:
                ca.data[li].color = (*c, 1)
        me.materials.append(toon)
        me.materials.append(ink)
        sol = part.mesh.modifiers.new("outline", "SOLIDIFY")
        sol.thickness, sol.offset, sol.use_flip_normals, sol.material_offset = 0.12, 1, True, 1
    sun = bpy.data.objects.new("sun", bpy.data.lights.new("sun", "SUN"))
    sun.rotation_euler = Euler((math.radians(50), 0, math.radians(-30)), "XYZ")
    sc.collection.objects.link(sun)
    cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
    cam.data.type, cam.data.ortho_scale = "ORTHO", 66
    sc.collection.objects.link(cam)
    sc.camera = cam
    target = V(0, 30, 0)
    for name, d in (("front", V(0, 0, -1)), ("three_quarter", V(0.7, 0.15, -0.7)), ("side", V(1, 0, 0)), ("back", V(0, 0, 1)),
                    ("face", V(0.25, 0.05, -1))):
        d = d - V(0, 0, 0)
        cam.data.ortho_scale = 18 if name == "face" else 66
        t = V(0, 47, -2) if name == "face" else target
        cam.location = t + d.normalized() * 120
        cam.rotation_euler = (t - cam.location).to_track_quat("-Z", "Y").to_euler()
        sc.render.filepath = os.path.join(PREVIEW, "mesh_%s.png" % name)
        bpy.ops.render.render(write_still=True)


def main():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    parts = [head(), body()] + arm(-1, "right") + arm(1, "left") + leg(-1, "right") + leg(1, "left")
    for part in parts:
        export(part)
    preview(parts)


main()
