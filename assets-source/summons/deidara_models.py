"""Deidara's clay, as 3D models built in Blockbench (18 Nov 2026): the great clay owl he rides ("clay_owl", wings in two
parts, ear tufts, tail fan), the blast his clay goes off in ("clay_blast": three turned shells flaring out and gone in
0.6 s), and the C1 clay bird (Itachi's crow model in white clay). Textures from Blockbench (clay_owl.png, clay_blast.png;
the bird's is the crow's, recoloured here). 19 Nov 2026: the C2 clay dragon (a mount, and small as its spat
bombs) and the C4 giant clay double (also the clay clone), box UV packed and painted here.  Run from the project root:  python assets-source/summons/deidara_models.py"""
import json
import os
import shutil
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from bb_geckolib import ROOT, geo, keys, turns, write  # noqa: E402

OWL_BONES = [("body", None, (0, 10, 0)), ("head", "body", (0, 16, -6)), ("tail", "body", (0, 10, 8)),
             ("left_wing", "body", (6, 15, 0)), ("left_wing_tip", "left_wing", (22, 15, 0)),
             ("right_wing", "body", (-6, 15, 0)), ("right_wing_tip", "right_wing", (-22, 15, 0)), ("legs", "body", (0, 6, 0))]
OWL_CUBES = [("body", (-6, 6, -7), (6, 17, 8), (0, 0), None, None),
             ("body", (-5, 5, -8), (5, 13, -4), (41, 61), None, None),
             ("head", (-5, 14, -14), (5, 22, -5), (63, 27), None, None),
             ("head", (-1, 16, -16), (1, 19, -14), (106, 61), None, None),
             ("head", (2, 22, -12), (4, 26, -10), (88, 61), (3, 22, -11), (0, 0, -20)),
             ("head", (-4, 22, -12), (-2, 26, -10), (97, 61), (-3, 22, -11), (0, 0, 20)),
             ("tail", (-5, 9, 8), (5, 11, 18), (0, 61), (0, 10, 8), (-15, 0, 0)),
             ("left_wing", (6, 13, -6), (22, 16, 9), (55, 0), None, None),
             ("left_wing_tip", (22, 13.5, -4), (36, 15.5, 8), (0, 46), None, None),
             ("right_wing", (-22, 13, -6), (-6, 16, 9), (0, 27), None, None),
             ("right_wing_tip", (-36, 13.5, -4), (-22, 15.5, 8), (53, 46), None, None),
             ("legs", (2, 0, -2), (4, 6, 0), (70, 61), None, None),
             ("legs", (-4, 0, -2), (-2, 6, 0), (79, 61), None, None)]
C3_BONES = [("statue", None, (0, 0, 0)), ("head", "statue", (0, 24, 0)), ("left_arm", "statue", (9, 22, 0)),
            ("right_arm", "statue", (-9, 22, 0))]
C3_CUBES = [("statue", (-9, 6, -7), (9, 24, 7), (0, 0), None, None),
            ("statue", (-7, 0, -6), (7, 6, 6), (0, 33), None, None),
            ("head", (-7, 24, -7), (7, 36, 7), (65, 0), None, None),
            ("head", (-2, 36, -2), (2, 40, 2), (99, 33), None, None),
            ("left_arm", (9, 12, -3), (14, 23, 3), (53, 33), (9, 22, 0), (0, 0, 15)),
            ("right_arm", (-14, 12, -3), (-9, 23, 3), (76, 33), (-9, 22, 0), (0, 0, -15))]
BLAST_BONES = [("blast", None, (0, 8, 0)), ("core", "blast", (0, 8, 0)), ("ring", "blast", (0, 8, 0), (45, 0, 45)),
               ("outer", "blast", (0, 8, 0), (0, 45, 0))]
BLAST_CUBES = [("core", (-4, 4, -4), (4, 12, 4), (0, 58), None, None),
               ("ring", (-6, 2, -6), (6, 14, 6), (0, 33), None, None),
               ("outer", (-8, 0, -8), (8, 16, 8), (0, 0), None, None)]


def owl_animation():
    c = lambda a, b: {0.0: a, 0.5: b, 1.0: a}
    bones = {"left_wing": {"rotation": turns(c([0, 0, -25], [0, 0, 20]))},
             "left_wing_tip": {"rotation": turns(c([0, 0, -15], [0, 0, 15]))},
             "right_wing": {"rotation": turns(c([0, 0, 25], [0, 0, -20]))},
             "right_wing_tip": {"rotation": turns(c([0, 0, 15], [0, 0, -15]))},
             "body": {"position": keys(c([0, 0, 0], [0, -1.5, 0]))},
             "head": {"rotation": turns(c([0, -8, 0], [5, 8, 0]))},
             "tail": {"rotation": turns(c([-5, 0, 0], [8, 0, 0]))}}
    return {"animation.clay_owl.fly": {"loop": True, "animation_length": 1.0, "bones": bones}}


def blast_animation():
    lin = lambda frames: keys(frames, "linear")
    bones = {"core": {"scale": lin({0.0: [0.2] * 3, 0.15: [1.4] * 3, 0.6: [0.1] * 3})},
             "ring": {"scale": lin({0.0: [0.2] * 3, 0.25: [1.8] * 3, 0.6: [0.05] * 3}),
                      "rotation": turns({0.0: [0, 0, 0], 0.6: [0, 120, 0]}, "linear")},
             "outer": {"scale": lin({0.0: [0.3] * 3, 0.35: [2.4] * 3, 0.6: [0.05] * 3}),
                       "rotation": turns({0.0: [0, 0, 0], 0.6: [90, 0, -90]}, "linear")}}
    return {"animation.clay_blast.burst": {"loop": "hold_on_last_frame", "animation_length": 0.6, "bones": bones}}


def c3_animation():
    c = lambda a, b: {0.0: a, 0.4: b, 0.8: a}
    bones = {"left_arm": {"rotation": turns(c([0, 0, -10], [0, 0, -40]))},
             "right_arm": {"rotation": turns(c([0, 0, 10], [0, 0, 40]))},
             "statue": {"rotation": turns({0.0: [0, 0, 0], 0.8: [0, 90, 0]}, "linear")}}
    return {"animation.clay_c3.fall": {"loop": True, "animation_length": 0.8, "bones": bones}}


def clay_bird():
    """C1: the crow's shape and flap, in white clay."""
    entity = os.path.join(ROOT, "geo", "entity")
    crow = json.load(open(os.path.join(entity, "itachi_crow.geo.json"), encoding="utf-8"))
    crow["minecraft:geometry"][0]["description"]["identifier"] = "geometry.clay_bird"
    flap = json.load(open(os.path.join(ROOT, "animations", "entity", "itachi_crow.animation.json"), encoding="utf-8"))
    write("clay_bird", crow, {"animation.clay_bird.fly": flap["animations"]["animation.itachi_crow.fly"]})
    rgba = np.asarray(Image.open(os.path.join(HERE, "itachi_crow.png")).convert("RGBA")).astype(np.float32)
    light = rgba[..., :3].mean(axis=2, keepdims=True)                       # the crow's shading, kept
    clay = np.array([236, 230, 216], np.float32) * (0.82 + light / 255.0 * 2.2)
    red = (rgba[..., 0] > 150) & (rgba[..., 1] < 80)                        # the crow's red eye: a dark clay eye
    clay[red] = [70, 64, 58]
    out = np.dstack([np.clip(clay, 0, 255), rgba[..., 3:]]).astype(np.uint8)
    Image.fromarray(out, "RGBA").save(os.path.join(ROOT, "textures", "entity", "clay_bird.png"))


# ---------------------------------------------------------------- C2 dragon and C4 giant (19 Nov 2026)
# cubes: (bone, from, to, origin or None, rotation or None, paint) - their box UV is packed and painted below
DRAGON_BONES = [("body", None, (0, 13, 0)), ("neck", "body", (0, 14, -10)), ("head", "neck", (0, 16, -20)),
                ("jaw", "head", (0, 13, -28)), ("tail1", "body", (0, 13, 12)), ("tail2", "tail1", (0, 13, 24)),
                ("tail3", "tail2", (0, 13, 36)), ("left_wing", "body", (6, 17, -4)), ("left_wing_tip", "left_wing", (26, 17, -4)),
                ("right_wing", "body", (-6, 17, -4)), ("right_wing_tip", "right_wing", (-26, 17, -4)), ("legs", "body", (0, 8, 0))]
DRAGON_CUBES = [("body", (-6, 8, -10), (6, 18, 12), None, None, "clay"),
                ("body", (-5, 7, -8), (5, 8, 10), None, None, "belly"),
                ("body", (-1, 18, -8), (1, 21, -5), None, None, "spike"),
                ("body", (-1, 18, -1), (1, 21, 2), None, None, "spike"),
                ("body", (-1, 18, 6), (1, 20, 9), None, None, "spike"),
                ("neck", (-3.5, 12, -20), (3.5, 19, -9), None, None, "clay"),
                ("neck", (-0.5, 19, -17), (0.5, 21, -13), None, None, "spike"),
                ("head", (-4.5, 13, -29), (4.5, 21, -20), None, None, "head"),
                ("head", (-3, 13, -37), (3, 18, -29), None, None, "snout"),
                ("head", (2, 19, -22), (3.5, 25, -20), (2.75, 20, -21), (-35, 0, 10), "spike"),
                ("head", (-3.5, 19, -22), (-2, 25, -20), (-2.75, 20, -21), (-35, 0, -10), "spike"),
                ("jaw", (-2.5, 10.5, -36), (2.5, 13, -28), None, None, "jaw"),
                ("tail1", (-4, 10, 12), (4, 16, 24), None, None, "clay"),
                ("tail2", (-2.5, 11, 24), (2.5, 15, 36), None, None, "clay"),
                ("tail3", (-1.5, 12, 36), (1.5, 14, 46), None, None, "clay"),
                ("tail3", (-4, 12.5, 44), (4, 13.5, 50), None, None, "wing"),
                ("left_wing", (6, 16, -5), (26, 18, -3), None, None, "clay"),
                ("left_wing", (6, 16.5, -3), (26, 17.5, 10), None, None, "wing"),
                ("left_wing_tip", (26, 16.25, -5), (46, 17.75, -3.5), None, None, "clay"),
                ("left_wing_tip", (26, 16.5, -3.5), (46, 17.5, 6), None, None, "wing"),
                ("right_wing", (-26, 16, -5), (-6, 18, -3), None, None, "clay"),
                ("right_wing", (-26, 16.5, -3), (-6, 17.5, 10), None, None, "wing"),
                ("right_wing_tip", (-46, 16.25, -5), (-26, 17.75, -3.5), None, None, "clay"),
                ("right_wing_tip", (-46, 16.5, -3.5), (-26, 17.5, 6), None, None, "wing"),
                ("legs", (3, 3, -9), (6, 8, -5), None, None, "leg"),
                ("legs", (-6, 3, -9), (-3, 8, -5), None, None, "leg"),
                ("legs", (3, 2, 6), (6.5, 8, 10), None, None, "leg"),
                ("legs", (-6.5, 2, 6), (-3, 8, 10), None, None, "leg")]
C4_BONES = [("body", None, (0, 12, 0)), ("head", "body", (0, 24, 0)), ("left_arm", "body", (5, 22, 0)),
            ("right_arm", "body", (-5, 22, 0)), ("left_leg", "body", (2, 12, 0)), ("right_leg", "body", (-2, 12, 0))]
C4_CUBES = [("body", (-4, 12, -2), (4, 24, 2), None, None, "cloak"),
            ("head", (-4, 24, -4), (4, 32, 4), None, None, "face"),
            ("head", (-2, 31, 1), (2, 35, 5), None, None, "clay"),
            ("head", (-4.5, 25, -4.5), (-0.5, 32, 4.5), None, None, "hair"),
            ("left_arm", (4, 12, -2), (8, 24, 2), None, None, "arm"),
            ("right_arm", (-8, 12, -2), (-4, 24, 2), None, None, "arm"),
            ("left_leg", (0, 0, -2), (4, 12, 2), None, None, "clay"),
            ("right_leg", (-4, 0, -2), (0, 12, 2), None, None, "clay")]


def pack(cubes, width):
    """Box UV for every cube, shelf-packed: [(cube, (u, v), (dx, dy, dz))] and the texture height."""
    out, x, y, row = [], 0, 0, 0
    for cube in cubes:
        f, t = cube[1], cube[2]
        dx, dy, dz = (max(1, int(np.ceil(t[i] - f[i] - 1e-6))) for i in range(3))
        w, h = 2 * (dx + dz), dz + dy
        if x + w > width:
            x, y, row = 0, y + row + 1, 0
        out.append((cube, (x, y), (dx, dy, dz)))
        x, row = x + w + 1, max(row, h)
    height = 1 << int(np.ceil(np.log2(y + row + 1)))
    return out, height


def paint(packed, width, height, seed):
    """Clay: warm white, lighter on top, darker beneath, seams on every edge; eyes, mouths and the dragon's belly."""
    rng = np.random.default_rng(seed)
    img = np.zeros((height, width, 4), np.float32)
    base = np.array([236, 230, 216], np.float32)
    for cube, (u, v), (dx, dy, dz) in packed:
        kind = cube[5]
        tone = {"belly": 0.9, "wing": 0.97, "spike": 0.82, "leg": 0.9, "cloak": 0.96, "hair": 1.02}.get(kind, 1.0)
        faces = {"top": (u + dz, v, dx, dz, 1.1), "bottom": (u + dz + dx, v, dx, dz, 0.72),
                 "west": (u, v + dz, dz, dy, 0.92), "north": (u + dz, v + dz, dx, dy, 1.0),
                 "east": (u + dz + dx, v + dz, dz, dy, 0.92), "south": (u + 2 * dz + dx, v + dz, dx, dy, 0.88)}
        for name, (x0, y0, w, h, light) in faces.items():
            for j in range(h):
                grad = 1.04 - 0.1 * j / max(1, h - 1) if name not in ("top", "bottom") else 1.0
                for i in range(w):
                    c = base * tone * light * grad + rng.normal(0, 4.0)
                    if i in (0, w - 1) or j in (0, h - 1):
                        c = c * 0.86                                            # the seam between faces
                    img[y0 + j, x0 + i, :3] = c
                    img[y0 + j, x0 + i, 3] = 255
            if kind == "belly" and name == "bottom":
                for j in range(0, h, 2):
                    img[y0 + j, x0:x0 + w, :3] *= 0.85                          # ridged belly plates
            if kind == "wing" and name in ("top", "bottom"):
                for i in range(2, w, 4):
                    img[y0:y0 + h, x0 + i, :3] *= 0.8                           # wing ribs
        if kind == "head":                                                      # eyes on both sides, near the front
            for fx in (u, u + dz + dx):
                ex = fx + dz - 3 if fx == u else fx + 1
                img[v + dz + 2:v + dz + 4, ex:ex + 2, :3] = [40, 36, 34]
        if kind == "snout":                                                     # nostrils
            img[v + dz + 1, u + dz + 1, :3] = [60, 54, 50]
            img[v + dz + 1, u + dz + dx - 2, :3] = [60, 54, 50]
        if kind == "jaw":                                                       # teeth along the mouth
            for i in range(0, dx, 2):
                img[v + dz, u + dz + i, :3] = [252, 250, 244]
        if kind == "face":                                                      # C4: eyes and a grin on its front
            img[v + dz + 3:v + dz + 5, u + dz + 1:u + dz + 3, :3] = [40, 36, 34]
            img[v + dz + 3:v + dz + 5, u + dz + dx - 3:u + dz + dx - 1, :3] = [40, 36, 34]
            img[v + dz + 6, u + dz + 2:u + dz + dx - 2, :3] = [120, 40, 46]
        if kind == "arm":                                                       # the mouth in each palm
            img[v + 1:v + dz - 1, u + dz + dx + 1:u + dz + 2 * dx - 1, :3] = [150, 40, 50]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA")


def textured(name, bones, cubes, width, bounds, seed):
    packed, height = pack(cubes, width)
    rows = [(c[0], c[1], c[2], uv, c[3], c[4]) for c, uv, _ in packed]
    paint(packed, width, height, seed).save(os.path.join(ROOT, "textures", "entity", name + ".png"))
    return geo(name, width, height, bones, rows, bounds)


def dragon_animation():
    c = lambda a, b: {0.0: a, 0.8: b, 1.6: a}
    bones = {"left_wing": {"rotation": turns(c([0, 0, -30], [0, 0, 22]))},
             "left_wing_tip": {"rotation": turns(c([0, 0, -18], [0, 0, 20]))},
             "right_wing": {"rotation": turns(c([0, 0, 30], [0, 0, -22]))},
             "right_wing_tip": {"rotation": turns(c([0, 0, 18], [0, 0, -20]))},
             "body": {"position": keys(c([0, 0, 0], [0, -2, 0]))},
             "neck": {"rotation": turns(c([-4, 0, 0], [6, 0, 0]))},
             "jaw": {"rotation": turns({0.0: [0, 0, 0], 0.6: [18, 0, 0], 1.0: [0, 0, 0], 1.6: [0, 0, 0]})},
             "tail1": {"rotation": turns(c([0, -10, 0], [0, 10, 0]))},
             "tail2": {"rotation": turns(c([0, -14, 0], [0, 14, 0]))},
             "tail3": {"rotation": turns(c([0, -18, 0], [0, 18, 0]))}}
    return {"animation.clay_dragon.fly": {"loop": True, "animation_length": 1.6, "bones": bones}}


def c4_animation():
    swell = {"left_arm": {"rotation": turns({0.0: [0, 0, 0], 1.6: [0, 0, -110]})},
             "right_arm": {"rotation": turns({0.0: [0, 0, 0], 1.6: [0, 0, 110]})},
             "head": {"rotation": turns({0.0: [0, 0, 0], 1.6: [-25, 0, 0]})},
             "body": {"scale": keys({0.0: [0.6] * 3, 1.0: [1.0] * 3, 2.0: [1.35, 1.2, 1.35]})}}
    s = lambda a, b: {0.0: a, 0.25: b, 0.5: a}
    run = {"left_leg": {"rotation": turns(s([40, 0, 0], [-40, 0, 0]))},
           "right_leg": {"rotation": turns(s([-40, 0, 0], [40, 0, 0]))},
           "left_arm": {"rotation": turns(s([-35, 0, 0], [35, 0, 0]))},
           "right_arm": {"rotation": turns(s([35, 0, 0], [-35, 0, 0]))},
           "body": {"position": keys({0.0: [0, 0, 0], 0.125: [0, 1, 0], 0.25: [0, 0, 0], 0.375: [0, 1, 0], 0.5: [0, 0, 0]})}}
    return {"animation.clay_c4.swell": {"loop": "hold_on_last_frame", "animation_length": 2.0, "bones": swell},
            "animation.clay_c4.run": {"loop": True, "animation_length": 0.5, "bones": run}}


def main():
    write("clay_owl", geo("clay_owl", 128, 128, OWL_BONES, OWL_CUBES, (5, 2)), owl_animation())
    write("clay_blast", geo("clay_blast", 128, 128, BLAST_BONES, BLAST_CUBES, (3, 3)), blast_animation())
    write("clay_c3", geo("clay_c3", 128, 128, C3_BONES, C3_CUBES, (3, 3)), c3_animation())
    for name in ("clay_owl", "clay_blast", "clay_c3"):
        shutil.copyfile(os.path.join(HERE, name + ".png"), os.path.join(ROOT, "textures", "entity", name + ".png"))
    write("clay_dragon", textured("clay_dragon", DRAGON_BONES, DRAGON_CUBES, 256, (7, 4), 2), dragon_animation())
    write("clay_c4", textured("clay_c4", C4_BONES, C4_CUBES, 64, (2, 3), 4), c4_animation())
    if os.path.exists(os.path.join(ROOT, "geo", "entity", "itachi_crow.geo.json")):
        clay_bird()   # needs Itachi's crow (taken out since 18 Nov); clay_bird.* stay as written
    print("clay_owl, clay_blast, clay_c3, clay_dragon, clay_c4 written")


if __name__ == "__main__":
    main()
