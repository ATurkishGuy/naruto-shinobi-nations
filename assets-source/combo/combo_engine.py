"""Turns a few authored key poses into a baked, flowing blow (used by make_combo.py).

A key says where the FEET stand and where a fist or foot goes in the world; this works out the joints:
  * legs are solved from the foot position (two 6 px bones), so planted feet stay on the ground and never slide;
  * arms are given as a direction, in the chest's frame (C) or the world's (W: a hit goes straight at the foe however far
    the body is turned);
  * the strike accelerates into the hit, the body runs a little past it and shakes back, the hips lead, the idle arm lags.

Vanilla player model space: pixels, y down, -z ahead, the right side at -x, hips at y 12, ground at y 24.
Yaw + turns to the right (the left shoulder comes forward).
"""
import math

import numpy as np

STEP = 0.025          # seconds between baked frames (half a tick)
HIP_X = 1.9
BONE = 6.0
SHOULDER = {"R": (-5.0, -10.0, 0.0), "L": (5.0, -10.0, 0.0)}   # from the hips
SIDE = {"R": 1, "L": -1}   # "out" is + for either arm


def rx(d):
    a = math.radians(d); c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])


def ry(d):
    a = math.radians(d); c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])


def rz(d):
    a = math.radians(d); c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def rot(e):
    """vanilla rotationZYX: x first, then y, then z"""
    return rz(e[2]) @ ry(e[1]) @ rx(e[0])


def euler(m, near):
    """rot() undone; of the equal answers the one closest to `near`, so baked frames never flip over."""
    y = math.degrees(math.asin(max(-1, min(1, -m[2, 0]))))
    x, z = math.degrees(math.atan2(m[2, 1], m[2, 2])), math.degrees(math.atan2(m[1, 0], m[0, 0]))
    best = None
    for c in ((x, y, z), (x + 180, 180 - y, z + 180)):
        c = [v + 360 * round((n - v) / 360) for v, n in zip(c, near)]
        d = sum(abs(v - n) for v, n in zip(c, near))
        if best is None or d < best[0]:
            best = (d, c)
    return best[1]


def swing(v):
    """The shortest turn that takes a hanging limb (0, 1, 0) to direction v."""
    v = np.asarray(v, float) / np.linalg.norm(v)
    a = np.array([0, 1, 0.])
    c = float(v @ a)
    if c < -0.9999:
        return rx(180)
    k = np.cross(a, v)
    m = np.array([[0, -k[2], k[1]], [k[2], 0, -k[0]], [-k[1], k[0], 0]])
    return np.eye(3) + m + m @ m / (1 + c)


def direction(pitch, yaw):
    p, y = math.radians(pitch), math.radians(yaw)
    return np.array([-math.sin(y) * math.cos(p), -math.sin(p), -math.cos(y) * math.cos(p)])


def slerp(a, b, t):
    d = a.T @ b
    ang = math.acos(max(-1, min(1, (np.trace(d) - 1) / 2)))
    if ang < 1e-4:
        return b
    if ang > math.pi - 1e-3:
        d = d @ rx(1); ang = math.acos(max(-1, min(1, (np.trace(d) - 1) / 2)))
    k = np.array([d[2, 1] - d[1, 2], d[0, 2] - d[2, 0], d[1, 0] - d[0, 1]]) / (2 * math.sin(ang))
    m = np.array([[0, -k[2], k[1]], [k[2], 0, -k[0]], [-k[1], k[0], 0]])
    q = ang * t
    return a @ (np.eye(3) + math.sin(q) * m + (1 - math.cos(q)) * m @ m)


# ------------------------------------------------------------------ authoring
def C(pitch, out=0, twist=0):
    """arm direction in the chest's frame; twist 0 folds the forearm up, 90 folds it inward"""
    return ("c", pitch, out, twist)


def W(pitch, out=0, twist=0):
    return ("w", pitch, out, twist)


def G(x, z, up=0.0):
    """foot on the ground (up px above it), in the frame of `face`"""
    return ("g", x, z, up)


def H(x, y, z):
    """foot in the air: px from its hip joint (y down), in the frame of `face`"""
    return ("h", x, y, z)


def K(pitch, yaw=0, reach=11.9):
    """foot kicked out in a world direction"""
    return ("k", pitch, yaw, reach)


STANCE = dict(face=0, hip=(0, 0, 25), at=(0, 1.6, 0), torso=(10, 8, 0),
              R=C(-58, 14), eR=125, L=C(-38, 8), eL=98, fR=G(-3.6, 5), fL=G(3.0, -5))
SOUTH = dict(face=0, hip=(0, 0, -25), at=(0, 1.6, 0), torso=(10, -8, 0),
             R=C(-38, 8), eR=98, L=C(-58, 14), eL=125, fR=G(-3.0, -5), fL=G(3.6, 5))


def pose(base=None, **changes):
    """hip=(pitch, roll, yaw), torso=(pitch, yaw, roll) on the hips, at=(x, drop, z) of the hips"""
    p = dict(base or STANCE)
    assert not set(changes) - set(p), set(changes) - set(p)
    p.update(changes)
    return p


def solve(p):
    """An authored key as the values that are interpolated."""
    face = p["face"]
    root = np.array([p["hip"][0], face + p["hip"][2], p["hip"][1]], float)
    torso = np.array(p["torso"], float)
    at = np.array(p["at"], float)
    hips, chest = rot(root), rot(root) @ rot(torso)
    feet = {}
    for s in "RL":   # drop far enough for the planted feet to reach
        f = p["f" + s]
        if f[0] == "g":
            g = ry(face) @ np.array([f[1], 0, f[2]])
            joint = hips @ np.array([-HIP_X if s == "R" else HIP_X, 0, 0]) + np.array([at[0], 0, at[2]])
            flat = math.hypot(g[0] - joint[0], g[2] - joint[2])
            at[1] = max(at[1], 12 - f[3] - joint[1] - math.sqrt(max(4, 11.9 ** 2 - flat ** 2)))
    for s in "RL":
        f = p["f" + s]
        joint = hips @ np.array([-HIP_X if s == "R" else HIP_X, 0, 0]) + at + np.array([0, 12, 0])
        if f[0] == "g":
            feet[s] = ry(face) @ np.array([f[1], 0, f[2]]) + np.array([0, 24 - f[3], 0])
        elif f[0] == "h":
            feet[s] = joint + ry(face) @ np.array(f[1:], float)
        else:
            feet[s] = joint + direction(f[1], f[2]) * f[3]
    arms = {}
    for s in "RL":
        mode, pitch, out, twist = p[s]
        d = direction(pitch, out * SIDE[s])
        if mode == "w":
            d = chest.T @ d
        arms[s] = swing(d) @ ry(-SIDE[s] * twist)
    return dict(root=root, torso=torso, at=at, feet=feet, arms=arms, elbow={"R": float(p["eR"]), "L": float(p["eL"])})


def legacy(p):
    """A key of the older specials (plain joint angles) as the same values; feet on the ground unless it jumps."""
    root, at = np.array(p["root"], float), np.array([0, -p["lift"], 0], float)
    hips, feet = rot(root), {}
    for s, name in (("R", "right"), ("L", "left")):
        leg, knee = rot(p["leg_" + name]), p["knee_" + name]
        feet[s] = hips @ (np.array([-HIP_X if s == "R" else HIP_X, 0, 0]) + leg @ (np.array([0, BONE, 0]) + rx(knee) @ np.array([0, BONE, 0])))
    if p["lift"] <= 0:
        at[1] = 12 - max(feet["R"][1], feet["L"][1])
    feet = {s: v + at + np.array([0, 12, 0]) for s, v in feet.items()}
    return dict(root=root, torso=np.array(p["body"], float), at=at, feet=feet,
                arms={"R": rot(p["arm_right"]), "L": rot(p["arm_left"])},
                elbow={"R": float(p["elbow_right"]), "L": float(p["elbow_left"])})


# ------------------------------------------------------------------ baking
def smooth(t):
    return t * t * (3 - 2 * t)


def mix(a, b, t):
    return dict(root=a["root"] + (b["root"] - a["root"]) * t, torso=a["torso"] + (b["torso"] - a["torso"]) * t,
                at=a["at"] + (b["at"] - a["at"]) * t,
                feet={s: a["feet"][s] + (b["feet"][s] - a["feet"][s]) * t for s in "RL"},
                arms={s: slerp(a["arms"][s], b["arms"][s], t) for s in "RL"},
                elbow={s: a["elbow"][s] + (b["elbow"][s] - a["elbow"][s]) * t for s in "RL"})


def bake(keys, hit, hold, length, limb):
    """keys: [(time, solved)], keys[hit] is the hit, keys[-1] the closing stance at `length`. -> [(time, joints)]"""
    t_hit = keys[hit][0]
    before, at_hit = keys[hit - 1][1], keys[hit][1]

    def track(t):
        t = max(0.0, min(length, t))
        if t_hit <= t <= t_hit + hold:
            return at_hit
        if t > t_hit + hold and hit == len(keys) - 2:
            u = (t - t_hit - hold) / (length - t_hit - hold)
            m = mix(at_hit, keys[-1][1], smooth(u))
            for s in "RL":   # a foot that comes back is lifted, not dragged
                a, b = at_hit["feet"][s], keys[-1][1]["feet"][s]
                if a[1] > 23 and b[1] > 23 and math.hypot(a[0] - b[0], a[2] - b[2]) > 2:
                    m["feet"][s] = m["feet"][s] - np.array([0, 1.6 * math.sin(math.pi * smooth(u)), 0])
            return m
        for i in range(len(keys) - 1):
            (a, ka), (b, kb) = keys[i], keys[i + 1]
            if a <= t <= b:
                u = (t - a) / (b - a)
                if i + 1 == hit:
                    u = u ** 1.6   # into the hit: faster and faster, then it stops dead
                elif i == 0:
                    u = smooth(u)
                m = mix(ka, kb, u)
                for s in "RL":   # stepping in
                    fa, fb = ka["feet"][s], kb["feet"][s]
                    if fa[1] > 23 and fb[1] > 23 and math.hypot(fa[0] - fb[0], fa[2] - fb[2]) > 2:
                        m["feet"][s] = m["feet"][s] - np.array([0, 1.4 * math.sin(math.pi * u), 0])
                return m
        return keys[-1][1]

    frames, near = [], {k: (0, 0, 0) for k in ("arm_right", "arm_left", "leg_right", "leg_left", "npc_arm_right", "npc_arm_left", "npc_leg_right", "npc_leg_left")}
    times = [round(i * STEP, 4) for i in range(int(length / STEP + 1e-6) + 1)]
    if times[-1] < length - 1e-6:
        times.append(length)
    idle = "L" if limb == "R" else "R" if limb == "L" else None
    for t in times:
        now, lead = track(t), track(t + 0.02 if t < t_hit else t)
        root, torso, at = lead["root"].copy(), now["torso"].copy(), now["at"].copy()
        if t > t_hit:   # the body carries on past the hit and shakes back
            dt = t - t_hit
            k = 0.13 * math.exp(-dt * 13) * math.sin(dt * 34)
            torso += (at_hit["torso"] - before["torso"]) * k
            at[2] += (at_hit["at"][2] - before["at"][2]) * k
        hips = rot(root)
        out = dict(root=tuple(root), body=tuple(torso), pos=(at[0], -at[1], at[2]))
        for s, name in (("R", "right"), ("L", "left")):
            arm, elbow = now["arms"][s], now["elbow"][s]
            if s == idle:
                late = track(t - 0.025)
                arm, elbow = late["arms"][s], late["elbow"][s]
            out["arm_" + name] = near["arm_" + name] = euler(arm, near["arm_" + name])
            out["elbow_" + name] = elbow
            hand = np.array([0, 4, 0]) + rx(-elbow) @ np.array([0, 6, 0])   # the NPC's arm has no elbow: point it at the fist
            out["npc_arm_" + name] = near["npc_arm_" + name] = euler(arm @ swing(hand), near["npc_arm_" + name])
            joint = np.array([-HIP_X if s == "R" else HIP_X, 0, 0])
            v = hips.T @ (now["feet"][s] - at - np.array([0, 12, 0])) - joint
            reach = max(2.2, min(11.95, float(np.linalg.norm(v))))
            chord, knee = swing(v), 2 * math.degrees(math.acos(reach / 12))
            out["leg_" + name] = near["leg_" + name] = euler(chord @ rx(-knee / 2), near["leg_" + name])
            out["knee_" + name] = knee
            out["npc_leg_" + name] = near["npc_leg_" + name] = euler(chord, near["npc_leg_" + name])
        frames.append((t, out))
    return frames


def foot_gap(frames):
    """How far (px) the lower foot is from the ground at each frame; for the checks."""
    gaps = []
    for _, p in frames:
        low = -99
        for s, name in (("R", "right"), ("L", "left")):
            leg = rot(p["leg_" + name])
            v = rot(p["root"]) @ (np.array([-HIP_X if s == "R" else HIP_X, 0, 0]) + leg @ (np.array([0, 6, 0]) + rx(p["knee_" + name]) @ np.array([0, 6, 0])))
            low = max(low, v[1] + 12 - p["pos"][1])
        gaps.append(24 - low)
    return gaps


def head_turn(root, torso):
    """The head keeps its eyes on the foe as far as the neck turns (75 degrees), whipping round in a spin; it takes a third
    of the lean. client/ShinobiComboPose.head does the same sum."""
    t = (root[1] + torso[1] + 180) % 360 - 180
    a = abs(t)
    back = a if a <= 75 else 75 if a <= 120 else 75 * (180 - a) / 60
    return rot((0.3 * (root[0] + torso[0]), t - math.copysign(back, t), 0.3 * (root[2] + torso[2])))
