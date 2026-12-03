"""Seven Swords body animations, written as a GeckoLib / Bedrock .animation.json that Blockbench opens.

Run from the project root:  python assets-source/swords/sword_anims.py
Writes animations/player/seven_swords.animation.json (read by client/SwordAnimations at resource reload) and
prints, for every key, where the blade points and where the fists are, as a check.

Rig (Blockbench units, this project's GeckoLib convention: right arm at +x, the player faces -z):
  root        position only: a step or lunge (pixels)
  waist       pivot (0, 12, 0): twist and lean of the whole upper body; body, head and arms ride on it
  head        pivot (0, 24, 0): added to where the player looks
  right_arm   pivot (5, 22, 0)      left_arm (-5, 22, 0)
  right_leg   pivot (1.9, 12, 0)    left_leg (-1.9, 12, 0): added to the walk
  right_item  the wrist, pivot at the fist (6, 13.5, 0) inside right_arm; left_item mirrored
Raw Blockbench degrees (measured with blade() below): arm +x raises it forward, waist -x leans forward,
waist +y brings the right shoulder forward, wrist +x tips the blade up. At a zero wrist the blade sticks
straight forward out of the fist, edge down.

Clips: animation.seven_swords.<style>_<blow> (blow 1..3 of the combo) and .<style>_ready (held between blows).
Every swing clip starts and ends on its style's ready pose, so blows chain without a jump."""
import json
import math
import os

import numpy as np

OUT = os.path.join("src", "main", "resources", "assets", "naruto_shinobi_nations", "animations", "player",
                   "seven_swords.animation.json")
BONES = ["root", "waist", "head", "right_arm", "left_arm", "right_leg", "left_leg", "right_item", "left_item"]


def key(**bones):
    """A pose: bone -> (x, y, z) rotation; 'root' is a position."""
    return {b: tuple(float(v) for v in bones.get(b, (0, 0, 0))) for b in BONES}


# ------------------------------------------------------------------ the check: where does the blade point?


def rot(x, y, z):
    """Minecraft ModelPart rotation (ZYX) from Blockbench degrees (x and y flip: -x, -y, z)."""
    x, y, z = math.radians(-x), math.radians(-y), math.radians(z)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return rz @ ry @ rx


def blade(pose, side="right"):
    """Blade direction as (forward, up, right) of the player. Minecraft model space: y down, front -z, right -x."""
    d = rot(*pose["waist"]) @ rot(*pose[side + "_arm"]) @ rot(*pose[side + "_item"]) @ np.array([0, 0, -1.0])
    return -d[2], -d[1], -d[0]


def fist(pose, side="right"):
    """Fist position (forward, up, right) in pixels from the waist."""
    s = 1 if side == "right" else -1
    shoulder = np.array([-5.0 * s, 2.0, 0]) - np.array([0, 12.0, 0])
    p = rot(*pose["waist"]) @ (shoulder + rot(*pose[side + "_arm"]) @ np.array([-1.0 * s, 8.5, 0]))
    return -p[2], -p[1], -p[0]


# ------------------------------------------------------------------ pose helper
# P(...) builds a pose from readable numbers:
#   waist=(lean back +, right shoulder forward +)      root=(up +, back +) pixels
#   r / l = (raise forward, inward, outward lift, blade)  -- inward is always toward the body's middle
#     blade = where the blade points, (forward, up, right) of the player; the wrist is solved to point it there
#   l = "grip": the left hand closes on the hilt under the right one (two-handed), blade the same
#   legs=(right forward +, left forward +)   head = nod down +
# The solver works in Minecraft model space (y down, front -z, right -x), the space the game poses in.

FIST = {"right": np.array([-1.0, 8.5, 0]), "left": np.array([1.0, 8.5, 0])}
SHOULDER = {"right": np.array([-5.0, -10.0, 0]), "left": np.array([5.0, -10.0, 0])}   # from the waist pivot


def world(f, u, r):
    """(forward, up, right) -> Minecraft model space, normalised."""
    v = np.array([-r, -u, -f], float)
    return v / np.linalg.norm(v)


def wrist_for(frame, d):
    """Blockbench wrist (x, y) that points the blade (0, 0, -1 in the fist) along d, given the arm's frame."""
    loc = frame.T @ d
    a = math.asin(max(-1.0, min(1.0, loc[1])))
    b = math.atan2(-loc[0], -loc[2])
    return -math.degrees(a), -math.degrees(b)


_GRID = np.radians(np.arange(-180, 181, 1.0))


def arm_for(target, side):
    """Blockbench arm (x, y) that brings the fist as near the target (waist frame, from the shoulder) as it can."""
    f = FIST[side]
    a, b = np.meshgrid(_GRID, _GRID, indexing="ij")
    # rot(x, y, 0) @ f with a = -x, b = -y (radians), written out for the whole grid
    p0 = f[0] * np.cos(b) + f[1] * np.sin(a) * np.sin(b)
    p1 = f[1] * np.cos(a)
    p2 = -f[0] * np.sin(b) + f[1] * np.sin(a) * np.cos(b)
    t = target / np.linalg.norm(target) * np.linalg.norm(f)
    err = (p0 - t[0]) ** 2 + (p1 - t[1]) ** 2 + (p2 - t[2]) ** 2
    i, j = np.unravel_index(np.argmin(err), err.shape)
    return -math.degrees(_GRID[i]), -math.degrees(_GRID[j])


def P(waist=(0, 0), r=(0, 0, 0, (1, 0, 0)), l=None, legs=(0, 0), root=(0, 0), head=0):
    w = rot(waist[0], waist[1], 0)
    pose = key(root=(0, root[0], root[1]), waist=(waist[0], waist[1], 0), head=(head, 0, 0),
               right_leg=(legs[0], 0, 0), left_leg=(legs[1], 0, 0))
    d = world(*r[3])
    ra = (r[0], r[1], r[2])
    pose["right_arm"] = ra
    pose["right_item"] = wrist_for(w @ rot(*ra), d) + (0.0,)
    if l == "grip":
        right_fist = SHOULDER["right"] + rot(*ra) @ FIST["right"]
        target = right_fist - (w.T @ d) * 3.0 - SHOULDER["left"]   # the hilt, a hand's width under the right fist
        la = arm_for(target, "left") + (0.0,)
        ld = d
    else:
        l = l or (8, 0, 4, (1, -0.4, 0))
        la = (l[0], -l[1], -l[2])
        ld = world(*l[3])
    pose["left_arm"] = tuple(float(v) for v in la)
    pose["left_item"] = wrist_for(w @ rot(*la), ld) + (0.0,)
    return pose


# ------------------------------------------------------------------ ready poses (held between blows)

READY = {
    # the great blade held out in front, point at the enemy, free hand loose
    "heavy": P(waist=(0, -8), r=(38, -4, 0, (1, 0.3, 0)), l=(10, 0, 6, (1, -0.5, 0))),
    # a two-handed middle guard, point at the enemy's throat
    "medium": P(waist=(0, 10), r=(42, 22, 0, (1, 0.25, -0.05)), l="grip", legs=(8, -6)),
    # two blades low and forward, ready to spring
    "twin": P(waist=(-6, 0), r=(30, -8, 0, (1, 0.05, 0.12)), l=(30, -8, 0, (1, 0.05, -0.12)), legs=(-6, 8)),
    # the needle level at the enemy, the off hand back for balance
    "thrust": P(waist=(0, -14), r=(70, 10, 0, (1, 0, 0)), l=(-15, 0, 14, (0, -1, 0)), legs=(10, -8)),
}

# ------------------------------------------------------------------ the blows: (time, pose) keys


def heavy():
    r = READY["heavy"]
    # 1: kesa-giri, from high over the right shoulder down across to the left hip
    wind1 = P(waist=(6, -30), r=(160, -15, 0, (-0.6, -0.6, 0.4)), l=(40, 20, 0, (1, 0, 0)), legs=(-8, 6), root=(0, 1))
    hit1 = P(waist=(-16, 20), r=(85, 15, 0, (0.7, -0.25, -0.65)), l=(30, -10, 10, (1, -0.5, 0)), legs=(22, -18), root=(-1, -3), head=4)
    foll1 = P(waist=(-20, 30), r=(45, 35, 0, (0.3, -0.75, -0.6)), l=(20, -10, 14, (1, -0.5, 0)), legs=(24, -20), root=(-1, -3), head=6)
    # 2: the backhand sweep, low left to high right, the body turning back through
    wind2 = P(waist=(-8, 35), r=(60, 55, 0, (0.3, -0.3, -0.9)), l=(25, 0, 10, (1, -0.5, 0)), legs=(16, -12), root=(-1, -2))
    hit2 = P(waist=(-10, -20), r=(90, -40, 0, (0.6, 0.1, 0.8)), l=(30, -10, 18, (1, -0.5, 0)), legs=(-10, 18), root=(-1, -3))
    foll2 = P(waist=(-4, -35), r=(120, -50, 0, (-0.1, 0.6, 0.8)), l=(20, -10, 20, (1, -0.5, 0)), legs=(-12, 20), root=(0, -2))
    # 3: the finisher, raised straight up with both hands and brought down through the ground
    wind3 = P(waist=(12, 0), r=(175, 8, 0, (-0.6, -0.8, 0)), l="grip", legs=(-6, 4), root=(1, 2), head=-10)
    hit3 = P(waist=(-34, 0), r=(62, 10, 0, (0.8, -0.6, 0)), l="grip", legs=(32, -26), root=(-3, -4), head=14)
    foll3 = P(waist=(-38, 0), r=(42, 10, 0, (0.4, -0.9, 0)), l="grip", legs=(34, -28), root=(-3, -4), head=16)
    return {
        1: [(0, r), (0.16, wind1), (0.27, hit1), (0.38, foll1), (0.65, r)],
        2: [(0, r), (0.14, wind2), (0.26, hit2), (0.36, foll2), (0.62, r)],
        3: [(0, r), (0.22, wind3), (0.34, hit3), (0.48, foll3), (0.75, r)],
    }


def medium():
    r = READY["medium"]
    loose = (50, -5, 10, (1, -0.5, 0))
    wind1 = P(waist=(4, -25), r=(160, -10, 0, (-0.6, -0.6, 0.4)), l="grip", legs=(-4, 4))
    hit1 = P(waist=(-16, 20), r=(80, 25, 0, (0.7, -0.25, -0.65)), l="grip", legs=(18, -14), root=(-1, -2))
    foll1 = P(waist=(-18, 28), r=(45, 40, 0, (0.3, -0.75, -0.6)), l="grip", legs=(20, -16), root=(-1, -2))
    wind2 = P(waist=(-6, 34), r=(70, 55, 0, (0.3, -0.2, -0.9)), l=loose, legs=(12, -10), root=(-1, -1))
    hit2 = P(waist=(-8, -25), r=(90, -40, 0, (0.6, 0.1, 0.8)), l=(36, -10, 16, (1, -0.5, 0)), legs=(-8, 14), root=(-1, -2))
    foll2 = P(waist=(-4, -32), r=(115, -50, 0, (-0.1, 0.6, 0.8)), l=(20, -10, 18, (1, -0.5, 0)), legs=(-10, 16), root=(0, -1))
    # 3: a stepping two-handed thrust, the broad blade driven straight in
    wind3 = P(waist=(6, -20), r=(50, 20, 0, (1, 0.05, 0)), l="grip", legs=(-10, 8), root=(0, 2))
    hit3 = P(waist=(-24, 10), r=(92, 10, 0, (1, -0.1, 0)), l="grip", legs=(34, -28), root=(-2, -5), head=10)
    foll3 = P(waist=(-26, 10), r=(96, 10, 0, (1, -0.08, 0)), l="grip", legs=(34, -28), root=(-2, -5), head=12)
    return {
        1: [(0, r), (0.12, wind1), (0.22, hit1), (0.3, foll1), (0.5, r)],
        2: [(0, r), (0.1, wind2), (0.2, hit2), (0.28, foll2), (0.48, r)],
        3: [(0, r), (0.12, wind3), (0.22, hit3), (0.32, foll3), (0.55, r)],
    }


def twin():
    r = READY["twin"]
    # 1: the right blade cuts down, the left answers a beat later
    a1 = P(waist=(2, -20), r=(150, -10, 0, (-0.6, -0.5, 0.5)), l=(40, 10, 0, (1, 0.2, 0)), legs=(-4, 6))
    b1 = P(waist=(-14, 22), r=(70, 20, 0, (0.7, -0.3, -0.6)), l=(140, -10, 0, (-0.6, -0.5, -0.5)), legs=(16, -12), root=(-1, -2))
    c1 = P(waist=(-16, -20), r=(40, 15, 0, (0.4, -0.7, -0.5)), l=(75, 20, 0, (0.7, -0.3, 0.6)), legs=(16, -12), root=(-1, -2))
    # 2: both blades cross in front, then sweep outward in an X
    a2 = P(waist=(-6, 0), r=(80, 40, 0, (0.4, 0.1, -0.9)), l=(80, 40, 0, (0.4, 0.1, 0.9)), legs=(8, -6), root=(-1, -1))
    b2 = P(waist=(-12, 0), r=(85, -40, 0, (0.5, 0.1, 0.85)), l=(85, -40, 0, (0.5, 0.1, -0.85)), legs=(14, -10), root=(-1, -3))
    c2 = P(waist=(-12, 0), r=(95, -50, 0, (0.2, 0.4, 0.9)), l=(95, -50, 0, (0.2, 0.4, -0.9)), legs=(14, -10), root=(-1, -3))
    # 3: a leaping double overhead strike
    a3 = P(waist=(10, 0), r=(170, -8, 0, (-0.6, -0.8, 0.1)), l=(170, -8, 0, (-0.6, -0.8, -0.1)), legs=(-20, -20), root=(2, 1), head=-10)
    b3 = P(waist=(-30, 0), r=(60, 6, 0, (0.8, -0.6, 0)), l=(60, 6, 0, (0.8, -0.6, 0)), legs=(30, -24), root=(-3, -4), head=14)
    c3 = P(waist=(-32, 0), r=(40, 6, 0, (0.4, -0.9, 0)), l=(40, 6, 0, (0.4, -0.9, 0)), legs=(30, -24), root=(-3, -4), head=16)
    return {
        1: [(0, r), (0.07, a1), (0.16, b1), (0.24, c1), (0.38, r)],
        2: [(0, r), (0.08, a2), (0.17, b2), (0.24, c2), (0.38, r)],
        3: [(0, r), (0.12, a3), (0.22, b3), (0.3, c3), (0.45, r)],
    }


def thrust():
    r = READY["thrust"]
    back = lambda lift: (-15 - lift, 0, 14 + lift, (0, -1, 0))
    # 1: draw back and lunge, the needle straight through
    a1 = P(waist=(6, -34), r=(45, -10, 0, (1, 0.05, 0.1)), l=back(5), legs=(-6, 6), root=(0, 2))
    b1 = P(waist=(-22, 24), r=(95, 20, 0, (1, -0.05, 0)), l=back(20), legs=(36, -30), root=(-2, -6), head=10)
    c1 = P(waist=(-24, 26), r=(97, 20, 0, (1, -0.06, 0)), l=back(22), legs=(36, -30), root=(-2, -6), head=12)
    # 2: a whipping horizontal cut, the wire trailing
    a2 = P(waist=(0, -30), r=(85, -55, 0, (0.3, 0, 1)), l=(20, -10, 10, (1, -0.5, 0)), legs=(-6, 8))
    b2 = P(waist=(-10, 30), r=(85, 50, 0, (0.4, 0, -0.9)), l=back(10), legs=(16, -12), root=(-1, -2))
    c2 = P(waist=(-12, 36), r=(75, 65, 0, (0, -0.1, -1)), l=back(13), legs=(16, -12), root=(-1, -2))
    # 3: a rising stab, from low under the guard up into the chest
    a3 = P(waist=(4, -20), r=(25, 10, 0, (1, -0.2, 0)), l=(30, -10, 10, (1, -0.5, 0)), legs=(-10, 10), root=(-2, 1))
    b3 = P(waist=(-14, 18), r=(140, 15, 0, (0.6, 0.8, 0)), l=back(10), legs=(28, -22), root=(1, -4))
    c3 = P(waist=(-14, 20), r=(148, 15, 0, (0.5, 0.85, 0)), l=back(13), legs=(28, -22), root=(1, -4))
    return {
        1: [(0, r), (0.1, a1), (0.18, b1), (0.26, c1), (0.4, r)],
        2: [(0, r), (0.09, a2), (0.18, b2), (0.25, c2), (0.4, r)],
        3: [(0, r), (0.1, a3), (0.19, b3), (0.27, c3), (0.42, r)],
    }


def kabuto():
    """Kabutowari: the hammer in the left hand (left-click), the axe in the right (right-click), and both at
    once: the axe set low against the foe and the hammer brought down onto its back."""
    r = READY["heavy"]
    axe_hold = (38, -4, 0, (1, 0.3, 0))
    h_wind = P(waist=(6, 26), r=axe_hold, l=(168, -10, 0, (-0.6, -0.7, 0.1)), legs=(4, -6), root=(0, 1), head=-6)
    h_hit = P(waist=(-18, -24), r=(30, -4, 0, (1, 0.1, 0)), l=(78, 18, 0, (0.8, -0.55, 0)), legs=(-14, 22), root=(-1, -3), head=6)
    h_foll = P(waist=(-22, -28), r=(26, -4, 0, (1, 0, 0)), l=(48, 24, 0, (0.3, -0.95, 0)), legs=(-16, 24), root=(-1, -3), head=8)
    a_wind = P(waist=(6, -28), r=(165, -14, 0, (-0.6, -0.7, 0.2)), l=(20, 0, 8, (1, -0.4, 0)), legs=(-6, 4), root=(0, 1), head=-6)
    a_hit = P(waist=(-18, 22), r=(78, 20, 0, (0.85, -0.5, 0)), l=(20, 0, 10, (1, -0.4, 0)), legs=(22, -16), root=(-1, -3), head=6)
    a_foll = P(waist=(-22, 26), r=(48, 26, 0, (0.3, -0.95, 0)), l=(16, 0, 12, (1, -0.4, 0)), legs=(24, -18), root=(-1, -3), head=8)
    b_wind = P(waist=(4, 0), r=(52, 18, 0, (0.9, -0.4, 0)), l=(172, -6, 0, (-0.5, -0.85, 0)), legs=(-4, 4), root=(0, 1), head=-4)
    b_hit = P(waist=(-26, 0), r=(58, 22, 0, (0.95, -0.3, 0)), l=(108, 26, 0, (0.35, -0.95, 0)), legs=(26, -20), root=(-2, -4), head=12)
    b_foll = P(waist=(-28, 0), r=(50, 22, 0, (0.9, -0.45, 0)), l=(96, 26, 0, (0.3, -0.95, 0)), legs=(28, -22), root=(-2, -4), head=14)
    return {
        "hammer": [(0, r), (0.16, h_wind), (0.27, h_hit), (0.38, h_foll), (0.62, r)],
        "axe": [(0, r), (0.16, a_wind), (0.27, a_hit), (0.38, a_foll), (0.62, r)],
        "both": [(0, r), (0.2, b_wind), (0.32, b_hit), (0.46, b_foll), (0.75, r)],
    }


CLIPS = {"heavy": heavy(), "medium": medium(), "twin": twin(), "thrust": thrust(), "kabuto": kabuto()}


def main():
    animations = {}
    for style, pose in READY.items():
        animations["animation.seven_swords.%s_ready" % style] = {
            "loop": True, "animation_length": 0.05,
            "bones": {b: ({"position": list(v)} if b == "root" else {"rotation": list(v)}) for b, v in pose.items()}}
    for style, blows in CLIPS.items():
        for blow, keys in blows.items():
            bones = {}
            for b in BONES:
                channel = "position" if b == "root" else "rotation"
                bones[b] = {channel: {("%g" % t): {"post": list(p[b]), "lerp_mode": "catmullrom"} for t, p in keys}}
            animations["animation.seven_swords.%s_%s" % (style, blow)] = {"animation_length": keys[-1][0], "bones": bones}
            for t, p in keys:
                gap = np.linalg.norm(np.subtract(fist(p), fist(p, "left")))
                print("%-6s %s %.2fs  blade fwd/up/right %s   fist %s   hands %4.1f px apart" % (
                    style, blow, t, " ".join("%+.2f" % v for v in blade(p)),
                    " ".join("%+5.1f" % v for v in fist(p)), gap))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8") as fh:
        json.dump({"format_version": "1.8.0", "animations": animations}, fh, indent=1)
    print("wrote", len(animations), "clips")


if __name__ == "__main__":
    main()


# ------------------------------------------------------------------ previews: the same rig, drawn from the side and front
# (python assets-source/swords/sword_anims.py preview) -> previews/anim_<style>_<blow>.png, one column per key

RIG = {   # bone: (parent, pivot), Blockbench units
    "root": (None, (0, 0, 0)), "waist": ("root", (0, 12, 0)), "head": ("waist", (0, 24, 0)),
    "right_arm": ("waist", (5, 22, 0)), "left_arm": ("waist", (-5, 22, 0)),
    "right_item": ("right_arm", (6, 13.5, 0)), "left_item": ("left_arm", (-6, 13.5, 0)),
    "right_leg": ("root", (1.9, 12, 0)), "left_leg": ("root", (-1.9, 12, 0)),
}
CUBES = [   # bone, from, to, colour; a 1:1 stand-in for a big blade (Kubikiribocho's size) in each fist
    ("waist", (-4, 12, -2), (4, 24, 2), (70, 90, 140)), ("head", (-4, 24, -4), (4, 32, 4), (210, 170, 140)),
    ("head", (-1, 26, -5), (1, 28, -4), (150, 90, 70)),
    ("right_arm", (4, 12, -2), (8, 24, 2), (200, 160, 130)), ("left_arm", (-8, 12, -2), (-4, 24, 2), (180, 140, 115)),
    ("right_leg", (0, 0, -2), (4, 12, 2), (50, 60, 110)), ("left_leg", (-4, 0, -2), (0, 12, 2), (40, 50, 95)),
    ("right_item", (5.1, 12.6, -4.75), (6.9, 14.4, 4.75), (40, 40, 40)),
    ("right_item", (5.7, 5.3, -24.7), (6.3, 14.9, -5.9), (225, 230, 240)),
    ("left_item", (-6.9, 12.9, -3), (-5.1, 14.1, 3), (40, 40, 40)),
    ("left_item", (-6.3, 9.5, -16), (-5.7, 14.3, -3), (190, 200, 215)),
]


def mc(p):
    return np.array([-p[0], 24 - p[1], p[2]], float)


def place(pose, bone, point, twin):
    """A Blockbench point carried through the bone chain (Minecraft model space)."""
    p = mc(point)
    b = bone
    while b is not None:
        parent, pivot = RIG[b]
        if b == "root":
            p = p + np.array([-pose["root"][0], -pose["root"][1], pose["root"][2]])
        elif b != "left_item" or twin:
            piv = mc(pivot)
            p = rot(*pose[b]) @ (p - piv) + piv
        b = parent
    return p


def draw(pose, twin, view, size=150):
    from PIL import Image, ImageDraw
    img = Image.new("RGB", (size, size), (34, 38, 46))
    d = ImageDraw.Draw(img)
    faces = []
    for bone, lo, hi, col in CUBES:
        if bone == "left_item" and not twin:
            continue
        corners = [place(pose, bone, (x, y, z), twin) for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])]
        for quad in ((0, 1, 3, 2), (4, 5, 7, 6), (0, 1, 5, 4), (2, 3, 7, 6), (0, 2, 6, 4), (1, 3, 7, 5)):
            pts = [corners[i] for i in quad]
            depth = np.mean([p[0] if view == "side" else p[2] for p in pts])
            faces.append((depth, pts, col))
    s = size / 70.0
    for depth, pts, col in sorted(faces, key=lambda f: -f[0] if True else 0):
        if view == "side":    # seen from the player's right: forward is to the right of the picture
            xy = [(size * 0.45 + -p[2] * s, size * 0.3 + p[1] * s) for p in pts]
        else:                 # seen from the front: the player's right arm is on the picture's left
            xy = [(size * 0.5 + p[0] * s, size * 0.3 + p[1] * s) for p in pts]
        d.polygon(xy, fill=col, outline=(15, 15, 18))
    return img


def previews():
    from PIL import Image
    folder = os.path.join(os.path.dirname(os.path.abspath(__file__)), "previews")
    os.makedirs(folder, exist_ok=True)
    for style, blows in CLIPS.items():
        for blow, keys in blows.items():
            sheet = Image.new("RGB", (150 * (len(keys) - 1), 300))
            for i, (t, p) in enumerate(keys[:-1]):
                sheet.paste(draw(p, style == "twin", "side"), (150 * i, 0))
                sheet.paste(draw(p, style == "twin", "front"), (150 * i, 150))
            sheet.save(os.path.join(folder, "anim_%s_%s.png" % (style, blow)))
    print("previews written")


if __name__ == "__main__" and len(__import__("sys").argv) > 1:
    previews()


def write_geo():
    """assets-source/swords/seven_swords_player.geo.json: the rig above as a Blockbench / GeckoLib model.
    Open it in Blockbench (File > Open), then Animate > Import Animations > seven_swords.animation.json."""
    bones = []
    for name, (parent, pivot) in RIG.items():
        bone = {"name": name, "pivot": list(pivot)}
        if parent:
            bone["parent"] = parent
        cubes = [{"origin": list(lo), "size": [h - l for l, h in zip(lo, hi)], "uv": [0, 0]}
                 for b, lo, hi, _ in CUBES if b == name]
        if cubes:
            bone["cubes"] = cubes
        bones.append(bone)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.seven_swords_player", "texture_width": 64, "texture_height": 64,
                        "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1, 0]},
        "bones": bones}]}
    path = os.path.join(os.path.dirname(os.path.abspath(__file__)), "seven_swords_player.geo.json")
    with open(path, "w", encoding="utf-8") as fh:
        json.dump(geo, fh, indent=1)


if __name__ == "__main__":
    write_geo()
