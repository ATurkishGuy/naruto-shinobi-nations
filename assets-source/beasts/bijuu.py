"""The nine tailed beasts and the Ten-Tails, after their pictures on Narutopedia, at the sizes the older models had.
python bijuu.py [names] [--install]   previews: preview/<name>.png"""
import json, math, os, sys
import numpy as np
from beastkit import *
import bijuu_anim

COMMON = ("left_front_leg", "right_front_leg", "left_rear_leg", "right_rear_leg", "tails", "left_wing", "right_wing", "appendages")


def lines(p, scale, seed, w=.035):
    return np.clip(1 - np.abs(fbm(p, scale, seed, 2) - .5) / w, 0, 1)


def step(t, n):
    return np.floor(np.clip(t, 0, .9999) * n) / n


def fur(cols, seed=1, grain=(.5, .5, .12), amount=.34, lift=.22, mid=.5, size=5, n=11):
    """Hair lying along the body (grain: how fast it changes on x, y, z), light on the back."""
    g = np.array(grain)
    return lambda c: ramp(cols, step(mid + lift * c.n[:, 1] + amount * (noise(c.p * g, size * .32, seed) - .5) + .5 * amount * (fbm(c.p, size * 4, seed + 3) - .5), n))


def base(m, body=(0, 90, 0), head=(0, 110, -80), tails=(0, 90, 80), jaw=None, **piv):
    m.bone("root", None, (0, 0, 0)); m.bone("body", "root", body); m.bone("head", "body", head)
    if jaw: m.bone("jaw", "head", jaw)
    for n in COMMON: m.bone(n, "body", tails if n == "tails" else piv.get(n, body))


def limb(m, bone, pts, widths, paint, n=10, steps=3, low=None, at=.5, **k):
    """A leg or an arm; below the joint at `at` it belongs to its own bone, so it bends."""
    a = np.array(widths[0], float); m.ball(bone, pts[0], (a[0], a.mean(), a[1]), paint, n, 5)         # the round top of shoulder or hip
    if low: m.bone(low, bone, spline(pts, 1)[round(at * (len(pts) - 1))])
    m.loft((lambda v: low if v > at else bone) if low else bone, pts, widths, paint, n, steps, **k)


def claws(m, bone, rows, w, paint, n=5):
    for a, b, c in rows: m.cone(bone, [a, b, c], w, paint, n, 1)


def paw(m, bone, c, size, paint, nail, toes=4, ln=10, spread=.32, nails=6):
    """A foot with separate toes and claws, c on the ankle, looking ahead."""
    c = np.array(c, float); w = size
    m.loft(bone, [c + (0, 2, 4), c + (0, -w * .16, -w * .5), c + (0, -w * .3, -w * 1.05)], [(w * .8, w * .8), (w * 1.1, w * .72), (w * 1.12, w * .5)], paint, 10, 2)
    for i in range(toes):
        f = (i - (toes - 1) / 2) / ((toes - 1) / 2); d = np.array([f * spread * ln * 1.5, 0, -ln * (1 - .16 * abs(f))]); r = c + (f * w * .42, -w * .32, -w * .85)
        r[1] = max(r[1], w * .2); t = r + d; t[1] = w * .15
        m.loft(bone, [r, (r + t) / 2 + (0, w * .1, 0), t], [w * .36, w * .36, w * .27], paint, 7, 2)
        e = t + unit(d) * nails
        m.cone(bone, [t + (0, .4, 0), (t + e) / 2 + (0, .8, 0), (e[0], .1, e[2])], w * .2, nail, 5, 1)


def tail(m, name, pts, widths, paint, bones=4, n=9, steps=3, d=None, **k):
    P = spline(pts, steps); L = len(P) - 1
    m.chain(name, "tails", [P[round(L * i / bones)] for i in range(bones)])
    m.loft(lambda v: "%s%d" % (name, min(bones - 1, int(v * bones))), pts, widths, paint, n, steps, d=d, **k)
    return P


def fan(k, n, base_, ln, spread, low, high, curl=.35):
    """The k-th of n tails: rooted together, spread out, bending up and over in an S."""
    f = 0 if n == 1 else (k / (n - 1) * 2 - 1); up = low + (high - low) * (1 - abs(f)) if n % 2 else low + (high - low) * (1 - f * f)
    up += (12 if k % 2 else -8) if n > 4 else 0
    az, el = math.radians(f * spread), math.radians(up)
    d = np.array([math.sin(az) * math.cos(el), math.sin(el), math.cos(az) * math.cos(el)]); side = np.array([math.cos(az), 0, -math.sin(az)]); u = np.array([0, 1., 0]); b = np.array(base_, float) + side * f * 6
    s = 1 if k % 2 else -1
    return [b, b + d * ln * .24 - u * ln * .05 * curl, b + d * ln * .5 + u * ln * .16 * curl + side * s * ln * .05, b + d * ln * .77 + u * ln * .10 * curl + side * s * ln * .07, b + d * ln - u * ln * .10 * curl + side * f * ln * .10]


def mirror(f):
    for s, n in ((1, "left"), (-1, "right")): f(s, n)


def almond(iris, slit="#080406", white=None, glow="#FFFFFF", vertical=True, k=.30, tilt=.34):
    """An angry eye as a picture: a slanted almond, iris, pupil."""
    def f(c):
        x, y = c.u * 2 - 1, c.v * 2 - 1; y = y - tilt * x
        inside = np.abs(y) < .62 * (1 - x * x) ** .8 if False else (np.abs(y) < .66 * np.sqrt(np.clip(1 - x * x, 0, 1)) * (1 - .45 * (y > 0)))
        col = np.broadcast_to(rgb(white or iris), (len(x), 3)).copy(); r = np.hypot(x, y * 1.05)
        if white: col = over(col, rgb(iris), r < .55)
        col = over(col, rgb(slit), (np.abs(x) < .13 * (1 - np.abs(y))) if vertical else (r < k * .7))
        col = over(col, rgb(glow), np.hypot(x - .22, y - .16) < .11)
        edge = np.abs(y) > .50 * np.sqrt(np.clip(1 - x * x, 0, 1)) * (1 - .45 * (y > 0))
        return np.concatenate([over(col, rgb("#120805"), edge), np.where(inside, 255., 0)[:, None]], 1)
    return f


def grow(m, bones, c, k):
    """Make finished parts k times larger about c."""
    c = np.array(c, float)
    for p in m.plates:
        if p["bone"] in bones: p["c"] = c + (p["c"] - c) * k; p["w"] *= k; p["h"] *= k


def teeth(m, bone, rows, paint, down=True, w=2.6):
    """rows: (x, y, z, length)"""
    for x, y, z, ln in rows:
        d = -1 if down else 1
        m.cone(bone, [(x, y, z), (x, y + d * ln * .55, z - .3), (x, y + d * ln, z + ln * .08)], w, paint, 5, 1)


# ------------------------------------------------------------------ the beasts
def kurama():
    m = Beast(1.7, 9)
    O = ["#6E2A06", "#A8480A", "#D66A10", "#EE8418", "#FA9E2E", "#FFBE5C"]
    coat = fur(O, 1, (.6, .6, .14)); arm = fur(O, 2, (.6, .14, .6)); fluff = fur(O, 4, (.5, .5, .2), .3, .3, .58)
    ink, ivory, gum = flat("#17100F"), flat("#F6EEDC"), flat("#8E2A2A")
    def face(c):                                                                       # the black runs from the eyes up into the ears
        col = coat(c); x, y, z = np.abs(c.p[:, 0]), c.p[:, 1], c.p[:, 2]
        q = (z + 128) / 42; mid = 6.2 + 9.5 * np.clip(q, 0, 1) ; wide = 1.6 + 5.0 * np.clip(q, 0, 1)
        return over(col, rgb("#17100F"), (np.abs(x - mid) < wide) & (z > -129) & (c.n[:, 1] > -.12) & (y > 116))
    base(m, (0, 92, 40), (0, 112, -84), (0, 92, 88), (0, 108, -106), left_front_leg=(33, 102, -50), right_front_leg=(-33, 102, -50), left_rear_leg=(24, 88, 62), right_rear_leg=(-24, 88, 62))
    rib = lambda a, v: 1 + .10 * max(0, math.cos(a * 2)) * (v > .55) - .05 * max(0, math.sin(a)) * (v < .5)
    m.loft("body", [(0, 88, 100), (0, 92, 78), (0, 97, 44), (0, 99, 8), (0, 104, -28), (0, 106, -58), (0, 108, -78)], [(26, 26), (50, 50), (44, 44), (50, 52), (68, 66), (66, 62), (44, 44)], coat, 16, 4, shape=rib, caps=(True, True))
    m.loft("body", [(0, 107, -64), (0, 112, -82), (0, 118, -98)], [(46, 48), (38, 40), (32, 34)], coat, 14, 3)
    for k in range(7):                                                                 # the ruff on chest and cheeks
        a = -math.pi / 2 + (k - 3) * .42
        m.tuft("body", (22 * math.cos(a), 104 + 22 * math.sin(a), -78), (math.cos(a) * .5, math.sin(a) * .5, 1), 24, 17, fluff, (0, 0, .1))
    # head: a long narrow fox skull
    m.loft("head", [(0, 119, -86), (0, 122, -98), (0, 120.5, -112), (0, 116, -126), (0, 113.4, -138), (0, 112.6, -147)], [(30, 30), (36, 31), (31, 25), (20, 17), (14, 12), (9, 8)], face, 16, 4)
    m.loft("jaw", [(0, 106, -96), (0, 104.6, -112), (0, 105.2, -128), (0, 106.4, -140)], [(27, 11), (20, 8), (13, 6), (7, 4)], coat, 12, 3)
    m.loft("head", [(0, 111, -104), (0, 109.6, -124), (0, 109.2, -141)], [(21, 5), (14, 4), (7, 2.5)], gum, 8, 2); m.loft("jaw", [(0, 108, -104), (0, 108, -122), (0, 108.4, -136)], [(19, 5), (12, 3), (6, 2)], gum, 8, 2)
    m.ball("head", (0, 115.4, -147.4), (7, 5, 5), ink, 8, 5)
    mirror(lambda s, n: (
        m.stick("head", (s * 7, 119, -108), (s * .62, .30, -1), 13, 8.4, almond("#E8201A", tilt=.38 * s), d=5),
        m.cone("head", [(s * 7, 121.6, -124), (s * 12, 126.6, -117.4), (s * 18, 131, -108)], (4.6, 3.4), coat, 6, 2, mid=1),                 # the scowling brow
        m.cone("head", [(s * 11, 129, -98), (s * 18, 145, -92), (s * 25, 163, -81), (s * 31, 180, -64)], (15, 9), coat, 9, 4, mid=1.1),       # long ears, black inside
        m.cone("head", [(s * 11.4, 128, -101.5), (s * 18, 144, -96), (s * 24.4, 161, -85), (s * 29.6, 175, -70)], (10, 6), ink, 7, 4, mid=1.1),
        teeth(m, "head", [(s * 3, 110.4, -145, 5), (s * 5.4, 110.4, -139.5, 9), (s * 6.6, 110.8, -133, 4.5), (s * 7.6, 111, -128, 4.5), (s * 8.6, 111.2, -122.6, 4.6), (s * 9.6, 111.4, -117, 4.4), (s * 10.6, 111.8, -111.6, 4)], ivory, w=3.2),
        teeth(m, "jaw", [(s * 2.2, 107.4, -139, 4), (s * 4.2, 107, -135.4, 7), (s * 5.4, 107, -130, 4), (s * 6.4, 107, -124.6, 4), (s * 7.6, 107, -119, 4), (s * 8.6, 107, -113.4, 4)], ivory, False, 2.9),
        [m.tuft("head", (s * 15, y, z), (s * .75, u, 1), ln, 9, fluff, (0, .05, 0)) for y, z, ln, u in ((121, -98, 20, .1), (114, -98, 19, -.2), (108, -98, 16, -.5))],
        # human-like arms and hands
        limb(m, n + "_front_leg", [(s * 28, 106, -52), (s * 45, 92, -50), (s * 51, 62, -42), (s * 48, 36, -54), (s * 46, 15, -66)], [(36, 42), (31, 36), (20, 24), (17, 19), (12, 13)], arm, 11, 3, n + "_front_low", .5),
        paw(m, n + "_front_low", (s * 46, 14, -66), 17, arm, ivory, 4, 17, .42, 7),
        m.cone(n + "_front_low", [(s * 38, 8, -68), (s * 31, 6, -76), (s * 28, 2, -84)], 7, arm, 6, 2, mid=1.4, w1=.4),
        m.tuft(n + "_front_low", (s * 51, 66, -36), (s * .3, .1, 1), 19, 11, fluff),
        limb(m, n + "_rear_leg", [(s * 18, 96, 66), (s * 32, 78, 54), (s * 38, 52, 44), (s * 36, 32, 74), (s * 35, 14, 84)], [(36, 46), (34, 44), (21, 24), (13, 15), (12, 13)], arm, 11, 3, n + "_rear_low", .5),
        paw(m, n + "_rear_low", (s * 35, 13, 82), 16, arm, ivory, 4, 15, .34, 6),
        m.tuft(n + "_rear_low", (s * 36, 36, 78), (s * .1, .5, 1), 15, 10, fluff)))
    def tl(c):
        return over(coat(c), rgb("#FFC878"), .55 * step(np.clip((c.v - .8) * 5, 0, 1), 4))
    for k in range(9):
        p = fan(k, 9, (0, 94, 92), 240 - 16 * abs(k - 4) / 4, 44, 2, 34, .9)
        P = tail(m, "t%d_" % k, p, [11, 25, 31, 27, 2], tl, 4, 9, 4)
    return m


def matatabi():
    m = Beast(1.9, 2)
    B = ["#0E2C8C", "#1650C8", "#2A7CEC", "#55A8FA", "#9AD4FF"]
    def flames(c):
        """Blue fire with black tongues and hooks running through it."""
        w = np.stack([fbm(c.p, 24, k) for k in (1, 2, 3)], 1) - .5; q = c.p + 38 * w
        col = ramp(B, step(.42 + .3 * c.n[:, 1] + 1.0 * (fbm(c.p, 12, 5) - .5), 9))
        r = noise(q * [1, 1, .62], 13, 7); return over(col, rgb("#05060E"), np.abs(r - .5) < .05 + .06 * noise(c.p, 26, 9) - .05 * (c.n[:, 1] < -.6) - .045 * (c.p[:, 2] < -100))
    blaze = lambda c: ramp(["#08102E", "#1648C0", "#3F98F6", "#A8E0FF"], step(1 - c.v * .9 + .25 * (noise(c.p, 4) - .5), 6))
    ink, ivory, gum = flat("#070810"), flat("#F4F4F0"), flat("#D8657A")
    base(m, (0, 88, 40), (0, 108, -84), (0, 90, 92), (0, 104, -104), left_front_leg=(26, 96, -44), right_front_leg=(-26, 96, -44), left_rear_leg=(24, 88, 62), right_rear_leg=(-24, 88, 62))
    m.loft("body", [(0, 88, 98), (0, 90, 76), (0, 90, 40), (0, 91, 4), (0, 96, -34), (0, 100, -62), (0, 104, -78)], [(26, 28), (48, 52), (43, 46), (47, 52), (58, 62), (52, 54), (38, 38)], flames, 16, 4)
    m.loft("body", [(0, 100, -64), (0, 108, -82), (0, 113, -96)], [(42, 46), (38, 40), (34, 34)], flames, 14, 3)
    for k in range(13): m.tuft("body", ((-1) ** k * 5, 111 - .35 * abs(k - 3) ** 1.5, -64 + k * 12.5), ((-1) ** k * .12, .62, 1), 34 + 7 * (k % 3), 19, blaze, (0, .22, 0))
    m.loft("head", [(0, 113, -84), (0, 117, -96), (0, 116, -110), (0, 111, -122), (0, 108.6, -131)], [(32, 30), (42, 35), (37, 29), (24, 18), (15, 11)], flames, 16, 4)
    m.loft("jaw", [(0, 101, -94), (0, 99, -108), (0, 100, -122), (0, 101.6, -128)], [(32, 12), (25, 9), (16, 6.5), (10, 4.5)], flames, 12, 3)
    m.loft("head", [(0, 106, -98), (0, 104.6, -114), (0, 104.8, -127)], [(29, 5), (20, 4), (11, 2.5)], gum, 8, 2); m.loft("jaw", [(0, 103, -100), (0, 102.6, -112), (0, 103, -124)], [(27, 5), (19, 3.4), (10, 2)], gum, 8, 2)
    m.loft("jaw", [(0, 105, -100), (0, 105, -112), (0, 104.6, -121)], [(13, 3.4), (11, 2.8), (6, 1.6)], flat("#F08A9A"), 8, 2)
    m.ball("head", (0, 111.4, -131.4), (7, 4.6, 4), flat("#3A2230"), 7, 4)
    mirror(lambda s, n: (
        m.stick("head", (s * 8, 115, -104), (s * .55, .28, -1), 14, 9, almond("#38E07A" if s < 0 else "#FFD23C", tilt=.40 * s), d=5),
        m.cone("head", [(s * 6, 118, -121.4), (s * 12, 122.6, -116), (s * 20, 127.4, -107)], (4.4, 3), ink, 6, 2, mid=1),
        m.cone("head", [(s * 13, 127, -99), (s * 18, 139, -97), (s * 23, 152, -92)], (15, 8), flames, 7, 3, mid=1), m.cone("head", [(s * 13, 126.6, -102), (s * 17.6, 137, -100), (s * 21.8, 147, -95.6)], (9, 4), ink, 6, 3, mid=1),
        teeth(m, "head", [(s * 2.4, 105.4, -129, 4), (s * 6, 105.4, -126, 10), (s * 8, 105.6, -120, 4.6), (s * 9.6, 105.8, -114, 4.6), (s * 11.4, 106, -107.6, 4.2)], ivory, w=3.3),
        teeth(m, "jaw", [(s * 2, 102.6, -126, 3.6), (s * 4.8, 102, -122.6, 8), (s * 7, 102, -116.6, 4.2), (s * 9, 102, -110.6, 4.2), (s * 10.6, 102, -104.6, 4)], ivory, False, 3.0),
        [m.tuft("head", (s * 17, y, z), (s * .9, u, .8), ln, 11, blaze, (0, .1, 0)) for y, z, ln, u in ((121, -98, 20, .35), (113, -97, 23, 0), (105, -97, 19, -.35))],
        [m.tuft("body", (s * x, y, z), (s * .8, .35, 1), ln, 11, blaze, (0, .35, 0)) for x, y, z, ln in ((24, 102, -50, 24), (22, 98, -10, 19), (20, 98, 34, 19), (22, 98, 74, 22))],
        limb(m, n + "_front_leg", [(s * 20, 100, -46), (s * 28, 82, -46), (s * 30, 52, -36), (s * 29, 28, -42), (s * 29, 12, -48)], [(32, 38), (28, 34), (19, 22), (16, 17), (15, 15)], flames, 11, 3, n + "_front_low", .5),
        paw(m, n + "_front_low", (s * 29, 12, -48), 18, flames, ivory, 4, 10, .30, 6),
        m.tuft(n + "_front_low", (s * 30, 50, -28), (s * .3, .5, 1), 19, 11, blaze, (0, .3, 0)), m.tuft(n + "_front_low", (s * 34, 24, -38), (s * .6, .5, .8), 14, 8, blaze, (0, .3, 0)),
        limb(m, n + "_rear_leg", [(s * 18, 94, 66), (s * 28, 76, 56), (s * 31, 50, 46), (s * 30, 32, 72), (s * 30, 14, 80)], [(34, 46), (32, 44), (20, 24), (14, 16), (13, 14)], flames, 11, 3, n + "_rear_low", .5),
        paw(m, n + "_rear_low", (s * 30, 13, 78), 17, flames, ivory, 4, 10, .30, 6),
        m.tuft(n + "_rear_leg", (s * 34, 64, 62), (s * .4, .5, 1), 20, 13, blaze, (0, .3, 0)), m.tuft(n + "_rear_low", (s * 31, 34, 78), (s * .2, .6, 1), 15, 9, blaze, (0, .3, 0))))
    for k, s in enumerate((-1, 1)):
        p = [(s * 7, 92, 92), (s * 26, 96, 134), (s * 34, 128, 186), (s * 50, 134, 250), (s * 44, 158, 306)]
        P = tail(m, "t%d_" % k, p, [15, 27, 31, 26, 3], flames, 5, 11, 5)
        for i in range(2, len(P) - 4, 2):
            t = unit(P[i + 1] - P[i - 1]); a = i * 2.2; o = np.array([math.cos(a), math.sin(a), 0])
            m.tuft("t%d_%d" % (k, min(4, int(i / (len(P) - 1) * 5))), P[i] + o * 9, o * .8 + t, 19, 11, blaze, (0, .25, 0))
    return m


def kokuo():
    m = Beast(1.7, 5)
    def hide(c):
        t = .60 + .36 * c.n[:, 1] + .20 * (fbm(c.p, 30, 1) - .5); col = ramp(["#6E88A8", "#9DB2CC", "#C9D6E8", "#EEF2FA", "#FFFFFF"], step(t, 11))
        back = (c.n[:, 1] > .35) & (np.abs(c.p[:, 0]) < 22) & (c.p[:, 2] > -50) & (noise(c.p * [.45, .2, 1.5], 8, 4) > .70)
        return over(col, rgb("#A9BCD6"), back * .9)
    tan = lambda c: ramp(["#8E5E3C", "#C08A5C", "#E8BC8C"], step(.5 + .3 * c.n[:, 1] + .4 * (noise(c.p, 4) - .5), 6))
    horn_ = lambda c: over(hide(c), tan(c), (c.v + .12 * (noise(c.p, 3) - .5) > .56) * 1.)
    base(m, (0, 90, 40), (0, 104, -92), (0, 96, 92), (0, 96, -112), left_front_leg=(20, 90, -38), right_front_leg=(-20, 90, -38), left_rear_leg=(18, 90, 62), right_rear_leg=(-18, 90, 62))
    m.loft("body", [(0, 96, 100), (0, 96, 78), (0, 92, 42), (0, 92, 4), (0, 98, -32), (0, 104, -56), (0, 107, -78), (0, 107, -96)], [(22, 24), (42, 46), (38, 42), (45, 52), (48, 60), (36, 48), (27, 34), (24, 27)], hide, 16, 4)
    # dolphin's head: smooth, long, a gentle smile
    m.loft("head", [(0, 106, -86), (0, 107, -100), (0, 104, -116), (0, 98, -132), (0, 93.6, -146), (0, 92, -154)], [(26, 28), (32, 31), (28, 27), (19, 19), (13, 12.5), (8, 7)], hide, 16, 4)
    m.loft("jaw", [(0, 93, -104), (0, 90, -120), (0, 88.4, -136), (0, 88.6, -148)], [(22, 9), (17, 7.5), (12, 5.6), (7, 3.6)], hide, 12, 3)
    seam = flat("#6A7E9C"); m.loft("head", [(0, 94, -106), (0, 91.4, -128), (0, 90, -149)], [(24.5, 1.6), (17, 1.4), (8.4, 1)], seam, 8, 3)
    mirror(lambda s, n: (
        m.stick("head", (s * 4, 104, -112), (s, .12, -.25), 15, 11, almond("#3E8AD8", "#0A1C3C", "#F2F6FC", vertical=False, tilt=.18 * s), d=5),
        m.cone("head", [(s * 14.2, 111, -119), (s * 16.6, 112.6, -111), (s * 15.4, 108, -103)], 1.7, flat("#D0283A"), 5, 3, mid=1, w1=.3), m.cone("head", [(s * 14.0, 103, -118), (s * 16.0, 100.6, -111), (s * 15.6, 103, -104)], 1.5, flat("#D0283A"), 5, 3, mid=1, w1=.3),
        m.cone("head", [(s * 8, 119, -100), (s * 14, 136, -98), (s * 19, 152, -88), (s * 21, 166, -73)], (10, 10), horn_, 9, 4, mid=1.3), m.cone("head", [(s * 8, 117, -112), (s * 12, 128, -114), (s * 14.4, 138, -110)], (7.6, 7.6), horn_, 8, 3, mid=1.3),
        m.ball("head", (s * 4, 97.6, -151.4), (1.6, 1, 2), seam, 5, 3),
        limb(m, n + "_front_leg", [(s * 15, 96, -38), (s * 21, 78, -40), (s * 22, 52, -34), (s * 21, 28, -42), (s * 21, 9, -46)], [(24, 34), (20, 28), (13, 15), (9.5, 11), (11, 13)], hide, 10, 3, n + "_front_low", .5),
        limb(m, n + "_rear_leg", [(s * 13, 98, 64), (s * 20, 80, 58), (s * 23, 54, 48), (s * 21, 32, 72), (s * 21, 9, 68)], [(26, 42), (24, 38), (14, 17), (9.5, 11.5), (11, 13)], hide, 10, 3, n + "_rear_low", .5),
        [m.loft(b, [(s * 21, 10, z), (s * 21, 5, z - 4)], [(12.6, 15), (17, 21)], tan, 9, 2, up=(0, 0, 1)) for b, z in ((n + "_front_low", -46), (n + "_rear_low", 68))]))
    def tl(c): return over(hide(c), ramp(["#8FA8C8", "#3A5C88", "#14304E"], c.v), step(np.clip((c.v - .55) * 2.4, 0, 1), 6))
    for k in range(5):
        tail(m, "t%d_" % k, fan(k, 5, (0, 98, 92), 226 - 10 * abs(k - 2), 32, -6, 20, .9), [(10, 10), (21, 17), (25, 19), (20, 14), (2, 2)], tl, 4, 10, 4)
    return m


BEASTS = {}
def add(*fs):
    for f in fs: BEASTS[f.__name__] = f
add(kurama, matatabi, kokuo)
try:
    from bijuu_big import *  # noqa: E402,F403
    import bijuu_big; bijuu_big.register(BEASTS)
except ImportError as e:
    if "bijuu_big" not in str(e): raise


def small(tex):
    """At most 255 colours: a quarter of the file, no visible loss on cel-shaded skins."""
    a = tex.getchannel("A"); q = tex.convert("RGB").quantize(250, Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE).convert("RGB"); q.putalpha(a.point(lambda v: 255 if v > 100 else 0))
    return q


if __name__ == "__main__":
    out = os.path.join(HERE, "preview"); os.makedirs(out, exist_ok=True)
    for name in [a for a in sys.argv[1:] if not a.startswith("--")] or list(BEASTS):
        m = BEASTS[name](); bones, tex = m.finish(2048, .25); an = bijuu_anim.clips(name, [b["name"] for b in bones])
        print(name, "cubes", len(m.plates), "rows", m.rows, "size", *bounds(bones), flush=True)
        if "--install" in sys.argv:
            h = 1024 if m.rows <= 1024 else 2048; tex = small(tex.crop((0, 0, 2048, h)))
            write(bones, tex, "geo/bijuu/%s.geo.json" % name, "textures/entity/bijuu/%s.png" % name, (96, 96) if name == "juubi" else (48, 40))
            json.dump({"format_version": "1.8.0", "animations": an}, open(os.path.join(RES, "animations/bijuu/%s.animation.json" % name), "w"), separators=(",", ":"))
            continue
        sheet(bones, tex, ((28, 8), (90, 4), (215, 22), (0, 4)), (620, 520)).save(os.path.join(out, name + ".png"))
