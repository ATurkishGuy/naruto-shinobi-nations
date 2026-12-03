"""Writes the shared GeckoLib humanoid for every Naruto NPC and its animation set.

Outputs (resources/assets/naruto_shinobi_nations):
  geo/entity/npc/shinobi.geo.json         64x32 legacy skins (left limbs mirror the right)
  geo/entity/npc/shinobi_modern.geo.json  64x64 skins (own left limbs and outer layers)
  animations/entity/npc/shinobi.animation.json

Rotations are written in Blockbench/Bedrock degrees; GeckoLib's conventions make them equal to the Java
HumanoidModel radians the old ShinobiCastingPose used (converted to degrees), so poses carry over 1:1:
negative X swings a limb forward, positive Z swings the right arm out (left arm: negative Z).
Run: python make_shinobi_geckolib.py
"""
import json
import math
import os

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations"))


def cube(origin, size, uv, inflate=0.0, mirror=False):
    c = {"origin": origin, "size": size, "uv": uv}
    if inflate:
        c["inflate"] = inflate
    if mirror:
        c["mirror"] = True
    return c


def geometry(modern):
    h = 64 if modern else 32
    left_arm = [cube([4, 12, -2], [4, 12, 4], [32, 48])] if modern else [cube([4, 12, -2], [4, 12, 4], [40, 16], mirror=True)]
    left_leg = [cube([-0.1, 0, -2], [4, 12, 4], [16, 48])] if modern else [cube([-0.1, 0, -2], [4, 12, 4], [0, 16], mirror=True)]
    right_arm = [cube([-8, 12, -2], [4, 12, 4], [40, 16])]
    right_leg = [cube([-3.9, 0, -2], [4, 12, 4], [0, 16])]
    body = [cube([-4, 12, -2], [8, 12, 4], [16, 16])]
    if modern:  # outer layers: jacket, sleeves, trousers
        body.append(cube([-4, 12, -2], [8, 12, 4], [16, 32], 0.25))
        right_arm.append(cube([-8, 12, -2], [4, 12, 4], [40, 32], 0.25))
        left_arm.append(cube([4, 12, -2], [4, 12, 4], [48, 48], 0.25))
        right_leg.append(cube([-3.9, 0, -2], [4, 12, 4], [0, 32], 0.25))
        left_leg.append(cube([-0.1, 0, -2], [4, 12, 4], [0, 48], 0.25))
    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "body", "parent": "root", "pivot": [0, 12, 0], "cubes": body},
        {"name": "head", "parent": "body", "pivot": [0, 24, 0],
         "cubes": [cube([-4, 24, -4], [8, 8, 8], [0, 0]), cube([-4, 24, -4], [8, 8, 8], [32, 0], 0.5)]},
        {"name": "right_arm", "parent": "body", "pivot": [-5, 22, 0], "cubes": right_arm},
        {"name": "right_item", "parent": "right_arm", "pivot": [-6, 12, 0]},
        {"name": "left_arm", "parent": "body", "pivot": [5, 22, 0], "cubes": left_arm},
        {"name": "right_leg", "parent": "root", "pivot": [-1.9, 12, 0], "cubes": right_leg},
        {"name": "left_leg", "parent": "root", "pivot": [1.9, 12, 0], "cubes": left_leg},
    ]
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.shinobi" + ("_modern" if modern else ""), "texture_width": 64,
                        "texture_height": h, "visible_bounds_width": 3, "visible_bounds_height": 3,
                        "visible_bounds_offset": [0, 1.5, 0]},
        "bones": bones}]}


def deg(r):
    return round(math.degrees(r), 2)


def pose(**bones):
    """Java-radian bone rotations -> {bone: [x, y, z] degrees}."""
    return {b: [deg(v[0]), deg(v[1]), deg(v[2])] for b, v in bones.items()}


def keyed(frames, length, loop=False, hold=False):
    """frames: [(time, {bone: [x,y,z]})]; every bone named anywhere is keyed at every frame (missing = 0)."""
    names = sorted({b for _, f in frames for b in f})
    bones = {}
    for b in names:
        bones[b] = {"rotation": {str(round(t, 3)): {"vector": f.get(b, [0, 0, 0]), "easing": "easeInOutSine"}
                                 for t, f in frames}}
    anim = {"animation_length": length, "bones": bones}
    if loop:
        anim["loop"] = True
    elif hold:
        anim["loop"] = "hold_on_last_frame"
    return anim


def molang_loop(length, bones):
    anim = {"loop": True, "animation_length": length, "bones": {}}
    for b, rot in bones.items():
        anim["bones"][b] = {"rotation": rot}
    return anim


# Final cast poses ported from the old ShinobiCastingPose (charge -> release), one per technique shape.
CASTS = {
    "projectile": (pose(right_arm=(-1.12, -0.58, 0.16), left_arm=(-1.08, 0.62, -0.18)),
                   pose(right_arm=(-1.72, -0.12, 0.16), left_arm=(-1.08, 0.62, -0.18), body=(0, -0.18, 0))),
    "beam": (pose(right_arm=(-1.30, -0.18, 0.08), left_arm=(-1.30, 0.18, -0.08), body=(0.08, 0, 0)),
             pose(right_arm=(-1.50, -0.18, 0.08), left_arm=(-1.50, 0.18, -0.08), body=(0.18, 0, 0))),
    "area": (pose(right_arm=(-2.70, 0, 0.35), left_arm=(-2.70, 0, -0.35), head=(0.10, 0, 0)),
             pose(right_arm=(-0.55, 0, 0.35), left_arm=(-0.55, 0, -0.35), body=(0.36, 0, 0), head=(-0.18, 0, 0))),
    "barrier": (pose(right_arm=(-1.18, 0, 0.48), left_arm=(-1.18, 0, -0.48)),
                pose(right_arm=(-1.18, -0.82, 0.48), left_arm=(-1.18, 0.82, -0.48))),
    "summon": (pose(right_arm=(-1.32, -0.34, 0), left_arm=(-1.32, 0.34, 0)),
               pose(right_arm=(-0.38, -0.34, 0), left_arm=(-0.38, 0.34, 0), body=(0.48, 0, 0), head=(-0.24, 0, 0))),
    "form": (pose(right_arm=(-0.62, 0, 0.82), left_arm=(-0.62, 0, -0.82), body=(-0.08, 0, 0), head=(0.14, 0, 0)),
             pose(right_arm=(-0.96, 0, 0.90), left_arm=(-0.96, 0, -0.90), body=(-0.08, 0, 0), head=(0.14, 0, 0))),
    "combo": (pose(right_arm=(-1.18, -0.36, 0), left_arm=(-0.82, 0.44, 0), right_leg=(0.24, 0, 0), left_leg=(-0.18, 0, 0), body=(0, -0.20, 0)),
              pose(right_arm=(-1.92, -0.36, 0), left_arm=(-0.82, 0.44, 0), right_leg=(0.24, 0, 0), left_leg=(-0.18, 0, 0), body=(0, -0.20, 0))),
    "status": (pose(right_arm=(-1.36, -0.22, 0.66), left_arm=(-1.36, 0.22, -0.66)),
               pose(right_arm=(-1.36, -0.22, 0.66), left_arm=(-1.36, 0.22, -0.66), head=(-0.10, 0, 0))),
    "trap": (pose(right_arm=(-0.42, -0.44, 0), left_arm=(-1.08, 0.34, 0), body=(0.10, 0, 0), right_leg=(0.22, 0, 0), left_leg=(-0.38, 0, 0)),
             pose(right_arm=(-1.14, -0.44, 0), left_arm=(-1.08, 0.34, 0), body=(0.30, 0, 0), right_leg=(0.22, 0, 0), left_leg=(-0.38, 0, 0))),
    "teleport": (pose(right_arm=(-1.46, -0.46, 0), left_arm=(0.62, 0.28, 0), body=(0.20, -0.24, 0), right_leg=(-0.42, 0, 0), left_leg=(0.55, 0, 0)),
                 pose(right_arm=(-1.46, -0.46, 0), left_arm=(0.62, 0.28, 0), body=(0.20, -0.24, 0), right_leg=(-0.42, 0, 0), left_leg=(0.55, 0, 0))),
}


def animations():
    a = {}
    a["animation.shinobi.idle"] = molang_loop(3.0, {
        "right_arm": [0, 0, "math.cos(query.anim_time * 120) * 2.865 + 2.865"],
        "left_arm": [0, 0, "(math.cos(query.anim_time * 120) * 2.865 + 2.865) * -1"],
        "head": ["math.sin(query.anim_time * 120) * 1.5", 0, 0],
    })
    a["animation.shinobi.walk"] = molang_loop(1.0, {
        "right_leg": ["math.cos(query.anim_time * 360) * 32", 0, 0],
        "left_leg": ["math.cos(query.anim_time * 360 + 180) * 32", 0, 0],
        "right_arm": ["math.cos(query.anim_time * 360 + 180) * 26", 0, 2],
        "left_arm": ["math.cos(query.anim_time * 360) * 26", 0, -2],
    })
    # the anime ninja run: torso forward, arms swept back
    a["animation.shinobi.run"] = molang_loop(0.6, {
        "body": [14, 0, 0],
        "head": [-12, 0, 0],
        "right_leg": ["math.cos(query.anim_time * 600) * 55 - 6", 0, 0],
        "left_leg": ["math.cos(query.anim_time * 600 + 180) * 55 - 6", 0, 0],
        "right_arm": [62, 0, 10],
        "left_arm": [62, 0, -10],
    })
    a["animation.shinobi.melee"] = keyed([
        (0.0, pose(right_arm=(-0.4, 0, 0))),
        (0.12, pose(right_arm=(-2.3, -0.3, 0.2), body=(0, 0.3, 0))),
        (0.28, pose(right_arm=(-0.2, 0.5, -0.1), body=(0, -0.45, 0), left_arm=(-0.4, 0, 0))),
        (0.45, pose(right_arm=(0, 0, 0))),
    ], 0.45)
    # hand seals: both hands meet in front of the chest and change shape in quick beats
    seal_frames = [(0.0, pose(right_arm=(-0.9, -0.55, 0), left_arm=(-0.9, 0.55, 0)))]
    for i in range(1, 7):
        jitter = 0.12 if i % 2 else -0.12
        seal_frames.append((i * 0.12, pose(right_arm=(-1.0 + jitter, -0.62, 0.05), left_arm=(-1.0 - jitter, 0.62, -0.05),
                                           head=(0.12, 0, 0))))
    a["animation.shinobi.seals"] = keyed(seal_frames, 0.72, loop=True)
    for name, (charge, release) in CASTS.items():
        a["animation.shinobi.cast_" + name] = keyed([(0.0, {}), (0.45, charge), (0.75, release), (1.2, release)], 1.2, hold=True)
    return {"format_version": "1.8.0", "animations": a}


def write(path, data):
    path = os.path.join(ASSETS, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=1)
    print("wrote", os.path.relpath(path, ASSETS))


if __name__ == "__main__":
    write("geo/entity/npc/shinobi.geo.json", geometry(False))
    write("geo/entity/npc/shinobi_modern.geo.json", geometry(True))
    write("animations/entity/npc/shinobi.animation.json", animations())
