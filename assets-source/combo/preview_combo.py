"""Draws every key pose of the combo (make_combo.HITS) on a plain vanilla player model, to check the blows by eye
before the game: each row one blow, each pose seen from the front three-quarter and from the side.

Run: python assets-source/combo/preview_combo.py  ->  assets-source/combo/preview/combo_sheet.png
Same parenting as client/ShinobiComboPose: the root turns everything about the hips, the body bone turns the upper body
(head, arms) about the hips too, the elbows fold the forearm forward and the knees fold the shin back at mid-limb.
Model space as vanilla: y down, -z forward, the right arm at x -5.
"""
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
from make_combo import COMBOS, GUARD  # noqa: E402

OUT = os.path.join(os.path.dirname(__file__), "preview", "combo_sheet.png")
SKIN, SHIRT, PANTS, HAIR = (222, 176, 140), (60, 90, 160), (50, 50, 70), (40, 30, 25)


def rx(a, p):
    x, y, z = p
    return (x, y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a))


def ry(a, p):
    x, y, z = p
    return (x * math.cos(a) + z * math.sin(a), y, -x * math.sin(a) + z * math.cos(a))


def rz(a, p):
    x, y, z = p
    return (x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a), z)


def orient(deg):
    """rotationZYX(z, y, x) as vanilla ModelPart applies it: x first, then y, then z."""
    x, y, z = (math.radians(a) for a in deg)
    return lambda p: rz(z, ry(y, rx(x, p)))


def box(o, s):
    x0, y0, z0 = o
    x1, y1, z1 = x0 + s[0], y0 + s[1], z0 + s[2]
    c = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
    return [[c[i] for i in f] for f in ((0, 1, 2, 3), (5, 4, 7, 6), (4, 0, 3, 7), (1, 5, 6, 2), (4, 5, 1, 0), (3, 2, 6, 7))]


def body_quads(p):
    """The posed model as (polygon in model space, colour) list."""
    hips = orient(p["root"])
    upper = lambda v: hips(orient(p["body"])(v))   # noqa: E731
    lift = -p["lift"]
    quads = []

    def part(parent, pivot, local, boxes):
        rot = orient(local)
        for o, s, col, hinge, bend in boxes:
            for face in box(o, s):
                pts = []
                for v in face:
                    if hinge is not None:   # the lower half folds about the hinge, along x
                        v = rx(math.radians(bend), (v[0], v[1] - hinge, v[2]))
                        v = (v[0], v[1] + hinge, v[2])
                    w = rot(v)
                    w = parent((w[0] + pivot[0], w[1] + pivot[1] - 12, w[2] + pivot[2]))
                    pts.append((w[0], w[1] + 12 + lift, w[2]))
                quads.append((pts, col))

    part(upper, (0, 0, 0), (0, 0, 0), [((-4, 0, -2), (8, 12, 4), SHIRT, None, 0)])
    part(upper, (0, 0, 0), (0, 0, 0), [((-4, -8, -4), (8, 8, 8), SKIN, None, 0), ((-4.2, -8.4, -4.2), (8.4, 3, 8.4), HAIR, None, 0)])
    for side, x, sgn in (("right", -5, -1), ("left", 5, 1)):
        a, e = p["arm_" + side], p["elbow_" + side]
        ox = -3 if sgn < 0 else -1
        part(upper, (x, 2, 0), a, [((ox, -2, -2), (4, 6, 4), SHIRT, None, 0), ((ox, 4, -2), (4, 6, 4), SKIN, 4, -e)])
        l, k = p["leg_" + side], p["knee_" + side]
        part(hips, (sgn * 1.9, 12, 0), l, [((-2, 0, -2), (4, 6, 4), PANTS, None, 0), ((-2, 6, -2), (4, 6, 4), PANTS, 6, k)])
    return quads


def render(p, yaw, size=(150, 190), scale=5.0):
    ya, pa = math.radians(yaw), math.radians(14)
    out = Image.new("RGB", size, (58, 64, 76))
    d = ImageDraw.Draw(out)
    drawn = []
    for pts, col in body_quads(p):
        view = [rx(pa, ry(ya, v)) for v in pts]
        (ax, ay, az), (bx, by, bz), (cx, cy, cz) = view[0], view[1], view[2]
        nz = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
        if nz <= 0:
            continue   # facing away
        nx = (by - ay) * (cz - az) - (bz - az) * (cy - ay)
        ny = (bz - az) * (cx - ax) - (bx - ax) * (cz - az)
        n = math.sqrt(nx * nx + ny * ny + nz * nz) or 1
        light = 0.55 + 0.45 * max(0, (-ny * 0.5 + nz * 0.8 - nx * 0.3) / n)
        drawn.append((sum(v[2] for v in view) / 4, [(size[0] / 2 + v[0] * scale, size[1] * 0.42 + v[1] * scale) for v in view],
                      tuple(int(c * light) for c in col)))
    for _, poly, col in sorted(drawn, key=lambda q: -q[0]):
        d.polygon(poly, fill=col, outline=(20, 20, 24))
    d.line((0, size[1] * 0.42 + 24 * scale + 2, size[0], size[1] * 0.42 + 24 * scale + 2), fill=(90, 96, 108))
    return out


def main():
    """One row per combo: each blow at the moment it lands, from the front three-quarter and the side."""
    rows = []
    for name, blows in COMBOS:
        tiles = []
        for h, (length, frames) in enumerate(blows, 1):
            t, p = frames[-3]
            for yaw in (-35, 90):
                im = render(p, yaw)
                ImageDraw.Draw(im).text((4, 4), "%s %d %s" % (name, h, "front" if yaw < 0 else "side"), fill=(230, 230, 230))
                tiles.append(im)
        rows.append(tiles)
    w, h = 150, 190
    sheet = Image.new("RGB", (w * max(len(r) for r in rows), h * len(rows)), (40, 44, 52))
    for j, r in enumerate(rows):
        for i, im in enumerate(r):
            sheet.paste(im, (i * w, j * h))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    sheet.save(OUT)
    print("wrote", OUT)


if __name__ == "__main__":
    main()
