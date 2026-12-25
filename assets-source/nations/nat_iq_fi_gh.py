"""Iraqi (Mesopotamian), Finnish and Ghanaian models."""
from nat_kit import *  # noqa: F401,F403
from nat_kit import P as Pt
from nat_eg_ir_mx import bands, LAPIS
from nat_cn_ps import scaled

BRICK = lambda c: np.asarray(Pt("#8E6238", "#C0905A", "#E0BC86", "#F6DEB4", lo=.48, sz=7, amp=.6)(c), float)[:, :3] * np.where(((c.p[:, 1] / 7) % 1 < .12) | ((((c.p[:, 0] + c.p[:, 2]) / 16 + .5 * (np.floor(c.p[:, 1] / 7) % 2)) % 1) < .06), .72, 1.)[:, None]
BLUEB = lambda c: np.asarray(Pt("#0E2468", "#1E46A8", "#3E78D8", "#9CC8FF", lo=.46, sz=6)(c), float)[:, :3] * np.where(((c.p[:, 1] / 6) % 1 < .12) | ((((c.p[:, 0] + c.p[:, 2]) / 13 + .5 * (np.floor(c.p[:, 1] / 6) % 2)) % 1) < .07), .7, 1.)[:, None]
RELIEF = Pt("#9A8464", "#C8B08A", "#E8D6B0", "#FFF8E0", lo=.5, sz=8, amp=.45)
CLAYP = Pt("#7A4E30", "#B07C50", "#D8A878", "#F4D4A8", lo=.48, sz=6)
HAIR = Pt("#120A06", "#2E1C10", "#56382050"[:7], sz=3)
BIRCH = lambda c: over(np.asarray(Pt("#C8C4B8", "#ECE8DE", "#FFFFFF", lo=.5, sz=6, amp=.4)(c), float)[:, :3], rgb("#26221E"), ((noise(c.p * np.array([.5, 2.2, .5]), 6, 4) > .74)) * .9)
PINE = Pt("#5A3A1E", "#94683A", "#C89A5E", "#ECC890", an=(1, 1, .25), sz=4, lo=.45)
KENTE = [flat(c) for c in ("#E8A81E", "#1E7A3E", "#C8281E", "#16120E")]


def cuneiform(ground, ink, step=7.):
    def f(c):
        x = np.where(np.abs(c.n[:, 0]) > .6, c.p[:, 2], c.p[:, 0]) / step; y = c.p[:, 1] / step; cx, cy = np.floor(x), np.floor(y); h = np.modf(np.abs(np.sin(cx * 12.99 + cy * 78.23) * 43758.5))[0]; u, v = x - cx, y - cy
        k = np.where(h > .55, (np.abs(u - .5) < .10 + .22 * (v > .62)) & (v > .12) & (v < .9), np.where(h > .2, (np.abs(v - .5) < .09 + .2 * (u < .34)) & (u > .1) & (u < .92), (np.abs(u - v) < .16) & (u > .15) & (u < .8))); return over(np.asarray(ground(c), float)[:, :3], rgb(ink), k * .85)
    return f


# ------------------------------------------------------------------ Iraq
def enkidu():
    """Enkidu, the wild man made of clay: hair to the waist, a beard in ringlets, horns of the steppe, hide and a cedar club."""
    m, b = new(401, 1.3); sk = Pt("#8A5230", "#B87A4C", "#DCA274", "#F6CCA0", lo=.48, sz=6, amp=.4); p = Man(m, sk, HAIR, sk, eye="#6A9A2E"); h = p.h; p.cap(40, n=8); p.beard(26, w=17, n=7); hide = Pt("#6A4420", "#A06E38", "#CC9A5C", "#F0CC90", sz=4, lo=.4); p.skirt(hide, (27, 35), 15, 12, None, .8); m.box("body", p.at(0, 42, 0), (31, 5, 21), Pt("#4A2A14", "#7E5026"))
    for q in (1, -1):
        m.loft("head", [h.o + (q * 9, 22, -2), h.o + (q * 19, 30, -2), h.o + (q * 18, 43, -5)], [(7, 7), (5.6, 5.6), (2, 2)], Pt("#5A4A34", "#A8946E", "#E8DCB8", v=.4), seg=7, fine=1); p.leg(q, (q * 9, 20, -4), (q * 8.6, 3, 1), sk, hide); a = At(m, "body", p.at(q * 17, 69, 0)); [a.spike((q * i * 2, 2, -5 + i * 5), (q, -.4, 0), 14, 9, hide, 3, .5) for i in range(3)]
    m.loft("body", [p.at(15, 70, -7), p.at(0, 54, -11), p.at(-13, 44, -9)], [(7, 3)] * 3, hide, up=(0, 0, -1), seg=5, fine=1); [m.ball("body", p.at(x, 66 - abs(x) * -.3, -11), (4, 4, 3), LAPIS if i % 2 else GOLDP) for i, x in enumerate((-8, -4, 0, 4, 8))]
    p.arm(1, (28, 48, -4), (24, 34, -16), sk, w=(15, 12, 10), cuff=hide); n, H = p.arm(-1, (-28, 50, -4), (-26, 42, -22), sk, w=(15, 12, 10), cuff=hide); m.loft(n, [H + (0, -4, 8), H + (0, 8, -8), H + (0, 30, -26), H + (0, 38, -32)], [(6, 6), (8, 8), (15, 15), (9, 9)], WOOD, seg=10, fine=2); a = At(m, n, H + (0, 24, -21)); ring(5, 1, lambda i, t, x, z, d: a.spike((x * 6, z * 5, z * 4), (x, z * .8, z * .5), 8, 4, IRON, 2, 1)); return m


def lamassu():
    """A lamassu of Nineveh: a king's bearded head in the horned crown, eagle's wings, a bull's five-legged body."""
    m, b = new(403, 1.1); B_ = At(m, "root", (0, 0, 0)); st = RELIEF; feather = Pt("#8A7452", "#C0A67C", "#E8D4AC", "#FFF6DC", v=-.35, lo=.6, sz=3); curl = bands(Pt("#4A3A5E", "#6E5A8A"), Pt("#2A2040", "#443660"), 1, 5.)
    B_((0, 4, 14), (54, 8, 120), BRICK); m.loft("root", [(0, 66, 66), (0, 68, 40), (0, 68, 4), (0, 74, -26), (0, 92, -34)], [(32, 36), (40, 44), (40, 44), (42, 50), (30, 36)], st, fine=3)
    for q in (1, -1):
        for z in (-28, 56): m.loft("root", [(q * 13, 56, z + 4), (q * 13, 34, z + (0 if z < 0 else 7)), (q * 13, 12, z - 2)], [(17, 20), (12, 13), (11, 12)], st, seg=5, fine=2); B_((q * 13, 10, z - 4), (14, 7, 17), st)
        n = ("left" if q > 0 else "right") + "_wing"; m.bone(n, "root", (q * 20, 78, -14))
        for row, (cnt, l, y) in enumerate(((9, 74, 0), (8, 52, -4), (7, 28, -8))):
            for i in range(cnt): f = i / (cnt - 1); d = unit((q * .12, .25 + 1.05 * (1 - f), .55 + .7 * f)); o = np.array([q * (21 + row * 1.6), 84 + y - f * 18, -16 + f * 6]); m.blade(n, [o, o + d * l * .5, o + d * l], 11, unit(np.cross(d, (q, 0, 0))), feather)
        [m.ball(n, (q * 24, 80 - i * 8, -18 + i * 3), (11, 13, 14), st) for i in range(3)]
    for i in range(4): B_((0, 62 - i * 6, -48 + i * 2), (30 - i * 3, 5, 10), curl)
    m.bone("head", "root", (0, 100, -36)); h = At(m, "head", (0, 100, -38)); h((0, 14, 0), (26, 27, 26), st); h((0, 12, -14), (5, 9, 4), st); h((0, 6, -13.4), (11, 2.4, 2), flat("#8E5A48")); h((0, 14, 9), (32, 26, 16), curl)
    for q in (1, -1): h((q * 6.8, 21.4, -13.4), (10, 2.8, 2), INK); h.m.decal("head", h.o + (q * 6.6, 16.4, -13.4), (-1, 0, 0), (0, 1, 0), 8, 6, picture("#FFFFFF", lambda x, y, r: [("#1E46A8", r < .62), ("#0A0A10", r < .32)], "#1A140E", .14)); h((q * 14, 8, -2), (4, 16, 8), curl); [m.loft("head", [h.o + (q * 13, 30 + k * 6, 0), h.o + (q * 17, 33 + k * 6, -8), h.o + (q * 8, 37 + k * 6, -15)], [(5, 5), (4.6, 4.6), (2, 2)], GOLDP, seg=6, fine=1) for k in range(2)]
    for i in range(6): h((0, -i * 5 + 1, -10 - (2 - i * .5)), (22 - i * 1.4, 4.6, 11), curl)
    h((0, 34, 0), (27, 18, 26), LAPIS); h((0, 28, 0), (28, 4, 27), GOLDP); h((0, 44, 0), (28.6, 4, 27.6), GOLDP); ring(14, 1, lambda i, a, x, z, t: h.spike((x * 12, 46, z * 12), (x * .2, 1, z * .2), 11, 6, GOLDP, 3, .6)); ring(10, 1, lambda i, a, x, z, t: h((x * 14, 36, z * 14), (6, 6, 1.6), GOLDP, (0, t, 45))); return m


def bull():
    """Gugalanna, the Bull of Heaven: lapis hide sown with stars, horns of gold, the ground dying under its hooves."""
    m = voxkit.Beast(1.2, 405); night = lambda c: over(np.asarray(Pt("#0A1238", "#1A2C78", "#3452B8", "#8AAAF0", lo=.44, sz=7)(c), float)[:, :3], rgb("#FFF2B0"), (noise(c.p, 1.7, 9) > .84) * 1.); eye = picture("#FFF2A0", lambda x, y, r: [("#F08A1E", r < .66), ("#100804", r < .3)], "#060A1E", .26); h, j = beast4(m, night, night, GOLDP, eye); mane = glow("#3A2AA8", "#7A8AF8", "#F0F4FF", v=.5, lo=.1); n = At(m, "body", (0, 92, -48))
    h((0, 2, -28), (24, 18, 18), night); h((0, -1, -38), (22, 13, 6), Pt("#C8882A", "#F6CE6A", "#FFF6C8")); [h((q * 5.4, 0, -41.6), (4, 4, 1.6), INK) for q in (1, -1)]; ring(9, 1, lambda i, a, x, z, t: h((x * 6, -5 + z * 6, -43), (4.8, 2.4, 2.4), GOLDP, (0, 0, -t)))
    for q in (1, -1): m.loft("head", [h.o + (q * 14, 17, -6), h.o + (q * 36, 22, -8), h.o + (q * 46, 42, -18), h.o + (q * 38, 60, -28)], [(12, 12), (11, 11), (8, 8), (2, 2)], bands(GOLDP, LAPIS, 1, 12., .8), seg=9, fine=2)
    m.decal("head", h.o + (0, 14, -24.4), (-1, 0, 0), (0, 1, 0), 14, 14, picture("#1A2C78", lambda x, y, r: [("#FFD85A", (np.abs(x) + np.abs(y) < .55) | (np.maximum(np.abs(x), np.abs(y)) < .36))], "#1A2C78", 0))
    for q, x, z in (("front", 19, -34), ("rear", 18.6, 52)):                                  # hooves, not paws
        for t, nm in ((1, "left"), (-1, "right")): bn = "%s_%s_low" % (nm, q); m.solids[:] = [o for o in m.solids if not (o["bone"] == bn and o["c"][1] < 9)]; f = At(m, bn, (t * x, 0, z)); f((0, 10, 1), (18, 8, 19), night); [f((k * 4.7, 4, -1), (8.6, 8.4, 21), GOLDP) for k in (1, -1)]
    for i in range(12): a = (i - 5.5) * .36; n.spike((math.sin(a) * 21, 6 + math.cos(a) * 20, 2 + (i % 2) * 10), (math.sin(a) * .5, math.cos(a), .8), 26, 13, mane, 4, .5)
    V.tail(m, "tl", [(0, 90, 62), (0, 78, 80), (0, 50, 86), (0, 34, 92)], [(8, 8), (6, 6), (6, 6), (14, 14)], night, 3); [At(m, "tl2", (0, 34, 92)).spike((0, 0, 0), (k * .3, -1, .2), 18, 8, mane, 4) for k in (-1, 0, 1)]; return m


def tiamat():
    """Tiamat, the salt sea: a horned dragon rearing out of a whirl of water, wings like sails."""
    m = voxkit.Beast(1.1, 407); m.bone("root", None, (0, 0, 0)); sc = scaled(["#0A2A3E", "#0E5A6E", "#1E9A9E", "#7CE0CC", "#F0FFF0"], ("#5A3A7A", "#9A6AC0", "#E0B8F8"), 9); fin = Pt("#4A1E6E", "#8A3EB8", "#D880F0", "#FFE0FF", v=.5, lo=.12, sz=4); horn = GOLDP; pts = [(0, -10, 40), (30, 26, 46), (22, 66, 14), (-8, 100, 6), (-4, 136, 12), (0, 160, -8)]; m.chain("nk", "root", pts[:5]); F = spline(pts, 8); W = lambda f: 58 - 30 * f
    for i in range(5): m.loft("nk%d" % i, [F[k] for k in range(i * 8, i * 8 + 9, 2)], [(W((i + q / 4) / 5),) * 2 for q in range(5)], sc, up=(0, 0, 1), seg=4, fine=3)
    for k in range(3, 39, 3): T_ = unit(F[min(k + 1, 40)] - F[k - 1]); back = unit(np.cross((1, 0, 0), T_)); back = back if back[2] > 0 else -back; At(m, "nk%d" % min(4, k // 8), F[k]).spike(back * W(k / 40) * .44, back + (0, .7, 0), 24, 14, fin, 3, .3)
    for q, n in ((1, "left_wing"), (-1, "right_wing")):
        o = np.array([q * 16 + 2, 98, 10.]); m.bone(n, "nk2", o); w = o + (q * 54, 46, 16); m.loft(n, [o, o + (q * 28, 30, 6), w], [(11, 11), (9, 9), (7, 7)], sc, seg=9, fine=1)
        for i in range(5): a = math.radians(-20 + i * 28); t = w + np.array([q * math.cos(a) * (66 - i * 5), math.sin(-a) * (74 - i * 4) , 12]); m.loft(n, [w, (w + t) / 2 + (0, 5, 0), t], [(5, 5), (4, 4), (2, 2)], horn, seg=12, fine=1); m.blade(n, [w + (0, -2, 1), (w + t) / 2 + (-q * 6, -8, 1), t + (-q * 12, -6, 1)], 30, unit((math.sin(a), math.cos(a) * q, 0)), fin)
        At(m, n, w).spike((0, 0, 0), (0, 1, -.5), 16, 7, horn, 4, 1)
    m.bone("head", "nk4", pts[-1]); m.bone("jaw", "head", pts[-1]); h, j = At(m, "head", pts[-1]), At(m, "jaw", pts[-1]); h((0, 5, -4), (34, 23, 28), sc); h((0, 3, -28), (26, 14, 28), sc); h((0, 7, -26), (14, 8, 30), sc, (8, 0, 0)); h((0, 0, -44), (21, 11, 9), sc); h((0, -6.4, -28), (20, 2, 30), flat("#7A1A3A")); j((0, -14, -10), (28, 9, 22), sc); j((0, -15, -32), (20, 6, 28), sc); j((0, -11, -30), (13, 2, 26), flat("#E0507A")); m.ball("jaw", j.o + (0, -5, -26), (13, 9, 13), glow("#2AC8E8", "#C8FFFF", "#FFFFFF")); eye = picture("#F8D8FF", lambda x, y, r: [("#C83AF0", r > .5), ("#0A0A10", np.abs(x) < .18)], "#0A0A1E", .3)
    for s in (1, -1):
        h((s * 12, 11, -15), (13, 9, 6), INK, (0, -s * 26, -s * 12)); look(h, s, (14, 10.6, -18), 34, 15, 12, 8, eye); m.loft("head", [h.o + (s * 11, 15, 2), h.o + (s * 23, 26, 14), h.o + (s * 21, 46, 20), h.o + (s * 12, 58, 14)], [(9, 9), (8, 8), (5, 5), (2, 2)], horn, seg=9, fine=1)
        for a, l in ((.8, 32), (.3, 36), (-.2, 32), (-.7, 24)): h.spike((s * 16, 3 + a * 6, 2), (s, a, .6), l, 12, fin, 4, .25)
        for x, z, l in ((9, -45, 15), (10.6, -37, 7), (11.4, -29, 7), (11.6, -21, 6)): h.spike((s * x, -5, z), (0, -1, 0), l, 4.4, IVORY, 3, 1)
        for x, z, l in ((8, -42, 9), (8.8, -34, 6), (9, -26, 6)): j.spike((s * x, -12, z), (0, 1, 0), l, 3.8, IVORY, 3, 1)
    m.bone("sea", "root", (0, 0, 0)); w = At(m, "sea", (0, 0, 0)); sea = alpha(glow("#0A3A6E", "#1E8AB8", "#9CE8F0", "#FFFFFF", v=.5, lo=.2), .88)
    for r, n, l in ((34, 12, 34), (52, 16, 26), (72, 20, 16)): ring(n, 1, lambda i, a, x, z, t: w.spike((x * r, -4, z * r), (x * .5 + z * .7, .9, z * .5 - x * .7), l * (1 + .3 * (i % 2)), 19, sea, 4, .5))
    return m


def ziggurat():
    """The ziggurat of Ur with the blue shrine on top, three stairs, palms at its corners. Top at y 74; half-width 100."""
    m, b = new(409, .5); z = At(m, "root", (0, 0, 0))
    for y, w, h in ((14, 200, 28), (39, 146, 22), (60, 96, 20)):
        z((0, y, 0), (w, h, w), BRICK); z((0, y + h / 2, 0), (w + 4, 4, w + 4), BLUEB); n = int(w / 22)
        for i in range(n): u = (i + .5) * w / n - w / 2; [z(o, s, BRICK) for o, s in (((u, y - 1, -w / 2 - 1.6), (8, h - 4, 5)), ((u, y - 1, w / 2 + 1.6), (8, h - 4, 5)), ((-w / 2 - 1.6, y - 1, u), (5, h - 4, 8)), ((w / 2 + 1.6, y - 1, u), (5, h - 4, 8)))]
    for i in range(16): z((0, i * 4.4 + 2, -132 + i * 5.4), (30, 5, 12), RELIEF); [z((q * 18, i * 4.4 + 6, -132 + i * 5.4), (6, 13, 12), BRICK) for q in (1, -1)]
    for q in (1, -1): [z((q * (98 - i * 8), i * 3.6 + 2, -108), (10, 7.2, 16), RELIEF) for i in range(8)]
    m.bone("star", "root", (0, 130, 0)); s = At(m, "star", (0, 130, 0)); g = glow("#F0A81E", "#FFE27A", "#FFFFFF"); ring(8, 1, lambda i, a, x, zz, t: s.spike((x * 6, zz * 6, 0), (x, zz, 0), 26 if i % 2 == 0 else 17, 10, g, 5, .7)); s((0, 0, 0), (16, 16, 8), g, (0, 0, 22)); s((0, 0, 0), (16, 16, 8), g, (0, 0, 67))
    for qx in (1, -1):
        for qz in (1, -1):
            o = np.array([qx * 82, 28, qz * 82]); m.loft("root", [o, o + (qx * 3, 24, 0), o + (qx * 5, 46, qz * 2)], [(9, 9), (7, 7), (6, 6)], WOOD, seg=8, fine=1); t = At(m, "root", o + (qx * 5, 46, qz * 2)); ring(8, 1, lambda i, a, x, zz, tt: m.blade("root", [t.o, t.o + (x * 17, 8, zz * 17), t.o + (x * 32, -7, zz * 32)], 9, (zz, 0, -x), Pt("#1E5A1E", "#4A9A34", "#A8D86A", lo=.4)))
            z((qx * 40, 80, qz * 40), (12, 18, 12), BLUEB); z((qx * 40, 91, qz * 40), (15, 4, 15), GOLDP); [z.spike((qx * 40, 92, qz * 40), (k * .2, 1, 0), 16, 8, glow("#E8500E", "#FFB52A", "#FFF6B0"), 4) for k in (-1, 0, 1)]
    return m


def tablet():
    """A clay tablet of the law, baked, cut full of wedges, with the seal of the scales."""
    m, b = new(411, 1.8, ("slab", (0, 40, 0))); s = At(m, "slab", (0, 40, 0)); cl = cuneiform(CLAYP, "#4A2814", 6.4); s((0, 0, 0), (40, 56, 9), cl); s((0, 0, 0), (44, 48, 7), cl); s((0, 30, 0), (30, 6, 7), CLAYP); s((0, -30, 0), (30, 6, 7), CLAYP)
    for q in (1, -1): s((0, 19, q * 5), (2, 13, 1.6), GOLDP); s((0, 24, q * 5), (22, 2, 1.6), GOLDP); [s((k * 10, 18, q * 5), (8, 2, 1.6), GOLDP) for k in (1, -1)]; [s((k * 10, 21, q * 5), (1, 6, 1), GOLDP) for k in (1, -1)]
    g = glow("#E8901E", "#FFD85A", "#FFFFFF"); ring(12, 1, lambda i, a, x, z, t: s((x * 34, z * 40, 0), (3, 9, 3), g, (0, 0, -t))); return m


# ------------------------------------------------------------------ Finland
def kantele():
    """The kantele Väinämöinen made of a giant pike's jaw, strung with a maiden's hair."""
    m, b = new(421, 1.5, ("body", (0, 14, 0))); k = At(m, "body", (0, 14, 0)); bone_ = Pt("#8E8468", "#C8BE9C", "#F0E8CC", "#FFFFFF", lo=.5, sz=5); wave = [(-52, 0, 8), (-26, 3, 4), (10, 5, -2), (40, 6, -12), (56, 14, -18)]
    m.loft("body", [k.o + p for p in wave], [(15, 6), (28, 9), (34, 10), (22, 9), (7, 6)], bone_, seg=9, fine=2); [k.spike((-44 + i * 9, 5, 12 - i * 1.4 + 5), (.1, 1, .3), 11 + 3 * (i % 3), 5, IVORY, 3, 1) for i in range(10)]; k((-48, 5, 5), (6, 8, 22), PINE)
    for i in range(7): z = -8 + i * 3.6; L = 78 - i * 5; k((-46 + L / 2, 10, z), (L, .9, .9), glow("#F0C84A", "#FFF6C0")); k((-46 + L, 11, z), (3, 7, 2.4), BIRCH)
    k((4, 9.6, -2), (11, 1, 11), INK, (0, 45, 0)); m.bone("notes", "root", (0, 14, 0)); w = At(m, "notes", (0, 14, 0)); g = glow("#2A8AE8", "#9CE0FF", "#FFFFFF")
    for i in range(6): a = i * 1.05; o = (58 * math.cos(a), 12 + 7 * (i % 3), 40 * math.sin(a)); w(o, (7, 5, 3), g, (0, 0, 20)); w((o[0] + 3, o[1] + 8, o[2]), (1.6, 17, 1.6), g); w((o[0] + 6, o[1] + 15, o[2]), (7, 3, 1.6), g, (0, 0, -26))
    return m


def note():
    """A sung word: rings of runes flying to -z."""
    m, b = new(423, 1.); g = alpha(glow("#1E7AE0", "#8ADCFF", "#FFFFFF"), .85)
    for k, (r, z) in enumerate(((13, 14), (21, 0), (29, -14))): ring(12 + k * 4, 1, lambda i, a, x, y, t: b((x * r, 30 + y * r, -z), (r * 6.4 / (12 + k * 4) * .8, 3, 3), g, (0, 0, -t)) if i % 3 else b.spike((x * r, 30 + y * r, -z), (x, y, 0), 10, 5, g, 3))
    return m


def swamp():
    """The mire a rival is sung into: black water, moss, cotton grass, stumps, and the hands of those already under."""
    m, b = new(425, 1.); mud = Pt("#12100C", "#2A2418", "#4A4028", "#7A6E48", lo=.42, sz=9); moss = Pt("#1E3A16", "#3E6A26", "#6EA03E", "#B0D870", lo=.42, sz=5); rg = np.random.default_rng(12); pool = alpha(glow("#0A0E0C", "#1A2A22", "#4A7A5E", lo=.5, sz=12), .94); b((0, 1.4, 0), (96, 3, 70), pool); b((0, 1.4, 0), (70, 3, 96), pool); b((0, 1.2, 0), (86, 2.6, 86), pool)
    for i in range(26): a = i * .2417 + rg.uniform(-.1, .1); r = rg.uniform(47, 58); w = rg.uniform(15, 25); b((math.cos(a) * r, 2.6, math.sin(a) * r), (w, rg.uniform(5, 10), w * .8), moss if i % 3 else mud, (0, rg.uniform(0, 90), 0))
    for i in range(16):
        a, r = rg.uniform(0, 6.28), rg.uniform(40, 58); x, z = math.cos(a) * r, math.sin(a) * r; hgt = rg.uniform(18, 32); b((x, hgt / 2 + 3, z), (1.2, hgt, 1.2), moss, (rg.uniform(-8, 8), 0, rg.uniform(-8, 8))); m.ball("root", (x, hgt + 4, z), (6, 7, 6), flat("#F6F2E8"))
    for i, (x, z, t) in enumerate(((-22, 16, 20), (20, 24, -30), (6, -26, 5), (-28, -18, 70), (30, -8, 120))):
        n = "hand%d" % i; m.bone(n, "root", (x, 0, z)); c = At(m, n, (x, 0, z)); g = Pt("#26301E", "#465638", "#7A8C62", sz=4); m.loft(n, [(x, -2, z), (x + 1, 12, z), (x, 24, z)], [(7, 7), (6, 6), (8, 6)], g, seg=6, fine=1); [c.spike((k * 2.4, 24, 0), (k * .22, 1, -.3 - .1 * (i % 2)), 13, 3.4, g, 4, 1) for k in (-1.5, -.5, .5, 1.5)]; c.spike((4, 19, 0), (1, .6, -.2), 9, 3.4, g, 3, 1)
    m.ball("root", (46, 8, 30), (17, 18, 17), WOOD); b((46, 17.4, 30), (12, 1.4, 12), Pt("#B08A54", "#E0C08A")); return m


def sauna():
    """The sauna stove: hot stones in an iron crib, birch whisk, ladle and bucket, steam."""
    m, b = new(427, 1.2); st = Pt("#2E2A2C", "#56504E", "#86807A", "#B8B2A8", lo=.42, sz=6); rg = np.random.default_rng(3); deck = PINE
    for i in range(9): b(((i - 4) * 12, 2, 0), (11.4, 4, 100), deck)
    b((0, 20, 0), (42, 34, 38), IRON); b((0, 18, -19), (24, 18, 3), INK); [b(((i - 1) * 7, 18, -20.6), (3, 16, 2), IRON) for i in range(3)]; b((0, 14, -19.6), (20, 8, 2), glow("#E8500E", "#FFB52A", "#FFF6B0")); b((0, 38, 0), (46, 4, 42), IRON)
    for i in range(26): r = 17 * math.sqrt(1 - (i // 9) * .3); a = i * 2.4; m.ball("root", (math.cos(a) * r * (.3 + .7 * ((i * 7) % 9) / 8), 43 + (i // 9) * 7, math.sin(a) * r * (.3 + .7 * ((i * 7) % 9) / 8)), tuple(rg.uniform(10, 15, 3)), st)
    for q in (1, -1): m.loft("root", [(q * 46, 2, 40), (q * 46, 20, 40)], [(24, 24), (24, 24)], BIRCH, seg=9, fine=1); b((q * 46, 21, 40), (17, 1.4, 17), Pt("#C89A5E", "#ECC890"))
    b((-40, 13, -18), (20, 18, 20), PINE); b((-40, 22, -18), (15, 1.6, 15), glow("#2A8AC8", "#A8E8FF")); [b((-40, y, -18), (21.4, 2.4, 21.4), IRON) for y in (8, 18)]; m.loft("root", [(-40, 24, -18), (-32, 36, -8), (-22, 50, 4)], [(3, 3)] * 3, PINE, seg=9, fine=1)
    w = At(m, "root", (40, 6, -16)); m.loft("root", [(40, 6, -28), (40, 8, -16)], [(5, 5)] * 2, BIRCH, seg=4, fine=1); rg2 = np.random.default_rng(7); [w.spike((rg2.uniform(-3, 3), rg2.uniform(0, 6), 2), (rg2.uniform(-.6, .6), rg2.uniform(0, .5), 1), rg2.uniform(18, 30), 7, Pt("#2E6A1E", "#5EA834", "#B0E070"), 4, .5) for _ in range(18)]
    m.bone("steam", "root", (0, 56, 0)); s = At(m, "steam", (0, 56, 0)); f = alpha(glow("#C8D8E4", "#F4FAFF", "#FFFFFF", sz=8), .5)
    for i in range(16): a = i * 2.4; r = 8 + i * 2.6; s((math.cos(a) * r, 6 + i * 4.4, math.sin(a) * r), (14 + i * 1.6, 12 + i, 14 + i * 1.6), f, (0, i * 31, 0))
    return m


def sampo():
    """The Sampo Ilmarinen forged: a mill with a bright-painted lid of stars, grinding flour, salt and gold from three spouts."""
    m, b = new(429, 1.2, ("lid", (0, 62, 0))); copper = Pt("#5A2410", "#A04A22", "#DC7C44", "#FFC89A", lo=.42, sz=4); night = lambda c: over(np.asarray(Pt("#101A4A", "#1E3A8E", "#3E6AD0", lo=.45, sz=6)(c), float)[:, :3], rgb("#FFFFFF"), (noise(c.p, 1.5, 5) > .85) * 1.)
    for i in range(3): a = i * 2.094; m.loft("root", [(math.sin(a) * 34, 0, math.cos(a) * 34), (math.sin(a) * 26, 14, math.cos(a) * 26), (math.sin(a) * 18, 28, math.cos(a) * 18)], [(9, 9), (8, 8), (10, 10)], BIRCH, seg=6, fine=1)
    for y, r, p in ((26, 26, IRON), (33, 32, copper), (42, 34, copper), (51, 32, copper), (57, 35, GOLDP)): [b((0, y, 0), (r * 1.7, 7.6, r * 1.0), p, (0, t, 0)) for t in (0, 60, 120)]
    ring(12, 1, lambda i, a, x, z, t: b((x * 31, 42, z * 31), (7, 12, 3), (GOLDP, LAPIS)[i % 2], (0, t, 45 if i % 2 else 0)))
    for i, col in enumerate((Pt("#D8C08A", "#F8ECC8"), Pt("#C8D4E0", "#FFFFFF"), GOLDP)):
        a = i * 2.094 + 1.047; x, z = math.sin(a), math.cos(a); m.loft("root", [(x * 26, 40, z * 26), (x * 44, 36, z * 44), (x * 50, 27, z * 50)], [(13, 11), (12, 10), (11, 10)], copper, seg=6, fine=2); [b.spike((x * 52 + k * z * 3, 26, z * 52 - k * x * 3), (0, -1, 0), 22, 5, col, 3, 1) for k in (-1, 0, 1)]; [m.ball("root", (x * 52, 3 + 4 * k, z * 52), (26 - k * 8, 8, 26 - k * 8), col) for k in range(3)]
    l = At(m, "lid", (0, 62, 0))
    for y, r in ((2, 34), (8, 29), (14, 21), (19, 12)): [l((0, y, 0), (r * 1.7, 6.6, r), night, (0, t, 0)) for t in (0, 60, 120)]
    ring(9, 1, lambda i, a, x, z, t: l.spike((x * 30, 6, z * 30), (x, .6, z), 11, 8, GOLDP, 3, .5)); l.spike((0, 20, 0), (0, 1, 0), 20, 9, glow("#8ADCFF", "#FFFFFF"), 5); m.loft("lid", [(24, 74, 0), (44, 82, 0), (46, 94, 0)], [(5, 5), (5, 5), (6, 6)], BIRCH, seg=8, fine=1); m.ball("lid", (46, 98, 0), (9, 9, 9), GOLDP); return m


def firefox():
    """Tulikettu, the fire fox: she runs over the fells and her tail sweeps the northern lights into the sky."""
    m = voxkit.Beast(1.15, 431); coat = Pt("#0E1430", "#1E2C5E", "#3E5AA0", "#A8D0FF", lo=.42, sz=6); au = [glow("#0E8A5E", "#3AF0A0", "#E8FFE0", v=.3, lo=.2), glow("#1E6AC8", "#5AD8F0", "#E8FFFF", v=.3, lo=.2), glow("#7A2AC8", "#E07AF8", "#FFF0FF", v=.3, lo=.2)]; eye = picture("#E8FFF0", lambda x, y, r: [("#3AF0A0", r < .7), ("#0A1020", np.abs(x) < .16)], "#060A18", .3); h, j = beast4(m, coat, coat, flat("#C8F0FF"), eye); h((0, .4, -38), (13, 9, 18), coat); h((0, 3, -48), (6, 4, 4), INK)
    for q in (1, -1): h((q * 10, 27, -2), (12, 18, 6), coat, (0, 0, -q * 12)); h.spike((q * 11.4, 33, -2), (q * .25, 1, 0), 26, 11, au[0], 5, .5); [h.spike((q * 14, 6 - k * 6, -4), (q * .7, -.1, 1), 22, 10, au[1], 4, .5) for k in range(3)]
    b = At(m, "body", (0, 0, 0)); [b.spike(((i % 3 - 1) * 12, 108, -44 + i * 9), ((i % 3 - 1) * .3, .8, 1), 24, 11, au[i % 3], 4, .5) for i in range(12)]
    for i in range(5): f = i - 2; pts = [(f * 3, 92, 60), (f * 12, 108, 100), (f * 26, 150, 142), (f * 46, 176, 196), (f * 70, 226, 236)]; V.tail(m, "q%d_" % i, pts, [(9, 9), (22, 26), (30, 40), (26, 44), (5, 10)], au[i % 3], 3)
    return m


def singer():
    """Väinämöinen, the eternal singer: white beard to his belt, blue cloak, sitting on a rock with the kantele on his knees."""
    m, b = new(433, 1.3); white = Pt("#A8B4C4", "#E0E6EE", "#FFFFFF", lo=.5, sz=4); blue = Pt("#122A5E", "#24509A", "#4A84D0", "#B0D8FF", lo=.44, sz=7); rock = Pt("#3E4248", "#6A7078", "#9CA4AC", "#D0D8DC", lo=.44, sz=8); m.ball("root", (0, 12, 10), (56, 30, 46), rock); m.ball("root", (-24, 8, 0), (30, 20, 34), rock); m.ball("root", (26, 7, 14), (28, 18, 30), rock); p = Man(m, PALE, white, blue, (0, 2, 4), "root", eye="#2A7AD0"); h = p.h; p.cap(34, n=7); p.beard(46, w=19, n=9); m.box("body", p.at(0, 42, 0), (31, 5, 21), GOLDP)
    h((0, 25, 0), (26, 7, 26), Pt("#5A1A1A", "#A03A2E", "#D86A4E", sz=4)); h((0, 21, 0), (28, 5, 28), Pt("#C8B8A0", "#F0E8DC")); h((0, 31, 0), (18, 7, 18), Pt("#5A1A1A", "#A03A2E", "#D86A4E", sz=4))
    m.loft("body", [p.at(0, 74, 8), p.at(0, 46, 15), p.at(0, 14, 22)], [(38, 7), (48, 7), (60, 6)], blue, up=(0, 0, -1), seg=6, fine=3)
    for q in (1, -1): p.leg(q, (q * 12, 30, -22), (q * 11, 8, -20), Pt("#6E6254", "#A89A84", "#D8CCB4"), Pt("#5A3A1E", "#94683A")); p.arm(q, (q * 27, 50, -12), (q * 12, 46, -26), blue, w=(14, 12, 9), cuff=GOLDP)
    c = At(m, "body", p.at(0, 36, -24)); bone_ = Pt("#8E8468", "#C8BE9C", "#F0E8CC", lo=.5, sz=5); m.loft("body", [c.o + (-34, 0, 4), c.o + (-6, 2, 0), c.o + (32, 6, -7)], [(12, 6), (22, 7), (9, 6)], bone_, seg=8, fine=2); [c((-2 + i, 6.4, -6 + i * 2.6), (52 - i * 5, .9, .9), glow("#F0C84A", "#FFF6C0")) for i in range(6)]
    m.bone("runes", "root", (0, 60, 0)); w = At(m, "runes", (0, 60, 0)); g = glow("#2A8AE8", "#9CE0FF", "#FFFFFF")
    def rune(i, a, x, z, t):
        o = (x * 62, 6 * (i % 3), z * 62); w(o, (2.6, 17, 2.6), g, (0, t, 0)); w((o[0] + z * 3, o[1] + 4, o[2] - x * 3), (9, 2.4, 2.4), g, (0, t, 35 if i % 2 else -35)); i % 3 == 0 and w((o[0] + z * 3, o[1] - 3, o[2] - x * 3), (9, 2.4, 2.4), g, (0, t, 35))
    ring(14, 1, rune); return m


# ------------------------------------------------------------------ Ghana
def web():
    """Anansi's web, lying low and nearly unseen, a gold weight of a spider at its middle. Radius three blocks at scale 1."""
    m, b = new(441, 1.); s = alpha(glow("#C8D0DC", "#F0F6FF", "#FFFFFF"), .42)
    for i in range(12): a = i * math.pi / 6; b((math.sin(a) * 24, 3, math.cos(a) * 24), (.9, .9, 48), s, (0, math.degrees(a), 0))
    for r in (9, 17, 25, 33, 41): L = 2 * r * math.tan(math.pi / 12) * .97; ring(12, 1, lambda i, a, x, z, t: b((x * r * .97, 2.8 - r * .02, z * r * .97), (L, .8, .8), s, (0, t, 0)), off=.5)
    ring(12, 1, lambda i, a, x, z, t: b((x * 46, 1.4, z * 46), (2, 4, 2), KENTE[i % 3])); spider(m, "root", (0, 5, 0), .5, GOLDP, flat("#C8281E")); return m


def spider(m, bone, o, k, body, eye):
    o = np.array(o, float); m.ball(bone, o + (0, 1 * k, 9 * k), (15 * k, 13 * k, 18 * k), body); m.ball(bone, o + (0, 0, -4 * k), (10 * k, 8 * k, 10 * k), body); b = At(m, bone, o); [b((q * 2.4 * k, 2 * k, -9 * k), (2 * k, 2 * k, 1.4 * k), eye) for q in (1, -1)]
    for q in (1, -1):
        for i in range(4): a = -.7 + i * .45; d = np.array([q * math.cos(a), 0, math.sin(a)]); m.loft(bone, [o + d * 4 * k, o + d * 14 * k + (0, 8 * k, 0), o + d * 25 * k + (0, -4 * k, 0)], [(2.6 * k, 2.6 * k)] * 2 + [(1.4 * k, 1.4 * k)], body, seg=3, fine=1)


def arms():
    """Kwaku Ananse's eight limbs, black and gold, out of the back of the one who wears them. Worn at scale 0.33."""
    m, b = new(443, 1.4, ("body", (0, 58, 9))); blk = bands(Pt("#0E0A12", "#2A2234", "#5A4A6E", "#A890C0", lo=.42, sz=4), GOLDP, 1, 17., .84); c = At(m, "body", (0, 58, 9)); c((0, 0, 0), (17, 22, 7), blk); c((0, 2, 4), (10, 10, 3), GOLDP, (0, 0, 45)); c((0, 2, 5.6), (5, 5, 2), KENTE[2], (0, 0, 45))
    for q in (1, -1):
        for i in range(4):
            n = "limb%d%d" % (q > 0, i); u = .95 - i * .55; o = np.array([q * 7, 66 - i * 5, 11.]); e = o + (q * (30 + 3 * (i % 2)), 26 * u + 8, 11); t = e + (q * (12 - 3 * i), 6 * u - 4, -42 + 3 * i); m.bone(n, "body", o); m.loft(n, [o, (o + e) / 2 + (0, 3, 3), e], [(7, 7), (7, 7), (6, 6)], blk, seg=9, fine=1); m.bone(n + "b", n, e); m.loft(n + "b", [e, (e + t) / 2 + (0, 3, 0), t], [(6.4, 6.4), (5.4, 5.4), (3.6, 3.6)], blk, seg=9, fine=1); m.ball(n, e, (9, 9, 9), GOLDP); At(m, n + "b", t).spike((0, 0, 2), (0, -.35, -1), 19, 6, Pt("#C8921E", "#FFE07A", "#FFFFFF"), 4, 1)
    return m


def drum():
    """The talking drums of the Akan, a pair, carved and wrapped in kente."""
    m, b = new(445, 1.4); wood = Pt("#2E160A", "#5E3016", "#925428", "#CC8A50", an=(1, .3, 1), sz=4, lo=.42)
    for s, n, k in ((1, "male", 1.), (-1, "female", .88)):
        x = s * 25; m.bone(n, "root", (x, 0, 0)); d = At(m, n, (x, 0, 0)); m.loft(n, [(x, 1, 4), (x, 20 * k, 2), (x, 46 * k, 0), (x, 66 * k, -2), (x, 74 * k, -3)], [(20, 20), (16, 16), (31, 31), (39, 39), (38, 38)], wood, up=(0, 0, -1), seg=9, fine=3); d((0, 1.6, 4), (27, 4, 27), wood)
        [d((0, 77 * k, -3), (36 * u, 3, 36 * v), Pt("#C8A878", "#F0DCB4", "#FFF8E4")) for u, v in ((1, .62), (.62, 1), (.86, .86))]
        ring(9, 1, lambda i, a, xx, z, t: (d((xx * 21, 68 * k, z * 21 - 2), (4, 14, 4), wood, (z * 20, 0, -xx * 20)), d((xx * 20.4, 70 * k, z * 20.4 - 2), (5, 3, 5), GOLDP)))
        for r, y in ((0, 50), (1, 44), (2, 38)): ring(14, 1, lambda i, a, xx, z, t: d((xx * (16.6 - r * 1.2), y * k, z * (16.6 - r * 1.2)), (7.6, 6, 3), KENTE[(i + r) % 4], (0, t, 0)))
        m.bone(n + "_stick", "root", (x, 100 * k, 26)); m.loft(n + "_stick", [(x, 104 * k, 30), (x, 92 * k, 12), (x, 88 * k, -2), (x, 80 * k, -6)], [(3.6, 3.6)] * 3 + [(5, 5)], WOOD, seg=6, fine=1)
    return m


def sasabonsam():
    """Sasabonsam of the forest: iron teeth, bat wings, hooked feet, hanging down out of the silk-cotton tree."""
    m, b = new(447, 1.2, ("all", (0, 170, 0))); fur_ = Pt("#2A0E0A", "#5A1E16", "#8E3626", "#CC6A48", lo=.42, sz=4); skinb = Pt("#3E0A12", "#7A1A22", "#B8383A", "#F08A70", lo=.42, sz=8); br = At(m, "all", (0, 170, 0)); m.loft("all", [(-60, 172, 4), (-20, 168, 0), (20, 171, 2), (60, 166, -4)], [(13, 13), (15, 15), (14, 14), (10, 10)], WOOD, seg=10, fine=2); rg = np.random.default_rng(3); [br.spike((rg.uniform(-56, 56), 4, rg.uniform(-6, 6)), (rg.uniform(-.5, .5), rg.uniform(.2, 1), rg.uniform(-.6, .6)), 20, 12, Pt("#1E5A1E", "#3E8A2E", "#8ACC5A"), 3, .4) for _ in range(16)]
    m.bone("body", "all", (0, 164, 0)); m.loft("body", [(0, 124, 2), (0, 104, 0), (0, 82, -2), (0, 70, -4)], [(20, 17), (27, 21), (33, 25), (22, 18)], fur_, up=(0, 0, -1), seg=6, fine=3)
    for q in (1, -1):
        m.loft("body", [(q * 7, 122, 1), (q * 14, 142, -10), (q * 11, 164, 0)], [(12, 12), (9, 9), (7, 7)], fur_, seg=7, fine=2); a = At(m, "body", (q * 11, 166, 0)); [a.spike((k * 3, 0, -4), (0, .9, 1 + .1 * k), 17, 4.4, IRON, 3, 1) for k in (-1, 0, 1)]
        n = ("left" if q > 0 else "right") + "_wing"; o = np.array([q * 15, 84, 6.]); m.bone(n, "body", o); w = o + (q * 40, 30, 12); m.loft(n, [o, o + (q * 22, 20, 5), w], [(8, 8), (7, 7), (6, 6)], fur_, seg=9, fine=1)
        for i in range(5): an = math.radians(66 - i * 32); t = w + np.array([q * math.cos(an) * (52 - i * 4), math.sin(an) * (56 - i * 2), 3]); m.loft(n, [w, (w + t) / 2 + (0, 0, -2), t], [(4, 4), (3, 3), (2, 2)], fur_, seg=12, fine=1); m.blade(n, [w + (0, 0, 1), (w + t) / 2 + (0, -8, 1), t + (0, -12, 1)], 27, unit((math.sin(an) * q, -math.cos(an), 0)), skinb)
        n = ("left" if q > 0 else "right") + "_arm"; m.bone(n, "body", (q * 16, 80, -2)); m.loft(n, [(q * 16, 80, -2), (q * 25, 58, -8), (q * 18, 34, -20)], [(12, 12), (9, 9), (7, 7)], fur_, seg=7, fine=2); a = At(m, n, (q * 18, 32, -21)); [a.spike((k * 3, 0, 0), (k * .3 - q * .2, -1, -.4), 17, 4, IRON, 4, 1) for k in (-1, 0, 1)]
    m.bone("head", "body", (0, 72, -4)); h = At(m, "head", (0, 56, -6)); h((0, 0, 0), (27, 25, 25), fur_); h((0, 5, -12), (20, 11, 6), fur_); h((0, 8, -14), (15, 6, 3), flat("#1A0406")); [h.spike((x, 11, -15), (0, -1, 0), 7, 3, IRON, 2, 1) for x in (-6, -3, 0, 3, 6)]; [h.spike((x, 5, -15), (0, 1, 0), 5, 2.6, IRON, 2, 1) for x in (-4.6, -1.6, 1.6, 4.6)]      # upside down: mouth over eyes
    for q in (1, -1): m.decal("head", h.o + (q * 6.6, -4, -13), (-1, 0, 0), (0, -1, 0), 9, 7, picture("#FFE04A", lambda x, y, r: [("#F03A1E", r < .62), ("#0A0404", r < .28)], "#120406", .2)); h.spike((q * 12, -6, 0), (q * .9, -.8, .2), 26, 9, fur_, 4, .4)
    [h.spike(((i - 3) * 3.6, -11, 2), ((i - 3) * .12, -1, .3), 20 + 4 * (i % 2), 6, Pt("#8E1E12", "#E04A24", "#FFA04A"), 4) for i in range(7)]; return m


def stool():
    """Sika Dwa Kofi, the Golden Stool of the Asante, come down from the sky with its bells: no one sits on it. It stands on its own stool."""
    m, b = new(449, 1.5, ("seat", (0, 30, 0))); s = At(m, "seat", (0, 30, 0)); g = Pt("#7A4A0A", "#C88A1A", "#F6C23A", "#FFF0A0", lo=.4, sz=4); s((0, 0, 0), (62, 6, 34), g); s((0, 3.4, 0), (56, 2, 30), glow("#F0A81E", "#FFE27A", "#FFFFFF"))
    m.loft("seat", [(-40, 86, 0), (-28, 71, 0), (0, 64, 0), (28, 71, 0), (40, 86, 0)], [(33, 8), (35, 9), (36, 10), (35, 9), (33, 8)], g, up=(0, 1, 0), seg=8, fine=2)
    m.loft("seat", [(0, 34, 0), (0, 48, 0), (0, 62, 0)], [(17, 17), (13, 13), (19, 19)], g, up=(0, 0, -1), seg=5, fine=2); ring(8, 1, lambda i, a, x, z, t: s((x * 9, 18, z * 9), (3, 24, 3), KENTE[2] if i % 2 else g, (0, t, 0)))
    for qx in (1, -1):
        for qz in (1, -1): m.loft("seat", [(qx * 26, 33, qz * 12), (qx * 20, 48, qz * 11), (qx * 25, 66, qz * 12)], [(7, 7), (6, 6), (7, 7)], g, seg=5, fine=1); c = At(m, "seat", (qx * 40, 80, qz * 14)); c((0, -8, 0), (1.4, 14, 1.4), g); m.ball("seat", c.o + (0, -18, 0), (9, 10, 9), g); c((0, -23, 0), (10, 2, 10), g)
    b((0, 14, 0), (74, 28, 46), lambda c: np.asarray(KENTE[0](c), float)[:, :3]); 
    for i in range(6):
        for k in range(2): x = (i - 2.5) * 12.2; b((x, 7.4 + k * 13.4, 0), (11.6, 12.6, 47.4), KENTE[(i + 2 * k) % 4]); b((x, 7.4 + k * 13.4, 0), (5, 5, 48.6), KENTE[(i + 2 * k + 1) % 4], (0, 0, 45))
    m.bone("rays", "root", (0, 64, 14)); r = At(m, "rays", (0, 64, 14)); ry = alpha(glow("#F0A81E", "#FFE58A", "#FFFFFF", v=-.3, lo=.6), .6); ring(16, 1, lambda i, a, x, z, t: r.spike((x * 30, z * 30, 4), (x, z, 0), 46 if i % 2 else 66, 9, ry, 8, .9)); return m


def box():
    """The golden box of all stories, from which Anansi let the tales out over the world."""
    m, b = new(451, 1.6, ("lid", (0, 34, 18))); g = Pt("#6A3E0A", "#B87E1A", "#F0BC3A", "#FFF0A8", lo=.42, sz=4); w = Pt("#2E160A", "#5E3016", "#925428", an=(.3, 1, 1), sz=4); l = At(m, "lid", (0, 34, 0)); b((0, 18, 0), (56, 32, 38), w); b((0, 33, 0), (48, 3, 30), glow("#F0A81E", "#FFF0A0", "#FFFFFF"))
    for q in (1, -1): [b((q * 27, 18, z), (6, 35, 6), g) for z in (-18, 18)]; b((0, 4 if q > 0 else 31, 0), (59, 5, 41), g); [b((k * 14, 18, q * 19.4), (11, 11, 2), KENTE[(k + 1) % 4], (0, 0, 45)) for k in (-1, 0, 1)]; [b((k * 14, 18, q * 20.4), (5, 5, 2), g, (0, 0, 45)) for k in (-1, 0, 1)]
    l((0, 4, 0), (60, 8, 42), g); l((0, 10, 0), (52, 7, 34), w); l((0, 15, 0), (40, 5, 24), g); spider(m, "lid", (0, 23, 0), .95, Pt("#0E0A12", "#2A2234", "#6A5A80", lo=.42), KENTE[2]); l((0, 2, -21.6), (10, 11, 3), g)
    m.bone("tales", "root", (0, 40, 0)); t = At(m, "tales", (0, 40, 0)); lg = alpha(glow("#F08A1E", "#FFE27A", "#FFFFFF", v=-.4, lo=.8), .7); [t.spike((12 * math.cos(i * 1.05), 0, 8 * math.sin(i * 1.05)), (.6 * math.cos(i * 1.05), 1, .5 * math.sin(i * 1.05)), 58 + 12 * (i % 2), 14, lg, 6, .5) for i in range(6)]; return m


def python_():
    """Onini the python, wound round and round: made to be wrapped about a body at scale 0.33."""
    m, b = new(453, 1.2, ("body", (0, 40, 0))); sk = lambda c: over(np.asarray(Pt("#6A4A14", "#B08A34", "#E0C46A", "#FFF2B8", lo=.45, sz=5)(c), float)[:, :3], rgb("#2A1608"), (noise(c.p, 8, 3) > .55) * .92); N = 26; pts = []
    for i in range(N + 1): a = i / N * 2 * math.pi * 3.1; r = 27 - 6 * i / N; pts.append((r * math.sin(a), 8 + i * 2.7, r * math.cos(a)))
    pts.append((6, 92, -18)); pts.append((0, 100, -34)); W = [4 + 11 * min(1, i / 8) for i in range(N + 1)] + [12, 11]; m.loft("body", pts, [(w, w) for w in W], sk, seg=80, fine=2); m.bone("head", "body", (0, 100, -34)); h = At(m, "head", (0, 101, -38)); h((0, 1, -2), (17, 9, 17), sk); h((0, 0, -13), (12, 7, 10), sk); h((0, -4, -6), (13, 3, 18), flat("#C85A5A")); [h((q * 7, 4, -6), (3.4, 3.4, 4), flat("#F08A1E")) for q in (1, -1)]; [h.spike((q * 4, -2, -16), (0, -1, 0), 6, 2, IVORY, 2, 1) for q in (1, -1)]; h((0, -3, -24), (2, 1, 14), KENTE[2]); return m


def hornets():
    """Mmoboro's hornets, let out of their gourd."""
    m, b = new(455, 1.5); st = bands(flat("#F0B01E"), flat("#1A1208"), 2, 3.4); wg = alpha(glow("#D8E8F0", "#FFFFFF"), .6); rg = np.random.default_rng(5)
    for i in range(14):
        a = i * 2.4; o = np.array([(8 + i * 1.7) * math.cos(a), 20 + rg.uniform(-14, 14), (8 + i * 1.7) * math.sin(a)]); n = "bee%d" % i; m.bone(n, "root", o); c = At(m, n, o); c((0, 0, 3), (5, 5, 9), st); c((0, .6, -3.4), (4.6, 4.6, 5), flat("#8E4A12")); c.spike((0, 0, 7), (0, -.3, 1), 5, 2.6, INK, 2, 1); [c((q * 1.8, 1.6, -5.8), (1.8, 2, 1.4), flat("#C8281E")) for q in (1, -1)]; [c((q * 5, 4, 1), (8, .8, 4), wg, (0, q * 14, q * 22)) for q in (1, -1)]
    return m


def leopard():
    """Osebo the leopard, gold rosettes and a kente collar."""
    def coat(c):
        q = c.p / 8.; cell = np.floor(q); h = np.modf(np.abs(np.sin(cell @ np.array([12.9898, 78.233, 37.719])) * 43758.5))[0]; r = np.linalg.norm(q - cell - .5, axis=1); return over(np.asarray(Pt("#A8701E", "#E0A83E", "#F8D06E", "#FFECB0", lo=.46, sz=7)(c), float)[:, :3], rgb("#1C1008"), ((np.abs(r - .36) < .14) & (h > .12)) * .95)
    m = voxkit.Beast(1.2, 457); eye = picture("#E8FF9A", lambda x, y, r: [("#5AB83A", r < .6), ("#0A0A06", np.hypot(x, y) < .34)], "#120A04", .3); h, j = beast4(m, coat, coat, IVORY, eye); V.tail(m, "tl", [(0, 88, 62), (0, 80, 86), (0, 62, 108), (0, 66, 134), (0, 86, 146)], [(10, 10), (10, 10), (9, 9), (9, 9), (7, 7)], coat, 3); n = At(m, "body", (0, 92, -52)); ring(18, 1, lambda i, a, x, z, t: n((x * 23, z * 24, 0), (9, 5, 9), KENTE[i % 4], (0, 0, -t))); return m


MODELS = dict(iq_enkidu=enkidu, iq_lamassu=lamassu, iq_bull=bull, iq_tiamat=tiamat, iq_ziggurat=ziggurat, iq_tablet=tablet,
              fi_kantele=kantele, fi_note=note, fi_swamp=swamp, fi_sauna=sauna, fi_sampo=sampo, fi_firefox=firefox, fi_singer=singer,
              gh_web=web, gh_arms=arms, gh_drum=drum, gh_sasabonsam=sasabonsam, gh_stool=stool, gh_box=box, gh_python=python_, gh_hornets=hornets, gh_leopard=leopard)
VIEWS = dict(iq_ziggurat=((30, 24),), iq_tiamat=((30, 10), (0, 5)), fi_note=((40, 10),), fi_swamp=((30, 34),), gh_web=((30, 42),), gh_arms=((30, 10), (200, 8)), fi_firefox=((48, 12), (0, 6)))
if __name__ == "__main__": run(MODELS, VIEWS)
