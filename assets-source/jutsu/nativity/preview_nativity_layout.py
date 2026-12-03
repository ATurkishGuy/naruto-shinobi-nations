"""Top-down + oblique preview of WoodReleaseManager.NativityTask.enqueueWave on flat ground (Python port).

python preview_nativity_layout.py -> previews/nativity_layout.png. Waves 0 and 1 at 100 % reach; the caster
is the red dot. Trees: green crown + brown lean line; arching trunks / roots / canopy bridges as curves.
Only the layout logic is ported (no block placement); the Java code is the source of truth.
"""
import math, os, random
from PIL import Image, ImageDraw


def inner_radius(wave): return 3 * (14 if wave == 0 else min(116, 36 + max(0, wave) * 16))
def outer_radius(wave):
    o = 14 if wave == 0 else min(116, 36 + max(0, wave) * 16)
    return 3 * (84 if wave == 0 else min(172, o + 48))


def ground(rnd, inner, outer):
    a = rnd.random() * 2 * math.pi; u = rnd.random(); d = inner + max(0, outer - inner) * u * u
    return (math.cos(a) * d, 0.0, math.sin(a) * d)


def catmull(points, u):
    n = len(points) - 1; f = max(0, min(1, u)) * n; i = min(n - 1, int(f)); t = f - i
    p0, p1, p2, p3 = points[max(0, i - 1)], points[i], points[i + 1], points[min(n, i + 2)]
    return tuple(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (-a + 3 * b - 3 * c + d) * t ** 3)
                 for a, b, c, d in zip(p0, p1, p2, p3))


def wave_layout(wave, rnd, scale=1.0):
    trees = 24 if wave == 0 else 10 + min(6, wave)
    inner = (8 if wave == 0 else inner_radius(wave)) * scale; outer = outer_radius(wave) * scale
    out = {"trees": [], "paths": []}; crowns = []
    for _ in range(trees):
        b = ground(rnd, inner, outer); h = 26 + rnd.randrange(21)
        lean = math.tan(math.radians(rnd.randrange(32))); la = rnd.random() * 2 * math.pi
        lx, lz = math.cos(la) * lean, math.sin(la) * lean
        out["trees"].append((b, h, lx, lz)); k = h * (0.45 + rnd.random() * 0.3)
        crowns.append((b[0] + lx * k, k, b[2] + lz * k))
    for _ in range(trees // 2):
        a = ground(rnd, inner * 0.7, outer); ang = rnd.random() * 2 * math.pi; span = 12 + rnd.randrange(22)
        b = (a[0] + math.cos(ang) * span, 0, a[2] + math.sin(ang) * span)
        sd = (rnd.random() - 0.5) * span * 0.6; side = (-math.sin(ang) * sd, 0, math.cos(ang) * sd); apex = 8 + rnd.randrange(16)
        mid = tuple((x + y) / 2 for x, y in zip(a, b))
        out["paths"].append(("arch", [(a[0], -2, a[2]), (a[0] + side[0] * .3, apex * .55, a[2] + side[2] * .3),
                                      (mid[0] + side[0], apex, mid[2] + side[2]), (b[0] + side[0] * .3, apex * .5, b[2] + side[2] * .3), (b[0], -2, b[2])]))
    for _ in range(trees):
        s = ground(rnd, 3 if wave == 0 else inner * 0.6, outer); heading = rnd.random() * 2 * math.pi
        pts = [(s[0], -1, s[2])]; c = s
        for k in range(1, 5 + rnd.randrange(3)):
            heading += (rnd.random() - 0.5) * 1.6; step = 7 + rnd.randrange(8)
            c = (c[0] + math.cos(heading) * step, 0, c[2] + math.sin(heading) * step)
            pts.append((c[0], (1 + rnd.randrange(4)) if k % 2 == 1 else -1, c[2]))
        out["paths"].append(("root", pts))
    for i, f in enumerate(crowns):
        if rnd.random() > 0.6: continue
        best = None
        for j, o in enumerate(crowns):
            d = sum((x - y) ** 2 for x, y in zip(f, o))
            if j != i and 36 < d < 1600 and (best is None or d < sum((x - y) ** 2 for x, y in zip(f, best))): best = o
        if best:
            mid = tuple((x + y) / 2 for x, y in zip(f, best)); mid = (mid[0] + (rnd.random() - .5) * 8, mid[1] + 3 + rnd.randrange(6), mid[2] + (rnd.random() - .5) * 8)
            out["paths"].append(("bridge", [f, mid, best]))
    return out


rnd = random.Random(11)
waves = [wave_layout(0, rnd), wave_layout(1, rnd)]
W = 900; img = Image.new("RGB", (2 * W, W), (214, 205, 180)); dr = ImageDraw.Draw(img)
col = {"arch": (122, 86, 48), "root": (150, 110, 64), "bridge": (96, 70, 40)}
# left: top view of waves 0+1 (1 px = 0.9 block); right: zoom on the caster area (1 px = 0.18 block)
for panel, zoom, cx in ((0, 1 / 0.9, W / 2), (1, 1 / 0.18, W + W / 2)):
    def P(x, z): return (cx + x * zoom, W / 2 + z * zoom)
    for wv in waves:
        for kind, pts in wv["paths"]:
            line = [P(*catmull(pts, u / 40)[::2]) for u in range(41)]
            dr.line(line, fill=col[kind], width=max(1, int(zoom * (2.2 if kind == "arch" else 1.4))))
        for (b, h, lx, lz) in wv["trees"]:
            top = (b[0] + lx * h, b[2] + lz * h)
            dr.line([P(b[0], b[2]), P(*top)], fill=(120, 84, 46), width=max(1, int(zoom * 2.5)))
            r = 6 * zoom; t = P(*top); dr.ellipse([t[0] - r, t[1] - r, t[0] + r, t[1] + r], fill=(78, 132, 64))
    c = P(0, 0); dr.ellipse([c[0] - 5, c[1] - 5, c[0] + 5, c[1] + 5], fill=(220, 40, 40))
here = os.path.dirname(os.path.abspath(__file__)); os.makedirs(os.path.join(here, "previews"), exist_ok=True)
img.save(os.path.join(here, "previews", "nativity_layout.png"))
print("ok", sum(len(w["trees"]) for w in waves), "trees", sum(len(w["paths"]) for w in waves), "paths")
