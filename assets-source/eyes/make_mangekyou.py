"""Eye textures (512x256, the old 128x64 layout x4) of the fifteen Mangekyou and 256 px jutsu icons of the eleven later ones.
Run: python make_mangekyou.py   ->  resources + preview.png beside this file."""
import os, numpy as np
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "../../src/main/resources/assets/naruto_shinobi_nations")
TAU = 2 * np.pi

def grid(n):
    v = (np.arange(n) + .5) / n * 2 - 1
    return np.meshgrid(v, -v)

def pol(x, y): return np.hypot(x, y), np.arctan2(y, x)
def turn(x, y, a): return x * np.cos(a) + y * np.sin(a), -x * np.sin(a) + y * np.cos(a)
def fold(t, n): return (t + np.pi / n) % (TAU / n) - np.pi / n   # angle to the nearest of n spokes
def ring(r, at, w): return np.abs(r - at) < w / 2
def disc(x, y, cx, cy, q): return np.hypot(x - cx, y - cy) < q

def blades(x, y, n, inner, outer, twist, wide, start=np.pi / 2, sharp=1.0):
    """n curved blades, wide at the root, to a point at the rim, each bent by twist."""
    r, t = pol(x, y); g = np.clip((r - inner) / (outer - inner), 0, 1)
    return (r > inner * .9) & (r < outer) & (np.abs(fold(t - start - twist * g, n)) < wide * (1 - g ** sharp))

def scythes(x, y, n, at, big, small, shift, start=np.pi / 2):
    """n crescents: one circle cut by another."""
    m = np.zeros_like(x, bool)
    for k in range(n):
        u, v = turn(x, y, start + k * TAU / n)
        m |= disc(u, v, at, 0, big) & ~disc(u, v, at + shift[0], shift[1], small)
    return m

def deg(t): return np.degrees(t)
def spokes(x, y, n=3, start=90): return [turn(x, y, np.radians(start + k * 360 / n)) for k in range(n)]   # u points along the spoke
def poly(x, y, pts):   # inside a polygon (even-odd)
    m = np.zeros_like(x, bool)
    for (ax, ay), (bx, by) in zip(pts, pts[1:] + pts[:1]):
        if ay != by: m ^= ((ay > y) != (by > y)) & (x < (bx - ax) * (y - ay) / (by - ay) + ax)
    return m
def around(pts, n):   # the stretch from one tip to the next, repeated clockwise
    out = []
    for k in range(n):
        c, s = np.cos(-TAU * k / n), np.sin(-TAU * k / n); out += [(px * c - py * s, px * s + py * c) for px, py in pts]
    return out
def smooth(pts, q=8):
    p = [pts[0]] + pts + [pts[-1]]; out = []
    for i in range(1, len(p) - 2):
        a, b, c, d = map(np.array, p[i - 1:i + 3])
        for g in np.arange(q) / q: out.append(tuple(.5 * (2 * b + (c - a) * g + (2 * a - 5 * b + 4 * c - d) * g * g + (3 * b - a - 3 * c + d) * g ** 3)))
    return out
def circle(p, q, s):   # through three points
    (ax, ay), (bx, by), (cx, cy) = p, q, s; d = 2 * (ax * (by - cy) + bx * (cy - ay) + cx * (ay - by)); A, B, C = ax * ax + ay * ay, bx * bx + by * by, cx * cx + cy * cy
    u, v = (A * (by - cy) + B * (cy - ay) + C * (ay - by)) / d, (A * (cx - bx) + B * (ax - cx) + C * (bx - ax)) / d
    return u, v, np.hypot(ax - u, ay - v)
def cw(t, start): return (start - deg(t)) % 360   # degrees clockwise from start

# Patterns after the anime (the charts of Wikimedia Commons, "Mangekyou Sharingan <name>.svg"), drawn anew here; True = black.
def shisui(x, y):
    r, _ = pol(x, y); return poly(x, y, around([(.14, .92), (.1, .53)], 4)) & (r > .21) | (r < .08)
def izuna(x, y, start=90):
    r, _ = pol(x, y); m = r < .63
    for u, v in spokes(x, y, 3, start): m |= (np.abs(v) < .23) & (u > 0)
    return m & (r > .12)
def fugaku(x, y):   # three ringed eyes on a yoke, each with a hook, and three dots
    r, t = pol(x, y); m = r < .24; red = r < .09
    for u, v in spokes(x, y, 3, 45):
        q = np.hypot(u - .47, v); m |= (np.abs(v) < .11) & (u > 0) & (u < .45) | (q < .21); red |= q < .09
        a = np.degrees(np.arctan2(v, u)); g = a / 62; m |= (a > 0) & (a < 62) & (np.abs(r - (.6 + .26 * g)) < .085 * (1 - g))
    for u, v in spokes(x, y, 3, 105 - 12): m |= np.hypot(u - .72, v) < .075
    return m & ~red
def indra(x, y):
    r, t = pol(x, y); m = r < .06
    for turns in range(-2, 3):
        a = deg(t) + 360 * turns; m |= (np.abs(r - (.42 + .3 * (a - 90) / 360)) < .032) & (a > -390)
    return m & (r < .93)
def shin(x, y):
    r, _ = pol(x, y); m = r < .56
    for u, v in spokes(x, y): m |= (np.abs(v) < .15 * (.87 - u) / .33) & (u > .4)
    return m
def sarada(x, y):
    r, _ = pol(x, y); m = r < .2
    for u, v in spokes(x, y, 8): m |= (np.abs(v) < .19 * (.91 - u) / .4) & (u > 0) & (r > .52)
    return m
def naori(x, y):
    r, _ = pol(x, y); red = np.zeros_like(x, bool)
    for u, v in spokes(x, y): red |= np.hypot(u - .52, v) < .4
    return ~red | (r < .2)
def naka(x, y):   # three black commas: a round head inside, the tail along the rim
    r, t = pol(x, y); m = (r < .1) | ring(r, .17, .02)
    for k in range(3):
        u, v = turn(x, y, k * TAU / 3); m |= disc(u, v, -.2, .7, .25)
        g = cw(t, 106 + 120 * k) / 112; m |= (g < 1) & (r > .46 + .5 * g ** .8)
    return m
def rai(x, y):
    r, t = pol(x, y); m = (r < .07) | ring(r, .33, .025); g = np.clip((r - .33) / .61, 0, 1)
    for k in range(3):
        a = (deg(t) - 120 * k + 180) % 360 - 180
        m |= (r > .33) & ((np.abs(a - 70 * (1 - g) ** 1.5) < 14 * np.sin(g * 1.9)) | (np.abs(a - 90 + 22 * g ** 1.3) * r < .7))
    return m
def baru(x, y):
    r, _ = pol(x, y); cx, cy, q = circle((0, .93), (-.67, .24), (-.61, -.1)); red = np.zeros_like(x, bool); far = np.full_like(x, -9)
    for k in range(3):
        u, v = turn(x, y, k * TAU / 3); side = -.866 * u + .5 * v; far = np.maximum(far, side); red |= (side > .485) & disc(u, v, cx, cy, q)
    return ~(red | (far < .455)) | (r < .165)
def itachi(x, y):
    r, _ = pol(x, y); return poly(x, y, around(smooth([(.17, .94), (.06, .75), (.02, .57), (.07, .41), (.22, .26), (.46, .12), (.63, -.06), (.72, -.32)]), 3)) & (r > .13)
def madara(x, y):
    r, t = pol(x, y); m = r < .185; red = np.zeros_like(x, bool)
    for k in range(3):
        g = cw(t, 90 + 120 * k) / 120; m |= (g < 1) & (r < .81 - .06 * g) & (r > .47 + .19 * g ** .7)
    for u, v in spokes(x, y): q = np.hypot(u - .6, v); m |= q < .25; red |= q < .15
    return m & ~red
def madara2(x, y):   # his brother's bars join in
    r, _ = pol(x, y); m = madara(x, y)
    for u, v in spokes(x, y, 3, 30): m |= (np.abs(v) < .23) & (u > 0) & (r > .7)
    return m
def sasuke(x, y, heart=.13):
    r, _ = pol(x, y); red = np.zeros_like(x, bool); line = red.copy()
    for u, v in spokes(x, y): q = np.hypot(u, np.abs(v) + 1.102) - 1.442; red |= q < 0; line |= np.abs(q) < .018   # a petal: two circles crossing
    return ~red | line | (r < heart)
def sasuke2(x, y):   # his brother's blades join in
    r, _ = pol(x, y); star = around([(0, -.74), (-.17, -.04)], 3); wide = around([(0, -.86), (-.2, -.03)], 3)
    return (sasuke(x, y, 0) & ~poly(x, y, wide) | poly(x, y, star)) & (r > .13)
def obito(x, y):
    r, t = pol(x, y); m = poly(x, y, around([(0, .95), (.26, .16)], 3))
    for k in range(3):
        a = cw(t, 210 + 120 * k); g = a / 108; m |= (g < 1) & (r < .93 - .25 * g) & (r > .5 + .14 * g)
    return m & (r > .19)
def hagoromo(x, y):   # never shown in the anime: invented
    r, t = pol(x, y); m = ring(r, .42, .1) | (r < .16)
    return m | (np.abs(fold(t - np.pi / 2, 6)) < .2 * (1.15 - r)) & (r > .45) & (r < .9)
OLD = dict(itachi_tsukuyomi=(itachi, None), sasuke_amaterasu=(sasuke, sasuke2), madara_izanagi=(madara, madara2), obito_kamui=(obito, None))   # (own, eternal)
EYES = dict(shisui=shisui, izuna=izuna, fugaku=fugaku, indra=indra, shin=shin, sarada=sarada, naori=naori, naka=naka, rai=rai, baru=baru, hagoromo=hagoromo)

def iris(f, eternal, n, red=(196, 8, 18)):
    """RGBA disc of n px; supersampled 4x."""
    k = 4; x, y = grid(n * k); x, y = x * 1.02, y * 1.02; r, t = pol(x, y)
    c = np.zeros(x.shape + (4,), float)
    glow = 1.18 - .5 * r ** 2 + .05 * np.sin(t * 46) * (r > .2)
    for i in range(3): c[..., i] = np.clip(red[i] * glow + (16 if i == 0 else 0), 0, 255)
    m = f(x, y)
    if eternal:   # a ring joins the pattern, black on red and red on black
        m = m ^ ring(r, .8, .045)
    c[m, :3] = (10, 2, 6)
    c[(r > .92), :3] = (24, 2, 6)
    c[..., 3] = 255 * (r < 1)
    c[..., :3] *= c[..., 3:] / 255
    c = c.reshape(n, k, n, k, 4).mean((1, 3)); al = np.maximum(c[..., 3:], 1) / 255; c[..., :3] = c[..., :3] / al
    return Image.fromarray(np.clip(c, 0, 255).astype("uint8"), "RGBA")

def eye(f, eternal):
    out = Image.new("RGBA", (512, 256)); disc_ = iris(f, eternal, 240).resize((118, 118), Image.LANCZOS)   # round: the quad is as wide as high
    for cx in (32, 96):
        box = [int((cx - 16) * 4), 17 * 4, int((cx + 16) * 4) - 1, 48 * 4 - 1]
        ImageDraw.Draw(out).rectangle(box, fill=(246, 244, 244, 255))
        out.alpha_composite(disc_, (cx * 4 - 59, int(32.5 * 4) - 59))
    return out

def rinnegan(tomoe):
    """Both eyes: rings over the whole eye; tomoe = Sasuke's six commas on the two inner rings."""
    k = 4; v, u = np.mgrid[0:124 * k, 0:128 * k]; x, y = (u + .5) / (62 * k) - 64 / 62, 1 - (v + .5) / (62 * k); r, _ = pol(x, y)
    c = np.stack([(176 if tomoe else 168) - 26 * r, (112 if tomoe else 120) - 22 * r, 240 - 22 * r], -1)
    c[(np.abs((r + .02) % .3 - .15) < .022) & (r > .1)] = (92, 40, 158); c[r < .11] = (10, 4, 16)
    if tomoe:
        for i in range(6):
            a = np.pi / 2 + i * TAU / 6; at = .43 if i % 2 else .73; p, q = x - at * np.cos(a), y - at * np.sin(a)
            c[comma(*turn(p, q, a), .062) | disc(p, q, 0, 0, .062)] = (10, 4, 16)
    im = Image.fromarray(np.clip(c.reshape(124, k, 128, k, 3).mean((1, 3)), 0, 255).astype("uint8")); out = Image.new("RGBA", (512, 256))
    for cx in (32, 96): out.paste(im, (cx * 4 - 64, 68))
    return out

def comma(x, y, q):   # a magatama of size q
    m = disc(x, y, 0, 0, q); 
    for i in range(24):
        g = i / 23; m |= disc(x, y, q * (.45 * np.cos(g * 3) - .45), q * 1.75 * np.sin(g * 1.75), q * (.62 - .55 * g))
    return m & ~disc(x, y, q * .1, 0, q * .3)
def flame(x, y):   # a spear of black flame
    w = .34 * np.clip((y + .8) / .5, 0, 1) * np.clip((.92 - y) / 1.25, 0, 1) + .05 * np.sin(y * 11)
    return np.abs(x + .09 * np.sin(y * 5)) < w

def icon(kind, n=256):
    if kind in EYES: return iris(EYES[kind], False, n)
    k = 4; x, y = grid(n * k); r, _ = pol(x, y); c = np.zeros(x.shape + (4,), float)
    if kind == "yasaka":
        c[..., :3] = np.stack([10 + 14 * (1 - r), 22 + 40 * (1 - r), 58 + 90 * (1 - r)], -1); parts = []
        for i in range(3):
            a = np.pi / 2 + i * TAU / 3; parts.append(comma(*turn(x - .48 * np.cos(a), y - .48 * np.sin(a), a + .6), .24))
        m = parts[0] | parts[1] | parts[2]; c[m, :3] = (150, 214, 255); edge = (120, 190, 255)
    else:
        c[..., :3] = np.stack([150 - 80 * r, 12 + 0 * r, 26 + 0 * r], -1)
        for dx, q in ((-.45, 1.5), (.45, 1.5), (0, 1.0)):
            c[flame((x - dx) * q, y * q * .94 + .1 * (q - 1)), :3] = (122, 60, 190); c[flame((x - dx) * q * 1.4, y * q * 1.12 + .1 * (q - 1)), :3] = (12, 4, 20)
        edge = (30, 4, 10)
    c[r > .93, :3] = edge; c[..., 3] = 255 * (r < 1); c[..., :3] *= c[..., 3:] / 255
    c = c.reshape(n, k, n, k, 4).mean((1, 3)); c[..., :3] /= np.maximum(c[..., 3:], 1) / 255
    return Image.fromarray(np.clip(c, 0, 255).astype("uint8"), "RGBA")

JUTSU = dict(kotoamatsukami="shisui", brothers_bond="izuna", suppression="fugaku", hinokagutsuchi="indra", marked_weapons="shin", gravity_orbs="sarada",
             izanami="naori", foresight="naka", eye_lightning="rai", blood_wrath="baru", quell="hagoromo", yasaka_magatama="yasaka", kagutsuchi="kagutsuchi")

if __name__ == "__main__":
    for j, k in JUTSU.items():
        icon(k).save(os.path.join(A, f"textures/item/uchiha_{j}_jutsu.png"))
        open(os.path.join(A, f"models/item/uchiha_{j}_jutsu.json"), "w").write('{\n  "parent": "minecraft:item/generated",\n  "textures": {\n    "layer0": "naruto_shinobi_nations:item/uchiha_%s_jutsu"\n  }\n}\n' % j)
    every = [(k, f, None) for k, f in EYES.items()] + [(k, f, g) for k, (f, g) in OLD.items()]
    sheet = Image.new("RGB", (10 * 200, 3 * 330), (60, 62, 70)); D = os.path.join(A, "textures/entity/eyes/")
    for i, (k, f, own) in enumerate(every):
        for et in (False, True):
            g, ring_ = (own, False) if et and own else (f, et)
            eye(g, ring_).save(D + f"mangekyou_{k}{'_eternal' if et else ''}.png"); d = iris(g, ring_, 190); sheet.paste(d, ((i % 5 * 2 + et) * 200 + 5, i // 5 * 330 + 5), d)
        ImageDraw.Draw(sheet).text((i % 5 * 400 + 10, i // 5 * 330 + 205), k)
        if k in OLD:   # one eye Rinnegan, the other this: only that half is new
            both = Image.new("RGBA", (512, 256)); six = k != "madara_izanagi"
            both.paste(eye(own or f, own is None).crop((0, 0, 256, 256)) if six else rinnegan(False), (0, 0)); both.paste(rinnegan(six).crop((256, 0, 512, 256)), (256, 0)); both.save(D + f"rinnegan_{k}.png")
    sheet.save(os.path.join(HERE, "preview.png"))
