"""German and Spanish models."""
from nat_kit import *  # noqa: F401,F403
from nat_kit import P as Pt

OAK = Pt("#24140C", "#432A18", "#694425", "#8F6338", an=(1, .22, 1), sz=3, lo=.35)
EMBER = glow("#7A1E0C", "#D8480E", "#FFB02E", "#FFF3B0", sz=6, lo=.4)
LEAF = Pt("#2E5A1E", "#4E8A2C", "#7CB83E", "#B9DE6A", lo=.45, sz=4)
TILE = ["#F4F1E6", "#1E4FA8", "#E8B02E", "#2E8F6A"]


def azulejo(w=16):
    """Glazed tiles: a blue star with a yellow heart on white, green corners, white joints."""
    def f(c):
        n = np.abs(c.n); a = np.where(n[:, 0] > .6, c.p[:, 2], c.p[:, 0]); b = np.where(n[:, 1] > .6, c.p[:, 2], c.p[:, 1]); x, y = (a / w) % 1 * 2 - 1, (b / w) % 1 * 2 - 1; r, d = np.hypot(x, y), np.minimum(np.abs(x) + np.abs(y), np.maximum(np.abs(x), np.abs(y)) * 1.38)
        col = np.broadcast_to(rgb(TILE[0]), (len(x), 3)).copy().astype(float)
        for q, h in ((d < .86, TILE[1]), (d < .66, TILE[0]), (d < .54, TILE[1]), (r < .34, TILE[2]), (r < .16, TILE[1]), (np.hypot(np.abs(x) - 1, np.abs(y) - 1) < .42, TILE[3]), (np.hypot(np.abs(x) - 1, np.abs(y) - 1) < .22, TILE[2]), (np.maximum(np.abs(x), np.abs(y)) > .95, "#B9B4A4")): col = over(col, rgb(h), q * 1.)
        return col * (.94 + .1 * noise(c.p, 6, 3))[:, None]
    return f


def leaf(b, o, d, k, paint=LEAF, side=(1, 0, 0)):
    """A heart-shaped linden leaf from its stalk."""
    o, d, x = np.array(o, float), unit(d), unit(side); n = np.cross(x, d)
    for i, w in enumerate((.62, .98, 1.12, 1.08, .92, .70, .46, .22)): b.m.solid(b.bone, b.o + o + d * (i + .5) * k * .16, np.stack([x, d, n], 1), (w * k, k * .165, 1.3), paint)
    for q in (1, -1): b.m.solid(b.bone, b.o + o + x * q * k * .3 - d * k * .05, np.stack([x, d, n], 1), (k * .42, k * .16, 1.3), paint)
    b.m.solid(b.bone, b.o + o + d * k * .5, np.stack([x, d, n], 1), (1.4, k * 1.3, 2), flat("#C9E08A")); b.m.solid(b.bone, b.o + o - d * k * .3, np.stack([x, d, n], 1), (1.6, k * .5, 1.8), flat("#6A4A22"))


def dragon_blood():
    """Siegfried's hardened skin: dragon scales standing round the body, and the linden leaf that covered one spot of his back. Sized for a player (x3)."""
    m, b = new(3, 1.5, ("scales", (0, 54, 0)), ("leaf", (0, 60, 12))); sc = At(m, "scales", (0, 0, 0)); red = Pt("#3E0A10", "#7C1218", "#BE2A22", "#F0683A", "#FFC27A", lo=.36, sz=4, v=.25)
    for r, (y, n, w) in enumerate(((68, 9, 15), (57, 10, 14), (46, 10, 14), (35, 11, 14), (24, 11, 13))):
        def one(i, a, x, z, t):
            if z > .55 and abs(x) < .5 and 48 < y < 72: return                                                           # bare where the leaf lay
            px, pz = x * 23, z * 15.5; sc((px, y, pz), (w, 12, 2.2), red, (-14, t, 0)); sc((px * 1.02, y - 6.6, pz * 1.02), (w * .7, 5, 2), red, (-16, t, 0)); sc((px * 1.04, y - 9.4, pz * 1.04), (w * .34, 3.4, 1.8), red, (-18, t, 0))
        ring(n, 1, one, off=.5 * (r % 2))
    for q in (1, -1):
        for i in range(4): sc((q * (22 + i), 74 - i * 7, 0), (13 - i, 8, 16 - i * 2), red, (0, 0, -q * (24 + i * 14)))
    leaf(At(m, "leaf", (0, 0, 0)), (0, 70, 13.6), (0, -1, .06), 17); return m


def amber():
    m, b = new(5, 1.5, ("stone", (0, 26, 0))); s = At(m, "stone", (0, 26, 0)); a = alpha(glow("#8A3A06", "#D97A10", "#FFB83A", "#FFE9A0", sz=9, lo=.5), lambda c: .62 + .2 * (noise(c.p, 7, 4) > .6))
    for (x, y, z), w, r in (((0, 0, 0), (30, 40, 26), (0, 20, 6)), ((0, -2, 0), (38, 26, 30), (0, 44, 0)), ((3, 12, 1), (20, 26, 20), (12, 10, 14)), ((-5, -11, 2), (26, 18, 26), (6, 66, -10)), ((0, 18, 0), (11, 18, 11), (0, 30, 24))): s((x, y, z), w, a, r)
    bug = flat("#2A1408"); s((0, 1, -6), (6, 6, 15), bug, (20, 24, 0)); s((-3, 3.6, -14), (5, 5, 5), bug, (20, 24, 0))
    for i in range(3):
        for q in (1, -1): s((q * 6, -1, -9 + i * 5), (9, 1.4, 1.4), bug, (0, q * 20, q * 28))
    for q in (1, -1): s((q * 5, 6, -3), (5, 1, 16), alpha(flat("#FFF2C8"), .8), (30, q * 26, q * 20))
    def grass(i, a_, x, z, t): b.spike((x * 15, 0, z * 15), (x * .4, 1, z * .4), 13 + 5 * (i % 3), 4.6, Pt("#5C3A10", "#A06A1C", "#E0AA48"), 3)
    ring(12, 1, grass); return m


def notes(m, n, r, y, paint):
    for i in range(n):
        a = 2 * math.pi * i / n; o = np.array([r * math.cos(a), y + 8 * math.sin(3 * a), r * math.sin(a)]); m.bone("note%d" % i, "root", o); b = At(m, "note%d" % i, o)
        b((0, -5, 0), (6, 5, 3.4), paint, (0, 0, 20)); b((2.8, 2, 0), (1.5, 15, 1.8), paint); b((5.4, 8.4, 0), (6, 2.4, 1.8), paint, (0, 0, -24))
        if i % 2: b((11, -3.6, 0), (6, 5, 3.4), paint, (0, 0, 20)); b((13.8, 3.4, 0), (1.5, 15, 1.8), paint); b((8.4, 9.8, 0), (12, 3, 1.8), paint, (0, 0, 7))


def piper():
    """The Pied Piper of Hamelin: half red, half yellow, a feathered hat, playing."""
    m, b = new(7); red, yel = Pt("#5E0F14", "#A31E22", "#D9402E", "#F47A50", sz=6), Pt("#8A5A10", "#D9A01E", "#FFD24A", "#FFF0A8", sz=6)
    pied = lambda c: np.where((c.p[:, :1] > 0), red(c), yel(c)); dep = lambda c: np.where((c.p[:, :1] > 0), yel(c), red(c))
    p = Man(m, SKIN, Pt("#4A2410", "#7E4218", "#B8692A"), pied, eye="#3E8E4A"); p.cap(18, n=5); p.skirt(dep, (24, 30), 24, 12, flat("#F7E7A0"), .7)
    for q in (1, -1): p.leg(q, cloth=red if q > 0 else yel, boot=flat("#5A3420"))
    p.arm(1, (19, 53, -13), (4, 70, -25), cuff=flat("#F7E7A0")); p.arm(-1, (-19, 48, -15), (-5, 60, -28), cloth=yel, cuff=flat("#F7E7A0"))
    h = p.h; m.loft("head", [h.o + (0, 6, -11), h.o + (0, -14, -34)], [(3.4, 3.4), (4.8, 4.8)], WOOD, seg=3, fine=1); h((0, -15, -35), (7, 7, 5), GOLDP, (-42, 0, 0))
    for i in range(4): h((0, -1 - i * 3, -17 - i * 3.6), (2, 2.4, 2.4), INK, (-42, 0, 0))
    h((0, 25.4, 0), (32, 2.6, 34), dep, (6, 0, 0)); h((0, 29, 2), (21, 8, 20), dep); h((0, 35, 4), (13, 7, 13), dep, (16, 0, 0)); h((0, 27.8, 1.6), (22.6, 3, 22), flat("#2E6A3A"))
    for i in range(6): h.spike((11, 27, 2), (.35 + i * .05, .8 - i * .10, 1), 33 - i * 3, 4, Pt("#EDEDED", "#FFFFFF", "#7CC8E8", v=.5, lo=.1), 5, .4)
    m.loft("body", [p.at(0, 67, 6), p.at(0, 48, 13), p.at(0, 22, 18)], [(28, 5), (34, 4), (40, 3)], Pt("#1E4A2A", "#2E6A3A", "#4E9A55", sz=6), up=(0, 0, 1), fine=2); notes(m, 6, 44, 78, glow("#C98A10", "#FFD24A", "#FFFBE0")); return m


def lorelei():
    """She combs her golden hair on the rock over the Rhine and sings."""
    m, b = new(9, 1.25, ("rock", (0, 0, 0))); r = At(m, "rock", (0, 0, 0)); slate = Pt("#1E2630", "#33414E", "#526676", "#7C94A2", "#A9C0C8", lo=.4, sz=8, amp=.6); rg = np.random.default_rng(3); foam = Pt("#6FC2D8", "#BFE9F2", "#FFFFFF", lo=.5)
    for i in range(26):
        a, f = rg.uniform(0, 6.28), rg.uniform(.1, 1); hh = 46 * (1 - f * .75) * rg.uniform(.8, 1.1); w = rg.uniform(16, 26); r((38 * f * math.cos(a), hh / 2 - 2, 32 * f * math.sin(a)), (w, hh, w * .9), slate, (rg.uniform(-8, 8), rg.uniform(0, 90), rg.uniform(-8, 8)))
    r((0, 22, 2), (40, 46, 36), slate, (0, 14, 0))
    ring(20, 1, lambda i, a, x, z, t: r((x * 50, 2 + 2 * (i % 3), z * 44), (17, 8 + 3 * (i % 2), 9), foam, (0, t, 6)))
    gown = Pt("#0F5A6E", "#1E8E9E", "#58C8C8", "#C2F4EC", sz=6, lo=.4); p = Man(m, PALE if False else SKIN, Pt("#A8741A", "#E0AC36", "#FFE07A", "#FFF7CC", an=(1, .3, 1), sz=3, lo=.5), gown, o=(0, 12, 0), eye="#1E8E9E", woman=True); p.cap(64, n=7)
    m.loft("body", [p.at(0, 38, 0), p.at(0, 36, -14), p.at(3, 30, -27), p.at(6, 10, -32), p.at(8, -8, -34)], [(22, 17), (24, 16), (22, 15), (19, 13), (23, 12)], gown, fine=3); m.box("body", p.at(8, -9, -36), (26, 5, 16), foam); m.box("body", p.at(0, 45, 0), (20, 4, 14), GOLDP)
    p.arm(1, (22, 58, -6), (17, 78, -8), w=(8, 7, 6)); p.arm(-1, (-22, 52, -8), (-12, 42, -20), w=(8, 7, 6)); At(m, "left_arm", p.at(14, 84, -7))((0, 0, 0), (12, 5, 2), GOLDP, (0, 90, 0))
    for i in range(7): p.h.spike((-13 + 0 * i, 18 - i * 1.6, 3 + i), (-.35, -1, -.12), 58, 6, p.hair, 6, .8)
    p.h((0, 24, -5), (22.6, 2.4, 14), GOLDP); p.h((0, 27, -10.4), (4, 5, 2), flat("#4FE0E8")); p.h((0, 4.6, -10.4), (3.4, 3.4, 1), flat("#5A1418")); return m


def whirlpool():
    """A maelstrom one block across in the plane, to be scaled up: rings of water sinking to the eye."""
    m, b = new(11, 1.5); W = glow("#06263E", "#0E5A84", "#2AA0C8", "#A8ECF6", "#FFFFFF", sz=6, lo=.40)
    for k, (r, y, n, w) in enumerate(((64, 9, 30, 15), (52, 5, 26, 14), (40, 1, 22, 13), (29, -4, 18, 11), (19, -10, 14, 9), (10, -17, 9, 8))):
        bn = "ring%d" % k; m.bone(bn, "root", (0, 0, 0)); q = At(m, bn, (0, 0, 0)); wat = alpha(W, lambda c: .80)
        ring(n, 1, lambda i, a, x, z, t: q((x * r, y + 2.4 * math.sin(3 * a + k), z * r), (w, 6 + 3 * math.sin(2 * a + k), w * 1.05), wat, (-26, t, 8)), off=k * .3)
        ring(5, 1, lambda i, a, x, z, t: [q((r * math.sin(a + j * .16), y + 6 - j * .5, r * math.cos(a + j * .16)), (r * .17, 4.2 - j * .5, 5 - j * .6), flat("#F4FEFF"), (0, math.degrees(a + j * .16), 0)) for j in range(6)], off=k * .37)
    return m


def bell():
    """The Black Forest bell in its oak frame under a shingled roof."""
    m, b = new(13, 1.5, ("bell", (0, 82, 0))); br = Pt("#3E2A10", "#7A5418", "#B88A2E", "#E8C76A", "#FFF2B8", lo=.38, sz=6); rn = flat("#3A2410")
    for q in (1, -1):
        b((q * 32, 46, 0), (9, 92, 9), OAK); b((q * 32, 3, 0), (13, 8, 40), OAK); m.loft("root", [(q * 32, 8, -16), (q * 32, 40, -3)], [(6, 6)] * 2, OAK, seg=1, fine=1); m.loft("root", [(q * 32, 8, 16), (q * 32, 40, 3)], [(6, 6)] * 2, OAK, seg=1, fine=1); m.loft("root", [(q * 30, 66, 0), (q * 14, 86, 0)], [(6, 6)] * 2, OAK, seg=1, fine=1)
        for i in range(5): b((0, 96 + i * 4.4, q * (24 - i * 5)), (84 - i * 2, 3.4, 9), Pt("#1E2A22", "#33463A", "#55705A", sz=4), (q * 40, 0, 0))
    b((0, 88, 0), (76, 9, 10), OAK); c = At(m, "bell", (0, 82, 0)); c((0, -3, 0), (7, 8, 7), IRON)
    for y, w in ((-10, 17), (-15, 25), (-22, 29), (-30, 31), (-38, 34), (-45, 39), (-50, 46), (-54, 50)):
        for t in (0, 45): c((0, y, 0), (w * .95, 9 if y < -44 else 9.6, w * .95), br, (0, t, 0)); 
    for t in (22.5, 67.5): c((0, -50, 0), (45, 3, 45), rn, (0, t, 0)); c((0, -20, 0), (28, 2.4, 28), rn, (0, t, 0))
    c((0, -58, 0), (4, 14, 4), IRON); c((0, -65, 0), (9, 8, 9), IRON)
    ring(8, 1, lambda i, a, x, z, t: c((x * 16.4, -33, z * 16.4), (5, 6, 1.6), flat("#FFE48A"), (0, t, 45))); return m


def sound_ring():
    """What a bell's stroke sends out: a thin golden wave."""
    m, b = new(15, 1.5); g = alpha(glow("#D8900E", "#FFD24A", "#FFFBE0"), .8)
    for r, y, h in ((60, 4, 5), (50, 3, 3), (40, 2, 2)): ring(36, 1, lambda i, a, x, z, t: b((x * r, y + 1.4 * math.sin(6 * a), z * r), (r * .19, h, 3), g, (0, t, 0)))
    return m


def forge():
    """The dwarfs' forge under the mountain: a glowing hearth, an anvil, and Alberich at his hammer."""
    m, b = new(17, 1.25, ("fire", (0, 30, 34)), ("hammer", (0, 0, 0))); basalt = Pt("#1B1C22", "#30323A", "#4A4D57", "#70747F", lo=.38, sz=8, amp=.6); rg = np.random.default_rng(6)
    for i in range(7):
        a = math.radians(-90 + 30 * i)
        for k in range(4): b((44 * math.sin(a), 9 + 17 * k, 36 + 18 * math.cos(a)), (22 - k, 18, 18 - k), basalt, (rg.uniform(-4, 4), math.degrees(a) + rg.uniform(-8, 8), rg.uniform(-3, 3)))
    b((0, 8, 34), (66, 16, 34), basalt); b((0, 74, 42), (78, 9, 34), basalt); b((0, 88, 48), (40, 24, 26), basalt); b((0, 106, 49), (28, 18, 20), basalt); b((0, 18, 32), (54, 5, 28), EMBER); f = At(m, "fire", (0, 18, 34))
    for i in range(16): f.spike((rg.uniform(-22, 22), 0, rg.uniform(-10, 10)), (rg.uniform(-.2, .2), 1, 0), rg.uniform(18, 40), 10, glow("#FFF3B0", "#FFC23A", "#F0640E", "#A81E0A", v=.7, lo=0, sz=4), 5, .9)
    for q in (1, -1): b((q * 33, 44, 16), (6, 6, 3), GOLDP, (0, 0, 45)); b((q * 33, 60, 16), (4, 10, 3), GOLDP)
    b((-4, 7, -14), (24, 14, 22), OAK); b((-4, 17, -14), (15, 8, 13), IRON); b((-4, 24, -14), (34, 8, 17), IRON); b((-24, 24, -14), (12, 5, 10), IRON); b((-31, 24, -14), (7, 3, 5), IRON); b((0, 29.4, -14), (25, 2.4, 5), EMBER, (0, 12, 0))
    p = Man(m, SKIN, Pt("#5A1E0A", "#A03A12", "#D8662A", "#F2A05A", an=(1, .3, 1), sz=3), Pt("#22304A", "#35507A", "#5478A8"), o=(34, -20, -16), eye="#D8661A"); m.by["body"]["pivot"] = [34, 14, -16]; m.by["body"]["rotation"] = [0, 0, 0]
    m.loft("body", [p.at(0, 30, 0), p.at(0, 44, 0)], [(33, 22), (32, 22)], flat("#5A3420"), up=(0, 0, -1), fine=2); m.box("body", p.at(0, 45, 0), (34, 5, 23), flat("#2A1810")); m.box("body", p.at(0, 45, -12), (9, 8, 2), GOLDP); p.beard(36, w=16, n=7)
    for q in (1, -1): b((34 + q * 7, 7, -17), (13, 14, 17), flat("#3A2416"))
    p.h((0, 23, 1), (24, 7, 24), IRON); p.h((0, 28, 1), (17, 5, 17), IRON); p.h((0, 20.4, 1), (25, 3, 25), GOLDP)
    for q in (1, -1): p.h.spike((q * 11, 23, 0), (q, .7, 0), 16, 7, IVORY, 4, 1)
    p.arm(1, (22, 54, -2), (24, 38, -8), skin=SKIN, w=(12, 11, 10)); bn, hd = p.arm(-1, (-22, 60, -4), (-30, 76, -8), w=(12, 11, 10)); m.loft(bn, [hd, hd + (-10, 26, 0)], [(4, 4)] * 2, WOOD, seg=2, fine=1); At(m, bn, hd + (-11, 28, 0))((0, 0, 0), (28, 15, 14), IRON, (0, 0, 20)); At(m, bn, hd + (-11, 28, 0))((0, 0, 0), (30, 6, 15.4), GOLDP, (0, 0, 20)); return m


def balmung(stone=False):
    """Siegfried's sword, point down; it circles the smith."""
    m, b = new(19, 1.5, ("sword", (0, 52, 0))); s = At(m, "sword", (0, 0, 0)); edge = Pt("#5A6A7C", "#9FB2C4", "#E4F0F8", "#FFFFFF", lo=.45, an=(1, .4, 1), sz=4)
    for i in range(9): w = 9.6 * (1 - .04 * i) if i < 8 else 5; y = 66 - i * 7.6; s((0, y, 0), (w, 7.8, 2.2), edge); s((0, y, 0), (w * .34, 7.9, 3), EMBER if i % 2 else flat("#F0842A"))
    s((0, 1.6, 0), (3, 5, 1.8), edge); s((0, 72, 0), (31, 5, 6), GOLDP)
    for q in (1, -1): s((q * 16, 74.4, 0), (6, 7, 7), GOLDP, (0, 0, q * 30)); s((q * 9, 75, 0), (5, 3, 5), RED)
    s((0, 81, 0), (4.6, 16, 4.6), flat("#5A1E18")); [s((0, 77 + i * 3.4, 0), (5.4, 1, 5.4), GOLDP) for i in range(4)]; s((0, 91.6, 0), (9, 8, 6), GOLDP, (0, 0, 45)); s((0, 91.6, 0), (4.4, 4.4, 7.4), flat("#3DB4D2"), (0, 0, 45)); return m


def tarnkappe():
    """The cloak of invisibility: it whirls up round its wearer and he is gone (the clip closes it)."""
    m, b = new(21, 1.5, ("cloak", (0, 60, 0))); s = At(m, "cloak", (0, 0, 0))
    def night(c): col = Pt("#0B0E24", "#1A2250", "#33408A", "#6A78C8", sz=7, lo=.35)(c); return over(over(col, rgb("#E8D28A"), (noise(c.p, 1.6, 8) > .84) * 1.), rgb("#D8B24A"), (c.p[:, 1] < 6) * 1.)
    for k in range(6):
        y0, y1, r0, r1 = 78 - k * 13, 64 - k * 13, 13 + k * 3.4, 17 + k * 3.6
        ring(16, 1, lambda i, a, x, z, t: None if (abs(math.atan2(x, -z)) < .32 and k > 0) else m.loft("cloak", [(x * r0, y0, z * r0 * .8), (x * r1, y1, z * r1 * .8)], [(r1 * .42, 2.4), (r1 * .46, 2.4)], night, up=(x, 0, z), seg=1, fine=1, caps=(False, False)))
    s((0, 98, 4), (25, 9, 22), night); s((0, 88, 11), (27, 22, 8), night); s((0, 104, 8), (15, 6, 14), night, (24, 0, 0)); s.spike((0, 102, 14), (0, -.3, 1), 22, 13, night, 4, .9)
    for q in (1, -1): s((q * 12.6, 88, 0), (5, 24, 20), night)
    s((0, 77, -12), (9, 9, 3), GOLDP, (0, 0, 45)); s((0, 77, -13.4), (4.4, 4.4, 2), flat("#E8443A"), (0, 0, 45)); return m


# ------------------------------------------------------------------ Spain
def tiles():
    """Azulejos thrown up along the fault."""
    m, b = new(23, 1.5); rg = np.random.default_rng(5); T_ = azulejo(15)
    for i in range(11):
        a, d = rg.uniform(0, 6.28), rg.uniform(3, 22); o = np.array([d * math.cos(a), 8, d * math.sin(a)]); m.bone("tile%d" % i, "root", o); w = rg.uniform(9, 16); At(m, "tile%d" % i, o)((0, 0, 0), (w, 2.6, w), T_, (rg.uniform(-60, 60), rg.uniform(0, 90), rg.uniform(-60, 60)))
    return m


def tarasca():
    """The beast of the Corpus processions: a lion's head, six bear's legs, a tortoise's spiked shell, a scorpion's tail."""
    m = voxkit.Beast(1.0, 25); green = fur(["#142414", "#2A4A22", "#4E7A30", "#86AA48", "#C8D67E"], 3, (.8, .5, .8), .40, .28, .5, 6, 8); mane = Pt("#4A160A", "#8E2E10", "#D0602A", "#F6A84A", v=.5, lo=.1, sz=4, an=(1, 1, .3)); horn = Pt("#7A6A48", "#C4B080", "#F4E8C0", lo=.4); L = [("front", -40), ("mid", 4), ("rear", 46)]
    base(m, (0, 62, 6), (0, 84, -72), (0, 62, 74), (0, 78, -88)); shell = lambda c: over(Pt("#1E1A12", "#4A3A1E", "#7E6430", "#B8964A", "#E8CC7E", lo=.34, sz=10)(c), rgb("#15100A"), (np.minimum((c.p[:, 0] / 22 + .5 * np.floor(c.p[:, 2] / 24)) % 1, (c.p[:, 2] / 24) % 1) < .10) * .9)
    m.loft("body", [(0, 58, 72), (0, 56, 44), (0, 54, 0), (0, 58, -42), (0, 74, -66)], [(44, 34), (74, 42), (84, 44), (66, 42), (40, 38)], green, caps=(True, True))
    for k, (y, w, l) in enumerate(((66, 108, 128), (78, 98, 116), (90, 82, 98), (101, 60, 74), (110, 34, 44))): m.box("body", (0, y, 4), (w, 13, l * .8), shell); m.box("body", (0, y - .4, 4), (w * .8, 13, l), shell)
    b = At(m, "body", (0, 0, 0)); ring(16, 1, lambda i, a, x, z, t: b((x * 54, 61, 4 + z * 64), (24, 10, 9), horn, (12, t, 0)))
    for y, r, n in ((78, 44, 12), (92, 30, 9), (106, 15, 5)): ring(n, 1, lambda i, a, x, z, t: b.spike((x * r, y, 4 + z * r * 1.2), (x * .8, 1, z * .8), 24, 12, horn, 4, 1))
    b.spike((0, 110, 4), (0, 1, .15), 26, 14, horn, 4, 1)
    h, j = At(m, "head", (0, 84, -76)), At(m, "jaw", (0, 84, -76))
    for r, n, ln, z in ((22, 13, 34, 2), (19, 12, 28, -6), (15, 11, 20, -12)): ring(n, 1, lambda i, a, x, z_, t: h.spike((x * r * .8, 4 + z_ * r * .8, z), (x, z_ * .9, .55), ln, 15, mane, 4, .6))
    face = Pt("#6E3A10", "#B0702A", "#DDA24E", "#F6D28A", lo=.42); h((0, 6, -13), (38, 32, 28), face); h((0, 4, -14), (44, 20, 22), face); h((0, 0, -32), (27, 17, 18), face); h((0, 10, -30), (13, 6, 22), face, (12, 0, 0)); h((0, 7, -41), (14, 8, 5), flat("#4A1A16")); h((0, -8, -28), (22, 3, 22), flat("#5E1418")); j((0, -15, -16), (31, 9, 18), face); j((0, -15, -31), (22, 8, 18), face); j((0, -10, -28), (16, 2, 20), flat("#D05A5E"))
    gaze = picture("#FFD23A", lambda x, y, r: [("#F0701A", r > .6), ("#1A0A06", np.abs(x) < .16)], "#1A0A06", .3)
    def side(s, n):
        h((s * 13, 12, -26), (13, 9, 3), INK, (0, -s * 20, -s * 14)); look(h, s, (13, 11.6, -28.4), 20, 14, 11, 7.6, gaze); h((s * 12, 18, -27), (17, 5, 7), face, (8, -s * 16, -s * 18)); h.spike((s * 12, 20, -10), (s * .7, 1, .1), 36, 13, horn, 5, 1); h((s * 7, -1, -38), (12, 11, 9), face)
        for x, z, l in ((9, -40, 14), (11, -33, 6), (12, -26, 6)): h.spike((s * x, -6, z), (0, -1, 0), l, 4.6, IVORY, 3, 1)
        for x, z, l in ((8, -37, 10), (9, -30, 5)): j.spike((s * x, -11, z), (0, 1, 0), l, 4, IVORY, 3, 1)
        for q, z in L: nm = "%s_%s_leg" % (n, q); m.bone(nm, "body", (s * 34, 56, z)); limb(m, nm, [(s * 32, 58, z), (s * 50, 46, z - 2), (s * 50, 26, z + 3), (s * 49, 9, z - 2)], [(30, 36), (28, 30), (22, 23), (22, 22)], green, low="%s_%s_low" % (n, q), at=.5); paw(m, "%s_%s_low" % (n, q), (s * 49, 9, z - 2), 23, green, horn, 4, 13, .3, 5)
    mirror(side); V.tail(m, "tl", [(0, 62, 70), (0, 62, 96), (0, 82, 122), (0, 116, 128), (0, 142, 108)], [(26, 24), (22, 20), (18, 17), (15, 14), (17, 16)], green, 3); q = At(m, "tl2", (0, 142, 108)); q((0, 4, -4), (20, 18, 20), horn); q.spike((0, 6, -10), (0, -.35, -1), 34, 13, flat("#3A0E12"), 5, 1); return m


def compas():
    """Flamenco's twelve beats as a dial of tiles round the feet; the strong beats 12, 3, 6, 8, 10 are gold."""
    m, b = new(27, 1.5, ("hand", (0, 0, 0))); strong = {0, 3, 6, 8, 10}
    for i in range(12):
        a = 2 * math.pi * i / 12; x, z = math.sin(a), -math.cos(a); m.bone("beat%d" % i, "root", (x * 42, 1, z * 42)); q = At(m, "beat%d" % i, (0, 0, 0)); s = i in strong; t = -math.degrees(a); q((x * 42, 1.4, z * 42), (18 if s else 15, 2.8, 14 if s else 11), azulejo(15), (0, t, 0)); q((x * 42, 1.2, z * 42), (20.4 if s else 17, 2, 16.4 if s else 13), GOLDP if s else flat("#1E4FA8"), (0, t, 0))
        if s: q((x * 42, 5, z * 42), (6, 6, 6), glow("#D8900E", "#FFD24A", "#FFFBE0"), (45, t, 45))
    ring(28, 1, lambda i, a, x, z, t: b((x * 31, .8, z * 31), (7.4, 1.6, 2), GOLDP, (0, t, 0))); h = At(m, "hand", (0, 0, 0)); red = glow("#7A0E16", "#D8242E", "#FF7A5A")
    for i in range(7): h((0, 2.4, -6 - i * 4), (3 + 1.6 * math.sin(i * .5), 2, 4.4), red)
    h.spike((0, 2.4, -32), (0, 0, -1), 12, 9, red, 4, .3); return m


def levante():
    """The east wind of the Strait as a wall: twelve wide, eight high, woven of streaming bands."""
    m, b = new(29, .8); rg = np.random.default_rng(8); wind = glow("#4E9EA8", "#9ED8D8", "#E8FCF8", "#FFFFFF", sz=8, lo=.4)
    for k in range(9):
        m.bone("band%d" % k, "root", (0, 0, 0)); y0 = 6 + k * 13.6; pts = [(x, y0 + 9 * math.sin(x * .05 + k * 1.3), 9 * math.cos(x * .06 + k * 2)) for x in range(-100, 101, 25)]; m.loft("band%d" % k, pts, [(4, 2)] + [(11 + 3 * (k % 2), 4)] * 7 + [(4, 2)], alpha(wind, lambda c: .30 + .45 * noise(c.p * [.4, 2, 1], 5, 3)), seg=12, fine=1)
        for q in range(3):
            x, y = rg.uniform(-80, 80), y0 + rg.uniform(-4, 8); S = At(m, "band%d" % k, (x, y, rg.uniform(-12, 12)))
            for i in range(11): t = i * .62; r = 2.4 + i * .95; S((r * math.cos(t), r * math.sin(t), 0), (r * .62 + 2, 2.4 - i * .12, 2), flat("#FFFFFF"), (0, 0, math.degrees(t) + 90))
    for i in range(16): S = At(m, "band%d" % (i % 9), (rg.uniform(-90, 90), rg.uniform(4, 118), rg.uniform(-14, 14))); S((0, 0, 0), (6, 1, 3.4), Pt("#8A3A10", "#D8862A", "#F6C85A"), tuple(rg.uniform(-60, 60, 3)))
    return m


def rose():
    """One rose window: stone tracery and blue glass, standing. Four of them go round the caster."""
    m, b = new(31, 1.5, ("glass", (0, 44, 0))); g = At(m, "glass", (0, 44, 0)); st = Pt("#8A8272", "#B8AE98", "#DDD4BC", "#F6F0DC", lo=.45, sz=5)
    def pane(*c): return alpha(glow(*c, sz=5, lo=.45), .72)
    blue, deep, ruby, gold = pane("#1440B0", "#2E78F0", "#9ED2FF"), pane("#0A1E70", "#1C3EC0", "#4E86F4"), pane("#7A0E2A", "#D8304A", "#FF9A9A"), pane("#C07A0E", "#FFCB3E", "#FFF6C0")
    ro = lambda i, n, r, sz, p, off=0.: g((r * math.sin(2 * math.pi * (i + off) / n), r * math.cos(2 * math.pi * (i + off) / n), 0), sz, p, (0, 0, -360 * (i + off) / n))
    for i in range(24): ro(i, 24, 41, (11.4, 7, 7), st); ro(i, 24, 36.6, (9.8, 2.4, 9), GOLDP)
    for i in range(12): ro(i, 12, 24, (2.6, 24, 5), st); ro(i, 12, 24, (9, 20, 1.4), blue if i % 2 else deep, .5); ro(i, 12, 32, (8, 8, 2), ruby if i % 3 == 0 else gold if i % 3 == 1 else blue, .5); ro(i, 12, 34, (13, 3, 5), st, .5)
    for i in range(8): ro(i, 8, 11.6, (10, 3, 6), st)
    for t in (0, 30, 60): g((0, 0, 0), (13, 13, 2), gold, (0, 0, t))
    g((0, 0, 0), (6, 6, 5), ruby, (0, 0, 45)); return m


def soul():
    """One of the Santa Compaña: a hooded, faceless soul carrying a candle."""
    m, b = new(33); cl = Pt("#3E4A52", "#76868E", "#B4C4C8", "#E8F2F0", "#FFFFFF", an=(1, .3, 1), sz=4, lo=.42); fade = alpha(cl, lambda c: np.clip((c.p[:, 1] + 2) / 26, .0, 1) * .92); p = Man(m, flat("#0C1014"), None, cl, chest=True); m.solids = [q for q in m.solids if q["bone"] != "head"]
    p.skirt(fade, (22, 34), 2, 14); h = p.h; h((0, 12, 1), (19, 20, 16), flat("#07090C")); h((0, 24, 1), (24, 6, 23), cl); h((0, 12, 11), (25, 26, 6), cl); h((0, 28, 6), (13, 6, 14), cl, (20, 0, 0)); h.spike((0, 27, 12), (0, -.35, 1), 18, 12, cl, 4, 1); h((0, 0, 0), (28, 8, 22), cl); eye = glow("#59E8D8", "#C8FFF6")
    for q in (1, -1): h((q * 11.6, 12, -2), (4, 25, 21), cl); h((q * 4.4, 13, -7.4), (3.6, 2.4, 1), eye)
    h((0, 23.6, -10), (22, 4, 3), cl)
    p.arm(1, (18, 50, -10), (5, 52, -20), skin=flat("#D8D2C0"), cuff=cl, w=(12, 12, 12)); p.arm(-1, (-18, 48, -9), (-5, 48, -19), skin=flat("#D8D2C0"), cuff=cl, w=(12, 12, 12)); m.bone("flame", "body", (0, 71, -26)); c = At(m, "body", (0, 56, -26)); c((0, 0, 0), (6, 26, 6), flat("#F2E8C8")); c((2, 10, -2), (3.4, 8, 3.4), flat("#FFF8E0")); f = At(m, "flame", (0, 71, -26)); f.spike((0, 0, 0), (0, 1, 0), 17, 8, glow("#FFFDE0", "#FFD24A", "#46D8C8", v=.8, lo=0), 5, 1); return m


def court():
    """The duel court's inside, laid over its walls: tiled floor and dado, horseshoe arches, twelve lamps. 13 x 13 x 3 blocks."""
    m, b = new(35, .65); R = 103; st = Pt("#A8602E", "#CC8A4E", "#E8B47A", "#F8DAA8", lo=.45, sz=9); red, wh = flat("#B0382A"), flat("#F2E6CC"); T_ = azulejo(16)
    b((0, .8, 0), (208, 1.4, 208), lambda c: over(Pt("#C8A070", "#DDBB8C", "#F0D8AE", sz=14)(c), azulejo(26)(c), ((np.abs(c.p[:, 0]) < 78) & (np.abs(c.p[:, 2]) < 78) & (np.maximum(np.abs(c.p[:, 0]), np.abs(c.p[:, 2])) > 52)) * 1.))
    ring(12, 1, lambda i, a, x, z, t: b((x * 34, 1.8, z * 34), (12, 1, 9), GOLDP if i in (0, 3, 6, 8, 10) else flat("#1E4FA8"), (0, t, 0))); b((0, 47.4, 0), (208, 1, 208), Pt("#3A2114", "#5C3820", "#7A4E2C", an=(.1, 1, 1), sz=6))
    for k in range(4):
        a = math.radians(90 * k); f = np.array([math.sin(a), 0, math.cos(a)]); r = np.array([math.cos(a), 0, -math.sin(a)]); at = lambda u, y, d: f * (R - d) + r * u + (0, y, 0); q = lambda u, y, d, s, p, roll=0: m.solid("root", at(u, y, d), np.stack([r, (0, 1, 0), f], 1) @ rotm(0, 0, roll), s, p)
        q(0, 24, .6, (208, 48, 1), st); q(0, 8, 1.4, (208, 14, 1.4), T_); q(0, 15.6, 2, (208, 2, 2.4), GOLDP); q(0, 45, 2.4, (208, 5, 3), T_)
        for i in range(7):
            u = (i - 3) * 30
            if i < 6:
                for j in range(9): t = math.radians(-20 + 27.5 * j); q(u + 15 - 11 * math.cos(t), 29 + 11 * math.sin(t), 2.4, (5.4, 5, 4), red if j % 2 else wh, 90 - math.degrees(t) if False else -math.degrees(t))
                q(u + 15, 25, 1.4, (17, 19, 1), flat("#3A1E16"))
            q(u, 23, 3, (6, 15, 5), Pt("#C8C0AE", "#E8E2D2", "#FFFFFF", lo=.5)); q(u, 31.6, 3, (9, 4, 7), GOLDP)
        for u in (-60, 0, 60): q(u, 40, 7, (1.4, 8, 1.4), IRON); q(u, 34, 7, (6, 7, 6), glow("#FFC23A", "#FFF3B0", "#FFFFFF")); q(u, 38, 7, (7.4, 2, 7.4), GOLDP)
    return m


def cid():
    """El Campeador on Babieca, dead and tied to his saddle, still riding: a pale ghost with a red cloak and Tizona drawn."""
    m = voxkit.Beast(1.25, 37); white = Pt("#6E88A0", "#A8C0D4", "#DCEAF4", "#FFFFFF", lo=.46, sz=14); mail = Pt("#3E4A5A", "#76889C", "#B8C8D6", "#F4FAFF", sz=2.6, lo=.42); red = Pt("#4E0A12", "#98161E", "#D8342E", "#FF7A5A", sz=7, lo=.4); horse(m, white, Pt("#8FA8C0", "#D8E8F4", "#FFFFFF", v=.4, lo=.2), GOLDP)
    m.loft("body", [(0, 92, 34), (0, 91, 14), (0, 91.4, -4), (0, 92.4, -22)], [(46, 52), (47, 53), (48, 55), (49, 56)], lambda c: np.concatenate([over(red(c), rgb("#E8B73E"), ((c.p[:, 1] < 74) | (np.abs((c.p[:, 2] + 60) % 22 - 11) + np.abs((c.p[:, 1]) % 22 - 11) < 5)) * 1.), np.where(c.p[:, 1] < 66 + 4 * np.sin(c.p[:, 2] * .5), 0, 255.)[:, None]], 1), caps=(False, False))
    p = Man(m, PALE, flat("#C8CDD2"), mail, o=(0, 84, 6), parent="body0" if False else "body", eye="#8FF0FF") if False else None
    b = At(m, "body", (0, 118, 6)); b((0, 2, 0), (24, 7, 32), flat("#4A2416")); b((0, 10, 16), (24, 14, 5), flat("#4A2416"), (14, 0, 0)); k = 1.0; m.bone("rider", "body", (0, 122, 6)); m.bone("sword_arm", "rider", (-15, 160, 6)); R = At(m, "rider", (0, 0, 0))
    m.loft("rider", [(0, 122, 7), (0, 136, 5), (0, 152, 4), (0, 164, 5)], [(24, 17), (24, 16), (31, 19), (33, 18)], mail, up=(0, 0, -1), fine=3); m.loft("rider", [(0, 122, 7), (0, 150, 4)], [(27, 20), (28, 20)], lambda c: over(red(c), rgb("#E8B73E"), ((np.abs(c.p[:, 0]) < 2.4) | (np.abs(c.p[:, 1] - 144) < 2.4)) * 1.), up=(0, 0, -1), fine=2, caps=(False, False)); R((0, 131, 6), (30, 4, 23), flat("#3A2416"))
    R((0, 178, 3), (21, 22, 22), mail); R((0, 183, 2), (23, 14, 23), IRON); R((0, 192, 3), (17, 7, 17), IRON); R((0, 196, 3), (9, 5, 9), GOLDP); R((0, 183, -9), (3, 14, 3), GOLDP); R((0, 176, -8.4), (14, 8, 2), flat("#0A1016")); R((0, 167, -7), (13, 12, 5), flat("#D8DEE4"))
    for s in (1, -1): R((s * 4, 177.4, -9.8), (4, 2.4, 1), flat("#7FF2FF")); m.loft("rider", [(s * 12, 124, 4), (s * 25, 108, -10), (s * 27, 84, -4)], [(15, 15), (13, 13), (10, 10)], mail, seg=4, fine=2); R((s * 27, 80, -8), (10, 8, 18), IRON); R((s * 17, 162, 5), (15, 8, 19), IRON, (0, 0, -s * 20))
    m.loft("rider", [(16, 160, 4), (22, 144, -10), (12, 138, -26)], [(11, 11), (10, 10), (8, 8)], mail, seg=4, fine=2); R((24, 143, -16), (4, 34, 26), red, (0, -12, 0)); R((26.4, 143, -16.6), (2, 22, 5), GOLDP, (0, -12, 0)); R((26.4, 145, -16.6), (2, 5, 16), GOLDP, (0, -12, 0))
    m.loft("sword_arm", [(-16, 160, 5), (-27, 172, -4), (-26, 190, -12)], [(11, 11), (10, 10), (8, 8)], mail, seg=4, fine=2); S = At(m, "sword_arm", (-26, 194, -14)); S((0, 0, 0), (8, 8, 8), IRON); d = unit((-.1, 1, -.5))
    m.loft("sword_arm", [S.o - d * 8, S.o + d * 8], [(4, 4)] * 2, flat("#5A1E18"), seg=1, fine=1); m.loft("sword_arm", [S.o + d * 7, S.o + d * 10], [(24, 6)] * 2, GOLDP, seg=1, fine=1); m.blade("sword_arm", [S.o + d * 9, S.o + d * 40, S.o + d * 74], 8, (1, 0, 0), glow("#9FD8F0", "#E4F8FF", "#FFFFFF"))
    for i in range(5): x = (i - 2) * 7; m.loft("rider", [(x * .8, 162, 14), (x * 1.3, 138, 32), (x * 1.9, 112, 60 + 4 * (i % 2)), (x * 2.2, 100, 84)], [(9, 3), (11, 3), (13, 3), (9, 2)], red, up=(0, 1, .3), seg=5, fine=1)
    return m


MODELS = dict(de_dragon_blood=dragon_blood, de_amber=amber, de_piper=piper, de_lorelei=lorelei, de_whirlpool=whirlpool, de_bell=bell, de_sound=sound_ring, de_forge=forge, de_balmung=balmung, de_tarnkappe=tarnkappe,
              es_tiles=tiles, es_tarasca=tarasca, es_compas=compas, es_levante=levante, es_rose=rose, es_soul=soul, es_court=court, es_cid=cid)
VIEWS = dict(de_dragon_blood=((210, 8), (30, 8)), de_whirlpool=((30, 40), (0, 80)), de_sound=((30, 30),), es_compas=((20, 50), (0, 85)), es_court=((25, 35), (25, 65)), es_tiles=((30, 30),))
if __name__ == "__main__": run(MODELS, VIEWS)
