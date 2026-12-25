"""The Turk clan's new models (Tulpar, the grey wolf, Ergenekon's iron mountain), cut from cubes with the tailed beasts' kit.
python turk.py [names]   writes models/<name>.geo.json + .png and previews/_<name>.png; nothing goes into the game yet."""
import json, math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, os.path.join(HERE, "..", "beasts"))
import voxbeasts as V, voxkit, beastkit  # noqa: E402
from beastkit import *  # noqa: E402,F403
from voxbeasts import At, fur, flat, base, limb, paw, mirror, picture, look  # noqa: E402
HERE = os.path.dirname(os.path.abspath(__file__))

TURQ = ["#0B4A5C", "#0F7488", "#1FA3B4", "#58CFD6", "#B4F2EE"]
GOLD, RED, INK, IVORY = flat("#D9A636"), flat("#A82424"), flat("#15161C"), flat("#F2EAD6")
HORN = ["..............", "..###....###..", ".#...#..#...#.", ".#.#.#..#.#.#.", ".#.##.##.##.#.", "..#...##...#..", "......##......", ".....#..#.....", "......##......", ".............."]      # ram's horns over a diamond, as on felt rugs
HORN = np.array([[q == "#" for q in r] for r in HORN])


def felt(low):
    """Red felt with golden ram's horns, a turquoise hem, and tassels cut out under `low`."""
    def f(c):
        x, y, z = c.p.T; a = np.where(np.abs(c.n[:, 1]) > .6, x, y); i, j = (a / 1.5).astype(int) % HORN.shape[0], (z / 1.5).astype(int) % HORN.shape[1]
        col = over(ramp(["#6E1418", "#A3211F", "#C23A2A"], .3 + .5 * noise(c.p, 4)), rgb("#E3B54A"), HORN[-1 - i, j] * 1.)
        col = over(col, rgb("#1FA3B4"), (y < low + 9) * 1.); fringe = y < low + 5; col = over(col, rgb("#E3B54A"), fringe * 1.)
        return np.concatenate([col, np.where((y < low) | fringe & ((z / 1.4).astype(int) % 2 == 0), 0, 255.)[:, None]], 1)
    return f


def man(m, o, k, sit=False):
    """A player for scale (preview only); the archer when he sits."""
    skin, cloth, hair, trouser = flat("#D9A47C"), flat("#2B4E7C"), flat("#241A16"), flat("#2A2C34"); b = At(m, "root", o, k)
    y = 0 if sit else 12
    b((0, y + 6, 0), (8, 12, 4), cloth); b((0, y + 16, 0), (8, 8, 8), skin); b((0, y + 18.4, .1), (8.7, 4, 8.7), hair)
    for s in (1, -1):
        if sit: b((s * 7.2, -3.4, -3), (4, 12, 4), trouser, (24, 0, s * 14))
        else: b((s * 2, 6, 0), (4, 12, 4), trouser)
        if not sit: b((s * 6, y + 6, 0), (4, 12, 4), cloth)
    if sit:
        b((6, 10, -5), (4, 4, 12), cloth, (0, 0, 0)); b((-5, 10, -2), (4, 4, 8), cloth, (0, 34, 0))
        for i in range(7): t = (i - 3) / 3; b((6, 10 + t * 11, -13 + 4.6 * t * t), (1.5, 5, 1.6), flat("#6B3A1C"), (-t * 40, 0, 0))
        b((5.6, 10.6, -7), (.7, .7, 16), IVORY)


def wing(m, s, n, cover, vane):
    """Three rows of feathers on a bent arm: long ones at the back, short ones lying over their roots."""
    b = n + "_wing"; tip = b + "_tip"; arm = spline([(s * 17, 116, -24), (s * 46, 146, -30), (s * 84, 160, -10), (s * 128, 176, 8)], 12); m.bone(tip, b, arm[14])
    who = lambda f: tip if f > .42 else b; at = lambda f: arm[int(round(f * (len(arm) - 1)))]
    for row, (cnt, ln0, ln1, w, up, paint) in enumerate(((15, 50, 92, 15, 0, vane), (14, 32, 44, 13, 2.6, vane), (13, 17, 23, 11, 5, cover))):
        for i in range(cnt):
            f = (i + .4) / cnt; p = at(f); a = math.radians(6 + 66 * f ** 1.5); d = unit((s * math.sin(a), -.34 + .42 * f, math.cos(a))); ln = ln0 + (ln1 - ln0) * math.sin(min(1, f * 1.25) * math.pi / 2)
            e = unit(arm[-1] - arm[0]); nrm = unit(np.cross(d, e)) * s; nrm = nrm if nrm[1] > 0 else -nrm; q = p + nrm * (up + .22 * (i % 2)); side = np.cross(d, nrm)
            m.blade(who(f), [q, q + d * ln * .5 - nrm * ln * .02, q + d * ln - nrm * ln * .10], w * (1 + .25 * f), side, paint)
    m.loft(b, list(arm[0:15:7]), [(14, 13), (12, 11), (9.6, 9)], cover, fine=2); m.loft(tip, list(arm[14::11]), [(9.6, 9), (7.6, 7), (4, 4)], cover, fine=2)


def tulpar(rider=False):
    m = voxkit.Beast(1.5, 3)
    def hide(c):
        col = ramp(["#7C8698", "#A9B4C4", "#CFD8E2", "#EDF1F5", "#FFFFFF"], np.floor(np.clip(.60 + .28 * c.n[:, 1] + .22 * (fbm(c.p, 26, 1) - .5), 0, .999) * 11) / 11)
        dapple = (noise(c.p, 6.5, 4) > .66) & (c.p[:, 2] > 8) & (c.p[:, 1] > 74); col = over(col, rgb("#FFFFFF"), dapple * .8)
        return over(col, rgb("#4A5468"), np.clip((36 - c.p[:, 1]) / 30, 0, .85) * (np.abs(c.p[:, 0]) < 40))                                            # dark stockings
    mane = lambda c: ramp(TURQ, np.floor(np.clip(.12 + .55 * c.v + .5 * (noise(c.p * [1, .25, 1], 2.4, 2) - .5), 0, .999) * 8) / 8)
    cover = lambda c: ramp(["#8FA0B4", "#CBD6E2", "#F4F7FA", "#FFFFFF"], np.floor(np.clip(.6 + .25 * c.n[:, 1] + .5 * (noise(c.p, 4) - .5), 0, .999) * 8) / 8)
    def vane(c):
        col = ramp(["#E9F0F6", "#F8FBFD", "#BFE7EA", "#2FA9B8", "#0C5468"], np.floor(np.clip(c.v * 1.02 + .06 * (noise(c.p, 3) - .5), 0, .999) * 12) / 12)
        return over(over(col, rgb("#5E8CA0"), (noise(c.p * [1, 1, .3], 1.6, 5) > .72) * .3), rgb("#E0B040"), ((c.v > .60) & (c.v < .66)) * 1.)
    base(m, (0, 92, 6), (0, 154, -84), (0, 104, 62), (0, 146, -92), left_front_leg=(15, 86, -32), right_front_leg=(-15, 86, -32), left_rear_leg=(15, 90, 46), right_rear_leg=(-15, 90, 46), left_wing=(17, 116, -24), right_wing=(-17, 116, -24))
    m.bone("neck", "body", (0, 104, -40)); m.by["head"]["parent"] = "neck"
    m.loft("body", [(0, 97, 68), (0, 96, 50), (0, 91, 24), (0, 90, 0), (0, 93, -26), (0, 95, -46)], [(28, 32), (44, 46), (43, 45), (45, 48), (44, 52), (30, 40)], hide, caps=(True, True))
    m.loft("neck", [(0, 98, -34), (0, 116, -52), (0, 136, -66), (0, 154, -76), (0, 160, -86)], [(32, 50), (26, 40), (19, 30), (16, 25), (15, 22)], hide)
    h = At(m, "head", (0, 154, -86)); j = At(m, "jaw", (0, 154, -86))
    # ---- a long dry head: flat brow, deep cheek, fine muzzle
    P = lambda y, z: (0, 154 + y, -86 + z)
    m.loft("head", [P(3, 6), P(1, -6), P(-7, -18), P(-17, -31), P(-26, -42), P(-31, -48)], [(16, 22), (18.4, 26), (16.4, 23), (12, 16), (12.4, 14), (11, 11)], hide, seg=6)
    m.loft("head", [P(-29, -47), P(-32.4, -50.6)], [(11.6, 11), (9.6, 8.4)], flat("#5C6478"), seg=1)
    m.loft("jaw", [P(-10, -2), P(-17, -14), P(-26, -27), P(-34, -39), P(-37, -43)], [(13, 14), (14.6, 13), (9.6, 9), (9.4, 6.4), (8, 5)], hide, seg=4)
    eye = picture("#1FB9C8", lambda x, y, r: [("#071018", r < .55), ("#FFFFFF", np.hypot(x + .3, y - .3) < .2)], "#10151E", .2)
    def side(s, n):
        h((s * 8.8, -1.4, -14), (2, 7.4, 9.4), INK); look(h, s, (10.1, -1.6, -14), 90, 0, 7.6, 5.6, eye); h((s * 8.8, 2.8, -14), (3.4, 2.6, 11), hide, (-24, 0, 0)); h((s * 4.4, -28, -51.6), (2.6, 3, 1.8), INK, (-40, 0, 0))
        h.spike((s * 5.6, 12, 1), (s * .16, 1, -.16), 17, 7.6, hide, 4, .6); h.spike((s * 5.9, 13.6, -1.2), (s * .16, 1, -.16), 11, 4, flat("#7E6A74"), 3, .3)
        S = lambda a, b, x0, x1: m.loft("head", [(s * x0, 154 + a[0], -86 + a[1]), (s * x1, 154 + b[0], -86 + b[1])], [(1.6, 2.4)] * 2, RED, seg=1, fine=1, caps=(False, False))
        S((9, -4), (-16, -12), 9.4, 9.4); S((-16, -12), (-27, -35), 9.4, 6.9); h((s * 9.6, -15.6, -12.6), (2, 5.4, 5.4), GOLD, (-40, 0, 0))
        limb(m, n + "_front_leg", [(s * 13, 92, -32), (s * 16, 72, -34), (s * 15.6, 46, -30), (s * 15, 26, -31), (s * 15, 8, -35)], [(21, 34), (17, 24), (11, 13), (8.4, 9.4), (10, 11)], hide, low=n + "_front_low", at=.5)
        limb(m, n + "_rear_leg", [(s * 12, 96, 46), (s * 17, 74, 44), (s * 17, 50, 54), (s * 16, 30, 62), (s * 16, 8, 56)], [(24, 44), (21, 34), (12, 16), (8.6, 10), (10, 11)], hide, low=n + "_rear_low", at=.5)
        for b, x, z in ((n + "_front_low", 15, -36), (n + "_rear_low", 16, 55)):
            f = At(m, b, (s * x, 0, z)); f((0, 3.4, -1), (13, 7, 15), flat("#2A2620")); f((0, 7.4, 0), (11, 4, 12), GOLD)
            for a in (-1, 0, 1): f.spike((a * 4, 15, 4), (a * .3, -.8, .7), 11, 5, mane, 2)
        wing(m, s, n, cover, vane)
        m.box("body", (s * 25, 74, -3), (2, 26, 2), flat("#5A3420")); m.box("body", (s * 25.6, 60, -3), (3, 2.4, 9), GOLD); m.box("body", (s * 25.6, 63.4, -7), (3, 8, 2), GOLD); m.box("body", (s * 25.6, 63.4, 1), (3, 8, 2), GOLD)
    mirror(side)
    h((0, -15.4, -40.6), (13, 2.2, 2.4), RED, (-42, 0, 0)); h((0, 10.4, -14), (15, 2.2, 2.4), RED, (-34, 0, 0)); h((0, 5.4, -20.6), (5, 6, 2), GOLD, (48, 0, 0))
    for i in range(3): h.spike((0, 13.4, -6), ((i - 1) * .3, -.45, -1), 15, 6, mane, 3)
    N = spline([(0, 124, -28), (0, 142, -46), (0, 158, -62), (0, 168, -78)], 8); nk = At(m, "neck", (0, 0, 0))
    for i, p in enumerate(N[::2]):
        for s in (0, 1, -1): nk.spike(p + (s * 4, -6, -6 + abs(s) * 3), (s * .62, .42 - .5 * abs(s), 1), 27 - 4 * abs(s) - (i % 2) * 4, 10, mane, 4, .5)
    # ---- the war horse's tail, tied in a knot with a red ribbon
    m.chain("tl", "tails", [(0, 108, 66), (0, 104, 86), (0, 76, 98)])
    m.loft("tl0", [(0, 106, 64), (0, 112, 76), (0, 106, 88)], [9, 12, 10], mane); m.ball("tl1", (0, 102, 91), (18, 18, 18), mane); m.box("tl1", (0, 94, 95), (13, 5, 13), RED, (20, 0, 0)); m.box("tl1", (0, 90.6, 96), (11, 3, 11), GOLD, (20, 0, 0))
    m.loft(lambda v: "tl1" if v < .4 else "tl2", [(0, 90, 96), (0, 72, 103), (0, 48, 106), (0, 26, 116)], [(10, 10), (17, 14), (14, 11), (3, 3)], mane)
    # ---- felt, saddle, breast strap
    m.loft("body", [(0, 92, 30), (0, 91, 14), (0, 91.4, -4), (0, 92.4, -18)], [(49, 51), (49, 52), (49.6, 53), (49, 55)], felt(74), caps=(False, False))
    sd = At(m, "body", (0, 119, 6)); sd((0, 1, 0), (22, 6, 30), flat("#5A3420")); sd((0, 6, -14), (15, 12, 5), flat("#5A3420"), (-14, 0, 0)); sd((0, 13, -16), (6, 5, 6), GOLD); sd((0, 6, 15), (22, 11, 5), flat("#5A3420"), (18, 0, 0)); sd((0, 11.6, 17), (23, 2, 5.6), GOLD, (18, 0, 0))
    m.loft("body", [(26, 90, -18), (20, 88, -40), (0, 84, -52), (-20, 88, -40), (-26, 90, -18)], [(3, 5)] * 5, RED, seg=6, fine=1, caps=(False, False))
    for a in (-10, 0, 10): m.box("body", (a, 80 + abs(a) * .2, -54 + abs(a) * .4), (4.4, 7, 2.4), GOLD)
    if rider: man(m, (0, 124, 8), 3.5, True)
    return m


def bozkurt(rider=False, sky=False):
    """sky = Asena: the she-wolf of the legend, white as the moon, her mane the night sky, a golden torque and brow."""
    m = voxkit.Beast(1.5, 5)
    G = ["#5C6E92", "#8FA3C4", "#BFCFE4", "#DFE9F5", "#F4F8FD", "#FFFFFF"] if sky else ["#23272F", "#3E4653", "#66707F", "#929CA9", "#C3CAD2", "#EEF1F3"]
    def coat(c):
        col = fur(G, 1, (.7, .7, .14), .42, .30, .40, 5, 9)(c); pale = np.clip((84 - c.p[:, 1]) / 26, 0, 1) * (c.p[:, 1] > 50); return over(col, rgb("#D5DADF"), np.floor(pale * 4) / 4 * .7)
    arm = fur(G, 2, (.7, .14, .7), .40, .22, .54, 5, 8)
    ruff = lambda c: ramp(["#0E3E58", "#17759A", "#3DB4D2", "#9DEAF2", "#F0FFFF"], np.floor(np.clip(.02 + .80 * c.v + .5 * (noise(c.p * [1, 1, .3], 2.6, 2) - .5), 0, .999) * 8) / 8)     # "sky-maned"
    if sky:
        def ruff(c):
            col = ramp(["#0B1238", "#1B2C78", "#2F57C4", "#5FA8F0", "#D8F2FF"], np.floor(np.clip(.02 + .80 * c.v + .5 * (noise(c.p * [1, 1, .3], 2.6, 2) - .5), 0, .999) * 8) / 8); return over(col, rgb("#FFF3B8"), (noise(c.p, 1.7, 9) > .83) * 1.)
    shag = fur(G, 4, (.6, .6, .2), .4, .25, .48, 5, 7)
    base(m, (0, 78, 6), (0, 104, -58), (0, 86, 62), (0, 100, -72), left_front_leg=(15, 76, -34), right_front_leg=(-15, 76, -34), left_rear_leg=(14, 76, 44), right_rear_leg=(-14, 76, 44))
    m.loft("body", [(0, 80, 66), (0, 80, 48), (0, 77, 22), (0, 77, -6), (0, 82, -30), (0, 92, -48), (0, 101, -60)], [(24, 28), (36, 40), (32, 34), (40, 44), (46, 54), (38, 46), (28, 32)], coat, caps=(True, False))
    b = At(m, "body", (0, 0, 0))
    for y, z, w, ln in ((116, -54, 17, 24), (115, -42, 21, 28), (111, -28, 21, 28), (105, -12, 18, 24), (100, 4, 14, 20), (96, 20, 11, 16)):
        for s in (0, .55, -.55, 1.1, -1.1): b.spike((s * w * .62, y - 7 - abs(s) * 8, z), (s * .34, .52 - .34 * abs(s), 1), ln * (1.12 - .2 * abs(s)), w * .72, ruff, 4, .55)
    m.loft("body", [(0, 100, -62), (0, 84, -56), (0, 68, -46), (0, 58, -32)], [(30, 22), (38, 26), (34, 24), (22, 16)], shag, up=(0, 0, 1))
    for y, z, x in ((96, -68, 0), (94, -66, 14), (94, -66, -14), (84, -66, 7), (84, -66, -7), (86, -58, 18), (86, -58, -18), (86, -58, 0), (92, -58, 12), (92, -58, -12), (74, -52, 8), (74, -52, -8), (66, -44, 0)): b.spike((x, y, z), (x * .02, -.9, .1), 21, 13, shag, 3)
    h, j = At(m, "head", (0, 104, -62), 1.0), At(m, "jaw", (0, 104, -62), 1.0)
    h((0, 5, -8), (30, 24, 24), coat); h((0, 4, -8), (36, 16, 20), coat); h((0, 17, -8), (20, 4, 17), coat); h((0, 12.6, -22), (18, 7, 10), coat, (24, 0, 0))
    h((0, 2.4, -29), (17, 11, 20), coat, (6, 0, 0)); h((0, 7.4, -31), (9, 5, 24), coat, (10, 0, 0)); h((0, .6, -41), (13, 9, 8), coat, (4, 0, 0)); h((0, 3.6, -46), (8, 5.4, 4), INK); h((0, -4, -30), (13, 2, 22), flat("#6E2430"))
    j((0, -9.6, -14), (24, 7, 14), coat); j((0, -9.6, -29), (13, 5, 22), coat); j((0, -6.6, -29), (10, 1.6, 20), flat("#B84A56"))
    gaze = picture("#7FF2FF", lambda x, y, r: [("#E8FFFF", r < .5), ("#06222E", r < .24)], "#0A0E14", .34)
    def side(s, n):
        h((s * 9.8, 8.4, -20), (11, 7.6, 2.6), INK, (0, -s * 24, -s * 18)); look(h, s, (9.6, 8.2, -22), 24, 18, 9.6, 5.6, gaze); h((s * 9, 13, -21.4), (12, 3.4, 5), coat, (8, -s * 18, -s * 22))
        h.spike((s * 10.6, 15, -4), (s * .26, 1, .06), 19, 16, coat, 4, .5); h.spike((s * 10.9, 17, -7.4), (s * .26, 1, .06), 13, 9.4, flat("#2A2126"), 3, .25)
        for y, z, u, ln in ((8, -4, .2, 18), (0, -6, -.2, 20), (-7, -7, -.6, 17)): h.spike((s * 15, y, z), (s, u, .7), ln, 11, shag, 3)
        for x, z, ln in ((2.4, -44, 3), (5.4, -42.6, 7.4), (6.4, -37, 3.6), (7, -32, 4), (7.4, -27, 4)): h.spike((s * x, -3, z), (0, -1, 0), ln, 2.8, IVORY, 2, 1)
        for x, z, ln in ((4.6, -39.4, 5.6), (5.4, -34, 3.4), (5.8, -29, 3.4)): j.spike((s * x, -7.4, z), (0, 1, 0), ln, 2.6, IVORY, 2, 1)
        limb(m, n + "_front_leg", [(s * 15, 80, -34), (s * 19, 60, -32), (s * 18, 38, -27), (s * 17.6, 22, -30), (s * 17.6, 9, -33)], [(20, 32), (18, 23), (12.6, 14), (10, 11), (11, 11)], arm, low=n + "_front_low", at=.5); paw(m, n + "_front_low", (s * 17.6, 9, -33), 13, arm, flat("#1B1C22"), 4, 9, .30, 4)
        limb(m, n + "_rear_leg", [(s * 14, 80, 46), (s * 19, 62, 42), (s * 19.6, 42, 42), (s * 18.4, 26, 58), (s * 18, 9, 56)], [(22, 38), (20, 32), (13, 16), (9, 10.4), (10.4, 11)], arm, low=n + "_rear_low", at=.5); paw(m, n + "_rear_low", (s * 18, 9, 54), 13, arm, flat("#1B1C22"), 4, 9, .28, 4)
        b.spike((s * 19, 44, -24), (0, -.3, 1), 12, 9, shag, 3, bone=n + "_front_low")
    mirror(side)
    tip = lambda c: over(shag(c), ruff(c), np.floor(np.clip((c.v - .5) * 2.4, 0, 1) * 5) / 5)
    V.tail(m, "tl", [(0, 84, 62), (0, 82, 80), (0, 68, 98), (0, 54, 116), (0, 52, 136)], [(11, 11), (18, 18), (23, 22), (19, 18), (3, 3)], tip, 3)
    if sky:
        for i in range(20): a = 2 * math.pi * i / 20; b((21 * math.sin(a), 88 + 21 * math.cos(a), -60 + 9 * math.cos(a)), (7.4, 6.6, 6.6), GOLD, (0, 0, -math.degrees(a)))       # the torque
        b((0, 64, -70), (9, 11, 4), GOLD); b((0, 64, -72.4), (4.6, 5.6, 2), flat("#2FA9E0"))
        for x, y, r_ in ((0, 19.6, 0), (3, 17.6, 40), (-3, 17.6, -40)): h((x, y, -17), (3, 2.4, 9), GOLD, (22, r_ * .4, 0))
    if rider: man(m, (52, 0, -10), 3.2)
    return m


def demir_dag(hot=False, rider=False):
    """A ring of iron crags five blocks out; hot = the same rocks a moment before they burst."""
    m = voxkit.Beast(1.0, 7); m.bone("root", None, (0, 0, 0)); r = np.random.default_rng(12)
    def iron(c):
        y = c.p[:, 1]; col = ramp(["#1D2027", "#363B45", "#565E6B", "#838D9A", "#B9C2CB"], np.floor(np.clip(.42 + .26 * c.n[:, 1] + .7 * (fbm(c.p * [1, .55, 1], 16, 1) - .5), 0, .999) * 9) / 9)
        col = over(col, rgb("#8A4526"), (noise(c.p * [1, 2.6, 1], 9, 5) > .78) * (0 if hot else .55)); col = over(col, rgb("#E3EAF0"), ((c.n[:, 1] > .6) & (y > 88 + 20 * noise(c.p, 9, 6))) * (0 if hot else .8))
        if hot:
            k = np.clip(1.15 - y / 150, 0, 1); w = np.abs(fbm(c.p * [1, .6, 1], 24, 3, 2) - .5); col = over(col, rgb("#7A1E0C"), k * .75); col = over(col, rgb("#F0540E"), (w < .075 * k) * 1.); col = over(col, rgb("#FFC23A"), (w < .042 * k) * 1.); col = over(col, rgb("#FFF6C8"), (w < .016 * k) * 1.)
        return col
    for ring, cnt, rad, lo, hi, wide in ((0, 13, 84, 84, 150, 46), (1, 17, 108, 34, 72, 40), (2, 20, 126, 12, 30, 28)):
        for i in range(cnt):
            a = 2 * math.pi * (i + .5 * ring + r.uniform(-.16, .16)) / cnt; x, z = rad * math.sin(a), rad * math.cos(a); tall = r.uniform(lo, hi); w = wide * r.uniform(.85, 1.15); bn = m.bone("rock%d_%d" % (ring, i), "root", (x, 0, z)); y = -3.0; steps = 5 - ring; tilt = r.uniform(-7, 7); turn = math.degrees(a)
            for k in range(steps):
                f = k / steps; hh = tall / steps * (1.25 - .1 * k); q = w * (1 - f) ** .8 * r.uniform(.9, 1.1); lean = 1 - .10 * f
                m.box(bn, (x * lean + r.uniform(-2, 2), y + hh / 2, z * lean + r.uniform(-2, 2)), (q, hh * 1.18, q * r.uniform(.7, .95)), iron, (tilt * f, turn + r.uniform(-20, 20), tilt * .7)); y += hh
                if k and ring < 2: m.box(bn, (x * lean + math.cos(a) * q * .5, y - hh * .7, z * lean - math.sin(a) * q * .5), (q * .5, hh * 1.1, q * .5), iron, (0, turn + 38, tilt))
    if rider: man(m, (0, 0, 0), 1)
    return m


def ok(rider=False):
    """Mete Khan's whistling arrow, eight times its size: a holed bone whistle behind an iron head, turquoise fletching. It flies to -z."""
    m = voxkit.Beast(1.5, 9); m.bone("root", None, (0, 0, 0)); m.bone("arrow", "root", (0, 8, 0)); b = At(m, "arrow", (0, 8, 0))
    wood = lambda c: ramp(["#5A3218", "#8A5428", "#B97C40"], .3 + .6 * noise(c.p * [2, 2, .2], 3)); bone = lambda c: ramp(["#B9A67E", "#E6D9B8", "#FBF5E4"], .25 + .4 * c.n[:, 1] + .4 * noise(c.p, 3)); iron = lambda c: ramp(["#4A525E", "#8E99A8", "#DCE4EC"], .35 + .35 * c.n[:, 1] + .4 * noise(c.p, 4))
    vane = lambda c: ramp(TURQ, .15 + .7 * noise(c.p * [1, 1, .25], 2.2))
    b((0, 0, 14), (3.4, 3.4, 132), wood); b((0, 0, 81), (4.6, 4.6, 5), RED); b((0, 0, 40), (4.4, 4.4, 4), RED); b((0, 0, -46), (4.8, 4.8, 5), RED)
    for w, l, z in ((9, 24, -62), (13, 18, -62), (16, 10, -62)): b((0, 0, z), (w, w * .72, l), bone); b((0, 0, z), (w * .72, w, l), bone)      # the whistle
    for x, y in ((7.4, 0), (-7.4, 0), (0, 7.4), (0, -7.4)): b((x, y, -65), (2.4 if x else 4.4, 2.4 if y else 4.4, 6), INK)
    b((0, 0, -75), (6, 6, 5), GOLD)
    for i in range(6): f = 1 - i / 6; b((0, 0, -80 - i * 5), (15 * f + 1, 2.6, 5.6), iron); b((0, 0, -80 - i * 5), (2.6, 7 * f + 1, 5.6), iron)
    for k in range(3):
        a = math.radians(90 + 120 * k); d = np.array([math.cos(a), math.sin(a), 0])
        for i in range(8): h = 12 - abs(i - 2.4) * 1.5; b(d * (h / 2 + 1), (h, 1.1, 5), vane, (0, 0, 90 + 120 * k)) if False else m.box("arrow", np.array([0, 8, 48 + i * 4]) + d * (h / 2 + 1.4), (h, 1.1, 4.4), vane, (0, 0, 90 + 120 * k))
    return m


def nazar(cracked=False, rider=False):
    """A glass eye bead on a gold ring and a red cord; cracked = the blow it took runs through it."""
    m = voxkit.Beast(1.5, 11); m.bone("root", None, (0, 0, 0)); m.bone("bead", "root", (0, 40, 0)); r = 34
    def glass(c):
        x, y, z = (c.p - [0, 40, 0]).T; d = np.hypot(x, y); d2 = np.hypot(x + 0, y - 0); col = ramp(["#0A1F6E", "#1238B0", "#2C5FE0"], .35 + .3 * c.n[:, 1] + .35 * noise(c.p, 9))
        for rad, h in ((22, "#F6FAFF"), (15, "#49B4EE"), (8, "#0A0E1C")): col = over(col, rgb(h), (d < rad) * 1.)
        col = over(col, rgb("#FFFFFF"), (np.hypot(x + 11, y - 15) < 4.5) * .9)
        if cracked:
            r_ = np.random.default_rng(4); hit = np.array([9., 6.]); q = np.stack([x, y], 1); near = np.full(len(q), 99.)                     # jagged lines running out from the blow
            for k in range(7):
                a = 2 * math.pi * (k + r_.uniform(-.25, .25)) / 7; p = hit
                for j in range(6):
                    n = p + 9 * np.array([math.cos(a), math.sin(a)]); e = n - p; t = np.clip(((q - p) @ e) / (e @ e), 0, 1); near = np.minimum(near, np.hypot(*(q - p - t[:, None] * e).T) + j * .12); p = n; a += r_.uniform(-.75, .75)
            col = over(col, rgb("#D8F6FF"), (near < 2.0) * 1.); col = over(col, rgb("#04060E"), (near < 1.05) * 1.)
        return col
    N = 17
    for i in range(N):                                                                                                                   # a thick round disc, cut in rows
        y = -r + (i + .5) * 2 * r / N; w = 2 * math.sqrt(max(0, r * r - y * y)); m.box("bead", (0, 40 + y, 0), (w, 2 * r / N + .02, 13 if abs(y) < r * .8 else 9), glass); 
        if w > 16: m.box("bead", (0, 40 + y, 0), (w - 9, 2 * r / N, 17), glass)
    for i in range(12): a = 2 * math.pi * i / 12; m.box("bead", (6.6 * math.cos(a), 80.5 + 6.6 * math.sin(a), 0), (4.2, 4.2, 4.2), GOLD, (0, 0, math.degrees(a)))
    m.box("bead", (0, 74, 0), (9, 5, 9), GOLD)
    for x in (-3, 3): m.box("bead", (x, 95, 0), (3, 20, 3), RED, (0, 0, -x * 3))
    return m


def tug(rider=False):
    """A Turkic war standard: red pole, golden crescent on a ball, tiers of dyed horsehair."""
    m = voxkit.Beast(1.5, 13); m.bone("root", None, (0, 0, 0)); m.bone("pole", "root", (0, 0, 0)); b = At(m, "pole", (0, 0, 0))
    wood = lambda c: ramp(["#4E0F14", "#8E1B20", "#B8332C"], .3 + .5 * noise(c.p * [1, .2, 1], 3)); hair = lambda c: ramp(TURQ, np.floor(np.clip(.08 + .55 * c.v + .5 * (noise(c.p * [1, .25, 1], 2.4, 2) - .5), 0, .999) * 8) / 8); dark = lambda c: ramp(["#0E1016", "#23262F", "#454B58"], .2 + .7 * noise(c.p * [1, .25, 1], 2.4))
    b((0, 88, 0), (5, 176, 5), wood); b((0, 88, 0), (3.6, 176, 6.4), wood); b((0, 5, 0), (9, 10, 9), INK)
    for y in (24, 60, 96): b((0, y, 0), (7.6, 3, 7.6), GOLD)
    for t, (y, rad, ln, n, paint) in enumerate(((170, 9, 46, 14, hair), (150, 11, 44, 14, dark), (128, 9, 34, 12, hair))):
        b((0, y, 0), (13, 4, 13), GOLD); b((0, y + 3, 0), (9, 3, 9), RED); m.bone("hair%d" % t, "pole", (0, y, 0)); q = At(m, "hair%d" % t, (0, 0, 0))
        for i in range(n):
            a = 2 * math.pi * (i + .5 * t) / n; q.spike((4.4 * math.cos(a), y - 1, 4.4 * math.sin(a)), (.30 * math.cos(a), -1, .30 * math.sin(a)), ln * (1 - .14 * (i % 3)), 6.4, paint, 5, .8)
    m.ball("pole", (0, 181, 0), (13, 13, 13), GOLD)
    for i in range(15): a = math.radians(-215 + 250 * i / 14); w = 1 - abs(i - 7) / 8.4; b((13 * math.cos(a), 203 + 13 * math.sin(a), 0), (5.4 * w + 1.4, 4.8, 3.6 * w + 1.6), GOLD, (0, 0, math.degrees(a)))
    return m


def asena(rider=False): return bozkurt(rider, True)


MODELS = dict(tulpar=tulpar, bozkurt=bozkurt, demir_dag=demir_dag, demir_dag_erimis=lambda rider=False: demir_dag(True, rider), ok=ok, nazar=nazar, nazar_catlak=lambda rider=False: nazar(True), tug=tug, asena=asena)
VIEWS = dict(asena=((38, 8), (0, 4)), ok=((60, 20), (120, 10)), nazar=((20, 6), (0, 0)), nazar_catlak=((20, 6), (0, 0)), tug=((30, 8), (0, 2)), tulpar=((38, 10), (90, 6), (215, 24), (0, 4)), bozkurt=((38, 8), (90, 4), (215, 22), (0, 4)))

if __name__ == "__main__":
    os.makedirs(os.path.join(HERE, "models"), exist_ok=True)
    for name in sys.argv[1:] or MODELS:
        for rider in (False, True):
            m = MODELS[name](rider=rider); bones, tex = m.finish(2048, .3); H = 1024 if m.rows <= 1024 else 2048; tex = V.K.small(tex.crop((0, 0, 2048, H)))
            if rider: sheet(bones, tex, VIEWS.get(name, ((30, 16), (30, 52))), (900, 760)).save(os.path.join(HERE, "previews", "_%s.png" % name)); continue
            print(name, "cubes", sum(len(b["cubes"]) for b in bones), "faces", len(m.plates), "tex", tex.size, *bounds(bones), flush=True)
            json.dump({"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry." + name, "texture_width": 2048, "texture_height": H}, "bones": bones}]}, open(os.path.join(HERE, "models", name + ".geo.json"), "w"), separators=(",", ":")); tex.save(os.path.join(HERE, "models", name + ".png"), optimize=True)
