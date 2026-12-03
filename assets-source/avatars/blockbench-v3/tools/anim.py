"""Procedural keyframe authoring for the v3 avatars, sampled at 20 Hz into GeckoLib/Bedrock JSON.

python anim.py <model_batch.json> <out.animation.json> <kind>   (kind: susanoo1..susanoo6, wood)

Sign conventions (editor view, verified in Blockbench; export() converts to file convention): +X swings a hanging limb forward, -X leans an upright
bone (chest/head) forward, +Z moves a limb tip toward +X (left side outward), so left/right
mirrors negate Y and Z. Attack clips last PUNCH_TICKS/20 = 0.6 s with the fist fully extended
at CONTACT_TICK/20 = 0.3 s, which AvatarKinematics samples server-side.

v4 (27 Oct): layered motion. Every clip drives root bob, hips/chest counter-twist, head
stabilisation, elbows/wrists, swords, legs with knee bend, and lagged secondary motion
(skirt plates, flame skirt/cape, wing tips, shoulder dragon). Loops only use whole cycles.
Wood Human: the rider sits on the nose, so chest lean/bob stay tiny and the head
counter-rotates every chest twist; the limbs and dragon carry the motion instead.
"""
import json, math, sys

FPS = 20
PUNCH = 0.6
CONTACT = 0.3
S, C, PI = math.sin, math.cos, math.pi


def clamp01(t):
    return max(0.0, min(1.0, t))


EASE = {
    "smooth": lambda t: t * t * (3 - 2 * t),
    "out": lambda t: 1 - (1 - t) ** 3,      # snap then settle: strikes
    "in": lambda t: t ** 3,                 # slow start, accelerate: anticipation release
    "lin": lambda t: t,
}


def keys(points, t):
    """Interpolate [(time, value[, ease])]; the ease of a key shapes the segment arriving at it."""
    if t <= points[0][0]:
        return list(points[0][1])
    for p0, p1 in zip(points, points[1:]):
        if t <= p1[0]:
            k = EASE[p1[2] if len(p1) > 2 else "smooth"](clamp01((t - p0[0]) / (p1[0] - p0[0])))
            return [p0[1][i] + (p1[1][i] - p0[1][i]) * k for i in range(3)]
    return list(points[-1][1])


def add(*vs):
    return [sum(v[i] for v in vs) for i in range(3)]


def scale(v, k):
    return [x * k for x in v]


class Clip:
    def __init__(self, length, loop):
        self.length, self.loop = length, loop
        self.channels, self.positions = {}, {}

    def rot(self, bone, fn):
        self.channels[bone] = fn

    def pos(self, bone, fn):
        self.positions[bone] = fn


def mirror(v):
    return [v[0], -v[1], -v[2]]


def side_fn(fn, side):
    return fn if side == "left" else (lambda t: mirror(fn(t)))


def phase_of(name):
    return (sum(map(ord, name)) % 13) / 13 * 2 * PI


def build(bones, kind):
    stage = int(kind[-1]) if kind.startswith("susanoo") else 6
    wood = kind == "wood"
    has = lambda b: b in bones
    legs, arms, wings, swords = has("leg_left"), has("arm_left"), has("wing_left"), has("sword_left")
    clips = {}
    # Wood Human carries its rider on the nose: lean and bob nearly off, twist kept but countered by the head
    lean = 0.15 if wood else 1.0
    twist = 0.7 if wood else 1.0
    skirts = sorted(b for b in bones if b.startswith("skirt_"))
    fskirt = sorted(b for b in bones if b.startswith("flame_skirt_"))
    cape = sorted(b for b in bones if b.startswith("flame_cape_"))
    flames = [b for b in bones if b.startswith("flame_") and b.count("_") >= 2 and b not in fskirt and b not in cape]
    ribs = [b for b in bones if b.startswith("rib_")]

    if swords:
        GUARD, GFORE, GHAND = [18, 6, 8], [40, 0, 0], [0, 0, 0]
    else:
        GUARD, GFORE, GHAND = [20, 10, 10], [58, 0, 0], [12, 0, 0]

    # ---------------- shared layers ----------------
    def chest_head(c, fn, head_follow=0.0, head_extra=None):
        """chest(t) plus a head that cancels most of the chest motion so the gaze stays on target."""
        if has("chest"):
            c.rot("chest", lambda t: [fn(t)[0] * lean, fn(t)[1] * twist, fn(t)[2] * lean])
        if has("head"):
            def head(t):
                ch = fn(t)
                k = 1.0 if wood else head_follow
                h = [-ch[0] * lean * k, -ch[1] * twist * k, -ch[2] * lean * k]
                return add(h, head_extra(t)) if head_extra and not wood else h
            c.rot("head", head)

    def root_bob(c, fn):
        if has("root"):
            c.pos("root", lambda t: [0, fn(t) * lean, 0])

    def secondary(c, drive, period=None):
        """Skirt plates, flames, cape, ribs, jaw and shoulder dragon. drive(t) is a body swing in degrees
        that the cloth-like parts follow with lag; loops add their own flicker at whole cycles."""
        L = c.length
        n1 = max(1, round(L * 2)) * 2 * PI / L
        n2 = max(1, round(L * 3)) * 2 * PI / L
        for i, b in enumerate(skirts):
            p = phase_of(b)
            c.rot(b, (lambda p, i: lambda t: [drive(t - 0.06 - 0.01 * i) * 0.6 + 2.5 * S(n1 * t + p), 0, 1.5 * S(n1 * t + p * 2)])(p, i))
        for b in fskirt:
            p = phase_of(b)
            c.rot(b, (lambda p: lambda t: [drive(t - 0.1) * 0.9 + 9 * S(n1 * t + p), 0, 6 * S(n2 * t + p * 2)])(p))
        for i, b in enumerate(cape):
            p = phase_of(b)
            c.rot(b, (lambda p, i: lambda t: [drive(t - 0.12 - 0.02 * i) * 1.1 + 6 * S(n1 * t + p) + 3 * S(n2 * t + 2 * p), 0, 4 * S(n2 * t + p)])(p, i))
        for b in flames:
            p = phase_of(b)
            c.rot(b, (lambda p: lambda t: [9 * S(n1 * t + p) + drive(t - 0.08) * 0.5, 0, 7 * S(n2 * t + p * 2)])(p))
        w = 2 * PI / L
        for b in ribs:
            sgn = 1 if b.endswith("left") else -1
            c.rot(b, (lambda s: lambda t: [0, s * 2 * S(w * t), s * 2.5 * S(w * t)])(sgn))
        if has("jaw"):
            c.rot("jaw", lambda t: [-(4 + 4 * S(n1 * t)), 0, 0])  # -X opens a forward-facing jaw
        if has("shoulder_dragon"):
            # the coiled dragon slithers and looks around on its own rhythm
            c.rot("shoulder_dragon", lambda t: [2 * S(w * t) + drive(t - 0.15) * 0.2, 3 * S(w * t + 1), 1.5 * S(n1 * t)])
        if has("dragon_head"):
            c.rot("dragon_head", lambda t: [8 * S(n1 * t + 0.7), 22 * S(w * t + 0.4), 6 * S(w * t)])
        if has("dragon_jaw"):
            c.rot("dragon_jaw", lambda t: [-(4 + 16 * max(0.0, S(n2 * t)) ** 6), 0, 0])

    # ================= idle =================
    L_1 = 3.0
    w_1 = 2 * PI / L_1
    c = Clip(L_1, True)
    chest_head(c, lambda t: [1.6 * S(w_1 * t), 2.5 * S(w_1 * t + 0.8), 1.0 * S(w_1 * t)], 0.0,
               lambda t: [2 * S(2 * w_1 * t + 1), 7 * S(w_1 * t + 1.9), 0])
    root_bob(c, lambda t: -0.8 + 0.8 * S(w_1 * t))
    if arms:
        for s, ph in (("left", 0.0), ("right", 1.3)):
            c.rot(f"arm_{s}", side_fn(lambda t, ph=ph: add(GUARD, [2.5 * S(w_1 * t + ph), 1.5 * S(w_1 * t + ph + 1), 1.5 * S(w_1 * t + ph)]), s))
            c.rot(f"forearm_{s}", side_fn(lambda t, ph=ph: add(GFORE, [4 * S(w_1 * t + ph + 0.6), 0, 0]), s))
            c.rot(f"hand_{s}", side_fn(lambda t, ph=ph: add(GHAND, [4 * S(2 * w_1 * t + ph), 3 * S(w_1 * t + ph), 0]), s))
            if swords:
                c.rot(f"sword_{s}", side_fn(lambda t, ph=ph: [3 * S(w_1 * t + ph + 1.2), 0, 2 * S(w_1 * t + ph)], s))
    if legs:
        for s, sg in (("left", 1), ("right", -1)):
            c.rot(f"leg_{s}", lambda t, sg=sg: [1.5 * S(w_1 * t), 0, sg * (2 + 1.2 * S(w_1 * t))])
            c.rot(f"shin_{s}", lambda t: [-3 - 1.5 * S(w_1 * t + 0.4), 0, 0])
    if wings:
        for s in ("left", "right"):
            c.rot(f"wing_{s}", side_fn(lambda t: [3 * S(w_1 * t), -10, 8 + 5 * S(w_1 * t)], s))
            c.rot(f"wing_tip_{s}", side_fn(lambda t: [0, -6, 4 * S(w_1 * t - 0.9)], s))
    secondary(c, lambda t: 2 * S(w_1 * t))
    clips["idle"] = c

    # ================= walk =================
    L_2 = 1.6 if wood else (1.2 if legs else 1.6)
    w_2 = 2 * PI / L_2
    c = Clip(L_2, True)
    if legs:
        stride = 22 if wood else 26
        for s, ph in (("left", 0.0), ("right", PI)):
            c.rot(f"leg_{s}", lambda t, ph=ph: [3 + stride * S(w_2 * t + ph), 0, 0])
            # knee folds while the leg swings forward, straight while planted
            c.rot(f"shin_{s}", lambda t, ph=ph: [-(8 + 42 * max(0.0, S(w_2 * t + ph + 1.25)) ** 1.3), 0, 0])
        root_bob(c, lambda t: -1.6 * abs(C(w_2 * t)))
        if has("root") and not wood:
            c.rot("root", lambda t: [0, 3 * S(w_2 * t), 2.2 * S(w_2 * t)])
    else:
        root_bob(c, lambda t: 1.6 * S(2 * w_2 * t))  # hovering glide-walk
    chest_head(c, lambda t: [-4 - 1.5 * S(2 * w_2 * t), -7 * S(w_2 * t), 1.5 * S(w_2 * t)], 0.7,
               lambda t: [1.5 * S(2 * w_2 * t + 0.5), 0, 0])
    if arms:
        for s, ph in (("left", PI), ("right", 0.0)):
            amp = 20 if wood else (12 if swords else 16)
            c.rot(f"arm_{s}", side_fn(lambda t, ph=ph, a=amp: add(GUARD, [a * S(w_2 * t + ph), 0, 2 * S(w_2 * t + ph)]), s))
            # heavy forearms lag a fifth of a stride behind the shoulder
            c.rot(f"forearm_{s}", side_fn(lambda t, ph=ph: add(GFORE, [-10 + 12 * max(0.0, S(w_2 * t + ph - 0.9)), 0, 0]), s))
            c.rot(f"hand_{s}", side_fn(lambda t, ph=ph: add(GHAND, [6 * S(w_2 * t + ph - 1.6), 0, 0]), s))
            if swords:
                c.rot(f"sword_{s}", side_fn(lambda t, ph=ph: [-6 + 5 * S(w_2 * t + ph - 1.2), 0, 0], s))
    if wings:
        for s in ("left", "right"):
            c.rot(f"wing_{s}", side_fn(lambda t: [2 * S(2 * w_2 * t), -14, 4 + 4 * S(2 * w_2 * t - 0.6)], s))
            c.rot(f"wing_tip_{s}", side_fn(lambda t: [0, -8, 5 * S(2 * w_2 * t - 1.5)], s))
    secondary(c, lambda t: 5 * S(2 * w_2 * t))
    clips["walk"] = c

    # ================= run (sprint) =================
    L_3 = 0.7
    w_3 = 2 * PI / L_3
    c = Clip(L_3, True)
    if legs:
        for s, ph in (("left", 0.0), ("right", PI)):
            c.rot(f"leg_{s}", lambda t, ph=ph: [8 + 42 * S(w_3 * t + ph), 0, 0])
            c.rot(f"shin_{s}", lambda t, ph=ph: [-(18 + 78 * max(0.0, S(w_3 * t + ph + 1.15)) ** 1.2), 0, 0])
        root_bob(c, lambda t: 2.6 * abs(S(w_3 * t)) - 2.2)
        if has("root") and not wood:
            c.rot("root", lambda t: [0, 5 * S(w_3 * t), 3 * S(w_3 * t)])
        lean_run = -15
    else:
        root_bob(c, lambda t: 1.2 * S(2 * w_3 * t))
        lean_run = -22  # legless forms surge forward on their flame skirt
    chest_head(c, lambda t: [lean_run - 2.5 * S(2 * w_3 * t), -11 * S(w_3 * t), 2 * S(w_3 * t)], 0.75,
               lambda t: [-lean_run * 0.55 + 2 * S(2 * w_3 * t + 0.4), 0, 0])
    if arms:
        for s, ph in (("left", PI), ("right", 0.0)):
            if swords:
                # blades trail low and back, arms pump short
                c.rot(f"arm_{s}", side_fn(lambda t, ph=ph: [-8 + 32 * S(w_3 * t + ph), 4, 16 + 3 * S(w_3 * t + ph)], s))
                c.rot(f"forearm_{s}", side_fn(lambda t, ph=ph: [34 + 14 * S(w_3 * t + ph - 0.7), 0, 0], s))
                c.rot(f"sword_{s}", side_fn(lambda t, ph=ph: [40 + 6 * S(w_3 * t + ph - 1.1), 0, 6], s))  # +X tips the blade back: trailing
            else:
                c.rot(f"arm_{s}", side_fn(lambda t, ph=ph: [18 + 48 * S(w_3 * t + ph), 6, 12 + 4 * S(w_3 * t + ph)], s))
                c.rot(f"forearm_{s}", side_fn(lambda t, ph=ph: [78 + 18 * S(w_3 * t + ph - 0.6), 0, 0], s))
            c.rot(f"hand_{s}", side_fn(lambda t, ph=ph: add(GHAND, [8 * S(w_3 * t + ph - 1.4), 0, 0]), s))
    if wings:
        for s in ("left", "right"):
            c.rot(f"wing_{s}", side_fn(lambda t: [-12, -26, -8 + 5 * S(2 * w_3 * t)], s))
            c.rot(f"wing_tip_{s}", side_fn(lambda t: [0, -18, 9 * S(2 * w_3 * t - 1.3)], s))
    secondary(c, lambda t: -14 + 6 * S(2 * w_3 * t))
    clips["run"] = c

    # ================= punches / sword slashes =================
    for side in ("left", "right"):
        other = "right" if side == "left" else "left"
        sg = 1 if side == "left" else -1
        c = Clip(PUNCH, False)
        if swords:
            tw = 22 * sg
            # the shoulder drives the cut: arm rises high and out to the side, then sweeps down across the body;
            # the elbow opens during the sweep, the wrist only finishes it
            arm = [(0, GUARD), (0.14, [160, -34, 58], "out"), (0.2, [150, -26, 52]), (0.27, [104, 8, 18], "in"),
                   (0.36, [34, 38, -26]), (0.44, [28, 36, -24]), (0.6, GUARD)]  # mid-cut in front of the chest at contact (0.3 s)
            fore = [(0, GFORE), (0.14, [64, 0, 0], "out"), (0.2, [56, 0, 0]), (0.27, [14, 0, 0], "in"),
                    (0.36, [10, 0, 0]), (0.44, [16, 0, 0]), (0.6, GFORE)]
            # The katana sits ~90 deg to the forearm at rest. During the swing the wrist and grip roll the
            # blade from cocked back over the shoulder to straight out along the arm at contact, so the
            # blade itself travels forward and strikes instead of staying upright. -X tips the blade forward.
            hand = [(0, GHAND), (0.14, [10, 0, 0]), (0.2, [12, 0, 0]), (0.27, [-14, 0, 0], "in"), (0.36, [-24, 0, 0]), (0.6, GHAND)]
            blade = [(0, [0, 0, 0]), (0.14, [28, 0, 0], "out"), (0.2, [32, 0, 0]), (0.27, [-44, 0, 0], "in"),
                     (0.33, [-80, 0, 0], "out"), (0.44, [-92, 0, 0]), (0.6, [0, 0, 0])]
            off_arm = [(0, GUARD), (0.14, [44, 0, 18]), (0.3, [-16, 0, 24], "out"), (0.45, [-10, 0, 22]), (0.6, GUARD)]
            off_fore = [(0, GFORE), (0.14, [30, 0, 0]), (0.3, [64, 0, 0]), (0.6, GFORE)]
            off_blade = [(0, [0, 0, 0]), (0.3, [-38, 0, 0]), (0.6, [0, 0, 0])]
            chest = [(0, [0, 0, 0]), (0.13, [8, -tw * 1.0, -4 * sg], "out"), (0.2, [9, -tw * 1.15, -5 * sg]),
                     (0.3, [-12, tw * 1.15, 5 * sg], "in"), (0.4, [-11, tw * 1.25, 4 * sg]), (0.6, [0, 0, 0])]
            bob = [(0, [0, 0, 0]), (0.13, [0, 1.6, 0]), (0.3, [0, -3.2, 0], "in"), (0.45, [0, -2.4, 0]), (0.6, [0, 0, 0])]
        else:
            tw = 22 * sg
            # whole-body punch: shoulder and chest wind back, elbow tightly closed; the arm then swings in
            # from wide at the side while the elbow opens, landing straight on the target at 0.3 s
            arm = [(0, GUARD), (0.14, [-40, -24, 42], "out"), (0.21, [30, -16, 58], "in"), (0.27, [80, 6, 18]),
                   (0.3, [90, 14, 0], "out"), (0.4, [88, 12, 2]), (0.6, GUARD)]
            fore = [(0, GFORE), (0.14, [118, 0, 0], "out"), (0.21, [92, 0, 0]), (0.27, [38, 0, 0]),
                    (0.3, [4, 0, 0], "out"), (0.4, [6, 0, 0]), (0.6, GFORE)]
            hand = [(0, GHAND), (0.14, [24, 0, 0]), (0.3, [-8, 0, 0], "out"), (0.4, [-4, 0, 0]), (0.6, GHAND)]
            blade = off_blade = None
            off_arm = [(0, GUARD), (0.14, [50, 4, 8]), (0.3, [-12, 0, 16], "out"), (0.42, [-8, 0, 14]), (0.6, GUARD)]
            off_fore = [(0, GFORE), (0.14, [42, 0, 0]), (0.3, [98, 0, 0], "out"), (0.6, GFORE)]
            chest = [(0, [0, 0, 0]), (0.14, [7, -tw * 1.1, -4 * sg], "out"), (0.21, [2, -tw * 0.2, 0], "in"),
                     (0.3, [-10, tw * 1.1, 4 * sg], "out"), (0.42, [-8, tw, 3 * sg]), (0.6, [0, 0, 0])]
            bob = [(0, [0, 0, 0]), (0.14, [0, -1.2, 0]), (0.3, [0, -2.8, 0], "out"), (0.42, [0, -2.2, 0]), (0.6, [0, 0, 0])]

        def shake(t, start=0.3):
            d = t - start
            return 0.0 if d < 0 or d > 0.16 else 2.2 * S(90 * d) * math.exp(-14 * d)

        if arms:
            c.rot(f"arm_{side}", side_fn(lambda t, k=arm: add(keys(k, t), [shake(t), 0, 0]), side))
            c.rot(f"forearm_{side}", side_fn(lambda t, k=fore: keys(k, t), side))
            c.rot(f"hand_{side}", side_fn(lambda t, k=hand: keys(k, t), side))
            c.rot(f"arm_{other}", side_fn(lambda t, k=off_arm: keys(k, t), other))
            c.rot(f"forearm_{other}", side_fn(lambda t, k=off_fore: keys(k, t), other))
            c.rot(f"hand_{other}", side_fn(lambda t: GHAND, other))
            if swords:
                c.rot(f"sword_{side}", side_fn(lambda t, k=blade: keys(k, t), side))
                c.rot(f"sword_{other}", side_fn(lambda t, k=off_blade: keys(k, t), other))
        chest_head(c, lambda t, k=chest: add(keys(k, t), [-shake(t) * 0.6, 0, 0]), 0.6)
        root_bob(c, lambda t, k=bob: keys(k, t)[1])
        if has("root") and not wood:  # turning the whole Wood Human would swing the rider off the nose
            c.rot("root", lambda t, tw=tw: keys([(0, [0, 0, 0]), (0.13, [0, -tw * 0.2, 0]), (0.3, [0, tw * 0.3, 0], "in"), (0.6, [0, 0, 0])], t))
        if legs:
            lunge = 30 if swords else 22
            c.rot(f"leg_{side}", lambda t, l=lunge: keys([(0, [0, 0, 0]), (0.13, [-6, 0, 0]), (0.3, [l, 0, 0], "in"), (0.45, [l - 2, 0, 0]), (0.6, [0, 0, 0])], t))
            c.rot(f"shin_{side}", lambda t, l=lunge: keys([(0, [-3, 0, 0]), (0.13, [-14, 0, 0]), (0.3, [-l * 1.1, 0, 0], "in"), (0.45, [-l, 0, 0]), (0.6, [-3, 0, 0])], t))
            c.rot(f"leg_{other}", lambda t: keys([(0, [0, 0, 0]), (0.13, [6, 0, 0]), (0.3, [-20, 0, 0], "in"), (0.45, [-18, 0, 0]), (0.6, [0, 0, 0])], t))
            c.rot(f"shin_{other}", lambda t: keys([(0, [-3, 0, 0]), (0.3, [-12, 0, 0]), (0.6, [-3, 0, 0])], t))
        if wings:
            for s in ("left", "right"):
                c.rot(f"wing_{s}", side_fn(lambda t: keys([(0, [0, -10, 8]), (0.13, [-6, -4, 30], "out"), (0.32, [10, -18, -12], "in"), (0.6, [0, -10, 8])], t), s))
                c.rot(f"wing_tip_{s}", side_fn(lambda t: keys([(0, [0, -6, 0]), (0.18, [0, -2, 22]), (0.38, [0, -14, -16], "in"), (0.6, [0, -6, 0])], t), s))
        secondary(c, lambda t, k=chest: keys(k, t)[0] * 1.2 - abs(keys(k, t)[1]) * 0.3)
        clips[f"{side}_punch"] = c

    # ================= two-handed dive =================
    up = [162, -6, 16]
    c = Clip(0.4, False)
    if arms:
        for s in ("left", "right"):
            c.rot(f"arm_{s}", side_fn(lambda t: keys([(0, GUARD), (0.4, up, "out")], t), s))
            c.rot(f"forearm_{s}", side_fn(lambda t: keys([(0, GFORE), (0.4, [42, 0, 0], "out")], t), s))
            c.rot(f"hand_{s}", side_fn(lambda t: keys([(0, GHAND), (0.4, [-20, 0, 0])], t), s))
            if swords:
                c.rot(f"sword_{s}", side_fn(lambda t: keys([(0, [0, 0, 0]), (0.4, [-30, 0, 0])], t), s))
    chest_head(c, lambda t: keys([(0, [0, 0, 0]), (0.4, [12, 0, 0], "out")], t), 0.5)
    root_bob(c, lambda t: keys([(0, [0, 0, 0]), (0.4, [0, 3, 0], "out")], t)[1])
    if legs:
        for s in ("left", "right"):
            c.rot(f"leg_{s}", lambda t: keys([(0, [0, 0, 0]), (0.4, [42, 0, 0], "out")], t))
            c.rot(f"shin_{s}", lambda t: keys([(0, [0, 0, 0]), (0.4, [-80, 0, 0], "out")], t))
    if wings:
        for s in ("left", "right"):
            c.rot(f"wing_{s}", side_fn(lambda t: keys([(0, [0, -10, 8]), (0.4, [-8, -2, 46], "out")], t), s))
            c.rot(f"wing_tip_{s}", side_fn(lambda t: keys([(0, [0, -6, 0]), (0.4, [0, 0, 18])], t), s))
    secondary(c, lambda t: keys([(0, [0, 0, 0]), (0.4, [10, 0, 0])], t)[0])
    clips["dive_prepare"] = c

    down = [70, -14, -24]
    c = Clip(1.0, False)
    if arms:
        for s in ("left", "right"):
            c.rot(f"arm_{s}", side_fn(lambda t: keys([(0, up), (0.22, down, "in")], t), s))
            c.rot(f"forearm_{s}", side_fn(lambda t: keys([(0, [42, 0, 0]), (0.22, [4, 0, 0], "in")], t), s))
            c.rot(f"hand_{s}", side_fn(lambda t: keys([(0, [-20, 0, 0]), (0.22, [-14, 0, 0])], t), s))
            if swords:
                c.rot(f"sword_{s}", side_fn(lambda t: keys([(0, [-30, 0, 0]), (0.22, [-125, 0, 0], "in")], t), s))  # blades drive down along the arms
    chest_head(c, lambda t: keys([(0, [12, 0, 0]), (0.22, [-28, 0, 0], "in")], t), 0.5)
    if legs:
        for s in ("left", "right"):
            c.rot(f"leg_{s}", lambda t: keys([(0, [42, 0, 0]), (0.25, [-22, 0, 0])], t))
            c.rot(f"shin_{s}", lambda t: keys([(0, [-80, 0, 0]), (0.25, [-10, 0, 0])], t))
    if wings:
        for s in ("left", "right"):
            c.rot(f"wing_{s}", side_fn(lambda t: keys([(0, [-8, -2, 46]), (0.25, [-18, -34, -30], "in")], t), s))
            c.rot(f"wing_tip_{s}", side_fn(lambda t: keys([(0, [0, 0, 18]), (0.3, [0, -22, -20])], t), s))
    secondary(c, lambda t: -18 + 3 * S(2 * PI * t * 4))
    clips["dive"] = c

    c = Clip(0.8, False)
    if arms:
        for s in ("left", "right"):
            c.rot(f"arm_{s}", side_fn(lambda t: keys([(0, down), (0.2, [44, 0, 26], "out"), (0.8, GUARD)], t), s))
            c.rot(f"forearm_{s}", side_fn(lambda t: keys([(0, [4, 0, 0]), (0.2, [20, 0, 0]), (0.8, GFORE)], t), s))
            c.rot(f"hand_{s}", side_fn(lambda t: keys([(0, [20, 0, 0]), (0.8, GHAND)], t), s))
            if swords:
                c.rot(f"sword_{s}", side_fn(lambda t: keys([(0, [-125, 0, 0]), (0.25, [-80, 0, 0]), (0.8, [0, 0, 0])], t), s))
    chest_head(c, lambda t: keys([(0, [-28, 0, 0]), (0.08, [-32, 0, 0], "out"), (0.3, [-10, 0, 0]), (0.8, [0, 0, 0])], t), 0.5)
    root_bob(c, lambda t: keys([(0, [0, -5, 0]), (0.08, [0, -7, 0], "out"), (0.35, [0, -2, 0]), (0.8, [0, 0, 0])], t)[1])
    if legs:
        for s in ("left", "right"):
            c.rot(f"leg_{s}", lambda t: keys([(0, [-22, 0, 0]), (0.1, [48, 0, 0], "out"), (0.8, [0, 0, 0])], t))
            c.rot(f"shin_{s}", lambda t: keys([(0, [-10, 0, 0]), (0.1, [-84, 0, 0], "out"), (0.8, [-3, 0, 0])], t))
    if wings:
        for s in ("left", "right"):
            c.rot(f"wing_{s}", side_fn(lambda t: keys([(0, [-18, -34, -30]), (0.12, [0, -10, -40], "out"), (0.8, [0, -10, 8])], t), s))
            c.rot(f"wing_tip_{s}", side_fn(lambda t: keys([(0, [0, -22, -20]), (0.2, [0, -6, -28]), (0.8, [0, -6, 0])], t), s))
    secondary(c, lambda t: keys([(0, [-18, 0, 0]), (0.15, [14, 0, 0]), (0.8, [0, 0, 0])], t)[0])
    clips["recover"] = c

    # ================= airborne =================
    L_6 = 0.6
    w_6 = 2 * PI / L_6
    c = Clip(L_6, True)
    if arms:
        for s, ph in (("left", 0.0), ("right", 0.9)):
            c.rot(f"arm_{s}", side_fn(lambda t, ph=ph: [-6 + 6 * S(w_6 * t + ph), 0, 32 + 6 * S(w_6 * t + ph)], s))
            c.rot(f"forearm_{s}", side_fn(lambda t, ph=ph: [28 + 6 * S(w_6 * t + ph - 0.6), 0, 0], s))
    if legs:
        for s, a in (("left", 36), ("right", 14)):
            c.rot(f"leg_{s}", lambda t, a=a: [a + 3 * S(w_6 * t), 0, 0])
            c.rot(f"shin_{s}", lambda t, a=a: [-a * 1.8 - 4 * S(w_6 * t + 0.5), 0, 0])
    chest_head(c, lambda t: [-5 + 1.5 * S(w_6 * t), 0, 0], 0.5)
    if wings:
        for s in ("left", "right"):
            c.rot(f"wing_{s}", side_fn(lambda t: [4 * S(w_6 * t), -6, 18 + 12 * S(w_6 * t)], s))
            c.rot(f"wing_tip_{s}", side_fn(lambda t: [0, -4, 9 * S(w_6 * t - 1.0)], s))
    secondary(c, lambda t: 8 + 4 * S(w_6 * t))
    clips["jump"] = c

    # wingbeat: fast powered downstroke (40 %), folding upstroke, tip lag, body lift after each stroke
    L_wb = 0.8
    c = Clip(L_wb, True)

    def wing_z(t):
        u = (t / L_wb) % 1.0
        if u < 0.4:
            return 42 - 76 * EASE["smooth"](u / 0.4)
        return -34 + 76 * EASE["smooth"]((u - 0.4) / 0.6)

    def wing_fold(t):
        u = (t / L_wb) % 1.0
        return 0.0 if u < 0.4 else S(PI * (u - 0.4) / 0.6)

    w_wb = 2 * PI / L_wb
    if wings:
        for s in ("left", "right"):
            c.rot(f"wing_{s}", side_fn(lambda t: [8 * S(w_wb * t) - 3, -8 - 16 * wing_fold(t), wing_z(t)], s))
            c.rot(f"wing_tip_{s}", side_fn(lambda t: [0, -4 - 22 * wing_fold(t), 0.85 * (wing_z(t - 0.1) - wing_z(t))], s))
    chest_head(c, lambda t: [-6 + 5 * S(w_wb * t + PI / 2), 0, 0], 0.6)
    root_bob(c, lambda t: 3 * S(w_wb * (t - 0.12)))
    if arms:
        for s in ("left", "right"):
            c.rot(f"arm_{s}", side_fn(lambda t: [12, 0, 24 + 7 * S(w_wb * (t - 0.18))], s))
            c.rot(f"forearm_{s}", side_fn(lambda t: [30 + 5 * S(w_wb * (t - 0.3)), 0, 0], s))
            if swords:
                c.rot(f"sword_{s}", side_fn(lambda t: [-18 + 5 * S(w_wb * (t - 0.35)), 0, 0], s))
    if legs:
        for s, ph in (("left", 0.0), ("right", 0.5)):
            c.rot(f"leg_{s}", lambda t, ph=ph: [10 + 7 * S(w_wb * (t - 0.22) + ph), 0, 0])
            c.rot(f"shin_{s}", lambda t, ph=ph: [-20 - 9 * S(w_wb * (t - 0.32) + ph), 0, 0])
    secondary(c, lambda t: 8 * S(w_wb * (t - 0.3)))
    clips["wingbeat"] = c

    L_gl = 2.4
    w_gl = 2 * PI / L_gl
    c = Clip(L_gl, True)
    if wings:
        for s, ph in (("left", 0.0), ("right", PI)):
            c.rot(f"wing_{s}", side_fn(lambda t, ph=ph: [-6, -2, -2 + 3 * S(w_gl * t) + 2.5 * S(w_gl * t + ph)], s))
            c.rot(f"wing_tip_{s}", side_fn(lambda t, ph=ph: [0, 0, 7 + 2.5 * S(w_gl * t + ph + 0.7)], s))
    chest_head(c, lambda t: [-22 + 2 * S(w_gl * t), 0, 4 * S(w_gl * t)], 0.0, lambda t: [16, 0, -4 * S(w_gl * t)])
    if has("root") and not wood:
        c.rot("root", lambda t: [0, 0, 6 * S(w_gl * t)])
    if arms:
        for s in ("left", "right"):
            c.rot(f"arm_{s}", side_fn(lambda t: [-30, 0, 18 + 2 * S(w_gl * t)], s))
            c.rot(f"forearm_{s}", side_fn(lambda t: [14, 0, 0], s))
            if swords:
                c.rot(f"sword_{s}", side_fn(lambda t: [-30, 0, 0], s))
    if legs:
        for s, ph in (("left", 0.0), ("right", 1.4)):
            c.rot(f"leg_{s}", lambda t, ph=ph: [-24 + 3 * S(w_gl * t + ph), 0, 0])
            c.rot(f"shin_{s}", lambda t, ph=ph: [-10 - 3 * S(w_gl * t + ph + 0.5), 0, 0])
    secondary(c, lambda t: -34 + 5 * S(3 * w_gl * t))
    clips["glide"] = c

    c = Clip(0.4, False)  # landing: one 8-tick impact, never visibly looped
    if arms:
        for s in ("left", "right"):
            c.rot(f"arm_{s}", side_fn(lambda t: keys([(0, [30, 0, 40]), (0.15, [36, 0, 44], "out"), (0.4, [24, 0, 26])], t), s))
            c.rot(f"forearm_{s}", side_fn(lambda t: keys([(0, [20, 0, 0]), (0.4, GFORE)], t), s))
    if legs:
        for s in ("left", "right"):
            c.rot(f"leg_{s}", lambda t: keys([(0, [50, 0, 0]), (0.12, [56, 0, 0], "out"), (0.4, [20, 0, 0])], t))
            c.rot(f"shin_{s}", lambda t: keys([(0, [-82, 0, 0]), (0.12, [-92, 0, 0], "out"), (0.4, [-34, 0, 0])], t))
    chest_head(c, lambda t: keys([(0, [-16, 0, 0]), (0.12, [-20, 0, 0], "out"), (0.4, [-6, 0, 0])], t), 0.6)
    root_bob(c, lambda t: keys([(0, [0, -5, 0]), (0.12, [0, -6.5, 0], "out"), (0.4, [0, -2, 0])], t)[1])
    if wings:
        for s in ("left", "right"):
            c.rot(f"wing_{s}", side_fn(lambda t: keys([(0, [0, -6, -28]), (0.15, [0, -8, -34], "out"), (0.4, [0, -10, 4])], t), s))
            c.rot(f"wing_tip_{s}", side_fn(lambda t: keys([(0, [0, -4, -20]), (0.2, [0, -6, -8]), (0.4, [0, -6, 0])], t), s))
    secondary(c, lambda t: keys([(0, [16, 0, 0]), (0.2, [-8, 0, 0]), (0.4, [0, 0, 0])], t)[0])
    clips["landing"] = c
    return clips


def dragon_clips():
    """The free dragon only needs a living jaw; its body motion is procedural in the renderer."""
    c = Clip(1.2, True)
    w = 2 * PI / 1.2
    c.rot("jaw", lambda t: [-(6 + 22 * max(0.0, S(w * t)) ** 3), 0, 0])
    c.rot("head", lambda t: [3 * S(w * t + 1), 0, 2 * S(w * t)])
    return {"idle": c}


def export(clips):
    out = {"format_version": "1.8.0", "animations": {}}
    for name, c in clips.items():
        n = int(round(c.length * FPS))
        bones = {}
        for bone in list(c.channels) + [b for b in c.positions if b not in c.channels]:
            fn = c.channels.get(bone, lambda t: [0, 0, 0])
            frames, pframes = {}, {}
            for i in range(n + 1):
                t = i / FPS
                v = fn(t)
                # Bedrock/GeckoLib files store X and Y rotation negated relative to Blockbench's editor view
                frames[f"{t:.2f}"] = [round(-float(v[0]), 3), round(-float(v[1]), 3), round(float(v[2]), 3)]
                if bone in c.positions:
                    p = c.positions[bone](t)
                    pframes[f"{t:.2f}"] = [0, round(float(p[1]), 3), 0]  # vertical only: no axis-sign ambiguity
            bones[bone] = {"rotation": frames}
            if pframes:
                bones[bone]["position"] = pframes
        entry = {"animation_length": c.length, "bones": bones}
        entry["loop"] = True if c.loop else "hold_on_last_frame"
        out["animations"][f"animation.avatar.{name}"] = entry
    return out


def self_check(clips, bones):
    for name, c in clips.items():
        for b in list(c.channels) + list(c.positions):
            assert b in bones, (name, b)
        for b, fn in c.channels.items():
            for i in range(int(round(c.length * FPS)) + 1):
                assert all(math.isfinite(x) for x in fn(i / FPS)), (name, b)
        if c.loop:  # whole-cycle loops: last frame must meet the first
            for b, fn in c.channels.items():
                a, z = fn(0), fn(c.length)
                assert max(abs(a[i] - z[i]) for i in range(3)) < 1.5, ("seam", name, b, a, z)


if __name__ == "__main__":
    batch = json.load(open(sys.argv[1], encoding="utf-8"))
    bones = [g["name"] for g in batch["create_groups"]]
    clips = dragon_clips() if sys.argv[3] == "dragon" else build(bones, sys.argv[3])
    self_check(clips, set(bones))
    json.dump(export(clips), open(sys.argv[2], "w", encoding="utf-8"))
    print(len(bones), "bones,", len(clips), "clips ->", sys.argv[2])
