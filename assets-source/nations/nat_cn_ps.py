"""Chinese and Palestinian models."""
from nat_kit import *  # noqa: F401,F403
from nat_kit import P as Pt

JADE = Pt("#0C3A2E", "#1C6E54", "#3EA882", "#8ADFBC", "#E0FFF0", lo=.42)


def scaled(cols, belly, w=9):
    """Fish-scales in rows along the part, a paler belly."""
    top = Pt(*cols, lo=.36, sz=9)
    def f(c):
        n = 9; u = c.u * n; v = c.p[:, 2] / w; row = np.floor(v); x = (u + .5 * (row % 2)) % 1 - .5; y = v - row; rim = np.abs(np.hypot(x * 1.7, y) - .86) < .13; col = over(top(c), rgb(cols[0]), rim * .75); col = over(col, rgb(cols[-1]), ((np.hypot(x * 1.7, y) < .4)) * .28)
        under = c.n[:, 1] < -.72; return over(col, np.asarray(Pt(*belly, sz=6)(c)), (under * 1.))
    return f


def dragon(cols, belly, mane, horn, pearl=True):
    """The dragon of China: no wings; a long scaled body, stag's antlers, whiskers, beard, a mane, eagle's claws, and the pearl before its mouth."""
    m = voxkit.Beast(.9, 41); body = scaled(cols, belly); base(m, (0, 60, 0), (0, 74, -96), (0, 60, 200), (0, 66, -112)); hair = Pt(*mane, v=.55, lo=.12, sz=4, an=(1, 1, .3)); horn_ = Pt(*horn, lo=.45, sz=4); fin = Pt(*mane, v=.4, lo=.2, sz=5)
    N = 12; Z = np.linspace(-62, 330, N + 1); path = [(26 * math.sin(i * .95), 60 + 12 * math.sin(i * .8 + .6), z) for i, z in enumerate(Z)]; m.chain("sg", "body", path[1:]); W = [27, 33, 36, 37, 37, 36, 34, 31, 28, 24, 19, 14, 7]
    fine = spline(path, 6); L = len(fine) - 1; seg = lambda f: "body" if f * N < 1 else "sg%d" % min(N - 1, int(f * N) - 1)
    for i in range(N): m.loft("body" if i == 0 else "sg%d" % (i - 1), [fine[k] for k in range(i * 6, i * 6 + 7, 2)], [(W[i], W[i] * 1.06), ((W[i] + W[i + 1]) / 2,) * 2, (W[i + 1], W[i + 1] * 1.06)], body, seg=3, fine=3, caps=(i == 0, i == N - 1))
    for k in range(2, L, 2):                                                                       # the fin along its back
        f = k / L; w = np.interp(f * N, range(N + 1), W); At(m, seg(f), fine[k]).spike((0, w * .44, 0), (0, 1, .7), w * .62, w * .42, fin, 3, .35)
    e = fine[-1]
    for a, b_ in ((.9, .1), (-.9, .1), (0, .7), (0, -.6), (.5, .4), (-.5, .4)): At(m, "sg%d" % (N - 1), e).spike((0, 0, -4), (a, b_, 1), 46, 13, hair, 5, .5)
    for i, z in ((2, 0), (6, 1)):                                                                   # legs, folded back as it swims through the air
        for s, n in ((1, "left"), (-1, "right")):
            o = np.array(path[i + 1], float); b = "sg%d" % i; nm = n + ("_front_leg" if z == 0 else "_rear_leg"); m.bone(nm, b, o + (s * 13, -6, 0)); m.loft(nm, [o + (s * 12, -5, 0), o + (s * 25, -17, 12), o + (s * 27, -30, 0), o + (s * 27, -36, -9)], [(19, 21), (14, 15), (10, 10), (10, 9)], body, seg=5, fine=2); q = At(m, nm, o + (s * 27, -38, -12))
            for t in (-1, 0, 1): q.spike((t * 3.6, 0, 0), (t * .5, -.5, -1), 18, 6.4, horn_, 4, 1)
            q.spike((0, 0, 4), (0, -.5, 1), 12, 6, horn_, 3, 1); q.spike((s * 3, 16, 14), (s * .6, .3, 1), 24, 11, hair, 4)
    m.loft("body", [path[0], (0, 66, -80), (0, 74, -98)], [(27, 29), (28, 30), (28, 28)], body, seg=3, fine=3)
    h, j = At(m, "head", (0, 74, -98)), At(m, "jaw", (0, 74, -98)); face = Pt(*cols, lo=.42, sz=6)
    h((0, 7, -10), (32, 24, 26), face); h((0, 5, -12), (37, 15, 20), face); h((0, 3, -32), (21, 13, 26), face); h((0, 9, -30), (12, 6, 26), face, (8, 0, 0)); h((0, 5, -46), (23, 12, 12), face); h((0, 12, -47), (13, 7, 8), face); h((0, -4.4, -34), (17, 2.4, 28), flat("#7A1A22"))
    j((0, -11, -14), (27, 8, 18), face); j((0, -12, -33), (17, 6, 26), face); j((0, -8.4, -30), (11, 2, 26), flat("#D8505A")); eye = picture("#FFF2A8", lambda x, y, r: [("#F6A21E", r > .55), ("#0A0A10", np.hypot(x * 1.6, y) < .42), ("#FFFFFF", np.hypot(x + .2, y - .3) < .16)], "#160A08", .24)
    def side(s, n):
        h((s * 11, 11.6, -20), (12, 9, 6), INK, (0, -s * 24, -s * 10)); look(h, s, (12.4, 11.4, -23.6), 34, 12, 11, 8, eye); h((s * 11, 18.6, -21), (17, 6, 9), hair, (6, -s * 16, -s * 22)); h((s * 6.4, 13.6, -51), (6, 4.4, 5), face); h((s * 6.4, 13, -53.8), (2.8, 2.4, 1), INK)
        for x, z, l in ((8.6, -48, 12), (9, -40, 5), (9, -33, 5), (9, -26, 5)): h.spike((s * x, -3, z), (0, -1, 0), l, 4, IVORY, 3, 1)
        for x, z, l in ((6.6, -43, 8), (7.4, -35, 4), (7.8, -27, 4)): j.spike((s * x, -9, z), (0, 1, 0), l, 3.6, IVORY, 2, 1)
        A = [h.o + (s * 8, 18, -4), h.o + (s * 14, 36, 10), h.o + (s * 17, 50, 30), h.o + (s * 24, 66, 40)]; m.loft("head", A, [(7.4, 7.4), (6, 6), (4.8, 4.8), (2, 2)], horn_, seg=6, fine=1)
        for a, d in ((.36, (s * .5, 1, -.7)), (.66, (s * .9, .9, -.1))): p = spline(A, 10)[int(a * 30)]; h.spike(p - h.o, d, 18, 5, horn_, 3, 1)
        h.spike((s * 16, 10, -4), (s * .9, .35, .7), 20, 13, face, 3, .4)
        for a, b_, l in ((14, .8, 38), (6, .35, 40), (-3, -.05, 34), (-10, -.5, 28)): h.spike((s * 12, a, 2), (s * .62, b_, 1), l, 13, hair, 5, .5)
        w = [h.o + (s * 10, 6, -49), h.o + (s * 26, 12, -54), h.o + (s * 38, -4, -38), h.o + (s * 48, 6, -10), h.o + (s * 50, -4, 22)]; m.bone(n + "_whisker", "head", w[0]); m.loft(n + "_whisker", w, [(3.4, 3.4), (3, 3), (2.6, 2.6), (2, 2), (1, 1)], horn_, seg=12, fine=1)
        for i in range(3): j.spike((s * (4 + i * 3.4), -14, -36 + i * 10), (s * .3, -1, .5), 24 - i * 3, 7, hair, 4, .6)
    mirror(side); j.spike((0, -14, -40), (0, -1, .35), 30, 9, hair, 5, .7)
    if pearl:
        m.bone("pearl", "head", h.o + (0, -14, -78)); q = At(m, "pearl", h.o + (0, -14, -78)); pr = glow("#F6D8FF", "#FFFFFF", "#CFF4FF", "#FFF4D8", sz=7, lo=.5); m.ball("pearl", q.o, (22, 22, 22), pr)
        for i in range(7): a = 2 * math.pi * i / 7; q.spike((9 * math.cos(a), 9 * math.sin(a), 0), (math.cos(a + .5), math.sin(a + .5), .5), 17, 7, glow("#FFF3B0", "#FFC23A", "#F0640E", v=.7, lo=0), 4, .6)
    return m


AZ = ["#0A2E5C", "#11559C", "#1E86CE", "#58BDF0", "#C4F0FF"]
def azure(): return dragon(AZ, ("#C8B27A", "#EEDDA8", "#FFF8DC"), ("#0E5A6E", "#1FA3A8", "#7CE8D8", "#F0FFF8"), ("#8A6420", "#D8A63A", "#FFE9A0"))
def celestial(): return dragon(["#6E3A06", "#B8720E", "#EAAA22", "#FFD85A", "#FFF8C0"], ("#A82A1E", "#D8503A", "#F88A6A"), ("#7A0E12", "#C4241E", "#F4683A", "#FFD27A"), ("#8A8272", "#D8D0BC", "#FFFFFF"))


def staff():
    """The Monkey King's gold-banded cudgel, one block long and pointing to -z: the game stretches it."""
    m, b = new(43, 3); iron = Pt("#3A0A0E", "#7A1418", "#B4262A", "#E8584A", an=(1, 1, .3), sz=2); writ = lambda c: over(GOLDP(c), rgb("#7A1418"), ((np.abs((c.p[:, 2] * 1.7) % 2 - 1) < .36) & (np.abs((c.p[:, 1] + c.p[:, 0]) * 1.9 % 1.4 - .7) < .42)) * .9)
    for t in (0, 45): b((0, 8, -8), (3.2, 3.2, 14), iron, (0, 0, t)); b((0, 8, -14.9), (4.4, 4.4, 2.2), writ, (0, 0, t)); b((0, 8, -1.1), (4.4, 4.4, 2.2), writ, (0, 0, t)); b((0, 8, -13.4), (4.8, 4.8, .5), GOLDP, (0, 0, t)); b((0, 8, -2.6), (4.8, 4.8, .5), GOLDP, (0, 0, t)); b((0, 8, -8), (3.6, 3.6, .7), GOLDP, (0, 0, t))
    return m


def slam():
    """Where the cudgel comes down: a crown of thrown stone and gold."""
    m, b = new(45); rg = np.random.default_rng(2); g = glow("#D8900E", "#FFD24A", "#FFFBE0")
    for r, n, l in ((14, 9, 34), (24, 13, 24), (33, 15, 14)): ring(n, 1, lambda i, a, x, z, t: b.spike((x * r, -2, z * r), (x * .9, 1, z * .9), l * rg.uniform(.8, 1.2), 12, STONE if i % 3 else g, 4, .8), off=rg.uniform(0, 1))
    ring(30, 1, lambda i, a, x, z, t: b((x * 44, 2, z * 44), (10, 5, 4), g, (-30, t, 0))); return m


def hair():
    """A pinch of the Monkey King's hairs, blown off the palm; each becomes a clone."""
    m, b = new(47); rg = np.random.default_rng(3); f = glow("#8A4A0E", "#E09A2A", "#FFE07A", "#FFFFFF", v=.5, lo=.1)
    for i in range(16): a = rg.uniform(0, 6.28); o = np.array([12 * math.cos(a), 24 + rg.uniform(-14, 14), 12 * math.sin(a)]); m.bone("h%d" % i, "root", o); d = np.array([math.cos(a), rg.uniform(-.2, .9), math.sin(a)]); m.loft("h%d" % i, [o, o + d * 9 + (0, 3, 0), o + d * 19 + (0, -1, 0)], [(2.6, 2.6), (2, 2), (.8, .8)], f, seg=4, fine=1)
    return m


def cloud():
    """The somersault cloud: a puffed bank with curled scrolls, tinted gold and rose below."""
    m, b = new(49); m.bone("body", "root", (0, 14, 0)); c = At(m, "body", (0, 14, 0)); rg = np.random.default_rng(6)
    def puff(q): y = np.clip((q.p[:, 1] + 2) / 30 + .16 * (noise(q.p, 7) - .5), 0, .999); return ramp(["#E88AA8", "#F9C2B4", "#FFE6B8", "#FFFFFF", "#FFFFFF"], np.floor(y * 9) / 9)
    for x, y, z, s in ((0, 0, 0, 40), (0, 1, -22, 32), (0, 0, 22, 34), (22, -2, -8, 28), (-22, -2, -8, 28), (21, -3, 15, 27), (-21, -3, 15, 27), (0, -3, 42, 24), (14, -4, 38, 20), (-14, -4, 38, 20), (0, -4, 58, 16), (6, -4, 70, 10), (32, -5, 3, 18), (-32, -5, 3, 18), (13, 0, -34, 20), (-13, 0, -34, 20)): m.ball("body", c.o + (x, y - 2 + (3 if abs(x) > 10 or z > 30 else 0), z), (s, s * .86, s), puff)
    for s in (1, -1):
        for x, y, z, k in ((33, 3, -14, 1), (27, 2, 30, .8), (16, 5, -40, .85)):
            for i in range(13): t = i * .56; r = (1.6 + i * .78) * k; c((s * (x + r * math.cos(t) * .5), y + r * math.sin(t), z + r * math.cos(t) * .86), (4.4, r * .5 + 2, r * .5 + 2), flat("#F2A63A") if i > 7 else flat("#FFFFFF"), (math.degrees(t), s * 30, 0))
    return m


def fly():
    """One of the seventy-two: a fly, with a monkey's tail that will not go away."""
    m, b = new(51, 1.5, ("body", (0, 20, 0))); c = At(m, "body", (0, 20, 0)); bl = Pt("#0E1420", "#1E3A4A", "#2E7A7A", "#8AE8C0", sz=4, lo=.4)
    for z, w, h_ in ((14, 22, 19), (4, 19, 18), (24, 17, 15), (31, 10, 9)): c((0, 0, z), (w, h_, 11), bl); c((0, 0, z), (w * .72, h_ * 1.18, 10), bl)
    c((0, 2, -9), (19, 18, 14), bl); c((0, 1, -20), (16, 13, 11), flat("#1A1E28"))
    for s in (1, -1):
        c((s * 8, 3, -21), (9, 12, 11), Pt("#5E0A12", "#B81E22", "#FF6A4A", sz=2), (0, 0, s * 10)); c.spike((s * 2, 6, -25), (s * .4, .7, -1), 10, 2.4, INK, 3, 1); m.bone("left_wing" if s > 0 else "right_wing", "body", (s * 6, 30, -4)); w = At(m, "left_wing" if s > 0 else "right_wing", (s * 6, 30, -4)); w((s * 13, 2, 14), (17, 1.2, 38), alpha(Pt("#8FD8E8", "#E4FBFF", "#FFFFFF", sz=5), .55), (6, s * 26, 0)); w((s * 8, 2.6, 8), (2, 1.4, 34), INK, (6, s * 20, 0))
        for i in range(3): z = -11 + i * 8; m.loft("body", [(s * 8, 14, z), (s * 19, 11, z - 3 + i * 3), (s * 22, 1, z - 6 + i * 6)], [(2.6, 2.6), (2, 2), (1.6, 1.6)], INK, seg=4, fine=1)
    m.chain("tl", "body", [(0, 20, 34), (0, 24, 48), (0, 36, 56)]); m.loft(lambda v: "tl%d" % min(2, int(v * 3)), [(0, 20, 34), (0, 22, 48), (0, 36, 57), (0, 50, 50), (0, 48, 41)], [(5, 5), (4.6, 4.6), (4.6, 4.6), (5, 5), (4, 4)], Pt("#7A4414", "#C8842A", "#F4C060"), seg=12, fine=1); return m


def boulder():
    """Another of the seventy-two: the stone egg of Flower-Fruit Mountain he was born from."""
    m, b = new(53); rg = np.random.default_rng(9); mossy = lambda c: over(STONE(c), np.asarray(Pt("#2E4A1E", "#4E7A2A", "#86AE48", sz=3)(c)), ((c.n[:, 1] > .35) & (noise(c.p, 9, 4) > .42)) * 1.)
    for i in range(20): a, y = rg.uniform(0, 6.28), rg.uniform(0, 1); r = 13 * math.sin(math.pi * (.16 + .74 * y)); w = 20 + 14 * math.sin(math.pi * (.1 + .8 * y)); b((r * math.cos(a), 6 + 38 * y, r * math.sin(a)), (w, 17, w * .9), mossy, (rg.uniform(-14, 14), rg.uniform(0, 90), rg.uniform(-14, 14)))
    b((0, 22, 0), (38, 36, 36), mossy, (0, 24, 0)); b((0, 46, 0), (24, 12, 22), mossy, (4, 40, 6)); g = glow("#D8900E", "#FFD24A", "#FFFBE0")
    for a, l in ((0, 26), (40, 11), (-36, 13), (90, 12)): b((3 * math.sin(math.radians(a)), 30, -20.4), (1.8, l, 3), g, (0, 0, a))
    return m


TIGER = lambda c: over(Pt("#8FA2B8", "#C2CEDC", "#EDF2F7", "#FFFFFF", lo=.52, sz=9)(c), rgb("#141824"), (np.abs((c.p[:, 2] * .9 + 7 * np.sin(c.p[:, 1] * .11 + 1.4 * np.sign(c.p[:, 0])) + 6 * noise(c.p, 14, 3)) % 17 - 8.5) < 1.9 + 1.5 * noise(c.p, 8, 7)) * ((c.p[:, 1] > 26) & (c.n[:, 1] > -.6) & (np.abs(c.p[:, 0]) > 4)) * 1.)


def tiger():
    m = voxkit.Beast(1.2, 55); eye = picture("#4AD8FF", lambda x, y, r: [("#E8FFFF", r < .55), ("#06121E", np.hypot(x * 1.5, y) < .3)], "#0A0E14", .3); h, j = beast4(m, TIGER, TIGER, IRON, eye); st = flat("#141824")
    for y, w in ((15.6, 13), (11.6, 9), (19.4, 9)): h((0, y, -18 + (15 - y) * .4), (w, 1.8, 7), st, (24, 0, 0))                               # the character for king on its brow
    h((0, 15.6, -17.4), (2, 10, 7), st, (24, 0, 0))
    for s in (1, -1):
        for i in range(3): h.spike((s * 9, -2 - i * 2.4, -31), (s, .12 - i * .16, .1), 22, 1.5, flat("#FFFFFF"), 3, 1)
        for i in range(4): At(m, ("left" if s > 0 else "right") + "_front_leg", (s * 22, 70, -30)).spike((0, -i * 7, 6), (s * .7, .5, 1), 22, 9, glow("#2A7AD8", "#8AD8FF", "#FFFFFF", v=.6, lo=.1), 4, .6)
    V.tail(m, "tl", [(0, 88, 62), (0, 82, 84), (0, 62, 104), (0, 60, 128), (0, 80, 142)], [(11, 11), (11, 11), (10, 10), (10, 10), (8, 8)], TIGER, 3); return m


def bird(cols, tailcols, crest, big=True):
    """A phoenix with its wings spread, looking to -z."""
    m, b = new(57, 1.2); m.bone("body", "root", (0, 60, 0)); m.bone("head", "body", (0, 84, -26)); c = At(m, "body", (0, 60, 0)); fe = Pt(*cols, lo=.36, sz=4); vane = Pt(*cols, v=-.35, lo=.7, sz=3); tv = Pt(*tailcols, v=-.4, lo=.72, sz=4)
    m.loft("body", [(0, 58, 30), (0, 58, 10), (0, 62, -10), (0, 74, -24), (0, 88, -30)], [(14, 14), (27, 27), (30, 32), (20, 22), (14, 15)], fe, fine=3)
    for i in range(10): c.spike(((i % 3 - 1) * 8, 2 - i * 1.4, -22 + i * 5), ((i % 3 - 1) * .3, -.45, 1), 17, 11, fe, 3, .5)
    h = At(m, "head", (0, 88, -30)); h((0, 5, -4), (15, 15, 17), fe); h((0, 5, -4), (17, 10, 13), fe); h.spike((0, 4, -11), (0, -.2, -1), 17, 8, GOLDP, 4, 1)
    e = picture("#FFF2A8", lambda x, y, r: [("#101018", r < .5), ("#FFFFFF", np.hypot(x + .2, y - .3) < .18)], "#3A0A08", .2)
    for s in (1, -1): h.m.decal("head", h.o + np.array([s * 8.8, 6, -6]), (0, 0, s), (0, 1, 0), 6, 5, e)
    for i in range(5): h.spike((0, 12, -4 + i * 2), ((i - 2) * .22, 1, .55 + i * .15), 24 - abs(i - 1) * 3, 6, Pt(*crest, v=.6, lo=.1), 5, .5)
    for s, n in ((1, "left_wing"), (-1, "right_wing")):
        m.bone(n, "body", (s * 12, 72, -10)); m.bone(n + "_tip", n, (s * 58, 92, -14)); arm = spline([(s * 12, 72, -10), (s * 34, 88, -16), (s * 58, 92, -14), (s * 88, 100, -4)], 8); who = lambda f: n + "_tip" if f > .6 else n
        for row, (cnt, l0, l1, w, up, p) in enumerate(((12, 40, 66, 13, 0, vane), (11, 24, 34, 11, 2, fe), (10, 13, 17, 9, 4, Pt(*crest)))):
            for i in range(cnt): f = (i + .5) / cnt; o = arm[int(f * (len(arm) - 1))]; a = math.radians(4 + 62 * f ** 1.4); d = unit((s * math.sin(a), -.22 + .3 * f, math.cos(a))); m.blade(who(f), [o + (0, up, 0), o + d * (l0 + (l1 - l0) * f) * .5 + (0, up, 0), o + d * (l0 + (l1 - l0) * f) + (0, up - 3, 0)], w, (math.cos(a), 0, -s * math.sin(a)), p)
        m.loft(n, list(arm[0:15:7]), [(11, 11), (10, 9), (8, 7)], fe, fine=2); m.loft(n + "_tip", list(arm[14::5]), [(8, 7), (5, 5)], fe, fine=2); m.loft("body", [(s * 6, 50, 6), (s * 7, 38, 14)], [(7, 7), (4, 4)], fe, fine=1); [At(m, "body", (s * 7, 37, 14)).spike((t * 2, 0, 0), (t * .4, -1, -.3), 9, 3, GOLDP, 3, 1) for t in (-1, 0, 1)]
    m.chain("tl", "body", [(0, 58, 28), (0, 52, 66), (0, 40, 104)])
    for k in range(5):
        x = (k - 2) * 1.; pts = [(x * 4, 58, 26), (x * 12, 56 - abs(x) * 2, 62), (x * 22, 44, 100), (x * 30, 40 + abs(x) * 4, 132 - abs(x) * 8)]; m.blade(lambda f: "tl%d" % min(2, int(f * 3)), pts, 13, (1, .1, 0), tv); q = At(m, "tl2", pts[-1]); q((0, 1, 0), (15, 3, 17), Pt(*crest)); q((0, 1.6, 0), (9, 3.4, 10), GOLDP); q((0, 2.2, 0), (4.6, 3.6, 5), flat(tailcols[0]))
    return m


def vermilion(): return bird(("#7A0E12", "#C4241E", "#F4683A", "#FFC24A", "#FFF6B0"), ("#8A0E1A", "#E03A22", "#FF9A2E", "#FFE27A"), ("#F0842A", "#FFD24A", "#FFFBE0"))
def anka(): return bird(("#0E4A3A", "#1E8A5E", "#5EC88A", "#C2F0A8", "#FFFFFF"), ("#7A1420", "#B8283A", "#2E9A6A", "#D8F0A0"), ("#C8301E", "#F2C24A", "#FFFBE0"))


def tortoise():
    """The Black Tortoise of the north and the snake wound round it."""
    m = voxkit.Beast(1.0, 59); base(m, (0, 40, 6), (0, 52, -58), (0, 40, 62), (0, 46, -72)); hide = scaled(["#0C1622", "#1C3246", "#35566E", "#6E94A8"], ("#5A6A5E", "#8FA08A"), 8); sn = scaled(["#0E3A2A", "#1E7A52", "#4EC07E", "#C4F0A8"], ("#D8C88A", "#FFF4C8"), 7)
    def sh(c):
        x, z = c.p[:, 0] / 25, c.p[:, 2] / 22; k = np.round(z); x = x + .5 * (k % 2); d = np.maximum(np.abs(x - np.round(x)) * 1.0 + np.abs(z - k) * .55, np.abs(z - k)); col = Pt("#0E1620", "#22384A", "#3E6478", "#7AA8B4", lo=.36, sz=7)(c); return over(over(col, rgb("#05080E"), (d > .43) * 1.), rgb("#4EE0E8"), ((d < .40) & (d > .345)) * .85)
    for y, w, l in ((40, 96, 112), (52, 90, 104), (64, 76, 88), (74, 56, 66), (82, 34, 42)): m.box("body", (0, y, 4), (w, 13, l * .82), sh); m.box("body", (0, y - .4, 4), (w * .82, 13, l), sh)
    m.box("body", (0, 32, 4), (76, 10, 90), Pt("#6E6A4A", "#A8A070", "#D8D0A0")); b = At(m, "body", (0, 0, 0)); ring(18, 1, lambda i, a, x, z, t: b((x * 50, 38, 4 + z * 58), (17, 7, 9), GOLDP if i % 3 == 0 else IRON, (14, t, 0)))
    h, j = At(m, "head", (0, 54, -70)), At(m, "jaw", (0, 54, -70)); m.loft("body", [(0, 42, -44), (0, 48, -60), (0, 54, -72)], [(26, 24), (22, 21), (22, 20)], hide, fine=3); h((0, 2, -10), (25, 18, 25), hide); h((0, 2, -26), (19, 14, 12), hide); h((0, -2, -33), (12, 9, 5), flat("#C8B47A")); j((0, -10, -16), (20, 6, 26), hide); eye = picture("#FFD24A", lambda x, y, r: [("#0A0A10", r < .4)], "#05080E", .3)
    def side(s, n):
        look(h, s, (13, 5, -17), 82, 0, 7, 6, eye); h((s * 11, 10, -16), (6, 4, 12), hide); h.spike((s * 7, 11, -4), (s * .2, .5, 1), 18, 7, IRON, 4, 1)
        for q, x, z in (("_front", 40, -30), ("_rear", 38, 40)): limb(m, n + q + "_leg", [(s * 30, 38, z), (s * (x + 4), 28, z), (s * (x + 5), 8, z - 4)], [(26, 28), (24, 25), (22, 24)], hide, low=n + q + "_low", at=.6); paw(m, n + q + "_low", (s * (x + 5), 8, z - 4), 21, hide, IVORY, 4, 9, .3, 4)
    mirror(side); m.bone("snake", "body", (0, 80, 0)); pts = [(46, 50, 58), (0, 60, 66), (-52, 56, 28), (-42, 66, -30), (6, 72, -46), (46, 72, -8), (30, 86, 32), (-14, 94, 26), (-22, 100, -4), (0, 114, -14), (4, 134, -4), (0, 146, -22), (0, 142, -40)]; m.loft("snake", pts, [(5, 5), (10, 10), (13, 13), (15, 15), (16, 16), (16, 16), (15, 15), (15, 15), (14, 14), (13, 13), (13, 13), (13, 13), (12, 12)], sn, seg=34, fine=2)
    q = At(m, "snake", (0, 142, -44)); q((0, 1, -6), (17, 11, 20), sn); q((0, 0, -17), (12, 8, 8), sn); q((0, -5, -20), (1.6, 1, 14), flat("#E8303A")); [q((s * 7.4, 4, -11), (3, 4, 5), flat("#FFE04A")) for s in (1, -1)]; m.loft("tl0" if "tl0" in m.by else "body", [(0, 38, 58), (0, 34, 72), (0, 28, 84)], [(14, 12), (10, 9), (3, 3)], hide, fine=2); return m


def palm():
    """A ring of breath: what the tiger's roar throws forward."""
    m, b = new(61); w = alpha(glow("#4AA8E8", "#B8ECFF", "#FFFFFF"), .75)
    for r, z in ((34, 0), (27, 9), (20, 18)): ring(26, 1, lambda i, a, x, y, t: b((x * r, 40 + y * r, z), (r * .27, 5, 4), w, (0, 0, -math.degrees(a))))
    return m


# ------------------------------------------------------------------ Palestine
BARK = Pt("#2E2620", "#54483C", "#7E7060", "#AEA08A", "#D8CCB4", an=(1, .3, 1), sz=4, lo=.38, amp=.7)
OLEAF = Pt("#2A4A2E", "#4E7446", "#84A070", "#C2D2AE", "#EEF6E0", lo=.36, sz=5, amp=.7)


def olive_leaf(big=True):
    m, b = new(63, 2, ("leaf", (0, 8, 0))); c = At(m, "leaf", (0, 8, 0)); lv = glow("#2E6A2A", "#5EA83E", "#B4E46A", "#F4FFC8", sz=4)
    for i in range(12): f = (i + .5) / 12; w = 11 * math.sin(math.pi * f) ** .8 + .8; c((0, 0, -20 + i * 3.4), (w, 1.4, 3.6), lv); c((0, .5, -20 + i * 3.4), (1.6, 1.6, 3.6), flat("#FFFBD8"))
    c((0, 0, 23), (1.6, 1.6, 8), flat("#8A6A3A")); return m


def tuft(b, o, r, n, rg, leafp=OLEAF, sz=9):
    """A cloud of narrow silver-green leaves."""
    b.m.ball(b.bone, b.o + o, (r * 1.5, r * 1.15, r * 1.5), leafp)
    for i in range(n): d = unit(rg.normal(size=3) * (1, .8, 1) + (0, .15, 0)); b.spike(np.array(o) + d * r * .55, d + rg.normal(size=3) * .35, sz * rg.uniform(1, 1.7), 5.4, leafp, 2, .4)


def sapling():
    m, b = new(65, 1.5, ("top", (0, 4, 0))); rg = np.random.default_rng(4); c = At(m, "top", (0, 0, 0)); m.loft("top", [(0, 0, 0), (1.6, 10, 0), (-.6, 20, 1), (.6, 31, 0)], [(4, 4), (3, 3), (2.4, 2.4), (1.6, 1.6)], BARK, seg=5, fine=1); b((0, .6, 0), (17, 2.4, 17), Pt("#4A2E1A", "#7A5030", "#A87A4E"), (0, 30, 0))
    for i in range(15): y = 11 + i * 1.5; a = i * 2.4; c.spike((0, y, 0), (math.cos(a), .75, math.sin(a)), 13, 4.6, OLEAF, 4, .35)
    return m


def tree():
    """An olive a thousand years old: a hollow, twisted trunk and a silver crown with fruit."""
    m, b = new(67, 1.1, ("trunk", (0, 0, 0)), ("crown", (0, 60, 0))); rg = np.random.default_rng(21); t, c = At(m, "trunk", (0, 0, 0)), At(m, "crown", (0, 0, 0))
    for i in range(9): a = 2 * math.pi * i / 9; g = lambda r, q, y: (r * math.cos(a + q), y, r * .85 * math.sin(a + q)); m.loft("trunk", [g(33, 0, -1), g(18, .25, 9), g(13, .75, 26), g(12, 1.3, 44), g(17, 1.8, 62)], [(9, 8), (13, 12), (13, 12), (12, 11), (9, 9)], BARK, seg=8, fine=2)
    t((3, 24, -15), (8, 19, 6), flat("#1A1410"), (0, 0, 14)); t((0, 36, 0), (20, 50, 18), BARK)
    ends = []
    for i, (a, l, y) in enumerate(((.3, 44, 88), (1.5, 38, 94), (2.6, 46, 84), (3.7, 40, 92), (4.7, 44, 86), (5.6, 34, 98), (0, 6, 104))): e = np.array([l * math.cos(a), y, l * math.sin(a)]); m.loft("trunk", [(8 * math.cos(a), 52, 8 * math.sin(a)), (l * .5 * math.cos(a + .3), 70, l * .5 * math.sin(a + .3)), e], [(12, 12), (8, 8), (4, 4)], BARK, seg=5, fine=1); ends.append(e)
    for e in ends: tuft(c, e, 23, 26, rg); [tuft(c, e + (rg.uniform(-19, 19), rg.uniform(-9, 13), rg.uniform(-19, 19)), 13, 11, rg) for _ in range(2)]
    for i in range(44): e = ends[i % 7]; d = unit(rg.normal(size=3) * (1, .5, 1) - (0, .35, 0)); c(e + d * 22, (3.6, 4.8, 3.6), Pt("#2A1430", "#5E2E5A", "#9A5E8A") if i % 3 else Pt("#5E7A1E", "#9AB83E", "#D8E88A"))
    return m


def roots():
    """Olive roots closing round a captive."""
    m, b = new(69); rg = np.random.default_rng(5)
    for i in range(9):
        a = 2 * math.pi * i / 9; n = "root%d" % i; m.bone(n, "root", (22 * math.cos(a), 0, 22 * math.sin(a))); q = lambda r, s, y: (r * math.cos(a + s), y, r * math.sin(a + s)); tall = 30 + 14 * (i % 3); pts = [q(27, 0, -4), q(21, .3, tall * .28), q(14, .9, tall * .55), q(10.4, 1.7, tall * .8), q(9, 2.7, tall)]; m.loft(n, pts, [(9, 9), (8, 8), (6.4, 6.4), (5, 5), (2, 2)], BARK, seg=9, fine=2); r = At(m, n, (0, 0, 0)); P_ = spline(pts, 6)
        for k in (7, 12, 17, 22): r.spike(P_[k], (math.cos(a) + rg.uniform(-.4, .4), .8, math.sin(a) + rg.uniform(-.4, .4)), 9, 4, OLEAF, 2, .4)
        r.spike(pts[0], (math.cos(a), .06, math.sin(a)), 17, 9, BARK, 3)
    return m


TAT = ["....#......#....", "...###....###...", "..#####..#####..", ".###.######.###.", "..#...####...#..", ".....##..##.....", "..#...####...#..", ".###.######.###.", "..#####..#####..", "...###....###...", "....#......#....", "................"]
TAT = np.array([[q == "#" for q in r] for r in TAT])
def tatreez(px=1.15, back="#15131A", thread="#C4202C"):
    """Cross-stitch of a Palestinian thobe: red stars on black, a green and gold edge."""
    def f(c):
        n = np.abs(c.n); a = np.where(n[:, 0] > .6, c.p[:, 2], c.p[:, 0]); y = np.where(n[:, 1] > .6, c.p[:, 2], c.p[:, 1]); i, j = np.floor(y / px).astype(int), np.floor(a / px).astype(int); hit = TAT[i % 12, j % 16]; col = np.broadcast_to(rgb(back), (len(a), 3)).copy().astype(float)
        col = over(col, rgb(thread), hit * 1.); col = over(col, rgb("#E8B73E"), ((i % 12 == 11) & (j % 4 == 0)) * 1.); col = over(col, rgb("#2E8A4E"), ((i % 12 == 5) & (j % 16 > 6) & (j % 16 < 9)) * 1.); return col * (.86 + .2 * noise(c.p, 1.2, 5))[:, None]
    return f


def arch():
    """A gate of Jerusalem stone: banded pointed arch, tatreez down the piers and across the head, an olive carved over it, an old key hanging."""
    m, b = new(71, 1.2, ("key", (0, 62, 0))); lime = Pt("#A88A62", "#CDB288", "#E8D4AC", "#F8ECCC", lo=.45, sz=6, amp=.6); rose_ = Pt("#8E5A44", "#B87A5E", "#D8A284", lo=.45, sz=6); T_ = tatreez(); rg = np.random.default_rng(3)
    for s in (1, -1):
        for i in range(8): w = 17 + (i % 2) * 1.6; b((s * 34, 4 + i * 8, 0), (w, 7.7, 17 + (i % 2) * 1.6), lime if i % 2 else rose_)
        b((s * 34, 2, 0), (23, 6, 23), lime); b((s * 34, 65, 0), (22, 5, 22), lime); b((s * 34, 33, 0), (9, 52, 20.4), T_); b((s * 25.4, 33, 0), (1, 52, 9), T_); b((s * 42.9, 33, 0), (1, 52, 9), T_)
        for i in range(8):
            t = math.radians(4 + i * 9.4); x, y = -14 + 48 * math.cos(t), 66 + 48 * math.sin(t); b((s * x, y, 0), (15, 9.4, 17 + (i % 2) * 1.4), lime if i % 2 else rose_, (0, 0, s * math.degrees(t)))
        b((s * 32, 92, 0), (20, 44, 14), lime); b((s * 18, 108, 0), (28, 12, 14), lime)
    b((0, 107, 0), (14, 19, 20), lime); b((0, 119, 0), (88, 11, 18), lime); b((0, 119, 0), (84, 8, 19.4), T_); b((0, 126, 0), (94, 4, 22), lime)
    for i in range(9): b(((i - 4) * 10.6, 131, 0), (7, 7, 16), lime); b(((i - 4) * 10.6, 136, 0), (4, 5, 13), lime)
    for z in (-9.6, 9.6):
        q = At(m, "root", (0, 100, z)); q((0, 6, 0), (2, 15, 2.4), BARK)
        for i in range(5):
            for s in (1, -1): q((s * 5, 1 + i * 3, 0), (8, 2.8, 2.6), Pt("#2E7A3E", "#5EB05A", "#B0E08A"), (0, 0, s * 34))
    k = At(m, "key", (0, 80, 0)); k((0, 10, 0), (1.2, 18, 1.2), IRON); k((0, -7, 0), (3.4, 24, 3.4), GOLDP); [k((7 * math.cos(a) * .8, 6 + 5.6 * math.sin(a), 0), (4.4, 3.6, 3.4), GOLDP, (0, 0, math.degrees(a) + 90)) for a in np.linspace(0, 5.5, 8)]; k((4.6, -16, 0), (7, 3, 3), GOLDP); k((4, -11, 0), (5, 3, 3), GOLDP); return m


def lotan():
    """One head of Lotan, the seven-headed serpent of the Canaanite sea, rising out of its own wave. One of them per olive tree."""
    m = voxkit.Beast(1.0, 73); m.bone("root", None, (0, 0, 0)); sc = scaled(["#062A3A", "#0E5668", "#1E9096", "#6ED4C2", "#E0FFF0"], ("#B8A05E", "#E8D898", "#FFF8D8"), 8); fin = Pt("#5E1420", "#B02A3A", "#F0685A", "#FFC8A0", v=.5, lo=.15, sz=4); horn = Pt("#7A6A48", "#C4B080", "#F4E8C0"); pts = [(0, -8, 26), (0, 22, 34), (0, 58, 22), (0, 92, 2), (0, 122, 4), (0, 138, -12)]; m.chain("nk", "root", pts[:5])
    F = spline(pts, 8); W = lambda f: 42 - 18 * f
    for i in range(5): m.loft("nk%d" % i, [F[k] for k in range(i * 8, i * 8 + 9, 2)], [(W(i / 5), W(i / 5) * 1.05), (W((i + 1) / 5), W((i + 1) / 5) * 1.05)] if False else [(W((i + q / 4) / 5),) * 2 for q in range(5)], sc, up=(0, 0, 1), seg=3, fine=3)
    for k in range(3, 38, 3): T_ = unit(F[min(k + 1, 40)] - F[k - 1]); back = unit(np.cross((1, 0, 0), T_)); back = back if back[2] > 0 else -back; At(m, "nk%d" % min(4, k // 8), F[k]).spike(back * W(k / 40) * .45, back + (0, .7, 0), 19, 12, fin, 3, .3)
    m.bone("head", "nk4", pts[-1]); m.bone("jaw", "head", pts[-1]); h, j = At(m, "head", pts[-1]), At(m, "jaw", pts[-1]); h((0, 4, -4), (30, 21, 26), sc); h((0, 3, -6), (35, 13, 20), sc); h((0, 0, -26), (24, 13, 26), sc); h((0, 5, -24), (13, 7, 28), sc, (8, 0, 0)); h((0, -1, -40), (19, 10, 8), sc); h((0, -7, -26), (18, 2, 28), flat("#7A1A22")); j((0, -13, -10), (26, 8, 20), sc); j((0, -14, -29), (18, 6, 26), sc); j((0, -10, -28), (12, 1.6, 24), flat("#D8505A")); eye = picture("#FFE04A", lambda x, y, r: [("#F07A1E", r > .6), ("#0A0A10", np.abs(x) < .18)], "#04141A", .32)
    def side(s, n):
        h((s * 11, 10, -15), (12, 8, 5), INK, (0, -s * 26, -s * 12)); look(h, s, (13, 9.6, -17.6), 34, 14, 11, 7.4, eye); h((s * 11, 15.6, -15), (16, 5, 9), sc, (8, -s * 16, -s * 20)); h.spike((s * 9, 14, -2), (s * .35, .75, 1), 34, 9, horn, 5, 1); h((s * 5, 5.6, -43.4), (3, 2.4, 2), INK)
        for a, l in ((.75, 30), (.3, 34), (-.15, 30), (-.6, 22)): h.spike((s * 15, 3 + a * 6, 0), (s, a, .55), l, 11, fin, 4, .25)
        for x, z, l in ((8, -41, 14), (9.6, -34, 6), (10.4, -27, 6), (10.6, -20, 5)): h.spike((s * x, -6, z), (0, -1, 0), l, 4, IVORY, 3, 1)
        for x, z, l in ((7, -38, 9), (7.8, -31, 5), (8, -24, 5)): j.spike((s * x, -11, z), (0, 1, 0), l, 3.6, IVORY, 3, 1)
    mirror(side); w = At(m, "root", (0, 0, 26)); W_ = alpha(glow("#0E5A84", "#2AA0C8", "#A8ECF6", "#FFFFFF", v=.5, lo=.2), .85)
    for r, n, l in ((30, 13, 30), (40, 16, 18)): ring(n, 1, lambda i, a, x, z, t: w.spike((x * r, -4, z * r), (x * .7, 1, z * .7), l * (1 + .25 * (i % 2)), 14, W_, 4, .7))
    ring(24, 1, lambda i, a, x, z, t: w((x * 50, 1.4, z * 50), (15, 4, 9), flat("#EAFBFF"), (0, t, 0))); return m


MODELS = dict(cn_azure=azure, cn_celestial=celestial, cn_staff=staff, cn_slam=slam, cn_hair=hair, cn_cloud=cloud, cn_fly=fly, cn_stone=boulder, cn_tiger=tiger, cn_bird=vermilion, cn_tortoise=tortoise, cn_roar=palm,
              ps_leaf=olive_leaf, ps_sapling=sapling, ps_tree=tree, ps_roots=roots, ps_arch=arch, ps_lotan=lotan, ps_anka=anka)
VIEWS = dict(cn_azure=((58, 12), (20, 6)), cn_celestial=((58, 12), (20, 6)), cn_slam=((30, 30),), cn_staff=((60, 20),), ps_leaf=((40, 40),), cn_tortoise=((36, 14), (90, 8)))
if __name__ == "__main__": run(MODELS, VIEWS)
