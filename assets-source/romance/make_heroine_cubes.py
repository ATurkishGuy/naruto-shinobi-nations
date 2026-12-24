"""The romance heroines as hand-placed block models, the Kinshiki way (user, 18 Dec 2026: "make them again, more
beautiful, in Blockbench, the same style"): a slim curved body of many small boxes, clothes as separate panels, hair as
locks and strands, the face painted in the texture at 8 texels a pixel. Design notes per character: astra_spec.json
(ChatGPT 6.3 Astra, checked by Claude).

Bones and pivots stay those of make_heroines.py (root/body/head/right_arm/left_arm/right_leg/left_leg/right_item), so
every NPC animation and armour layer keeps working.

python make_heroine_cubes.py [names...] [--install]  -> cubes/<id>.geo.json, cubes/<id>.png, cubes/<id>_sheet.png
--install writes them over geo/entity/npc/heroine/<id>.geo.json and textures/entity/naruto_npc/heroine/<id>.png."""
import json, math, os, random, sys
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "otsutsuki-v2"))
import zpreview  # noqa: E402

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations")
ATLAS = 1024
D = 6           # texels per model pixel
FACE_D = 10     # on the face


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3])


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


class Model:
    def __init__(self, pal, seed):
        self.pal = {k: rgb(v) if isinstance(v, str) else v for k, v in pal.items()}
        self.bones, self.paint, self.cur = [], [], [0, 0, 0]
        self.rnd = random.Random(seed)
        self.by = {}
        self.fabric_fold = set()

    def bone(self, name, parent, pivot):
        b = {"name": name, "pivot": list(pivot), "cubes": []}
        if parent:
            b["parent"] = parent
        self.bones.append(b)
        self.by[name] = b
        return b

    def alloc(self, w, h):
        if self.cur[0] + w > ATLAS:
            self.cur[0], self.cur[1], self.cur[2] = 0, self.cur[1] + self.cur[2], 0
        x, y = self.cur[0], self.cur[1]
        self.cur[0] += w
        self.cur[2] = max(self.cur[2], h)
        assert self.cur[1] + h <= ATLAS, "atlas full"
        return x, y

    def cube(self, bone, lo, hi, mat, rot=None, pivot=None, tag=None, skip=()):
        b = self.by[bone]
        lo, hi = [min(a, c) for a, c in zip(lo, hi)], [max(a, c) for a, c in zip(lo, hi)]
        sx, sy, sz = (hi[i] - lo[i] for i in range(3))
        dims = {"north": (sx, sy), "south": (sx, sy), "east": (sz, sy), "west": (sz, sy), "up": (sx, sz), "down": (sx, sz)}
        uv = {}
        for f, (w, h) in dims.items():
            if f in skip:
                continue
            d = FACE_D if (tag and f == "north") else D
            tw, th = max(1, round(w * d)), max(1, round(h * d))
            u, v = self.alloc(tw, th)
            uv[f] = {"uv": [u, v], "uv_size": [tw, th]}
            self.paint.append((mat, f, (u, v, tw, th), tag if f == "north" else None, (lo[1], hi[1], bone)))
        c = {"origin": [round(x, 3) for x in lo], "size": [round(sx, 3), round(sy, 3), round(sz, 3)], "uv": uv}
        if rot:
            c["rotation"] = [round(r, 2) for r in rot]
            c["pivot"] = [round(x, 3) for x in (pivot or [(lo[i] + hi[i]) / 2 for i in range(3)])]
        b["cubes"].append(c)

    def pair(self, bone_r, bone_l, lo, hi, mat, rot=None, pivot=None):
        """A right-side (-x) box and its mirror on the left side; bone names may differ per side."""
        self.cube(bone_r, lo, hi, mat, rot, pivot)
        lo2, hi2 = [-hi[0], lo[1], lo[2]], [-lo[0], hi[1], hi[2]]
        rot2 = (rot[0], -rot[1], -rot[2]) if rot else None
        piv2 = (-pivot[0], pivot[1], pivot[2]) if pivot else None
        self.cube(bone_l, lo2, hi2, mat, rot2, piv2)


# ------------------------------------------------------------------ the shared body (front is -z, +x is HER left)
def body(m, c):
    """c: per-character options. Skin parts first; clothes are laid over them by the character's own builder."""
    m.bone("root", None, (0, 0, 0))
    m.bone("body", "root", (0, 12, 0))
    m.bone("head", "body", (0, 24, 0))
    m.bone("right_arm", "body", (-4.5, 22, 0))
    m.bone("right_item", "right_arm", (-5.0, 12, 0))
    m.bone("left_arm", "body", (4.5, 22, 0))
    m.bone("right_leg", "root", (-1.75, 12, 0))
    m.bone("left_leg", "root", (1.75, 12, 0))
    m.bone("hair", "head", (0, 24, 0))
    m.bone("hair_long", "body", (0, 24, 0))
    # head: a soft box, a narrower jaw and chin, the face painted on the front
    m.cube("head", (-4, 24.6, -3.9), (4, 32.4, 3.7), "skin", tag="face")   # one clean box: chin cubes read as a double chin
    m.pair("head", "head", (-4.35, 27.3, -0.6), (-3.95, 29.1, 0.6), "skin")                  # ears
    m.cube("body", (-1.9, 22.6, -1.6), (1.9, 24.8, 1.6), "skin")                              # neck, not a stick (user, 18 Dec, twice)
    # torso: shoulders, a modest chest, a narrow waist, rounder hips
    m.cube("body", (-3.7, 18.4, -1.9), (3.7, 23.2, 1.9), "skin")
    m.cube("body", (-4.1, 21.6, -1.6), (4.1, 23.1, 1.6), "skin")
    m.cube("body", (-2.9, 18.8, -2.35), (2.9, 21.6, -1.8), "skin")
    m.cube("body", (-3.0, 15.2, -1.65), (3.0, 18.6, 1.65), "skin")
    m.cube("body", (-3.75, 11.6, -1.95), (3.75, 15.4, 2.05), "skin")
    # slim arms: shoulder cap, upper arm, forearm, hand
    for side, name in ((-1, "right_arm"), (1, "left_arm")):
        def B(lo, hi, mat="skin", rot=None, pivot=None):
            if side > 0:
                lo, hi = [-hi[0], lo[1], lo[2]], [-lo[0], hi[1], hi[2]]
            m.cube(name, lo, hi, mat, rot, pivot)
        B((-5.9, 20.6, -1.35), (-3.7, 23.0, 1.35))
        B((-5.8, 16.2, -1.25), (-3.7, 20.8, 1.25))
        B((-5.7, 11.4, -1.15), (-3.8, 16.4, 1.15))
        B((-5.6, 10.0, -1.05), (-3.9, 11.6, 1.05))
        B((-4.2, 10.4, -1.2), (-3.75, 11.5, -0.5))                                             # thumb
    # legs: thigh, knee, calf, ankle (shoes per character)
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        def L(lo, hi, mat="skin"):
            if side > 0:
                lo, hi = [-hi[0], lo[1], lo[2]], [-lo[0], hi[1], hi[2]]
            m.cube(name, lo, hi, mat)
        L((-3.6, 7.0, -1.85), (0.0, 12.0, 1.85))
        L((-3.35, 5.2, -1.6), (-0.2, 7.2, 1.6))
        L((-3.25, 2.0, -1.55), (-0.3, 5.4, 1.7))
        L((-3.0, 1.0, -1.3), (-0.5, 2.2, 1.3))


def limb(m, side, name, lo, hi, mat, rot=None, pivot=None, skip=()):
    """A right-side box mirrored to the left when side > 0 (for clothes on arms and legs)."""
    if side > 0:
        lo, hi = [-hi[0], lo[1], lo[2]], [-lo[0], hi[1], hi[2]]
        if rot:
            rot = (rot[0], -rot[1], -rot[2])
        if pivot:
            pivot = (-pivot[0], pivot[1], pivot[2])
    m.cube(name, lo, hi, mat, rot, pivot, skip=skip)


def sleeves(m, mat, down_to=11.4, puff=0.25, cuff=None):
    for side, name in ((-1, "right_arm"), (1, "left_arm")):
        limb(m, side, name, (-6.0 - puff, 20.4, -1.5 - puff), (-3.6 + puff * 0.4, 23.15, 1.5 + puff), mat)
        limb(m, side, name, (-5.95 - puff, max(down_to, 16.0), -1.4 - puff), (-3.6, 20.6, 1.4 + puff), mat)
        if down_to < 16:
            limb(m, side, name, (-5.85 - puff, down_to, -1.3 - puff), (-3.65, 16.3, 1.3 + puff), mat)
        if cuff:
            limb(m, side, name, (-5.95 - puff, down_to, -1.4 - puff), (-3.55, down_to + 0.6, 1.4 + puff), cuff)


def shoes(m, mat, top=1.6, toe=True):
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.35, 0, -2.1), (-0.15, top, 1.7), mat)
        if toe:
            limb(m, side, name, (-3.1, 0, -2.7), (-0.4, 0.9, -2.0), mat)


def boots(m, mat, top=6.5):
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.45, 1.4, -1.8), (-0.1, top, 1.9), mat)
        limb(m, side, name, (-3.5, 0, -2.3), (-0.05, 1.6, 1.9), mat)
        limb(m, side, name, (-3.2, 0, -2.9), (-0.35, 1.0, -2.2), mat)


def pants(m, mat, down_to=1.6, flare=0.15):
    m.cube("body", (-3.95, 11.4, -2.15), (3.95, 14.4, 2.25), mat)
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.8, 6.8, -2.05), (0.15, 12.0, 2.05), mat)
        if down_to < 6.8:
            limb(m, side, name, (-3.6 - flare, down_to, -1.85 - flare), (-0.05 + flare, 7.0, 1.95 + flare), mat)


def skirt(m, mat, top=15.0, bottom=8.0, flare=1.0, layers=3, slit=False):
    """A skirt as stacked bands, each a little wider: on the body, so it does not swing through the legs."""
    for i in range(layers):
        t = i / max(1, layers - 1)
        y1 = top - (top - bottom) * i / layers
        y0 = top - (top - bottom) * (i + 1) / layers
        w = 4.0 + flare * t
        dz = 2.25 + flare * 0.7 * t
        m.cube("body", (-w, y0, -dz), (w, y1, dz), mat)


# ------------------------------------------------------------------ hair helpers
def cap(m, mat, top=33.0, back=25.0, side_down=26.5, puff=0.35):
    """The hair over the skull: top, back and sides, a little proud of the head."""
    p = puff
    m.cube("hair", (-4 - p, 31.9, -4.1 - p), (4 + p, top, 3.7 + p), mat)
    m.cube("hair", (-4 - p, back, 2.9), (4 + p, 32.4, 3.7 + p + 0.2), mat)
    m.pair("hair", "hair", (-4 - p - 0.1, side_down, -3.3), (-3.9, 32.2, 3.7), mat)
    m.cube("hair", (-3.6, top - 0.2, -3.6), (3.6, top + 0.5, 3.0), mat)                      # the crown's roundness


def bangs(m, mat, locks, y_top=32.9, z=-4.35):
    """locks: (x_centre, width, bottom_y, tilt_degrees) hanging from the hairline over the forehead."""
    for x, w, bot, tilt in locks:
        m.cube("hair", (x - w / 2, bot, z - 0.45), (x + w / 2, y_top, z + 0.4), mat,
               rot=(4, 0, tilt), pivot=(x, y_top, z))


def curtain(m, mat, bottom, width=4.6, bone="hair_long", z0=2.9, z1=4.4, y_top=32.5, taper=0.4, strands=7):
    """Straight hair hanging down the back to `bottom`, split into locks with a slightly ragged hem."""
    step = 2 * width / strands
    for i in range(strands):
        x0 = -width + i * step
        bot = bottom + m.rnd.uniform(0, 0.9) + abs((i + 0.5) / strands - 0.5) * 1.2
        dz = (taper * (1 - abs((i + 0.5) / strands - 0.5) * 2))
        m.cube(bone, (x0, bot, z0 + dz * 0.5), (x0 + step + 0.05, y_top, z1 + dz), mat)


def side_locks(m, mat, bottom, x=4.15, w=1.2, z0=-3.9, z1=-1.6, bone="hair"):
    """Locks framing the face, in front of the ears."""
    m.pair(bone, bone, (-x - w * 0.5, bottom, z0), (-x + w * 0.5, 32.2, z1), mat)


def ponytail(m, mat, root=(0, 31, 4.0), segs=((3.0, 2.6, 2.0, 20), (3.2, 2.4, 1.8, 35), (3.4, 2.2, 1.6, 15),
                                                 (3.4, 2.0, 1.4, 5), (3.0, 1.6, 1.2, 0), (2.6, 1.2, 1.0, -5)), bone="hair"):
    """A tail from `root` falling down the back, segment by segment (length, width, depth, lean back in degrees)."""
    x, y, z = root
    for ln, w, d, lean in segs:
        a = math.radians(lean)
        m.cube(bone, (x - w / 2, y - ln, z - d / 2), (x + w / 2, y, z + d / 2), mat, rot=(-lean, 0, 0), pivot=(x, y, z))
        y -= ln * math.cos(a)
        z += ln * math.sin(a)


# ------------------------------------------------------------------ paint
def ramp(m, mat):
    base = m.pal[mat]
    return (m.pal.get(mat + "_shadow", shade(base, 0.72)), base, m.pal.get(mat + "_highlight", mix(base, (255, 255, 255), 0.22)))


def fill(m, px, box, mat, f, size, yr):
    """Cel shading: every material runs shadow -> base -> highlight over its own height on the model (light from
    above), side and back faces a touch darker, a soft outline on every face edge, strands and a sheen on hair."""
    u, v, w, h = box
    y0, y1, bone = size
    lo, hi = yr[mat]
    sh, base, li = ramp(m, mat)
    hairy = mat.startswith("hair")
    side = {"north": 1.0, "south": 0.95, "east": 0.92, "west": 0.92, "up": 1.06, "down": 0.7}[f]
    line = m.pal.get("outline", (40, 32, 40))
    chain = bone.startswith(("mane_", "lock_"))         # links of one lock: no outline where they join, strands run through
    if chain and f == "up" and bone != "mane_0":        # the thin rims between links: lit from above they shone as white lines
        side = 0.6
    for y in range(h):
        wy = y1 - (y + 0.5) / h * (y1 - y0) if f not in ("up", "down") else (y1 if f == "up" else y0)
        t = (wy - lo) / max(0.5, hi - lo)
        if hairy:
            t = 0.25 + 0.75 * t ** 0.8 if hi - lo > 4 else 0.7
        if t < 0.45:
            c = mix(sh, base, max(0.0, t / 0.45))
        elif t < 0.82:
            c = base
        else:
            c = mix(base, li, min(1.0, (t - 0.82) / 0.18) * 0.7)
        for x in range(w):
            k = side * (1 + m.rnd.uniform(-0.018, 0.018))
            cc = c
            if hairy and f != "up" and f != "down":
                sx = x - w / 2 if chain else x
                ph = math.sin(sx * 0.55 + math.sin(sx * 0.17) * 2.0)   # broad soft strands
                cc = mix(cc, sh, 0.28 * max(0.0, -ph)) if ph < 0 else mix(cc, li, 0.12 * ph)
            elif mat in m.fabric_fold and f in ("north", "south") and int(x * 0.9 + 2 * math.sin(y * 0.07)) % 9 == 0:
                cc = mix(cc, sh, 0.35)                         # soft folds
            edge = min(x, w - 1 - x) if chain else min(x, y, w - 1 - x, h - 1 - y)
            if edge == 0 and w > 3 and h > 3 and mat != "skin":
                cc = mix(cc, line, 0.45)
            elif edge == 1 and w > 6 and h > 6 and mat != "skin":
                cc = mix(cc, line, 0.12)
            px[u + x, v + y] = shade(cc, k) + (255,)
    if mat == "disc" and f == "south":                  # a round badge on a square box: the outside takes the cloth
        for y in range(h):
            for x in range(w):
                if ((x + 0.5 - w / 2) / (w / 2)) ** 2 + ((y + 0.5 - h / 2) / (h / 2)) ** 2 > 1:
                    px[u + x, v + y] = m.pal["tunic"] + (255,)
    if hairy and f in ("north", "south", "east", "west") and y1 > 27.5:   # the angel ring: a sheen band at crown level
        for x in range(w):
            ring_y = 29.6 + 0.12 * math.sin(x * 0.25)
            row = int((y1 - ring_y) / max(0.01, y1 - y0) * h)
            for yy in range(row, row + max(2, h // 18)):
                if 0 <= yy < h:
                    px[u + x, v + yy] = mix(px[u + x, v + yy][:3], li, 0.55) + (255,)


def paint_face(m, d, box, face):
    """Front of the head, FACE_D texels a pixel: 80 x 72. Column 0 is x=+4 (her left), row 0 is y=32.4."""
    u, v, w, h = box
    sk = m.pal["skin"]
    sks = m.pal.get("skin_shadow", shade(sk, 0.82))
    R = lambda x0, y0, x1, y1, c: d.rectangle([u + x0, v + y0, u + x1, v + y1], fill=c)
    E = lambda x0, y0, x1, y1, c: d.ellipse([u + x0, v + y0, u + x1, v + y1], fill=c)
    for y in range(14):                                # the fringe's shadow on the forehead
        R(0, y, w - 1, y, mix(sks, sk, y / 14))
    for x in range(5):                                 # the cheeks turning away at the sides
        R(x, 14, x, h - 1, mix(sks, sk, x / 5))
        R(w - 1 - x, 14, w - 1 - x, h - 1, mix(sks, sk, x / 5))
    iris = m.pal["eyes"]
    dark = m.pal.get("eye_dark", shade(iris, 0.45))
    lash = m.pal.get("outline", (40, 30, 36))
    brow = m.pal.get("eyebrows", shade(m.pal["hair"], 0.8))
    ey = face.get("eye_y", 41)
    for cx in (20, 59):                                # her left eye, her right eye (as seen: left, right)
        outer = -1 if cx < 40 else 1
        E(cx - 10, ey - 9, cx + 10, ey + 10, (253, 251, 251))                    # the white
        R(cx - 10, ey - 10, cx + 10, ey - 6, sk)
        if face.get("byakugan"):
            E(cx - 8, ey - 8, cx + 8, ey + 10, mix(iris, dark, 0.35))
            E(cx - 7, ey - 7, cx + 7, ey + 9, iris)
            E(cx - 4, ey - 2, cx + 4, ey + 6, mix(iris, (255, 255, 255), 0.6))
        else:
            E(cx - 8, ey - 9, cx + 8, ey + 10, dark)                             # iris, tall, a dark rim
            E(cx - 7, ey - 7, cx + 7, ey + 9, iris)
            E(cx - 6, ey + 2, cx + 6, ey + 9, mix(iris, (255, 255, 255), 0.35))  # lighter lower half
            R(cx - 7, ey - 7, cx + 7, ey - 4, mix(iris, dark, 0.6))              # the lid's shadow across the top
            E(cx - 3, ey - 3, cx + 3, ey + 4, mix(dark, (0, 0, 0), 0.4))        # pupil
        E(cx - 6, ey - 5, cx - 1, ey, (255, 255, 255))                           # the shines
        E(cx + 2, ey + 4, cx + 5, ey + 7, (255, 255, 255))
        d.arc([u + cx - 11, v + ey - 10, u + cx + 11, v + ey + 8], 190, 350, fill=lash, width=3)   # the upper lash
        R(cx + outer * 10 - (outer < 0) * 2, ey - 6, cx + outer * 10 + (outer > 0) * 2, ey - 3, lash)  # the flick
        R(cx - 6, ey + 10, cx + 6, ey + 10, mix(lash, sk, 0.6))                  # lower lid
        by = ey - 16 + face.get("brow_lift", 0)                                   # brow, thin, arched
        R(cx - 8, by + 1, cx + 8, by + 1, brow)
        R(cx - 5, by, cx + 5, by, brow)
    if face.get("glasses"):
        for cx in (20, 59):
            d.rectangle([u + cx - 13, v + ey - 12, u + cx + 13, v + ey + 11], outline=face["glasses"], width=2)
        R(34, ey - 6, 45, ey - 5, face["glasses"])
    R(40, 54, 41, 56, sks)                                                        # the nose, a soft shadow
    R(39, 56, 41, 57, mix(sks, lash, 0.2))
    mouth = m.pal.get("mouth", (190, 110, 120))
    R(36, 63, 43, 64, mouth)
    R(37, 65, 42, 65, mix(mouth, sk, 0.5))
    for cx in (() if face.get("no_blush") else (13, 66)):                         # blush
        for k in range(6):
            R(cx - 6 + k * 2, 53 + (k % 2), cx - 5 + k * 2, 54 + (k % 2), mix(sk, (236, 128, 140), 0.4))
    for mark in face.get("marks", ()):
        mark(R)


def build_texture(m, face):
    img = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
    px = img.load()
    yr = {}
    for mat, f, box, tag, (y0, y1, bone) in m.paint:
        lo, hi = yr.get(mat, (99, -99))
        yr[mat] = (min(lo, y0), max(hi, y1))
    for mat, f, box, tag, size in m.paint:
        fill(m, px, box, mat, f, size, yr)
    d = ImageDraw.Draw(img)
    for mat, f, box, tag, size in m.paint:
        if tag == "face":
            paint_face(m, d, box, face)
        elif callable(tag):
            tag(d, box)
    return img


# ------------------------------------------------------------------ the characters
SPEC = json.load(open(os.path.join(HERE, "astra_spec.json"), encoding="utf-8"))


def spec_model(name, seed, extra=None):
    pal = {k: rgb(v) for k, v in SPEC[name]["palette"].items()}
    pal["skin"] = mix(pal["skin"], (255, 246, 240), 0.35)          # the pale anime skin
    pal["skin_shadow"] = mix(pal["skin_shadow"], (255, 236, 230), 0.3)
    pal.update(extra or {})
    return Model(pal, seed)


def tipped_curtain(m, mat, bottom, width, z0, z1, strands, y_top=32.5, bone="hair"):
    """The long curtain, in two depth layers, every lock ending in a narrower tip."""
    step = 2 * width / strands
    for layer, (za, zb, drop) in enumerate(((z0 + 0.5, z1 + 0.25, 0.0), (z0, z1 - 0.6, 1.3))):
        for i in range(strands - layer):
            x0 = -width + (i + 0.5 * layer) * step
            mid = abs((i + 0.5 + 0.5 * layer) / strands - 0.5)
            bot = bottom + drop + mid * 2.0 + m.rnd.uniform(0, 0.6)
            m.cube(bone, (x0, bot, za), (x0 + step + 0.04, y_top - layer * 0.6, zb), mat)
            m.cube(bone, (x0 + step * 0.22, bot - 1.2, za + 0.15), (x0 + step * 0.78, bot + 0.1, zb - 0.15), mat)


def hinata():
    m = spec_model("hinata", 1, {"zip": "#c7ccd6"})
    m.fabric_fold = {"jacket", "pants"}
    body(m, {})
    # The Last: a soft lavender jacket, zipped, a pale hood lying on the shoulders, a dark inset at the throat
    m.cube("body", (-4.0, 17.0, -2.35), (4.0, 23.4, 2.3), "jacket")
    m.cube("body", (-3.65, 13.0, -2.25), (3.65, 17.2, 2.2), "jacket")                  # the waist, nipped in
    m.cube("body", (-3.3, 18.9, -2.75), (3.3, 21.6, -2.2), "jacket")                   # the chest, modest
    m.cube("body", (-4.4, 21.3, -2.0), (4.4, 23.4, 2.0), "jacket")                     # shoulders
    m.cube("body", (-4.2, 11.0, -2.6), (4.2, 13.2, 2.55), "jacket")                    # the hem, a little flared
    m.cube("body", (-3.9, 13.0, -2.45), (3.9, 13.6, 2.4), "jacket_shadow")             # a drawstring waist
    m.cube("body", (-1.2, 21.7, -2.7), (1.2, 24.0, -2.25), "undershirt")
    m.cube("body", (-0.2, 11.0, -2.85), (0.2, 21.8, -2.3), "zip")
    m.cube("body", (-0.45, 20.2, -3.0), (0.45, 21.2, -2.75), "metal")                  # zipper pull
    # the hood: a U around the neck, heavier at the back
    m.cube("body", (-4.4, 21.2, 1.9), (4.4, 24.4, 3.3), "hood_lining")
    m.pair("body", "body", (-4.5, 22.6, -2.1), (-2.6, 24.2, 2.2), "hood_lining")
    m.cube("body", (-3.8, 20.4, 2.9), (3.8, 21.4, 3.2), "hood_lining")
    sleeves(m, "jacket", 10.9, 0.3, cuff="jacket_shadow")
    pants(m, "pants", 2.6, 0.05)
    shoes(m, "sandals", 2.9)
    # the leaf protector worn at the neck
    m.cube("body", (-2.7, 23.2, -2.55), (2.7, 24.0, 2.2), "headband")
    m.cube("body", (-1.85, 23.0, -2.85), (1.85, 24.2, -2.55), "metal")
    # long straight indigo hair: a full cap, seven blunt bangs, face locks to the shoulders, a curtain to the hips
    cap(m, "hair", 33.1, 25.0, 25.8)
    bangs(m, "hair", [(-3.55, 1.35, 30.0, 3), (-2.35, 1.3, 30.4, 2), (-1.15, 1.3, 30.3, 1), (0, 1.3, 30.4, 0),
                      (1.15, 1.3, 30.3, -1), (2.35, 1.3, 30.4, -2), (3.55, 1.35, 30.0, -3)])
    side_locks(m, "hair", 21.4, x=3.95, w=1.3, z0=-4.0, z1=-2.2)
    m.pair("hair", "hair", (-4.5, 20.2, -2.2), (-3.5, 29.5, 0.9), "hair")             # the outer face locks, longer
    tipped_curtain(m, "hair", 13.2, 4.55, 2.7, 4.5, 8)
    face = {"byakugan": True, "brow_lift": 1}
    return m, face


def sakura():
    m = spec_model("sakura", 2, {"disc": "#f3e6da"})
    m.fabric_fold = {"tunic", "shorts"}
    body(m, {})
    # The Last: the crimson high-collared sleeveless tunic with flared panels, pale shorts, dark gloves, tall sandals
    m.cube("body", (-3.95, 17.0, -2.3), (3.95, 23.25, 2.2), "tunic")
    m.cube("body", (-3.6, 13.0, -2.2), (3.6, 17.2, 2.1), "tunic")
    m.cube("body", (-3.2, 18.9, -2.7), (3.2, 21.6, -2.15), "tunic")
    m.cube("body", (-1.9, 22.5, -2.35), (1.9, 24.5, 2.05), "tunic")                   # the high collar
    m.cube("body", (-1.95, 24.1, -2.4), (1.95, 24.5, 2.1), "trim")
    m.cube("body", (-0.25, 15.5, -2.42), (0.25, 22.5, -2.3), "tunic_shadow")          # the front seam
    m.cube("body", (-4.0, 13.0, -2.4), (4.0, 13.7, 2.3), "trim")                       # the waist band
    for sz in (-1, 1):                                                                 # front and back flared panels
        z0, z1 = (-2.55, -2.25) if sz < 0 else (2.15, 2.45)
        m.cube("body", (-3.3, 8.2, z0), (3.3, 13.2, z1), "tunic", rot=(-6 * sz, 0, 0), pivot=(0, 13.2, (z0 + z1) / 2))
        m.cube("body", (-3.3, 8.0, z0 - 0.02 * sz), (3.3, 8.5, z1 + 0.02 * sz), "trim", rot=(-6 * sz, 0, 0), pivot=(0, 13.2, (z0 + z1) / 2))
    m.cube("body", (-1.7, 16.5, 2.15), (1.7, 19.9, 2.4), "disc")                      # the Haruno circle on the back
    m.cube("body", (-3.95, 11.0, -2.2), (3.95, 13.1, 2.25), "shorts")
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.8, 9.0, -2.0), (0.1, 12.0, 2.0), "shorts")
    for side, name in ((-1, "right_arm"), (1, "left_arm")):
        limb(m, side, name, (-6.0, 10.0, -1.35), (-3.6, 15.4, 1.35), "gloves")
        limb(m, side, name, (-6.05, 14.6, -1.42), (-3.55, 15.6, 1.42), "gloves")
    boots(m, "sandals", 7.2)
    # a short pink bob, ends flicking out, the red forehead protector worn as a headband, the Byakugō seal
    cap(m, "hair", 33.0, 25.0, 25.4)
    bangs(m, "hair", [(-3.1, 1.9, 29.9, 9), (-1.2, 1.7, 29.6, 4), (0.9, 1.8, 29.7, -3), (2.9, 1.9, 30.0, -9)], y_top=31.7)
    side_locks(m, "hair", 25.2, x=4.0, w=1.4, z0=-3.95, z1=-1.2)
    for s_ in (-1, 1):                                                                 # the flicked-out ends
        m.cube("hair", (s_ * 4.3 - 0.75, 24.4, -3.6), (s_ * 4.3 + 0.75, 25.6, -1.4), "hair",
               rot=(0, 0, 28 * s_), pivot=(s_ * 4.3, 25.6, -2.5))
        m.cube("hair", (s_ * 4.4 - 0.75, 24.6, -0.8), (s_ * 4.4 + 0.75, 25.8, 3.6), "hair",
               rot=(0, 0, 32 * s_), pivot=(s_ * 4.4, 25.8, 1.4))
    for x in (-3.3, -1.1, 1.1, 3.3):
        m.cube("hair", (x - 1.2, 24.8 + abs(x) * 0.12, 2.6), (x + 1.2, 31.5, 4.4), "hair")
    m.cube("hair", (-4.55, 31.5, -4.95), (4.55, 32.6, 4.05), "headband")
    m.cube("hair", (-1.75, 31.4, -5.25), (1.75, 32.7, -4.9), "metal")
    seal = lambda R: (R(39, 9, 40, 11, m.pal["seal"]), R(38, 10, 41, 10, m.pal["seal"]))
    face = {"brow_lift": 1, "marks": (seal,)}
    return m, face


# ------------------------------------------------------------------ more clothing helpers
def robe_legs(m, mat, bottom, flare=0.3):
    """A long garment below the hips, as wide tubes on the legs so walking does not tear it."""
    m.cube("body", (-4.05 - flare * 0.5, 10.6, -2.3 - flare * 0.5), (4.05 + flare * 0.5, 13.4, 2.35 + flare * 0.5), mat)
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.95 - flare, bottom, -2.25 - flare), (0.12, 12.0, 2.3 + flare), mat)


def wide_sleeves(m, mat, down_to=12.5, flare=0.9, cuff=None):
    for side, name in ((-1, "right_arm"), (1, "left_arm")):
        limb(m, side, name, (-6.1, 18.0, -1.55), (-3.55, 23.15, 1.55), mat)
        limb(m, side, name, (-6.2 - flare * 0.6, down_to, -1.6 - flare), (-3.5 + flare * 0.2, 18.2, 1.6 + flare), mat)
        if cuff:
            limb(m, side, name, (-6.25 - flare * 0.6, down_to, -1.65 - flare), (-3.45 + flare * 0.2, down_to + 0.5, 1.65 + flare), cuff)


def torso(m, mat, top=23.3, bottom=11.0, chest=True):
    m.cube("body", (-4.0, 17.0, -2.35), (4.0, top, 2.3), mat)
    m.cube("body", (-3.65, max(bottom, 12.8), -2.25), (3.65, 17.2, 2.2), mat)
    if bottom < 12.8:
        m.cube("body", (-4.1, bottom, -2.45), (4.1, 13.0, 2.4), mat)
    if chest:
        m.cube("body", (-3.3, 18.9, -2.75), (3.3, 21.6, -2.2), mat)
    m.cube("body", (-4.4, 21.3, -2.0), (4.4, top, 2.0), mat)


def forehead_band(m, band, plate):
    m.cube("hair", (-4.55, 31.4, -4.95), (4.55, 32.5, 4.05), band)
    m.cube("hair", (-1.75, 31.3, -5.25), (1.75, 32.6, -4.9), plate)


def tie(m, mat, at, r=0.7):
    x, y, z = at
    m.cube("hair", (x - r, y - r, z - r), (x + r, y + r, z + r), mat)


def ino():
    m = spec_model("ino", 3)
    m.fabric_fold = {"top", "skirt"}
    body(m, {})
    torso(m, "top", bottom=15.0)
    m.cube("body", (-1.6, 22.4, -2.4), (1.6, 24.3, 2.0), "top")                       # the little collar
    m.cube("body", (-3.7, 13.0, -2.2), (3.7, 15.4, 2.15), "undershirt")              # the dark under-top at the waist
    for side, name in ((-1, "right_arm"), (1, "left_arm")):
        limb(m, side, name, (-5.95, 11.2, -1.3), (-3.65, 15.8, 1.3), "bandages")       # forearm bandages
        limb(m, side, name, (-6.05, 18.2, -1.45), (-3.55, 18.9, 1.45), "bandages")
    skirt(m, "skirt", 15.0, 8.4, 0.9, 3)
    m.cube("body", (-0.6, 8.4, -3.0), (0.6, 13.0, -2.85), "skirt_shadow")             # the wrap's front split
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.7, 6.8, -1.95), (0.05, 9.5, 1.95), "mesh")
        limb(m, side, name, (-3.45, 4.6, -1.75), (-0.1, 6.2, 1.85), "bandages")       # knee wraps
    shoes(m, "sandals", 2.6)
    # platinum hair: a high ponytail to the knees, a long sweeping fringe over her right eye
    cap(m, "hair", 33.0, 26.0, 26.4)
    bangs(m, "hair", [(1.2, 1.6, 30.6, -4), (2.9, 1.7, 30.3, -8)])
    m.cube("hair", (-4.35, 25.4, -4.75), (-0.2, 32.9, -4.0), "hair", rot=(3, 0, -8), pivot=(-0.2, 32.9, -4.4))   # the big fringe
    m.cube("hair", (-4.55, 24.6, -3.6), (-3.6, 30.0, -1.4), "hair")
    tie(m, "hair_tie", (0, 32.3, 3.6))
    ponytail(m, "hair", root=(0, 32.6, 4.2), segs=((2.6, 2.6, 2.2, -50), (3.0, 2.8, 2.0, 25), (3.6, 2.7, 1.9, 10), (3.8, 2.5, 1.7, 4),
                                                   (3.8, 2.2, 1.5, 0), (3.4, 1.8, 1.3, -2), (2.6, 1.2, 1.0, -4)))
    return m, {"brow_lift": 1}


def konan():
    m = spec_model("konan", 4)
    m.fabric_fold = {"cloak"}
    body(m, {})
    torso(m, "cloak", top=23.6, bottom=10.6, chest=True)
    m.cube("body", (-3.2, 22.0, -2.75), (3.2, 25.6, 2.5), "cloak")                    # the tall collar, up to the chin
    m.cube("body", (-2.4, 22.6, -2.85), (2.4, 25.4, -2.6), "cloak_lining")            # its red inside, open at the front
    m.cube("body", (-0.15, 10.6, -2.62), (0.15, 22.4, -2.4), "cloak_shadow")
    wide_sleeves(m, "cloak", 11.0, 0.6)
    robe_legs(m, "cloak", 1.0, 0.35)
    for (bone, lo, hi) in (("body", (1.0, 18.5, -2.5), (3.4, 20.0, -2.38)), ("body", (-3.5, 14.0, 2.32), (-0.9, 15.6, 2.45)),
                           ("body", (0.6, 19.2, 2.32), (3.2, 20.8, 2.45)), ("right_leg", (-3.8, 3.0, -2.75), (-1.4, 4.6, -2.6)),
                           ("left_leg", (0.4, 6.4, -2.75), (2.9, 8.0, -2.6))):
        w_ = hi[0] - lo[0]
        for (a0, a1, b0, b1) in ((0, 1, 0, 0.62), (0.08, 0.5, 0.4, 1.0), (0.45, 0.9, 0.3, 0.9)):   # a cloud: a base and two puffs
            l2 = [lo[0] + w_ * a0, lo[1] + (hi[1] - lo[1]) * b0, lo[2]]
            h2 = [lo[0] + w_ * a1, lo[1] + (hi[1] - lo[1]) * b1 * 1.25, hi[2]]
            m.cube(bone, l2, h2, "cloud")
            m.cube(bone, [l2[0] - 0.14, l2[1] - 0.14, lo[2] + 0.03], [h2[0] + 0.14, h2[1] + 0.14, hi[2] - 0.03], "cloud_outline")
    shoes(m, "sandals", 1.4)
    # a short angular blue bob, a paper flower at her right temple, a bun at the back
    cap(m, "hair", 33.0, 26.0, 26.0)
    bangs(m, "hair", [(-3.3, 1.6, 29.8, 6), (-1.8, 1.4, 30.6, 3), (1.8, 1.4, 30.6, -3), (3.3, 1.6, 29.8, -6)])
    side_locks(m, "hair", 25.6, x=4.05, w=1.4, z0=-3.95, z1=-0.6)
    m.cube("hair", (-1.6, 29.0, 3.7), (1.6, 31.6, 5.4), "hair")                       # the bun
    cx, cy, cz = -4.35, 30.6, -1.6
    for a in (0, 72, 144, 216, 288):
        m.cube("hair", (cx - 0.25, cy, cz - 0.7), (cx + 0.25, cy + 1.9, cz + 0.7), "paper", rot=(a, 0, 0), pivot=(cx, cy, cz))
    m.cube("hair", (cx - 0.45, cy - 0.5, cz - 0.5), (cx + 0.3, cy + 0.5, cz + 0.5), "paper_shadow")
    shadow = lambda R: [R(cx0 - 9, 26, cx0 + 9, 28, m.pal["eyeshadow"]) for cx0 in (20, 59)]
    pierce = lambda R: R(39, 68, 40, 69, m.pal["metal"])
    return m, {"brow_lift": 0, "marks": (shadow, pierce)}


def temari():
    m = spec_model("temari", 5)
    m.fabric_fold = {"kimono"}
    body(m, {})
    torso(m, "kimono", bottom=11.0)
    m.cube("body", (-1.7, 21.6, -2.45), (1.7, 23.6, -2.3), "inner_collar")           # the light under-collar in a V
    m.cube("body", (-4.15, 14.2, -2.5), (4.15, 16.8, 2.45), "sash")                    # the broad red obi
    skirt(m, "kimono", 14.2, 6.8, 1.1, 3)
    sleeves(m, "kimono", 16.6, 0.25)
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.5, 2.4, -1.75), (-0.1, 6.0, 1.85), "mesh")
    boots(m, "sandals", 2.6)
    # the giant folded fan across her back
    m.bone("fan", "body", (0, 18, 3.2))
    m.cube("fan", (-1.6, 9.0, 2.6), (1.6, 27.0, 3.6), "fan_paper", rot=(0, 0, -18), pivot=(0, 18, 3.1))
    for y in (11.5, 14.5, 17.5, 20.5, 23.5):
        m.cube("fan", (-1.7, y, 2.55), (1.7, y + 0.35, 3.65), "fan_ribs", rot=(0, 0, -18), pivot=(0, 18, 3.1))
    for y in (19.0, 22.0, 25.0):
        m.cube("fan", (-0.7, y, 3.62), (0.7, y + 1.4, 3.75), "fan_moons", rot=(0, 0, -18), pivot=(0, 18, 3.1))
    m.cube("fan", (-0.5, 7.5, 2.8), (0.5, 9.2, 3.4), "fan_handle", rot=(0, 0, -18), pivot=(0, 18, 3.1))
    # four short spiky ponytails, the Sand protector on the forehead
    cap(m, "hair", 33.0, 27.0, 27.4)
    bangs(m, "hair", [(-3.0, 1.8, 29.8, 10), (-1.0, 1.6, 30.4, 4), (1.0, 1.6, 30.4, -4), (3.0, 1.8, 29.8, -10)])
    side_locks(m, "hair", 26.6, x=4.0, w=1.3, z0=-3.95, z1=-2.0)
    for sx in (-1, 1):
        for (y, z, lean) in ((31.0, 2.2, 0), (27.6, 2.6, 25)):
            x = sx * 3.6
            m.cube("hair", (x - 0.9, y - 0.6, z - 0.9), (x + 0.9, y + 2.8, z + 0.9), "hair",
                   rot=(lean, 0, -sx * 62), pivot=(x, y, z))
            m.cube("hair", (x - 0.55, y + 2.6, z - 0.55), (x + 0.55, y + 4.0, z + 0.55), "hair",
                   rot=(lean, 0, -sx * 62), pivot=(x, y, z))
            tie(m, "headband", (x, y, z), 0.6)
    forehead_band(m, "headband", "metal")
    return m, {"brow_lift": -1}


def mei():
    m = spec_model("mei", 6)
    m.fabric_fold = {"dress"}
    body(m, {})
    torso(m, "dress", top=23.4, bottom=11.0)
    m.cube("body", (-1.9, 22.4, -2.4), (1.9, 24.4, 2.05), "collar")                   # the pale high neck
    m.cube("body", (-4.15, 13.0, -2.5), (4.15, 14.0, 2.45), "belt")
    wide_sleeves(m, "dress", 12.0, 0.5)
    for side, name in ((-1, "right_leg"), (1, "left_leg")):                           # the long skirt, split at her left
        if side < 0:
            limb(m, side, name, (-4.2, 2.0, -2.5), (0.12, 12.0, 2.5), "dress")
        else:
            limb(m, side, name, (-4.2, 2.0, 0.2), (0.12, 12.0, 2.5), "dress")
            limb(m, side, name, (-3.75, 2.0, -2.0), (0.05, 12.0, 0.25), "mesh")
    m.cube("body", (-4.2, 10.4, -2.5), (4.2, 13.1, 2.5), "dress")
    shoes(m, "sandals", 2.0)
    # extremely long auburn hair: a heavy fringe over her right eye, two crossed locks, two loops at the back
    cap(m, "hair", 33.2, 25.0, 25.6)
    bangs(m, "hair", [(1.6, 1.8, 30.4, -4), (3.2, 1.6, 29.8, -8)])
    m.cube("hair", (-4.4, 26.2, -4.8), (-0.4, 33.0, -4.0), "hair", rot=(3, 0, -6), pivot=(-0.4, 33.0, -4.4))
    for s_ in (-1, 1):
        m.cube("hair", (s_ * 4.45 - 0.55, 20.5, -3.9), (s_ * 4.45 + 0.55, 29.5, -2.6), "hair")
        m.cube("hair", (s_ * 2.2 - 0.9, 30.2, 3.9), (s_ * 2.2 + 0.9, 33.4, 5.6), "hair", rot=(0, 0, s_ * 25), pivot=(s_ * 2.2, 31, 4.6))
    tie(m, "hair_tie", (0, 31.0, 4.0), 0.6)
    tipped_curtain(m, "hair", 6.5, 4.8, 2.7, 4.7, 9)
    return m, {"brow_lift": 0}


def tsunade():
    m = spec_model("tsunade", 7)
    m.fabric_fold = {"haori", "pants"}
    body(m, {})
    torso(m, "blouse", top=23.3, bottom=12.8)
    m.cube("body", (-0.9, 20.6, -2.78), (0.9, 23.2, -2.6), "blouse_shadow")           # the crossed collar's V
    m.cube("body", (-4.15, 12.6, -2.5), (4.15, 15.0, 2.45), "sash")
    # the open green haori: two front panels, a back, wide sleeves
    m.cube("body", (-4.5, 9.0, -2.8), (-2.9, 23.5, -2.45), "haori")
    m.cube("body", (2.9, 9.0, -2.8), (4.5, 23.5, -2.45), "haori")
    m.cube("body", (-4.5, 9.0, 2.35), (4.5, 23.5, 2.75), "haori")
    m.pair("body", "body", (-4.6, 9.0, -2.6), (-4.2, 23.5, 2.6), "haori")
    m.cube("body", (-1.7, 15.5, 2.72), (1.7, 19.0, 2.85), "back_circle")
    wide_sleeves(m, "haori", 13.0, 0.8, cuff="trim")
    pants(m, "pants", 3.2, 0.05)
    boots(m, "sandals", 3.0)
    m.cube("body", (-0.4, 21.0, -2.95), (0.4, 21.9, -2.8), "necklace")
    # center-parted blonde hair, two long low ponytails, the diamond seal
    cap(m, "hair", 33.0, 25.5, 26.0)
    bangs(m, "hair", [(-3.2, 1.8, 29.4, 6), (-1.6, 1.4, 30.6, 10), (1.6, 1.4, 30.6, -10), (3.2, 1.8, 29.4, -6)])
    side_locks(m, "hair", 24.8, x=4.0, w=1.35, z0=-4.0, z1=-1.6)
    for s_ in (-1, 1):
        tie(m, "hair_shadow", (s_ * 2.0, 25.8, 3.9), 0.55)
        ponytail(m, "hair", root=(s_ * 2.0, 25.8, 4.0), segs=((3.2, 1.9, 1.6, 12), (3.4, 1.8, 1.5, 4), (3.0, 1.5, 1.3, 0), (2.2, 1.0, 1.0, -3)))
    seal = lambda R: (R(39, 8, 40, 12, m.pal["seal"]), R(38, 9, 41, 11, m.pal["seal"]))
    return m, {"brow_lift": 0, "marks": (seal,)}


def tenten():
    m = spec_model("tenten", 8)
    m.fabric_fold = {"blouse", "pants"}
    body(m, {})
    torso(m, "blouse", bottom=12.0)
    m.cube("body", (-1.6, 22.4, -2.4), (1.6, 24.3, 2.0), "blouse")                    # the mandarin collar
    m.cube("body", (-1.65, 23.9, -2.45), (1.65, 24.35, 2.05), "trim")
    for y in (17.0, 19.0, 21.0):                                                      # frog closures
        m.cube("body", (-0.9, y, -2.8), (0.9, y + 0.35, -2.55), "trim")
    m.cube("body", (-0.15, 12.0, -2.7), (0.15, 22.4, -2.5), "trim")
    m.cube("body", (-4.1, 12.0, -2.5), (4.1, 12.9, 2.45), "belt")
    sleeves(m, "blouse", 17.5, 0.3, cuff="trim")
    for side, name in ((-1, "right_arm"), (1, "left_arm")):
        limb(m, side, name, (-5.95, 10.0, -1.3), (-3.65, 12.2, 1.3), "gloves")
    pants(m, "pants", 2.4, 0.25)
    shoes(m, "sandals", 2.4)
    m.bone("scroll", "body", (0, 18, 3.2))                                             # the big scroll across her back
    m.cube("scroll", (-1.3, 9.5, 2.5), (1.3, 25.5, 5.0), "scroll_paper", rot=(0, 0, 38), pivot=(0, 17.5, 3.75))
    for y in (9.2, 24.9):
        m.cube("scroll", (-1.5, y, 2.3), (1.5, y + 0.9, 5.2), "scroll_wood", rot=(0, 0, 38), pivot=(0, 17.5, 3.75))
    m.cube("scroll", (-1.35, 16.5, 2.45), (1.35, 18.5, 5.05), "scroll_red", rot=(0, 0, 38), pivot=(0, 17.5, 3.75))
    # brown hair in two big buns, the protector on the forehead
    cap(m, "hair", 33.0, 26.0, 27.0)
    bangs(m, "hair", [(-3.1, 1.8, 29.6, 8), (-1.2, 1.4, 30.2, 3), (1.2, 1.4, 30.2, -3), (3.1, 1.8, 29.6, -8)])
    side_locks(m, "hair", 27.0, x=4.0, w=1.2, z0=-3.95, z1=-2.2)
    for s_ in (-1, 1):
        m.cube("hair", (s_ * 2.6 - 1.5, 32.4, -1.4), (s_ * 2.6 + 1.5, 35.0, 1.6), "hair")
        m.cube("hair", (s_ * 2.6 - 1.15, 34.8, -1.05), (s_ * 2.6 + 1.15, 35.6, 1.25), "hair")
    forehead_band(m, "headband", "metal")
    return m, {"brow_lift": 0}


def shizune():
    m = spec_model("shizune", 9)
    m.fabric_fold = {"kimono"}
    body(m, {})
    torso(m, "kimono", bottom=11.0)
    m.cube("body", (-1.7, 21.4, -2.45), (1.7, 23.6, -2.3), "inner_collar")
    m.cube("body", (-4.15, 13.4, -2.5), (4.15, 16.2, 2.45), "sash")
    wide_sleeves(m, "kimono", 14.0, 0.7)
    robe_legs(m, "kimono", 2.6, 0.3)
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.4, 1.4, -1.7), (-0.15, 2.8, 1.8), "inner_leggings")
    shoes(m, "sandals", 1.6)
    m.cube("body", (2.6, 12.0, 2.2), (4.0, 13.8, 3.0), "pouch")
    # a smooth black bob to the jaw
    cap(m, "hair", 33.0, 25.0, 25.0)
    bangs(m, "hair", [(-3.2, 1.6, 29.6, 3), (-1.6, 1.6, 30.1, 1), (0, 1.6, 30.2, 0), (1.6, 1.6, 30.1, -1), (3.2, 1.6, 29.6, -3)])
    side_locks(m, "hair", 25.0, x=4.05, w=1.45, z0=-3.95, z1=-0.2)
    for x in (-3.3, -1.1, 1.1, 3.3):
        m.cube("hair", (x - 1.2, 24.8, 2.6), (x + 1.2, 31.5, 4.4), "hair")
    return m, {"brow_lift": 1}


def karin():
    m = spec_model("karin", 10)
    m.fabric_fold = {"jacket"}
    body(m, {})
    torso(m, "jacket", bottom=13.0)
    m.cube("body", (-2.0, 22.4, -2.45), (2.0, 24.5, 2.1), "jacket")                   # the high collar
    m.cube("body", (-0.15, 13.0, -2.62), (0.15, 24.5, -2.45), "jacket_shadow")
    sleeves(m, "jacket", 11.2, 0.25, cuff="jacket_shadow")
    m.cube("body", (-3.95, 11.0, -2.2), (3.95, 13.2, 2.25), "shorts")
    m.cube("body", (-4.0, 12.8, -2.3), (4.0, 13.5, 2.3), "belt")
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.8, 9.6, -2.0), (0.1, 12.0, 2.0), "shorts")
        limb(m, side, name, (-3.5, 1.6, -1.75), (-0.1, 8.4, 1.85), "stockings")
    boots(m, "sandals", 2.4)
    # long red hair: straight and long on her left, a short spiky mess on her right
    cap(m, "hair", 33.0, 25.0, 26.0)
    bangs(m, "hair", [(-3.2, 1.8, 29.4, 12), (-1.4, 1.6, 30.0, 6), (0.6, 1.6, 30.2, -2), (2.6, 1.8, 29.6, -6)])
    for i, (y, a) in enumerate(((30.4, 50), (28.6, 58), (26.8, 66))):
        m.cube("hair", (-4.9, y, -3.2 + i * 1.7), (-3.4, y + 2.4, -1.5 + i * 1.7), "hair", rot=(0, 0, a * 0.6), pivot=(-4.1, y, -2.3 + i * 1.7))
    m.cube("hair", (3.95, 18.0, -3.9), (5.0, 30.0, -1.4), "hair")
    tipped_curtain(m, "hair", 12.5, 4.5, 2.7, 4.4, 8)
    return m, {"brow_lift": 0, "glasses": m.pal["glasses"]}


def samui():
    m = spec_model("samui", 11)
    m.fabric_fold = {"jacket", "skirt"}
    body(m, {})
    torso(m, "jacket", bottom=13.0)
    m.cube("body", (-1.6, 21.0, -2.45), (1.6, 23.4, -2.3), "undershirt")
    m.cube("body", (-4.15, 13.2, -2.5), (4.15, 15.8, 2.45), "sash")
    sleeves(m, "jacket", 16.4, 0.25)
    for side, name in ((-1, "right_arm"), (1, "left_arm")):
        limb(m, side, name, (-6.0, 11.0, -1.4), (-3.6, 15.6, 1.4), "guards")
    skirt(m, "skirt", 13.4, 8.6, 0.8, 2)
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.5, 2.4, -1.75), (-0.1, 9.0, 1.85), "leggings")
    boots(m, "sandals", 2.6)
    m.bone("sword", "body", (-4.2, 12, 0))                                             # the sword at her right hip
    m.cube("sword", (-4.9, 6.0, -0.6), (-4.1, 15.0, 0.6), "sword_sheath", rot=(28, 0, 0), pivot=(-4.5, 12.5, 0))
    m.cube("sword", (-5.0, 15.0, -0.5), (-4.0, 18.0, 0.5), "sword_wrap", rot=(28, 0, 0), pivot=(-4.5, 12.5, 0))
    # a thick pale blonde blunt bob
    cap(m, "hair", 33.2, 24.6, 24.6, puff=0.5)
    bangs(m, "hair", [(-3.2, 1.6, 29.0, 2), (-1.6, 1.6, 29.6, 1), (0, 1.6, 29.8, 0), (1.6, 1.6, 29.6, -1), (3.2, 1.6, 29.0, -2)])
    side_locks(m, "hair", 24.6, x=4.15, w=1.6, z0=-4.0, z1=0.2)
    for x in (-3.3, -1.1, 1.1, 3.3):
        m.cube("hair", (x - 1.2, 24.4, 2.6), (x + 1.2, 31.5, 4.6), "hair")
    return m, {"brow_lift": -1}


def kaguya():
    """Kaguya Ōtsutsuki, the Rabbit Goddess (Kaguya form, OTSUTSUKI_TASARIM_V2.md 2): floor-length white hair, two short
    horns, the Byakugan with its veins, the Rinne-Sharingan in the forehead, a white high-collared robe to the ground with
    sleeves over the hands, a ring of magatama at the collar. Not a heroine: the player's form model."""
    m = Model({"skin": "#F8F0F1", "skin_shadow": "#DCCAD3", "hair": "#F1EDF5", "hair_shadow": "#B9AECB", "hair_highlight": "#FFFFFF",
               "eyes": "#E6E3F0", "eye_dark": "#9890B5", "eyebrows": "#B9AECB", "outline": "#7D6F94", "mouth": "#94607F",
               "robe": "#F5F2F7", "robe_shadow": "#B6ABCB", "robe_highlight": "#FFFFFF", "trim": "#5E4B7E",
               "obi": "#D9D2E4", "obi_shadow": "#A79CBC", "magatama": "#2C2236", "horn": "#EFE6D6", "horn_shadow": "#BFB29A",
               "collar_in": "#2E2638"}, 11)
    m.fabric_fold = {"robe"}
    body(m, {})
    torso(m, "robe", top=23.6, bottom=10.6)
    m.cube("body", (-2.3, 22.7, -2.45), (2.3, 25.4, 2.2), "robe")                       # the high collar, up to the chin
    m.cube("body", (-0.15, 22.7, -2.6), (0.15, 25.2, -2.4), "trim")                      # the collar's seam
    m.cube("body", (-4.2, 13.0, -2.6), (4.2, 15.2, 2.55), "obi")
    m.cube("body", (-1.3, 13.2, -2.85), (1.3, 15.0, -2.55), "trim")                       # the obi's knot cord
    for i in range(6):                                                                    # the magatama ring under the collar
        x = -2.75 + i * 1.1
        y = 21.9 - 0.9 * (1 - (x / 2.75) ** 2)
        m.cube("body", (x - 0.38, y - 0.5, -2.95), (x + 0.38, y + 0.5, -2.6), "magatama")
    robe_legs(m, "robe", 0.1, 0.7)
    for side, name in ((-1, "right_leg"), (1, "left_leg")):                               # the purple hem band
        limb(m, side, name, (-4.7, 0.05, -2.98), (0.14, 1.2, 3.03), "trim")
    m.cube("body", (-4.6, 10.6, 2.6), (4.6, 13.4, 3.2), "robe")                           # the back panel over the hips
    wide_sleeves(m, "robe", 9.2, 1.3, cuff="trim")
    # hair: a full cap, a fringe parted for the third eye, face locks to the waist, a curtain to the floor
    cap(m, "hair", 33.2, 25.0, 25.5)
    bangs(m, "hair", [(-3.4, 1.5, 28.6, 4), (-2.0, 1.4, 29.6, 8), (2.0, 1.4, 29.6, -8), (3.4, 1.5, 28.6, -4)])
    # the long hair is chains of bones moved by client/KaguyaHair.java (user, 20 Dec 2026: "it goes into her when she looks up;
    # let it hang back like real hair"): KaguyaHair's MANE_*/LOCK_* numbers are these pivots and link lengths
    m.bones.remove(m.by.pop("hair_long"))
    for s_, side in ((-1, "r"), (1, "l")):
        m.cube("hair", (s_ * 4.7, 24.6, -4.0), (s_ * 3.4, 32.2, -2.0), "hair")              # the face locks' roots, on the head
        m.cube("hair", (s_ * 4.85, 24.2, -2.0), (s_ * 3.85, 29.5, 1.2), "hair")
        for i in range(5):                                                                  # and their lengths, 5 links of 1.9
            top = 25.0 - 1.9 * i
            m.bone("lock_%s%d" % (side, i), "lock_%s%d" % (side, i - 1) if i else "head", (s_ * 4.05, top, -3.0))
            w = 0.65 - 0.05 * i
            m.cube("lock_%s%d" % (side, i), (s_ * 4.05 - w, top - 1.9, -4.0 + 0.08 * i), (s_ * 4.05 + w, top + 0.5, -2.0 - 0.08 * i), "hair")
    for i in range(14):                                                                     # the mane: 14 links of 2.2, two slabs each
        m.bone("mane_%d" % i, "mane_%d" % (i - 1) if i else "head", (0, 31.4 - 2.2 * i, 2.6))
    # the anime's mane: one solid mass, full round the head and fanning wide behind her down to the floor (no gaps)
    m.cube("hair", (-5.3, 24.2, -0.6), (5.3, 33.6, 5.2), "hair")                            # volume round the back of the head
    for k in range(28):                                                                     # stacked slabs, wider and deeper as they fall
        t = k / 27.0
        y0, y1 = 0.6 + k * 1.1, 0.6 + k * 1.1 + 1.8
        w = 11.5 - t * 6.4                                                                  # half-width: 11.5 at the floor, 5.1 at the neck
        d = 6.6 - t * 2.0                                                                   # depth behind her
        lap = 1.8                                                                           # the slabs overlap, so a bend shows no gap
        m.cube("mane_%d" % min(13, (27 - k) // 2), (-w, y0, 2.6), (w, min(y1 + lap, 32.8), 2.6 + d), "hair")
    m.cube("mane_13", (-12.2, 0.2, 3.2), (12.2, 1.6, 10.0), "hair")                         # spread on the ground at her heels
    # the horns: short, pale, rising from the crown and leaning out
    for s_ in (-1, 1):
        m.cube("hair", (s_ * 2.4 - 0.55, 32.6, -1.2), (s_ * 2.4 + 0.55, 35.4, 0.0), "horn", rot=(0, 0, -s_ * 18), pivot=(s_ * 2.4, 32.6, -0.6))
        m.cube("hair", (s_ * 2.4 - 0.32, 35.2, -0.95), (s_ * 2.4 + 0.32, 36.6, -0.25), "horn", rot=(0, 0, -s_ * 26), pivot=(s_ * 2.4, 32.6, -0.6))
    vein = (176, 168, 200)

    def veins(R):                                     # the Byakugan's veins at the temples
        for cx, o in ((6, 1), (73, -1)):
            for k_ in range(14):                       # one wavy vein from the brow down past the eye, two branches
                x_ = cx + o * int(1.5 * math.sin(k_ * 0.7))
                R(x_, 30 + k_, x_, 30 + k_, vein)
            for k_ in range(5):
                R(cx + o * (k_ + 1), 34 - k_ // 2, cx + o * (k_ + 1), 34 - k_ // 2, vein)
                R(cx + o * (k_ + 1), 40 + k_ // 2, cx + o * (k_ + 1), 40 + k_ // 2, vein)

    def third_eye(R):                                 # the Rinne-Sharingan, upright in the forehead
        red, dk, rim = (206, 40, 56), (120, 16, 32), (70, 34, 52)
        for y_ in range(11, 29):                      # an upright almond: widest in the middle
            hw = 4.6 * math.sin(math.pi * (y_ - 10.5) / 18.5)
            a_, b_ = int(round(39.5 - hw)), int(round(39.5 + hw))
            if b_ > a_:
                R(a_, y_, b_, y_, rim)
                if b_ - a_ > 2:
                    R(a_ + 1, y_, b_ - 1, y_, red)
        for r_ in (3, 6):                             # the rings
            R(38, 19 - r_, 41, 19 - r_, dk)
            R(38, 20 + r_, 41, 20 + r_, dk)
        R(39, 18, 40, 21, (24, 6, 12))
        for ty, tx in ((15, 37), (15, 42), (24, 37), (24, 42), (19, 36), (20, 43)):   # tomoe
            R(tx, ty, tx, ty, (24, 6, 12))
    return m, {"byakugan": True, "brow_lift": -2, "no_blush": True, "marks": (veins, third_eye)}


CHARACTERS = {"hinata": hinata, "sakura": sakura, "ino": ino, "konan": konan, "temari": temari, "mei": mei,
              "tsunade": tsunade, "tenten": tenten, "shizune": shizune, "karin": karin, "samui": samui, "kaguya": kaguya}

HEAD_SCALE = 1.1   # a slightly bigger head, the anime proportion


def scale_head(m):
    """Scale every box of the head and its hair about the neck, so the face reads bigger without re-placing anything."""
    names = {"head", "hair"}
    P = (0.0, 24.0, -0.1)
    for b in m.bones:
        if b["name"] not in names:
            continue
        for c in b["cubes"]:
            c["origin"] = [round(P[i] + (c["origin"][i] - P[i]) * HEAD_SCALE, 3) for i in range(3)]
            c["size"] = [round(x * HEAD_SCALE, 3) for x in c["size"]]
            if "pivot" in c:
                c["pivot"] = [round(P[i] + (c["pivot"][i] - P[i]) * HEAD_SCALE, 3) for i in range(3)]


def main():
    names = [a for a in sys.argv[1:] if not a.startswith("--")] or list(CHARACTERS)
    out = os.path.join(HERE, "cubes")
    os.makedirs(out, exist_ok=True)
    for name in names:
        m, face = CHARACTERS[name]()
        tex = build_texture(m, face)
        scale_head(m)
        geo = {"format_version": "1.12.0", "minecraft:geometry": [{
            "description": {"identifier": "geometry.unknown", "texture_width": ATLAS, "texture_height": ATLAS,
                            "visible_bounds_width": 3, "visible_bounds_height": 3.5, "visible_bounds_offset": [0, 1.25, 0]},
            "bones": [b for b in m.bones]}]}
        g = geo["minecraft:geometry"][0]
        json.dump(geo, open(os.path.join(out, name + ".geo.json"), "w"), indent=1)
        tex.save(os.path.join(out, name + ".png"))
        zpreview.sheet(g, tex, 16, (0, 35, 90, 180)).crop((0, 16 * 64 - 16 * 36, 16 * 44 * 4, 16 * 64)).save(os.path.join(out, name + "_sheet.png"))
        sc = 60
        im = zpreview.render(g, tex, 20, sc, (int(sc * 12), int(sc * 36)), bg=(46, 48, 58))
        base = im.height - 20
        im.crop((0, int(base - 35.5 * sc), im.width, int(base - 21.5 * sc))).save(
            os.path.join(out, name + "_face.png"))
        if "--install" in sys.argv:
            if name == "kaguya":   # the player's Kaguya form (client/KinshikiFormRenderer), not an NPC
                gp, tp = os.path.join(RES, "geo", "entity", "kaguya_form.geo.json"), os.path.join(RES, "textures", "entity", "kaguya_form.png")
            else:
                gp = os.path.join(RES, "geo", "entity", "npc", "heroine", name + ".geo.json")
                tp = os.path.join(RES, "textures", "entity", "naruto_npc", "heroine", name + ".png")
            json.dump(geo, open(gp, "w"), separators=(",", ":"))
            tex.save(tp)
        print(name, "cubes", sum(len(b["cubes"]) for b in m.bones), "atlas rows", m.cur[1] + m.cur[2])


if __name__ == "__main__":
    main()
