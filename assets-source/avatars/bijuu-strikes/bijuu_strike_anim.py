"""Whole-body melee clips for the controlled/full Bijuu forms (27 Oct 2026, user request).

python bijuu_strike_anim.py [resources/assets/naruto_shinobi_nations]

Rewrites only animation.bijuu.attack_primary (right front limb) and attack_secondary (left front
limb) in animations/bijuu/<type>.animation.json; every other clip is left untouched. Saiken and
Chomei have no striking limbs and are skipped. Upright Bijuu throw a punch (wind back, swing in
wide, extend); four-legged ones rear up and slam a paw/hoof down. Body twist, head, the bracing
limb, rear legs, tails and a root lunge all move with it, sampled at 20 Hz.

Authored in Blockbench editor convention (+X swings a hanging limb forward, -X leans an upright
bone forward); the file stores X and Y negated. right_* limbs sit on +X in the file, which the
editor shows on -X, so values are authored for an editor +X limb and the right side mirrors Y and Z
(checked in Blockbench: wind-up pulls the striking shoulder back, the hit drives it forward).
"""
import json, math, os, sys

FPS, LENGTH, CONTACT = 20, 0.62, 0.34
UPRIGHT = {"son_goku", "shukaku", "gyuki", "juubi"}
FOUR_LEGGED = {"kurama", "matatabi", "kokuo", "isobu"}
EASE = {"smooth": lambda t: t * t * (3 - 2 * t), "out": lambda t: 1 - (1 - t) ** 3, "in": lambda t: t ** 3}


def keys(points, t):
    if t <= points[0][0]:
        return list(points[0][1])
    for p0, p1 in zip(points, points[1:]):
        if t <= p1[0]:
            k = EASE[p1[2] if len(p1) > 2 else "smooth"](max(0.0, min(1.0, (t - p0[0]) / (p1[0] - p0[0]))))
            return [p0[1][i] + (p1[1][i] - p0[1][i]) * k for i in range(3)]
    return list(points[-1][1])


def shake(t):
    d = t - CONTACT
    return 0.0 if d < 0 or d > 0.16 else 3.0 * math.sin(90 * d) * math.exp(-14 * d)


def clip(kind, side):
    s = -1 if side == "right" else 1
    other = "left" if side == "right" else "right"
    mirror = lambda v: [v[0], v[1] * s, v[2] * s]
    ch = {}
    if kind in UPRIGHT:
        tw = 20
        ch[f"{side}_front_leg"] = [(0, [0, 0, 0]), (0.18, [-40, -10, 30], "out"), (0.27, [40, 0, 45], "in"),
                                   (0.34, [95, 8, 5], "out"), (0.44, [92, 8, 6]), (0.62, [0, 0, 0])]
        ch[f"{other}_front_leg"] = [(0, [0, 0, 0]), (0.18, [45, 0, -10]), (0.34, [-20, 0, -12], "out"), (0.62, [0, 0, 0])]
        body = [(0, [0, 0, 0]), (0.18, [6, -tw * 1.1, -4], "out"), (0.27, [0, -tw * 0.2, 0], "in"),
                (0.34, [-10, tw * 1.1, 4], "out"), (0.46, [-8, tw, 3]), (0.62, [0, 0, 0])]
    else:
        tw = 14
        ch[f"{side}_front_leg"] = [(0, [0, 0, 0]), (0.18, [75, 0, 18], "out"), (0.26, [70, 0, 16]),
                                   (0.34, [-10, 0, -8], "in"), (0.44, [-6, 0, -6]), (0.62, [0, 0, 0])]
        ch[f"{other}_front_leg"] = [(0, [0, 0, 0]), (0.18, [-8, 0, 0]), (0.34, [12, 0, 0], "in"), (0.62, [0, 0, 0])]
        for r in ("left", "right"):
            ch[f"{r}_rear_leg"] = [(0, [0, 0, 0]), (0.18, [-10, 0, 0]), (0.34, [14, 0, 0], "in"), (0.62, [0, 0, 0])]
        body = [(0, [0, 0, 0]), (0.18, [10, -tw, -4], "out"), (0.34, [-12, tw, 5], "in"), (0.45, [-10, tw * 0.9, 4]), (0.62, [0, 0, 0])]
    ch["body"] = body
    ch["head"] = [(t, [-v[0] * 0.6, -v[1] * 0.5, 0], *e) for (t, v, *e) in body]  # keeps the gaze on the target
    ch["tails"] = [(0, [0, 0, 0]), (0.18, [-10, -30, 0]), (0.36, [12, 40, 0]), (0.5, [4, 10, 0]), (0.62, [0, 0, 0])]
    ch["appendages"] = [(0, [0, 0, 0]), (0.2, [0, -10, 0]), (0.38, [0, 14, 0]), (0.62, [0, 0, 0])]

    bones = {}
    n = int(round(LENGTH * FPS))
    for bone, pts in ch.items():
        limb = bone == f"{side}_front_leg"
        frames = {}
        for i in range(n + 1):
            t = i / FPS
            v = mirror(keys(pts, t))
            if limb:
                v[0] += shake(t)
            frames[f"{t:.2f}"] = [round(-v[0], 3), round(-v[1], 3), round(v[2], 3)]
            assert all(math.isfinite(x) for x in frames[f"{t:.2f}"]), (kind, bone)
        bones[bone] = {"rotation": frames}
    # lunge: same file-space sign as the hand-made clip it replaces (back on wind-up, forward on the hit)
    lunge = [(0, [0, 0, 0]), (0.18, [0, 1.5, -2.5]), (0.34, [0, -1.2, 4.0], "in"), (0.62, [0, 0, 0])]
    bones.setdefault("root", {})["position"] = {f"{i / FPS:.2f}": [round(x, 3) for x in keys(lunge, i / FPS)] for i in range(n + 1)}
    return {"loop": False, "animation_length": LENGTH, "bones": bones}


def main(root):
    for kind in sorted(UPRIGHT | FOUR_LEGGED):
        path = os.path.join(root, "animations", "bijuu", f"{kind}.animation.json")
        data = json.load(open(path, encoding="utf-8"))
        geo = json.load(open(os.path.join(root, "geo", "bijuu", f"{kind}.geo.json"), encoding="utf-8"))
        names = {b["name"] for b in geo["minecraft:geometry"][0]["bones"]}
        for name, side in (("attack_primary", "right"), ("attack_secondary", "left")):
            c = clip(kind, side)
            missing = set(c["bones"]) - names
            assert not missing, (kind, missing)
            data["animations"][f"animation.bijuu.{name}"] = c
        json.dump(data, open(path, "w", encoding="utf-8"))
        print(kind, "ok")


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(here, "../../../src/main/resources/assets/naruto_shinobi_nations"))
