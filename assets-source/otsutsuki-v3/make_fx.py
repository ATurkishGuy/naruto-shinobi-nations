"""Models, textures and icons of the V3 arts (OTSUTSUKI_TASARIM_V3.md).
Geo models (GeckoLib): ots_avatar, ots_fist (ots_hound, ots_pheasant, ots_serpent: ../beasts/otsutsuki.py). Everything round (orbs, tornado, blade,
beam, cube, rod) is drawn by client/OtsutsukiFx.java with ots_flow / ots_glow / ots_cube / ots_stone / ots_seal.
python make_fx.py [models] [textures] [icons]"""
import json, math, os, random, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageChops
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import make_forms as F  # noqa: E402
from preview_geo import game  # noqa: E402
from make_forms import H, Model, mix, shade, zpreview, RES, spikes, horn  # noqa: E402
OUT = os.path.join(HERE, "fx")

def root(m, *bones):
    m.bone("root", None, (0, 0, 0))
    for n, p, piv in bones:
        m.bone(n, p, piv)


def fist(m, bone, x, y, z, mat, k=1.0):
    m.cube(bone, (x - 2.4 * k, y - 2.2 * k, z - 2.4 * k), (x + 2.4 * k, y + 2.2 * k, z + 2.4 * k), mat)
    for i in range(4):
        m.cube(bone, (x + (-2.4 + i * 1.22) * k, y - 1.6 * k, z - 3.3 * k), (x + (-1.3 + i * 1.22) * k, y + 1.9 * k, z - 2.2 * k), mat)
    m.cube(bone, (x + 1.6 * k, y - 1.2 * k, z - 3.0 * k), (x + 3.2 * k, y + 0.2 * k, z + .6 * k), mat)


GOLD = {"body": "#F0A848", "body_shadow": "#8E4A16", "body_highlight": "#FFE9A8", "dark": "#2A1A2E", "dark_shadow": "#140C18", "dark_highlight": "#54385A", "hair": "#E88A2A", "hair_shadow": "#7A3208", "hair_highlight": "#FFE08A", "band": "#FFF6DC", "eye": "#FFFFFF",
        "cloth": "#3A2440", "cloth_shadow": "#1E1024", "cloth_highlight": "#6A4872", "glow": "#FFB24A", "outline": "#5E2C0C"}


def avatar():
    """Kunitsukami: a six-armed giant of chakra, three faces, a halo of flame, seen from the waist up."""
    m = Model(GOLD, 4)
    root(m, ("fx", "root", (0, 0, 0)), ("head", "fx", (0, 27, 0)), *[("%s%d" % (s, i), "fx", ((-1 if s == "r" else 1) * 6.5, 24 - i * 3.2, i * .8)) for s in "rl" for i in range(3)])
    m.cube("fx", (-6.5, 13, -3.4), (6.5, 26, 3.4), "body")
    m.cube("fx", (-5.4, 19.5, -4.3), (5.4, 24.6, -3), "body")
    m.cube("fx", (-0.2, 14, -4.4), (0.2, 24.8, -3.2), "dark")
    for y in (14.6, 16.6, 18.4):
        m.cube("fx", (-4, y, -3.7), (4, y + 1.4, -3.2), "body")
    m.cube("fx", (-5.4, 5, -3.6), (5.4, 13.6, 3.6), "cloth")
    m.cube("fx", (-6.6, 0, -4.4), (6.6, 6, 4.4), "cloth")
    m.cube("fx", (-5.8, 12.4, -3.9), (5.8, 14, 3.9), "band")
    m.cube("fx", (-7.6, -.6, -5.2), (7.6, 26.8, 4.8), "glow")
    for i in range(9):
        x = -4.4 + i * 1.1
        m.cube("fx", (x - .42, 23.4 - 2 * (1 - (x / 4.4) ** 2), -5), (x + .42, 24.3 - 2 * (1 - (x / 4.4) ** 2), -4.2), "dark")
    m.cube("head", (-3.6, 26.6, -3.6), (3.6, 34.4, 3.4), "body")
    for ry in (0, 90, -90):                                   # three faces
        r = (0, ry, 0)
        for s in (-1, 1):
            m.cube("head", (s * 1.7 - 1, 30.4, -4.0), (s * 1.7 + 1, 31.4, -3.5), "eye", rot=r, pivot=(0, 30, 0))
            m.cube("head", (s * 1.8 - 1.2, 31.6, -4.2), (s * 1.8 + 1.2, 32.3, -3.5), "dark", rot=r, pivot=(0, 30, 0))
        m.cube("head", (-1.5, 27.9, -4.0), (1.5, 28.7, -3.5), "dark", rot=r, pivot=(0, 30, 0))
        m.cube("head", (-.5, 29.0, -4.3), (.5, 31, -3.5), "body", rot=r, pivot=(0, 30, 0))
    m.cube("head", (-3.9, 32.6, -3.9), (3.9, 33.9, 3.7), "band")
    spikes(m, "hair", [(3 * math.sin(a), 33.8, 3 * -math.cos(a), 6, 2.8, -20 * -math.cos(a) * -1, -22 * math.sin(a)) for a in [k * math.pi / 4 for k in range(8)]] + [(0, 34, 0, 7.6, 3.4, 0, 0)], "head")
    for k in range(18):                                       # the halo of flame behind him
        a = 2 * math.pi * k / 18
        m.cube("fx", (-1.1, 24 + 13, 5), (1.1, 24 + 14.4, 5.9), "band", rot=(0, 0, math.degrees(a)), pivot=(0, 24, 5.4))
        spikes(m, "hair", [(-13.6 * math.sin(a), 24 + 13.6 * math.cos(a), 5.4, 4.6 if k % 2 else 7, 2.4, 0, math.degrees(a))], "fx")
    pose = [((20, 0, 52), 62), ((-8, 0, 84), 38), ((-20, 0, 112), 20)]
    for s, sg in (("r", -1), ("l", 1)):
        for i in range(3):
            b, x, y, z = "%s%d" % (s, i), sg * 6.5, 24 - i * 3.2, i * .8
            m.cube(b, (x - 2.2, y - 2, z - 2.2), (x + 2.2, y + 2.2, z + 2.2), "body")
            m.cube(b, (x - 1.8, y - 9.5, z - 1.8), (x + 1.8, y - 1, z + 1.8), "body")
            m.cube(b, (x - 2.0, y - 9.2, z - 2.0), (x + 2.0, y - 7.6, z + 2.0), "band")
            m.cube(b, (x - 1.7, y - 10.6, z - 9.5), (x + 1.7, y - 7.2, z - .2), "body")
            fist(m, b, x, y - 9, z - 11.6, "body", 1.0)
    T = [0, .6, 1.2, 1.8, 2.4]
    bones = {}
    for s, sg in (("r", 1), ("l", -1)):
        for i, (rx, spread) in enumerate(((-40, 46), (-14, 34), (14, 24))):
            bones["%s%d" % (s, i)] = {"rotation": {str(t): [rx + 7 * math.sin(2 * math.pi * t / 2.4 + i), 0, sg * (spread + 6 * math.cos(2 * math.pi * t / 2.4 + i))] for t in T}}
    bones["head"] = {"rotation": {str(t): [3 * math.sin(2 * math.pi * t / 2.4), 0, 0] for t in T}}
    return m, (2.4, bones)


def fist_model():
    m = Model(GOLD, 5)
    root(m, ("fx", "root", (0, 8, 0)))
    fist(m, "fx", 0, 8, 0, "body", 1.5)
    m.cube("fx", (-2.7, 5.3, 3), (2.7, 10.7, 14), "body")
    m.cube("fx", (-3.0, 5.0, 4), (3.0, 11.0, 6), "band")
    m.cube("fx", (-4.6, 3.6, -5.8), (4.6, 12.4, 12), "glow")
    spikes(m, "hair", [(x, y, 12, 9, 3, 90, x * 3) for x, y in ((-2, 6), (2, 6), (-2, 10), (2, 10), (0, 8))], "fx")
    return m, (1.0, {"fx": {"rotation": {"0.0": [0, 0, 0], "1.0": [0, 0, 0]}}})


H.ATLAS = 1024


def models():
    tiles = []
    for name, f in (("ots_avatar", avatar), ("ots_fist", fist_model)):
        m, (length, bones) = f()
        tex = H.build_texture(m, {}); game(m.bones)
        geo = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry.unknown", "texture_width": H.ATLAS, "texture_height": H.ATLAS, "visible_bounds_width": 12, "visible_bounds_height": 12, "visible_bounds_offset": [0, 1, 0]}, "bones": m.bones}]}
        for b in bones.values():
            for ch in b.values():
                for k in ch:
                    ch[k] = [round(q, 2) for q in ch[k]]
        anim = {"format_version": "1.8.0", "animations": {"animation.%s.active" % name: {"loop": True, "animation_length": length, "bones": bones}}}
        json.dump(geo, open(os.path.join(RES, "geo", "entity", name + ".geo.json"), "w"), separators=(",", ":"))
        json.dump(anim, open(os.path.join(RES, "animations", "entity", name + ".animation.json"), "w"), separators=(",", ":"))
        tex.save(os.path.join(RES, "textures", "entity", name + ".png"))
        op = tex.copy(); op.putalpha(tex.getchannel("A").point(lambda a: 255 if a > 100 else 0))   # the preview has no blending: shells left out
        tiles += [zpreview.render(geo["minecraft:geometry"][0], op, y, 11, (640, 640)) for y in (25, 90)]
        print(name, sum(len(b["cubes"]) for b in m.bones), m.cur[1] + m.cur[2])
    im = Image.new("RGB", (640 * 5, 1280))
    for i, t in enumerate(tiles):
        im.paste(t.convert("RGB").resize((640, 640)), ((i // 2) * 640, (i % 2) * 640))
    im.save(os.path.join(OUT, "_models.png"))


# ------------------------------------------------------------------ textures of the code-drawn effects
def noise(n, scale, seed):
    """Tileable smooth noise 0..1."""
    r = np.random.RandomState(seed)
    out, amp = np.zeros((n, n)), 1.0
    tot = 0
    while scale <= n // 4:
        g = r.rand(scale, scale)
        xs = np.arange(n) * scale / n
        i, f = xs.astype(int), xs % 1
        f = f * f * (3 - 2 * f)
        a = g[np.ix_(i, i)]; b = g[np.ix_(i, (i + 1) % scale)]; c = g[np.ix_((i + 1) % scale, i)]; d = g[np.ix_((i + 1) % scale, (i + 1) % scale)]
        out += amp * ((a * (1 - f) + b * f) * (1 - f[:, None]) + (c * (1 - f) + d * f) * f[:, None])
        tot += amp; amp *= .55; scale *= 2
    return out / tot


def textures():
    T = os.path.join(RES, "textures", "entity")
    n = 256
    a = noise(n, 4, 1)
    y, x = np.mgrid[0:n, 0:n]
    # flow: bright streaks running along u, white; tinted in code
    warp = (noise(n, 3, 2) - .5) * 60
    st = .5 + .5 * np.sin((y + warp) * 2 * math.pi / 32 + a * 9)
    al = np.clip(.28 + .72 * st ** 2.2, 0, 1) * (0.55 + .45 * noise(n, 6, 7))
    Image.fromarray(np.dstack([np.full((n, n, 3), 255), al * 255]).astype("uint8"), "RGBA").save(os.path.join(T, "ots_flow.png"))
    # glow: a soft round light
    r = np.hypot(x - n / 2 + .5, y - n / 2 + .5) / (n / 2)
    Image.fromarray(np.dstack([np.full((n, n, 3), 255), np.clip(1 - r, 0, 1) ** 1.8 * 255]).astype("uint8"), "RGBA").save(os.path.join(T, "ots_glow.png"))
    # solid white with a hint of grain: opaque cores
    g = (232 + 23 * a)
    Image.fromarray(np.dstack([g, g, g, np.full((n, n), 255)]).astype("uint8"), "RGBA").save(os.path.join(T, "ots_core.png"))
    # Isshiki's cube: black stone, cut bands, the mallet and magatama marks
    s = 256
    base = 18 + 20 * noise(n, 6, 4)
    im = Image.fromarray(np.dstack([base * 1.08, base, base * 1.12, np.full((n, n), 255)]).astype("uint8"), "RGBA")
    d = ImageDraw.Draw(im)
    for k, c in ((0, 76), (4, 8), (14, 60), (17, 10)):
        d.rectangle([k, k, s - 1 - k, s - 1 - k], outline=(c, c - 4 if c > 8 else c, c + 6, 255), width=2)
    line = (150, 118, 62, 255)
    d.ellipse([88, 88, 168, 168], outline=line, width=3); d.ellipse([112, 112, 144, 144], outline=line, width=3)
    for i in range(8):
        t = i * math.pi / 4
        d.line([128 + 40 * math.cos(t), 128 + 40 * math.sin(t), 128 + 92 * math.cos(t), 128 + 92 * math.sin(t)], fill=line, width=3)
        F.magatama(d, 128 + 74 * math.cos(t + .39), 128 + 74 * math.sin(t + .39), 7, (120, 92, 50, 255))
    im.save(os.path.join(T, "ots_cube.png"))
    # heated rubble
    b = noise(n, 6, 9); cr = np.abs(noise(n, 4, 12) - .5) * 2
    heat = np.clip(1 - cr * 9, 0, 1)
    st = np.dstack([90 + 60 * b, 74 + 50 * b, 66 + 46 * b])
    hot = np.dstack([np.full((n, n), 255), 120 + 90 * b, np.full((n, n), 40)])
    px = st * (1 - heat[..., None]) + hot * heat[..., None]
    Image.fromarray(np.dstack([px, np.full((n, n), 255)]).astype("uint8"), "RGBA").save(os.path.join(T, "ots_stone.png"))
    # a seal: rings, nine magatama, strokes; white, tinted in code
    im = Image.new("RGBA", (512, 512), (255, 255, 255, 0)); d = ImageDraw.Draw(im); W = (255, 255, 255, 255)
    for r_, w in ((250, 6), (232, 2), (168, 4), (92, 5), (40, 4)):
        d.ellipse([256 - r_, 256 - r_, 256 + r_, 256 + r_], outline=W, width=w)
    for i in range(9):
        t = i * 2 * math.pi / 9
        cx, cy = 256 + 200 * math.cos(t), 256 + 200 * math.sin(t)
        d.ellipse([cx - 14, cy - 14, cx + 14, cy + 14], fill=W)
        d.arc([cx - 26, cy - 14, cx + 14, cy + 40], 270, 380, fill=W, width=8)
    for i in range(24):
        t = i * math.pi / 12
        d.line([256 + 98 * math.cos(t), 256 + 98 * math.sin(t), 256 + (150 if i % 2 else 162) * math.cos(t), 256 + (150 if i % 2 else 162) * math.sin(t)], fill=W, width=5 if i % 2 else 3)
    im.resize((256, 256), Image.LANCZOS).save(os.path.join(T, "ots_seal.png"))


# ------------------------------------------------------------------ icons, 256 px, drawn at 512
S = 512


class Icon:
    """Layers of light on a clear ground."""
    def __init__(self):
        self.im = Image.new("RGBA", (S, S), (0, 0, 0, 0))

    def lay(self, paint, glow=None, blur=22, power=1.6):
        l = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        paint(ImageDraw.Draw(l))
        if glow:
            a = l.getchannel("A").filter(ImageFilter.GaussianBlur(blur)).point(lambda v: min(255, int(v * power)))
            g = Image.new("RGBA", (S, S), glow + (0,)); g.putalpha(a)
            self.im = Image.alpha_composite(self.im, g)
        self.im = Image.alpha_composite(self.im, l)
        return self

    def orb(self, cx, cy, r, core, rim, seed=1, swirl=True):
        y, x = np.mgrid[0:S, 0:S]
        dx, dy = (x - cx) / r, (y - cy) / r
        q = np.hypot(dx, dy)
        t = np.clip(q, 0, 1)[..., None] ** 1.5
        c = np.array(core) * (1 - t) + np.array(rim) * t
        if swirl:
            ang = np.arctan2(dy, dx)
            sw = .5 + .5 * np.sin(ang * 3 + q * 9 + seed)
            c = c * (1 - .35 * (sw[..., None] ** 3) * (t > .02)) + 255 * .35 * ((1 - sw[..., None]) ** 6)
        hl = np.clip(1 - np.hypot(dx + .35, dy + .4) / .5, 0, 1)[..., None] ** 2
        c = c * (1 - hl * .7) + 255 * hl * .7
        a = np.clip((1 - q) * r / 2, 0, 1) * 255
        l = Image.fromarray(np.dstack([np.clip(c, 0, 255), a]).astype("uint8"), "RGBA")
        ga = l.getchannel("A").filter(ImageFilter.GaussianBlur(26)).point(lambda v: int(v * .8))
        g = Image.new("RGBA", (S, S), tuple(rim) + (0,)); g.putalpha(ga)
        self.im = Image.alpha_composite(Image.alpha_composite(self.im, g), l)
        return self


def bolt(d, pts, w, c, rnd, j=22):
    p = []
    for a, b in zip(pts, pts[1:]):
        for k in range(6):
            t = k / 6
            p.append((a[0] + (b[0] - a[0]) * t + rnd.uniform(-j, j), a[1] + (b[1] - a[1]) * t + rnd.uniform(-j, j)))
    p.append(pts[-1])
    d.line(p, fill=c, width=w, joint="curve")


def hand(d, cx, cy, k, c, edge):
    """An open palm, fingers up."""
    pts = lambda *a: [(cx + x * k, cy + y * k) for x, y in a]
    for x, top, w in ((-54, -128, 26), (-18, -152, 27), (19, -144, 26), (54, -116, 24)):
        d.rounded_rectangle([cx + (x - w / 2 - 3) * k, cy + (top - 3) * k, cx + (x + w / 2 + 3) * k, cy + 20 * k], 15 * k, fill=edge)
    d.polygon(pts((-72, -34), (72, -34), (62, 70), (34, 108), (-36, 108), (-62, 66)), fill=edge)
    d.line(pts((60, 40), (106, -26)), fill=edge, width=int(36 * k))
    for x, top, w in ((-54, -128, 26), (-18, -152, 27), (19, -144, 26), (54, -116, 24)):
        d.rounded_rectangle([cx + (x - w / 2) * k, cy + top * k, cx + (x + w / 2) * k, cy + 20 * k], 13 * k, fill=c)
    d.polygon(pts((-68, -30), (68, -30), (58, 66), (32, 103), (-34, 103), (-58, 62)), fill=c)
    d.line(pts((58, 38), (103, -23)), fill=c, width=int(28 * k))


def cube_icon(d, cx, cy, r, tops, left, right, line):
    h = r * .55
    A, B, C, D_ = (cx, cy - r), (cx + r * .87, cy - r + h), (cx, cy - r + 2 * h), (cx - r * .87, cy - r + h)
    lo = r * .95
    d.polygon([A, B, C, D_], fill=tops); d.polygon([D_, C, (C[0], C[1] + lo), (D_[0], D_[1] + lo)], fill=left); d.polygon([C, B, (B[0], B[1] + lo), (C[0], C[1] + lo)], fill=right)
    for p in ([A, B, C, D_, A], [D_, C, (C[0], C[1] + lo), (D_[0], D_[1] + lo), D_], [C, B, (B[0], B[1] + lo), (C[0], C[1] + lo), C]):
        d.line(p, fill=line, width=5, joint="curve")
    for (p, q, u) in ((D_, C, 0), (C, B, 1)):
        m = ((p[0] + q[0]) / 2, (p[1] + q[1]) / 2 + lo / 2)
        d.ellipse([m[0] - r * .2, m[1] - r * .26, m[0] + r * .2, m[1] + r * .26], outline=line, width=5)
        d.ellipse([m[0] - r * .06, m[1] - r * .08, m[0] + r * .06, m[1] + r * .08], fill=line)


def icons():
    R = random.Random(5)
    out = {}
    W = (255, 255, 255, 255)
    def art(name):
        i = Icon(); out[name] = i; return i
    # Momoshiki
    i = art("momoshiki_absorb"); i.lay(lambda d: hand(d, 250, 300, 1.35, (38, 34, 44, 255), (150, 24, 40, 255)), (220, 40, 60)); i.orb(250, 318, 62, (255, 90, 90), (120, 6, 20), 2, False)
    i.lay(lambda d: [d.ellipse([250 - r, 318 - r, 250 + r, 318 + r], outline=(30, 4, 8, 255), width=5) for r in (46, 30, 14)])
    i = art("momoshiki_beasts")
    i.im = Image.alpha_composite(i.im, _beast("hound", 28, 4, (220, 150, 210), ((0, 11, -1), 27)))
    i = art("momoshiki_cage"); i.orb(256, 256, 110, (255, 214, 120), (226, 70, 10), 3)
    i.lay(lambda d: [d.polygon([(256 + (165 + R.randint(-14, 14)) * math.cos(t) + 52 * math.cos(q), 256 + (165 + R.randint(-10, 10)) * math.sin(t) + 46 * math.sin(q)) for q in [z * math.pi / 3 + R.random() * .5 for z in range(6)]], fill=(104 + R.randint(-16, 16), 84, 74, 255), outline=(255, 140, 40, 255), width=5) for t in [k * math.pi / 4 for k in range(8)]], (255, 90, 10))
    art("momoshiki_spiral").orb(256, 256, 205, (255, 214, 206), (196, 6, 30), 4)
    # Isshiki
    i = art("isshiki_shrink")
    i.lay(lambda d: [d.regular_polygon((256, 256, r), 8, rotation=22, outline=(236, 186, 70, 255 - k * 34), width=12 - k) for k, r in enumerate((226, 178, 138, 104, 76, 52))], (180, 120, 20), 14, 1)
    i.lay(lambda d: [d.polygon([(256 + 232 * math.cos(t), 256 + 232 * math.sin(t)), (256 + 150 * math.cos(t - .13), 256 + 150 * math.sin(t - .13)), (256 + 150 * math.cos(t + .13), 256 + 150 * math.sin(t + .13))][::1], fill=(30, 22, 20, 255), outline=(236, 186, 70, 255), width=4) for t in [k * math.pi / 2 + math.pi / 4 for k in range(4)]]); i.orb(256, 256, 34, (255, 230, 140), (120, 80, 10), 1, False)
    i = art("isshiki_rods")
    def rods(d):
        for k in range(5):
            x, y = 96 + k * 66, 420 - (k % 2) * 56
            d.line([(x, y), (x + 150, y - 330)], fill=(120, 96, 60, 255), width=36); d.line([(x, y), (x + 150, y - 330)], fill=(22, 18, 26, 255), width=26); d.line([(x - 6, y - 6), (x + 144, y - 336)], fill=(108, 96, 120, 255), width=5)
    i.lay(rods, (150, 110, 40), 16, 1)
    i = art("isshiki_daikokuten"); i.lay(lambda d: cube_icon(d, 256, 256, 220, (62, 54, 68, 255), (24, 20, 28, 255), (38, 32, 44, 255), (206, 160, 76, 255)), (150, 104, 30), 16, 1)
    i = art("isshiki_daihakoten")
    i.lay(lambda d: [cube_icon(d, x, y, r, (70, 60, 76, 255), (22, 18, 26, 255), (40, 34, 46, 255), (206, 160, 76, 255)) for x, y, r in ((130, 120, 84), (386, 104, 70), (258, 200, 104), (104, 330, 78), (410, 316, 88), (256, 404, 86))], (150, 104, 30), 16, 1)
    # Urashiki
    i = art("urashiki_hook")
    def hook(d):
        d.line([(64, 456), (330, 74)], fill=(116, 24, 40, 255), width=20); d.line([(60, 452), (326, 72)], fill=(236, 84, 104, 255), width=7)
        d.line([(330, 74), (392, 210), (398, 300)], fill=(255, 150, 170, 255), width=7)
        d.arc([318, 280, 438, 440], -20, 190, fill=(255, 92, 116, 255), width=20); d.line([(398, 296), (434, 350)], fill=(255, 92, 116, 255), width=16)
        d.polygon([(304, 372), (344, 330), (350, 388)], fill=(255, 214, 222, 255))
    i.lay(hook, (232, 30, 70)); 
    i = art("urashiki_gyokko"); i.lay(lambda d: [d.arc([256 - r, 256 - r, 256 + r, 256 + r], a, a + 130, fill=(206, 130, 255, 255), width=14) for r, a in ((226, 200), (192, 20), (226, 20), (192, 200))], (150, 40, 240)); i.orb(256, 256, 130, (250, 226, 255), (120, 20, 214), 5)
    i = art("urashiki_rewind")
    def clock(d):
        d.ellipse([56, 56, 456, 456], fill=(12, 40, 96, 255), outline=(120, 206, 255, 255), width=14)
        for r in (160, 120, 80): d.ellipse([256 - r, 256 - r, 256 + r, 256 + r], outline=(66, 150, 236, 255), width=6)
        for k in range(12): t = k * math.pi / 6; d.line([(256 + 174 * math.cos(t), 256 + 174 * math.sin(t)), (256 + 194 * math.cos(t), 256 + 194 * math.sin(t))], fill=W, width=9)
        for k in range(6): F.magatama(d, 256 + 120 * math.cos(k * math.pi / 3), 256 + 120 * math.sin(k * math.pi / 3), 14, (200, 236, 255, 255))
        d.line([(256, 256), (256, 128)], fill=W, width=14); d.line([(256, 256), (166, 300)], fill=W, width=14); d.ellipse([240, 240, 272, 272], fill=W)
        d.arc([26, 26, 486, 486], 190, 285, fill=(180, 232, 255, 255), width=18); d.polygon([(4, 226), (72, 226), (34, 162)][::-1], fill=(180, 232, 255, 255))
    i.lay(clock, (40, 130, 255))
    i = art("urashiki_ryugu"); i.orb(256, 256, 190, (120, 30, 190), (30, 4, 66), 6); i.im = Image.alpha_composite(i.im, _beast("serpent", 30, 6, (170, 60, 255), ((0, 9, -4), 44)))
    # Toneri
    i = art("toneri_puppet"); i.orb(256, 210, 130, (232, 255, 224), (36, 176, 84), 7); i.lay(lambda d: [bolt(d, [(256 + x * .5, 320), (256 + x, 486)], 6, (170, 255, 190, 255), R, 8) for x in (-150, -80, 0, 80, 150)], (30, 200, 90), 10)
    i = art("toneri_mode"); i.lay(lambda d: [d.ellipse([256 + 196 * math.cos(k * 2 * math.pi / 9 - 1.57) - 38, 256 + 196 * math.sin(k * 2 * math.pi / 9 - 1.57) - 38, 256 + 196 * math.cos(k * 2 * math.pi / 9 - 1.57) + 38, 256 + 196 * math.sin(k * 2 * math.pi / 9 - 1.57) + 38], fill=(14, 34, 44, 255), outline=(120, 246, 255, 255), width=8) for k in range(9)], (30, 220, 246))
    i.orb(256, 256, 104, (232, 255, 255), (26, 146, 206), 8, False); i.lay(lambda d: [d.ellipse([256 + 58 * math.cos(k * math.pi / 4) - 28, 256 + 58 * math.sin(k * math.pi / 4) - 28, 256 + 58 * math.cos(k * math.pi / 4) + 28, 256 + 58 * math.sin(k * math.pi / 4) + 28], outline=(226, 254, 255, 255), width=7) for k in range(8)])
    i = art("toneri_silver"); i.lay(lambda d: [d.arc([256 - w, y - w * .22, 256 + w, y + w * .22], a, a + 250, fill=c, width=22) for w, y, a, c in [(56 + k * 21, 452 - k * 45, 40 * k, ((236, 242, 250, 255), (166, 178, 198, 255), (206, 216, 230, 255))[k % 3]) for k in range(9)]], (150, 180, 220))
    i = art("toneri_golden")
    def sword(d):
        d.polygon([(470, 34), (208, 250), (262, 304)], fill=(255, 206, 60, 255)); d.polygon([(470, 34), (208, 250), (236, 276)], fill=(255, 244, 176, 255)); d.polygon([(208, 250), (262, 304), (140, 392), (120, 372)], fill=(238, 160, 26, 255))
        d.line([(166, 232), (282, 348)], fill=(255, 232, 130, 255), width=26); d.line([(140, 372), (62, 450)], fill=(120, 70, 16, 255), width=30); d.ellipse([36, 432, 82, 478], fill=(255, 220, 90, 255))
    i.lay(sword, (255, 170, 20), 30, 2)
    # Hagoromo
    i = art("hagoromo_lightning"); i.lay(lambda d: [hand(d, 236, 330, 1.05, (222, 206, 196, 255), (96, 76, 72, 255))]); i.lay(lambda d: [bolt(d, [(236, 300), (236 + 230 * math.cos(t), 280 + 230 * math.sin(t))], 9, (240, 255, 236, 255), R) for t in [k * .7 for k in range(9)]], (70, 236, 130), 12, 2)
    i = art("hagoromo_yang"); i.lay(lambda d: [d.ellipse([56, 56, 456, 456], fill=(250, 250, 244, 255), outline=(236, 190, 70, 255), width=14), d.pieslice([63, 63, 449, 449], 90, 270, fill=(40, 34, 46, 255)), d.ellipse([160, 63, 352, 256], fill=(40, 34, 46, 255)), d.ellipse([160, 256, 352, 449], fill=(250, 250, 244, 255)), d.ellipse([228, 130, 284, 186], fill=(250, 250, 244, 255)), d.ellipse([228, 326, 284, 382], fill=(40, 34, 46, 255))], (110, 232, 110), 30, 1.8)
    i = art("hagoromo_orbs")
    for k in range(6): t = k * math.pi / 3 - math.pi / 2; i.orb(256 + 158 * math.cos(t), 256 + 158 * math.sin(t), 66, (70, 62, 84), (8, 6, 12), k, False)
    i.lay(lambda d: [d.ellipse([256 - r, 256 - r, 256 + r, 256 + r], outline=(180, 150, 226, 255), width=6) for r in (72, 50, 28)] + [d.ellipse([246, 246, 266, 266], fill=(180, 150, 226, 255))], (150, 100, 230), 12)
    def chibaku(name, a, b, glow):
        q = art(name); q.lay(lambda d: [d.polygon([(256 + rr * math.cos(t) + s_ * math.cos(z), 256 + rr * .8 * math.sin(t) + s_ * math.sin(z)) for z in [w * 1.05 + t for w in range(6)]], fill=(112 + R.randint(-20, 20), 96, 84, 255), outline=(50, 40, 40, 255), width=4) for t, rr, s_ in [(k * .52, 196 + (k % 3) * 18, 20 + (k * 7) % 22) for k in range(12)]], glow, 12, 1); q.orb(256, 256, 140, a, b, 3, False)
        q.lay(lambda d: [bolt(d, [(256, 256), (256 + 190 * math.cos(t), 256 + 160 * math.sin(t))], 5, glow + (255,), R, 14) for t in [k * 1.05 + .3 for k in range(6)]], glow, 8)
    chibaku("hagoromo_chibaku", (92, 76, 118), (10, 6, 18), (168, 120, 246))
    # Hamura
    i = art("hamura_seal_palm"); i.lay(lambda d: hand(d, 250, 296, 1.45, (236, 232, 242, 255), (92, 112, 160, 255)), (130, 180, 255)); i.lay(lambda d: [d.pieslice([206, 250, 306, 350], 0, 360, fill=(26, 34, 62, 255)), d.ellipse([228, 244, 318, 334], fill=(236, 232, 242, 255))])
    i = art("hamura_teleport")
    def tseal(d):
        for r, w in ((222, 12), (190, 5), (104, 8)): d.ellipse([256 - r, 256 - r, 256 + r, 256 + r], outline=(206, 236, 255, 255), width=w)
        for k in range(6): F.magatama(d, 256 + 148 * math.cos(k * math.pi / 3), 256 + 148 * math.sin(k * math.pi / 3), 24, (206, 236, 255, 255))
        d.polygon([(256, 170), (314, 256), (280, 256), (280, 336), (232, 336), (232, 256), (198, 256)], fill=W)
    i.lay(tseal, (70, 160, 255))
    i = art("hamura_orbs")
    for x, y, r in ((150, 166, 92), (360, 146, 76), (276, 344, 116)): i.orb(x, y, r, (76, 80, 100), (6, 8, 16), r, False)
    i.lay(lambda d: [d.arc([x - r - 14, y - r - 14, x + r + 14, y + r + 14], a, a + 120, fill=(170, 214, 255, 255), width=8) for x, y, r, a in ((150, 166, 92, 150), (360, 146, 76, 250), (276, 344, 116, 20))], (90, 150, 255), 10)
    chibaku("hamura_chibaku", (196, 214, 246), (40, 58, 110), (130, 196, 255))
    # Indra
    i = art("indra_palm"); i.lay(lambda d: hand(d, 240, 320, 1.1, (240, 205, 182, 255), (74, 40, 60, 255))); i.orb(240, 330, 58, (255, 255, 255), (120, 130, 255), 2, False); i.lay(lambda d: [bolt(d, [(240, 330), (240 + 240 * math.cos(t), 320 + 240 * math.sin(t))], 8, (232, 236, 255, 255), R, 26) for t in [k * .63 for k in range(10)]], (100, 90, 255), 12, 2)
    i = art("indra_kagutsuchi")
    def flame(d, k, c):
        d.polygon([(256 + (x) * k, 300 + y * k) for x, y in ((-20, 190), (-120, 120), (-150, 10), (-96, -60), (-104, -150), (-34, -90), (10, -250), (62, -110), (112, -170), (110, -50), (156, 30), (122, 130), (30, 190))], fill=c)
    i.lay(lambda d: flame(d, 1, (18, 10, 26, 255)), (150, 40, 220), 20, 1.8); i.lay(lambda d: flame(d, .7, (54, 20, 82, 255)), (140, 50, 210), 8); i.lay(lambda d: flame(d, .36, (190, 120, 255, 255)), (200, 120, 255), 12)
    i = art("indra_susanoo")
    def sus(d):
        c, e = (106, 84, 220, 235), (206, 196, 255, 255)
        d.polygon([(120, 470), (100, 300), (150, 220), (180, 240), (150, 60), (214, 150), (256, 40), (298, 150), (362, 60), (332, 240), (362, 220), (412, 300), (392, 470)], fill=c, outline=e, width=8)
        d.polygon([(168, 236), (344, 236), (320, 380), (256, 420), (192, 380)], fill=(46, 32, 120, 255), outline=e, width=6)
        d.polygon([(190, 270), (244, 296), (196, 306)], fill=(255, 240, 140, 255)); d.polygon([(322, 270), (268, 296), (316, 306)], fill=(255, 240, 140, 255)); d.line([(212, 362), (300, 362)], fill=e, width=8)
        for x in (228, 256, 284): d.line([(x, 348), (x, 376)], fill=e, width=5)
    i.lay(sus, (90, 60, 255), 26, 1.8)
    i = art("indra_arrow")
    def bow(d):
        d.arc([60, 60, 452, 452], -40, 130, fill=(104, 84, 226, 255), width=30); d.arc([66, 66, 446, 446], -40, 130, fill=(214, 206, 255, 255), width=8)
        d.line([(408, 128), (130, 400)], fill=(230, 226, 255, 0), width=1); d.line([(404, 126), (170, 176), (130, 408)][::1], fill=(222, 216, 255, 255), width=6)
        d.line([(120, 128), (440, 440)], fill=(255, 255, 255, 255), width=16); d.polygon([(486, 486), (386, 434), (434, 386)], fill=W)
    i.lay(bow, (96, 70, 255), 20, 2); i.lay(lambda d: [bolt(d, [(150, 150), (460, 460)], 6, (236, 232, 255, 255), R, 34) for _ in range(3)], (120, 90, 255), 10, 2)
    # Asura
    i = art("asura_wind"); i.orb(256, 256, 120, (255, 255, 255), (110, 206, 226), 9)
    i.lay(lambda d: [d.polygon([(256 + 118 * math.cos(t), 256 + 118 * math.sin(t)), (256 + 240 * math.cos(t + .75), 256 + 240 * math.sin(t + .75)), (256 + 122 * math.cos(t + .62), 256 + 122 * math.sin(t + .62))], fill=(226, 252, 255, 240)) for t in [k * math.pi / 2 for k in range(4)]], (90, 210, 240), 16)
    i = art("asura_bonds"); i.lay(lambda d: hand(d, 150, 214, .8, (255, 176, 74, 255), (176, 76, 10, 255)), (255, 130, 20), 14); i.lay(lambda d: hand(d, 362, 190, .8, (255, 176, 74, 255), (176, 76, 10, 255)), (255, 130, 20), 14); i.lay(lambda d: hand(d, 256, 350, 1.0, (255, 206, 112, 255), (190, 90, 14, 255)), (255, 150, 30), 18)
    i = art("asura_hands")
    for k in range(9): t = math.pi + (k + .5) * math.pi / 9; i.im = Image.alpha_composite(i.im, Icon().lay(lambda d: hand(d, 256, 250 - 0, .46, (166, 112, 62, 255), (74, 42, 20, 255))).im.rotate(-math.degrees(t + math.pi / 2), translate=(170 * math.cos(t), 120 + 190 * math.sin(t))))
    i.lay(lambda d: [d.ellipse([176, 230, 336, 410], fill=(186, 130, 74, 255), outline=(74, 42, 20, 255), width=7), d.rectangle([176, 266, 336, 296], fill=(236, 226, 200, 255)), d.line([(204, 330), (240, 336)], fill=(50, 26, 14, 255), width=9), d.line([(308, 330), (272, 336)], fill=(50, 26, 14, 255), width=9), d.arc([228, 340, 284, 384], 20, 160, fill=(50, 26, 14, 255), width=6), d.polygon([(130, 500), (176, 400), (336, 400), (382, 500)], fill=(150, 98, 52, 255), outline=(74, 42, 20, 255), width=6)])
    i = art("asura_avatar"); m, _ = avatar(); g, op = _model(m); i.im = Image.alpha_composite(i.im, _pic(g, op, 16, 10.5, (255, 160, 40)))
    T = os.path.join(RES, "textures", "item"); M = os.path.join(RES, "models", "item")
    # the forms: the character's own face on their eye's colour
    ring = {"momoshiki": (206, 40, 60), "isshiki": (214, 164, 56), "urashiki": (120, 40, 210), "toneri": (60, 206, 236), "hagoromo": (150, 120, 214), "hamura": (140, 186, 246), "indra": (206, 30, 44), "asura": (246, 150, 50)}
    for n, c in ring.items():
        geo = json.load(open(os.path.join(HERE, "cubes", n + ".geo.json")))["minecraft:geometry"][0]
        tex = Image.open(os.path.join(HERE, "cubes", n + ".png"))
        i = Icon(); i.lay(lambda d: [d.ellipse([20, 20, 492, 492], fill=shade(c, .30) + (255,), outline=c + (255,), width=16), d.ellipse([44, 44, 468, 468], outline=mix(c, (255, 255, 255), .5) + (255,), width=4)])
        im = _raw(geo, tex, 14, 30, 41 * 30, 29.4)
        mask = Image.new("L", (S, S), 0); ImageDraw.Draw(mask).ellipse([36, -60, 476, 476], fill=255)
        im.putalpha(ImageChops.multiply(im.getchannel("A"), mask))
        i.im = Image.alpha_composite(i.im, im)
        out[n + "_form"] = i
    names = list(out)
    sheet = Image.new("RGB", (8 * 150, 5 * 150), (58, 58, 66))
    for k, n in enumerate(names):
        im = out[n].im.resize((256, 256), Image.LANCZOS)
        im.save(os.path.join(T, n + ".png"))
        json.dump({"parent": "item/generated", "textures": {"layer0": "naruto_shinobi_nations:item/" + n}}, open(os.path.join(M, n + ".json"), "w"), indent=1)
        s_ = im.resize((140, 140), Image.LANCZOS); sheet.paste(s_, ((k % 8) * 150 + 5, (k // 8) * 150 + 5), s_)
    sheet.save(os.path.join(HERE, "icons", "_all.png")); print(len(names), "icons")


def _model(m):
    tex = H.build_texture(m, {}); game(m.bones)
    op = tex.copy(); op.putalpha(tex.getchannel("A").point(lambda a: 255 if a > 200 else 0))
    return {"description": {"texture_width": H.ATLAS, "texture_height": H.ATLAS}, "bones": m.bones}, op


def _beast(name, yaw, pitch, glow, frame):
    """A picture of one of ../beasts/otsutsuki.py's creatures, its glow round it."""
    sys.path.insert(0, os.path.join(HERE, "..", "beasts"))
    import beastkit, otsutsuki
    m, L, an = getattr(otsutsuki, name)(); bones, tex = m.finish(1024, 0)
    a = np.array(beastkit.shot(bones, tex, yaw, pitch, (S, S), an, L * .3, frame, (1, 254, 3))).astype(int)
    full = Image.fromarray(np.dstack([a, (np.abs(a - (1, 254, 3)).sum(2) > 12) * 255]).astype("uint8"), "RGBA")
    g = Image.new("RGBA", (S, S), glow + (0,)); g.putalpha(full.getchannel("A").filter(ImageFilter.GaussianBlur(14)))
    return Image.alpha_composite(g, full)


def _raw(geo, tex, yaw, scale, _h, ymid):
    """The model on a clear ground, ymid (px) at the picture's middle."""
    key = (1, 254, 3)
    size = (int(scale * 60), int(scale * 90))
    im = zpreview.render(geo, tex, yaw, scale, size, bg=key).convert("RGB")
    a = np.array(im).astype(int)
    al = (np.abs(a - np.array(key)).sum(2) > 12) * 255
    full = Image.fromarray(np.dstack([a, al]).astype("uint8"), "RGBA")
    base = im.height - 20
    cy = base - ymid * scale
    return full.crop((int(im.width / 2 - 256), int(cy - 256), int(im.width / 2 + 256), int(cy + 256)))


def _pic(geo, tex, yaw, scale, glow, only=None):
    if only:
        geo = dict(geo, bones=[b if b["name"] in only else dict(b, cubes=[]) for b in geo["bones"]])
    im = _raw(geo, tex, yaw, scale, 0, 14)
    bb = im.getbbox()
    c = im.crop(bb); k = min(470 / c.width, 470 / c.height); c = c.resize((int(c.width * k), int(c.height * k)), Image.LANCZOS)
    full = Image.new("RGBA", (S, S), (0, 0, 0, 0)); full.paste(c, ((S - c.width) // 2, (S - c.height) // 2))
    g = Image.new("RGBA", (S, S), glow + (0,)); g.putalpha(full.getchannel("A").filter(ImageFilter.GaussianBlur(14)))
    return Image.alpha_composite(g, full)


if __name__ == "__main__":
    want = sys.argv[1:] or ["models", "textures", "icons"]
    for w in want:
        {"models": models, "textures": textures, "icons": icons}[w]()
