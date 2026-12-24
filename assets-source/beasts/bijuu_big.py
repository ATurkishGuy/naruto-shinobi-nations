"""Shukaku, Isobu, Son Goku, Saiken, Chomei, Gyuki and the Ten-Tails (see bijuu.py)."""
import math
import numpy as np
from beastkit import *
import sys
K = sys.modules.get("bijuu") or sys.modules["__main__"]
lines, step, fur, base, limb, paw, tail, fan, mirror, almond, teeth, claws = (getattr(K, n) for n in ("lines", "step", "fur", "base", "limb", "paw", "tail", "fan", "mirror", "almond", "teeth", "claws")); grow = K.grow


def shukaku():
    m = Beast(1.5, 1)
    S = ["#6E5434", "#94754C", "#B89468", "#D2B084", "#E8CDA2"]
    def sand(c, k=1.0):
        col = ramp(S, step(.50 + .26 * c.n[:, 1] + .34 * (fbm(c.p, 14, 1) - .5) + .10 * (noise(c.p, 1.6, 2) - .5), 10))
        w = np.stack([fbm(c.p, 20, q, 2) for q in (4, 5, 6)], 1) - .5; q = c.p + 34 * w
        r = noise(q, 17, 8); on = fbm(c.p, 26, 9, 2) > .42                                                                  # curls that start and stop
        col = over(col, rgb("#24366E"), (np.abs(r - .5) < .040 * k) & on)
        return over(col, rgb("#24366E"), (np.abs(noise(q, 9, 12) - .5) < .02 * k) & (fbm(c.p, 15, 13, 2) > .60))
    def scales(c):
        n = 7; row = c.v * 17; col = sand(c, .8); a = (c.u * 9 + .5 * (np.floor(row) % 2)) % 1 - .5; f = row % 1
        edge = f - (1 - 1.6 * a ** 2) * .82; return over(over(col, rgb("#5A4226"), (np.abs(edge) < .09) * .85), rgb("#F0DAB2"), ((edge < -.09) & (edge > -.22)) * .55)
    ink, ivory = flat("#0E0C10"), flat("#E8DEC8")
    base(m, (0, 60, 20), (0, 132, -62), (0, 50, 92), (0, 108, -92), left_front_leg=(74, 112, -34), right_front_leg=(-74, 112, -34), left_rear_leg=(58, 40, -30), right_rear_leg=(-58, 40, -30))
    m.loft("body", [(0, 50, 104), (0, 62, 82), (0, 80, 34), (0, 88, -14), (0, 98, -48), (0, 112, -70)], [(70, 60), (140, 116), (182, 158), (178, 160), (146, 128), (94, 88)], sand, 20, 5, caps=(True, True), shape=lambda a, v: 1 - .07 * max(0, -math.sin(a)) ** 4)
    # the tanuki's face, sunk between the shoulders
    m.loft("head", [(0, 128, -52), (0, 134, -72), (0, 131, -94), (0, 122, -110), (0, 117, -119)], [(74, 66), (88, 72), (80, 60), (50, 32), (28, 18)], sand, 18, 4)
    m.loft("jaw", [(0, 104, -72), (0, 99, -92), (0, 101, -109), (0, 104, -115)], [(72, 26), (66, 20), (44, 14), (24, 8)], sand, 14, 3)
    m.loft("head", [(0, 111, -80), (0, 108.6, -100), (0, 109, -115)], [(64, 9), (52, 7), (24, 4)], ink, 10, 3); m.loft("jaw", [(0, 106, -80), (0, 105.4, -98), (0, 106.6, -111)], [(62, 7), (48, 5), (22, 3)], ink, 10, 3)
    m.ball("head", (0, 121, -119), (15, 9, 8), ink, 9, 6)
    def mask(c):
        x, y = c.u * 2 - 1, c.v * 2 - 1; s = np.hypot((x + .06) / 1.0, (y - .06 * np.sin(x * 9)) / .92) < 1; e = np.hypot((x - .02) / .42, (y + .05) / .40); t = np.arctan2(y + .05, x - .02)
        col = np.broadcast_to(rgb("#0C0A0E"), (len(x), 3)).copy(); col = over(col, rgb("#F2C21E"), e < 1); r = np.hypot((x - .02) / .42, (y + .05) / .40)
        star = r < .20 + .34 * np.abs(np.cos(2 * t)) ** 3; col = over(col, rgb("#0C0A0E"), star); ring = np.zeros(len(x))
        for k in range(4): ring += np.hypot((x - .02) / .42 - .66 * math.cos(k * math.pi / 2 + .785), (y + .05) / .40 - .66 * math.sin(k * math.pi / 2 + .785)) < .13
        return np.concatenate([over(col, rgb("#0C0A0E"), ring > 0), np.where(s, 255., 0)[:, None]], 1)
    def lash(c): return over(sand(c), rgb("#0E0C10"), c.v * 0 + 1.)
    mirror(lambda s, n: (
        m.stick("head", (s * 15, 130, -84), (s * .42, .06, -1), 34, 21, mask, d=4, out=.9),
        m.cone("head", [(s * 5, 133, -112), (s * 20, 142, -108), (s * 39, 149, -88)], (10, 6), sand, 7, 3, mid=1),
        m.cone("head", [(s * 28, 158, -76), (s * 36, 176, -72), (s * 40, 190, -62)], (27, 14), sand, 9, 3, mid=.9), m.cone("head", [(s * 28.4, 159, -80), (s * 35.6, 173, -77), (s * 39, 184, -68)], (18, 8), flat("#1C2C66"), 7, 3, mid=.9),
        teeth(m, "head", [(s * (5 + 6.4 * i), 109.6 + .3 * i, -115 + 3.7 * i + .25 * i * i, 8.6 if i % 2 else 6) for i in range(6)], ivory, w=6.4), teeth(m, "jaw", [(s * (3 + 6.6 * i), 104.6, -111 + 3.4 * i + .3 * i * i, 7.6 if i % 2 else 5.4) for i in range(6)], ivory, False, 6),
        [m.tuft("jaw", (s * (6 + 11 * i), 97 + i * 2.4, -104 + 6 * i), (s * (.1 + .14 * i), -1, -.25 + .12 * i), 22 - i, 13, sand, (0, -.1, .25)) for i in range(4)],
        [m.tuft("head", (s * 36, y, -78), (s, u, .55), 24, 17, sand, (0, -.12, .2)) for y, u in ((134, .2), (121, -.12), (108, -.45))],
        limb(m, n + "_front_leg", [(s * 62, 118, -30), (s * 96, 100, -44), (s * 113, 66, -56), (s * 110, 36, -84), (s * 107, 18, -100)], [(70, 84), (68, 74), (54, 58), (49, 48), (40, 38)], sand, 14, 3, n + "_front_low", .5),
        paw(m, n + "_front_low", (s * 107, 20, -100), 34, sand, flat("#24366E"), 4, 20, .34, 13),
        limb(m, n + "_rear_leg", [(s * 50, 44, -30), (s * 66, 30, -58), (s * 68, 17, -78)], [(66, 62), (54, 48), (40, 32)], sand, 13, 3), paw(m, n + "_rear_leg", (s * 68, 18, -80), 30, sand, flat("#24366E"), 4, 16, .3, 10)))
    tail(m, "t0_", [(0, 46, 84), (0, 34, 138), (0, 72, 204), (0, 146, 230), (0, 214, 206), (0, 254, 150)], [(76, 64), (104, 84), (122, 98), (122, 98), (92, 74), (6, 6)], scales, 5, 16, 5)
    return m


def isobu():
    m = Beast(1.35, 3)
    G = ["#3E444A", "#5C646C", "#7E8890", "#A2ACB2", "#C2CACE"]
    def shell(c):
        col = ramp(G, step(.48 + .28 * c.n[:, 1] + .30 * (fbm(c.p, 15, 1) - .5) + .12 * (noise(c.p, 2.2, 2) - .5), 10))
        ridge = np.abs((c.v * 9) % 1 - .5) > .455; return over(over(col, rgb("#30363C"), .8 * ridge), rgb("#30363C"), .8 * lines(c.p, 22, 5, .016))
    skin = lambda c: over(ramp(G, step(.55 + .25 * c.n[:, 1] + .4 * (fbm(c.p, 7, 3) - .5), 9)), rgb("#343A40"), .8 * lines(c.p, 11, 6, .022))
    meat = lambda c: over(ramp(["#4E1424", "#7E2438", "#A63A50", "#C65A6C"], step(.42 + .4 * (fbm(c.p, 14, 4) - .5) + .16 * c.n[:, 1], 8)), rgb("#4A1020"), .9 * (np.abs(((np.arctan2(c.p[:, 0], 90 - c.p[:, 1]) * 9) % 1) - .5) > .42))
    base(m, (0, 40, 20), (0, 46, -100), (0, 34, 112), (0, 33, -122), left_front_leg=(86, 50, -84), right_front_leg=(-86, 50, -84), left_rear_leg=(70, 20, 60), right_rear_leg=(-70, 20, 60))
    dome = lambda a, v: (1 + .035 * math.cos(a * 6)) * (1 if math.sin(a) > 0 else .42) * (1 + .03 * math.cos(v * 9 * 2 * math.pi))
    m.loft("body", [(0, 40, 132), (0, 42, 108), (0, 46, 62), (0, 48, 14), (0, 48, -34), (0, 48, -76), (0, 48, -104)], [(110, 40), (196, 90), (250, 128), (268, 140), (258, 138), (232, 126), (208, 112)], shell, 24, 5, shape=dome, caps=(True, False))
    m.loft("body", [(0, 48, -104), (0, 47, -112)], [(210, 113), (196, 101)], shell, 24, 2, shape=dome, caps=(False, False)); m.loft("body", [(0, 47, -112), (0, 47, -100), (0, 46, -88)], [(196, 101), (184, 92), (172, 80)], meat, 24, 2, shape=dome, caps=(False, False))               # the rolled lip of the shell
    m.loft("body", [(0, 40, 116), (0, 34, 60), (0, 36, -20), (0, 42, -84), (0, 44, -98)], [(120, 50), (206, 58), (214, 62), (170, 74), (120, 62)], meat, 20, 4, caps=(True, True))
    m.loft("body", [(0, 48, -84), (0, 47, -96)], [(196, 98), (150, 72)], meat, 20, 2, shape=dome, caps=(False, True))
    for k in range(34):                                                                                                     # thorns all over the back
        z = -92 + 13 * (k // 2) * 1.0 if k < 34 else 0; a = math.pi * (.5 + (.12 + .30 * ((k * .618) % 1)) * (1 if k % 2 else -1)); f = (z + 104) / 236
        w = 262 * math.sqrt(max(.1, 1 - ((z - 6) / 142) ** 2)); h = 138 * math.sqrt(max(.1, 1 - ((z - 6) / 146) ** 2))
        p = np.array([math.cos(a) * w / 2 * .97, 48 + math.sin(a) * h / 2 * .97, z]); d = unit([math.cos(a), 1.1 * math.sin(a), .30]); ln = 20 + 10 * ((k * 7) % 3)
        m.cone("body", [p - d * 4, p + d * ln * .5 + (0, 0, ln * .06), p + d * ln + (0, 0, ln * .28)], 15, skin, 6, 2, mid=1)
    # head: a grey crab-ape face in a mane of horns, one eye shut
    m.loft("head", [(0, 46, -88), (0, 48, -104), (0, 46, -120), (0, 42, -132), (0, 40, -138)], [(48, 44), (58, 50), (52, 42), (36, 26), (22, 14)], skin, 14, 4)
    m.loft("jaw", [(0, 29, -104), (0, 26, -120), (0, 27.4, -133)], [(44, 18), (36, 13), (20, 8)], skin, 12, 3); m.loft("head", [(0, 34, -108), (0, 32.6, -134)], [(42, 4), (20, 3)], flat("#1C0E14"), 8, 3)
    for k in range(17):
        a = -.55 + k * (math.pi + 1.1) / 16; ln = 34 if k % 2 else 25; d = np.array([math.cos(a), math.sin(a), 0]); p = np.array([0, 46, -103]) + d * (24, 21, 0)
        m.cone("head", [p, p + d * ln * .5 + (0, 0, -1), p + d * ln + (0, 0, 7)], (15, 10), skin, 6, 2, mid=1)
    def shut(c):
        x, y = c.u * 2 - 1, c.v * 2 - 1; k = np.zeros(len(x))
        for i in range(7):
            t = i * math.pi / 7; k = np.maximum(k, (np.abs(x * math.sin(t) - y * math.cos(t)) < .07) * (np.hypot(x, y) < .95))
        return np.concatenate([np.broadcast_to(rgb("#23272C"), (len(x), 3)), (k * 255.)[:, None]], 1)
    def ring(c):
        x, y = c.u * 2 - 1, c.v * 2 - 1; r = np.hypot(x, y); col = over(np.broadcast_to(rgb("#E02A2A"), (len(x), 3)).copy(), rgb("#7A0C12"), np.abs(r - .52) < .09)
        col = over(over(col, rgb("#FFE9A0"), r < .2), rgb("#120608"), (r > .80) | (np.abs(x) < .07) & (r < .3)); return np.concatenate([col, np.where((r < 1) & (y < .55 + .3 * x), 255., 0)[:, None]], 1)
    m.stick("head", (8, 47, -108), (.42, .16, -1), 20, 18, ring, d=4); m.stick("head", (-8, 47, -108), (-.42, .16, -1), 20, 18, shut, d=4)
    teeth(m, "jaw", [(x, 30, -131 + .02 * x * x, 6) for x in (-13, -8, -3, 3, 8, 13)], flat("#D8D4C4"), False, 4.6); teeth(m, "head", [(x, 34, -135 + .02 * x * x, 6) for x in (-15, -10, -5, 0, 5, 10, 15)], flat("#D8D4C4"), True, 4.6)
    m.cone("head", [(3, 50, -131), (14, 58, -128), (28, 62, -114)], (9, 6), skin, 6, 3, mid=1); m.cone("head", [(-3, 50, -131), (-14, 58, -128), (-28, 62, -114)], (9, 6), skin, 6, 3, mid=1)
    grow(m, ("head", "jaw"), (0, 36, -96), 1.38)
    mirror(lambda s, n: (
        limb(m, n + "_front_leg", [(s * 72, 52, -78), (s * 104, 50, -88), (s * 128, 36, -104), (s * 122, 22, -132), (s * 114, 14, -146)], [(56, 56), (52, 52), (38, 38), (33, 33), (28, 24)], skin, 12, 3, n + "_front_low", .5),
        [m.cone(b, [(s * x, y, z), (s * (x + dx * .5), y + dy * .55, z + 2), (s * (x + dx), y + dy, z + 7)], 13, skin, 6, 2, mid=1) for b, x, y, z, dx, dy in ((n + "_front_leg", 92, 72, -84, 8, 26), (n + "_front_leg", 116, 62, -92, 18, 22), (n + "_front_low", 136, 46, -106, 22, 12), (n + "_front_low", 132, 36, -122, 20, 12))],
        paw(m, n + "_front_low", (s * 114, 15, -144), 25, skin, flat("#C8CCC8"), 4, 17, .36, 8), m.cone(n + "_front_low", [(s * 104, 11, -146), (s * 94, 9, -154), (s * 90, 3, -164)], 9.5, skin, 6, 2, mid=1.4, w1=.4),
        limb(m, n + "_rear_leg", [(s * 74, 30, 60), (s * 108, 22, 70), (s * 124, 9, 62)], [(48, 40), (36, 30), (26, 18)], skin, 11, 3), paw(m, n + "_rear_leg", (s * 124, 12, 62), 21, skin, flat("#C8CCC8"), 3, 11, .3, 7)))
    for k, (sx, y1) in enumerate(((-1, 40), (0, 62), (1, 40))):                                                              # three shrimp tails: plates, then a fan
        p = [(sx * 26, 36, 116), (sx * 54, 40, 168), (sx * 62, y1, 236), (sx * 80, y1 + 14, 304), (sx * 98, y1 - 4, 346)]
        seg = lambda a, v: 1 + .16 * (1 - (v * 11) % 1) if math.sin(a) > -.5 else 1
        tail(m, "t%d_" % k, p, [(44, 38), (42, 36), (36, 31), (29, 24), (18, 14)], lambda c: np.where((c.n[:, 1] < -.55)[:, None], meat(c), over(shell(c), rgb("#2E343A"), .9 * ((c.v * 11) % 1 > .9))), 5, 11, 6, shape=seg)
        for i in range(-2, 3): m.cone("t%d_4" % k, [(p[4][0], p[4][1], 342), (p[4][0] + sx * 8 + i * 9, p[4][1] + 3, 356), (p[4][0] + sx * 14 + i * 14, p[4][1] + 5 - abs(i), 376 - abs(i) * 5)], (13, 4), meat if i % 2 else skin, 6, 2, mid=.9)
    return m


def son_goku():
    m = Beast(1.7, 4)
    R = ["#3E0806", "#6E100A", "#9E1C0C", "#C42E12", "#E2481E"]
    red = fur(R, 1, (.5, .16, .5), .42); green = lambda c: over(ramp(["#4C5C4A", "#74866C", "#9CAC8E", "#BCC8AC"], step(.5 + .25 * c.n[:, 1] - .15 * c.n[:, 2] + .3 * (fbm(c.p, 9, 5) - .5), 9)), rgb("#3C4A3A"), .7 * lines(c.p * [1, .5, 1], 15, 7, .02))
    bone_ = lambda c: ramp(["#6E5232", "#A88250", "#D8B47C", "#F0D8A8"], step(.45 + .3 * c.n[:, 1] + .3 * (noise(c.p * [1, .4, .4], 3, 2) - .5) + .1 * c.v, 8))
    ink, ivory, gum = flat("#191416"), flat("#EFE2BE"), flat("#A03A60")
    base(m, (0, 66, 30), (0, 150, -26), (0, 50, 66), (0, 138, -52), left_front_leg=(58, 142, -8), right_front_leg=(-58, 142, -8), left_rear_leg=(32, 56, 30), right_rear_leg=(-32, 56, 30))
    m.loft("body", [(0, 40, 48), (0, 62, 36), (0, 96, 16), (0, 128, -2), (0, 152, -14), (0, 164, -20)], [(76, 70), (102, 88), (112, 90), (136, 100), (112, 84), (60, 56)], red, 20, 5, up=(0, 0, 1), caps=(True, True))
    m.loft("body", [(0, 48, -2), (0, 74, -22), (0, 100, -34)], [(54, 22), (74, 30), (80, 30)], green, 14, 4, up=(0, 0, 1), caps=(True, True))
    mirror(lambda s, n: m.ball("body", (s * 25, 122, -44), (54, 40, 26), green, 12, 7))                                        # the slabs of the chest
    m.loft("head", [(0, 152, -10), (0, 160, -28), (0, 157, -44), (0, 148, -55)], [(58, 58), (66, 60), (56, 46), (38, 26)], red, 16, 4)
    m.loft("head", [(0, 157, -40), (0, 154, -54), (0, 146, -66), (0, 143, -71)], [(46, 40), (42, 30), (31, 17), (18, 10)], green, 14, 3)
    m.loft("jaw", [(0, 132, -36), (0, 126, -52), (0, 127.6, -67)], [(50, 24), (42, 19), (26, 12)], red, 12, 3); m.loft("head", [(0, 139, -44), (0, 137.6, -66)], [(42, 7), (24, 4)], gum, 9, 3); m.loft("jaw", [(0, 134, -42), (0, 132.4, -64)], [(38, 7), (22, 4)], gum, 9, 3); m.loft("jaw", [(0, 137, -40), (0, 136, -60)], [(17, 5), (11, 3)], flat("#D86A92"), 8, 3)
    for i in range(5): m.tuft("jaw", ((i - 2) * 9, 121, -56 + 3 * abs(i - 2)), ((i - 2) * .12, -1, -.2), 26 - 4 * abs(i - 2), 12, red, (0, -.1, .25))
    m.loft("head", [(-31, 168, -40), (0, 172, -56), (31, 168, -40)], [12, 14, 12], bone_, 9, 4, up=(0, 1, 0), caps=(True, True))                       # the brow-guard the crown grows from
    mirror(lambda s, n: (
        m.cone("head", [(s * 13, 173, -52), (s * 19, 186, -56), (s * 31, 192, -48), (s * 34, 205, -38)], 14, bone_, 8, 4, mid=1.2), m.cone("head", [(s * 30, 170, -38), (s * 40, 180, -34), (s * 42, 192, -24)], 11, bone_, 7, 3, mid=1.1),
        m.stick("head", (s * 7, 155, -46), (s * .52, .10, -1), 14, 9.4, almond("#FFC81E", white="#FF7A1A", vertical=False, tilt=.34 * s), d=5),
        m.ball("head", (s * 4.6, 148, -69.6), (6, 4.4, 5), green, 7, 4), m.decal("head", (s * 4.6, 147, -72.6), (1, 0, 0), (0, 1, 0), 3, 2, ink),
        m.ball("head", (s * 34, 158, -20), (11, 22, 18), green, 9, 6),
        m.cone("head", [(s * 16, 138, -60), (s * 18, 126, -65), (s * 16, 112, -63)], 9, lambda c: over(bone_(c), rgb("#26201E"), (c.v > .6) * 1.), 7, 3, mid=1.2), m.cone("jaw", [(s * 11, 132, -62), (s * 13, 143, -68), (s * 12, 155, -68)], 7, ivory, 6, 3, mid=1.1),
        teeth(m, "head", [(s * x, 139, z, 6) for x, z in ((3, -67.6), (8, -66))], ivory, w=5.4), teeth(m, "jaw", [(s * x, 132, z, 5.4) for x, z in ((2.6, -65), (6.6, -64), (16, -56))], ivory, False, 4.8),
        [m.tuft("body", (s * (46 + 6 * i), 154 - 10 * i, 10 + 6 * i), (s * .7, .1, 1), 24, 15, red, (0, -.2, 0)) for i in range(3)],
        limb(m, n + "_front_leg", [(s * 50, 148, -6), (s * 82, 128, -6), (s * 101, 86, 4), (s * 101, 48, -20), (s * 98, 24, -34)], [(66, 68), (62, 62), (44, 46), (48, 48), (34, 34)], red, 14, 3, n + "_front_low", .5),
        m.loft(n + "_front_low", [(s * 98, 28, -32), (s * 97, 17, -42), (s * 96, 11, -52)], [(38, 36), (44, 32), (42, 22)], green, 11, 2),
        [m.loft(n + "_front_low", [(s * (83 + 9 * i), 13, -52), (s * (82 + 9.2 * i), 15, -62), (s * (82 + 9.2 * i), 5, -65)], [10.6, 11, 9], green, 7, 2) for i in range(4)], m.loft(n + "_front_low", [(s * 80, 16, -40), (s * 73, 11, -50), (s * 74, 5, -57)], [13, 11, 9], green, 7, 2),
        [m.tuft(n + "_front_low", (s * (110 + i), 56 - 13 * i, 2 - 9 * i), (s * .4, -.5, .8), 21, 13, red, (0, -.2, 0)) for i in range(3)],
        limb(m, n + "_rear_leg", [(s * 28, 62, 34), (s * 52, 50, 10), (s * 58, 30, 22), (s * 55, 12, 14)], [(56, 66), (52, 56), (32, 34), (26, 26)], red, 12, 3, n + "_rear_low", .67), paw(m, n + "_rear_low", (s * 56, 14, 14), 24, green, ink, 4, 14, .3, 4)))
    for k in range(4):
        p = fan(k, 4, (0, 48, 64), 196, 46, 12, 34, 1.0)
        P = tail(m, "t%d_" % k, p, [30, 34, 31, 24, 4], red, 5, 11, 4); L = len(P) - 1
        for i in range(3, L - 1, 2):                                                                                       # paired horns down every tail
            t = unit(P[i + 1] - P[i - 1]); u = unit(np.array([0, 1., 0]) - t * t[1]); sd = np.cross(t, u); w = np.interp(i / L, [0, .25, .5, .75, 1], [30, 34, 31, 24, 4]) / 2; b = "t%d_%d" % (k, min(4, int(i / L * 5)))
            for s in (-1, 1):
                o = unit(u + sd * s * .55); q = P[i] + o * w * .8; m.cone(b, [q, q + o * 9 + t * 4, q + o * 15 + t * 12], 8.6, lambda c: over(bone_(c), rgb("#1E1A1C"), (c.v > .5) * 1.), 5, 2, mid=1.2)
    return m


def saiken():
    m = Beast(1.35, 6)
    def slime(c):
        col = ramp(["#6C6490", "#938CB6", "#B8B2D4", "#D6D2EA", "#F2F0FC"], step(.52 + .32 * c.n[:, 1] + .20 * (fbm(c.p, 32, 1) - .5), 26))
        run = noise(c.p * [1, .10, 1], 5.5, 3); d = (run > .74) & (noise(c.p, 30, 4) > .42) & (np.abs(c.n[:, 1]) < .75)      # wet runs, white with a violet edge
        return over(over(col, rgb("#8A82B0"), .7 * ((run > .70) & (noise(c.p, 30, 4) > .42) & (np.abs(c.n[:, 1]) < .75))), rgb("#FFFFFF"), .85 * d)
    hole = flat("#5A527C"); m_ = m
    base(m, (0, 60, 10), (0, 196, -18), (0, 50, 60), (0, 184, -58), left_front_leg=(62, 132, -26), right_front_leg=(-62, 132, -26), left_rear_leg=(56, 26, -30), right_rear_leg=(-56, 26, -30))
    fold = lambda a, v: 1 + .014 * math.sin(v * 21) + .02 * math.sin(a * 5 + v * 8)
    m.loft("body", [(0, 42, 10), (0, 56, 10), (0, 80, 8), (0, 106, 2), (0, 126, -4), (0, 152, -8), (0, 180, -14), (0, 200, -18)], [(156, 156), (184, 178), (176, 168), (138, 134), (124, 122), (128, 124), (100, 100), (78, 80)], slime, 22, 4, up=(0, 0, 1), shape=fold, caps=(True, False))
    m.loft("head", [(0, 184, -16), (0, 206, -22), (0, 230, -26), (0, 250, -24), (0, 259, -22)], [(84, 86), (108, 108), (106, 102), (72, 70), (26, 26)], slime, 18, 4, up=(0, 0, 1), caps=(True, True))
    m.loft("jaw", [(-34, 192, -52), (0, 187, -70), (34, 192, -52)], [18, 24, 18], slime, 10, 4, caps=(True, True)); m.loft("head", [(-38, 200, -54), (0, 197, -74.4), (38, 200, -54)], [2, 3, 2], hole, 6, 5)
    for i in range(9):
        x = -40 + 10 * i; c, n_ = m.on("head", (x * .55, 218 - .004 * x * x, -26), (x * .016, .02, -1)); m.ball("head", c, (7.4 - .16 * abs(i - 4), 8.4 - .3 * abs(i - 4), 2.6), hole, 8, 4)
    mirror(lambda s, n: (
        m.loft("head", [(s * 26, 246, -34), (s * 34, 260, -46), (s * 40, 274, -58)], [(13, 13), (8.4, 8.4), (8, 8)], slime, 9, 3), m.ball("head", (s * 41, 277, -60), (15, 15, 15), slime, 10, 6), m.ball("head", (s * 42, 278, -65.6), (8.4, 8.4, 6), flat("#2A2342"), 8, 5), m.ball("head", (s * 43.4, 280, -68), (2.6, 2.6, 2), flat("#FFFFFF"), 5, 3),
        limb(m, n + "_front_leg", [(s * 52, 134, -30), (s * 80, 126, -52), (s * 86, 118, -78), (s * 82, 122, -96)], [(40, 38), (30, 28), (24, 22), (27, 24)], slime, 11, 3, n + "_front_low", .67),
        [m.loft(n + "_front_low", [(s * (76 + 6 * i), 122, -98), (s * (73 + 8 * i), 120, -108), (s * (72 + 9 * i), 114 - 3 * i, -114)], [10, 8.6, 5.6], slime, 7, 2) for i in range(3)],
        [m.loft(n + "_front_leg", [(s * x, y, z), (s * x, y - ln * .6, z), (s * x, y - ln, z)], [7, 4, 7], slime, 7, 3) for x, y, z, ln in ((74, 114, -48, 22), (86, 108, -74, 17))],                                     # drops hanging off the arms
        limb(m, n + "_rear_leg", [(s * 54, 34, -34), (s * 74, 22, -66), (s * 76, 14, -88)], [(66, 58), (56, 42), (46, 28)], slime, 12, 3), [m.ball(n + "_rear_leg", (s * (62 + 14 * i), 8, -106), (15, 14, 18), slime, 8, 5) for i in range(3)]))
    for k in range(6):
        tail(m, "t%d_" % k, fan(k, 6, (0, 46, 62), 196, 58, 14, 58, 1.0), [(50, 42), (54, 44), (50, 40), (40, 32), (22, 18)], slime, 4, 12, 4)
        e = fan(k, 6, (0, 46, 62), 196, 58, 14, 58, 1.0)[3]
        for q in (-1, 1): m.loft("t%d_2" % k, [(e[0] + q * 9, e[1] - 8, e[2]), (e[0] + q * 9, e[1] - 28, e[2]), (e[0] + q * 9, e[1] - 38 - 6 * q, e[2])], [9, 4, 7], slime, 7, 2)
    return m


def chomei():
    m = Beast(1.05, 7)
    I = ["#141C30", "#24344E", "#3C5274", "#5C789E", "#8EACC8"]
    def armor(c): return over(ramp(I, step(.42 + .34 * c.n[:, 1] - .10 * c.n[:, 2] + .25 * (fbm(c.p, 16, 1) - .5), 9)), rgb("#0C1220"), .8 * lines(c.p, 26, 3, .014))
    def belly(c):                                                                                                         # blue plates turning green, ringed
        t = np.clip((c.p[:, 1] - 70) / 230, 0, 1)[:, None]; g = ramp(["#2A4A20", "#4C7A34", "#7CA84E", "#B4D07A"], step(.46 + .3 * c.n[:, 1] - .22 * c.n[:, 2] + .3 * (fbm(c.p, 12, 2) - .5), 9))
        return over(g * (1 - t) + armor(c) * t, rgb("#16240E"), .85 * (((c.p[:, 1] / 21) % 1) > .87))
    rib = lambda c: ramp(["#4E7A2C", "#8EBC4C", "#CCE88C", "#F0FFC4"], step(.5 + .3 * c.n[:, 1] + .3 * (noise(c.p, 8) - .5), 8))
    ink, amber = flat("#0A0E18"), flat("#FFB030")
    base(m, (0, 200, 0), (0, 372, -8), (0, 74, 30), (0, 372, -44), left_wing=(12, 78, 34), right_wing=(-12, 78, 34), left_front_leg=(40, 330, -10), right_front_leg=(-40, 330, -10), left_rear_leg=(0, 200, 0), right_rear_leg=(0, 200, 0))
    ring = lambda a, v: 1 + .05 * (1 - (v * 11) % 1)
    m.loft("body", [(0, 60, 36), (0, 88, 26), (0, 140, 6), (0, 200, -6), (0, 260, -6), (0, 306, 0), (0, 330, 2)], [(34, 34), (56, 54), (70, 62), (82, 70), (90, 76), (92, 78), (70, 60)], belly, 16, 6, up=(0, 0, 1), shape=ring, caps=(True, False))
    m.loft("body", [(0, 286, 4), (0, 318, 2), (0, 350, -2), (0, 372, -6)], [(92, 84), (140, 104), (124, 98), (66, 60)], armor, 18, 4, up=(0, 0, 1), caps=(True, True))
    m.loft("head", [(0, 356, 0), (0, 374, -18), (0, 380, -44), (0, 374, -62)], [(64, 56), (72, 60), (56, 46), (34, 26)], armor, 14, 4)
    m.loft("jaw", [(0, 362, -34), (0, 354, -54), (0, 356, -68)], [(44, 18), (34, 14), (18, 8)], armor, 10, 3)
    # the rhinoceros beetle's forked horn
    m.loft("head", [(0, 392, -40), (0, 414, -58), (0, 432, -62)], [(24, 28), (15, 17), (14, 14)], armor, 10, 4)
    def grille(c): return over(np.broadcast_to(rgb("#E07A28"), c.p.shape), rgb("#0A0E18"), (((c.u * 7) % 1) < .42) | (c.v < .1) | (c.v > .9))
    m.stick("head", (0, 370, -30), (0, -.12, -1), 30, 17, grille, d=3)
    mirror(lambda s, n: (
        m.cone("head", [(s * 3, 430, -62), (s * 15, 438, -64), (s * 22, 452, -60)], (13, 10), armor, 7, 3, mid=1.2), m.cone("head", [(s * 20, 396, -24), (s * 27, 418, -26), (s * 24, 438, -20)], 15, armor, 7, 3, mid=1),
        m.stick("head", (s * 10, 380, -30), (s * .9, .25, -1), 17, 10, almond("#FFB030", tilt=.4 * s), d=4),
        m.cone("jaw", [(s * 12, 356, -58), (s * 19, 350, -72), (s * 8, 348, -84)], 9, armor, 6, 3, mid=1.1),
        # shoulder plates, spiked
        m.loft("body", [(s * 34, 352, 4), (s * 66, 340, 0), (s * 88, 312, -4)], [(56, 74), (54, 70), (24, 40)], armor, 12, 4, caps=(True, True)), [m.cone("body", [(s * x, y, 0), (s * (x + 7), y + 20, 0), (s * (x + 9), y + 40 - 5 * i, 4)], 17, armor, 6, 3, mid=1) for i, (x, y) in enumerate(((48, 362), (74, 346)))],
        [(m.bone("a%d_0" % (i * 2 + (s > 0)), "appendages", (s * 52, 322 - 17 * i, -22)), m.bone("a%d_1" % (i * 2 + (s > 0)), "a%d_0" % (i * 2 + (s > 0)), (s * (106 + 5 * i), 318 - 27 * i, -48)),
          m.loft("a%d_0" % (i * 2 + (s > 0)), [(s * 46, 322 - 17 * i, -20), (s * 80, 330 - 21 * i, -36), (s * (106 + 5 * i), 318 - 27 * i, -48)], [15, 12, 10], armor, 8, 3), m.loft("a%d_1" % (i * 2 + (s > 0)), [(s * (106 + 5 * i), 318 - 27 * i, -48), (s * (120 + 5 * i), 290 - 27 * i, -62), (s * (113 + 5 * i), 262 - 27 * i, -72)], [10.6, 8, 6], armor, 8, 3),
          m.cone("a%d_1" % (i * 2 + (s > 0)), [(s * (113 + 5 * i), 262 - 27 * i, -72), (s * (106 + 5 * i), 250 - 27 * i, -80), (s * (96 + 5 * i), 244 - 27 * i, -88)], 7, ink, 6, 2)) for i in range(3)]))
    def wing(c):
        x = np.abs(c.u - .5) * 2; x = np.minimum(x, 1)
        col = ramp(["#4A7028", "#8C8430", "#C2701E", "#C44C10", "#8E2C08"], np.clip(.08 + .95 * c.v + .22 * (fbm(c.p, 40, 3) - .5), 0, 1)); q = np.abs(((c.v * 11 - np.abs(np.sin(c.u * 2 * np.pi)) * 2.4) % 1) - .5) > .462
        return over(over(col, rgb("#5A2408"), .55 * q), rgb("#4E1E06"), .8 * lines(c.p, 34, 6, .012))
    mirror(lambda s, n: [(lambda a, ln, sw, k: (
        (d := np.array([s * math.cos(a), math.sin(a), sw])), (r := np.array([s * 12, 78., 34])), m.bone("w%s%d_0" % (n[0], k), n + "_wing", r), m.bone("w%s%d_1" % (n[0], k), "w%s%d_0" % (n[0], k), r + d * ln * .42),
        m.loft(lambda v: "w%s%d_%d" % (n[0], k, v > .42), [r, r + d * ln * .16, r + d * ln * .42 + (0, 5, 0), r + d * ln * .72 + (0, 5, 0), r + d * ln * .92, r + d * ln], [(16, 6), (58, 5), (104, 5), (112, 4), (72, 3), (10, 2)], wing, 8, 4, up=np.cross(d, (0, 0, 1)) if False else (0, 0, 1)),
        m.loft(lambda v: "w%s%d_%d" % (n[0], k, v > .42), [r, r + d * ln * .3 + (0, 3, -2), r + d * ln * .7 + (0, 5, -2), r + d * ln * .985 + (0, 0, -1)], [15, 12, 9, 3], rib, 7, 5)))(math.radians(a), ln, sw, k) for k, (a, ln, sw) in enumerate(((2, 392, .16), (28, 420, .10), (55, 400, .04)))])
    tail(m, "t0_", [(0, 72, 40), (0, 38, 84), (16, 20, 160), (50, 26, 240), (64, 70, 312), (40, 118, 340)], [(40, 38), (44, 40), (38, 34), (30, 27), (20, 18), (4, 4)], belly if False else (lambda c: over(rib(c) * .82, rgb("#2A4A18"), .85 * (((c.v * 22) % 1) > .84))), 5, 12, 5)
    return m


def gyuki():
    m = Beast(1.45, 8)
    P = ["#3E2430", "#64404E", "#8C6070", "#AE8290", "#CCA6B0"]
    def hide(c):                                                                                                         # flesh drawn in long muscle strands
        col = ramp(P, step(.50 + .28 * c.n[:, 1] + .22 * (fbm(c.p, 22, 1) - .5), 10)); return over(col, rgb("#4A2C38"), .75 * lines(c.p * [1, .20, .7], 11, 4, .035))
    arm = lambda c: over(ramp(P, step(.50 + .28 * c.n[:, 1] + .25 * (fbm(c.p, 18, 2) - .5), 10)), rgb("#4A2C38"), .7 * lines(c.p * [1, .3, 1], 13, 6, .03))
    horn_ = lambda c: over(arm(c), rgb("#4A2C38"), .7 * (((c.v * 8) % 1) > .8)); ink, ivory = flat("#160C12"), flat("#F2EEE4"); snout = flat("#C8A08A")
    base(m, (0, 60, 30), (0, 186, -66), (0, 54, 66), (0, 170, -92), left_front_leg=(74, 158, -28), right_front_leg=(-74, 158, -28), left_rear_leg=(0, 40, 20), right_rear_leg=(0, 40, 20))
    m.loft("body", [(0, 38, 40), (0, 52, 36), (0, 82, 24), (0, 116, 4), (0, 154, -18), (0, 182, -34), (0, 196, -44)], [(150, 136), (172, 150), (166, 140), (176, 136), (182, 128), (124, 100), (70, 66)], hide, 22, 4, up=(0, 0, 1), caps=(True, True))
    mirror(lambda s, n: (m.ball("body", (s * 36, 136, -64), (76, 56, 40), hide, 13, 7), [m.ball("body", (s * 19, 100 - 24 * i, -44 + 9 * i), (38, 24, 26), hide, 10, 5) for i in range(3)]))
    m.loft("body", [(0, 178, -30), (0, 188, -52), (0, 192, -72)], [(92, 86), (74, 72), (62, 60)], hide, 16, 3)
    # ox head
    m.loft("head", [(0, 192, -62), (0, 200, -80), (0, 196, -100), (0, 186, -118), (0, 179, -132)], [(58, 56), (66, 58), (56, 48), (42, 34), (36, 26)], hide, 16, 4)
    m.loft("jaw", [(0, 170, -80), (0, 162, -100), (0, 163, -122), (0, 165, -130)], [(50, 24), (42, 20), (33, 14), (22, 9)], hide, 12, 3)
    m.loft("head", [(0, 188, -122), (0, 183, -138), (0, 181, -142)], [(32, 16), (30, 15), (18, 9)], snout, 11, 3); m.loft("head", [(0, 176, -96), (0, 171.6, -133)], [(47, 6), (30, 5)], ink, 8, 3)
    for k in range(6): m.tuft("jaw", ((k - 2.5) * 7, 157, -112 + 2 * abs(k - 2.5)), ((k - 2.5) * .08, -1, -.1), 34 - 5 * abs(k - 2.5), 10, hide, (0, 0, .2))
    def grin(c):
        g = (((c.u * 9) % 1) < .10) | (np.abs(c.v - .5) < .06) | (c.v < .06) | (c.v > .94); return over(np.broadcast_to(rgb("#F0ECE0"), c.p.shape), rgb("#2A141C"), g * 1.)
    m.loft("head", [(-18, 172, -122), (-11, 172, -134.6), (0, 172, -138), (11, 172, -134.6), (18, 172, -122)], [(12, 4)] * 5, lambda c: over(np.broadcast_to(rgb("#F0ECE0"), c.p.shape), rgb("#2A141C"), ((((c.v * 9) % 1) < .12) | (np.abs(c.p[:, 1] - 172) < .7)) * 1.), 6, 4, up=(0, 1, 0))
    mirror(lambda s, n: (
        m.decal("head", (s * 7, 184.6, -142.6), (1, 0, 0), (0, 1, 0), 5, 3.4, ink), m.stick("head", (s * 10, 195, -94), (s * .66, .20, -1), 18, 13, lambda c: almond("#F4A8B4", "#30101C", "#FFE8EC", vertical=False, tilt=.24 * s)(c), d=4),
        m.cone("head", [(s * 4, 204, -112), (s * 18, 210, -106), (s * 32, 214, -90)], (12, 8), hide, 7, 3, mid=1), m.cone("head", [(s * 30, 196, -78), (s * 46, 194, -74), (s * 58, 186, -66)], (12, 20), hide, 8, 3, mid=.8),
        m.cone("head", [(s * 20, 220, -78), (s * 34, 234, -80), (s * 40, 250, -92), (s * 32, 264, -108)], 23, horn_, 10, 4, mid=1.3) if s < 0 else m.loft("head", [(20, 220, -78), (32, 232, -80), (37, 241, -85)], [23, 20, 17], horn_, 10, 3),                        # its left horn is cut off
        m.cone("head", [(s * 30, 212, -70), (s * 52, 220, -62), (s * 66, 234, -56), (s * 68, 250, -58)], 18, horn_, 9, 4, mid=1.2),
        limb(m, n + "_front_leg", [(s * 66, 166, -26), (s * 104, 150, -30), (s * 128, 102, -18), (s * 130, 58, -48), (s * 126, 26, -64)], [(78, 80), (78, 74), (54, 56), (62, 58), (42, 40)], arm, 15, 3, n + "_front_low", .5),
        m.cone(n + "_front_low", [(s * 134, 104, -4), (s * 146, 118, 14), (s * 150, 140, 28)], 26, arm, 8, 3, mid=1), paw(m, n + "_front_low", (s * 126, 26, -64), 36, arm, ivory, 4, 24, .34, 7), m.cone(n + "_front_low", [(s * 110, 20, -68), (s * 96, 16, -82), (s * 90, 6, -96)], 15, arm, 7, 2, mid=1.4, w1=.4)))
    disc = lambda c: over(np.broadcast_to(rgb("#F0E2E4"), c.p.shape), rgb("#B08C98"), 1. * (np.abs(np.hypot(c.u - .5, c.v - .5) - .27) < .06))
    def cup(c):
        r = np.hypot(c.u - .5, c.v - .5) * 2; return np.concatenate([over(over(np.broadcast_to(rgb("#F4E8EA"), c.p.shape), rgb("#A88492"), r < .52), rgb("#6A4452"), (r > .86) | (r < .22)), np.where(r < 1, 255., 0)[:, None]], 1)
    for k in range(8):
        f = (k - 3.5) / 3.5; s = 1 if f > 0 else -1; hi = k in (2, 3, 4, 5); az = math.radians(24 + 52 * abs(f)); r0 = np.array([s * (10 + 36 * abs(f)), 46, 62.]); o = np.array([s * math.sin(az), 0, math.cos(az)]); u = np.array([0, 1., 0])
        h = (150, 118, 66, 26)[int(abs(k - 3.5))]; ln = (118, 134, 146, 150)[int(abs(k - 3.5))]; e = r0 + o * ln
        p = [r0, r0 + o * ln * .45 - u * (18 if not hi else 4), e + u * h * .42, e - o * 6 + u * h * .96, e - o * 34 + u * (h * 1.16 + 8), e - o * 46 + u * (h * 1.02 - 6)]                        # up, then curling inwards
        P_ = tail(m, "t%d_" % k, p, [(48, 48), (44, 44), (36, 36), (27, 27), (18, 18), (8, 8)], hide, 5, 11, 4); L = len(P_) - 1
        for i in range(1, L, 1):
            t = unit(P_[i + 1] - P_[i - 1]); inn = -o + u * .55; inn = unit(inn - t * inn.dot(t)); sd = np.cross(t, inn); w = np.interp(i / L * 5, range(6), [48, 44, 36, 27, 18, 8]); b = "t%d_%d" % (k, min(4, int(i / L * 5)))
            for q in ((-1, 1) if i % 1 == 0 and w > 20 else (0,)):
                n_ = unit(inn + sd * q * .62); m.decal(b, P_[i] + n_ * (w / 2 + .9), sd - n_ * sd.dot(n_), t, w * .40, w * .40, cup, d=2)
    return m


def juubi():
    m = Beast(1.7, 10)
    T = ["#2E2620", "#574A3E", "#80705E", "#A8977F", "#CDBCA0"]
    def bark(c): return over(ramp(T, step(.46 + .30 * c.n[:, 1] + .22 * (fbm(c.p, 26, 1) - .5), 10)), rgb("#221A16"), .85 * lines(c.p * [1, .55, 1], 24, 4, .020))
    def leaf(c):                                                                                                         # tails like folded leaves, long creases crossing
        x = c.u * 2 * np.pi; k = np.abs(((c.v * 5 + .32 * np.sin(x)) % 1) - .5) > .478; j = np.abs(((c.v * 5 - .32 * np.sin(x) + .5) % 1) - .5) > .478
        return over(ramp(T, step(.46 + .26 * c.n[:, 1] + .20 * (fbm(c.p, 26, 2) - .5), 10)), rgb("#221A16"), .85 * (k | j))
    maw = lambda c: ramp(["#1A0408", "#4A0C10", "#8A1E1C"], np.clip(.55 - .5 * (c.p[:, 2] + 40) / 60 + .3 * (fbm(c.p, 10, 3) - .5), 0, 1)); ivory = lambda c: ramp(["#7E705C", "#C4B69C", "#EFE6D0"], step(.2 + .8 * c.v, 6))
    base(m, (0, 70, 60), (0, 150, 10), (0, 120, 110), (0, 104, 4), left_front_leg=(70, 160, 34), right_front_leg=(-70, 160, 34), left_rear_leg=(56, 60, 110), right_rear_leg=(-56, 60, 110))
    m.loft("body", [(0, 70, 176), (0, 92, 150), (0, 124, 104), (0, 146, 60), (0, 152, 26)], [(70, 64), (128, 116), (176, 158), (180, 160), (142, 136)], bark, 20, 4, caps=(True, True))
    m.loft("body", [(0, 40, 130), (0, 60, 70), (0, 90, 26)], [(90, 60), (130, 88), (110, 80)], bark, 16, 4, caps=(True, True))
    # the head: one eye over a mouth that opens from brow to throat
    m.loft("head", [(0, 172, 30), (0, 180, 4), (0, 178, -22), (0, 172, -40)], [(130, 120), (128, 104), (98, 74), (64, 46)], bark, 18, 4, caps=(False, True))
    m.loft("jaw", [(0, 96, 26), (0, 78, 0), (0, 70, -26), (0, 74, -44)], [(116, 58), (98, 46), (74, 34), (44, 20)], bark, 16, 4, caps=(False, True))
    m.ball("head", (0, 118, 12), (106, 116, 48), maw, 16, 8)
    mirror(lambda s, n: m.loft("head", [(s * 50, 176, 8), (s * 57, 134, 2), (s * 50, 96, 2), (s * 40, 80, -4)], [(26, 56), (20, 46), (16, 38), (12, 28)], bark, 10, 4, up=(0, 0, 1)))                                           # cheeks
    def eye(c):
        x, y = c.u * 2 - 1, c.v * 2 - 1; r = np.hypot(x, y); t = np.arctan2(y, x); col = np.broadcast_to(rgb("#C02A22"), (len(x), 3)).copy(); col = over(col, rgb("#F06A48"), .5 * (r < .34)); k = np.zeros(len(x), bool)
        for q in (.34, .60, .86): k |= np.abs(r - q) < .035
        for i in range(9):
            q = (.34, .60, .86)[i % 3]; a = i * 2 * math.pi / 9 + (i % 3) * .5; k |= np.hypot(x - q * math.cos(a), y - q * math.sin(a)) < .085; k |= (np.abs(np.hypot(x - q * math.cos(a), y - q * math.sin(a)) - .12) < .025) & (np.sin(t - a) > 0)
        col = over(col, rgb("#120406"), (k | (r < .13) | (r > .95)) * 1.); return np.concatenate([col, np.where(r < 1, 255., 0)[:, None]], 1)
    m.ball("head", (0, 183, -37), (54, 52, 30), flat("#1A1210"), 16, 7); c, n_ = m.on("head", (0, 183, -30), (0, .05, -1)); m.decal("head", c + (0, 0, -1.4), (-1, 0, 0), (0, 1, .05), 42, 42, eye, d=4)
    for i in range(8):                                                                                                    # rays of cracked hide round the eye
        a = i * math.pi / 4 + .39; q = np.array([math.cos(a), math.sin(a), 0]); m.cone("head", [(0, 183, -41) + q * 25, (0, 183, -40) + q * 36 + (0, 0, 4), (0, 183, -32) + q * 47 + (0, 0, 8)], (9, 6), flat("#1A1210"), 5, 2, mid=1)
    for i in range(15):                                                                                                   # rows of needle teeth
        f = (i - 7) / 7; x = 46 * f; z = -40 + 30 * f * f
        m.cone("head", [(x, 156 - 13 * f * f, z), (x * .97, 142 - 13 * f * f, z - 2), (x * .92, 126 - 6 * f * f - 7 * (i % 2), z + 2)], 8.4, ivory, 5, 2, mid=1.1); m.cone("jaw", [(x * .82, 81 + 9 * f * f, z + 1), (x * .80, 95 + 8 * f * f, z - 1), (x * .76, 108 + 3 * f * f + 7 * (i % 2), z + 3)], 7.6, ivory, 5, 2, mid=1.1)
        if i % 2: m.cone("head", [(x * .84, 152 - 12 * f * f, z + 11), (x * .8, 134, z + 10), (x * .76, 120, z + 13)], 7, ivory, 5, 1); m.cone("jaw", [(x * .7, 86 + 8 * f * f, z + 12), (x * .7, 98, z + 11), (x * .68, 110, z + 13)], 6.6, ivory, 5, 1)
    for i in range(19):                                                                                                   # the crown of thorns on head and back
        a = i * 2.4; r = 10 + 3.2 * i % 46; x = r * math.cos(a) * 1.1; z = 10 + r * math.sin(a) * 1.0 + (i % 4) * 6; h = 86 - 1.15 * r - 2 * (i % 5)
        p = np.array([x, 214 - .012 * r * r, z]); o = np.array([x * .010, 1, .12 + .004 * z]); m.cone("head" if z < 34 else "body", [p + (0, -14, 0), p + o * h * .5, p + o * h * (1, 1, 1) + (0, 0, 9)], (22, 17), bark, 7, 3, mid=.95)
    mirror(lambda s, n: (
        # long arms, the elbows high like a spider's
        limb(m, n + "_front_leg", [(s * 58, 158, 40), (s * 100, 184, 22), (s * 134, 176, 0), (s * 144, 104, -20), (s * 142, 26, -36)], [(74, 72), (54, 54), (42, 44), (34, 36), (28, 28)], bark, 13, 4, n + "_front_low", .5),
        m.cone(n + "_front_low", [(s * 138, 184, 4), (s * 150, 204, 14), (s * 156, 230, 26)], 26, bark, 7, 3, mid=1), paw(m, n + "_front_low", (s * 142, 24, -34), 32, bark, ivory, 5, 32, .36, 12), m.cone(n + "_front_low", [(s * 130, 18, -36), (s * 114, 14, -50), (s * 108, 4, -66)], 13, bark, 7, 2, mid=1.4, w1=.4),
        limb(m, n + "_rear_leg", [(s * 46, 70, 112), (s * 88, 74, 92), (s * 98, 40, 108), (s * 96, 14, 96)], [(78, 80), (58, 58), (36, 36), (28, 28)], bark, 12, 3, n + "_rear_low", .67), paw(m, n + "_rear_low", (s * 96, 16, 94), 28, bark, ivory, 4, 20, .32, 9)))
    for k in range(10):                                                                                                   # ten blades standing over it
        f = (k - 4.5) / 4.5; b = k % 2; x0 = f * 62; x1 = f * 150; h = 392 - 86 * f * f - 26 * b
        p = [(x0, 128 - 18 * abs(f), 112 + 22 * b), (x0 * 1.3 + f * 34, 132, 176 + 34 * b), (x1 * 1.02, 206, 224 + 36 * b), (x1 * 1.12, 300 - 50 * f * f, 210 + 34 * b), (x1 * .98, h, 160 + 30 * b)]
        tail(m, "t%d_" % k, p, [(30, 28), (42, 34), (54, 36), (44, 28), (2, 2)], leaf, 4, 9, 4)
    return m


def register(d):
    for f in (shukaku, isobu, son_goku, saiken, chomei, gyuki, juubi): d[f.__name__] = f
