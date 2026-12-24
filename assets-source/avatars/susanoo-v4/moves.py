"""Every clip of the six stages. Hands and blades are led along paths; the joints are solved from them, tick by tick, so one blow ends
exactly where the next begins. Rotations are written as the game reads them (beastkit.rotm). The server reads the same file."""
import math
import numpy as np
from body import *

# hand: from the middle of the shoulders, in arm lengths; blade: where it points; edge: where it cuts; chest: bend, turn (+ = right shoulder back), lean.
# left, lb, le: the same of the left hand. join 1: it holds the right one's weapon instead. spin: the whole warrior turned. lunge: how deep he steps in.
# GRIPS: item = one hand, something else in the left; one = the left hand is free and helps in the finish; two = a sword in each; both = both hands on one.
GRIPS = ("item", "one", "two", "both")
REST = dict(edge=(0, -.8, -.5), le=(0, -.8, -.5), spin=(0,), lunge=(0,), join=(0,))
GUARDS = {
    "item": dict(REST, hand=(-.54, -.52, -.50), blade=(-.24, .50, -.84), chest=(4, 8, 0), left=(.52, -.50, -.46), lb=(-.2, .42, -.88)),
    "two": dict(REST, hand=(-.56, -.52, -.48), blade=(-.24, .50, -.84), chest=(4, 0, 0), left=(.56, -.52, -.48), lb=(.24, .50, -.84)),
    "both": dict(REST, hand=(-.20, -.50, -.72), blade=(-.34, .50, -.80), chest=(6, 10, 0), left=(.1, -.5, -.5), lb=(0, .5, -.8), join=(1,))}
GUARDS["one"] = dict(GUARDS["item"], left=(.56, -.62, -.40))


def K(t, **k): return (t, k)


def slerp(a, b, u, over=.55):
    """From one direction to another by way of ahead and above, never through his own body."""
    a, b = unit(np.asarray(a, float)), unit(np.asarray(b, float)); w = math.acos(max(-1, min(1, a.dot(b)))); d = a if w < 1e-3 else (a * math.sin((1 - u) * w) + b * math.sin(u * w)) / max(math.sin(w), .05)
    return unit(d + np.array([0, .8, -.5]) * over * (w / math.pi) ** 2 * math.sin(math.pi * u) * 2)


def swing(up, a0, a1, c, r, turn=.62, left=False):
    """A stroke in one plane: the blade goes from a0 to a1 degrees, 0 = ahead, 90 = towards up; the hand goes round c with it (or c0 on the way to c1). Edge first."""
    F, U, c = np.array([0, 0, -1.]), unit(np.array(up, float)), np.atleast_2d(np.array(c, float)); q = 1 if a1 > a0 else -1; h, b, e = ("left", "lb", "le") if left else ("hand", "blade", "edge")
    def f(u):
        a = math.radians(a0 + (a1 - a0) * u); k = a * turn; return {h: c[0] + (c[-1] - c[0]) * u + r * (F * math.cos(k) + U * math.sin(k)), b: F * math.cos(a) + U * math.sin(a), e: q * (U * math.cos(a) - F * math.sin(a))}
    return f


def go(p, q): p, q = np.array(p, float), np.array(q, float); return lambda u: p + (q - p) * u


def blow(*parts, **k):
    """The stroke as a function of 0..1: planes for the hands, straight lines for the rest."""
    def f(u):
        o = {}
        for p in parts: o.update(p(u))
        for n, v in k.items(): o[n] = go(*v)(u)
        return o
    return f


def thrust(hand="hand", x=-1): b, e = ("blade", "edge") if hand == "hand" else ("lb", "le"); return {hand: ((.52 * x, -.26, .30), (.06 * x, -.06, -1.05)), b: ((.05 * -x, .03, -1), (0, -.04, -1)), e: ((0, -1, 0), (0, -1, 0))}


UP, LEFT_, RIGHT_ = (0, 1, 0), (1, 0, 0), (-1, 0, 0); OFF = {"left": ((.54, -.40, -.42), (.62, -.42, .06)), "lb": ((-.1, .42, -.9), (.3, .4, -.86))}
CHOP = dict(chest=((-10, 16, 0), (22, -12, 0)), lunge=((-.3,), (.7,)))
ONE = {
    1: blow(swing(UP, 138, -24, ((-.50, .02, -.16), (-.14, -.14, -.12)), .80), **CHOP, **OFF),
    2: blow(swing((.72, .72, 0), -128, 78, (-.12, -.16, -.18), .74), chest=((18, 40, 6), (-6, -30, -4)), lunge=((.6,), (.2,)), **OFF),
    3: blow(swing(RIGHT_, -112, 108, (-.10, -.16, -.16), .78), chest=((6, -44, 0), (4, 46, 0)), lunge=((.2,), (.6,)), left=((.56, -.44, -.30), (.52, -.40, -.44)), lb=OFF["lb"]),
    4: blow(chest=((2, 48, 0), (15, -22, 0)), lunge=((-.5,), (1.3,)), left=((.24, -.12, -.86), (.62, -.50, .10)), lb=((-.2, .5, -.85), (.2, .3, -.93)), **thrust()),
    5: blow(swing(RIGHT_, 118, 62, (-.10, -.20, -.10), .92), chest=((8, 52, 0), (10, 26, 0)), spin=((0,), (-360,)), lunge=((.3,), (.9,)), left=((.30, -.30, -.70), (.70, -.24, .12)), lb=((-.4, .4, -.8), (.5, .3, -.8)))}
FREE = dict(ONE); FREE[5] = blow(ONE[5], join=((1,), (1,)), hand=((-.40, -.24, -.66), (-.34, -.24, -.70)), chest=((8, 46, 0), (10, 20, 0)))
TL, TR = dict(left=((.50, -.46, -.50), (.54, -.44, -.30)), lb=((.2, .55, -.8), (.24, .5, -.84))), dict(hand=((-.50, -.46, -.50), (-.54, -.44, -.30)), blade=((-.2, .55, -.8), (-.24, .5, -.84)))
TWO = {
    1: blow(swing(UP, 138, -24, ((-.50, .02, -.16), (-.14, -.14, -.12)), .80), **CHOP, **TL),
    2: blow(swing(LEFT_, 116, -104, (.10, -.16, -.16), .78, left=True), chest=((6, -46, 0), (4, 42, 0)), lunge=((.2,), (.7,)), **TR),
    3: blow(swing((.72, .72, 0), -128, 78, (-.12, -.16, -.18), .74), chest=((18, 40, 6), (-6, -30, -4)), lunge=((.6,), (.2,)), left=((.44, -.40, -.52), (.62, -.36, .10)), lb=((.2, .5, -.84), (.5, .3, -.8))),
    4: blow(chest=((-6, 0, 0), (20, 0, 0)), lunge=((-.6,), (1.4,)), **{**{k: v for k, v in thrust().items()}, "hand": ((-.60, -.16, .26), (-.26, -.08, -1.02))}, **{**thrust("left", 1), "left": ((.60, -.16, .26), (.26, -.08, -1.02))}),
    5: blow(swing((-.74, .67, 0), 142, -112, (0, -.10, -.26), .72, .5), swing((.74, .67, 0), 142, -112, (0, -.16, -.20), .72, .5, left=True), chest=((-16, 0, 0), (32, 0, 0)), lunge=((-.4,), (1.5,)))}
ON = dict(join=((1,), (1,)))
BOTH = {
    1: blow(swing(LEFT_, -118, 108, (-.04, -.30, -.20), .56), chest=((8, 58, 0), (6, -52, 0)), lunge=((.2,), (.8,)), **ON),
    2: blow(swing((-.72, .72, 0), -122, 76, (0, -.26, -.24), .60), chest=((20, -46, -6), (-6, 38, 4)), lunge=((.7,), (.2,)), **ON),
    3: blow(swing(UP, 112, -22, ((-.10, .08, -.30), (-.06, -.12, -.12)), .76, .6), chest=((-8, 8, 0), (22, -8, 0)), lunge=((-.2,), (.7,)), **ON),
    4: blow(chest=((4, 58, 0), (18, 14, 0)), lunge=((-.6,), (1.4,)), hand=((-.40, -.28, -.02), (-.10, -.12, -.98)), blade=((.05, .03, -1), (0, -.04, -1)), edge=((0, -1, 0), (0, -1, 0)), **ON),
    5: blow(swing(UP, 158, -40, ((-.10, .16, -.26), (-.04, -.10, -.10)), .80, .5), chest=((-26, 0, 0), (46, 0, 0)), lunge=((-.7,), (1.8,)), **ON)}
BLOWS = {"item": ONE, "one": FREE, "two": TWO, "both": BOTH}
WIND, HIT, FOLLOW, LENGTH = (3.6, 5.0), (7.6, 9.8), (9.4, 12.6), (20, 24)               # ticks; the second of each pair is the finisher's. AvatarCombatRules says the same


def slash(grip, n):
    """One of the five blows as a function of the tick: out of the last one's end, through the stroke, back to the guard."""
    G, f, i = GUARDS[grip], BLOWS[grip][n], int(n == 5); w, h, e, l = WIND[i], HIT[i], FOLLOW[i], LENGTH[i]
    base = {k: np.asarray(v, float) for k, v in G.items()}; full = lambda u: {**base, **{k: np.asarray(v, float) for k, v in f(u).items()}}
    last = base if n == 1 else dict(slash(grip, n - 1).end); last["spin"] = np.zeros(1)
    def mix(a, b, u, over=.55):
        u = u * u * (3 - 2 * u); o = {k: a[k] * (1 - u) + b[k] * u for k in b}
        for k in ("blade", "lb"): o[k] = slerp(a[k], b[k], u, over)
        for k in ("hand", "left"): o[k] = o[k] + np.array([0, .10, -.30]) * math.sin(math.pi * u) * min(1, np.linalg.norm(b[k] - a[k]))
        return o
    end = full(1.0); done = dict(end, spin=np.zeros(1))
    def at(t):
        if t < w: return mix(last, full(0.0), min(1, t / (w - .5)))
        if t < h: s = (t - w) / (h - w); return full(.4 * s + .6 * s * s * (3 - 2 * s))
        if t < e: return end
        o = mix(done, base, min(1, (t - e) / (l - 1 - e)), .2); o["spin"] = end["spin"]; return o
    at.end = end; return at


GUARD = GUARDS["item"]
CUT = [K(0, **GUARD), K(6, hand=(-.40, .70, .30), blade=(-.24, .40, .88), edge=(.1, .9, -.42), chest=(-12, 34, -6), left=(-.16, .66, .16), lb=(-.2, .4, .88)), K(13, hand=(-.44, .74, .36), blade=(-.28, .26, .92), edge=(.1, .95, -.3), chest=(-18, 42, -8), left=(-.20, .70, .20), lb=(-.2, .3, .9)),
       K(15, hand=(-.24, .78, -.46), blade=(-.14, .78, -.60), edge=(.1, -.6, -.8), chest=(-2, 14, -2), left=(-.06, .72, -.36), lb=(-.1, .8, -.6)), K(16.6, hand=(-.04, .10, -.92), blade=(.02, .0, -1), edge=(.1, -1, 0), chest=(16, -6, 0), left=(.06, .06, -.80), lb=(0, 0, -1)),
       K(18.4, hand=(.18, -.56, -.62), blade=(.22, -.72, -.66), edge=(.2, -.66, .72), chest=(34, -24, 4), left=(.24, -.62, -.50), lb=(.2, -.7, -.66)), K(21, hand=(.26, -.62, -.50), blade=(.32, -.84, -.42), edge=(.3, -.4, .84), chest=(38, -30, 5), left=(.30, -.68, -.40), lb=(.3, -.8, -.4)), K(30, hand=(.26, -.62, -.50), blade=(.32, -.84, -.42), edge=(.3, -.4, .84), chest=(36, -28, 5), left=(.30, -.68, -.40), lb=(.3, -.8, -.4))]
# what the left hand of "item" does with it. AvatarCombatRules says the same ticks
DRAWN = dict(left=(-.34, .02, -1.42), lb=(0, 0, -1), le=(0, -1, 0), hand=(-.34, .02, .12), blade=(0, 0, -1), edge=(0, -1, 0), chest=(0, 74, 0))
BOW = [K(0, **GUARD), K(5, left=(-.22, -.04, -1.0), lb=(0, .06, -1), le=(0, -1, 0), hand=(-.30, -.04, -.62), blade=(0, 0, -1), edge=(0, -1, 0), chest=(2, 40, 0)), K(13, **DRAWN), K(16, **DRAWN),
       K(17.6, left=(-.36, .05, -1.42), lb=(0, .10, -1), hand=(-.66, .06, .52), blade=(-.3, .2, -.9), chest=(-3, 84, 0)), K(20, left=(-.34, .0, -1.38), hand=(-.68, .0, .44), chest=(-1, 78, 0)), K(26, **GUARD)]
THROW = [K(0, **GUARD), K(5, left=(-.42, -.16, -.62), lb=(-.92, .1, .30), le=(0, -1, 0), chest=(8, -58, 0), hand=(-.62, -.46, .30)), K(7, left=(-.40, -.12, -.70), lb=(-.92, .1, .24), chest=(8, -62, 0)),
         K(9, left=(.34, .02, -1.22), lb=(.10, .1, -1), le=(-.3, -.9, 0), chest=(10, 34, 0), hand=(-.50, -.44, .34)), K(11, left=(1.0, .06, -.62), lb=(.8, .1, -.5), le=(-.3, -.9, 0), chest=(8, 60, 0)), K(14, left=(1.0, .02, -.50), chest=(6, 54, 0)), K(22, **GUARD)]
MIRROR = [K(0, **GUARD), K(5, left=(.10, -.26, -.98), lb=(-1, 0, -.02), le=(0, -1, 0), chest=(8, 14, 0), hand=(-.62, -.52, .02)), K(8, left=(.10, -.26, -.98), chest=(8, 14, 0))]
# stages 1 and 2: bare knuckles, contact at tick 6 of 12
FIST0 = dict(REST, hand=(-.46, -.34, -.44), blade=(.1, .9, -.4), edge=(0, -.4, -.9), chest=(2, 6, 0), left=(.46, -.34, -.44), lb=(-.1, .9, -.4), le=(0, -.4, -.9))
PUNCH = [K(0, **FIST0), K(3, hand=(-.54, -.12, .30), chest=(0, 38, 0), left=(.40, -.14, -.60)), K(4.6, hand=(-.36, -.02, -.50), chest=(6, 6, 0)), K(6, hand=(-.05, .02, -1.5), blade=(0, 1, 0), chest=(12, -34, 0), left=(.52, -.30, .06)), K(8, hand=(-.05, .0, -1.46), chest=(12, -32, 0)), K(12, **FIST0)]
HOOK = [K(0, **FIST0), K(3, hand=(-1.0, -.10, .26), blade=(.8, .3, -.5), chest=(4, 48, 0), left=(.34, -.20, -.60)), K(4.6, hand=(-.92, .02, -.62), blade=(.9, .2, -.2), chest=(5, 14, 0)), K(6, hand=(.10, .02, -.98), blade=(.9, .2, .4), chest=(8, -44, 0), left=(.56, -.34, .06)), K(8, hand=(.30, -.02, -.84), blade=(.8, .2, .5), chest=(8, -50, 0)), K(12, **FIST0)]
OVER = [K(0, **FIST0), K(3, hand=(-.24, .92, .10), blade=(0, .4, .9), edge=(0, .9, -.4), chest=(-20, 10, 0), left=(.24, .92, .10), lb=(0, .4, .9)), K(4.6, hand=(-.16, .62, -.76), blade=(0, .9, -.4), edge=(0, -.4, -.9), chest=(0, 2, 0), left=(.16, .62, -.76), lb=(0, .9, -.4)),
        K(6, hand=(-.12, -.42, -.95), blade=(0, .3, -.95), edge=(0, -.95, -.3), chest=(34, 0, 0), left=(.12, -.42, -.95), lb=(0, .3, -.95)), K(8, hand=(-.12, -.50, -.88), chest=(36, 0, 0), left=(.12, -.50, -.88)), K(12, **FIST0)]


def track(keys, t):
    """Monotone cubic between the keys for every value a key names."""
    out = {}
    for name in ("hand", "blade", "edge", "chest", "left", "lb", "le", "join", "spin", "lunge"):
        ks = [(a, np.array(k[name], float)) for a, k in keys if name in k]
        if not ks: continue
        if t <= ks[0][0]: out[name] = ks[0][1]; continue
        if t >= ks[-1][0]: out[name] = ks[-1][1]; continue
        i = max(j for j in range(len(ks)) if ks[j][0] <= t); (t0, a), (t1, b) = ks[i], ks[i + 1]; h = t1 - t0; d = (b - a) / h
        def slope(j):
            if j == 0 or j == len(ks) - 1: return np.zeros(3)
            p, q = (ks[j][1] - ks[j - 1][1]) / (ks[j][0] - ks[j - 1][0]), (ks[j + 1][1] - ks[j][1]) / (ks[j + 1][0] - ks[j][0]); return np.where(p * q > 0, 2 * p * q / np.where(p + q == 0, 1, p + q), 0)
        m0, m1, u = slope(i), slope(i + 1), (t - t0) / h
        out[name] = (2 * u ** 3 - 3 * u * u + 1) * a + (u ** 3 - 2 * u * u + u) * h * m0 + (3 * u * u - 2 * u ** 3) * b + (u ** 3 - u * u) * h * m1
    return out


def near(e, prev):
    """The same turn, written closest to the one before."""
    if prev is None: return e
    best = None
    for c in (e, [180 + e[0], 180 - e[1], 180 + e[2]]):
        c = [v + 360 * round((p - v) / 360) for v, p in zip(c, prev)]; d = sum(abs(a - b) for a, b in zip(c, prev))
        if best is None or d < best[0]: best = (d, c)
    return best[1]


class Clip:
    def __init__(s, stage, length, loop, grip="item"):
        s.grip = grip; s.stage, s.length, s.loop, s.b, s.last, s.pos = stage, length, loop, {}, {}, {}
    def put(s, bone, t, e):
        e = near([float(v) for v in e], s.last.get(bone)); s.last[bone] = e; s.b.setdefault(bone, {})["%.3f" % (t / 20)] = [round(v, 2) for v in e]
    def json(s):
        b = {k: {"rotation": v} for k, v in s.b.items()}
        for k, v in s.pos.items(): b.setdefault(k, {})["position"] = v
        return {"loop": True if s.loop else "hold_on_last_frame", "animation_length": round(s.length / 20, 3), "bones": b}


REACH = {"item": 112, "one": 107, "two": 107, "both": 125}; WORST = {}


def arms(c, t, pose):
    """Chest and both arms from the pose."""
    C = rotm(*pose["chest"]); c.put("aim", t, (0, 0, 0)); c.put("chest", t, pose["chest"]); c.put("root", t, (0, float(np.ravel(pose.get("spin", 0))[0]), 0)); mid = np.array([0, SHO, 0.]); piv = np.array([0, WAIST, 0.]); L = L1 + L2
    c.put("head", t, (-pose["chest"][0] * .6, -pose["chest"][1] * .75, -pose["chest"][2])); join = float(np.ravel(pose.get("join", 0))[0]) if c.stage > 2 else 0
    S = {q: C @ (np.array([SX * q, SHO, 0]) - piv) + piv for q in (-1, 1)}; at = {q: mid + np.asarray(pose[n], float) * L for q, n in ((-1, "hand"), (1, "left"))}
    def reach(p, q): d = p - S[q]; n = np.linalg.norm(d); return S[q] + d / n * min(max(n, L * .3), L * .985)
    dirs = {-1: unit(np.asarray(pose["blade"], float)), 1: unit(np.asarray(pose["lb"], float))}; edges = {-1: np.asarray(pose["edge"], float), 1: np.asarray(pose.get("le", (0, -1, -.2)), float)}
    floor = (8 if c.stage > 4 else 51)
    def lift(q):                                                                       # no point below the ground he stands on
        if c.stage < 3: return
        least = (floor - at[q][1]) / REACH[c.grip]; d = dirs[q]
        if d[1] < least: f = np.array([d[0], 0, d[2]]); dirs[q] = unit(f) * math.sqrt(1 - least * least) + np.array([0, least, 0])
    at[-1] = reach(at[-1], -1); lift(-1)
    if join > 0:                                                                       # both hands at the same grip: a place both arms get to
        p = at[-1].copy()
        for _ in range(60): p = reach(p, -1); g = dirs[-1] * GAP * -1; p = reach(p + g, 1) - g
        at[-1] = at[-1] * (1 - join) + p * join; lift(-1); at[1] = at[1] * (1 - join) + (at[-1] - dirs[-1] * GAP) * join
        dirs[1] = unit(dirs[1] * (1 - join) + dirs[-1] * join); edges[1] = edges[1] * (1 - join) + edges[-1] * join
        if join == 1: WORST[c.grip] = max(WORST.get(c.grip, 0), np.linalg.norm(reach(at[1], 1) - at[1]), np.linalg.norm(reach(at[-1], -1) - at[-1]))
    at[1] = reach(at[1], 1); lift(1) if join == 0 else None
    for side, q in (("right", -1), ("left", 1)):
        if c.stage == 1 and q > 0: continue
        d = at[q] - S[q]; r = np.linalg.norm(d); d = d / r
        cos = (L1 * L1 + r * r - L2 * L2) / (2 * L1 * r); a = math.acos(max(-1, min(1, cos)))
        out = C @ np.array([q * .75, -.62, .28]); out = unit(out - d * out.dot(d))                            # the elbow hangs out and down
        up = d * math.cos(a) + out * math.sin(a); el = S[q] + up * L1; fo = unit(at[q] - el); h = np.cross(fo, up); h = unit(h) if np.linalg.norm(h) > 1e-3 else C[:, 0]
        frame = lambda v: np.stack([h, -v, np.cross(h, -v)], 1)
        A, F = frame(up), frame(fo); z = -dirs[q]; y = -edges[q]; y = y - z * y.dot(z); y = unit(y) if np.linalg.norm(y) > 1e-3 else unit(np.cross(z, C[:, 0])); W = np.stack([np.cross(y, z), y, z], 1)
        c.put("arm_" + side, t, angles(C.T @ A)); c.put("forearm_" + side, t, angles(A.T @ F)); c.put("hand_" + side, t, angles(F.T @ W))


def dress(c, t, sway=0, flow=0, flap=0, tip=0, sweep=0, w=0):
    """Wings, apron, coat and fire. sway = where in the loop (radians), flow = how far the cloth trails."""
    s = c.stage
    if s == 6:
        for side, q in (("left", 1), ("right", -1)): c.put("wing_" + side, t, (0, -q * sweep, -q * flap)); c.put("wing_tip_" + side, t, (0, -q * sweep * .5, -q * tip))
    if s >= 4:
        for k in range(7): c.put("skirt_%d" % k, t, (flow * .35 + 2 * math.sin(sway + k), 0, 0))
    if s == 5:
        for k in range(5): c.put("cape_%d" % k, t, (3 + flow + 3 * math.sin(sway + k * 1.3), 0, 0)); c.put("cape_%db" % k, t, (flow * .7 + 5 * math.sin(sway + k * 1.3 - 1), 0, 0))
    if 1 < s <= 4:
        for k in range(12): a = 2 * math.pi * k / 12; r = 5 * math.sin(sway * 2 + k * 2.4); c.put("flame_%d" % k, t, (r * math.sin(a) + flow * .5, 0, r * math.cos(a)))
    if 1 < s < 6:
        for q, side in ((1, "left"), (-1, "right")):
            for k in range(3): c.put("lick_%s%d" % (side, k), t, (-flow * .8 + 7 * math.sin(sway * 2 + k * 2 + q), 0, 6 * math.sin(sway + k * 1.7)))


def legs_(c, t, ll=(0, 0), rl=(0, 0), wide=3):
    if c.stage >= 5:
        for side, q, (a, b) in (("left", 1, ll), ("right", -1, rl)): c.put("leg_" + side, t, (a, 0, -q * wide)); c.put("shin_" + side, t, (-b, 0, 0))


def blend(a, b, f): return {k: np.asarray(a[k], float) * (1 - f) + np.asarray(b[k], float) * f for k in a}


def clips(stage, grip="item"):
    out = {}; fists = stage < 3; G = {k: np.asarray(v, float) for k, v in (FIST0 if fists else GUARDS[grip]).items()}; TAU = 2 * math.pi
    def loop(name, n, f):
        c = Clip(stage, n, True, grip)
        for t in range(0, n + 1, 1 if n < 24 else 2): f(c, t, TAU * t / n)
        out[name] = c; return c
    def once(name, n, f):
        c = Clip(stage, n, False, grip)
        for t in range(n + 1): f(c, t)
        out[name] = c; return c
    def body(d=(0, 0, 0), h=(0, 0, 0), l=(0, 0, 0)): p = dict(G); p["chest"] = G["chest"] + np.array(d, float); p["hand"] = G["hand"] + np.array(h, float); p["left"] = G["left"] + np.array(l, float); return p

    def idle(c, t, a): s = math.sin(a); arms(c, t, body((1.2 * s, 0, 0), (0, .025 * s, 0), (0, .025 * math.sin(a - .5), 0))); legs_(c, t, (4, -6), (-5, -5), 5); dress(c, t, a, 0, 6 * s, 5 * math.sin(a - .8), 6)
    loop("idle", 60, idle); out["jump"] = out["idle"]
    def gait(amp, lift, flow, lean):
        def f(c, t, a):
            s = math.sin(a); arms(c, t, body((lean + 2 * math.cos(2 * a), -8 * s, 0), (0, .03 * math.cos(2 * a), .10 * s), (0, .03 * math.cos(2 * a), -.10 * s)))
            legs_(c, t, (-amp * s, -max(0, math.cos(a)) * lift - 4), (amp * s, -max(0, -math.cos(a)) * lift - 4)); dress(c, t, a, flow, 4 * math.sin(a), 4 * math.sin(a - .8), 12)
        return f
    # legs keep up with the ground: SusanooManager.stride gives 0.43/0.75 blocks a tick at a walk (stage 5/6), 0.56/1.0 running
    if stage < 5: loop("walk", 32, gait(26, 34, 14, 3)); loop("run", 18, gait(40, 58, 30, 12))
    elif stage == 5: loop("walk", 36, gait(26, 34, 14, 3)); loop("run", 36, gait(34, 48, 26, 9))
    else: loop("walk", 48, gait(13, 22, 12, 2)); loop("run", 56, gait(21, 34, 20, 7))
    if stage == 6 or True:
        def beat(c, t, a): s = math.sin(a); arms(c, t, body((6 + 3 * s, 0, 0), (-.10, -.05 * s, .10), (.10, -.05 * s, .10))); legs_(c, t, (14 + 3 * s, -26), (4 + 3 * s, -16)); dress(c, t, a, 14, 4 + 30 * math.sin(a), 24 * math.sin(a - 1), 6)
        loop("wingbeat", 32, beat)
        def glide(c, t, a): s = math.sin(a); arms(c, t, body((24, 0, 0), (-.12, -.10, .22), (.12, -.10, .22))); legs_(c, t, (30 + 2 * s, -22), (24 - 2 * s, -14)); dress(c, t, a, 34, 12 + 5 * s, 6 * math.sin(a - .8), 22)
        loop("glide", 48, glide)
    def step(p): ch, l = p["chest"], float(np.ravel(p.get("lunge", 0))[0]); return ((-14 - ch[0] * .4 - 18 * l, -14 - ch[0] * .4 - 14 * l), (14 + ch[0] * .2 + 14 * l, -12 - 6 * l))
    hit = lambda f: (lambda c, t: (lambda p: (arms(c, t, p), legs_(c, t, *step(p)), dress(c, t, t * .35, 8, 6, 4, 10)))(f(t)))
    keyed = lambda keys: lambda t: {**G, **track(keys, t)}
    mirror = lambda keys: [(t, {k2: np.array(k[k1], float) * (np.array([1, -1, -1]) if k1 == "chest" else np.array([-1, 1, 1])) for k1, k2 in (("hand", "left"), ("left", "hand"), ("blade", "lb"), ("lb", "blade"), ("edge", "le"), ("le", "edge"), ("chest", "chest")) if k1 in k}) for t, k in keys]
    if fists:
        once("right_punch", 12, hit(keyed(PUNCH))); once("left_punch", 12, hit(keyed(mirror(PUNCH) if stage > 1 else PUNCH))); once("hook", 12, hit(keyed(mirror(HOOK) if stage > 1 else HOOK))); once("overhead", 12, hit(keyed(OVER)))
    else:
        for n in BLOWS[grip]: once("slash_%d" % n, LENGTH[n == 5], hit(slash(grip, n)))
    if grip == "item" and not fists:
        once("bow", 26, hit(keyed(BOW))); once("throw", 22, hit(keyed(THROW))); once("mirror", 8, lambda c, t: arms(c, t, keyed(MIRROR)(t)))      # behind the mirror he walks on: no legs in it
    if stage == 6:
        g = {k: v for k, v in G.items() if k in ("hand", "blade", "left", "lb", "chest")}; cut = [K(0, **g)] + CUT[1:]
        if grip == "two": cut = [K(t, **{**k, "left": np.array(k["hand"]) * (-1, 1, 1), "lb": np.array(k["blade"]) * (-1, 1, 1), "le": np.array(k["edge"]) * (-1, 1, 1), "chest": np.array(k["chest"]) * (1, .2, .2)}) if "hand" in k and t else (t, k) for t, k in cut]
        once("cut", 30, hit(keyed(cut)))
    up = [K(0, **G), K(8, hand=(-.20, .82, .06), blade=(0, .3, .95), edge=(0, 1, -.3), chest=(-12, 0, 0), left=(.20, .82, .06), lb=(0, .3, .95))]
    down = [K(0, hand=(-.20, .82, .06), blade=(0, .3, .95), edge=(0, 1, -.3), chest=(-12, 0, 0), left=(.20, .82, .06), lb=(0, .3, .95)), K(5, hand=(-.14, -.40, -.76), blade=(.06, -.9, -.4), edge=(0, -.4, .9), chest=(26, 0, 0), left=(.14, -.40, -.76), lb=(-.06, -.9, -.4))]
    if fists: up = [K(t, **{**k, "blade": G["blade"], "lb": G["lb"], "edge": G["edge"]}) for t, k in up]; down = [K(t, **{**k, "blade": G["blade"], "lb": G["lb"], "edge": G["edge"]}) for t, k in down]
    low = {**down[-1][1], "chest": (40, 0, 0)}
    once("dive_prepare", 8, lambda c, t: (arms(c, t, keyed(up)(t)), legs_(c, t, (-20 * t / 8, -40 * t / 8), (-14 * t / 8, -34 * t / 8)), dress(c, t, t * .4, 10, 6 + 34 * t / 8, 20 * t / 8, 10)))
    once("dive", 20, lambda c, t: (arms(c, t, keyed(down)(t)), legs_(c, t, (-34, -60), (18, -30)), dress(c, t, t * .5, -30, 40 + 3 * math.sin(t), 26, 34)))
    once("recover", 16, lambda c, t: (arms(c, t, keyed([K(0, **low), K(6, **low), K(16, **G)])(t)), legs_(c, t, (-60 * (1 - max(0, t - 6) / 10), -80 * (1 - max(0, t - 6) / 10)), (30 * (1 - max(0, t - 6) / 10), -70 * (1 - max(0, t - 6) / 10))), dress(c, t, t * .4, 10, 24 - t, 10, 16)))
    once("landing", 8, lambda c, t: (arms(c, t, body((14 * math.sin(math.pi * t / 8), 0, 0), (0, -.1 * math.sin(math.pi * t / 8), 0))), legs_(c, t, (-34 * math.sin(math.pi * t / 8), -50 * math.sin(math.pi * t / 8)), (-20 * math.sin(math.pi * t / 8), -44 * math.sin(math.pi * t / 8))), dress(c, t, t * .4, 6, 10, 6, 12)))
    return {"animation.avatar." + k: v.json() for k, v in out.items()}
