"""Greek and Korean models."""
from nat_kit import *  # noqa: F401,F403
from nat_kit import P as Pt
from nat_eg_ir_mx import bands

MARBLE = Pt("#A9A496", "#CFCABB", "#EEEADF", "#FFFFFF", lo=.5, sz=9, amp=.4)
BRONZE = Pt("#5A3210", "#96601F", "#CE9440", "#F6CE80", "#FFF2C8", lo=.4, sz=4)
CRIMSON = Pt("#4E0A10", "#8E1620", "#C62A30", "#EE6A58", lo=.4, sz=5)
BOLT = glow("#E8A21E", "#FFE066", "#FFFFFF", lo=.45)
DAN = [flat(c) for c in ("#D8323A", "#1E8E6E", "#2A56C0", "#F0B62E", "#F4F0E4")]      # dancheong, the five colours of Korean eaves


def meander(ground, line, step=10.):
    """A Greek key running round a band."""
    def f(c):
        u = (np.where(np.abs(c.n[:, 0]) > .6, c.p[:, 2], c.p[:, 0]) / step) % 1; v = (c.p[:, 1] / step) % 1
        k = (v < .14) | (v > .86) | ((u < .14) & (v > .14)) | ((v > .56) & (v < .7) & (u > .3)) | ((u > .3) & (u < .44) & (v < .7) & (v > .3))
        return over(np.asarray(ground(c), float)[:, :3], np.asarray(line(c), float)[:, :3], k * 1.)
    return f


# ------------------------------------------------------------------ Greece
def medusa():
    """Medusa's severed head, held up: stone-green skin, blazing eyes, a crown of living snakes."""
    m, b = new(301, 1.6, ("head", (0, 20, 0))); sk = Pt("#4E6E54", "#7A9E78", "#A8C89C", "#DCEFC8", lo=.5, sz=6, amp=.3); h = At(m, "head", (0, 14, 0)); snake = Pt("#16301C", "#2E5E2E", "#5E9A3E", "#B8D86A", lo=.4, sz=3)
    h((0, 13.4, 0), (24, 24, 24), sk); h((0, 12, -2), (26, 14, 20), sk); h((0, 2, -4), (17, 8, 17), sk); h((0, 9, -13.4), (4, 8, 4), sk, (-10, 0, 0)); h((0, 2.6, -12.8), (10, 4, 2), flat("#3A0A10")); h((0, 26, 1), (24, 5, 24), snake)
    e = picture("#FFF6A0", lambda x, y, r: [("#8EFF4A", r < .7), ("#0A1A06", np.abs(x) < .16)], "#0A140A", .22)
    for q in (1, -1):
        m.decal("head", h.o + (q * 6.4, 13.6, -12.4), (-1, 0, 0), (0, 1, 0), 9, 6.4, e); h((q * 6.6, 18.6, -12), (10, 2.6, 2.6), sk, (0, 0, q * 16)); h.spike((q * 3, 3.6, -13.4), (0, -1, 0), 6, 2.4, IVORY, 2, 1); h((q * 13.4, 11, 1), (2.4, 6, 5), sk); h((q * 13.4, 5, 1), (2, 5, 3), GOLDP)
    rg = np.random.default_rng(5); n = 0
    for (cnt, y, r0, up) in ((9, 22, 11, .25), (6, 27, 7, 1.1)):
        for i in range(cnt):
            a = 2 * math.pi * (i + .5) / cnt; d = np.array([math.sin(a), up, math.cos(a) * .9])
            if d[2] < -.5 and up < 1: d[1] += .8
            d = unit(d); s = unit(np.cross(d, (0, 1, .2))); o = h.o + (math.sin(a) * r0, y, math.cos(a) * r0); w = rg.uniform(4, 7); P_ = [o, o + d * 9 + s * w, o + d * 17 - s * w, o + d * 25 + s * w * .5 + (0, 5, 0)]; bn = "sn%d" % n; n += 1; m.bone(bn, "head", o); m.loft(bn, P_, [(6.4, 6.4), (6, 6), (5, 5), (4.6, 4.6)], snake, seg=8, fine=1)
            q = At(m, bn, P_[-1]); f = unit(np.array([math.sin(a), .1, math.cos(a)])); t = math.degrees(a); q((0, 1, 0), (7, 5, 9), snake, (0, t, 0)); q(tuple(f * 5), (5, 3, 4), flat("#D8343A"), (0, t, 0)); [q((math.cos(a) * 2.4 * k + f[0] * 2, 4, -math.sin(a) * 2.4 * k + f[2] * 2), (1.6, 1.6, 2), flat("#FFE04A")) for k in (1, -1)]
    [h.spike(((i - 2) * 4, 0, 1), ((i - 2) * .1, -1, 0), 11 + 4 * (i % 2), 5, CRIMSON, 3) for i in range(5)]; return m


def trojan():
    """The wooden horse of Troy: planks and rope, a hatch in its belly, wheels, a bronze-shod head."""
    m = voxkit.Beast(1., 303); plank = lambda c: np.asarray(Pt("#4A2C16", "#7A4E28", "#A87840", "#D2A868", an=(1, 1, .2), sz=4, lo=.42)(c), float)[:, :3] * np.where((c.p[:, 1] / 9 % 1) < .1, .6, 1.)[:, None]; mane = Pt("#7A4A20", "#B8803E", "#E8C078", sz=3); horse(m, plank, mane, BRONZE); B_ = At(m, "body", (0, 0, 0)); rope = Pt("#8E7442", "#C8AE72", "#EEDCA8", sz=2)
    for z in (-34, -6, 26, 52): [B_((s * 23, 92, z), (4, 44, 5), BRONZE) for s in (1, -1)]; B_((0, 115, z), (44, 4, 5), BRONZE)
    m.bone("hatch", "body", (0, 70, -8)); g = At(m, "hatch", (0, 69, 8)); g((0, 0, 0), (28, 3, 30), WOOD); g((0, -1.4, 0), (4, 2, 32), BRONZE); B_((0, 71.6, 8), (24, 2, 26), flat("#120A06"))
    r = At(m, "root", (0, 0, 0)); r((0, 4, 8), (64, 7, 140), plank); m.solids[:] = m.solids
    for s in (1, -1):
        r((s * 30, 4, 8), (6, 10, 142), WOOD)
        for z in (-46, 62):
            n = "wh%d%d" % (s > 0, z > 0); m.bone(n, "root", (s * 38, 4, z)); w = At(m, n, (s * 38, 4, z)); ring(12, 1, lambda i, a, x, zz, t: w((0, x * 16, zz * 16), (6, 9.6, 5), WOOD, (90 - t, 0, 0))); [w((0, 0, 0), (4, 31, 4), WOOD, (k * 45, 0, 0)) for k in range(4)]; w((0, 0, 0), (9, 9, 9), BRONZE)
    n = At(m, "neck", (0, 0, 0)); [n((0, 122 + i * 11, -56 - i * 8), (31 - i * 4, 4, 40 - i * 6), rope, (-34, 0, 0)) for i in range(3)]; return m


def hoplite(lead=False):
    """One of the three hundred: crested Corinthian helm, the lambda shield, the long spear, red cloak."""
    m, b = new(305, 1.35); p = Man(m, SKIN, Pt("#1A0E08", "#3A2414"), BRONZE, eye="#5A3A1A"); h = p.h; h((0, 22, 1), (23, 10, 23), BRONZE); h((0, 14, 4), (23, 18, 17), BRONZE); h((0, 15, -10.8), (4.4, 15, 4), BRONZE); h((0, 21, -11), (22, 5, 3), BRONZE)
    for q in (1, -1): h((q * 9.4, 7.4, -7), (4.6, 16, 11), BRONZE)
    for i in range(9): f = i / 8; h((0, 31 + 8 * math.sin(math.pi * f * .9), -11 + f * 28), (5, 13, 4.4), bands(CRIMSON, Pt("#F0E8D8", "#FFFFFF"), 1, 40., .9), (-20 + 70 * f, 0, 0))
    m.loft("body", [p.at(0, 70, 9), p.at(0, 46, 14), p.at(0, 14, 20)], [(30, 5), (38, 5), (46, 4)], CRIMSON, up=(0, 0, -1), seg=6, fine=2); p.skirt(bands(CRIMSON, GOLDP, 1, 26., .9), (23, 31), 20, 12, None, .75)
    for q in (1, -1): p.leg(q, cloth=SKIN, boot=Pt("#4A2A14", "#7E5026")); At(m, ("left" if q > 0 else "right") + "_leg", p.at(q * 7, 12, -3))((0, 2, -2), (9.6, 18, 6), BRONZE)
    n, H = p.arm(1, (22, 52, -10), (10, 50, -24), SKIN, w=(11, 9, 8), cuff=BRONZE); s = At(m, n, H + (0, 2, -5)); R = 25
    for i in range(11): y = (i + .5) * 2 * R / 11 - R; s((0, y, 0), (2 * math.sqrt(R * R - y * y), 4.6, 4), BRONZE); abs(y) < 20 and s((0, y, -1.4), (2 * math.sqrt(21 * 21 - y * y), 4.6, 3), CRIMSON)
    for q in (1, -1): s((q * 6.4, 0, -3.6), (5, 32, 1.6), flat("#FFF4D8"), (0, 0, q * -22))
    n, H = p.arm(-1, (-26, 58, 4), (-24, 60, -14), SKIN, w=(11, 9, 8), cuff=BRONZE); a = At(m, n, H); a((0, 0, -14), (3.2, 3.2, 124), WOOD); a((0, 0, -80), (7, 2.4, 16), IRON); a((0, 0, -92), (3.4, 2, 10), IRON); a((0, 0, 50), (4, 4, 6), BRONZE); return m


def wings():
    """Icarus' wings: white feathers in rows set in yellow wax on a leather harness. Worn at scale 0.17."""
    m, b = new(307, 1.4, ("body", (0, 60, 10))); c = At(m, "body", (0, 60, 10)); f = Pt("#A8B4C4", "#DCE4EC", "#FFFFFF", v=-.3, lo=.75, sz=3); wax = glow("#D89A2E", "#FFD968", "#FFF6C8"); c((0, 6, 0), (18, 26, 5), Pt("#4A2A14", "#7E5026", "#A8743A")); c((0, 6, 1.6), (6, 30, 4), wax)
    for s, n in ((1, "left_wing"), (-1, "right_wing")):
        m.bone(n, "body", (s * 7, 72, 12)); m.bone(n + "_tip", n, (s * 58, 104, 20)); arm = spline([(s * 7, 72, 12), (s * 30, 92, 18), (s * 58, 104, 20), (s * 86, 98, 18)], 10); who = lambda t: n + "_tip" if t > .62 else n
        for row, (cnt, l0, l1, w, z) in enumerate(((13, 44, 72, 11, 0), (12, 28, 42, 9, -2), (11, 15, 20, 8, -4))):
            for i in range(cnt): t = (i + .5) / cnt; o = arm[int(t * (len(arm) - 1))]; a = math.radians(4 + 58 * t ** 1.3); d = np.array([s * math.sin(a), -math.cos(a), .06]); L = l0 + (l1 - l0) * t; m.blade(who(t), [o + (0, 0, z), o + d * L * .5 + (0, 0, z), o + d * L + (0, 0, z + 3)], w, (math.cos(a), s * math.sin(a), 0), f)
        m.loft(n, list(arm[0:20:6]), [(8, 8)] * 4, wax, fine=1); m.loft(n + "_tip", list(arm[18::4]), [(7, 7), (6, 6), (4, 4)][:len(arm[18::4])], wax, fine=1); [At(m, who(k / 28), arm[k]).spike((0, -4, -3), (0, -1, -.1), 9 + k % 5, 3.4, wax, 3) for k in range(3, 28, 5)]
    return m


def labyrinth():
    """A piece of the labyrinth of Knossos: a round maze of white walls with a red key frieze and horns of consecration. Inner radius six blocks at scale 1."""
    m, b = new(309, .55); wall = lambda c: np.asarray(MARBLE(c), float)[:, :3] * np.where(((c.p[:, 1] / 16) % 1) < .06, .74, 1.)[:, None]; key = meander(CRIMSON, Pt("#E8D8B0", "#FFFFFF"), 14.); m.bone("walls", "root", (0, 0, 0)); w = At(m, "walls", (0, 0, 0))
    for r, n, h, gaps in ((102, 22, 58, (3,)), (62, 14, 44, (9,)), (24, 6, 34, (1,))):
        L = 2 * r * math.tan(math.pi / n) + 5
        def seg(i, a, x, z, t):
            if i in gaps: return
            w((x * r, h / 2, z * r), (L, h, 9), wall, (0, t, 0)); w((x * r, h - 7, z * r), (L + 1, 14, 10.4), key, (0, t, 0)); w((x * r, h + 2, z * r), (L + 2, 5, 13), MARBLE, (0, t, 0))
            if r > 90 and i % 2 == 0: [w.spike((x * r + math.cos(a) * q * 9, h + 4, z * r - math.sin(a) * q * 9), (math.cos(a) * q * .35, 1, -math.sin(a) * q * .35), 16, 8, MARBLE, 3, 1) for q in (1, -1)]
        ring(n, 1, seg)
    for i in range(4): a = i * 1.57 + .5; w((82 * math.sin(a), 22, 82 * math.cos(a)), (30, 42, 8), wall, (0, math.degrees(a) + 90, 0))
    return m


def minotaur():
    """The Minotaur: a bull's head on a giant, bronze ring, the double axe of Crete over his shoulder."""
    m, b = new(311, 1.3); fur_ = Pt("#1E120C", "#40281A", "#6E4A2E", "#A87E54", lo=.42, sz=3); p = Man(m, Pt("#5A3A26", "#8A5E40", "#B8865E", "#DCB48A", lo=.45, sz=6), fur_, Pt("#5A3A26", "#8A5E40", "#B8865E", "#DCB48A", lo=.45, sz=6)); h = p.h
    h((0, 13, -1), (25, 24, 24), fur_); h((0, 6, -15), (17, 15, 14), fur_); h((0, 3, -22), (15, 10, 5), Pt("#8A5E50", "#C8988A", "#ECC8BA")); h((0, -2, -14), (13, 4, 14), fur_); h((0, 24, -4), (18, 7, 16), fur_); m.loft("body", [p.at(0, 74, 8), p.at(0, 58, 13), p.at(0, 44, 9)], [(38, 20), (36, 14), (24, 8)], fur_, up=(0, 0, -1), fine=3)
    for q in (1, -1):
        m.decal("head", h.o + (q * 7, 14.6, -13.3), (-1, 0, 0), (0, 1, 0), 6.4, 5, picture("#FFB02A", lambda x, y, r: [("#E8281E", r < .7), ("#100404", r < .34)], "#120806", .26)); h((q * 7.4, 18.6, -13), (9, 3, 3), fur_, (0, 0, q * 18)); h((q * 4, 3.6, -24.6), (3, 3, 1.4), INK); h((q * 16, 14, 2), (12, 7, 4), fur_, (0, 0, -q * 18))
        m.loft("head", [h.o + (q * 11, 22, -1), h.o + (q * 27, 26, -5), h.o + (q * 34, 40, -12), h.o + (q * 29, 52, -16)], [(9, 9), (8, 8), (6, 6), (2, 2)], Pt("#6E6048", "#B4A47E", "#F2E8C8", v=.5, lo=.1), seg=9, fine=1); p.leg(q, (q * 10, 20, -4), (q * 9, 3, 1), fur_, INK)
    ring(8, 1, lambda i, a, x, z, t: h((x * 4.4, -2 + z * 4.4, -25.6), (3.8, 2, 2), GOLDP, (0, 0, -t))); p.skirt(meander(CRIMSON, GOLDP, 9.), (26, 33), 17, 13, GOLDP, .75); m.box("body", p.at(0, 42, 0), (31, 6, 21), BRONZE)
    p.arm(1, (30, 50, -6), (24, 36, -22), p.skin, w=(16, 13, 11), cuff=BRONZE); n, H = p.arm(-1, (-30, 58, -4), (-28, 74, -18), p.skin, w=(16, 13, 11), cuff=BRONZE); a = At(m, n, H); a((0, 10, 0), (5, 92, 5), WOOD); a((0, 48, 0), (8, 14, 9), GOLDP)
    for q in (1, -1): [a((0, 48, q * (8 + i * 4)), (3.6 - i * .4, 18 + i * 7, 4.4), BRONZE if i < 3 else IRON) for i in range(5)]
    return m


def zeus():
    """Zeus on a thundercloud, an olive wreath in his white hair, his arm back with the bolt."""
    m, b = new(313, 1.2); white = Pt("#A8B0C4", "#DCE0EA", "#FFFFFF", lo=.5, sz=4); toga = Pt("#B8B4C8", "#E8E4EC", "#FFFFFF", lo=.5, sz=9, amp=.4); m.bone("all", "root", (0, 0, 0)); p = Man(m, SKIN, white, SKIN, (0, 40, 0), "all", eye="#3AA0F0"); p.cap(24, n=6); p.beard(30, w=17, n=7); p.skirt(toga, (28, 48), 2, 15, GOLDP, .8); h = p.h
    m.loft("body", [p.at(17, 72, -5), p.at(6, 58, -11), p.at(-13, 42, -10)], [(16, 7)] * 3, toga, up=(0, 0, -1), seg=5, fine=2); m.loft("body", [p.at(17, 72, 5), p.at(2, 52, 11), p.at(-13, 40, 8)], [(20, 7)] * 3, toga, up=(0, 0, 1), seg=5, fine=2); m.box("body", p.at(0, 41, 0), (32, 5, 21), GOLDP)
    ring(18, 1, lambda i, a, x, z, t: h.spike((x * 11.4, 21, z * 11.6), (x * .5 + .6 * z, .7, z * .5 - .6 * x), 10, 4.6, GOLDP, 3, .5) if z > -.93 else None)
    p.arm(1, (30, 56, -8), (32, 60, -28), SKIN, w=(14, 12, 10), cuff=GOLDP); n, H = p.arm(-1, (-34, 72, 4), (-32, 94, 6), SKIN, w=(14, 12, 10), cuff=GOLDP); zig(m, n, H + (0, 4, 0), 1.1)
    cl = Pt("#3A4260", "#66708E", "#A4AEC8", "#EEF2FA", lo=.45, sz=9, amp=.7); rg = np.random.default_rng(6); m.bone("cloud", "all", (0, 24, 0)); c = At(m, "cloud", (0, 24, 0))
    for i in range(18): a, r = i * 2.4, 10 + 2.7 * i; m.ball("cloud", c.o + (r * math.cos(a), rg.uniform(-8, 6), r * math.sin(a) * .8), (rg.uniform(26, 40), rg.uniform(17, 26), rg.uniform(26, 36)), cl)
    for i in range(5): a = i * 1.26; c.spike((40 * math.cos(a), -10, 32 * math.sin(a)), (math.cos(a) * .3, -1, math.sin(a) * .3), 26, 5, BOLT, 4, .7)
    return m


def zig(m, bone, o, k=1.):
    """A thunderbolt as the vases show it: a zigzag forward (-z) and back."""
    b = At(m, bone, o); pts = [(0, 3), (9, 14), (-8, 24), (8, 36), (-5, 46), (0, 60)]
    for q in (1, -1):
        for i in range(5):
            (y0, z0), (y1, z1) = pts[i], pts[i + 1]; w = (8, 7.4, 6.6, 5.6, 4)[i] * k; b((0, (y0 + y1) / 2 * k, q * (z0 + z1) / 2 * k), (w, w, (math.hypot(y1 - y0, z1 - z0) + 3) * k), BOLT, (-q * math.degrees(math.atan2(y1 - y0, z1 - z0)), 0, 0))
        b.spike((0, 0, q * 59 * k), (0, 0, q), 15 * k, 5 * k, BOLT, 4)
    b((0, 0, 0), (8 * k, 8 * k, 12 * k), GOLDP)


def bolt():
    m, b = new(315, 1.4); zig(m, "root", (0, 8, 0), .8); [b.spike((3 * math.cos(i * 1.57), 8 + 3 * math.sin(i * 1.57), 10), (math.cos(i * 1.57), math.sin(i * 1.57), .8), 17, 3.4, BOLT, 4) for i in range(4)]; return m


def stone():
    """What Medusa's look leaves: marble crusting over someone from the feet up. A body 96 high fits in it."""
    m, b = new(319, 1.3, ("crust", (0, 0, 0))); c = At(m, "crust", (0, 0, 0)); rg = np.random.default_rng(8)
    for r, n, y, h in ((25, 12, 0, 30), (21, 11, 22, 32), (22, 11, 44, 30), (18, 9, 66, 24)): ring(n, 1, lambda i, a, x, z, t: c.spike((x * r, y, z * r), (x * .12, 1, z * .12), h * rg.uniform(.8, 1.25), 14, MARBLE, 3, .55), off=rg.uniform(0, 1))
    ring(16, 1, lambda i, a, x, z, t: c.spike((x * 26, 0, z * 26), (x, .5, z), rg.uniform(10, 20), 12, MARBLE, 3, .7)); return m


def lionskin():
    """The skin of the Nemean lion over head and shoulders, as Heracles wore it. Worn; feet at y 0, scale .167."""
    m, b = new(317, 1.6, ("hat", (0, 96, 0))); hide = Pt("#7A4A14", "#B87E2A", "#E4B458", "#FFE8A8", lo=.44, sz=6); mane = Pt("#3E1E0A", "#7A4214", "#B8702A", "#E8A850", v=.4, lo=.15, sz=4); h = At(m, "hat", (0, 104, 0))
    h((0, 8, 1), (26, 13, 26), hide); h((0, 12, -9), (22, 9, 15), hide); h((0, 9, -19), (14, 8, 9), hide); h((0, 11, -23.4), (6, 4, 3), INK)
    for q in (1, -1):
        m.decal("hat", h.o + (q * 6.4, 13, -17), (-1, 0, 0), (0, 1, 0), 5.4, 4.6, picture("#FFE27A", lambda x, y, r: [("#E8781E", r < .7), ("#0A0806", r < .34)], "#1A0C04", .24)); h((q * 11, 18, -3), (7, 7, 4), hide, (0, 0, -q * 20)); [h.spike((q * x, 5.6, z), (0, -1, 0), l, 3, IVORY, 2, 1) for x, z, l in ((5.4, -21, 9), (6, -16, 5))]; h((q * 13.4, 0, 3), (4, 18, 18), hide)
        m.loft("hat", [h.o + (q * 14, -10, -2), h.o + (q * 12, -26, -11), h.o + (q * 3, -38, -14)], [(11, 7), (9, 7), (8, 6)], hide, seg=7, fine=2)
        for i in range(7): h.spike((q * 13, 12 - i * 5, 2 + i), (q * .8, -.2 + .1 * (3 - i), .5), 15, 8, mane, 4, .6)
    m.loft("hat", [h.o + (0, 2, 15), h.o + (0, -26, 17), h.o + (0, -64, 22)], [(30, 7), (42, 6), (34, 5)], hide, up=(0, 0, -1), seg=7, fine=2); [h.spike((x * 6, 14 - abs(x) * 2, 10), (x * .2, .3, 1), 18, 9, mane, 4, .6) for x in range(-2, 3)]; m.loft("hat", [h.o + (0, -62, 22), h.o + (3, -78, 27), h.o + (0, -92, 26)], [(5, 5), (5, 5), (8, 8)], mane, seg=6, fine=1); return m


# ------------------------------------------------------------------ Korea
def club():
    """The dokkaebi's bangmangi: an iron-studded gourd of a club that brings gold or trouble. It lies back over y and comes down to -z."""
    m, b = new(321, 1.3, ("arm", (0, 10, 0))); a = At(m, "arm", (0, 10, 0)); w = Pt("#3E1E12", "#6E3820", "#A05C34", "#D08E58", an=(1, .3, 1), sz=4, lo=.42); m.loft("arm", [(0, 4, 0), (0, 40, 0), (0, 70, 0), (0, 104, 0), (0, 126, 0), (0, 134, 0)], [(8, 8), (11, 11), (24, 24), (32, 32), (26, 26), (12, 12)], w, up=(0, 0, -1), seg=16, fine=3)
    for y, r in ((60, 10), (76, 13.6), (92, 15.6), (108, 16), (122, 13)): ring(8, 1, lambda i, t, x, z, d: a.spike((x * r, y - 10, z * r), (x, .1, z), 10, 6, IRON, 3, .9), off=(y // 16 % 2) * .5)
    for i, c in enumerate(DAN[:4]): ring(8, 1, lambda k, t, x, z, d: a((x * 5.2, 4 + i * 6, z * 5.2), (4.6, 5, 2.4), c, (0, d, 0)))
    a((0, -8, 0), (11, 5, 11), GOLDP); [a.spike((0, -10, 0), (.3 * i, -1, 0), 20, 4, DAN[0], 4) for i in (-1, 0, 1)]; return m


def goblin():
    """A dokkaebi: red skin, one horn, a grin too wide, wild hair, tiger-skin cloth, ready to wrestle."""
    m, b = new(323, 1.35); red = Pt("#7A1A16", "#B0342A", "#DC5E46", "#F89A78", lo=.45, sz=6, amp=.35); hair = Pt("#0E0E14", "#26283A", "#4A4E6E", sz=3); tig = bands(Pt("#C87A1E", "#F0B048", "#FFE09A"), flat("#1A0E06"), 1, 9., .68); p = Man(m, red, hair, red, eye="#F0A818"); h = p.h; p.cap(26, n=7); p.beard(12, w=17, n=7)
    h.spike((0, 24, -7), (0, 1, -.25), 22, 9, IVORY, 6, .9); h((0, 5, -11), (15, 5, 2), flat("#2A0608")); [h((x, 5.8 + .6 * (abs(x) > 4), -12), (2.6, 3, 1.4), IVORY) for x in (-6, -3, 0, 3, 6)]; [h.spike((q * 6.4, 3.4, -11.6), (q * .1, 1, 0), 8, 3, IVORY, 2, 1) for q in (1, -1)]
    for q in (1, -1):
        for i in range(5): h.spike((q * 9, 16 + i * 2, 1), (q, .5 + .2 * i, .2 * (i - 2)), 18 - i, 7, hair, 4, .6)
        h((q * 6, 18.4, -11), (9, 3.4, 3), hair, (0, 0, q * 18)); h((q * 6.4, 8, -11.4), (4, 3, 1.4), flat("#F8786A")); p.leg(q, (q * 13, 20, -5), (q * 13, 3, 1), red, Pt("#C8B484", "#EEDDB0"))
    p.skirt(tig, (27, 34), 17, 12, None, .8); m.box("body", p.at(0, 42, 0), (31, 5, 21), Pt("#C8B484", "#EEDDB0")); m.box("body", p.at(6, 38, -12), (5, 14, 3), Pt("#C8B484", "#EEDDB0"))
    for q in (1, -1): p.arm(q, (q * 32, 56, -8), (q * 20, 52, -30), red, w=(16, 14, 11), cuff=DAN[2])
    return m


def hat():
    """The gamtu, the goblins' hat of not being seen: black horsehair with a jade button and beads. Worn; feet at y 0, 96 high at scale .167."""
    m, b = new(325, 2., ("hat", (0, 100, 0))); h = At(m, "hat", (0, 100, 0)); hair = alpha(Pt("#08080E", "#1C1E2E", "#3A3E5A", "#6E74A0", sz=2, lo=.4), .9); g = glow("#1E8A6E", "#7CF0C0", "#FFFFFF")
    for y, w in ((-2, 26), (3, 25), (8, 23), (13, 20), (17, 15)): [h((0, y, 0), (w, 5.2, w * .96), hair, (0, t, 0)) for t in (0, 45)]
    ring(20, 1, lambda i, a, x, z, t: h((x * 20, -4, z * 20), (8, 1.6, 12), hair, (0, t, 0))); m.ball("hat", h.o + (0, 22, 0), (7, 7, 7), g); ring(18, 1, lambda i, a, x, z, t: m.ball("hat", h.o + (x * 13.6, .4, z * 13.6), (3, 3, 3), g if i % 3 else GOLDP))
    [[m.ball("hat", h.o + (q * (13 - i * .6), -7 - i * 4.4, -2 - i), (2.8, 2.8, 2.8), g if i % 2 else DAN[0]) for i in range(7)] for q in (1, -1)]; return m


def haetae():
    """The haetae before Gyeongbokgung: scaled blue-green lion with one horn, a bell at its neck, that eats fire."""
    m = voxkit.Beast(1.2, 327); sc = scales_(("#0E3A4E", "#1E6E86", "#4AAEBC", "#A8E8E0")); eye = picture("#FFE86A", lambda x, y, r: [("#F08A1E", r < .62), ("#0A0A10", r < .34)], "#08161E", .28); h, j = beast4(m, sc, sc, Pt("#C8821E", "#FFD24A"), eye); mane = Pt("#1E5A4E", "#3EA880", "#A8F0C0", v=.4, lo=.15, sz=4); n = At(m, "body", (0, 92, -52))
    h.spike((0, 18, -14), (0, 1, .25), 28, 11, GOLDP, 6, 1); ring(14, 1, lambda i, a, x, z, t: m.ball("body", n.o + (x * 24, z * 25, 4), (15, 15, 13), mane)); ring(16, 1, lambda i, a, x, z, t: n((x * 22, z * 23, -7), (10, 6, 5), DAN[0], (0, 0, -t))); m.ball("body", n.o + (0, -25, -11), (15, 15, 13), GOLDP); n((0, -31, -14), (3, 5, 9), INK)
    for s in (1, -1):
        for i in range(4): m.ball("head", h.o + (s * (17 - i), 12 - i * 8, -2 - i), (10, 10, 10), mane)
        for q, z in (("_front_leg", -30), ("_rear_leg", 48)): [At(m, ("left" if s > 0 else "right") + q, (s * 28, 70, z)).spike((0, k * 5, 2), (s * .6, .8, .6 + .3 * k), 26, 9, glow("#E8502E", "#FFB04A", "#FFF0A0", v=.5, lo=.1), 5, .5) for k in (-1, 0, 1)]
    V.tail(m, "tl", [(0, 88, 62), (0, 96, 78), (0, 116, 84), (0, 134, 76)], [(11, 11), (13, 13), (17, 17), (6, 6)], mane, 3); return m


def scales_(cols):
    base_ = Pt(*cols, lo=.42, sz=7)
    def f(c):
        u = np.where(np.abs(c.n[:, 0]) > .6, c.p[:, 1], c.p[:, 0]) / 8; v = c.p[:, 2] / 8; row = np.floor(v); x = (u + .5 * (row % 2)) % 1 - .5; return over(np.asarray(base_(c), float)[:, :3], rgb(cols[0]), (np.abs(np.hypot(x * 1.6, v - row) - .82) < .13) * .8)
    return f


def gumiho():
    """The gumiho: a white fox of a thousand years, nine tails, the red bead of men's lives in its mouth."""
    m = voxkit.Beast(1.15, 329); coat = Pt("#B4A8C0", "#E0DAE8", "#FFFFFF", lo=.55, sz=7, amp=.4); tip = Pt("#FFFFFF", "#F8C8D8", "#E85A7A", "#A81E3E", v=.75, lo=.0, sz=4); eye = picture("#FFD24A", lambda x, y, r: [("#E8283A", r < .66), ("#0A0408", np.abs(x) < .16)], "#4A0A1E", .34)
    s0 = len(m.solids); h, j = beast4(m, coat, coat, flat("#5A1E3A"), eye)
    m.solids[:] = [s for i, s in enumerate(m.solids) if True]
    for q in (1, -1): h((q * 10, 27, -2), (12, 18, 6), coat, (0, 0, -q * 12)); h.spike((q * 11.4, 33, -2), (q * .25, 1, 0), 24, 11, coat, 5, .5); h((q * 10.4, 28, -5.2), (6, 15, 1.4), flat("#E89AB0"), (0, 0, -q * 12)); h((q * 11, 4, -20), (3, 2, 8), flat("#C8283E"), (0, 0, q * 20))
    h((0, .4, -38), (13, 9, 18), coat); h((0, 3, -48), (6, 4, 4), INK); h((0, 16, -22), (4, 9, 2), flat("#E8283A")); m.ball("jaw", (0, 86, -120), (14, 14, 14), glow("#C81E3A", "#FF6A6A", "#FFE8D0")); [m.loft("jaw", [(q * 5, 91, -104), (q * 5, 88, -114)], [(4, 4)] * 2, IVORY, seg=2, fine=1) for q in (1, -1)]
    for i in range(9):
        a = (i - 4) * .27; r = np.array([math.sin(a), math.cos(a), 0]); o = np.array([(i - 4) * 2.4, 92, 60]); V.tail(m, "q%d_" % i, [tuple(o), tuple(o + r * 22 + (0, 0, 30)), tuple(o + r * 68 + (0, 0, 52)), tuple(o + r * 112 + (0, 0, 44)), tuple(o + r * 142 + (0, 0, 22))], [(9, 9), (17, 17), (23, 23), (19, 19), (4, 4)], tip, 3)
    return m


def foxfire():
    m, b = new(331, 1.6); g = glow("#1E5AE8", "#5AC8FF", "#E8FFFF", lo=.4); m.ball("root", (0, 8, 0), (11, 11, 11), glow("#E83A7A", "#FFA8C8", "#FFFFFF")); rg = np.random.default_rng(2)
    for i in range(14): a = i * 2.4; b.spike((5 * math.cos(a), 8 + 5 * math.sin(a), 0), (math.cos(a) * .4, math.sin(a) * .4 + .15, 1), rg.uniform(14, 28), 6, g, 5, .6)
    return m


def ship():
    """Yi Sun-sin's turtle ship: an iron-spiked shell over the deck, dragon's head at the bow, gun ports, oars, the commander's flags. Goes to -z."""
    m, b = new(333, .75, ("body", (0, 20, 0))); c = At(m, "body", (0, 0, 0)); hull = lambda q: np.asarray(Pt("#3A2010", "#63391C", "#8E5A2E", "#BE8A50", an=(1, 1, .2), sz=5, lo=.42)(q), float)[:, :3] * np.where((q.p[:, 1] / 7 % 1) < .12, .62, 1.)[:, None]; W = [(30, 16), (58, 34), (74, 42), (76, 44), (70, 42), (46, 34)]; Zs = [-108, -84, -44, 10, 66, 104]
    m.loft("body", [(0, 26, z) for z in Zs], W, hull, up=(0, 1, 0), seg=18, fine=2); c((0, 45, 0), (88, 6, 190), WOOD); [c((0, 48 - 6 * k, 0), (92 - 2 * k, 2.4, 194), GOLDP if k else DAN[0]) for k in (0, 1)]
    shell_ = lambda q: over(np.asarray(Pt("#16302A", "#28503E", "#467E58", "#8AB87A", lo=.45, sz=6)(q), float)[:, :3], rgb("#0A1612"), ((np.abs((q.p[:, 2] / 22) % 1 - .5) > .46) | (np.abs(((q.p[:, 0] + 11 * (np.floor(q.p[:, 2] / 22) % 2)) / 22) % 1 - .5) > .46)) * .9)
    for i in range(8): f = i / 7; w = 92 * math.cos(f * 1.42); c((0, 54 + 27 * math.sin(f * 1.45), 0), (w, 5.6, 184 - 26 * f), shell_)
    for iz in range(8):
        for ix in range(-3, 4): x = ix * 12 + (iz % 2) * 5; f = min(1, abs(x) / 46); c.spike((x, 56 + 26 * math.sqrt(1 - f * f) - 3, -77 + iz * 22), (x * .012, 1, 0), 13, 4.4, IRON, 3, 1)
    for s in (1, -1):
        for i in range(6): z = -68 + i * 27; c((s * 44.6, 38, z), (4, 11, 13), DAN[(i + 1) % 4]); c((s * 46, 38, z), (4, 7, 9), INK); c((s * 50, 38, z), (14, 5, 5), IRON); n = "oar%d%d" % (s > 0, i); m.bone(n, "body", (s * 38, 28, z + 12)); m.loft(n, [(s * 36, 29, z + 12), (s * 72, 4, z + 14)], [(3, 3)] * 2, WOOD, seg=3, fine=1); At(m, n, (s * 75, 2, z + 14))((0, 0, 0), (17, 2.4, 8), WOOD, (0, 0, -s * 34))
    m.loft("body", [(0, 44, -98), (0, 60, -112), (0, 82, -118)], [(20, 20), (17, 18), (17, 18)], shell_, fine=3); m.bone("head", "body", (0, 84, -116)); h = At(m, "head", (0, 86, -118)); g = Pt("#1E5A3A", "#3E9A5E", "#8AD88A", "#F0FFC0", lo=.45, sz=4); h((0, 3, -4), (25, 19, 24), g); h((0, 5, -22), (18, 9, 18), g); h((0, -7, -19), (15, 5, 20), g, (12, 0, 0)); h((0, -1, -18), (12, 5, 16), flat("#8E1A1E")); h((0, 9.6, -30), (13, 4, 5), DAN[0]); m.ball("head", h.o + (0, -1, -24), (9, 9, 9), glow("#E8500E", "#FFB52A", "#FFF6B0"))
    for s in (1, -1):
        m.decal("head", h.o + (s * 12.8, 7, -8), (0, 0, s), (0, 1, 0), 9, 8, picture("#FFFFFF", lambda x, y, r: [("#F0B62E", r < .7), ("#0A0A10", r < .36)], "#1A0A0A", .16)); h.spike((s * 8, 12, 2), (s * .4, .8, .9), 26, 7, GOLDP, 5, 1); [h.spike((s * 11, 8 - k * 7, 6), (s * .7, .3 - .3 * k, 1), 20, 8, DAN[k], 4) for k in range(3)]; [h.spike((s * 6.6, 1.4, -30 + k * 6), (0, -1, 0), 6, 2.6, IVORY, 2, 1) for k in range(3)]
    for z, col in ((66, 0), (92, 2)): c((0, 100, z), (3, 66, 3), WOOD); m.bone("flag%d" % col, "body", (0, 122, z)); f = At(m, "flag%d" % col, (0, 118, z)); f((0, 0, 17), (1.6, 26, 32), DAN[4]); f((1, 0, 17), (1, 15, 15), DAN[0], (45, 0, 0)); f((-1, 0, 17), (1, 15, 15), DAN[2], (45, 0, 0)); [f((0, y, 17), (2, 3, 33), DAN[col]) for y in (12, -12)]
    wv = alpha(Pt("#0E4A6E", "#2A8AB0", "#9CDCE8", "#FFFFFF", lo=.45, sz=6), .85); w = At(m, "root", (0, 0, 0))
    for s in (1, -1): [w.spike((s * (22 + i * 9), 0, -100 + i * 30), (s * .9, .8, -.2), 34 - i * 2, 20, wv, 4, .6) for i in range(7)]
    return m


def cannonball():
    m, b = new(335, 2.); m.ball("root", (0, 8, 0), (10, 10, 10), IRON); [b.spike((3 * math.cos(i * 1.05), 8 + 3 * math.sin(i * 1.05), 3), (math.cos(i * 1.05) * .3, math.sin(i * 1.05) * .3, 1), 15 + 5 * (i % 2), 5, glow("#FFF0A0", "#FFB52A", "#E8500E", v=.7, lo=.05), 4) for i in range(6)]; return m


def yut(up):
    """The four yut sticks as they fell: `up` of them flat side up (0 = all round side up, mo)."""
    def make():
        m, b = new(341 + up, 2.4); back = Pt("#4A2412", "#7E4A24", "#B87E46", "#E0B07A", an=(1, 1, .3), sz=3, lo=.45); face = Pt("#D8B07A", "#F2DCB0", "#FFF6DC", lo=.5)
        for i in range(4):
            n = "st%d" % i; o = ((i - 1.5) * 10, 8, (i % 2) * 3); m.bone(n, "root", o); s = At(m, n, o); f = i < up; s((0, -1 if f else 1, 0), (7, 3.4, 40), back); s((0, -2.4 if f else 2.4, 0), (4.6, 2, 38), back); s((0, 1.4 if f else -1.4, 0), (7, 1.6, 40), face)
            if f: [s((0, 2.6, z), (4.6, .8, 1.4), DAN[0], (0, t, 0)) for z in (-9, 0, 9) for t in (45, -45)]
            else: [s((0, 3.6, z), (5, .8, 2), DAN[k]) for k, z in enumerate((-12, -4, 4, 12))]
        return m
    return make


MODELS = dict(gr_medusa=medusa, gr_trojan=trojan, gr_hoplite=hoplite, gr_wings=wings, gr_labyrinth=labyrinth, gr_minotaur=minotaur, gr_zeus=zeus, gr_bolt=bolt, gr_lionskin=lionskin, gr_stone=stone,
              kr_club=club, kr_goblin=goblin, kr_hat=hat, kr_haetae=haetae, kr_gumiho=gumiho, kr_foxfire=foxfire, kr_ship=ship, kr_cannonball=cannonball, **{"kr_yut%d" % i: yut(i % 5) for i in range(1, 6)})
VIEWS = dict(gr_labyrinth=((30, 38),), gr_bolt=((60, 20),), gr_wings=((200, 6), (30, 10)), kr_foxfire=((50, 20),), kr_cannonball=((50, 20),), kr_ship=((40, 16), (90, 4)), kr_hat=((30, 14),), kr_gumiho=((36, 12), (0, 6)), **{"kr_yut%d" % i: ((30, 50),) for i in range(1, 6)})
if __name__ == "__main__": run(MODELS, VIEWS)
