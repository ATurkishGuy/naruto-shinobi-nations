"""Side/top voxel preview of WoodReleaseManager.createGiantTree (Python port of the same formulas).

python preview_nativity_tree.py -> previews/nativity_tree.png (three random trees, side view + top view).
Only for eyeballing the silhouette; the Java code is the source of truth.
"""
import math, os, random
from PIL import Image, ImageDraw

BARK, KNOT, LEAF = 1, 2, 3


def disc(out, x, y, z, radius, rnd):
    bx, by, bz = round(x), round(y), round(z)
    for ox in range(-radius, radius + 1):
        for oz in range(-radius, radius + 1):
            if ox * ox + oz * oz <= radius * radius + (1 if radius > 1 else radius):
                out[(bx + ox, by, bz + oz)] = KNOT if rnd.random() < 0.06 else BARK


def crown(out, cx, cy, cz, radius, rnd):
    r2 = radius * radius
    for x in range(-radius, radius + 1):
        for y in range(-radius // 2, radius // 2 + 3):
            for z in range(-radius, radius + 1):
                d = x * x + z * z + y * y * 2
                if d <= r2 and (d < r2 - 4 or rnd.random() > 0.28):
                    out.setdefault((cx + x, cy + y, cz + z), LEAF)


def branch(out, x, y, z, dx, dy, dz, length, thick, forks, rnd):
    for step in range(length):
        n = math.sqrt(dx * dx + dy * dy + dz * dz)
        x += dx / n; y += dy / n; z += dz / n
        dy += 0.05; dx += (rnd.random() - 0.5) * 0.25; dz += (rnd.random() - 0.5) * 0.25
        disc(out, x, y, z, thick if step < length * 0.6 else 0, rnd)
    if forks > 0 and length > 4:
        for side in (1, -1):
            branch(out, x, y, z, dx - dz * side * 0.8, dy + 0.15, dz + dx * side * 0.8, max(3, int(length * 0.6)), 0, forks - 1, rnd)
    else:
        crown(out, round(x), round(y), round(z), 3 + rnd.randrange(2), rnd)


def tree(height, trunk, rnd):
    out = {}
    phase = rnd.random() * 2 * math.pi; twist = 0.6 + rnd.random() * 0.9; sway = 1.5 + rnd.random() * 2.5
    roots = 4 + rnd.randrange(3)
    for r in range(roots):
        a = phase + r * 2 * math.pi / roots + rnd.random() * 0.5; length = 5 + rnd.randrange(6)
        for step in range(length + 1):
            p = step / length; reach = trunk + step
            disc(out, math.cos(a) * reach, 3 - p * 4.5, math.sin(a) * reach, 1 if p < 0.45 else 0, rnd)
    cx = cz = 0
    for y in range(height):
        t = y / height
        cx = math.sin(phase + t * twist * 2 * math.pi) * sway * t
        cz = math.cos(phase * 1.3 + t * twist * 2 * math.pi) * sway * t
        radius = trunk + 1 + (6 - y) // 3 if y < 6 else max(1, round(trunk * (1 - 0.3 * t)))
        disc(out, cx, y, cz, radius, rnd)
        for s in range(2):
            a = phase + s * math.pi + t * twist * 4 * math.pi
            disc(out, cx + math.cos(a) * (radius + 0.7), y, cz + math.sin(a) * (radius + 0.7), 0, rnd)
        if height * 0.35 < y < height - 3 and y % 4 == 0:
            a = phase + y * 2.39996
            branch(out, cx, y, cz, math.cos(a), 0.25 + rnd.random() * 0.35, math.sin(a), 7 + rnd.randrange(7), 1, 1 + rnd.randrange(2), rnd)
    crown(out, round(cx), height, round(cz), 6 + rnd.randrange(2), rnd)
    return out


COL = {BARK: (160, 120, 74), KNOT: (82, 58, 34), LEAF: (70, 130, 60)}
rnd = random.Random(3)
trees = [tree(26 + rnd.randrange(21), 2 if rnd.random() < 0.48 else 1, rnd) for _ in range(3)]
S = 4
img = Image.new("RGB", (3 * 70 * S, 2 * 80 * S), (200, 220, 235)); dr = ImageDraw.Draw(img)
for i, t in enumerate(trees):
    ox = i * 70 * S + 35 * S
    side = {}
    for (x, y, z), b in t.items():  # side view keeps the nearest block (largest z) per (x, y)
        if (x, y) not in side or z > side[(x, y)][0]:
            side[(x, y)] = (z, b)
    for (x, y), (z, b) in side.items():
        shade = 0.75 + 0.25 * max(-1, min(1, z / 12))
        c = tuple(int(v * shade) for v in COL[b])
        dr.rectangle([ox + x * S, 72 * S - y * S, ox + x * S + S - 1, 72 * S - y * S + S - 1], fill=c)
    dr.line([ox - 30 * S, 72 * S + S, ox + 30 * S, 72 * S + S], fill=(90, 70, 50), width=2)
    top = {}
    for (x, y, z), b in t.items():
        if (x, z) not in top or y > top[(x, z)][0]:
            top[(x, z)] = (y, b)
    for (x, z), (y, b) in top.items():
        dr.rectangle([ox + x * 2, 120 * S + z * 2, ox + x * 2 + 1, 120 * S + z * 2 + 1], fill=COL[b])
    print("tree", i, len(t), "blocks")
here = os.path.dirname(os.path.abspath(__file__)); os.makedirs(os.path.join(here, "previews"), exist_ok=True)
img.save(os.path.join(here, "previews", "nativity_tree.png"))
