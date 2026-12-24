"""Momoshiki's stone hounds and fire pheasant, Urashiki's Ryugu serpent, after the frames on Narutopedia (Inukaitakerunomikoto,
Pheasant Hunter, Amenosubaruboshinomikoto: Ryugu).  python otsutsuki.py [--install]"""
import json, math, os, sys
import numpy as np
from beastkit import *


def lines(p, scale, seed, w=.035):
    """Thin drawn creases: where a noise crosses its middle."""
    return np.clip(1 - np.abs(fbm(p, scale, seed, 2) - .5) / w, 0, 1)


def hound():
    m = Beast(7, 1)
    def hide(c):
        t = .62 + .30 * c.n[:, 1] + .25 * (noise(c.p, 5, 1) - .5)
        col = ramp(["#6B5A62", "#94848A", "#B9ACAC", "#D3C9C6"], np.floor(t * 9) / 9)                       # cel steps like the drawing
        return over(col, rgb("#3C2E38"), .75 * lines(c.p * [1.6, 1, .45], 7, 3, .018))
    maw = lambda c: ramp(["#120A14", "#2E1C34", "#4A2E50"], c.v * .8 + .2 * noise(c.p, 2))
    fang, dark = flat("#E9E0DC"), flat("#1B1018")
    mist = lambda c: np.concatenate([ramp(["#C9A8C8", "#E6CCE4", "#FAF0FA"], fbm(c.p, 3, 2)), np.full((len(c.p), 1), 225.)], 1)
    m.bone("root", None, (0, 0, 0)); m.bone("fx", "root", (0, 9, 0))
    path = [(0, 13, 1), (0, 15.4, 7), (0, 15.6, 14), (0, 12.6, 21), (0, 7, 27), (0, 0, 31), (0, -6, 33)]
    m.chain("n", "fx", path[:6]); m.bone("head", "fx", (0, 13, 1)); m.bone("jaw", "head", (0, 10.6, -1))
    m.loft(lambda v: "n%d" % min(5, int(v * 6)), path, [(6.4, 6.6), (7.4, 7.8), (8, 8.4), (8.6, 9), (9.4, 9.6), (10, 10), (10, 10)], hide, 12, 4)
    # the face of the drawing: a blunt square muzzle, brows swept up into horns, sunken eyes, a mouth torn wide open
    m.loft("head", [(0, 13, 4), (0, 14.2, 0), (0, 14.4, -3.4), (0, 13.2, -6.6), (0, 12.7, -8.2)], [(6.6, 6.6), (9.4, 7.0), (8.6, 5.4), (6.2, 3.8), (5.2, 2.8)], hide, 12, 4)
    m.loft("jaw", [(0, 9.6, 1.4), (0, 9.2, -2.4), (0, 9.1, -5.6), (0, 9.3, -7.6)], [(7, 3.4), (6.6, 2.4), (5.6, 1.9), (4.4, 1.5)], hide, 12, 3)
    m.ball("head", (0, 10.6, -.4), (7.4, 8.4, 5), maw, 10, 6)                                                              # the black throat
    m.loft("head", [(0, 12.2, 0), (0, 11.9, -4), (0, 11.9, -7.4)], [(7, 2), (6, 1.4), (4.4, .8)], maw, 8, 2)
    m.loft("jaw", [(0, 10.6, .4), (0, 10.0, -3), (0, 10.0, -6.8)], [(6.2, 1.8), (5.4, 1.2), (3.8, .7)], maw, 8, 2)
    for s in (-1, 1):
        m.loft("head", [(s * 3.5, 12.6, 1), (s * 3.7, 9.8, .2), (s * 3.2, 7.4, -.8)], [(1.6, 5), (1.3, 3.8), (1, 2.4)], hide, 8, 3)    # the skin of the cheek stretched to the jaw
        m.ball("head", (s * 1.5, 13.5, -7.7), (2.5, 2.0, 2.4), hide, 8, 5)
        m.decal("head", (s * 1.5, 13.4, -9.0), (1, 0, 0), (0, 1, 0), .9, .45, dark)
        m.ball("head", (s * 2.55, 14.9, -5.5), (3.0, 1.7, 2.2), dark, 8, 5); m.ball("head", (s * 2.5, 14.9, -6.35), (1.0, .8, .7), flat("#B08AC0"), 6, 4)
        m.cone("head", [(s * .6, 15.3, -7.0), (s * 2.7, 16.5, -6.2), (s * 4.8, 17.6, -3.6), (s * 6.0, 20.4, -1.0)], (2.6, 1.9), hide, 6, 3, mid=1)    # brow running up into an ear
        m.cone("head", [(s * 3.4, 14.4, -5.6), (s * 4.0, 12.8, -5.0), (s * 4.0, 11.4, -4)], (1.0, .7), dark, 4, 2)
        for y, z, ln, up in ((14.4, -1, 6, .55), (12.2, -.8, 5, .12), (10.0, -.8, 3.6, -.25)):
            m.cone("head", [(s * 3.4, y, z), (s * (3.8 + ln * .5), y + up * ln * .4, z + .6), (s * (3.6 + ln * .85), y + up * ln, z + 1.8)], (1.6, 3.2), hide, 5, 3, mid=.85)
        for x, z, ln in ((2.0, -7.6, 2.8), (2.75, -5.4, 1.2), (3.1, -3.4, 1.1)):
            m.cone("head", [(s * x, 12.2, z), (s * x, 12.2 - ln * .6, z), (s * x * .96, 12.2 - ln, z + .25)], 1.25, fang, 5, 1)
        for x, z, ln in ((1.75, -7.0, 2.5), (2.4, -4.8, 1.1), (2.8, -2.8, .9)):
            m.cone("jaw", [(s * x, 9.6, z), (s * x, 9.6 + ln * .6, z), (s * x, 9.6 + ln, z + .2)], 1.1, fang, 5, 1)
    def puff(k):                                                                                                           # curling billows, drawn flat like the anime's
        def f(c):
            q = np.stack([c.u * 9 + k * 13, c.v * 9, c.u * 0 + k], 1); x = np.abs(c.u - .5 + .12 * np.sin(c.v * 7 + k)) * 2
            body_ = 1.05 - x ** 2 * 1.25 - c.v ** 2 * .95 + 1.5 * (fbm(q, 2.6, 4) - .5); rim_ = np.clip((body_ - .30) * 4, 0, 1)
            return np.concatenate([over(ramp(["#D8BAD6", "#F0DDF0"], fbm(q, 2, 8)), rgb("#FFF8FF"), 1 - rim_), np.where(body_ > .30, 215., 0)[:, None]], 1)
        return f
    for k in range(12):
        a = k * 2 * math.pi / 12 + .2; r = 5.6 + 1.8 * (k % 2); o = np.array([math.cos(a), 0, math.sin(a)])
        m.decal("n5", np.array([0, 4.5 + 1.5 * (k % 3), 29]) + o * r, (-o[2], 0, o[0]), o * .45 + (0, 1, 0), 9, 13 + 2 * (k % 3), puff(k), d=7)
    L, N = 1.0, 12
    an = {"n%d" % i: {"rotation": wave(L, N, lambda t, i=i: [3 * math.cos(t - i * .7), 5.5 * math.sin(t - i * .8), 0])} for i in range(1, 6)}
    an["fx"] = {"position": wave(L, N, lambda t: [0, .8 * math.sin(t), 0])}
    an["head"] = {"rotation": wave(L, N, lambda t: [4 * math.sin(t + .5), 5 * math.sin(t), 3 * math.sin(t + 1)])}
    an["jaw"] = {"rotation": wave(L, N, lambda t: [34 + 12 * math.sin(2 * t), 0, 0])}
    return m, L, an


def pheasant():
    m = Beast(6, 2)
    F = ["#B81E04", "#E33A08", "#FF5A12", "#FF7F24", "#FFA63C", "#FFD873"]
    def body(c):
        belly = np.clip(-c.n[:, 1] * .6 - c.n[:, 2] * .4 + .35, 0, 1)
        t = .46 + .50 * belly + .22 * (fbm(c.p, 4, 1) - .5)
        fea = ((np.floor(c.p[:, 2] / 1.5) % 2) * 1.2 + c.p[:, 0]) % 2.4 - 1.2; row = (c.p[:, 2] / 1.5) % 1
        return over(ramp(F, np.floor(t * 10) / 10), rgb("#C62A06"), .5 * (row > .78 - .3 * np.abs(fea)) * (row < .95 - .3 * np.abs(fea)))
    def quill(c):
        t = .62 - .42 * c.v + .16 * (noise(c.p, 1.6, 2) - .5)
        return ramp(F, np.floor(t * 9) / 9)
    rim = lambda c: ramp(["#8E1402", "#C62404", "#EE4408"], .5 + .6 * (noise(c.p, 2) - .5))
    glint, dark, claw = flat("#FFF3B0"), flat("#6A0E02"), flat("#D9563A")
    m.bone("root", None, (0, 0, 0)); m.bone("fx", "root", (0, 11, 0)); m.bone("neck", "fx", (0, 13, -5)); m.bone("head", "neck", (0, 16.6, -9)); m.bone("tail", "fx", (0, 11, 8))
    m.loft("fx", [(0, 11.6, -7), (0, 11.2, -3.4), (0, 10.6, 1.4), (0, 11, 6), (0, 11.8, 10)], [(5, 5.4), (8, 8.6), (8.2, 8.8), (5.4, 5.2), (2.8, 2.4)], body, 14, 4)
    m.loft("neck", [(0, 12.6, -4), (0, 14.8, -7), (0, 16.8, -9.4)], [(6, 6.4), (4.6, 4.8), (3.6, 3.8)], body, 12, 3)
    m.ball("head", (0, 17.2, -10.4), (4.4, 4.2, 5.2), body, 12, 7)
    m.cone("head", [(0, 17.4, -12.4), (0, 17.2, -14.4), (0, 15.6, -16.2)], (2.0, 1.9), flat("#FFC45A"), 6, 3, mid=1)
    m.cone("head", [(0, 18.4, -11.6), (0, 21, -10.4), (0, 24.4, -8.2)], (1.7, 3.2), rim, 5, 3, mid=1)                       # the pointed crest
    m.cone("head", [(0, 18.6, -9.4), (0, 20.6, -7), (0, 22.6, -3.6)], (1.5, 2.4), rim, 5, 3, mid=1)
    for s in (-1, 1):
        m.ball("head", (s * 1.95, 17.7, -11.4), (.7, 1.1, 1.5), glint, 6, 4); m.ball("head", (s * 2.2, 17.7, -11.6), (.5, .6, .6), dark, 5, 3)
        m.tuft("head", (s * 1.6, 16.6, -9), (s * .6, -.1, 1), 4.6, 2.4, body)
        for k in range(5):                                                                                                 # the neck's ragged collar
            a = -.9 + k * .62
            m.tuft("neck", (s * 2.6 * math.cos(a), 13.6 + 2.8 * math.sin(a), -6), (s * .75 * math.cos(a), .5 * math.sin(a) - .25, .75), 5.2, 2.6, body)
        for x, y, z in ((2.8, 9, -3.6), (2.4, 8, 0)):
            m.ball("fx", (s * x, y, z), (.5, 1.0, 2.6), glint, 5, 3)                                                        # hot streaks on the breast
        m.loft("fx", [(s * 2.2, 8.6, 1), (s * 3, 6, 1.6), (s * 3.1, 4, .6)], [(3.4, 3.8), (2.6, 2.8), (1.5, 1.5)], body, 9, 3)      # thighs, talons open
        m.loft("fx", [(s * 3.1, 4.2, .6), (s * 3.1, 2.4, -.8)], [1.3, 1.2], claw, 7, 2)
        for dx, dz in ((-1.2, -2.6), (0, -3.2), (1.2, -2.6), (0, 2)):
            m.loft("fx", [(s * 3.1, 2.4, -.8), (s * 3.1 + dx * .7, 1.7, -.8 + dz * .55), (s * 3.1 + dx, .7, -.8 + dz)], [1.1, .95, .7], claw, 6, 2)
            m.cone("fx", [(s * 3.1 + dx, .8, -.8 + dz), (s * 3.1 + dx * 1.15, 0, -.8 + dz * 1.2), (s * 3.1 + dx * 1.15, -.9, -.8 + dz * 1.16)], .7, flat("#F4E2DC"), 5, 1)
    an = {}; L, N = 1.0, 12
    J = [(2.6, 13.4, -2.8), (10.5, 15.4, -4.2), (18.5, 20.2, -3.4), (23.6, 28.6, -1.6), (25.6, 38, .8)]                       # raised in a great U
    for s, n in ((-1, "r"), (1, "l")):
        P = [np.array([s * x, y, z]) for x, y, z in J]
        for i in range(4): m.bone("w%s%d" % (n, i), "w%s%d" % (n, i - 1) if i else "fx", P[i])
        m.loft(lambda v: "w%s%d" % (n, min(3, int(v * 4))), P, [(4.2, 5.4), (3.6, 4.6), (3.0, 3.8), (2.4, 3), (1, 1.2)], body, 9, 4, up=(0, 0, 1))
        m.loft(lambda v: "w%s%d" % (n, min(3, int(v * 4))), [p + (0, .5, -1.5 + .25 * i) for i, p in enumerate(P)], [(2.6, 2.4), (2.4, 2.2), (2, 1.9), (1.6, 1.5), (.6, .6)], rim, 7, 4, up=(0, 0, 1))      # red leading edge
        S = spline(P, 8); K = len(S) - 1
        for row, (ln, wd, off, step) in enumerate(((13.5, 3.3, 0, 1), (8.4, 3.0, .45, 1), (4.6, 2.6, .85, 2))):
            for k in range(1, K + 1, step):
                f = k / K; b = "w%s%d" % (n, min(3, int(f * 3.999)))
                T = unit(S[k] - S[k - 1]); out = unit(np.cross(T, (0, 0, 1)) * s)                                            # out: the wing's underside
                d = unit(np.array([0, 0, 1.]) * (.95 - .35 * f) + T * (.12 + .75 * f) - np.array([0, .16, 0]))
                l2 = ln * (.75 + .5 * math.sin(math.pi * min(1, f * .8 + .15))) * (1.12 if k % 2 else .92)
                q = S[k] + out * -off * .6
                m.blade(b, [q, q + d * l2 * .5, q + d * l2 + T * .8], wd, T, quill, 2)
        m.cone("w%s3" % n, [P[4], P[4] + (s * .6, 5, 2), P[4] + (0, 10, 6)], (2.4, 1), quill, 5, 3)
        for i, (a, ph) in enumerate(((20, 0), (9, -.7), (8, -1.4), (8, -2.1))):
            an["w%s%d" % (n, i)] = {"rotation": wave(L, N, lambda t, a=a, ph=ph, s=s, i=i: [0, 4 * s * math.cos(t + ph), -s * (a * math.sin(t + ph) + (-6 if i == 0 else -3))])}
    for k in range(6):                                                                                                     # a broad tail of fingers, their ends torn off in fire
        x = (k - 2.5) / 2.5; ln = 27 - 5 * abs(x)
        pts = [(x * .9, 11.6, 8.4), (x * 3.4, 10.4 - .4 * abs(x), 8 + ln * .3), (x * 8.2, 8.6 - abs(x), 8 + ln * .64), (x * 13.4, 7.4 - abs(x) * 1.6, 8 + ln)]
        nm = "t%d_" % k; m.chain(nm, "tail", pts[:3])
        m.loft(lambda v: "%s%d" % (nm, min(2, int(v * 3))), pts, [(2.6, 1.5), (4.0, 1.6), (4.2, 1.3), (2.6, .9)], lambda c: ramp(F, np.floor((.50 - .30 * np.abs(c.u - .25) + .2 * (noise(c.p, 3, 4) - .5) - .12 * c.v) * 10) / 10), 7, 4)
        e, d = np.array(pts[3]), unit(np.array(pts[3]) - pts[2])
        for j in (-1, 0, 1): m.tuft(nm + "2", e + (j * .9, 0, -.6), d + (j * .35, .1 * j, 0), 4.6 - abs(j), 1.7, quill)
        for i in range(3): an["%s%d" % (nm, i)] = {"rotation": wave(L, N, lambda t, i=i, k=k: [6 * math.sin(t - i * .9 - .5), 4.5 * math.sin(t - i * .8 + k * .5), 0])}
    an["fx"] = {"position": wave(L, N, lambda t: [0, -2 * math.sin(t), 0]), "rotation": wave(L, N, lambda t: [3 * math.sin(t + 1), 0, 0])}
    an["neck"] = {"rotation": wave(L, N, lambda t: [4 * math.sin(t + .6), 0, 0])}
    return m, L, an


def serpent():
    m = Beast(5, 3)
    def sea(c):
        t = fbm(c.p, 16, 1); back = np.clip(c.n[:, 1] * .5 + .5, 0, 1)
        col = ramp(["#0B1030", "#15245A", "#1F5478", "#2F8A9C", "#5A4FA8", "#7A3E9E", "#3A2064"], .12 + .8 * t)
        col = over(col, rgb("#B06AD8"), .55 * (1 - back) * fbm(c.p, 9, 3))                                                 # violet light below
        col = over(col, rgb("#8FE6F0"), .5 * np.clip(fbm(c.p * [1, 1, .3], 5, 6) - .58, 0, 1) * 5)                         # drifting nebula
        return over(col, rgb("#FFFFFF"), (noise(c.p, .55, 9) > .93) * .9)                                                   # stars
    maw = lambda c: ramp(["#7A0438", "#D4105E", "#FF3D8E", "#FF9CCB"], .15 + .5 * c.v + .4 * fbm(c.p, 3, 2))
    fin = lambda c: over(ramp(["#46307E", "#5B62C0", "#7FC6E4", "#E8FBFF"], .15 + .7 * c.v + .25 * (noise(c.p, 2, 3) - .5)), rgb("#FF8CD0"), .4 * c.v ** 3)
    fang = flat("#F2ECFF")
    m.bone("root", None, (0, 0, 0)); m.bone("fx", "root", (0, 9, 0)); m.bone("head", "fx", (0, 9, 0)); m.bone("jaw", "head", (0, 7.4, -1))
    n, seg = 14, 7
    m.chain("b", "fx", [(0, 9, i * seg) for i in range(n)])
    # a whale-like, blunt dragon head: high brow, deep hinged jaw, all pink inside
    m.loft("head", [(0, 9.4, 4), (0, 10.4, -1), (0, 11, -7), (0, 10.4, -13), (0, 9.4, -18)], [(9.4, 9.4), (12.6, 10.4), (12, 8.6), (8.8, 6), (5, 3.2)], sea, 14, 4)
    m.loft("jaw", [(0, 6, 1), (0, 4.4, -5), (0, 4.6, -11), (0, 5.6, -16)], [(11, 5), (10, 3.8), (7.4, 2.8), (3.8, 1.6)], sea, 12, 4)
    m.loft("head", [(0, 8.2, 1), (0, 7.6, -7), (0, 8.0, -16.4)], [(10, 3), (9.4, 2.6), (4.4, 1.2)], maw, 10, 3)
    m.loft("jaw", [(0, 7, 1), (0, 5.8, -6), (0, 6.2, -14.6)], [(9.4, 3.2), (8, 2), (3.4, .9)], maw, 10, 3)
    m.loft("jaw", [(0, 7.4, 0), (0, 7.4, -5), (0, 8, -10)], [(4, 1.6), (3.6, 1.3), (1.6, .7)], flat("#FF7AB6"), 8, 3)
    for s in (-1, 1):
        m.ball("head", (s * 5.3, 12.4, -8), (1.7, 2.3, 2.7), flat("#160A26"), 8, 6); m.ball("head", (s * 5.95, 12.5, -8.5), (1.0, 1.5, 1.6), flat("#FF5AA8"), 7, 5); m.ball("head", (s * 6.4, 12.6, -8.8), (.4, .9, .5), flat("#FFFFFF"), 5, 3)
        m.cone("head", [(s * 3.4, 14.2, -12), (s * 5.6, 15.2, -7), (s * 6.2, 15.6, -1), (s * 7, 18.6, 5)], (2.2, 1.8), sea, 6, 3, mid=1)
        for k, (x, z, ln) in enumerate(((1.6, -17, 4), (2.8, -14.8, 2.6), (3.7, -12, 2.2), (4.4, -9, 2), (4.8, -6, 1.6))):
            m.cone("head", [(s * x, 8, z), (s * x, 8 - ln * .55, z + .2), (s * x * .97, 8 - ln, z + .8)], 1.1, fang, 5, 1)
            m.cone("jaw", [(s * x * .82, 6, z + 1.4), (s * x * .84, 6 + ln * .5, z + 1.5), (s * x * .8, 6 + ln * .85, z + 2)], .95, fang, 5, 1)
        for y, ln, up in ((12.6, 15, .55), (9.6, 17, .16), (6.6, 13, -.25)):                                                # great translucent-looking gill fins
            m.cone("head", [(s * 5.6, y, 0), (s * (6 + ln * .45), y + up * ln * .55, 3 + ln * .3), (s * (6 + ln * .62), y + up * ln, 5 + ln * .85)], (6, .8), fin, 5, 4, mid=.9)
        m.cone("head", [(s * 2, 9.6, -17.4), (s * 8, 10.4, -14), (s * 12, 7, -4), (s * 11, 10, 9)], .8, fin, 5, 5, mid=1)       # whiskers
    size = lambda f: 9.6 * (1 + .12 * math.sin(f * 6)) * (1 - f ** 2.4 * .9)
    pts = [(0, 9, i * seg) for i in range(n + 1)]
    m.loft(lambda v: "b%d" % min(n - 1, int(v * n)), pts, [size(i / n) for i in range(n + 1)], sea, 12, 3)
    for i in range(n):
        w = size(i / n); z = i * seg
        for k in (.8, 4.2): m.blade("b%d" % i, [(0, 8.6 + w * .42, z + k), (0, 9 + w * .78, z + k + 2.6), (0, 9 + w * .92, z + k + 6)], 4.4, (0, .3, 1), fin, 2)      # back fin
        if i % 4 == 2:
            for s in (-1, 1): m.cone("b%d" % i, [(s * w * .4, 8, z), (s * (w * .5 + 5), 7, z + 4), (s * (w * .5 + 7), 5.6, z + 11)], (4.6, .7), fin, 5, 3, mid=.9)
    for s, up in ((-1, .3), (1, .3), (0, 0)):
        m.cone("b%d" % (n - 1), [(0, 9, n * seg - 2), (s * 5, 9 + up * 8, n * seg + 6), (s * 9, 9 + up * 16, n * seg + 17)], (4.6, .8), fin, 5, 4, mid=.9)
    L, N = 1.6, 16
    an = {"b%d" % i: {"rotation": wave(L, N, lambda t, i=i: [5 * math.cos(t - i * .5), 12 * math.sin(t - i * .6), 0])} for i in range(n)}
    an["jaw"] = {"rotation": wave(L, N, lambda t: [24 + 13 * math.sin(2 * t), 0, 0])}
    an["head"] = {"rotation": wave(L, N, lambda t: [3 * math.sin(t), 6 * math.sin(t + .6), 0])}
    return m, L, an


if __name__ == "__main__":
    out = os.path.join(HERE, "preview"); os.makedirs(out, exist_ok=True)
    pick = [a for a in sys.argv[1:] if not a.startswith("--")]
    for name, f in (("ots_hound", hound), ("ots_pheasant", pheasant), ("ots_serpent", serpent)):
        if pick and name not in pick: continue
        m, L, an = f(); bones, tex = m.finish(1024, 0)
        print(name, "cubes", len(m.plates), "rows", m.rows, "size", *bounds(bones))
        sheet(bones, tex, ((25, 5), (90, 5), (205, 25), (0, 0)), anim=an, t=L * .3, lit=True).save(os.path.join(out, name + ".png"))
        if "--install" in sys.argv:
            write(bones, tex, "geo/entity/%s.geo.json" % name, "textures/entity/%s.png" % name, (12, 12))
            json.dump({"format_version": "1.8.0", "animations": {"animation.%s.active" % name: {"loop": True, "animation_length": L, "bones": an}}}, open(os.path.join(RES, "animations/entity/%s.animation.json" % name), "w"), separators=(",", ":"))
