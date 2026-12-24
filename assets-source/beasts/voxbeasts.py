"""The beasts as they stand in Blockbench: bodies from the measured skeletons in bijuu.py / bijuu_big.py, faces cut by hand.
python voxbeasts.py [names] [--install]"""
import sys
import numpy as np
from PIL import Image
import beastkit, voxkit
beastkit.Beast = voxkit.Beast
import bijuu as K
from beastkit import *
from bijuu import fur, flat, base, limb, paw, tail, fan, mirror, almond
K.grow = lambda m, b, c, k: m.grow(b, c, k)


def headbox(bones):
    lo, hi = bounds([dict(b, cubes=b["cubes"] if b["name"] in ("head", "jaw") else []) for b in bones]); return ((lo + hi) / 2, float((hi - lo).max()) * 1.35)


class At:
    """Boxes laid out round a joint, in units of k: at(x, y, z) is measured from the joint."""
    def __init__(s, m, bone, o, k=1.0): s.m, s.bone, s.o, s.k = m, bone, np.array(o, float), k
    def __call__(s, c, size, paint, rot=(0, 0, 0), bone=None):
        c = s.o + np.array(c, float) * s.k; M = beastkit.rotm(*rot); size = np.array(size, float) * s.k
        return s.m.solid(bone or s.bone, c, M, size, paint, (c - M[:, 2] * size[2] / 2, c + M[:, 2] * size[2] / 2, 0, 1, M[:, 0], M[:, 1]))
    def spike(s, p, d, ln, w, paint, n=3, flat_=.6, bone=None):
        """A lock of fur, a tooth, a claw: n boxes, each smaller."""
        p, d = np.array(p, float), unit(d); Y = np.array([0, 1., 0]) if abs(d[1]) < .9 else np.array([0, 0, 1.]); Y = unit(Y - d * Y.dot(d)); X = np.cross(Y, d); M = np.stack([X, Y, d], 1)
        for i in range(n):
            f = 1 - i / n * .92; a = s.o + (p + d * ln * i / n) * s.k; b = s.o + (p + d * ln * (i + 1) / n) * s.k
            s.m.solid(bone or s.bone, (a + b) / 2 - d * .2, M, (w * f * s.k, w * flat_ * f * s.k, ln / n * s.k + .4), paint, (a, b, i / n, (i + 1) / n, X, Y))


def eye(m, bone, c, right, up, w, h, paint): m.decal(bone, c, right, up, w, h, paint)


def kurama():
    m = voxkit.Beast(1.5, 9)
    O = ["#7A2C06", "#B24A0A", "#DC6A10", "#F0841A", "#FA9C30", "#FFBC60"]
    coat = fur(O, 1, (.7, .7, .12), .46, .20, .52, 5, 7); arm = fur(O, 2, (.7, .12, .7), .46, .20, .50, 5, 7); fluff = fur(O, 4, (.6, .6, .2), .4, .25, .66, 5, 7)
    ink, ivory, gum, inner = flat("#1B1110"), flat("#F6EEDC"), flat("#7E2222"), flat("#2A1613")
    base(m, (0, 92, 40), (0, 112, -84), (0, 92, 88), (0, 108, -106), left_front_leg=(33, 102, -50), right_front_leg=(-33, 102, -50), left_rear_leg=(24, 88, 62), right_rear_leg=(-24, 88, 62))
    m.loft("body", [(0, 88, 98), (0, 92, 74), (0, 96, 40), (0, 99, 6), (0, 104, -28), (0, 106, -58), (0, 110, -80)], [(28, 28), (50, 48), (42, 42), (50, 50), (70, 64), (68, 62), (46, 46)], coat, 16, 4, caps=(True, False))
    b = At(m, "body", (0, 0, 0))
    for k, (y, z, w, ln) in enumerate(((133, -70, 22, 26), (136, -52, 26, 30), (134, -30, 24, 28), (127, -8, 20, 24), (121, 14, 16, 20))):           # the mane down the back
        for s in (0, 1, -1): b.spike((s * w * .62, y - abs(s) * 7, z), (s * .30, .42 - .1 * abs(s), 1), ln * (1 - .15 * abs(s)), w * .62, fluff, 3)
    for y, z, x, ln in ((84, -66, 0, 24), (92, -82, 13, 22), (92, -82, -13, 22), (78, -48, 10, 20), (78, -48, -10, 20)): b.spike((x, y, z), (x * .02, -.9, .35), ln, 15, fluff, 3)    # chest
    # ---- the head: long fox muzzle, black round the eyes and up the ears, a grin full of teeth
    h = At(m, "head", (0, 112, -84), 1.22)
    h((0, 11, -8), (36, 27, 26), coat); h((0, 11, -8), (41, 18, 22), coat); h((0, 25, -9), (26, 5, 20), coat); h((0, 9, 8), (32, 26, 12), coat)
    h((0, 20.5, -24), (28, 8, 9), coat, (16, 0, 0)); h((0, 6, -23), (32, 13, 8), coat)
    h((0, 8.2, -34), (21, 13, 18), coat, (8, 0, 0)); h((0, 6.6, -47), (16, 9.6, 13), coat, (6, 0, 0)); h((0, 13.4, -38), (9, 5, 26), coat, (15, 0, 0))
    h((0, 9.4, -53.8), (8.4, 5.2, 4), ink); h((0, 11, -51), (6, 3, 5), ink)
    h((0, 1.4, -38), (17, 2, 26), gum)
    mirror(lambda s, n: (
        h((s * 12.4, 14.6, -26.6), (14.6, 11, 2.4), ink, (0, -s * 16, -s * 15)), h((s * 18.6, 20, -20), (8, 9, 12), ink, (0, -s * 18, -s * 20)),                # the mask, running back to the ear
        h((s * 11.6, 21.2, -29.4), (16, 4, 7), coat, (10, -s * 14, -s * 20)),                                                                                # scowling brow
        h((s * 10.8, 3.6, -41), (2.6, 5, 20), coat, (0, s * 9, 0)),                                                                                          # lifted lip
        h((s * 13, 24, -6), (15, 9, 11), coat, (0, 0, -s * 14)),
        h.spike((s * 14, 24, -4), (s * .42, 1, .30), 60, 15, coat, 5, .55), h.spike((s * 14.4, 26, -8.4), (s * .42, 1, .30), 50, 9.4, inner, 4, .25), h.spike((s * 34.6, 73, 10.6), (s * .42, 1, .30), 13, 4.6, ink, 2, .7),
        [h.spike((s * 17, y, z), (s, u, .75), ln, w, fluff, 3) for y, z, ln, u, w in ((17, -8, 19, .30, 11), (8, -10, 23, .0, 12), (0, -9, 18, -.35, 11), (14, 6, 18, .12, 11), (3, 7, 20, -.15, 12))],
        [h.spike((s * x, 2.6, z), (0, -1, 0), ln, w, ivory, 2, 1) for x, z, ln, w in ((2.6, -52.4, 4, 3), (6.4, -51, 8.4, 3.6), (7.8, -46, 4.4, 3), (8.8, -41, 5, 3.2), (9.6, -36, 4.6, 3.2), (10.2, -31, 4.4, 3))]))
    j = At(m, "jaw", (0, 112, -84), 1.22)
    j((0, -4.6, -20), (30, 8, 14), coat); j((0, -4.8, -33), (19, 5.6, 17), coat); j((0, -4.4, -45), (13, 4.6, 10), coat); j((0, -1.6, -34), (15, 1.6, 24), gum); j((0, -.6, -33), (8, 1.6, 18), flat("#C4525A"), (-3, 0, 0))
    mirror(lambda s, n: ([j.spike((s * x, -2.4, z), (0, 1, 0), ln, w, ivory, 2, 1) for x, z, ln, w in ((2, -48.6, 3.6, 2.6), (5, -47.4, 6.4, 3.2), (6.6, -42.4, 4, 2.8), (8, -37.6, 4.2, 3), (8.8, -32.8, 4, 3))], j.spike((s * 12, -6, -18), (s * .8, -.5, .7), 16, 9, fluff, 3)))
    j.spike((0, -7, -28), (0, -.6, .8), 15, 12, fluff, 3)
    e = almond("#E8201A", tilt=.0)
    for s in (1, -1):
        c = np.array([0, 112, -84]) + np.array([s * 11.4, 15, -28.9]) * 1.22; M = beastkit.rotm(0, -s * 16, -s * 15); m.decal("head", c, -M[:, 0], M[:, 1], 14.6, 8.6, e)
    # ---- arms like a man's, legs like a fox's
    mirror(lambda s, n: (
        limb(m, n + "_front_leg", [(s * 30, 106, -52), (s * 46, 90, -50), (s * 51, 62, -42), (s * 48, 36, -54), (s * 46, 15, -66)], [(38, 44), (33, 37), (23, 26), (20, 22), (15, 15)], arm, 11, 3, n + "_front_low", .5),
        paw(m, n + "_front_low", (s * 46, 14, -66), 19, arm, ivory, 4, 17, .42, 8),
        b.spike((s * 51, 68, -36), (s * .3, -.1, 1), 20, 14, fluff, 3, bone=n + "_front_low"), [b.spike((s * 47, y, z), (s * .8, -.55, .5), 20, 16, fluff, 3, bone=n + "_front_leg") for y, z in ((118, -52), (106, -40))],
        limb(m, n + "_rear_leg", [(s * 20, 96, 66), (s * 32, 78, 54), (s * 38, 52, 44), (s * 36, 32, 74), (s * 35, 14, 84)], [(34, 46), (32, 40), (21, 24), (15, 17), (14, 15)], arm, 11, 3, n + "_rear_low", .5),
        paw(m, n + "_rear_low", (s * 35, 13, 82), 18, arm, ivory, 4, 15, .34, 7),
        b.spike((s * 36, 36, 78), (s * .1, .5, 1), 17, 12, fluff, 3, bone=n + "_rear_low")))
    tl = lambda c: over(coat(c), rgb("#FFD08A"), .7 * (c.v > .86 + .05 * np.sin(c.u * 40)))
    for k in range(9): tail(m, "t%d_" % k, fan(k, 9, (0, 94, 92), 240 - 16 * abs(k - 4) / 4, 44, 2, 34, .9), [12, 25, 33, 27, 3], tl, 4, 9, 4)
    return m


def picture(back, f, edge="#120805", lid=.15):
    """An eye as a small picture: back colour, f(x, y, r) -> [(colour, where)], a slanted lid on top."""
    def p(c):
        x, y = c.u * 2 - 1, c.v * 2 - 1; col = np.broadcast_to(rgb(back), (len(x), 3)).copy(); r = np.hypot(x, y)
        for q, w in f(x, y, r): col = over(col, rgb(q), w * 1.)
        return over(col, rgb(edge), ((np.abs(x) > .88) | (y > 1 - lid) | (y < -.86)) * 1.)
    return p


def rehead(m, k):
    """Drops the measured head and gives (head, jaw) to cut a new one from, with the coat it wore."""
    coat = next(p["paint"] for p in m.solids if p["bone"] == "head"); m.solids = [p for p in m.solids if p["bone"] not in ("head", "jaw")]; o = m.by["head"]["pivot"]
    return At(m, "head", o, k), At(m, "jaw", o, k), coat


def look(h, s, c, turn, roll, w, ht, paint):
    """An eye plate on side s, turned outwards and slanted; drawn mirrored on the other side."""
    M = beastkit.rotm(0, -s * turn, -s * roll); q = paint if s > 0 else (lambda c_: paint(voxkit.Ctx(c_.p, c_.n, 1 - c_.u, c_.v)))
    h.m.decal(h.bone, h.o + np.array([s * c[0], c[1], c[2]]) * h.k, -M[:, 0], M[:, 1], w * h.k, ht * h.k, q)


def curve(h, pts, w, paint, **k): h.m.cone(h.bone, [h.o + np.array(p, float) * h.k for p in pts], w * h.k, paint, **dict(dict(mid=1.3), **k))


ink, ivory = flat("#171012"), flat("#F2EAD6")
bone_ = lambda c: ramp(["#7A5A36", "#B08A56", "#D8B47C", "#F0D8A8"], np.floor(np.clip(.45 + .3 * c.n[:, 1] + .3 * (noise(c.p * [1, .4, .4], 3, 2) - .5) + .1 * c.v, 0, .999) * 7) / 7)


def shukaku():
    m = K.BEASTS["shukaku"](); h, j, sand = rehead(m, 1.42); navy = flat("#24366E")
    h((0, 8, -10), (56, 36, 34), sand); h((0, 7, -10), (63, 25, 30), sand); h((0, 27, -10), (42, 6, 26), sand)
    h((0, 11, -33), (17, 9, 18), sand, (14, 0, 0)); h((0, 2, -33), (35, 13, 16), sand); h((0, 1, -39), (25, 10, 9), sand); h((0, 8.4, -42.6), (12, 7, 5), ink); h((0, -4.6, -29), (52, 7, 18), sand)
    h((0, -10, -27), (47, 6, 18), ink)
    j((0, -20, -24), (52, 8, 24), sand); j((0, -24, -26), (34, 6, 20), sand); j((0, -15.6, -26), (45, 2, 18), flat("#5A2030"))
    star = picture("#F4C41E", lambda x, y, r: [("#0C0A0E", (np.abs(x) * np.abs(y) < .035) & (r < .62)), ("#0C0A0E", (np.hypot(np.abs(x) - .5, np.abs(y) - .5) < .15))], "#0C0A0E", .2)
    def side(s, n):
        h((s * 19.4, 11, -27.6), (24, 14.5, 3), ink, (0, -s * 14, -s * 12)); h((s * 29.5, 13, -18), (6, 11, 18), ink, (0, 0, -s * 12)); look(h, s, (18.6, 10.8, -29.8), 14, 12, 15, 9.4, star)
        h((s * 17, 19.6, -30), (25, 5, 8), sand, (8, -s * 12, -s * 17))
        h.spike((s * 23, 22, -7), (s * .34, 1, .12), 25, 23, sand, 3, .5); h.spike((s * 23.4, 24, -13), (s * .34, 1, .12), 18, 15, navy, 3, .22)
        for y, z, u, ln in ((12, -4, .1, 19), (0, -6, -.25, 21), (-11, -8, -.55, 18)): h.spike((s * 28, y, z), (s, u, .45), ln, 14, sand, 3)
        for i in range(4):
            h.spike((s * (3.4 + 6.4 * i), -7, -37 + i * .8), (0, -1, 0), 8.4 if i % 2 else 6, 6, ivory, 2, .8); j.spike((s * (6.4 + 6.2 * i), -16.6, -35 + i * .8), (0, 1, 0), 7.6 if i % 2 else 5.4, 5.6, ivory, 2, .8)
        for i in range(3): j.spike((s * (5 + 10 * i), -25, -28 + 4 * i), (s * .15 * i, -1, .15), 16 - 2 * i, 11, sand, 3)
    mirror(side); return m


def matatabi():
    m = K.BEASTS["matatabi"](); h, j, coat = rehead(m, 1.32); blaze = lambda c: ramp(["#1238A8", "#2470E0", "#58AEFA", "#B8E6FF"], np.floor(np.clip(c.v + .25 * (noise(c.p, 4) - .5), 0, .999) * 6) / 6); pink = flat("#D8657A")
    h((0, 9, -9), (36, 28, 26), coat); h((0, 8, -9), (42, 19, 22), coat); h((0, 23.6, -9), (25, 4, 18), coat)
    h((0, 4, -25), (21, 13, 11), coat); h((0, 10.4, -26), (10, 7, 12), coat, (20, 0, 0)); h((0, 7.6, -32), (7.4, 4.2, 3.4), pink); h((0, -3.6, -22), (20, 3, 18), ink)
    j((0, -8, -18), (24, 6, 18), coat); j((0, -8.4, -28), (14, 4.6, 6), coat); j((0, -4.8, -21), (10, 1.6, 16), pink)
    slit = lambda col: picture(col, lambda x, y, r: [("#080A10", np.abs(x) < .15), ("#FFFFFF", np.hypot(x - .45, y - .35) < .2)], "#05060E", .3)
    def side(s, n):
        h((s * 5.4, .6, -31), (10.4, 7.6, 5.6), coat); h((s * 11.4, 11.4, -22.4), (16, 10.4, 2.6), ink, (0, -s * 16, -s * 16)); look(h, s, (11, 11.2, -24.6), 16, 16, 13, 7.4, slit("#46F08C" if s < 0 else "#FFD43C"))
        h((s * 10.4, 17.4, -24), (15, 3.6, 5), coat, (8, -s * 14, -s * 20))
        h.spike((s * 13, 19, -5), (s * .30, 1, .10), 25, 16, coat, 4, .5); h.spike((s * 13.2, 21, -9), (s * .30, 1, .10), 18, 9.6, ink, 3, .25)
        for y, z, u, ln in ((16, -4, .45, 22), (7, -6, .05, 26), (-3, -6, -.35, 21)): h.spike((s * 18, y, z), (s, u, .55), ln, 12, blaze, 4)
        for i in range(3): h.spike((s * (4 + 6 * i), 24, 4 - i), (s * .12 * i, .7, 1), 22 - 3 * i, 11, blaze, 4)
        for x, z, ln in ((3, -33, 3.4), (7.6, -32, 9), (9.4, -25, 4.4), (9.6, -20, 4)): h.spike((s * x, -2.6, z), (0, -1, 0), ln, 3.4, ivory, 2, 1)
        for x, z, ln in ((2, -30, 3), (5.4, -29.4, 6.6), (8.6, -23, 4), (9.6, -18, 4)): j.spike((s * x, -6, z), (0, 1, 0), ln, 3, ivory, 2, 1)
    mirror(side); return m


def isobu():
    m = K.BEASTS["isobu"](); h, j, skin = rehead(m, 1.42); dark = flat("#1E1A20")
    h((0, 5, -18), (44, 31, 28), skin); h((0, 4, -18), (51, 21, 24), skin); h((0, 17.6, -27), (42, 7, 15), skin, (12, 0, 0)); h((0, 23, -20), (26, 5, 16), skin); h((0, 4, -33), (11, 15, 7), skin, (10, 0, 0))
    h((0, -5.4, -33), (36, 8, 12), skin); h((0, -11, -28), (34, 4, 18), dark); j((0, -17.4, -24), (42, 9, 26), skin); j((0, -18.4, -37), (28, 7.4, 8), skin)
    ring = picture("#E8282A", lambda x, y, r: [("#7A0C12", np.abs(r - .62) < .11), ("#FFE9A0", r < .26), ("#120608", (r < .13))], "#120608", .16)
    h((12.6, 7.6, -31.6), (17, 14, 3), dark, (0, -10, -8)); look(h, 1, (12.6, 7.6, -33.6), 10, 8, 14.6, 11.6, ring)
    h((-12.6, 6.6, -31.6), (17, 12, 3), skin, (0, 10, 8)); [h((-12.6, 6.6 + q, -33.4), (15, 1.2, 1.2), dark, (0, 10, r)) for q, r in ((0, 8), (0, 45), (0, -30), (0, 90))]              # the shut eye
    for i in range(6): x = -13.4 + 5.4 * i; h.spike((x, -8.8, -37.4), (0, -1, 0), 5, 4.8, ivory, 2, .8); j.spike((x + .6, -14.6, -38), (0, 1, 0), 4.4, 4.4, ivory, 2, .8)
    for i in range(11):
        a = -.35 + i * (math.pi + .7) / 10; h.spike((21 * math.cos(a), 5 + 14 * math.sin(a), -14), (math.cos(a), math.sin(a), -.10), 27 if i % 2 else 20, 11, skin, 4, .8)
    mirror(lambda s, n: j.spike((s * 17, -19, -26), (s * .7, -.6, -.4), 15, 9, skin, 3, .8)); return m


def son_goku():
    m = K.BEASTS["son_goku"](); h, j, red = rehead(m, 1.22); green = next(p["paint"] for p in m.solids if p["bone"] == "body" and p["paint"] is not red)
    h((0, 9, -10), (50, 42, 34), red); h((0, 8, -10), (58, 29, 30), red); h((0, 30, -9), (34, 6, 24), red); h((0, 4, -28), (38, 28, 5), green)
    h((0, -3, -34), (30, 14, 14), green); h((0, -2, -41), (22, 10, 5), green); h((0, 7, -33), (9, 12, 9), green, (14, 0, 0)); h((0, -10.6, -29), (30, 4, 18), flat("#6A2038"))
    h((0, 17.6, -31), (44, 8, 9), bone_); h((0, 21, -33), (14, 11, 8), bone_)
    j((0, -17, -20), (42, 11, 26), red); j((0, -16.4, -35), (28, 9, 8), green); j((0, -12, -29), (15, 2, 18), flat("#D86A92"))
    gold = picture("#FFC81E", lambda x, y, r: [("#FF7A1A", r > .8), ("#170A08", r < .28)], "#170A08", .3)
    def side(s, n):
        look(h, s, (10.8, 9.4, -31), 6, 12, 13.6, 8, gold); h((s * 10, 14.4, -34), (17, 4, 6), green, (6, -s * 8, -s * 14)); h((s * 5, 1, -43.8), (4, 3, 1), ink); h((s * 31, 7, -8), (6, 18, 13), green); h((s * 17.6, 2, -30), (7, 20, 5), red)
        curve(h, [(s * 10, 24, -31), (s * 17, 37, -36), (s * 27, 44, -31), (s * 31, 58, -22)], 12, bone_); curve(h, [(s * 23, 20, -26), (s * 34, 27, -24), (s * 40, 38, -16), (s * 41, 48, -10)], 10, bone_)
        j.spike((s * 12, -14, -37), (s * .12, 1, -.1), 17, 6, ivory, 3, 1); h.spike((s * 7, -8, -40), (0, -1, 0), 6, 5, ivory, 2, 1); h.spike((s * 2.4, -8, -41), (0, -1, 0), 4, 4, ivory, 1, 1); [j.spike((s * x, -13, -38), (0, 1, 0), 4, 3.6, ivory, 1, 1) for x in (2.4, 6.6)]
        for y, z, u in ((-4, -14, -.5), (-14, -14, -.8)): h.spike((s * 24, y, z), (s * .7, u, .1), 20, 13, red, 3)
        for i in range(3): j.spike((s * (4 + 8 * i), -22, -32 + 3 * i), (s * .1 * i, -1, -.1), 26 - 5 * i, 10, red, 4)
    mirror(side); return m


def gyuki():
    m = K.BEASTS["gyuki"](); h, j, hide = rehead(m, 1.36); snout = flat("#CDA48C"); horn = lambda c: over(hide(c), rgb("#3A2029"), .75 * (((c.v * 6) % 1) > .8))
    h((0, 9, -10), (42, 31, 32), hide); h((0, 8, -10), (49, 22, 28), hide); h((0, 25, -11), (30, 5, 24), hide); h((0, 4.6, -32), (32, 19, 18), hide); h((0, 14, -33), (18, 7, 22), hide, (14, 0, 0))
    h((0, 1.6, -45), (29, 14, 12), hide); h((0, 4, -51.6), (23, 11, 4), snout); h((0, 8.6, -49), (15, 5, 7), snout)
    grin = lambda c: over(np.broadcast_to(rgb("#F0ECE0"), c.p.shape), rgb("#2A141C"), ((((c.p[:, 0] + c.p[:, 2]) / 6.2) % 1 < .16) | (np.abs(c.p[:, 1] - 176.2) < .7)) * 1.)
    h((0, -7.2, -37), (27, 6.4, 27), grin); j((0, -14.6, -30), (32, 8.4, 36), hide); j((0, -15.4, -47), (22, 6.6, 7), hide); j((0, -13.6, -12), (40, 11, 18), hide)
    white = picture("#FFE8EC", lambda x, y, r: [("#F08CA0", r < .52), ("#30101C", r < .24)], "#1C0A12", .3)
    def side(s, n):
        h((s * 7, 4.4, -53.8), (5, 4.4, 1), ink); h((s * 18, 11.4, -26.4), (15, 11, 2.4), ink, (0, -s * 20, -s * 12)); look(h, s, (17.8, 11, -28.4), 20, 12, 13, 8, white); h((s * 15.6, 18, -28.6), (19, 5, 8), hide, (8, -s * 16, -s * 18))
        h.spike((s * 23, 10, -4), (s, -.10, .25), 22, 13, hide, 3, .5)
        if s < 0: curve(h, [(-14, 24, -10), (-26, 35, -12), (-31, 50, -20), (-24, 62, -33)], 18, horn)
        else: h((18, 28, -10), (15, 13, 15), horn, (0, 0, -38)); h((24, 35, -11), (13, 9, 13), horn, (0, 0, -38)); h((27, 39, -11.4), (9, 3, 9), snout, (0, 0, -38))                          # its left horn is cut off
        curve(h, [(s * 22, 17, -4), (s * 38, 23, 0), (s * 48, 34, 3), (s * 49, 47, 1)], 13, horn)
        for i in range(3): j.spike((s * (3 + 6.4 * i), -17, -42 + 6 * i), (s * .05 * i, -1, .05), 27 - 5 * i, 8, hide, 4)
    mirror(side); return m


BEASTS = dict(K.BEASTS, **{f.__name__: f for f in (kurama, shukaku, matatabi, isobu, son_goku, gyuki)})

if __name__ == "__main__":
    import json, os
    for name in [a for a in sys.argv[1:] if not a.startswith("--")] or list(BEASTS):
        m = BEASTS[name](); bones, tex = m.finish(2048, .3); print(name, "cubes", sum(len(b["cubes"]) for b in bones), "faces", len(m.plates), "rows", m.rows, "size", *bounds(bones), flush=True)
        sheet(bones, tex, ((28, 8), (90, 4), (215, 22), (0, 4)), (620, 520)).save(os.path.join(beastkit.HERE, "preview", "_v_" + name + ".png"))
        g = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry." + name, "texture_width": 2048, "texture_height": 1024 if m.rows <= 1024 else 2048}, "bones": bones}]}
        out = os.path.join(beastkit.HERE, "blockbench", name); json.dump(g, open(out + ".geo.json", "w"), separators=(",", ":")); K.small(tex.crop((0, 0, 2048, 1024 if m.rows <= 1024 else 2048))).save(out + ".png", optimize=True)
        if "--install" in sys.argv: beastkit.write(bones, Image.open(out + ".png"), "geo/bijuu/%s.geo.json" % name, "textures/entity/bijuu/%s.png" % name, (96, 96) if name == "juubi" else (48, 40)); continue
        if "--head" in sys.argv: sheet([dict(b, cubes=b["cubes"] if b["name"] in ("head", "jaw", "body") else []) for b in bones], tex, ((28, 8), (90, 4), (0, 0), (-35, 25)), (620, 520), frame=headbox(bones)).save(os.path.join(beastkit.HERE, "preview", "_h_%s.png" % name))
