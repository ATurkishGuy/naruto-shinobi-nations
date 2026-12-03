"""The Seven Swords of the Mist as vanilla 3D item models (block-model elements), one shared texture.

Run from the project root:  python assets-source/swords/sword_models.py
Writes, for each sword:
  models/item/<id>.json      the item: 3D in hand and on the ground, its old 2D icon in the inventory and item frames
  models/item/<id>_3d.json   the 3D model (also drawn in the off hand: Kiba's second blade, Kabutowari's hammer)
and textures/item/sword3d/atlas.png, plus previews/<id>.png (front view, for checking shapes by eye).

Design space: the grip's middle is the origin, the blade points to +y, the edge faces +x, z is thickness;
1 unit = 1/16 block. Model space is this + 8 (the item's centre is where the hand holds it)."""
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.join("src", "main", "resources", "assets", "naruto_shinobi_nations")
MODELS = os.path.join(ROOT, "models", "item")
ATLAS = os.path.join(ROOT, "textures", "item", "sword3d", "atlas.png")
PREVIEWS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "previews")
NS = "naruto_shinobi_nations"
TILE = 16          # pixels per material tile
GRID = 8           # 8 x 8 tiles in a 128 px atlas
rng = np.random.default_rng(3)

# ------------------------------------------------------------------ materials (one 16 px tile each)


def _noise(base, amount):
    t = np.ones((TILE, TILE, 3)) * np.array(base, float)
    return t + rng.normal(0, amount, (TILE, TILE, 1))


def steel(base, streak=10):
    t = _noise(base, 4)
    t += np.linspace(14, -14, TILE)[:, None, None]                  # lit from above
    t += rng.normal(0, streak, (1, TILE, 1))                          # brushed along the blade
    return t


def wrap(cord, gap):
    """Tsuka-ito: crossed cord diamonds over the dark grip."""
    t = _noise(gap, 3)
    for y in range(TILE):
        for x in range(TILE):
            d = (x + y) % 8, (x - y) % 8
            if d[0] in (0, 1) or d[1] in (0, 1):
                t[y, x] = np.array(cord, float) + rng.normal(0, 5)
    return t


def scales(base, rim):
    """Samehada's skin: overlapping rounded scales."""
    t = _noise(base, 5)
    for y in range(TILE):
        for x in range(TILE):
            sx = (x + (4 if (y // 4) % 2 else 0)) % 8
            if y % 4 == 3 or sx in (0, 7):
                t[y, x] = np.array(rim, float)
            elif y % 4 == 0:
                t[y, x] = t[y, x] + 22
    return t


def stripes(base, line, step=4):
    t = _noise(base, 4)
    t[::step] = np.array(line, float)
    return t


def grain(base):
    t = _noise(base, 4)
    t += (np.sin(np.arange(TILE) * 1.3 + rng.normal(0, 0.4, TILE)) * 9)[None, :, None]
    return t


def tag(paper, ink):
    t = _noise(paper, 4)
    t[3:13, 7:9] = ink
    t[5, 4:12] = ink
    t[9, 5:11] = ink
    t[12:14, 6:10] = ink
    return t


def glow(base):
    t = np.ones((TILE, TILE, 3)) * np.array(base, float)
    c = np.abs(np.arange(TILE) - 7.5)[None, :, None]
    return t + 60 - c * 6


MATERIALS = {
    "steel": steel((178, 190, 200)),
    "edge": steel((226, 234, 240), 6),
    "dark_steel": steel((96, 104, 116)),
    "iron": steel((62, 64, 70), 6),
    "wrap_black": wrap((70, 72, 80), (22, 22, 26)),
    "wrap_blue": wrap((60, 86, 150), (18, 22, 40)),
    "wrap_red": wrap((170, 40, 40), (40, 14, 14)),
    "wrap_grey": wrap((150, 156, 166), (40, 44, 52)),
    "gold": steel((206, 160, 60), 8),
    "scale": scales((62, 84, 122), (30, 40, 64)),
    "scale_tip": steel((176, 196, 214), 4),
    "bone": _noise((226, 218, 196), 5),
    "teeth": _noise((240, 238, 228), 3),
    "mouth": _noise((90, 24, 30), 6),
    "bandage": stripes((222, 212, 186), (190, 178, 150)),
    "chakra": glow((60, 170, 230)),
    "lightning": glow((200, 200, 80)),
    "paper": stripes((232, 222, 196), (210, 198, 168), 5),
    "tag": tag((236, 226, 196), (190, 30, 30)),
    "wood": grain((112, 72, 40)),
    "thread": _noise((236, 236, 240), 3),
    "rope": wrap((150, 120, 80), (90, 64, 40)),
}
TILES = {name: i for i, name in enumerate(MATERIALS)}
assert len(TILES) <= GRID * GRID


def write_atlas():
    img = np.zeros((GRID * TILE, GRID * TILE, 4), np.uint8)
    for name, i in TILES.items():
        x, y = i % GRID * TILE, i // GRID * TILE
        img[y:y + TILE, x:x + TILE, :3] = np.clip(MATERIALS[name], 0, 255).astype(np.uint8)
        img[y:y + TILE, x:x + TILE, 3] = 255
    os.makedirs(os.path.dirname(ATLAS), exist_ok=True)
    Image.fromarray(img, "RGBA").save(ATLAS)


def uv(mat):
    i = TILES[mat]
    u, v = i % GRID * 16 / GRID, i // GRID * 16 / GRID
    s = 16 / GRID
    return [u + 0.1, v + 0.1, u + s - 0.1, v + s - 0.1]   # a hair inside, so no neighbour bleeds in

# ------------------------------------------------------------------ building


class Model:
    def __init__(self, dy=0.0):
        self.elements = []
        self.dy = dy   # slides everything along the blade, so a long sword still fits the -16..32 model space

    def box(self, x0, y0, z0, x1, y1, z1, mat, rot=None, side=None):
        """A cube in design space. rot = (axis, angle, (ox, oy, oz)); side = material for the four thin faces."""
        lo = [min(x0, x1), min(y0, y1), min(z0, z1)]
        hi = [max(x0, x1), max(y0, y1), max(z0, z1)]
        faces = {}
        for f in ("north", "south", "east", "west", "up", "down"):
            m = side if side and f in ("east", "west", "up", "down") else mat
            faces[f] = {"uv": uv(m), "texture": "#0"}
        lo[1] += self.dy
        hi[1] += self.dy
        e = {"from": [float(round(c + 8, 3)) for c in lo], "to": [float(round(c + 8, 3)) for c in hi], "faces": faces}
        for c in e["from"] + e["to"]:
            assert -16 <= c <= 32, ("outside the model space", e["from"], e["to"])
        if rot:
            axis, angle, origin = rot
            assert angle in (-45, -22.5, 0, 22.5, 45)
            origin = (origin[0], origin[1] + self.dy, origin[2])
            e["rotation"] = {"angle": angle, "axis": axis, "origin": [float(round(c + 8, 3)) for c in origin]}
        self.elements.append(e)
        return self

    def profile(self, fn, x0, x1, y0, y1, half, step=0.5):
        """A flat shape: fn(x, y) gives the material at a point or None; half[mat] is its half thickness.
        Cells of one material are merged into as few boxes as rows allow."""
        xs = np.arange(x0, x1, step)
        ys = np.arange(y0, y1, step)
        grid = [[fn(x + step / 2, y + step / 2) for x in xs] for y in ys]
        runs = []                                   # (row, col0, col1, mat)
        for r, row in enumerate(grid):
            c = 0
            while c < len(row):
                m = row[c]
                if m is None:
                    c += 1
                    continue
                c1 = c
                while c1 + 1 < len(row) and row[c1 + 1] == m:
                    c1 += 1
                runs.append([r, c, c1, m])
                c = c1 + 1
        # merge runs straight above each other into taller boxes
        open_runs, rects = {}, []
        for r, c0, c1, m in runs:
            key = (c0, c1, m)
            if key in open_runs and open_runs[key][1] == r - 1:
                open_runs[key][1] = r
            else:
                if key in open_runs:
                    rects.append((key, open_runs[key]))
                open_runs[key] = [r, r]
        rects += list(open_runs.items())
        for (c0, c1, m), (r0, r1) in rects:
            h = half[m]
            self.box(xs[c0], ys[r0], -h, min(x1, xs[c1] + step), min(y1, ys[r1] + step), h, m)
        return self

    def grip(self, y0, y1, w, mat, cap="dark_steel"):
        self.box(-w / 2, y0, -w / 2, w / 2, y1, w / 2, mat)
        self.box(-w / 2 - 0.2, y0 - 0.6, -w / 2 - 0.2, w / 2 + 0.2, y0, w / 2 + 0.2, cap)
        return self

# ------------------------------------------------------------------ the swords


def kubikiribocho():
    """Zabuza's cleaver: a huge flat blade, a round hole at the top back, a half-moon bite in the edge."""
    m = Model(dy=-10)
    m.grip(-7, 3, 1.8, "wrap_black")
    m.box(-1.3, 3, -1.1, 1.3, 4.2, 1.1, "dark_steel")                    # collar
    top = 34.0
    hole = (2.2, top - 4.2, 1.7)
    notch = (8.6, top - 6.0, 2.0)

    def shape(x, y):
        if not (-1.6 <= x <= 8.6 and 4.2 <= y <= top):
            return None
        if y > top - 1.5 and x > 8.6 - (y - top + 1.5) * 2.2:            # the top front corner, cut back
            return None
        if math.hypot(x - hole[0], y - hole[1]) < hole[2]:
            return None
        if math.hypot(x - notch[0], y - notch[1]) < notch[2]:
            return None
        edge = x > 7.2 or math.hypot(x - notch[0], y - notch[1]) < notch[2] + 1.0 and x > 5.5
        return "edge" if edge else "steel"
    m.profile(shape, -1.6, 8.6, 4.2, top, {"steel": 0.55, "edge": 0.3})
    m.box(-1.9, 4.2, -0.7, -1.6, top, 0.7, "dark_steel")                 # the thick back
    return m


def samehada(open_mouth=False):
    """Kisame's Samehada: a great club of shark skin, rows of scales and spikes, a mouth at the top that opens
    when it bites (samehada_open: the two jaws thrown apart, teeth showing)."""
    m = Model(dy=-2)
    m.grip(-10, 2.5, 2.0, "wrap_grey", cap="bone")
    m.box(-1.6, -12.4, -1.6, 1.6, -10.4, 1.6, "bone")                    # the knob
    m.box(-1.9, 2.5, -1.9, 1.9, 4, 1.9, "scale_tip")                      # where skin meets the grip

    def half_width(y):
        return 2.4 + (y - 4) / 19 * 1.8

    def shape(x, y):
        if not (4 <= y <= (20.6 if open_mouth else 23.5)):
            return None
        w = half_width(y)
        if y > 21.5:
            w *= math.sqrt(max(0.0, 1 - ((y - 21.5) / 2.0) ** 2)) * 0.6 + 0.4
        return "scale" if abs(x) <= w else None
    m.profile(shape, -4.6, 4.6, 4, 23.5, {"scale": 1.7}, step=0.5)
    # spikes along both edges, every 2 units, alternating sides of the thickness
    for i, y in enumerate(np.arange(5, 22, 1.6)):
        w = half_width(y)
        for s in (-1, 1):
            z = 0.6 if i % 2 else -0.6
            m.box(s * w - 0.45, y - 0.45, z - 0.35, s * w + 0.45, y + 0.45, z + 0.35, "scale_tip", rot=("z", 45, (s * w, y, z)))
    # scales on both faces, in staggered rows
    for r, y in enumerate(np.arange(6, 21.5, 2.2)):
        w = half_width(y) - 0.8
        for x in np.arange(-w + (0.8 if r % 2 else 0), w, 1.8):
            for s in (-1, 1):
                z0, z1 = (1.7, 2.1) if s > 0 else (-2.1, -1.7)
                m.box(x - 0.5, y - 0.5, z0, x + 0.5, y + 0.5, z1, "scale_tip", rot=("z", 45, (x, y, 0)))
    if open_mouth:
        # the jaws split along the blade and fall open forward and back, a dark throat between them
        m.box(-3.4, 19.6, -1.6, 3.4, 20.8, 1.6, "mouth")
        for side, ang in ((1, -45), (-1, 45)):
            x0, x1 = (0.2, 3.9) if side > 0 else (-3.9, -0.2)
            pivot = (0.0, 20.6, 0.0)
            m.box(x0, 20.6, -1.7, x1, 24.6, 1.7, "scale", rot=("z", ang, pivot))
            m.box(x0 + side * 0.1, 20.6, -1.5, x1 - side * 0.1, 21.2, 1.5, "mouth", rot=("z", ang, pivot))
            for y in np.arange(21.4, 24.2, 0.8):   # a row of teeth along each jaw's inner face
                tx = 0.35 if side > 0 else -0.85
                m.box(tx, y, -1.2, tx + 0.5, y + 0.5, 1.2, "teeth", rot=("z", ang, pivot))
        return m
    # the mouth at the top: dark gums and a row of teeth on each face
    m.box(-2.6, 21.0, -1.85, 2.6, 22.2, 1.85, "mouth")
    for x in np.arange(-2.2, 2.4, 0.9):
        for z in (-1.9, 1.5):
            m.box(x - 0.25, 21.0, z, x + 0.25, 21.9, z + 0.4, "teeth")
    return m


def kiba(offhand=False):
    """One of the Kiba twins: a straight lightning blade with fang notches along its back."""
    m = Model()
    m.grip(-6, 2.6, 1.3, "wrap_blue")
    m.box(-1.8, 2.6, -1.0, 1.8, 3.2, 1.0, "gold")                         # guard
    m.box(-0.7, -7.6, -0.7, 0.7, -6.6, 0.7, "gold")                       # pommel

    def shape(x, y):
        if not (3.2 <= y <= 22.5):
            return None
        back = -0.9
        if y > 6 and (y - 6) % 3.5 < 1.4:                                  # fangs on the back
            back -= 0.8 * (1 - ((y - 6) % 3.5) / 1.4)
        front = 1.0 if y < 20 else 1.0 - (y - 20) / 2.5 * 1.9              # the tip comes to a point on the back
        if not (back <= x <= front):
            return None
        if abs(x - 0.05) < 0.3 and 4 < y < 19.5:
            return "lightning"                                             # the channel lightning runs down
        return "edge" if x > 0.55 else "steel"
    m.profile(shape, -1.8, 1.2, 3.2, 22.5, {"steel": 0.3, "edge": 0.18, "lightning": 0.34}, step=0.25)
    return m


def hiramekarei(form="wrapped"):
    """Chojuro's Hiramekarei: two hilts side by side under one broad, flat blade split down the middle into two
    halves, two holes near the tip through which it lets its stored chakra out, the blade bound in bandages.
    form: "wrapped" (bandaged, as carried), "released" (the bandages gone, chakra glowing along the edges, the
    slit and the holes, and a blade of chakra beyond the tip), "half" (one half, when it splits into two swords)."""
    m = Model(dy=-8)
    half = form == "half"
    lit = form == "released"
    for x in ((0.0,) if half else (-1.35, 1.35)):
        m.box(x - 0.65, -7, -0.65, x + 0.65, 3, 0.65, "wrap_blue")
        m.box(x - 0.85, -7.8, -0.85, x + 0.85, -7, 0.85, "dark_steel")
    m.box(-1.4 if half else -2.8, 3, -1.0, 1.4 if half else 2.8, 4.2, 1.0, "dark_steel")   # the bar across the hilts
    top, wide = 28.0, 4.6
    holes = ((-2.0, 24.6), (2.0, 24.6))

    def shape(x, y):
        if half:
            x = x + 2.4   # this half's own blade: from the slit out to the edge
            if x < 0.25: return None
        if not (4.2 <= y <= top):
            return None
        w = wide if y < 22 else wide * math.sqrt(max(0.0, 1 - ((y - 22) / (top - 22)) ** 2)) * 0.85 + wide * 0.15
        if abs(x) > w:
            return None
        if any(math.hypot(x - hx, y - hy) < 0.9 for hx, hy in holes):
            return "chakra" if lit else None
        if abs(x) < 0.25 and 5 < y < top - 1.5:
            return "chakra" if lit else None                             # the slit between the halves
        if abs(x) > w - 0.6:
            return "chakra" if lit else "edge"
        return "steel"
    x0, x1 = (-2.2, 2.2) if half else (-wide, wide)
    m.profile(shape, x0, x1, 4.2, top, {"steel": 0.42, "edge": 0.24, "chakra": 0.5}, step=0.4)
    if form == "wrapped":
        for y in np.arange(5.5, 23, 3.0):   # bandages wound round the blade on a slant
            m.box(-5.2, y, -0.62, 5.2, y + 1.0, 0.62, "bandage", rot=("z", 22.5, (0, y + 0.5, 0)))
        m.box(-5.0, 4.4, -0.62, 5.0, 5.4, 0.62, "bandage")
    if lit:
        # the chakra spilling out past the tip: a longer blade of light, and wisps round the edges
        m.box(-2.6, top - 2, -0.3, 2.6, top + 1.8, 0.3, "chakra")
        m.box(-1.5, top + 1.8, -0.25, 1.5, top + 3.6, 0.25, "chakra")
        for y in np.arange(7, 22, 4.0):
            m.box(wide - 0.2, y, -0.2, wide + 0.6, y + 1.6, 0.2, "chakra")
            m.box(-wide - 0.6, y + 2, -0.2, -wide + 0.2, y + 3.6, 0.2, "chakra")
    return m


def kabutowari():
    """Kabutowari's axe: a long haft and a broad crescent head (the hammer is a model of its own)."""
    m = Model()
    m.box(-0.7, -9, -0.7, 0.7, 18, 0.7, "wood")
    m.grip(-6, 2, 1.6, "wrap_black")
    m.box(-0.9, 18, -0.9, 0.9, 19, 0.9, "iron")

    def shape(x, y):
        if not (0.7 <= x <= 8.8):
            return None
        t = (x - 0.7) / 8.1
        half = 2.0 + t * t * 3.6
        cy = 13.5
        if abs(y - cy) > half:
            return None
        if x > 8.8 - 0.4 * (1 - ((y - cy) / half) ** 2) - 0.9:               # curved, bright cutting edge
            return "edge"
        return "iron"
    m.profile(shape, 0.7, 8.8, 7, 20, {"iron": 0.55, "edge": 0.3})
    m.box(-2.6, 12.5, -0.5, -0.7, 14.5, 0.5, "iron", rot=("z", 22.5, (-0.7, 13.5, 0)))   # back spike
    # chain from the end of the haft, towards the hammer
    for i in range(4):
        y = -9 - i * 1.3
        if i % 2:
            m.box(-0.15, y - 1.3, -0.5, 0.15, y, 0.5, "iron")
        else:
            m.box(-0.5, y - 1.3, -0.15, 0.5, y, 0.15, "iron")
    return m


def kabutowari_hammer():
    """The hammer that drives Kabutowari's axe: a short haft and a great iron head, bands at both faces."""
    m = Model()
    m.box(-0.7, -5, -0.7, 0.7, 7, 0.7, "wood")
    m.grip(-5, 1, 1.5, "wrap_black")
    m.box(-5.5, 7, -3.2, 5.5, 13.5, 3.2, "iron")
    m.box(-6.2, 7.4, -2.8, -5.5, 13.1, 2.8, "dark_steel")
    m.box(5.5, 7.4, -2.8, 6.2, 13.1, 2.8, "dark_steel")
    m.box(-5.6, 9.6, -3.4, 5.6, 10.9, 3.4, "dark_steel")                  # a band round the middle
    m.box(-0.6, -7.6, -0.6, 0.6, -5.6, 0.6, "iron")                       # the ring the chain hangs from
    return m


def nuibari_thread():
    """What Nuibari's wielder holds in the other hand: a coil of its thread, one end running out."""
    m = Model()
    for y in (-1.2, -0.4, 0.4, 1.2):   # turns of the coil round the fingers
        m.box(-1.4, y - 0.12, -1.4, 1.4, y + 0.12, -1.2, "thread")
        m.box(-1.4, y - 0.12, 1.2, 1.4, y + 0.12, 1.4, "thread")
        m.box(-1.4, y - 0.12, -1.4, -1.2, y + 0.12, 1.4, "thread")
        m.box(1.2, y - 0.12, -1.4, 1.4, y + 0.12, 1.4, "thread")
    m.box(-0.08, 1.4, -0.08, 0.08, 9.0, 0.08, "thread")
    m.box(-0.08, -6.0, -0.08, 0.08, -1.4, 0.08, "thread", rot=("z", 22.5, (0, -1.4, 0)))
    return m


def nuibari():
    """Nuibari: a long needle of a sword, its thread tied through the eye of the pommel."""
    m = Model()
    m.grip(-5, 2.6, 1.2, "wrap_black")
    m.box(-1.2, 2.6, -1.2, 1.2, 3.1, 1.2, "dark_steel")                   # small round guard
    # the eye: a ring below the grip
    m.box(-1.0, -7.4, -0.2, 1.0, -7.0, 0.2, "dark_steel")
    m.box(-1.0, -5.6, -0.2, 1.0, -5.2, 0.2, "dark_steel")
    m.box(-1.0, -7.4, -0.2, -0.6, -5.2, 0.2, "dark_steel")
    m.box(0.6, -7.4, -0.2, 1.0, -5.2, 0.2, "dark_steel")
    # the needle, thinning to its point
    y = 3.1
    for w, length, mat in ((0.45, 7, "steel"), (0.35, 7, "steel"), (0.25, 4.5, "steel"), (0.15, 2.4, "edge")):
        m.box(-w, y, -w, w, y + length, w, mat)
        y += length
    # the thread, hanging from the eye
    m.box(-0.1, -9.5, -0.1, 0.1, -7.4, 0.1, "thread")
    m.box(-0.1, -12.5, -0.1, 0.1, -9.5, 0.1, "thread", rot=("z", 22.5, (0, -9.5, 0)))
    return m


def shibuki():
    """Shibuki: a broad blade with a scroll of explosive tags along its back."""
    m = Model()
    m.grip(-6, 2.6, 1.5, "wrap_red")
    m.box(-2.2, 2.6, -1.2, 3.2, 3.4, 1.2, "gold")

    def shape(x, y):
        if not (-1.0 <= x <= 2.8 and 3.4 <= y <= 22.5):
            return None
        if y > 19 and x > 2.8 - (y - 19) / 3.5 * 3.8:
            return None
        return "edge" if x > 2.0 else "steel"
    m.profile(shape, -1.0, 2.8, 3.4, 22.5, {"steel": 0.4, "edge": 0.22})
    # the scroll: a roll of paper with wooden ends, and tags hanging out of it
    m.box(-3.6, 5.5, -1.2, -1.0, 20.5, 1.2, "paper")
    m.box(-3.9, 4.8, -1.5, -0.8, 5.5, 1.5, "wood")
    m.box(-3.9, 20.5, -1.5, -0.8, 21.2, 1.5, "wood")
    for y in (7, 10.5, 14, 17.5):
        m.box(-5.4, y, -0.05, -3.6, y + 2.4, 0.05, "tag", rot=("z", -22.5, (-3.6, y + 2.4, 0)))
    return m


# display: (third-person scale, first-person scale, ground scale, middle of the grip on the y axis)
SWORDS = {
    "kubikiribocho": (kubikiribocho, 0.95, 0.5, 0.4, -12.0),
    "samehada": (samehada, 0.95, 0.5, 0.4, -5.75),
    "kiba_blades": (kiba, 0.9, 0.6, 0.5, -1.7),
    "hiramekarei": (hiramekarei, 1.05, 0.6, 0.45, -10.0),
    "kabutowari": (kabutowari, 1.35, 0.7, 0.55, -2.0),
    "nuibari": (nuibari, 0.9, 0.6, 0.5, -1.2),
    "shibuki": (shibuki, 1.35, 0.75, 0.6, -1.7),
}
EXTRA = {"kabutowari_hammer": (kabutowari_hammer, 1.6, 0.8, 0.5, -2.0),
         "nuibari_thread": (nuibari_thread, 0.9, 0.6, 0.5, 0.0),
         "samehada_open": (lambda: samehada(open_mouth=True), 0.95, 0.5, 0.4, -5.75),
         "hiramekarei_released": (lambda: hiramekarei("released"), 1.45, 0.75, 0.5, -10.0),   # the blade grows
         "hiramekarei_half": (lambda: hiramekarei("half"), 1.05, 0.6, 0.45, -10.0)}
# item property -> (value, model): the held sword changes shape (client/SwordClient registers the properties)
OVERRIDES = {"samehada": [("naruto_shinobi_nations:bite", 1.0, "samehada_open")],
             "hiramekarei": [("naruto_shinobi_nations:form", 0.5, "hiramekarei_half"),
                             ("naruto_shinobi_nations:form", 1.0, "hiramekarei_released")]}


def display(tp, fp, ground, grip):
    # third person: held like a real sword, the blade straight forward out of the fist, edge down; the
    # Seven Swords clips turn it at the wrist (sword_anims.py). Worked out from vanilla's hand chain
    # (ItemInHandLayer: -90 about x, 180 about y, then (1, 2, -10)/16): (0, -2, 1.5) in this frame is the
    # middle of the fist, so the grip's middle (y = grip) is slid there.
    third = {"rotation": [0, 90, 0], "translation": [0, round(-2 - tp * grip, 2), 1.5], "scale": [tp] * 3}
    first = {"rotation": [-25, 0, 15], "translation": [1.1, -0.6, -0.2], "scale": [fp] * 3}
    return {
        "thirdperson_righthand": third, "thirdperson_lefthand": third,
        "firstperson_righthand": first, "firstperson_lefthand": first,
        "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [ground] * 3},
    }


def preview(name, model):
    """Front view (x right, y up), each box drawn in its tile's mean colour: enough to judge the outline."""
    s = 10
    img = Image.new("RGB", (48 * s, 48 * s), (44, 48, 56))
    d = ImageDraw.Draw(img)
    for e in sorted(model.elements, key=lambda e: e["from"][2]):
        mat = next(k for k, v in TILES.items() if uv(k) == e["faces"]["north"]["uv"])
        col = tuple(int(c) for c in np.clip(MATERIALS[mat].mean((0, 1)), 0, 255))
        (x0, y0, _), (x1, y1, _) = e["from"], e["to"]
        pts = [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]
        if "rotation" in e and e["rotation"]["axis"] == "z":
            a = math.radians(e["rotation"]["angle"])
            ox, oy, _ = e["rotation"]["origin"]
            pts = [(ox + (x - ox) * math.cos(a) - (y - oy) * math.sin(a), oy + (x - ox) * math.sin(a) + (y - oy) * math.cos(a)) for x, y in pts]
        d.polygon([((x + 16) * s, (32 - y) * s) for x, y in pts], fill=col)
    os.makedirs(PREVIEWS, exist_ok=True)
    img.save(os.path.join(PREVIEWS, name + ".png"))


def main():
    write_atlas()
    for name, (make, tp, fp, ground, grip) in {**SWORDS, **EXTRA}.items():
        model = make()
        with open(os.path.join(MODELS, name + "_3d.json"), "w", encoding="utf-8") as f:
            json.dump({"textures": {"0": NS + ":item/sword3d/atlas", "particle": NS + ":item/sword3d/atlas"},
                       "elements": model.elements, "display": display(tp, fp, ground, grip)}, f, indent=1)
        preview(name, model)
        print(name, len(model.elements), "boxes")
    icon = lambda n: {"parent": "minecraft:item/handheld", "textures": {"layer0": NS + ":item/" + n}}
    def wrapper(name, model3d, icon_name, overrides=None):
        data = {"loader": "forge:separate_transforms", "gui_light": "front",
                "base": {"parent": NS + ":item/" + model3d + "_3d"},
                "perspectives": {"gui": icon(icon_name), "fixed": icon(icon_name)}}
        if overrides:
            data["overrides"] = [{"predicate": {p: v}, "model": NS + ":item/" + target} for p, v, target in overrides]
        with open(os.path.join(MODELS, name + ".json"), "w", encoding="utf-8") as f:
            json.dump(data, f, indent=1)
    for name in SWORDS:
        wrapper(name, name, name, OVERRIDES.get(name))
        for _, _, variant in OVERRIDES.get(name, []):
            wrapper(variant, variant, name)


if __name__ == "__main__":
    main()
