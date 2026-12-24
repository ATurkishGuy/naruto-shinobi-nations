"""Kinshiki's weapons redrawn (user, 22 Dec 2026: "make his weapons better, more beautiful"). The trident, the odachi and
the ring were flat pink next to the axe: now cut chakra crystal like it, part by part: a dark outline, deep magenta at the
edge, facets lit from the upper left, a white-hot ridge, veins of light. The axe and the kanabo keep their pictures and
lose the smeared shell round them. The first pictures stay as they are; make_kinshiki_set.py reads the *_v2.png.

python make_weapons_v2.py   -> kinshiki_{trident,odachi,ring}_v2.png, ref_{axe,kanabo}_v2.png, preview_set_v2.png"""
import math
import os
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage as nd

HERE = os.path.dirname(os.path.abspath(__file__))
S, K = 1024, 2
N = S * K
STOPS = [0, 0.07, 0.2, 0.5, 0.78, 1.0]
RAMP = np.array([(92, 0, 48), (150, 4, 80), (226, 14, 122), (255, 44, 152), (255, 132, 202), (255, 250, 253)], float)


def ramp(t):
    return np.stack([np.interp(t, STOPS, RAMP[:, i]) for i in range(3)], -1)


class Art:
    def __init__(self):
        self.rgb = np.zeros((N, N, 3))
        self.a = np.zeros((N, N), bool)

    def part(self, points, width=None, hot=1.0, light=0.35, holes=(), core=None, top=1.0):
        """One cut piece: points in picture pixels; width: how far in the facets rise (default: to its own middle)."""
        im = Image.new("L", (N, N), 0)
        d = ImageDraw.Draw(im)
        d.polygon([(x * K, y * K) for x, y in points], fill=255)
        for h in holes:
            d.polygon([(x * K, y * K) for x, y in h], fill=0)
        self.mask(np.asarray(im) > 0, width, hot, light, core, top)

    def mask(self, m, width=None, hot=1.0, light=0.35, core=None, top=1.0):
        ys, xs = np.nonzero(m)
        if not len(ys):
            return
        y0, y1, x0, x1 = max(0, ys.min() - 4), ys.max() + 5, max(0, xs.min() - 4), xs.max() + 5
        sub = m[y0:y1, x0:x1]
        dist = nd.distance_transform_edt(sub)
        rise = width * K if width else dist.max()
        # the local thickness, so a point of a blade shines like its root
        thick = nd.gaussian_filter(nd.maximum_filter(dist, size=max(3, int(rise * 1.3))), 4)
        t = np.clip(dist / np.maximum(4, np.minimum(thick, rise)), 0, 1)
        gy, gx = np.gradient(nd.gaussian_filter(dist, 2.2))
        lit = (-gx * 0.55 - gy * 0.83)          # rising toward the lower right faces the light
        v = np.clip(0.14 + 0.62 * t + light * lit * (1 - t * 0.55) + 0.42 * hot * np.clip(t - 0.8, 0, 1) / 0.2 * 0.8, 0.09, top)
        v = np.where(dist < 2.4 * K, np.minimum(v, 0.03 + dist / (2.4 * K) * 0.12), v)    # the outline
        if core is not None:
            v = np.maximum(v, core[y0:y1, x0:x1] * (dist > 3 * K))
        col = ramp(v)
        self.rgb[y0:y1, x0:x1][sub] = col[sub]
        self.a[y0:y1, x0:x1] |= sub

    def glow(self, layer, colour=(255, 246, 251), strength=1.0):
        """A layer (L image, N px) laid on as light, only on what is already there and off the outline."""
        inside = np.clip((nd.distance_transform_edt(self.a) - 2.5 * K) / 4, 0, 1)
        k = (np.asarray(layer, float) / 255 * strength * inside)[..., None].clip(0, 1)
        self.rgb = self.rgb * (1 - k) + np.array(colour, float) * k

    def veins(self, starts, seed, length=9, step=26, spread=0.5):
        """Forking light under the surface: wide and soft, with a thin bright thread."""
        rnd = random.Random(seed)
        soft, thin = Image.new("L", (N, N), 0), Image.new("L", (N, N), 0)
        ds, dt = ImageDraw.Draw(soft), ImageDraw.Draw(thin)

        def run(x, y, ang, n, w):
            pts = [(x * K, y * K)]
            for i in range(n):
                ang += rnd.uniform(-spread, spread)
                x += math.cos(ang) * step * rnd.uniform(0.6, 1.2)
                y += math.sin(ang) * step * rnd.uniform(0.6, 1.2)
                pts.append((x * K, y * K))
                if n > 4 and rnd.random() < 0.28:
                    run(x, y, ang + rnd.choice((-0.9, 0.9)), n // 2, w * 0.6)
            ds.line(pts, fill=150, width=int(w * 3 * K), joint="curve")
            dt.line(pts, fill=255, width=max(2, int(w * K)), joint="curve")
        for x, y, ang in starts:
            run(x, y, ang, length, 2.0)
        self.glow(soft.filter(ImageFilter.GaussianBlur(6 * K)), (255, 150, 212), 0.8)
        self.glow(thin.filter(ImageFilter.GaussianBlur(1.1 * K)), strength=0.85)

    def line(self, pts, w, strength=0.9, colour=(255, 252, 254), blur=1.0):
        im = Image.new("L", (N, N), 0)
        ImageDraw.Draw(im).line([(x * K, y * K) for x, y in pts], fill=255, width=int(w * K), joint="curve")
        self.glow(im.filter(ImageFilter.GaussianBlur(blur * K)), colour, strength)

    def image(self):
        a = Image.fromarray((self.a * 255).astype(np.uint8))
        rgb = self.rgb.copy()
        idx = nd.distance_transform_edt(~self.a, return_distances=False, return_indices=True)
        rgb = rgb[idx[0], idx[1]]                    # colour bled outward, so the smaller picture has no black fringe
        out = Image.fromarray(rgb.clip(0, 255).astype(np.uint8)).resize((S, S), Image.LANCZOS)
        out.putalpha(a.resize((S, S), Image.LANCZOS))
        return out


def smooth(pts, n=14):
    """Catmull-Rom through the points."""
    p = [np.array(q, float) for q in pts]
    p = [2 * p[0] - p[1]] + p + [2 * p[-1] - p[-2]]
    out = []
    for i in range(1, len(p) - 2):
        for j in range(n):
            t = j / n
            out.append(0.5 * (2 * p[i] + (p[i + 1] - p[i - 1]) * t + (2 * p[i - 1] - 5 * p[i] + 4 * p[i + 1] - p[i + 2]) * t * t
                              + (3 * p[i] - p[i - 1] - 3 * p[i + 1] + p[i + 2]) * t ** 3))
    return [tuple(q) for q in out] + [tuple(p[-2])]


def rod(a, x, top, bottom, w):
    a.part([(x - w, top), (x + w, top), (x + w, bottom), (x - w, bottom)], light=0.3)


def collar(a, x, y, w, h):
    """A turned ring round the haft: wider in the middle."""
    a.part([(x - w * 0.72, y - h), (x + w * 0.72, y - h), (x + w, y - h * 0.3), (x + w, y + h * 0.3),
            (x + w * 0.72, y + h), (x - w * 0.72, y + h), (x - w, y + h * 0.3), (x - w, y - h * 0.3)], light=0.6)


def wrapped(a, x, top, bottom, w, step=26):
    """The grip: bands wound round it, each a small rounded piece."""
    y = top
    while y < bottom - 4:
        e = min(step, bottom - y)
        a.part([(x - w, y + e * 0.55), (x + w, y), (x + w, y + e), (x - w, min(bottom, y + e * 1.55))], light=0.5)
        y += step


def gem(a, x, y, r):
    a.part([(x, y - r), (x + r * 0.7, y), (x, y + r), (x - r * 0.7, y)], light=0.9, hot=1.3)


def trident():
    a, x = Art(), 512
    rod(a, x, 380, 800, 17)
    a.line([(x - 4, 400), (x - 4, 790)], 5, 0.8, blur=2)
    wrapped(a, x, 796, 940, 21)
    for y, w, h in ((788, 32, 12), (600, 25, 8), (430, 27, 9)):
        collar(a, x, y, w, h)
    a.part([(x - 24, 938), (x + 24, 938), (x + 32, 956), (x, 1004), (x - 32, 956)], light=0.8)    # spiked foot
    for s in (-1, 1):
        # the side prongs: a wide crescent sweeping out and up, a barb inside, a spur below
        a.part(smooth([(x + s * 14, 372), (x + s * 92, 372), (x + s * 168, 318), (x + s * 212, 212), (x + s * 214, 62)])
               + smooth([(x + s * 214, 62), (x + s * 176, 170), (x + s * 150, 216)], 8)
               + [(x + s * 112, 196), (x + s * 134, 252)] + smooth([(x + s * 134, 252), (x + s * 96, 302), (x + s * 20, 318)], 8), width=26, light=0.6)
        a.part([(x + s * 118, 356), (x + s * 176, 304), (x + s * 214, 366), (x + s * 164, 348)], light=0.7)
        a.part([(x + s * 18, 384), (x + s * 78, 380), (x + s * 104, 436), (x + s * 58, 408), (x + s * 18, 414)], light=0.7)
        a.line(smooth([(x + s * 30, 344), (x + s * 104, 336), (x + s * 160, 284), (x + s * 190, 200), (x + s * 210, 92)]), 4, 0.9, blur=1.6)
    # the middle blade: waisted leaf with two cut shoulders
    a.part(smooth([(x, 14), (x + 30, 96), (x + 60, 196)], 10) + [(x + 40, 226), (x + 56, 262)] + smooth([(x + 56, 262), (x + 34, 320), (x + 22, 366)], 8)
           + smooth([(x - 22, 366), (x - 34, 320), (x - 56, 262)], 8) + [(x - 40, 226), (x - 60, 196)] + smooth([(x - 60, 196), (x - 30, 96), (x, 14)], 10), light=0.55)
    a.line([(x, 40), (x, 350)], 7, 1, blur=2.2)
    a.part([(x - 46, 350), (x + 46, 350), (x + 34, 392), (x + 20, 408), (x - 20, 408), (x - 34, 392)], light=0.7)
    gem(a, x, 378, 26)
    a.veins([(x - 130, 330, -0.8), (x + 130, 330, -2.3), (x - 16, 250, -1.8), (x + 16, 200, -1.2)], 4, 7, 20)
    return a.image()


def odachi():
    a, x = Art(), 512

    def spine(t):
        return x + 6 + 128 * t ** 2.1, 716 - 640 * t
    edge, back = [], []
    for i in range(61):
        t = i / 60
        (cx, cy), w = spine(t), 84 * (1 - 0.22 * t)
        edge.append((cx + w * 0.56, cy))
        back.append((cx - w * 0.44, cy))
    tip = (x + 196, 14)
    teeth = []
    for i in range(60, -1, -1):          # three hooked thorns down the back
        bx, by = back[i]
        if i in (30, 23, 16):
            teeth += [(bx, by), (bx - 46, by - 30), (bx - 2, by + 22)]
        else:
            teeth.append((bx, by))
    # the cutting side white: brightest at the edge, a wavy temper line, then the dark flat
    yy, xx = np.mgrid[0:N, 0:N] / K
    t = np.clip((716 - yy) / 640, 0, 1.1)
    cx, w = x + 6 + 128 * t ** 2.1, 84 * (1 - 0.22 * t)
    across = (xx - (cx - w * 0.44)) / w       # 0 at the back, 1 at the edge
    wave = 0.62 + 0.045 * np.sin(yy * 0.075) + 0.03 * np.sin(yy * 0.19)
    core = np.where(across > wave, 0.86 + 0.14 * np.clip((across - wave) / 0.2, 0, 1), 0)
    a.part(edge + [tip] + teeth, width=30, light=0.4, hot=0.2, core=core)
    a.line([(px + 84 * (1 - 0.22 * i / 60) * 0.26, py) for i, (px, py) in enumerate(back)][2:56], 5, 0.75, (120, 2, 66), 0.7)   # the groove
    a.line([(px + 84 * (1 - 0.22 * i / 60) * 0.32, py) for i, (px, py) in enumerate(back)][2:56], 2.5, 0.9, blur=0.6)
    a.veins([(x + 0, 640, -1.5), (x + 16, 470, -1.4), (x + 40, 320, -1.25), (x + 80, 190, -1.1)], 11, 6, 22, 0.6)
    a.part([(x - 34, 676), (x + 52, 676), (x + 46, 708), (x - 30, 708)], light=0.7)                 # habaki
    for s in (-1, 1):                    # the guard: two flames
        a.part(smooth([(x, 700), (x + s * 62, 694), (x + s * 112, 654)], 10) + smooth([(x + s * 112, 654), (x + s * 104, 718), (x + s * 60, 746), (x, 744)], 10), light=0.7)
    gem(a, x, 722, 24)
    wrapped(a, x, 744, 948, 27, 29)
    for i in range(6):                   # diamonds of the wrap
        gem(a, x, 772 + i * 30, 11)
    collar(a, x, 750, 36, 9)
    a.part([(x - 32, 944), (x + 32, 944), (x + 38, 968), (x + 18, 1000), (x - 18, 1000), (x - 38, 968)], light=0.8)
    return a.image()


def ring():
    a, c = Art(), 512

    def at(r, ang):
        return c + r * math.cos(ang), c + r * math.sin(ang)

    def circle(r, n=180):
        return [at(r, i * math.tau / n) for i in range(n)]
    for i in range(8):                   # small thorns between
        g = (i + 0.5) * math.tau / 8 - math.pi / 2
        a.part([at(286, g - 0.15), at(376, g), at(286, g + 0.15)], light=0.7)
    for i in range(8):                   # eight swept blades, the four main ones longer
        g, tip = i * math.tau / 8 - math.pi / 2, 498 if i % 2 == 0 else 446
        a.part([at(270, g - 0.27)] + smooth([at(300, g - 0.25), at(352, g - 0.1), at(tip, g)], 10) + smooth([at(tip, g), at(352, g + 0.1), at(300, g + 0.25)], 10) + [at(270, g + 0.27)], light=0.7)
        a.line([at(292, g), at(tip - 14, g)], 4, 1, blur=1.6)
    a.part(circle(306), width=46, light=0.4, hot=0, top=0.56, holes=[circle(212)])
    a.part(circle(302), width=11, light=0.7, holes=[circle(280)])
    for i in range(8):                   # curved seals cut in the band
        g = i * math.tau / 8
        head, r = at(247, g), 15
        a.mask(np.hypot(*(np.mgrid[0:N, 0:N][::-1] / K - np.array(head)[:, None, None])) < r, light=0.5, hot=1.6)
        a.line([at(247 + 13 * math.sin(k * 0.45), g + 0.05 + k * 0.045) for k in range(9)], 8, 1, blur=0.9)
    for i in range(8):
        gem(a, *at(290, i * math.tau / 8 - math.pi / 2), 24)
    a.part(circle(224), width=12, light=0.7, holes=[circle(200)])
    a.line(circle(212) + [at(212, 0)], 4, 1, blur=1.2)
    a.veins([(*at(262, i * math.tau / 8 + 0.3), i * math.tau / 8 + 1.9) for i in range(8)], 5, 5, 20, 0.4)
    return a.image()


def clean(name):
    """The generated pictures without the faint smear round them: only what is nearly solid stays."""
    im = Image.open(os.path.join(HERE, name)).convert("RGBA")
    px = np.asarray(im).astype(float)
    body = nd.binary_opening(px[..., 3] > 160, iterations=1)
    lab, n = nd.label(body)
    body = lab == 1 + int(np.argmax(nd.sum(body, lab, range(1, n + 1))))
    px[..., 3] = nd.gaussian_filter(body.astype(float), 0.6) * 255
    return Image.fromarray(px.clip(0, 255).astype(np.uint8), "RGBA")


MAKE = {"ref_axe_v2": (clean, "ref_axe.png"), "ref_kanabo_v2": (clean, "ref_kanabo.png"), "kinshiki_trident_v2": (trident,),
        "kinshiki_odachi_v2": (odachi,), "kinshiki_ring_v2": (ring,)}


def make(name):
    f, *args = MAKE[name]
    f(*args).save(os.path.join(HERE, name + ".png"))


if __name__ == "__main__":
    from multiprocessing import Pool
    with Pool(5) as pool:
        pool.map(make, MAKE)
    sheet = Image.new("RGB", (5 * 600, 600), (24, 20, 30))
    for i, name in enumerate(MAKE):
        small = Image.open(os.path.join(HERE, name + ".png")).resize((600, 600), Image.LANCZOS)
        sheet.paste(small, (i * 600, 0), small)
    sheet.save(os.path.join(HERE, "preview_set_v2.png"))
