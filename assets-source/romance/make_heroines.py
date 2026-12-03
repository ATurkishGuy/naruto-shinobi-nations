"""The story's romanceable women: one GeckoLib model and one HD skin each (user, 2 Dec 2026: "nice textures, more
than vanilla, Blockbench/GeckoLib is fine"; every new texture at least 128 px).

Run: python assets-source/romance/make_heroines.py <project root>
Writes, for every heroine:
  src/main/resources/assets/naruto_shinobi_nations/geo/entity/npc/heroine/<id>.geo.json
  src/main/resources/assets/naruto_shinobi_nations/textures/entity/naruto_npc/heroine/<id>.png  (512x512)
  assets-source/romance/preview/<id>.png  (front and back view, for checking by eye)

The model is the modern shinobi (bones root/body/head/right_arm/left_arm/right_leg/left_leg/right_item, the names the
NPC animations and armour layers use) with slim 3-wide arms and real hair: back hair, ponytails, buns, pigtails and
skirts as extra cubes. The texture is declared 128x128 units at 4 px a unit: the usual 64x64 skin layout sits in the
top-left quarter, the hair and skirt boxes in the rest.
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter

S = 4                      # image pixels per texture unit
TW = TH = 128              # texture units
ROOT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "..")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "naruto_shinobi_nations")


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3] if len(c) > 3 else 255,)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


# ------------------------------------------------------------------ box UV faces (Bedrock / Java layout)

def faces(u, v, w, h, d):
    """Pixel rects (x, y, width, height) in texture units for a box of size w,h,d at uv u,v."""
    return {
        "up": (u + d, v, w, d), "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h), "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h), "south": (u + d + w + d, v + d, w, h),
    }


def unpack(r):
    """A face rect: (x, y, w, h) in texture units, or (x, y, w, h, k) for a face painted k times finer."""
    return (r[0], r[1], r[2], r[3], r[4] if len(r) > 4 else 1)


class Painter:
    def __init__(self, seed):
        self.img = Image.new("RGBA", (TW * S, TH * S), (0, 0, 0, 0))
        self.px = self.img.load()
        self.rnd = random.Random(seed)
        self.fringes = []   # (hair, shape) of the bangs painted, for their 3D strands (sculpt)
        self.plates = []    # (y0, y1) of a forehead protector, for its 3D plate

    def rect(self, r, c, x0=0.0, y0=0.0, x1=None, y1=None):
        """Fill part of a face rect (units from its corner; a 5th element k paints that face k times finer)."""
        x, y, w, h, k = unpack(r)
        x1 = w if x1 is None else x1
        y1 = h if y1 is None else y1
        for py in range(int((y + y0 * k) * S), int((y + y1 * k) * S)):
            for px in range(int((x + x0 * k) * S), int((x + x1 * k) * S)):
                self.px[px, py] = c

    def dot(self, r, fx, fy, c):
        """One image pixel at (fx, fy) image pixels from the face corner."""
        x, y, w, h, k = unpack(r)
        X, Y = int(x * S) + int(fx), int(y * S) + int(fy)
        if int(x * S) <= X < int((x + w * k) * S) and int(y * S) <= Y < int((y + h * k) * S):
            self.px[X, Y] = c

    def fill_noise(self, r, c, amount=0.06, x0=0.0, y0=0.0, x1=None, y1=None):
        x, y, w, h, k = unpack(r)
        x1 = w if x1 is None else x1
        y1 = h if y1 is None else y1
        for py in range(int((y + y0 * k) * S), int((y + y1 * k) * S)):
            for px in range(int((x + x0 * k) * S), int((x + x1 * k) * S)):
                self.px[px, py] = shade(c, 1.0 + self.rnd.uniform(-amount, amount))

    def hair(self, r, c, vertical=True, x0=0.0, y0=0.0, x1=None, y1=None, highlight=True):
        """Hair: strands along one axis, a soft light band, darker at the ends."""
        x, y, w, h, k = unpack(r)
        x1 = w if x1 is None else x1
        y1 = h if y1 is None else y1
        X0, Y0, X1, Y1 = int((x + x0 * k) * S), int((y + y0 * k) * S), int((x + x1 * k) * S), int((y + y1 * k) * S)
        n = max(1, (X1 - X0) if vertical else (Y1 - Y0))
        # locks, not a barcode (user, 3 Dec: "even prettier"): soft clumps a few px wide, a fine strand here and there,
        # and the anime light ring as a soft band whose edge wanders a little from lock to lock
        raw = [self.rnd.uniform(-1, 1) for _ in range(n + 6)]
        clump = [sum(raw[i:i + 6]) / 6 for i in range(n)]
        lift = [self.rnd.uniform(-0.03, 0.03) for _ in range(n)]
        for i in range(n):
            if self.rnd.random() < 0.08:
                lift[i] += 0.09
        ph = self.rnd.uniform(0, 6.3)
        ring = [0.025 * math.sin(i * 0.3 + ph) + 0.6 * 0.03 * clump[i] for i in range(n)]
        for py in range(Y0, Y1):
            for px in range(X0, X1):
                i = min(n - 1, (px - X0) if vertical else (py - Y0))
                t = (py - Y0) / max(1, Y1 - Y0 - 1) if vertical else (px - X0) / max(1, X1 - X0 - 1)
                f = (1.0 + 0.16 * clump[i] + lift[i]) * (1.0 - 0.2 * t)
                if highlight:
                    f *= 1.0 + 0.16 * math.exp(-((t - 0.25 - ring[i]) / 0.08) ** 2)
                self.px[px, py] = shade(c, f)

    def clear(self, r):
        self.rect(r, (0, 0, 0, 0))


# ------------------------------------------------------------------ the model

BASE = [  # name, parent, pivot, cubes: (origin, size, uv, inflate)
    ("root", None, [0, 0, 0], []),
    ("body", "root", [0, 12, 0], [([-4, 12, -2], [8, 12, 4], [16, 16], 0), ([-4, 12, -2], [8, 12, 4], [16, 32], 0.25)]),
    ("head", "body", [0, 24, 0], [([-4, 24, -4], [8, 8, 8], [0, 0], 0), ([-4, 24, -4], [8, 8, 8], [32, 0], 0.5)]),
    ("right_arm", "body", [-5, 22, 0], [([-7, 12, -2], [3, 12, 4], [40, 16], 0), ([-7, 12, -2], [3, 12, 4], [40, 32], 0.25)]),
    ("right_item", "right_arm", [-5.5, 12, 0], []),
    ("left_arm", "body", [5, 22, 0], [([4, 12, -2], [3, 12, 4], [32, 48], 0), ([4, 12, -2], [3, 12, 4], [48, 48], 0.25)]),
    ("right_leg", "root", [-1.9, 12, 0], [([-3.9, 0, -2], [4, 12, 4], [0, 16], 0), ([-3.9, 0, -2], [4, 12, 4], [0, 32], 0.25)]),
    ("left_leg", "root", [1.9, 12, 0], [([-0.1, 0, -2], [4, 12, 4], [16, 48], 0), ([-0.1, 0, -2], [4, 12, 4], [0, 48], 0.25)]),
]


def cube_faces(c):
    """The texture rects of a cube's faces; the head and hat fronts are the HD ones."""
    fr = faces(c["uv"][0], c["uv"][1], *c.get("tex", c["size"]))
    if c["size"] == [8, 8, 8] and c["uv"] == [0, 0]:
        fr["north"] = (FACE_HD[0], FACE_HD[1], 16, 16)
    elif c["size"] == [8, 8, 8] and c["uv"] == [32, 0]:
        fr["north"] = (FRINGE_HD[0], FRINGE_HD[1], 16, 16)
    return fr


def cube_uv(c):
    """Box UV for every cube but the head's two, which list each face (GeckoLib per-face UV) to reach the HD front."""
    if c["size"] != [8, 8, 8] and "tex" not in c:
        return c["uv"]
    out = {}
    for k, (x, y, w, h) in cube_faces(c).items():
        # GeckoLib's box UV reads the bottom upside down: from its lower edge, a negative height
        out[k] = {"uv": [x, y + h], "uv_size": [w, -h]} if k == "down" else {"uv": [x, y], "uv_size": [w, h]}
    return out


class Model:
    def __init__(self):
        self.bones = [dict(name=n, parent=p, pivot=pv, cubes=[dict(origin=o, size=s, uv=uv, inflate=i) for o, s, uv, i in c])
                      for n, p, pv, c in BASE]
        # a slimmer, anime figure (user, 3 Dec: "closer to real anime, nicer to the eye"): body 7 wide, legs 3.5, the
        # arms in beside it; the skin layout stays the usual one, squeezed onto the narrower boxes by per-face UV ("tex")
        for name, pivot, x0, w in (("body", None, -3.5, 7.0), ("right_arm", [-4.5, 22, 0], -6.5, 3.0), ("left_arm", [4.5, 22, 0], 3.5, 3.0),
                                   ("right_leg", [-1.75, 12, 0], -3.5, 3.5), ("left_leg", [1.75, 12, 0], 0.0, 3.5)):
            b = self.bone(name)
            b["pivot"] = pivot or b["pivot"]
            for c in b["cubes"]:
                c["tex"] = list(c["size"])
                c["origin"] = [x0, c["origin"][1], c["origin"][2]]
                c["size"] = [w, c["size"][1], c["size"][2]]
        self.bone("right_item")["pivot"] = [-5.0, 12, 0]
        self.cursor = [96.0, 0.0, 16.0]  # packer (64..96 x 0..16 hold the HD face and bangs): x, y, row height (units) over the free area (x>=64 or y>=64)
        self.extra = []                  # (bone, cube) of the hair and cloth pieces

    def bone(self, name):
        return next(b for b in self.bones if b["name"] == name)

    def alloc(self, w, h, d):
        bw, bh = 2 * (w + d), h + d
        bw, bh = math.ceil(bw), math.ceil(bh)
        x, y, row = self.cursor
        if x + bw > TW:
            x, y, row = (64.0 if y + row < 64 else 0.0), y + row, 0.0
            if y < 64 and x == 0.0:
                x = 64.0
        if y + bh > 64 and x >= 64 and y < 64:
            x, y, row = 0.0, 64.0, 0.0
        uv = [x, y]
        self.cursor = [x + bw, y, max(row, bh)]
        assert y + bh <= TH, "texture full"
        return uv

    def add(self, bone, origin, size, parent="head", pivot=None, inflate=0.0, rotation=None, cube_pivot=None, cube_rot=None):
        names = [b["name"] for b in self.bones]
        if bone not in names:
            pv = pivot or self.bone(parent)["pivot"]
            self.bones.append(dict(name=bone, parent=parent, pivot=pv, cubes=[], **({"rotation": rotation} if rotation else {})))
        uv = self.alloc(*size)
        cube = dict(origin=origin, size=size, uv=uv, inflate=inflate)
        if cube_rot:
            cube["pivot"], cube["rotation"] = cube_pivot, cube_rot
        self.bone(bone)["cubes"].append(cube)
        self.extra.append((bone, cube))
        return faces(uv[0], uv[1], *size)

    def json(self):
        bones = []
        for b in self.bones:
            o = {"name": b["name"], "pivot": b["pivot"]}
            if b["parent"]:
                o["parent"] = b["parent"]
            if b.get("rotation"):
                o["rotation"] = b["rotation"]
            if b["cubes"]:
                o["cubes"] = [dict({"origin": c["origin"], "size": c["size"], "uv": cube_uv(c)},
                                   **({"inflate": c["inflate"]} if c["inflate"] else {}),
                                   **({"pivot": c["pivot"], "rotation": c["rotation"]} if c.get("rotation") else {})) for c in b["cubes"]]
            bones.append(o)
        return {"format_version": "1.12.0", "minecraft:geometry": [{
            "description": {"identifier": "geometry.unknown", "texture_width": TW, "texture_height": TH,
                            "visible_bounds_width": 3, "visible_bounds_height": 3.5, "visible_bounds_offset": [0, 1.25, 0]},
            "bones": bones}]}


HEAD, HAT = faces(0, 0, 8, 8, 8), faces(32, 0, 8, 8, 8)
# the face and the bangs at twice the resolution (user, 3 Dec: "512 if needed, but beautiful"): their north faces map,
# through GeckoLib's per-face UV, to 16x16 units (64x64 px) of their own in the free area
FACE_HD, FRINGE_HD = (64, 0, 8, 8, 2), (80, 0, 8, 8, 2)
HEAD["north"], HAT["north"] = FACE_HD, FRINGE_HD
BODY, JACKET = faces(16, 16, 8, 12, 4), faces(16, 32, 8, 12, 4)
RARM, RSLEEVE = faces(40, 16, 3, 12, 4), faces(40, 32, 3, 12, 4)
LARM, LSLEEVE = faces(32, 48, 3, 12, 4), faces(48, 48, 3, 12, 4)
RLEG, RPANTS = faces(0, 16, 4, 12, 4), faces(0, 32, 4, 12, 4)
LLEG, LPANTS = faces(16, 48, 4, 12, 4), faces(0, 48, 4, 12, 4)


# ------------------------------------------------------------------ painting helpers

Z = 4   # the HD face is drawn this many times larger, then scaled down: smooth curves instead of stair steps


def hd_layer(p, region, draw):
    """Draws on a transparent canvas Z times the size of an HD region (64x64 px), scales it down and lays it over."""
    n = int(region[2] * region[4] * S)
    canvas = Image.new("RGBA", (n * Z, n * Z), (0, 0, 0, 0))
    draw(canvas, ImageDraw.Draw(canvas))
    small = canvas.resize((n, n), Image.LANCZOS)
    box = (int(region[0] * S), int(region[1] * S))
    p.img.alpha_composite(small, box)


def eye(img, box, c, flip):
    """One anime eye in a canvas, its outer corner on the left (flip mirrors it to the right)."""
    skin, iris, lash = c["skin"], c["eye"], c.get("lash", (44, 28, 36, 255))
    x0, y0, x1, y1 = box
    n = img.size[0]
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    # the lid's crease, faint
    d.arc([x0 - 2, y0 - 16, x1 + 8, y0 + 34], 200, 318, fill=shade(skin, 0.8), width=4)
    # the white, an almond
    white = Image.new("L", img.size, 0)
    ImageDraw.Draw(white).ellipse([x0 + 2, y0 + 6, x1 - 2, y1 - 4], fill=255)
    d.bitmap((0, 0), white, fill=(250, 247, 250, 255))
    # the iris: tall, dark at the top under the lash, bright below; clipped by the white
    ix0, ix1 = x0 + 12, x0 + 52
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).ellipse([ix0, y0 + 2, ix1, y1 - 2], fill=255)
    mask = Image.composite(mask, Image.new("L", img.size, 0), white)
    grad = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(grad)
    top, mid, low = shade(iris, 0.32), iris, mix(shade(iris, 1.35), (255, 255, 255, 255), 0.18)
    for y in range(y0, y1 + 1):
        t = (y - y0) / max(1, y1 - y0)
        col = mix(top, mid, t / 0.55) if t < 0.55 else mix(mid, low, (t - 0.55) / 0.45)
        gd.line([(ix0, y), (ix1, y)], fill=col)
    layer.paste(grad, (0, 0), mask)
    d.ellipse([ix0, y0 + 2, ix1, y1 - 2], outline=shade(iris, 0.38), width=4)
    if c.get("pupil", True):
        d.ellipse([ix0 + 13, y0 + 20, ix0 + 27, y0 + 46], fill=mix(shade(iris, 0.12), (16, 10, 18, 255), 0.4))
    # a soft brighter crescent low in the iris
    glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse([ix0 + 6, y0 + 40, ix1 - 6, y1 - 6], fill=mix(iris, (255, 255, 255, 255), 0.45)[:3] + (110,))
    layer.alpha_composite(Image.composite(glow, Image.new("RGBA", img.size, (0, 0, 0, 0)), mask))
    # the lights
    d.ellipse([ix0 + 4, y0 + 12, ix0 + 19, y0 + 29], fill=(255, 255, 255, 255))
    d.ellipse([ix1 - 13, y0 + 46, ix1 - 6, y0 + 53], fill=(255, 255, 255, 235))
    # the upper lash: thick, thinning to the inner corner, with a flick out at the outer corner
    d.polygon([(x0 - 16, y0 - 2), (x0 - 2, y0 + 10), (x0 + 14, y0 + 2), (x0 + 34, y0 - 1), (x1 - 6, y0 + 5), (x1 + 3, y0 + 18),
               (x1 - 2, y0 + 17), (x1 - 12, y0 + 12), (x0 + 34, y0 + 9), (x0 + 14, y0 + 12), (x0 + 2, y0 + 20), (x0 - 6, y0 + 12)],
              fill=lash)
    d.line([(x0 - 2, y0 + 10), (x0 - 12, y0 + 6)], fill=lash, width=4)   # a second small lash at the corner
    # the lower line, soft, on the outer half
    d.arc([x0 + 2, y0 + 6, x1 - 2, y1 - 2], 95, 165, fill=mix(skin, lash, 0.5), width=4)
    # the brow, high and gentle
    brow = mix(c.get("brow", shade(c["hair"], 0.8)), skin, 0.15)
    d.arc([x0 - 4, y0 - 44, x1 + 8, y0 + 14], 205, 302, fill=brow, width=6)
    if flip:
        layer = layer.transpose(Image.FLIP_LEFT_RIGHT)
    img.alpha_composite(layer)


def face(p, c):
    """The face, 64x64 px (FACE_HD): big anime eyes with a gradient iris, two lights and a thick lash line, a hint of a
    nose, a small mouth, soft blush, gentle shading. User, 3 Dec: the first small-eyed faces looked scary."""
    skin = c["skin"]
    n = 64 * Z

    def draw(img, d):
        # the skin, a touch darker at the sides and under the hairline, lighter on the cheeks
        px = img.load()
        for y in range(n):
            for x in range(n):
                side = abs(x - n / 2) / (n / 2)
                f = 1.02 - 0.09 * side ** 3 - (0.05 if y < n * 0.2 else 0) + (0.0 if y < n * 0.75 else -0.04 * (y - n * 0.75) / (n * 0.25))
                px[x, y] = shade(skin, f)
        # blush, blurred
        blush = Image.new("RGBA", img.size, (0, 0, 0, 0))
        bd = ImageDraw.Draw(blush)
        for bx in (30, n - 30 - 52):
            bd.ellipse([bx, 196, bx + 52, 218], fill=(240, 128, 140, 110))
        img.alpha_composite(blush.filter(ImageFilter.GaussianBlur(9)))
        # the eyes: the left drawn as it is, the right as its mirror
        box = (38, 116, 98, 188)
        eye(img, box, c, False)
        eye(img, box, c, True)
        # a hint of a nose: a small shadow and a light
        d.line([(n // 2 + 3, 196), (n // 2 + 6, 204)], fill=shade(skin, 0.84), width=4)
        d.point([(n // 2 - 2, 200)], fill=shade(skin, 1.06))
        # the mouth: a small soft curve and a lighter lower lip
        lip = c.get("lip", (212, 112, 124, 255))
        d.arc([n // 2 - 15, 204, n // 2 + 15, 224], 25, 155, fill=shade(lip, 0.85), width=5)
        d.ellipse([n // 2 - 7, 222, n // 2 + 7, 229], fill=mix(lip, skin, 0.55))
        for m in c.get("marks", []):   # (x, y, w, h, colour) a dot, or ("poly", colour, points), in face px
            if m[0] == "poly":
                d.polygon([(x * Z, y * Z) for x, y in m[2]], fill=rgb(m[1]))
            else:
                d.ellipse([m[0] * Z, m[1] * Z, (m[0] + m[2]) * Z, (m[1] + m[3]) * Z], fill=rgb(m[4]))

    hd_layer(p, FACE_HD, draw)


def head_hair(p, hair, front_rows=1.5, side_drop=5.0, back_drop=8.0):
    """Hair on the head box: the top all hair, sides and back down to some row; front a hairline."""
    p.hair(HEAD["up"], hair, vertical=False)
    p.hair(HEAD["down"], shade(hair, 0.8))
    for k in ("east", "west"):
        p.fill_noise(HEAD[k], (0, 0, 0, 0), 0)  # placeholder
    for k in ("east", "west"):
        p.hair(HEAD[k], hair, y1=side_drop)
    p.hair(HEAD["south"], hair, y1=back_drop)
    p.hair(HEAD["north"], hair, y1=front_rows)


def skin_sides(p, skin):
    for k in ("east", "west", "south", "down"):
        p.fill_noise(HEAD[k], skin, 0.01)
    # an ear on each side
    for k in ("east", "west"):
        p.rect(HEAD[k], shade(skin, 0.9), 3.5, 4.0, 5.0, 6.0)


def limb(p, r, c, amount=0.04):
    for k in r:
        p.fill_noise(r[k], c, amount)


def band(p, r, c, y0, y1, sides=("north", "south", "east", "west")):
    for k in sides:
        p.rect(r[k], c, 0, y0, r[k][2], y1)


def seam(p, r, c, x, y0=0.0, y1=None):
    """A vertical line on a face at unit x."""
    rx, ry, w, h, k = unpack(r)
    y1 = h if y1 is None else y1
    for py in range(int((ry + y0 * k) * S), int((ry + y1 * k) * S)):
        p.px[int((rx + x * k) * S), py] = c


def sole(p, r, c):
    p.rect(r["down"], c)
    band(p, r, shade(c, 0.85), 11.4, 12)


def headband(p, plate, cloth, y0=1.1, y1=2.0, symbol=True):
    """A forehead protector across the hat layer's front and sides (its plate is raised in 3D by sculpt)."""
    p.plates.append((y0, y1))
    for k in ("north", "east", "west", "south"):
        p.rect(HAT[k], cloth, 0, y0, HAT[k][2], y1)
    p.rect(HAT["north"], plate, 1.6, y0 - 0.1, 6.4, y1 + 0.1)
    p.rect(HAT["north"], shade(plate, 1.25), 1.6, y0 - 0.1, 6.4, y0 + 0.15)
    if symbol:   # the Leaf's swirl, engraved in the plate
        def swirl(img, d):
            n = img.size[0]
            cx, cy = n // 2, int((y0 + y1) / 2 / 8 * n)
            ink = (64, 70, 80, 255)
            d.arc([cx - 14, cy - 11, cx + 10, cy + 11], 40, 360, fill=ink, width=4)
            d.arc([cx - 7, cy - 5, cx + 5, cy + 5], 0, 300, fill=ink, width=3)
            d.line([(cx + 8, cy - 8), (cx + 22, cy - 16)], fill=ink, width=4)
        hd_layer(p, HAT["north"], swirl)


def fringe(p, hair, shape):
    """Bangs on the hat layer's front: shape is a list of (x0, x1, depth) columns in units."""
    f = HAT["north"]
    p.fringes.append((hair, shape))
    fx, fy, _, _, k = unpack(f)
    for x0, x1, depth in shape:
        p.hair(f, hair, x0=x0, x1=x1, y0=0, y1=depth, highlight=False)
        # strand tips instead of a flat block edge: locks of uneven width and length, each tapering to a point
        bottom = int((fy + depth * k) * S)
        X, X_end = int((fx + x0 * k) * S), int((fx + x1 * k) * S)
        while X < X_end:
            lock = p.rnd.randint(5, 9)
            reach = p.rnd.randint(4, 9) if depth < 4 else p.rnd.randint(2, 5)   # long side locks taper less
            lean = p.rnd.uniform(-0.25, 0.25)                                     # where along the lock the point sits
            for i in range(lock):
                if X + i >= X_end:
                    break
                t = abs(i - (lock - 1) * (0.5 + lean)) / max(1.0, (lock - 1) * (0.5 + abs(lean)))
                cut = int(reach * min(1.0, t) ** 0.8)
                for Y in range(max(int(fy * S), bottom - cut), bottom):
                    p.px[X + i, Y] = (0, 0, 0, 0)
                if bottom - cut - 1 >= int(fy * S):
                    p.px[X + i, bottom - cut - 1] = shade(hair, 0.8)   # a darker tip
            X += lock
    p.hair(HAT["up"], hair, vertical=False)


def gloves(p, arm, c, y0=8.0):
    for k in ("north", "south", "east", "west"):
        p.rect(arm[k], c, 0, y0, arm[k][2], 12)
    p.rect(arm["down"], c)


# ------------------------------------------------------------------ the heroines

def base(seed, skin):
    p = Painter(seed)
    m = Model()
    for r in (BODY, RARM, LARM, RLEG, LLEG):
        limb(p, r, skin, 0.012)   # smooth skin: heavy noise read as dirt (user, 3 Dec)
    skin_sides(p, skin)
    return p, m


def sakura(name="sakura"):
    skin, hair, red = rgb("f4d6c2"), rgb("f4a6c0"), rgb("b8262e")
    p, m = base(1, skin)
    face(p, dict(skin=skin, eye=rgb("3fa86a"), hair=hair, brow=rgb("d07e9c")))
    head_hair(p, hair, front_rows=1.0, side_drop=7.0, back_drop=8.0)
    fringe(p, hair, [(0, 1.2, 6.5), (1.2, 2.5, 2.6), (2.5, 3.6, 1.8), (4.4, 5.5, 1.8), (5.5, 6.8, 2.6), (6.8, 8, 6.5)])
    for k in ("east", "west"):
        p.hair(HAT[k], hair, y1=7.4)
    p.hair(HAT["south"], hair, y1=8)
    headband(p, rgb("c9ced6"), red, 0.7, 1.5, symbol=True)
    # shoulder-length hair below the head at the back
    r = m.add("hair_back", [-4.5, 20.5, 3.4], [9, 4, 1.4])
    for k in r:
        p.hair(r[k], hair)
    # red sleeveless qipao-cut top, white circle on the back, black shorts under a pink apron skirt
    limb(p, BODY, red, 0.03)
    p.rect(BODY["north"], shade(red, 0.85), 3.6, 0, 4.4, 9)          # the zip
    p.rect(BODY["north"], skin, 2.2, 0, 5.8, 1.0)                     # the collar's opening
    p.rect(BODY["south"], rgb("f2f2f2"), 2.5, 2.5, 5.5, 5.5)          # the Haruno circle
    p.rect(BODY["south"], red, 3.2, 3.2, 4.8, 4.8)
    band(p, BODY, rgb("2a2a30"), 9, 12)
    for k in ("north", "south", "east", "west"):
        p.rect(BODY[k], rgb("e9839f"), 0, 9.5, BODY[k][2], 12)        # the pink skirt flaps over the shorts
    s = m.add("skirt", [-4.3, 8.5, -2.3], [8.6, 3.5, 4.6], parent="body")
    for k in s:
        p.fill_noise(s[k], rgb("e9839f"), 0.05)
    for k in ("north", "south"):
        seam(p, s[k], rgb("c9627e"), 4.3)
    p.clear(s["up"])
    p.clear(s["down"])
    for leg in (RLEG, LLEG):
        band(p, leg, rgb("2a2a30"), 0, 3)                              # the shorts
        band(p, leg, rgb("2c2c34"), 7, 12)                             # knee boots
        sole(p, leg, rgb("2c2c34"))
    for arm in (RARM, LARM):
        gloves(p, arm, rgb("2a2a30"), 8.5)
        band(p, arm, rgb("8a8a92"), 8.5, 9)                            # elbow pads' edge
    return name, m, p


def hinata(name="hinata"):
    skin, hair = rgb("f6e2d6"), rgb("2b2c55")
    p, m = base(2, skin)
    face(p, dict(skin=skin, eye=rgb("dcd6ee"), pupil=False, hair=hair, brow=rgb("2b2c55"), lip=rgb("d49aa4")))
    head_hair(p, hair, front_rows=1.0, side_drop=8.0, back_drop=8.0)
    fringe(p, hair, [(0, 1.3, 8.0), (1.3, 6.7, 2.6), (6.7, 8, 8.0)])  # blunt bangs and the long side locks
    for k in ("east", "west", "south"):
        p.hair(HAT[k], hair)
    # the long hair down her back to the waist (on the body, so it hangs when she looks down)
    r = m.add("hair_long", [-4.4, 11.0, 2.2], [8.8, 13, 1.2], parent="body")
    for k in r:
        p.hair(r[k], hair)
    # lavender-white jacket with a violet trim, navy trousers, the protector round her neck
    jacket, trim = rgb("ece6f4"), rgb("8a6fb0")
    limb(p, BODY, jacket, 0.03)
    p.rect(BODY["north"], trim, 3.7, 0, 4.3, 12)
    p.rect(BODY["north"], rgb("2e3150"), 1.5, 0, 6.5, 1.2)            # the forehead protector worn as a collar
    p.rect(BODY["north"], rgb("c9ced6"), 3.0, 0.1, 5.0, 1.0)
    band(p, BODY, trim, 11.2, 12)
    for arm in (RARM, LARM):
        limb(p, arm, jacket, 0.03)
        band(p, arm, trim, 10.6, 11.2)
        band(p, arm, skin, 11.2, 12)
        p.rect(arm["down"], skin)
    for leg in (RLEG, LLEG):
        limb(p, leg, rgb("2e3150"), 0.04)
        band(p, leg, rgb("1d1e30"), 10.5, 12)
        sole(p, leg, rgb("1d1e30"))
    return name, m, p


def ino(name="ino"):
    skin, hair, purple = rgb("f5dcc9"), rgb("f2dc8c"), rgb("6c3c96")
    p, m = base(3, skin)
    face(p, dict(skin=skin, eye=rgb("4aa0d8"), hair=hair, brow=rgb("c9b066")))
    head_hair(p, hair, front_rows=1.0, side_drop=6.0, back_drop=8.0)
    # the long bang over her right eye (the viewer's left), the rest swept back
    fringe(p, hair, [(0, 1.0, 6.4), (1.0, 3.6, 6.4), (3.6, 4.6, 1.6), (4.6, 7.0, 1.1), (7.0, 8, 4.0)])
    for k in ("east", "west", "south"):
        p.hair(HAT[k], hair)
    # the long ponytail: a tie at the back of the head, then down past the shoulders (on the body)
    t = m.add("pony_tie", [-1.25, 27.5, 3.8], [2.5, 2.5, 1.6])
    for k in t:
        p.hair(t[k], hair)
    r = m.add("ponytail", [-1.5, 12.0, 2.6], [3, 16, 1.6], parent="body")
    for k in r:
        p.hair(r[k], hair)
    # purple wrap top that leaves the middle bare, purple skirt, arm and leg wraps
    limb(p, BODY, purple, 0.03)
    p.rect(BODY["north"], skin, 0, 5.0, 8, 8.0)
    p.rect(BODY["south"], skin, 0, 5.0, 8, 8.0)
    p.rect(BODY["east"], skin, 0, 5.0, 4, 8.0)
    p.rect(BODY["west"], skin, 0, 5.0, 4, 8.0)
    band(p, BODY, rgb("4e2a6c"), 8.0, 12)
    s = m.add("skirt", [-4.3, 7.0, -2.3], [8.6, 5.0, 4.6], parent="body")
    for k in s:
        p.fill_noise(s[k], rgb("5a3080"), 0.05)
    for k in ("north", "south", "east", "west"):
        seam(p, s[k], rgb("3e2058"), 0.4)
    p.rect(s["north"], skin, 5.6, 1.5, 6.6, 5.0)                    # the slit
    p.clear(s["up"])
    p.clear(s["down"])
    for arm in (RARM, LARM):
        band(p, arm, rgb("6c3c96"), 0, 3.5)
        band(p, arm, rgb("e8e4dc"), 6.5, 11.5)                        # the arm wraps
        for y in (7.2, 8.4, 9.6, 10.8):
            band(p, arm, rgb("cfc9be"), y, y + 0.25)
    for leg in (RLEG, LLEG):
        band(p, leg, rgb("e8e4dc"), 4, 9)
        for y in (5.0, 6.4, 7.8):
            band(p, leg, rgb("cfc9be"), y, y + 0.25)
        band(p, leg, rgb("3c3c46"), 9, 12)
        sole(p, leg, rgb("3c3c46"))
    return name, m, p


def konan(name="konan"):
    skin, hair = rgb("f3e2dc"), rgb("6a7ec6")
    p, m = base(4, skin)
    face(p, dict(skin=skin, eye=rgb("d4a240"), hair=hair, brow=rgb("56679f"), lip=rgb("8f6fa8"),
                 lash=rgb("3a3060"), marks=[(31, 58, 2, 2, "8a7fb4")]))     # the labret and the violet lips
    head_hair(p, hair, front_rows=1.0, side_drop=7.0, back_drop=8.0)
    fringe(p, hair, [(0, 1.0, 6.0), (1.0, 4.4, 2.6), (4.4, 7.0, 1.3), (7.0, 8, 6.0)])
    for k in ("east", "west", "south"):
        p.hair(HAT[k], hair, y1=6.5)
    b = m.add("bun", [-1.6, 29.0, 2.6], [3.2, 3.2, 2.8])
    for k in b:
        p.hair(b[k], hair, vertical=False)
    fl = m.add("paper_flower", [-4.6, 28.6, -1.6], [1.0, 2.6, 2.6])      # the paper rose on her left side
    for k in fl:
        p.fill_noise(fl[k], rgb("dfe6f2"), 0.05)
        p.rect(fl[k], rgb("b8c4dc"), 0.6, 0.6, fl[k][2] - 0.6, fl[k][3] - 0.6)
    # the Akatsuki cloak: black, red clouds edged white, the high collar
    cloak, cloud = rgb("1a1a20"), rgb("c0262c")
    limb(p, BODY, cloak, 0.04)
    for arm in (RARM, LARM):
        limb(p, arm, cloak, 0.04)
        band(p, arm, skin, 11.0, 12)
        p.rect(arm["down"], skin)
    for leg in (RLEG, LLEG):
        limb(p, leg, cloak, 0.04)
        band(p, leg, rgb("2e2e38"), 10.6, 12)
        sole(p, leg, rgb("2e2e38"))

    def cloud_at(r, cx, cy):
        for dx, dy, rad in ((0, 0, 1.0), (1.1, 0.2, 0.8), (-1.0, 0.25, 0.75)):
            X, Y = (r[0] + cx + dx) * S, (r[1] + cy + dy) * S
            for py in range(int(Y - rad * S - 1), int(Y + rad * S + 2)):
                for px in range(int(X - rad * S - 1), int(X + rad * S + 2)):
                    dd = math.hypot(px - X, py - Y) / S
                    if r[0] * S <= px < (r[0] + r[2]) * S and r[1] * S <= py < (r[1] + r[3]) * S:
                        if dd <= rad:
                            p.px[px, py] = cloud
                        elif dd <= rad + 0.3 and p.px[px, py] != cloud:
                            p.px[px, py] = (240, 240, 240, 255)
    cloud_at(BODY["north"], 2.4, 4.0)
    cloud_at(BODY["south"], 4.0, 6.5)
    cloud_at(RARM["north"], 1.5, 6.0)
    cloud_at(LARM["north"], 1.5, 3.0)
    cloud_at(RLEG["north"], 2.0, 6.5)
    p.rect(BODY["north"], cloak, 0, 0, 8, 1.6)
    p.rect(BODY["north"], cloud, 0, 1.4, 8, 1.6)                        # the collar's red lining
    return name, m, p


def temari(name="temari"):
    skin, hair = rgb("f0d2b4"), rgb("e4c66e")
    p, m = base(5, skin)
    face(p, dict(skin=skin, eye=rgb("3d8f7f"), hair=hair, brow=rgb("b89a4a")))
    head_hair(p, hair, front_rows=1.0, side_drop=5.0, back_drop=7.0)
    fringe(p, hair, [(0, 1.4, 3.0), (1.4, 2.8, 2.4), (2.8, 4.0, 1.4), (4.0, 5.2, 2.0), (5.2, 6.6, 1.5), (6.6, 8, 3.0)])
    headband(p, rgb("c9ced6"), rgb("3a3a44"), 0.5, 1.3, symbol=False)
    # four short spiky pigtails, two each side at the back
    for i, (ox, oy) in enumerate(((-5.6, 28.0), (-5.4, 25.4), (3.6, 28.0), (3.4, 25.4))):
        r = m.add("pigtails", [ox, oy, 1.0], [2.0, 2.4, 2.0])
        for k in r:
            p.hair(r[k], hair, vertical=False)
    # dark violet kimono-dress with a wide red sash, fishnet on the shins
    dress, sash = rgb("2e2240"), rgb("b42430")
    limb(p, BODY, dress, 0.04)
    p.rect(BODY["north"], rgb("4a3a66"), 0, 0, 3.5, 4.5)              # the crossed collar
    p.rect(BODY["north"], rgb("4a3a66"), 4.5, 0, 8, 4.5)
    band(p, BODY, sash, 6.0, 8.0)
    p.rect(BODY["north"], shade(sash, 0.75), 3.6, 6.0, 4.4, 8.0)
    s = m.add("skirt", [-4.4, 6.0, -2.4], [8.8, 6.0, 4.8], parent="body")
    for k in s:
        p.fill_noise(s[k], dress, 0.05)
    p.rect(s["north"], shade(dress, 1.25), 0, 5.4, s["north"][2], 6.0)
    p.clear(s["up"])
    p.clear(s["down"])
    for arm in (RARM, LARM):
        band(p, arm, dress, 0, 7.0)
        band(p, arm, rgb("3a3a44"), 10.4, 12)
    for leg in (RLEG, LLEG):
        limb(p, leg, dress, 0.04)
        for y in range(16, 40, 2):                                     # fishnet
            for x in range(0, 16, 2):
                p.dot(leg["north"], x + (y // 2) % 2, y, rgb("1a1520"))
        band(p, leg, rgb("2a2a30"), 9.5, 12)
        sole(p, leg, rgb("2a2a30"))
        band(p, leg, skin, 4.0, 9.5)
        for y in range(4 * S, int(9.5 * S), 2):
            for k in ("north", "east", "west", "south"):
                for x in range(0, int(leg[k][2] * S), 2):
                    p.dot(leg[k], x + (y // 2) % 2, y, rgb("2a2430"))
    return name, m, p


def tenten(name="tenten"):
    skin, hair = rgb("f2d6bc"), rgb("5a3a24")
    p, m = base(6, skin)
    face(p, dict(skin=skin, eye=rgb("6a4a32"), hair=hair, brow=rgb("4a2e1c")))
    head_hair(p, hair, front_rows=1.0, side_drop=4.5, back_drop=6.5)
    fringe(p, hair, [(0, 1.0, 4.5), (1.0, 2.6, 1.8), (2.6, 3.8, 2.4), (4.2, 5.4, 2.4), (5.4, 7.0, 1.8), (7.0, 8, 4.5)])
    for side in (-1, 1):
        r = m.add("buns", [(-3.6 if side < 0 else 1.0), 30.6, -0.8], [2.6, 2.6, 2.6])
        for k in r:
            p.hair(r[k], hair, vertical=False)
    top, pants = rgb("e8a0b4"), rgb("2e4a3a")
    limb(p, BODY, top, 0.03)
    p.rect(BODY["north"], rgb("b8586e"), 3.7, 0, 4.3, 7.5)
    for y in (1.6, 3.2, 4.8):
        p.rect(BODY["north"], rgb("f4e0a0"), 3.3, y, 4.7, y + 0.5)       # the frog buttons
    band(p, BODY, rgb("b8586e"), 7.5, 8.2)
    band(p, BODY, pants, 8.2, 12)
    for arm in (RARM, LARM):
        band(p, arm, top, 0, 3.0)
        gloves(p, arm, rgb("3a3a44"), 9.5)
    for leg in (RLEG, LLEG):
        limb(p, leg, pants, 0.04)
        band(p, leg, rgb("1e1e26"), 9.5, 12)
        sole(p, leg, rgb("1e1e26"))
    return name, m, p


def shizune(name="shizune"):
    skin, hair = rgb("f2dccb"), rgb("1c1a22")
    p, m = base(7, skin)
    face(p, dict(skin=skin, eye=rgb("2a2a3a"), hair=hair, brow=rgb("1c1a22")))
    head_hair(p, hair, front_rows=1.0, side_drop=7.5, back_drop=8.0)
    fringe(p, hair, [(0, 1.2, 7.5), (1.2, 3.0, 2.2), (3.0, 5.0, 1.6), (5.0, 6.8, 2.2), (6.8, 8, 7.5)])
    for k in ("east", "west", "south"):
        p.hair(HAT[k], hair)
    r = m.add("hair_back", [-4.5, 22.0, 3.4], [9, 3, 1.3])
    for k in r:
        p.hair(r[k], hair)
    kimono, trim = rgb("26232e"), rgb("d8d4dc")
    limb(p, BODY, kimono, 0.04)
    p.rect(BODY["north"], trim, 2.2, 0, 3.0, 5.0)
    p.rect(BODY["north"], trim, 5.0, 0, 5.8, 5.0)
    p.rect(BODY["north"], skin, 3.0, 0, 5.0, 2.0)
    band(p, BODY, rgb("5a4a70"), 6.0, 7.2)
    s = m.add("skirt", [-4.3, 5.0, -2.3], [8.6, 7.0, 4.6], parent="body")
    for k in s:
        p.fill_noise(s[k], kimono, 0.05)
    p.rect(s["north"], trim, 0, 6.4, s["north"][2], 7.0)
    p.clear(s["up"])
    p.clear(s["down"])
    for arm in (RARM, LARM):
        limb(p, arm, kimono, 0.04)
        band(p, arm, trim, 10.4, 11.0)
        band(p, arm, skin, 11.0, 12)
        p.rect(arm["down"], skin)
    for leg in (RLEG, LLEG):
        band(p, leg, kimono, 0, 5)
        band(p, leg, rgb("2a2a30"), 9.5, 12)
        sole(p, leg, rgb("2a2a30"))
    return name, m, p


def karin(name="karin"):
    skin, hair = rgb("f6dcd0"), rgb("c8283a")
    p, m = base(8, skin)
    face(p, dict(skin=skin, eye=rgb("b01e2e"), hair=hair, brow=rgb("9a1c2a")))
    head_hair(p, hair, front_rows=1.0, side_drop=7.0, back_drop=8.0)
    fringe(p, hair, [(0, 1.2, 6.5), (1.2, 2.8, 2.6), (2.8, 4.4, 1.6), (4.4, 6.0, 2.2), (6.0, 8, 3.6)])
    for k in ("east", "west", "south"):
        p.hair(HAT[k], hair, y1=7.0)
    # the glasses: dark rounded frames round the eyes on the hat layer, the lenses faintly bright
    def glasses(img, d):
        for x0 in (30, 148):
            d.rounded_rectangle([x0, 108, x0 + 78, 196], radius=18, fill=(255, 255, 255, 28), outline=rgb("2a2028"), width=7)
        d.line([(108, 140), (148, 140)], fill=rgb("2a2028"), width=6)
    hd_layer(p, FRINGE_HD, glasses)
    r = m.add("hair_back", [-4.5, 19.5, 3.4], [9, 5, 1.4])
    for k in r:
        p.hair(r[k], hair)
    top = rgb("9a86c4")
    limb(p, BODY, top, 0.03)
    p.rect(BODY["north"], shade(top, 0.8), 3.7, 0, 4.3, 7.0)
    band(p, BODY, rgb("2a2a30"), 7.5, 12)
    for arm in (RARM, LARM):
        band(p, arm, top, 0, 3.0)
    for leg in (RLEG, LLEG):
        band(p, leg, rgb("2a2a30"), 0, 2.5)
        band(p, leg, rgb("1c1c22"), 4.0, 12)                            # the long black stockings
        sole(p, leg, rgb("1c1c22"))
    return name, m, p


def samui(name="samui"):
    skin, hair = rgb("f4dcc8"), rgb("f0e2a0")
    p, m = base(9, skin)
    face(p, dict(skin=skin, eye=rgb("8cb0d0"), hair=hair, brow=rgb("cbb870")))
    head_hair(p, hair, front_rows=1.0, side_drop=7.0, back_drop=8.0)
    fringe(p, hair, [(0, 1.2, 6.8), (1.2, 4.0, 2.4), (4.0, 6.8, 1.8), (6.8, 8, 6.8)])
    for k in ("east", "west", "south"):
        p.hair(HAT[k], hair, y1=7.2)
    vest, under = rgb("d8dcdc"), rgb("2a2e3a")
    limb(p, BODY, under, 0.03)
    p.rect(BODY["north"], vest, 0, 0, 3.4, 9)
    p.rect(BODY["north"], vest, 4.6, 0, 8, 9)
    for y in (3.0, 5.5):
        p.rect(BODY["north"], shade(vest, 0.85), 0.5, y, 3.0, y + 1.6)   # the vest's pockets
        p.rect(BODY["north"], shade(vest, 0.85), 5.0, y, 7.5, y + 1.6)
    p.rect(BODY["south"], vest, 0, 0, 8, 9)
    band(p, BODY, under, 9, 12)
    for arm in (RARM, LARM):
        limb(p, arm, under, 0.03)
        band(p, arm, skin, 11.0, 12)
        p.rect(arm["down"], skin)
    for leg in (RLEG, LLEG):
        band(p, leg, under, 0, 3)
        band(p, leg, rgb("3a3e4a"), 8.0, 12)
        sole(p, leg, rgb("3a3e4a"))
    return name, m, p


def mei(name="mei"):
    skin, hair = rgb("f4dccb"), rgb("b4542e")
    p, m = base(10, skin)
    face(p, dict(skin=skin, eye=rgb("4c9a5a"), hair=hair, brow=rgb("8e3e20"), lip=rgb("c45a68")))
    head_hair(p, hair, front_rows=1.0, side_drop=8.0, back_drop=8.0)
    # the long fringe over her right eye, the two looped knots on top
    fringe(p, hair, [(0, 1.0, 8.0), (1.0, 4.0, 6.0), (4.0, 7.0, 1.4), (7.0, 8, 8.0)])
    for k in ("east", "west", "south"):
        p.hair(HAT[k], hair)
    for side in (-1, 1):
        r = m.add("knots", [(-3.4 if side < 0 else 1.4), 31.2, 0.4], [2.0, 2.2, 2.0])
        for k in r:
            p.hair(r[k], hair, vertical=False)
    r = m.add("hair_long", [-4.4, 4.0, 2.2], [8.8, 20, 1.2], parent="body")   # down to her knees
    for k in r:
        p.hair(r[k], hair)
    dress = rgb("2a4e86")
    limb(p, BODY, dress, 0.04)
    p.rect(BODY["north"], rgb("e4e0d8"), 3.0, 0, 5.0, 4.0)              # the mesh under the neckline
    p.rect(BODY["north"], shade(dress, 0.8), 0, 9.0, 8, 12)
    s = m.add("skirt", [-4.4, 3.0, -2.4], [8.8, 9.0, 4.8], parent="body")
    for k in s:
        p.fill_noise(s[k], dress, 0.05)
    p.rect(s["north"], skin, 5.4, 2.0, 6.4, 9.0)                       # the slit
    p.clear(s["up"])
    p.clear(s["down"])
    for arm in (RARM, LARM):
        limb(p, arm, dress, 0.04)
        band(p, arm, skin, 11.0, 12)
        p.rect(arm["down"], skin)
    for leg in (RLEG, LLEG):
        band(p, leg, rgb("1e2c48"), 9.5, 12)
        sole(p, leg, rgb("1e2c48"))
    return name, m, p


def tsunade(name="tsunade"):
    skin, hair = rgb("f4d8c0"), rgb("eed27e")
    p, m = base(11, skin)
    face(p, dict(skin=skin, eye=rgb("b08a3a"), hair=hair, brow=rgb("c4a85a"), lip=rgb("c86a74"),
                 marks=[("poly", "7a4ab8", [(32, 15), (35, 19), (32, 23), (29, 19)])]))   # the violet diamond on her brow
    head_hair(p, hair, front_rows=1.0, side_drop=7.0, back_drop=8.0)
    fringe(p, hair, [(0, 1.2, 7.0), (1.2, 3.4, 1.8), (4.6, 6.8, 1.8), (6.8, 8, 7.0)])
    for k in ("east", "west", "south"):
        p.hair(HAT[k], hair)
    for side in (-1, 1):   # two low tails, tied at the nape, down her back
        r = m.add("tails", [(-3.6 if side < 0 else 0.8), 12.0, 2.4], [2.8, 12, 1.4], parent="body")
        for k in r:
            p.hair(r[k], hair)
    coat, top = rgb("4e8a4e"), rgb("8e8e96")
    limb(p, BODY, top, 0.03)
    p.rect(BODY["north"], coat, 0, 0, 2.2, 12)                         # the open green haori
    p.rect(BODY["north"], coat, 5.8, 0, 8, 12)
    p.rect(BODY["south"], coat, 0, 0, 8, 12)
    p.rect(BODY["south"], rgb("c0c4b8"), 2.5, 2.0, 5.5, 5.5)            # the "gamble" mark's circle
    p.rect(BODY["south"], rgb("2a2a2a"), 3.4, 2.8, 4.6, 4.8)
    p.rect(BODY["north"], skin, 2.2, 0, 5.8, 2.5)
    band(p, BODY, rgb("3a4cb0"), 8.0, 8.8)
    for arm in (RARM, LARM):
        limb(p, arm, coat, 0.04)
        band(p, arm, skin, 11.0, 12)
        p.rect(arm["down"], skin)
    for leg in (RLEG, LLEG):
        limb(p, leg, rgb("3a3c4a"), 0.04)
        band(p, leg, rgb("2a2a30"), 10.0, 12)
        sole(p, leg, rgb("2a2a30"))
    return name, m, p


def copy_px(p, src, dst, x0=0.0, y0=0.0, x1=None, y1=None, f=1.0):
    """Copies part of one face rect (units of that face) onto a whole other face rect, nearest-pixel, shaded by f."""
    sx, sy, sw, sh, sk = unpack(src)
    dx, dy, dw, dh, dk = unpack(dst)
    x1 = sw if x1 is None else x1
    y1 = sh if y1 is None else y1
    W, H = max(1, int(dw * dk * S)), max(1, int(dh * dk * S))
    for j in range(H):
        for i in range(W):
            u = (sx + (x0 + (x1 - x0) * (i + 0.5) / W) * sk) * S
            v = (sy + (y0 + (y1 - y0) * (j + 0.5) / H) * sk) * S
            c = p.px[min(int(u), p.img.size[0] - 1), min(int(v), p.img.size[1] - 1)]
            p.px[int(dx * S) + i, int(dy * S) + j] = shade(c, f) if c[3] else c


def sculpt(p, m):
    """3D depth (user, 3 Dec: "if it were 3D it would look better"): hair with volume, bangs as real strands standing off
    the forehead, a raised forehead plate, a soft chest step that carries the outfit's own front. Runs after painting."""
    def sample(r, fu=0.5, fv=0.5):
        x, y, w, h, k = unpack(r)
        return p.px[int((x + w * k * fu) * S), int((y + h * k * fv) * S)]

    hair = sample(HEAD["up"])
    # no gap under the hair (user, 3 Dec: "a gap between hair and head, Konan and a few"): the hat layer floats half a
    # unit off the head, so the head's own sides and top carry the hair too, a shade darker, wherever the hat has it
    for k in ("up", "east", "west", "south"):
        hx, hy = int(HAT[k][0] * S), int(HAT[k][1] * S)
        x0, y0 = int(HEAD[k][0] * S), int(HEAD[k][1] * S)
        for j in range(int(HEAD[k][3] * S)):
            for i in range(int(HEAD[k][2] * S)):
                c = p.px[hx + i, hy + j]
                if c[3]:
                    p.px[x0 + i, y0 + j] = shade(c, 0.72)
    # the crown: hair piled on top, flush with the hat layer's sides so it reads as one volume, not a step
    r = m.add("hair_volume", [-4.5, 32.5, -4.5], [9.0, 0.6, 9.0])
    for k in r:
        p.hair(r[k], hair, vertical=k != "up")
    p.clear(r["down"])
    if sample(HAT["south"], 0.5, 0.6)[3]:   # hair to below the ears at the back: give it thickness
        r = m.add("hair_volume", [-4.3, 25.4, 4.35], [8.6, 6.9, 0.7])
        for k in r:
            p.hair(r[k], shade(hair, 0.95))
    for side in (-1, 1):   # the temples: hair puffed out over the hat layer
        if not sample(HAT["east" if side < 0 else "west"], 0.5, 0.35)[3]:
            continue
        r = m.add("hair_volume", [-5.0 if side < 0 else 4.5, 27.6, -4.0], [0.5, 4.9, 8.5])
        for k in r:
            p.hair(r[k], hair)
        p.clear(r["down"])
    # the bangs as strands: thin plates in front of the forehead, hinged at the hairline, tipped forward a little
    for col, shape in p.fringes:
        for x0, x1, depth in shape:
            side_lock = depth > 3.4
            x = x0
            while x < x1 - 0.2:
                w = min(x1 - x, p.rnd.uniform(0.9, 1.4))
                top = 32 - max(y1 for _, y1 in p.plates) if p.plates else 32.3   # below a forehead protector
                length = (depth - (32.3 - top)) * (1.0 if side_lock else p.rnd.uniform(0.75, 1.0))
                if length < 0.4:
                    x += 1.0
                    continue
                origin = [round(-4.0 + x, 3), round(top - length, 3), -4.95 if not side_lock else -4.85]
                r = m.add("bangs", origin, [round(w, 2), round(length, 2), 0.45], cube_pivot=[round(-4.0 + x + w / 2, 3), top, -4.7],
                          cube_rot=[0 if side_lock else round(p.rnd.uniform(6, 12), 1), 0, round(p.rnd.uniform(-4, 4), 1) if not side_lock else 0])
                for k in r:
                    p.hair(r[k], shade(col, 1.04 if k == "north" else 0.9))
                # a pointed tip: the lower corners cut away
                fx, fy, fw, fh = r["north"][:4]
                W, H = int(fw * S), int(fh * S)
                for i in range(W):
                    cut = int(min(H * 0.5, 7) * (abs(i - (W - 1) / 2) / max(1, (W - 1) / 2)) ** 1.2)
                    for j in range(H - cut, H):
                        p.px[int(fx * S) + i, int(fy * S) + j] = (0, 0, 0, 0)
                        p.px[int(r["south"][0] * S) + i, int(r["south"][1] * S) + j] = (0, 0, 0, 0)
                x += w
    # the forehead protector's plate, raised off the band
    for y0, y1 in p.plates:
        r = m.add("plate", [-2.5, round(32 - y1 - 0.1, 3), -4.9], [5.0, round(y1 - y0 + 0.2, 2), 0.35])
        copy_px(p, HAT["north"], r["north"], 1.6, y0 - 0.1, 6.4, y1 + 0.1)
        for k in ("up", "down", "east", "west", "south"):
            copy_px(p, HAT["north"], r[k], 3.0, y0 + 0.1, 3.4, y0 + 0.3, 0.8 if k != "up" else 1.1)
    # long hair ends in points, not a cut edge: the bottom of every hanging lock's sides goes jagged
    for b in m.bones:
        if b["name"] not in ("hair_back", "hair_long", "ponytail", "pigtails", "tails"):
            continue
        for c in b["cubes"]:
            if c["size"][1] < 2.5 or c.get("rotation"):
                continue
            fr = cube_faces(c)
            for k in ("north", "south", "east", "west"):
                fx, fy, fw, fh = fr[k]
                X0, Y0, W, H = int(fx * S), int(fy * S), int(round(fw * S)), int(round(fh * S))
                reach = min(H // 3, 10)
                x = 0
                while x < W:
                    lw = p.rnd.randint(4, 7)
                    deep = p.rnd.randint(reach // 2, reach)
                    for i in range(x, min(W, x + lw)):
                        cut = int(deep * (abs(i - x - (lw - 1) / 2) / max(1, (lw - 1) / 2)) ** 1.3)
                        for j in range(H - cut, H):
                            p.px[X0 + i, Y0 + j] = (0, 0, 0, 0)
                    x += lw
    # the skirt: its box becomes four panels hinged at the waist and flared out, so it hangs like cloth over the legs
    sk = next((b for b in m.bones if b["name"] == "skirt"), None)
    for c in (sk["cubes"][:] if sk else []):
        sk["cubes"].remove(c)
        fr = cube_faces(c)
        (ox, oy, oz), (w, h, d) = c["origin"], c["size"]
        ox, w = ox * 0.875, w * 0.875   # the body is 7 wide now, not 8
        a = 14.0 if h <= 4 else 10.0 if h <= 6 else 7.0   # long skirts flare less
        t, top = 0.3, oy + h
        for side, o, size, piv, rot, src in (
                ("north", [ox - 0.3, oy, oz], [w + 0.6, h, t], [0, top, oz], [a, 0, 0], fr["north"]),
                ("south", [ox - 0.3, oy, oz + d - t], [w + 0.6, h, t], [0, top, oz + d], [-a, 0, 0], fr["south"]),
                ("west", [ox + w - t, oy, oz - 0.3], [t, h, d + 0.6], [ox + w, top, 0], [0, 0, a], fr["west"]),
                ("east", [ox, oy, oz - 0.3], [t, h, d + 0.6], [ox, top, 0], [0, 0, -a], fr["east"])):
            r = m.add("skirt", [round(v, 3) for v in o], [round(v, 3) for v in size], parent="body", cube_pivot=[round(v, 3) for v in piv], cube_rot=rot)
            outer = side if side in ("north", "south") else ("west" if side == "west" else "east")
            inner = {"north": "south", "south": "north", "west": "east", "east": "west"}[outer]
            copy_px(p, src, r[outer])
            copy_px(p, src, r[inner], f=0.55)
            sw, sh = src[2], src[3]
            copy_px(p, src, r["down"], 0, sh - 0.25, sw, sh, 0.8)   # the hem
            p.clear(r["up"])
            for k in r:
                if k not in (outer, inner, "down", "up"):
                    copy_px(p, src, r[k], 0, 0, 0.25, sh, 0.8)
    # anime shade: the head's shadow on the neck and collar, and the bangs' shadow on the forehead
    for r in (BODY, JACKET):
        x, y, w, h, k = unpack(r["north"])
        for j in range(int(1.0 * S)):
            for i in range(int(w * S)):
                c = p.px[int(x * S) + i, int(y * S) + j]
                if c[3]:
                    p.px[int(x * S) + i, int(y * S) + j] = shade(c, 0.72 + 0.28 * j / S)
    fx, fy, _, _, fk = unpack(FACE_HD)
    for _, shape in p.fringes:
        for x0, x1, depth in shape:
            if depth > 3.4:
                continue   # side locks hang beside the face, no shadow across it
            for i in range(int(x0 * fk * S), int(x1 * fk * S)):
                for j in range(int(depth * fk * S), int((depth + 0.5) * fk * S)):
                    X, Y = int(fx * S) + i, int(fy * S) + j
                    c = p.px[X, Y]
                    if c[3]:
                        t = (j - depth * fk * S) / (0.5 * fk * S)
                        p.px[X, Y] = shade(c, 0.86 + 0.14 * t)
    # the chest: a soft step on the body's front, wearing the same cloth (rows 2.3..4.3 below the shoulders)
    r = m.add("chest", [-3.0, 19.7, -2.85], [6.0, 2.0, 0.85], parent="body")
    copy_px(p, BODY["north"], r["north"], 1.0, 2.3, 7.0, 4.3)
    copy_px(p, BODY["north"], r["up"], 1.0, 3.2, 7.0, 3.4, 1.04)   # mid-chest cloth: the top row may be a trim
    copy_px(p, BODY["north"], r["down"], 1.0, 4.1, 7.0, 4.3, 0.7)
    copy_px(p, BODY["north"], r["east"], 1.0, 2.3, 1.3, 4.3, 0.85)
    copy_px(p, BODY["north"], r["west"], 6.7, 2.3, 7.0, 4.3, 0.85)
    copy_px(p, BODY["north"], r["south"], 1.0, 2.3, 7.0, 4.3, 0.6)


def volume(p, m):
    """Light and shadow over the finished paint, so the body reads round: the sides darker, the front lit from above,
    a soft shadow where a limb meets the body. Only painted (opaque) pixels change."""
    def tint(r, f_of):
        x, y, w, h, k = unpack(r)
        X0, Y0, X1, Y1 = int(x * S), int(y * S), int((x + w * k) * S), int((y + h * k) * S)
        for Y in range(Y0, Y1):
            for X in range(X0, X1):
                c = p.px[X, Y]
                if c[3]:
                    p.px[X, Y] = shade(c, f_of((X - X0) / max(1, X1 - X0 - 1), (Y - Y0) / max(1, Y1 - Y0 - 1)))
    parts = [BODY, JACKET, RARM, RSLEEVE, LARM, LSLEEVE, RLEG, RPANTS, LLEG, LPANTS]
    for r in parts:
        joint = r in (RARM, RSLEEVE, LARM, LSLEEVE, RLEG, RPANTS, LLEG, LPANTS)
        top = (lambda t: 0.9 + 0.1 * min(1.0, t / 0.08)) if joint else (lambda t: 1.0)
        tint(r["north"], lambda u, t: (1.04 - 0.1 * t) * (0.94 + 0.06 * (1 - abs(u - 0.5) * 2) ** 0.5) * top(t))
        tint(r["south"], lambda u, t: (0.95 - 0.06 * t) * top(t))
        for k in ("east", "west"):
            tint(r[k], lambda u, t: (0.86 - 0.05 * t) * top(t))
    for k in ("east", "west"):
        tint(HEAD[k], lambda u, t: 0.92)
    for bone, cube in m.extra:   # hair and cloth pieces: rounder too
        fr = faces(cube["uv"][0], cube["uv"][1], *cube["size"])
        for k in ("east", "west"):
            tint(fr[k], lambda u, t: 0.85)
        tint(fr["north"], lambda u, t: 1.03 - 0.08 * t)


HEROINES = [sakura, hinata, ino, konan, temari, mei, tsunade, tenten, shizune, karin, samui]


# ------------------------------------------------------------------ preview: front and back, drawn from the cubes

def preview(m, img, scale=10):
    tex = img.load()
    W, H = 2 * 24 * scale + 40, 34 * scale + 20
    out = Image.new("RGBA", (W, H), (60, 66, 78, 255))
    od = out.load()
    pivots = {b["name"]: b for b in m.bones}
    for view, offset in (("north", 10), ("south", 24 * scale + 30)):
        cubes = []
        for b in m.bones:
            for c in b["cubes"]:
                ox, oy, oz = c["origin"]
                w, h, d = c["size"]
                inf = c.get("inflate", 0)
                cubes.append((ox - inf, oy - inf, oz - inf, w + 2 * inf, h + 2 * inf, d + 2 * inf, c, inf))
        # farthest first: north view looks from -z, so the largest z is farthest
        cubes.sort(key=lambda q: (-q[2] if view == "north" else q[2] + q[5]))
        for x, y, z, w, h, d, c, inf in cubes:
            fr = cube_faces(c)[view]
            for sy in range(int(h * scale)):
                for sx in range(int(w * scale)):
                    u = fr[0] + (sx / (w * scale)) * fr[2]
                    v = fr[1] + (sy / (h * scale)) * fr[3]
                    if view == "south":
                        u = fr[0] + (1 - sx / (w * scale)) * fr[2] - 1e-6
                    col = tex[min(TW * S - 1, int(u * S)), min(TH * S - 1, int(v * S))]
                    if col[3] < 128:
                        continue
                    X = int(offset + ((x + 12) * scale + sx if view == "north" else (12 - x - w) * scale + sx))
                    Y = int(10 + (33 - (y + h)) * scale + sy)
                    if 0 <= X < W and 0 <= Y < H:
                        od[X, Y] = col
    return out


def main():
    geo_dir = os.path.join(ASSETS, "geo", "entity", "npc", "heroine")
    tex_dir = os.path.join(ASSETS, "textures", "entity", "naruto_npc", "heroine")
    prev_dir = os.path.join(ROOT, "assets-source", "romance", "preview")
    for d in (geo_dir, tex_dir, prev_dir):
        os.makedirs(d, exist_ok=True)
    for make in HEROINES:
        name, m, p = make()
        volume(p, m)
        sculpt(p, m)
        with open(os.path.join(geo_dir, name + ".geo.json"), "w", encoding="utf-8") as f:
            json.dump(m.json(), f, indent=1)
        p.img.save(os.path.join(tex_dir, name + ".png"))
        preview(m, p.img).save(os.path.join(prev_dir, name + ".png"))
        print("wrote", name)


if __name__ == "__main__":
    main()
