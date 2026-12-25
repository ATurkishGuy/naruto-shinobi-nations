"""Egyptian, Iranian and Mexican models."""
from nat_kit import *  # noqa: F401,F403
from nat_kit import P as Pt
from nat_cn_ps import bird

SAND = Pt("#8A6236", "#B88B52", "#DDB878", "#F4DCA4", "#FFF3D0", lo=.42, sz=6, amp=.55)
LAPIS = Pt("#0E1E5A", "#1C3A9E", "#3A66D8", "#7CA4F4", lo=.42, sz=4)
TURQ = Pt("#0A4E52", "#15888A", "#34C2BA", "#9CF0E2", lo=.42, sz=4)
OBSID = Pt("#050609", "#12151E", "#2A3040", "#5C6A88", "#C6D4F0", lo=.30, sz=4, up=.35)
BLOOD = flat("#B81E22")
SUN = glow("#E8720E", "#FFB52A", "#FFE98A", "#FFFFFF", lo=.45)


def bands(a, b, axis=1, step=4., duty=.5):
    """Two paints in turn along one axis."""
    return lambda c: np.where((((c.p[:, axis] / step) % 1) < duty)[:, None], np.asarray(a(c), float)[:, :3], np.asarray(b(c), float)[:, :3])


NEMES = bands(LAPIS, GOLDP, 1, 5.)


def nemes(h, skin, k=1., beard=True):
    """The pharaoh's striped cloth, cobra and vulture on the brow, the long beard. h: the head's At."""
    b = lambda p, s, c, r=(0, 0, 0): h(tuple(np.array(p) * k), tuple(np.array(s) * k), c, r)
    b((0, 24, 1), (22, 7, 22), NEMES); b((0, 27.4, 2), (17, 3, 17), NEMES); b((0, 20.4, -10), (22.6, 3.4, 3.4), GOLDP)
    for q in (1, -1): b((q * 12.4, 14, 3), (6, 20, 18), NEMES, (0, 0, q * 9)); b((q * 15, 2, 4), (8, 14, 15), NEMES, (0, 0, q * 12)); b((q * 10.6, -10, -9), (7, 20, 4), NEMES, (6, 0, 0)); b((q * 3, 25.6, -12), (2.4, 9, 2.4), GOLDP); b((q * 3, 30, -13.4), (3, 3, 4.6), GOLDP if q > 0 else LAPIS)
    b((0, 6, 11), (18, 30, 5), NEMES)
    if beard: b((0, -4, -11), (4, 12, 4), bands(GOLDP, LAPIS, 1, 3.), (-8, 0, 0)); b((0, -10, -12.6), (4.6, 3, 5), GOLDP)


# ------------------------------------------------------------------ Egypt
def sarcophagus():
    """The coffin of gold and lapis, its lid a pharaoh with crook and flail; sand pours round its foot."""
    m, b = new(201, 1.3, ("case", (0, 0, 0)), ("lid", (17, 0, -4))); c, l = At(m, "case", (0, 0, 0)), At(m, "lid", (0, 0, 0)); inside = Pt("#1A1008", "#3A2412", "#5E3E20")
    W = [(4, 22), (30, 28), (62, 38), (84, 36), (104, 24)]
    for i, (y, w) in enumerate(zip(np.linspace(3, 105, 18), np.interp(np.linspace(3, 105, 18), [q[0] for q in W], [q[1] for q in W]))):
        g = GOLDP if i % 3 else LAPIS; c((0, y, 9), (w, 6.1, 3), g); c((0, y, 7.2), (w - 5, 6.1, 1), inside)
        for q in (1, -1): c((q * (w / 2 - 1.4), y, 1), (3, 6.1, 17), g)
        l((0, y, -8), (w - .6, 6.05, 4), bands(GOLDP, LAPIS, 1, 12., .75)); l((0, y, -11), (w * .72, 6.05, 3), GOLDP)
    c((0, 1.5, 0), (24, 4, 20), GOLDP); c((0, 107, 1), (22, 4, 18), GOLDP); f = At(m, "lid", (0, 80, -8)); face = Pt("#A86E14", "#E0A430", "#FFD968", "#FFF4C0", lo=.5, amp=.25)
    f((0, 12, -4), (17, 19, 11), face); f((0, 4.4, -5), (12, 6, 11), face); f((0, 9.6, -10.6), (3, 6, 3), face); f((0, 5.4, -10), (6, 1.4, 1.6), flat("#A4561E")); nemes(At(m, "lid", (0, 78, -7)), face, .82)
    e = picture("#FFFFFF", lambda x, y, r: [("#101018", np.hypot(x, y * 1.1) < .55)], "#0B1030", .3)
    for q in (1, -1): m.decal("lid", (q * 4.4, 93.6, -18.2), (-1, 0, 0), (0, 1, 0), 6, 4.4, e); f((q * 4.6, 16.8, -10), (6.4, 1.4, 1.4), LAPIS); f((q * 8.4, 13, -9.4), (3, 1.2, 1), LAPIS)
    for q in (1, -1):   # arms crossed on the breast
        m.loft("lid", [(q * 15, 66, -12), (q * 10, 56, -15), (-q * 5, 64, -16)], [(8, 8), (7, 7), (6, 6)], GOLDP, seg=4, fine=2); l((-q * 5, 65, -18.4), (6, 6, 5), face)
        for i in range(7): l((-q * (5 + i * .9), 58 + i * 5, -20.4), (2.6, 5.2, 2.6), LAPIS if i % 2 else GOLDP, (0, 0, q * 10))
    l((-13, 94, -20.4), (8, 3, 3), GOLDP); l((-16, 90, -20.4), (3, 7, 3), GOLDP); [l((12 + t * 3, 90, -20.4), (2, 11, 2), LAPIS if t else GOLDP, (0, 0, t * 14)) for t in (-1, 0, 1)]
    for i in range(3): l((0, 46 - i * 13, -13), (24 - i * 2, 3, 2), TURQ); l((0, 40 - i * 13, -13.4), (3, 9, 2), BLOOD)
    l((0, 44, -14), (26, 2, 2), GOLDP); l.spike((0, 50, -14), (1, .3, 0), 14, 5, TURQ, 4); l.spike((0, 50, -14), (-1, .3, 0), 14, 5, TURQ, 4); m.ball("lid", (0, 51, -14.6), (7, 7, 4), BLOOD)
    rg = np.random.default_rng(2); m.bone("sand", "root", (0, 0, 0)); s = At(m, "sand", (0, 0, 0))
    ring(22, 1, lambda i, a, x, z, t: s((x * rg.uniform(17, 26), 1.6, z * rg.uniform(14, 24)), (rg.uniform(9, 15), rg.uniform(4, 9), rg.uniform(8, 12)), SAND, (rg.uniform(-14, 14), t, rg.uniform(-14, 14)))); return m


def flood():
    """The Nile over its banks: a curling wall of green-brown water with lotus, reed, and two of Sobek's crocodiles in it."""
    m, b = new(203, 1.1); w = alpha(Pt("#0E3E4A", "#1C6E74", "#3FA79C", "#A8E4CC", lo=.38, sz=8, v=.15), .88); foam = Pt("#BFE6DC", "#F2FFF8", "#FFFFFF", lo=.55, sz=4); rg = np.random.default_rng(4)
    for i in range(13):
        x = (i - 6) * 12; h = 50 + 10 * math.sin(i * 1.7) - abs(i - 6) * 2.4; m.bone("w%d" % i, "root", (x, 0, 0)); k = At(m, "w%d" % i, (0, 0, 0)); z = 6 * math.sin(i * 1.1)
        m.loft("w%d" % i, [(x, 2, 34 + z), (x, h * .5, 16 + z), (x, h * .92, z - 2), (x, h, z - 20), (x, h * .82, z - 32)], [(13.4, 24), (13.4, 24), (13.2, 17), (12.8, 11), (12, 6)], w, up=(0, 0, -1), seg=9, fine=1)
        k((x, 5, 8 + z), (13.4, 11, 50), w); [k((x + rg.uniform(-5, 5), h * .8 + rg.uniform(-6, 6), z - 32 + rg.uniform(-5, 4)), (rg.uniform(3, 7),) * 3, foam, tuple(rg.uniform(0, 90, 3))) for _ in range(5)]; k((x, 2.4, z - 20), (13, 5, 7), foam, (0, rg.uniform(-20, 20), 0))
    croc = Pt("#1E2E14", "#3A5222", "#5F7A34", "#93A95A", lo=.40, sz=4)
    for s in (1, -1):
        o = np.array([s * 32, 21, -24]); n = "croc%d" % (s > 0); m.bone(n, "root", o); m.bone(n + "j", n, o + (0, -3, -4)); h, j = At(m, n, o), At(m, n + "j", o)
        m.loft(n, [o + (0, 2, 34), o + (0, 3, 14), o + (0, 1, 0)], [(24, 18), (24, 19), (19, 14)], croc, fine=3); h((0, 2, -5), (17, 10, 14), croc); h((0, 1, -20), (12, 6, 22), croc); h((0, 3, -30), (12, 6, 6), croc); j((0, -6, -17), (13, 4, 30), croc); j((0, -3.6, -17), (9, 1.4, 27), flat("#C8787A"))
        for q in (1, -1):
            h((q * 5.4, 8.4, -5), (5, 5, 6), croc); m.decal(n, o + (q * 8, 8.8, -5), (0, 0, q), (0, 1, 0), 4.6, 4, picture("#F2C22E", lambda x, y, r: [("#0A0A08", abs(x) < .22)], "#14200C", .2)); h((q * 3, 6.6, -31), (2.4, 2, 3), INK)
            for i in range(6): h.spike((q * 5.6, -1.4, -12 - i * 4), (0, -1, 0), 4.6, 2.2, IVORY, 2, 1); j.spike((q * 5.8, -4, -11 - i * 4), (0, 1, 0), 4, 2, IVORY, 2, 1)
        for i in range(5): [h.spike((q * 5, 11, 4 + i * 7), (q * .2, 1, .4), 7, 4, croc, 2, .5) for q in (1, -1)]
    for i in range(6):   # lotus on the crest
        x = (i - 2.5) * 26; a = At(m, "w%d" % min(12, max(0, int(round(x / 12 + 6)))), (x, 56 - abs(i - 2.5) * 4, 4)); [a.spike((0, 0, 0), (math.cos(t), .9, math.sin(t)), 9, 4, Pt("#D85A9A", "#F8A8CC", "#FFFFFF", v=.4, lo=.2), 3) for t in np.linspace(0, 2 * math.pi, 7)[:-1]]; a((0, 2, 0), (4, 4, 4), GOLDP)
    return m


def sphinx():
    """The Sphinx of Giza as it was new: painted nemes, whole nose, lion's paws; a riddle glows between them."""
    m, b = new(205, 1.05); m.bone("body", "root", (0, 0, 0)); m.bone("head", "body", (0, 66, -34)); c = At(m, "body", (0, 0, 0)); band = bands(SAND, Pt("#7A5630", "#B08448", "#D8B070", lo=.42, sz=6), 1, 9., .8)
    m.loft("body", [(0, 30, 74), (0, 34, 52), (0, 32, 16), (0, 40, -18), (0, 54, -32)], [(44, 44), (56, 56), (48, 48), (50, 56), (36, 40)], band, seg=5, fine=5); c((0, 5, 12), (62, 10, 134), band)
    for q in (1, -1):
        m.loft("body", [(q * 24, 14, 58), (q * 30, 24, 44), (q * 31, 14, 22)], [(20, 28), (24, 36), (18, 22)], band, fine=3); m.loft("body", [(q * 20, 18, -20), (q * 20, 12, -56), (q * 20, 11, -88)], [(21, 26), (18, 18), (19, 17)], band, fine=2)
        for t in (-1, 0, 1): c((q * 20 + t * 6, 12, -99), (5.6, 13, 9), SAND); c.spike((q * 20 + t * 6, 7, -102), (0, -.4, -1), 5, 3.4, INK, 2, 1)
    m.loft("body", [(16, 14, 84), (34, 10, 70), (42, 9, 40), (38, 9, 16)], [(7, 7), (7, 7), (7, 7), (10, 10)], band, seg=8, fine=1); h = At(m, "head", (0, 62, -38)); k = 1.6; q_ = lambda p, s, col, r=(0, 0, 0): h(tuple(np.array(p) * k), tuple(np.array(s) * k), col, r); skin = Pt("#A4673A", "#C98A54", "#E6B27A", "#F8D8A4", lo=.5, amp=.3)
    q_((0, 11, -1), (18, 20, 19), skin); q_((0, 3.4, -4), (13, 7, 14), skin); q_((0, 9.4, -11), (3.6, 6.6, 4), skin); q_((0, 4.4, -10.8), (7, 1.6, 1.4), flat("#8E3A2A")); nemes(h, skin, k); m.loft("body", [(0, 46, -30), (0, 68, -36)], [(28, 26), (24, 22)], NEMES, up=(0, 0, -1), fine=2)
    e = picture("#FFFFFF", lambda x, y, r: [("#2ED8E8", np.hypot(x, y * 1.1) < .62), ("#08141E", np.hypot(x, y * 1.1) < .3)], "#0A0E20", .3)
    for q in (1, -1): h.m.decal("head", h.o + np.array([q * 8, 20.4, -17.4]), (-1, 0, 0), (0, 1, 0), 9.6, 7, e); h((q * 8.4, 26.4, -17), (10.6, 2, 2), LAPIS); h((q * 15, 19.6, -15.4), (5, 1.8, 2), LAPIS)
    m.bone("riddle", "root", (0, 26, -96)); r = At(m, "riddle", (0, 26, -96)); g = glow("#1EA8C8", "#7CF0F8", "#FFFFFF")
    r((0, 0, 0), (17, 2.4, 2), g); r((0, 5, 0), (12, 2, 2), g, (0, 0, 20)); r((0, 5, 0), (12, 2, 2), g, (0, 0, -20)); m.ball("riddle", r.o + (0, 2.4, -.6), (6, 6, 3), flat("#0A2A3A")); r((-3, -5, 0), (2, 9, 2), g); r.spike((3, -1, 0), (.9, -1, 0), 13, 2.6, g, 5, 1); return m   # the eye of Horus


def boat():
    """Ra's barque: papyrus ends curling up, gilded, the sun's disc over its shrine, oars on both sides."""
    m, b = new(207, 1.3, ("body", (0, 14, 0))); c = At(m, "body", (0, 0, 0)); hull = bands(Pt("#6E3E16", "#A8662A", "#D89A4A", lo=.4, sz=4), GOLDP, 2, 14., .8)
    S = [(0, 74, 96), (0, 44, 88), (0, 20, 66), (0, 9, 34), (0, 7, 0), (0, 9, -34), (0, 20, -66), (0, 46, -88), (0, 78, -94)]; W = [(5, 5), (10, 9), (22, 12), (37, 16), (42, 17), (37, 16), (22, 12), (10, 9), (5, 5)]
    m.loft("body", S, W, hull, seg=22, fine=2)
    for q in (1, -1):
        R = [(q * w[0] * .5, p[1] + w[1] * .5 + 2, p[2]) for p, w in zip(S[1:-1], W[1:-1])]; m.loft("body", R, [(3.4, 5)] * len(R), GOLDP, seg=14, fine=1); f = At(m, "body", (0, 76, q * 95))
        for i in range(7): a = (i - 3) * .42; f.spike((0, 0, 0), (math.sin(a), math.cos(a), q * .35), 17, 6, bands(LAPIS, TURQ, 1, 3.), 4)      # lotus ends
        f((0, 0, 0), (9, 6, 9), GOLDP)
        for i in range(4):
            n = "oar%d%d" % (q > 0, i); z = -42 + i * 27; o = (q * 21, 20, z); m.bone(n, "body", o); m.loft(n, [(q * 14, 23, z), (q * 44, 3, z + 4)], [(2.4, 2.4)] * 2, WOOD, seg=3, fine=1); At(m, n, (q * 47, 1, z + 4))((0, 0, 0), (15, 2, 7), LAPIS, (0, 0, -q * 34))
    c((0, 15, 0), (30, 3, 92), WOOD); m.bone("sun", "body", (0, 72, 44)); s = At(m, "sun", (0, 72, 44))
    for x, z in ((13, 30), (-13, 30), (13, 56), (-13, 56)): c((x, 32, z), (4, 34, 4), bands(GOLDP, BLOOD, 1, 7., .7))
    c((0, 50, 43), (35, 5, 35), GOLDP); c((0, 54, 43), (29, 3, 29), LAPIS); [c.spike(((i - 3) * 5, 52, 25), (0, 1, -.1), 8, 4, GOLDP, 2) for i in range(7)]
    m.ball("sun", s.o, (26, 26, 26), SUN); ring(12, 1, lambda i, a, x, z, t: s.spike((x * 14, z * 14, 0), (x, z, 0), 15 if i % 2 else 9, 6, SUN, 3)); [s.spike((q * 9, -13, 0), (q * .8, 1, 0), 24, 4, GOLDP, 5, 1) for q in (1, -1)]; return m


def anubis():
    """Anubis at the weighing: black jackal's head, kilt of gold, the great scales in his hand, a heart against the feather."""
    m, b = new(209, 1.25); black = Pt("#07080C", "#161A24", "#2C3446", "#54627E", lo=.36, sz=6, amp=.3); p = Man(m, black, None, black, eye="#FFC22E"); h = p.h
    for q in (1, -1): h((q * 6, 28, 3), (6.4, 16, 5), black, (0, 0, -q * 6)); h.spike((q * 6.6, 34, 3), (q * .12, 1, 0), 15, 6, black, 4, .8); h((q * 6, 28, .4), (3, 13, 1), GOLDP, (0, 0, -q * 6))
    h((0, 8.6, -16), (9, 8, 16), black); h((0, 7.4, -25), (7, 6, 8), black); h((0, 9.6, -29), (5, 3.4, 3), INK); h((0, 12, -12), (12, 6, 9), black, (18, 0, 0)); h((0, 4.4, -18), (7, 2, 16), black)
    for q in (1, -1): m.decal("head", h.o + (q * 5.4, 14, -11.6), (-1, 0, -q * .5), (0, 1, 0), 7, 4.6, picture("#FFC22E", lambda x, y, r: [("#1A0A00", np.hypot(x, y) < .4)], "#000000", .3)); h((q * 12.6, 10, 1), (5, 28, 14), NEMES, (0, 0, q * 7)); h((q * 11, -8, -7), (7, 18, 4), NEMES)
    h((0, 14, 11), (20, 24, 5), NEMES)
    for i in range(4): ring(18, 1, lambda k, a, x, z, t: m.box("body", p.at(x * (12 + i * 3), 70 - i * 2.6, z * (8 + i * 2)), (5, 3, 3), (GOLDP, LAPIS, TURQ, GOLDP)[i], (20, t, 0)))
    for q in (1, -1): p.leg(q, cloth=black, boot=GOLDP)
    p.skirt(bands(Pt("#E8E0C8", "#FFFFFF", lo=.6), GOLDP, 1, 8., .8), (24, 30), 18, 14, GOLDP, .72); m.box("body", p.at(0, 28, -12), (9, 24, 3), bands(GOLDP, LAPIS, 1, 4.)); m.box("body", p.at(0, 40, 0), (25, 5, 18), GOLDP)
    p.arm(1, (24, 50, -2), (22, 34, -10), black, w=(10, 9, 8), cuff=GOLDP); n, H = p.arm(-1, (-26, 62, -8), (-22, 78, -26), black, w=(10, 9, 8), cuff=GOLDP)
    w = At(m, "left_arm", p.at(23, 30, -14)); w((0, 0, 0), (2.6, 78, 2.6), GOLDP); w((0, 40, -3), (4, 4, 9), GOLDP, (-20, 0, 0)); [w.spike((0, -39, 0), (0, -1, q * .5), 7, 2, GOLDP, 2) for q in (1, -1)]
    a = At(m, "body", (H[0], 0, H[2] - 1)); a((0, H[1] + 6, 0), (3, 12, 3), GOLDP); m.bone("beam", "body", (H[0], H[1] + 12, H[2] - 1)); y = H[1] + 12; e = At(m, "beam", (H[0], y, H[2] - 1)); e((0, 0, 0), (62, 3, 3), GOLDP); m.ball("beam", e.o, (7, 7, 7), LAPIS)
    for s, n in ((1, "feather"), (-1, "heart")):
        o = np.array([H[0] + s * 30, y, H[2] - 1]); m.bone(n, "beam", o); d = At(m, n, o); [d((x * 6, -14, 0), (1, 28, 1), GOLDP, (0, 0, x * 24)) for x in (1, -1)]; d((0, -28, 0), (22, 2, 18), GOLDP); d((0, -26.6, 0), (17, 1.4, 13), LAPIS)
        if s > 0: m.blade(n, [d.o + (0, -26, 0), d.o + (1, -14, 0), d.o + (4, -4, 0)], 8, (1, 0, 0), Pt("#C8D8E8", "#FFFFFF", v=.4)); d((1, -16, 0), (1, 20, 1.4), GOLDP, (0, 0, -8))
        else: [d((x, z, 0), (8, 9, 7), flat("#D8262E"), (0, 0, 45)) for x, z in ((-2.8, -19), (2.8, -19), (0, -22))]; d((1, -13, 0), (3, 5, 3), flat("#8E1420"))
    return m


def pyramid():
    """Khufu's pyramid as it stood: white limestone courses and the gold capstone, the eye on it."""
    m, b = new(211, .8, ("cap", (0, 104, 0)), ("halo", (0, 118, 0))); white = Pt("#A8946A", "#CDBB90", "#EADDB8", "#FFF8E0", lo=.45, sz=8, amp=.5); n = 13
    def course(c): col = np.asarray(white(c), float)[:, :3]; u = np.where(np.abs(c.n[:, 0]) > .5, c.p[:, 2], c.p[:, 0]); row = np.floor(c.p[:, 1] / 8); return col * np.where((((u / 15 + .5 * (row % 2)) % 1) < .07) | (((c.p[:, 1] / 8) % 1) < .09), .72, 1.)[:, None]
    for i in range(n): w = 150 - i * 10.4; b((0, 4 + i * 8, 0), (w, 8.05, w), course)
    c = At(m, "cap", (0, 0, 0))
    for i in range(6): w = 15 - i * 2.4; c((0, 106 + i * 4, 0), (w + 2, 4.05, w + 2), GOLDP if i % 2 else SUN)
    b((0, 11, -74), (20, 22, 7), flat("#1A1008")); b((0, 24, -75), (28, 5, 9), GOLDP); [b((q * 13, 11, -75), (5, 22, 9), bands(GOLDP, LAPIS, 1, 6.)) for q in (1, -1)]
    e = picture("#FFF6D0", lambda x, y, r: [("#1E8AC8", np.hypot(x, y * 1.1) < .6), ("#0A0A14", np.hypot(x, y * 1.1) < .3)], "#1A2A6E", .3); [m.decal("cap", (sx * 6.6, 110, sz * 6.6), (-sz, 0, sx) if False else (sz, 0, -sx), (0, 1, 0), 9, 6, e) for sx, sz in ((0, -1), (0, 1), (1, 0), (-1, 0))]
    g = alpha(SUN, .85); h = At(m, "halo", (0, 118, 0)); ring(16, 1, lambda i, a, x, z, t: h.spike((x * 22, 0, z * 22), (x, .15, z), 26 if i % 2 else 14, 5, g, 4, .5)); return m


def sunbolt():
    """A small sun flying, its fire streaming behind."""
    m, b = new(213, 1.5); m.ball("root", (0, 8, 0), (13, 13, 13), SUN); rg = np.random.default_rng(3); fire = glow("#FFF0A0", "#FFB52A", "#E8500E", v=.7, lo=.05)
    for i in range(12): a = i * 2.4; b.spike((5 * math.cos(a), 8 + 5 * math.sin(a), 2), (math.cos(a) * .3, math.sin(a) * .3, 1), rg.uniform(16, 30), 6, fire, 5, .7)
    for i in range(8): a = i * math.pi / 4; b.spike((6 * math.cos(a), 8 + 6 * math.sin(a), 0), (math.cos(a), math.sin(a), -.2), 7, 3.4, SUN, 2)
    return m


# ------------------------------------------------------------------ Iran
def serpents():
    """Zahhak's two black snakes, grown from his shoulders. Fits a player at scale 0.3."""
    m, b = new(221, 1.6); hide = Pt("#0A0E0A", "#16241A", "#2E4A30", "#6A8A4A", lo=.35, sz=3, up=.35); belly = Pt("#A8762A", "#E0B85A", "#FFE9A0")
    def skin(c): col = np.asarray(hide(c), float)[:, :3]; d = (np.floor((c.p[:, 1] + c.p[:, 2]) / 6) % 2 == 0) & (np.abs(c.n[:, 0]) > .3); return over(col, rgb("#C89A2E"), d * .55)
    for s, n in ((1, "ls"), (-1, "rs")):
        P_ = [(s * 17, 70, 3), (s * 27, 86, 9), (s * 34, 106, 8), (s * 32, 124, -2), (s * 27, 128, -18)]; m.chain(n, "root", P_[:4]); m.loft(lambda f: "%s%d" % (n, min(3, int(f * 4))), P_, [(12, 12), (11, 11), (10, 10), (9, 9), (9, 8)], skin, seg=14, fine=1); o = np.array(P_[-1], float); m.bone(n + "h", n + "3", o); m.bone(n + "j", n + "h", o + (0, -2, -2)); h, j = At(m, n + "h", o), At(m, n + "j", o)
        h((0, 1, -5), (13, 8, 14), skin); h((0, 0, -14), (10, 6, 9), skin); j((0, -4, -9), (9.4, 2.6, 15), belly); h((0, -2.6, -9), (8, 1, 13), flat("#8E1E30")); [h.spike((0, 3 - i, 1 + i), (0, 1, .8), 8, 5, hide, 3) for i in range(2)]
        for q in (1, -1): h((q * 5.6, 4.4, -6), (3.4, 3.4, 5), hide); m.decal(n + "h", o + (q * 6.7, 2.6, -8), (0, 0, q), (0, 1, 0), 5, 4, picture("#F03A1E", lambda x, y, r: [("#FFE27A", r < .5), ("#0A0A08", abs(x) < .2)], "#050805", .2)); h.spike((q * 3.2, -2.4, -17), (0, -1, .1), 6, 1.9, IVORY, 3, 1); [h.spike((q * 9, 0, 2), (q, .3, .5), 7, 4, hide, 2)]
        [j.spike((q * .8, -2, -15), (q * .4, .1, -1), 8, 1, flat("#E8243A"), 3, 1) for q in (1, -1)]; ring(8, 1, lambda i, a, x, z, t: At(m, n + "0", P_[0]).spike((x * 5, -2, z * 5), (x, .3, z), 7, 4, flat("#7A1620"), 2))
    return m


def cup():
    """The Cup of Jamshid, seven rings for the seven climes, the whole world turning in it. Hangs over the holder's head at scale 0.25."""
    m, b = new(223, 1.6, ("cup", (0, 150, 0)), ("world", (0, 190, 0))); c = At(m, "cup", (0, 150, 0)); r = lambda y, w, h, p: [c((0, y, 0), (w, h, w * .42), p, (0, a, 0)) for a in (0, 45, 90, 135)]
    for y, w, h in ((0, 24, 3), (3, 18, 3), (6, 9, 6), (12, 6, 6), (17, 10, 4), (21, 20, 4)): r(y, w, h, GOLDP)
    for i in range(7): r(25 + i * 3.2, 25 + i * 1.7, 3.3, (GOLDP, TURQ, GOLDP, LAPIS, GOLDP, Pt("#6E0E1E", "#B8283A", "#E86A6A", lo=.45), GOLDP)[i])
    ring(12, 1, lambda i, a, x, z, t: c((x * 17.6, 36, z * 17.6), (3, 5, 2), flat(("#E8303A", "#3AE0D0", "#FFF6D0")[i % 3]), (0, t, 45))); w = At(m, "world", (0, 190, 0))
    sea = lambda c_: np.where((noise(c_.p, 7, 3) > .55)[:, None], np.asarray(Pt("#2E6E2A", "#6AAA3E", "#D8D88A", lo=.45)(c_), float)[:, :3], np.asarray(glow("#0E4AA8", "#2E9AE8", "#A8F0FF")(c_), float)[:, :3]); m.ball("world", (0, 202, 0), (26, 26, 26), sea)
    ring(14, 1, lambda i, a, x, z, t: w((x * 22, 12 + 5 * math.sin(2 * a), z * 22), (2.6, 2.6, 2.6), glow("#FFE48A", "#FFFFFF"), (45, t, 45))); return m


def simurgh():
    """The Simurgh: a bird great enough to carry an elephant, all the colours of the peacock, a crown of plumes and a fan of eyed feathers."""
    m = bird(("#7A2A10", "#C8641E", "#F2A83A", "#FFE08A", "#FFFBE0"), ("#0A4E7A", "#1E8AC8", "#2EC8B0", "#F2D86A"), ("#5A1E8E", "#B84AE0", "#FFC8FF")); b = At(m, "tl0", (0, 58, 28)); eye = lambda c: np.asarray(Pt("#0E5E5A", "#18A08A", "#7CE8A8", v=.2, lo=.3)(c), float)[:, :3]
    for i in range(9):
        a = (i - 4) * .29; d = np.array([math.sin(a), .85 * math.cos(a), .75]); d /= np.linalg.norm(d); o = np.array([math.sin(a) * 8, 60, 26]); ln = 96 - abs(i - 4) * 5; m.blade("tl0", [o, o + d * ln * .5, o + d * ln], 11, (math.cos(a), -math.sin(a), 0), eye); t = At(m, "tl0", o + d * ln); X = (0, 0, -math.degrees(a))
        t((0, 0, 0), (18, 20, 2.4), Pt("#1E9A6A", "#8AF0A8", lo=.4), X); t((0, 0, -.6), (12, 13, 3), GOLDP, X); t((0, 0, -1), (7, 8, 4), flat("#1A2EB8"), X); t((0, 0, -1.4), (3, 4, 4.4), flat("#2EE8E0"), X)
    return m


def damavand():
    """Mount Damavand, snow on its cone and fire in its throat, and the four chains Fereydun nailed there."""
    m, b = new(225, .95); rock = Pt("#2A2628", "#4A4344", "#6E6460", "#9A8E84", lo=.4, sz=7, amp=.7); snow = Pt("#A8C0D4", "#E0ECF4", "#FFFFFF", lo=.55, sz=6); rg = np.random.default_rng(8); paint = lambda c: np.where((c.p[:, 1] + 9 * noise(c.p, 9, 2) > 34)[:, None], np.asarray(snow(c), float)[:, :3], np.asarray(rock(c), float)[:, :3])
    for i in range(9):
        y = 3 + i * 5.6; R = 56 - i * 4.7
        for k in range(4): b((0, y, 0), (2 * R * rg.uniform(.9, 1.04), 6.2, R * .84), paint, (0, k * 45 + rg.uniform(-7, 7), 0))
        ring(7, 1, lambda k, a, x, z, t: b((x * R * .92, y, z * R * .92), (R * .3, rg.uniform(6, 12), R * .26), paint, (rg.uniform(-14, 14), t, rg.uniform(-14, 14))), 0, i * .37)
    lava = glow("#8E1E08", "#F0500E", "#FFC23A", "#FFF6C0"); b((0, 51, 0), (24, 2.4, 24), lava); [b((math.cos(a) * 20, 40, math.sin(a) * 20), (5, 19, 5), lava, (math.degrees(math.sin(a)) * .35, 0, -math.degrees(math.cos(a)) * .35)) for a in (.6, 2.8, 4.7)]
    for q in range(4):
        a = math.pi / 4 + q * math.pi / 2; n = "chain%d" % q; m.bone(n, "root", (0, 72, 0)); A, B_ = np.array([math.cos(a) * 46, 24, math.sin(a) * 46]), np.array([math.cos(a) * 6, 76, math.sin(a) * 6]); L = np.linspace(0, 1, 14); b.spike((A[0], A[1] - 4, A[2]), (math.cos(a) * .5, 1, math.sin(a) * .5), 16, 9, IRON, 3, 1)
        for i, f in enumerate(L): p = A + (B_ - A) * f; p[1] -= 9 * math.sin(math.pi * f); m.box(n, p, (3.6, 6.8, 6.8) if i % 2 else (6.8, 6.8, 3.6), IRON, (0, -math.degrees(a), 45))
    m.bone("bind", "root", (0, 76, 0)); c = At(m, "bind", (0, 0, 0))
    for y in (68, 80, 92): ring(12, 1, lambda i, a, x, z, t: c((x * 12, y + 2 * math.sin(a * 2), z * 12), (7, 4.6, 3.6) if i % 2 else (5, 6.6, 3.6), IRON, (0, t, 20)))
    return m


def arash():
    """The arrow Arash put his life in: a long shaft of gold and turquoise with dawn light round its head."""
    m, b = new(227, 1.8); b((0, 8, 6), (1.8, 1.8, 60), bands(WOOD, GOLDP, 2, 10., .8)); g = glow("#2AC8D8", "#B8FFF8", "#FFFFFF"); al = alpha(glow("#FFC23A", "#FFF3B0", "#FFFFFF"), .8)
    for i in range(7): b((0, 8, -25 - i * 3), (9 - i * 1.3, 1.6, 3.1), g); b((0, 8, -25 - i * 3), (1.6, 9 - i * 1.3, 3.1), g)
    for i in range(10): a = i * math.pi / 5; b.spike((3 * math.cos(a), 8 + 3 * math.sin(a), -28), (math.cos(a) * .3, math.sin(a) * .3, 1), 34 if i % 2 else 22, 3.6, al, 5, .8)
    for t in (0, 60, 120): b((0, 8, 30), (12, 1, 13), Pt("#0E6E6A", "#2EC8B8", "#FFFFFF"), (0, 0, t))
    return m


def rostam():
    """Rostam: leopard-head helm, the coat of babr-e bayan, forked beard, and the ox-headed mace of his forefathers."""
    m, b = new(229, 1.25); hide = lambda c: over(np.asarray(Pt("#9A6420", "#D09A3E", "#F0C876", "#FFF0C0", lo=.44, sz=6)(c), float)[:, :3], rgb("#2A1608"), ((np.abs(noise(c.p, 5, 7) - .62) < .07)) * .95); mail = Pt("#2E3A4A", "#5C6E84", "#A0B4C8", "#F0F8FF", lo=.42, sz=2.4); p = Man(m, SKIN, Pt("#1A0E08", "#33200F", "#5C3E20", sz=3), mail, eye="#5A3A1A"); p.cap(24, n=6); p.beard(26, w=14, n=6); p.skirt(hide, (25, 35), 14, 13, None, .75); h = p.h
    h((0, 24.6, 0), (24, 8, 24), hide); h((0, 30, -2), (18, 6, 20), hide); h((0, 26, -14), (15, 8, 8), hide); h((0, 24.6, -19), (9, 5, 4), hide); h((0, 26.6, -21), (4, 2.4, 2), INK)
    for q in (1, -1): h((q * 9, 34, 0), (6, 6, 4), hide); h((q * 4.6, 29.4, -16.4), (3.6, 2.4, 2), flat("#7AE03A")); h.spike((q * 4, 22.6, -19), (0, -1, -.1), 6, 2.4, IVORY, 2, 1); h((q * 11.6, 14, 2), (3, 20, 16), hide)
    for q in (1, -1): p.leg(q, cloth=Pt("#4A1020", "#8E2036", "#C8485A", lo=.4), boot=Pt("#3A2110", "#7A4A22", lo=.5)); a = At(m, "body", p.at(q * 18, 68, 0)); a((0, 0, 0), (18, 9, 21), hide, (0, 0, -q * 18)); a((0, 4.4, 0), (12, 4, 15), GOLDP, (0, 0, -q * 18))
    m.box("body", p.at(0, 45, 0), (32, 5, 19), GOLDP); m.ball("body", p.at(0, 45, -10), (9, 8, 4), TURQ); m.loft("body", [p.at(14, 70, -6), p.at(0, 56, -11), p.at(-13, 44, -9)], [(8, 3)] * 3, hide, up=(0, 0, -1), seg=5, fine=1)
    n, H = p.arm(1, (24, 50, -4), (20, 42, -20), w=(13, 11, 9), cuff=GOLDP); s = At(m, n, H + (0, 0, -5)); [s((0, 0, -i * 1.2), (30 - i * 5, 30 - i * 5, 1.6), (IRON, GOLDP, TURQ, GOLDP, BLOOD)[i], (0, 0, 45 * (i % 2))) for i in range(5)]
    n, H = p.arm(-1, (-27, 66, -6), (-26, 82, -18), w=(13, 11, 9), cuff=GOLDP); a = At(m, n, H); st = Pt("#4A4C54", "#8E929E", "#D0D6E0", "#FFFFFF", lo=.42, sz=4); a((0, 14, 0), (4.4, 66, 4.4), bands(WOOD, GOLDP, 1, 12., .8)); o = At(m, n, H + (0, 54, 0)); o((0, 0, 0), (19, 17, 20), st); o((0, -2, -13), (13, 11, 12), st); o((0, -4, -20), (11, 7, 4), GOLDP)
    for q in (1, -1): m.loft(n, [o.o + (q * 9, 4, 0), o.o + (q * 21, 8, 0), o.o + (q * 25, 21, -4)], [(7, 7), (6, 6), (2, 2)], GOLDP, seg=6, fine=1); o((q * 7.4, 2, -9), (4, 4, 4), BLOOD); o((q * 10, -1, 3), (4, 3, 7), st, (0, 0, q * 24)); o((q * 3, -4, -22.4), (2, 2, 1), INK)
    return m


# ------------------------------------------------------------------ Mexico
def macuahuitl():
    """The obsidian-edged sword of the jaguar and eagle knights, swung round its holder."""
    m, b = new(241, 1.5, ("arm", (0, 20, 0))); m.bone("sword", "arm", (0, 20, -18)); s = At(m, "sword", (0, 20, 0)); red = Pt("#5A1210", "#A02A1E", "#D85A34", lo=.42, sz=4)
    s((0, 0, -22), (5, 5, 22), bands(WOOD, red, 2, 6.)); s((0, 0, -10), (8, 7, 4), GOLDP); s((0, 0, -58), (19, 5, 54), Pt("#4A2A14", "#7E5026", "#B47E44", "#D8AA6E", an=(1, 1, .25), sz=3, lo=.4)); s((0, 0, -87), (15, 5, 5), WOOD)
    for i in range(3): s((0, 0, -42 - i * 16), (13, 6, 10), (TURQ, red, TURQ)[i]); s((0, 0, -42 - i * 16), (7, 7, 5), (GOLDP, OBSID, GOLDP)[i], (0, 45, 0))
    for q in (1, -1):
        for i in range(7): s((q * 11.6, 0, -35 - i * 8), (9, 1.8, 7.4), OBSID, (0, q * 10, 0)); s((q * 16.4, 0, -35 - i * 8), (3.4, .9, 6.4), OBSID, (0, q * 10, 0))
    [s.spike((q * 3, -2, -9), (q * .5, -1, .5), 17, 5, Pt("#0E7A4A", "#3AD88A", "#D8FFC8", v=.5, lo=.1), 4) for q in (1, 0, -1)]
    m.bone("wind", "arm", (0, 20, 0)); w = At(m, "wind", (0, 20, 0)); g = alpha(glow("#8E1A20", "#F0505A", "#FFFFFF"), lambda c: np.clip(.75 - c.p[:, 0] / 95, 0, .75))
    for i in range(9): a = math.radians(6 + i * 8); w((math.sin(a) * 76, 0, -math.cos(a) * 76), (12, 1.2, 22 - i * 1.8), g, (0, -math.degrees(a), 0))
    return m


def mirror_():
    """Tezcatlipoca's smoking mirror: black glass in a ring of turquoise, shell and gold, a jade skull over it and smoke curling off."""
    m, b = new(243, 1.4, ("glass", (0, 60, -56))); s = At(m, "glass", (0, 60, -56)); disc = lambda r, z, d, p, n=9: [s((0, (i + .5) * 2 * r / n - r, z), (2 * math.sqrt(max(1, r * r - ((i + .5) * 2 * r / n - r) ** 2)), 2 * r / n + .05, d), p) for i in range(n)]
    disc(31, 1, 4, GOLDP, 13); disc(26, 0, 5, Pt("#5A1210", "#A02A1E", "#D85A34", lo=.42), 11); disc(21, -.8, 5, lambda c: over(np.asarray(OBSID(c), float)[:, :3], rgb("#C8D8FF"), np.exp(-((c.p[:, 0] + c.p[:, 1] - 54) / 5.) ** 2) * .55), 11)
    ring(20, 1, lambda i, a, x, z, t: s((x * 28.4, z * 28.4, -2), (6, 6, 3), TURQ if i % 2 else IVORY, (0, 0, -t))); ring(8, 1, lambda i, a, x, z, t: s.spike((x * 31, z * 31, 1), (x, z, 0), 13, 9, GOLDP, 3))
    k = At(m, "glass", (0, 94, -58)); jade = Pt("#0E4A3A", "#1E9A78", "#7CE8C0", "#F0FFF8", lo=.45, sz=4); k((0, 5, 0), (17, 13, 12), jade); k((0, -3, -1), (12, 5, 10), jade); [k((q * 4.2, 5, -5.6), (5, 5, 2), INK) for q in (1, -1)]; [k((q * 4.2, 5, -6.4), (2, 2, 1.4), flat("#FF3A2A")) for q in (1, -1)]; k((0, 1, -5.8), (2.4, 3, 1.4), INK); [k(((i - 2.5) * 2, -4, -6), (1.6, 3.4, 1.4), IVORY) for i in range(6)]
    for i in range(7): k.spike(((i - 3) * 3, 11, 2), ((i - 3) * .22, 1, .2), 26 - abs(i - 3) * 3, 6, Pt("#0E7A4A", "#2EC87A", "#E8303A", v=.6, lo=.05), 5)
    smoke = alpha(Pt("#1E2230", "#4A5268", "#8E98B0", lo=.4, sz=6), .62)
    for i in range(6): a = i * 1.047; n = "sm%d" % i; o = np.array([math.cos(a) * 30, 60 + math.sin(a) * 30, -54]); m.bone(n, "glass", o); m.loft(n, [o, o + (math.cos(a) * 9 + 5, 12, 3), o + (math.cos(a) * 11 - 6, 25, 5), o + (math.cos(a) * 14 + 6, 38, 6)], [(8, 8), (9, 9), (7, 7), (2, 2)], smoke, seg=7, fine=1)
    return m


def jaguar():
    """A jaguar knight's beast: rosettes, jade collar, a crest of quetzal feathers, obsidian claws."""
    def coat(c):
        q = c.p / 8.5; cell = np.floor(q); h = np.modf(np.abs(np.sin(cell @ np.array([12.9898, 78.233, 37.719])) * 43758.5))[0]; r = np.linalg.norm(q - cell - .5, axis=1); col = np.asarray(Pt("#8E4E12", "#CC8426", "#EEB048", "#FFD98A", lo=.46, sz=7)(c), float)[:, :3]; col = over(col, rgb("#FFF3D8"), (c.n[:, 1] < -.7) * .8); return over(col, rgb("#1C1008"), ((np.abs(r - .40) < .13) & (h > .16)) * .95)
    m = voxkit.Beast(1.2, 245); eye = picture("#F2D83A", lambda x, y, r: [("#8EE03A", r < .6), ("#0A0A06", np.hypot(x, y) < .36)], "#120A04", .3); h, j = beast4(m, coat, coat, OBSID, eye); V.tail(m, "tl", [(0, 88, 62), (0, 82, 84), (0, 62, 104), (0, 60, 128), (0, 80, 142)], [(11, 11), (11, 11), (10, 10), (10, 10), (8, 8)], coat, 3); jade = Pt("#0E4A3A", "#1E9A78", "#7CE8C0", "#F0FFF8", lo=.45, sz=4); n = At(m, "body", (0, 92, -52))
    ring(16, 1, lambda i, a, x, z, t: n((x * 24, z * 25, 0), (10, 10, 6), (jade, GOLDP, BLOOD, GOLDP)[i % 4], (0, 0, -t)))
    for i in range(9): h.spike(((i - 4) * 3.6, 18, -2), ((i - 4) * .2, 1, .55), 40 - abs(i - 4) * 4, 9, Pt("#0E6E42", "#1EB86A", "#8AF0A0", "#E8303A", v=.65, lo=.02), 6, .45)
    h((0, 18.6, -9), (27, 5, 8), GOLDP); h((0, 19, -13.4), (7, 7, 2), TURQ, (0, 0, 45)); return m


def eagle():
    """The golden eagle of Tenochtitlan with the rattlesnake in its beak."""
    m = bird(("#2A160A", "#5A3416", "#8E5A28", "#C8924A", "#F8E0B0"), ("#2A160A", "#6E4420", "#C8924A"), ("#8E5A28", "#E8C078", "#FFF6E0"))
    for q in ("tl0", "tl1", "tl2"):
        m.solids[:] = [s for s in m.solids if s["bone"] != q]
    f = Pt("#1E100A", "#4A2A14", "#8E5A28", "#FFF6E0", v=-.35, lo=.75, sz=3)
    m.solids[:] = [s for s in m.solids if not (callable(s["bone"]))]
    for i in range(7): a = (i - 3) * .2; o = np.array([(i - 3) * 3., 56, 28]); d = np.array([math.sin(a), -.12, math.cos(a)]); m.blade("tl0", [o, o + d * 26, o + d * 50], 13, (math.cos(a), 0, -math.sin(a)), f)
    h = At(m, "head", (0, 88, -30)); h.spike((0, 3, -14), (0, -.5, -1), 14, 8, Pt("#C8821E", "#FFD24A", "#FFF6C0"), 4, 1); snake = lambda c: np.where(((np.floor((c.p[:, 0] + c.p[:, 1]) / 5) % 2) == 0)[:, None], np.asarray(Pt("#3E5A1E", "#7A9A3A", "#C8D88A", lo=.45)(c), float)[:, :3], rgb("#E8DCA0")); m.bone("snake", "head", (0, 86, -46))
    m.loft("snake", [(34, 100, -42), (24, 84, -50), (10, 90, -46), (0, 87, -47), (-12, 82, -48), (-22, 62, -46), (-10, 48, -50), (-18, 34, -46)], [(6, 6), (6.4, 6.4), (7, 7), (7, 7), (7, 7), (6, 6), (5, 5), (3, 3)], snake, seg=26, fine=1); k = At(m, "snake", (36, 103, -42)); k((0, 0, 0), (12, 6, 8), snake, (0, 0, 40)); k((5, 7, -4.2), (2, 2, 1), BLOOD); [k((-18 * 3 + 0 - i * 1.4, -70 - i * 3, -4), (4 - i * .5, 3, 4 - i * .5), IVORY) for i in range(4)]
    for s in (1, -1): [At(m, "body", (s * 7, 36, 12)).spike((t * 3, 0, 0), (t * .4, -1, -.5), 15, 5, Pt("#C8821E", "#FFD24A", lo=.4), 3, 1) for t in (-1, 0, 1)]
    return m


def cactus():
    """The nopal on its rock in the lake, red with fruit: where the eagle stopped, the city was built."""
    m, b = new(247, 1.1); green = Pt("#1E4A1E", "#3A7E2E", "#6AB04A", "#B8E07A", lo=.42, sz=5); rock = Pt("#5A5248", "#8E8474", "#C0B49E", lo=.42, sz=6); rg = np.random.default_rng(9); water = alpha(glow("#0E6E8E", "#2EB8C8", "#C8FFF8"), .8)
    ring(18, 1, lambda i, a, x, z, t: b((x * 38, 1.4, z * 38), (15, 3, 10), water, (0, t + 14, 0))); [b((0, 5 + i * 3, 0), (46 - i * 9, 6, 32 - i * 6), rock, (0, k, 0)) for i in range(3) for k in (0, 60, 120)]
    def pad(o, tilt, yaw, w, ht, up):
        n = up; m.bone(n, "root", o); q = At(m, n, o); r = math.radians(tilt); d = np.array([math.sin(r), math.cos(r), 0]); 
        for i in range(7): f = (i + .5) / 7; k = math.sin(math.pi * (f * .86 + .1)); q(tuple(d * ht * f), (w * k + 2, ht / 7 + .6, 7), green, (0, 0, -tilt))
        for i in range(9): p = d * ht * rg.uniform(.15, .95) + (rg.uniform(-w, w) * .3, 0, 0); s = (-1) ** i; [q.spike(tuple(p + (0, 0, s * 3.4)), (rg.uniform(-.7, .7), rg.uniform(-.2, .8), s), 7, 1.1, IVORY, 2, 1) for _ in range(2)]
        return np.array(o) + d * ht
    A = pad((0, 12, 0), 0, 0, 30, 40, "p0"); L = pad((13, 38, 0), 46, 0, 24, 32, "p1"); R = pad((-13, 40, 0), -44, 0, 24, 32, "p2"); T = pad(tuple(A - (0, 3, 0)), 6, 0, 25, 33, "p3"); X = pad(tuple(L - (2, 4, 0)), 8, 0, 19, 24, "p4"); Y = pad(tuple(R + (3, -4, 0)), -6, 0, 19, 24, "p5")
    for n, e in (("p3", T), ("p4", X), ("p5", Y), ("p1", L), ("p2", R)):
        for i in range(4): x = (i - 1.5) * 5; q = At(m, n, e + (x, -abs(x) * .35, 0)); q((0, 2, 0), (4.6, 7, 4.6), Pt("#8E1024", "#D8284A", "#FF7A8A", lo=.45), (0, 0, -x * 3)); q((0, 6, 0), (5.4, 2, 5.4), Pt("#F2B02A", "#FFF08A") if i % 2 else flat("#FF5A8A"), (0, 30, -x * 3))
    return m


def quetzalcoatl():
    """The Feathered Serpent coiled in the sky: jade scales, a ruff of quetzal plumes, the stone face of Teotihuacan."""
    m = voxkit.Beast(1., 249); green = Pt("#0A4A3A", "#128A5E", "#34C88A", "#B0F8C0", lo=.38, sz=5); m.bone("root", None, (0, 0, 0)); m.bone("body", "root", (0, 60, 0)); N = 14; pts = []
    for i in range(N + 1): a = i / N * 2 * math.pi * 1.35; r = 62 + 14 * i / N; pts.append((r * math.cos(a), 74 - i * 3.6 + 7 * math.sin(i * 1.3), r * math.sin(a)))
    W = np.interp(np.arange(N + 1), [0, 2, 9, N], [23, 26, 23, 8])
    def scale_(c): col = np.asarray(green(c), float)[:, :3]; under = c.n[:, 1] < -.6; return over(over(col, rgb("#E8C03A"), (((c.p[:, 1] * .7 + c.p[:, 0] + c.p[:, 2]) / 9 % 1) < .14) * .7), rgb("#E8502E"), under * .85)
    L = spline(pts, 5); m.loft("body", pts, [(w, w) for w in W], scale_, seg=42, fine=2); plume = lambda *c: Pt(*c, v=.6, lo=.05, sz=4)
    for k in range(3, len(L) - 1, 2):
        d = unit(L[min(k + 1, len(L) - 1)] - L[k - 1]); X = unit(np.cross((0, 1, 0), d)); w = np.interp(k / 5, range(N + 1), W); a = At(m, "body", L[k])
        for q, up, col in ((0, 1, ("#0E6E42", "#1EC87A", "#E8FFC8")), (1, .5, ("#8E1024", "#E8303A", "#FFC23A")), (-1, .5, ("#0A3E8E", "#1E8AE8", "#A8F0FF"))): v = X * q + np.array([0, up, 0]) + d * .8; a.spike(tuple(X * q * w * .4 + np.array([0, w * .3 * up, 0])), tuple(v), w * 1.15, w * .42, plume(*col), 4, .4)
    e = L[-1]; [At(m, "body", e).spike((0, 0, 0), tuple(unit(L[-1] - L[-4]) + np.array([0, u, 0])), 34, 10, plume("#0E6E42", "#E8303A", "#FFC23A"), 5) for u in (-.5, 0, .5)]
    o = np.array(pts[0], float) + (0, 6, 0); m.bone("head", "body", o); m.bone("jaw", "head", o + (0, -5, 0)); h, j = At(m, "head", o), At(m, "jaw", o); jade = Pt("#0E5A44", "#1EA878", "#7CE8B8", "#F0FFF0", lo=.44, sz=5)      # the head looks to -z
    h((0, 5, -8), (32, 24, 26), jade); h((0, 3, -28), (26, 14, 24), jade); h((0, 12, -34), (22, 8, 9), jade); h((0, 17, -36), (16, 6, 6), TURQ); h((0, -5, -26), (24, 2.4, 26), BLOOD); j((0, -11, -22), (26, 7, 34), jade); j((0, -7, -24), (20, 2, 28), BLOOD); j((0, -6, -40), (5, 1.4, 18), BLOOD); [j((q * 4, -6, -51), (3, 1.4, 9), BLOOD, (0, -q * 24, 0)) for q in (1, -1)]
    for q in (1, -1):
        h((q * 14, 12, -16), (9, 13, 13), GOLDP); m.decal("head", h.o + (q * 18.8, 12, -16), (0, 0, q), (0, 1, 0), 10, 10, picture("#FFFFFF", lambda x, y, r: [("#E8303A", r < .62), ("#0A0A08", r < .34)], "#0A2A20", .1)); h((q * 13, 20, -17), (12, 4, 15), TURQ, (0, 0, -q * 16)); h((q * 8, 14, -39), (5, 5, 3), INK); [h.spike((q * 11, -4, -38 + i * 8), (0, -1, 0), 14 - i * 3, 5, IVORY, 3, 1) for i in range(3)]; [j.spike((q * 10, -8, -36 + i * 8), (0, 1, 0), 7, 4, IVORY, 2, 1) for i in range(3)]
    for r, (n, ln, c) in enumerate(((17, 44, ("#0E6E42", "#1EC87A", "#F0FFC0")), (15, 31, ("#8E1024", "#E8303A", "#FFD24A")), (13, 19, ("#0A3E8E", "#2EA8F0", "#FFFFFF")))):
        for i in range(n): a = math.pi * 2 * i / n; h.spike((math.cos(a) * 14, 5 + math.sin(a) * 12, 4 - r * 3), (math.cos(a), math.sin(a), .42), ln, 9 - r, plume(*c), 5, .4)
    return m


def sunstone():
    """The Sun Stone: Tonatiuh's face with a knife for a tongue, the four suns before ours, twenty days, and the rays."""
    m, b = new(251, .85, ("disc", (0, 90, 0)), ("rays", (0, 90, 0))); s = At(m, "disc", (0, 90, 0)); stone = Pt("#5A5048", "#8A7C6C", "#B8A890", "#E8DCC4", lo=.42, sz=6, amp=.6); red = Pt("#6E1A10", "#B03A20", "#E8703A", lo=.42, sz=5)
    def disc(r, z, d, p, n):
        for i in range(n): y = (i + .5) * 2 * r / n - r; s((0, y, z), (2 * math.sqrt(max(1, r * r - y * y)), 2 * r / n + .05, d), p)
    disc(82, 5, 8, stone, 25); disc(76, 3.4, 8, red, 23); disc(66, 2, 8, stone, 21); disc(50, .8, 8, GOLDP, 17); disc(46, 0, 8, stone, 17); disc(20, -2, 8, red, 9)
    ring(40, 1, lambda i, a, x, z, t: s((x * 71, z * 71, -2), (8, 6, 4), TURQ if i % 2 else GOLDP, (0, 0, -t)))
    def day(i, a, x, z, t): c = (TURQ, GOLDP, BLOOD, IVORY, LAPIS)[i % 5]; s((x * 58, z * 58, -3), (14, 12, 3), stone, (0, 0, -t)); s((x * 58, z * 58, -5), (8, 7, 3), c, (0, 0, -t + 45 * (i % 2))); s((x * 60, z * 60, -6.4), (3, 3, 2), INK if i % 3 else GOLDP, (0, 0, -t))
    ring(20, 1, day); ring(8, 1, lambda i, a, x, z, t: [s((x * (48 + k * 5), z * (48 + k * 5), -6), (13 - k * 3, 5.2, 4), GOLDP if k % 2 else red, (0, 0, -t)) for k in range(4)])
    for q in (1, -1):
        for u in (1, -1): s((q * 25, u * 24, -4), (20, 19, 4), stone); s((q * 25, u * 24, -6), (14, 13, 3), (TURQ if u > 0 else BLOOD) if q > 0 else (LAPIS if u > 0 else GOLDP)); s((q * 25, u * 24, -7.6), (7, 7, 2), IVORY, (0, 0, 45)); s((q * 23.4, u * 24, -9), (2, 3, 1), INK); s((q * 27, u * 24, -9), (2, 3, 1), INK)
        s((q * 34, 0, -5), (13, 12, 4), stone); [s.spike((q * 38, (k - 1) * 4, -7), (q * .3, (k - 1) * .4, -1), 6, 3, IVORY, 2, 1) for k in range(3)]
    f = At(m, "disc", (0, 90, -6)); skin = Pt("#A85A1E", "#E09A3A", "#FFD070", "#FFF3C0", lo=.48, amp=.3); f((0, 0, -3), (26, 27, 8), skin); f((0, 11, -7), (27, 6, 5), GOLDP); f((0, 11, -10), (7, 7, 3), TURQ, (0, 0, 45)); f((0, 0, -8), (5, 9, 5), skin); f((0, -8, -7.4), (13, 5, 3), INK); [f(((i - 1.5) * 3, -6.6, -9), (2.4, 2.4, 1.4), IVORY) for i in range(4)]; f((0, -14, -9.4), (6, 14, 2), OBSID); f((0, -20, -9.8), (4, 3, 2), BLOOD)
    for q in (1, -1): m.decal("disc", (q * 6.6, 93.4, -13.6), (-1, 0, 0), (0, 1, 0), 8, 6, picture("#FFFFFF", lambda x, y, r: [("#E8501E", r < .6), ("#0A0A08", r < .3)], "#2A0E04", .15)); f((q * 15.6, -2, -4), (6, 12, 6), GOLDP); f((q * 15.6, -10, -4), (4, 6, 4), TURQ); f((q * 10, -5, -7.4), (4, 3, 1), BLOOD)
    r = At(m, "rays", (0, 90, 8)); g = alpha(SUN, .9); ring(24, 1, lambda i, a, x, z, t: r.spike((x * 80, z * 80, 0), (x, z, 0), 34 if i % 2 else 18, 15, g, 4, .5)); return m


MODELS = dict(eg_sarcophagus=sarcophagus, eg_flood=flood, eg_sphinx=sphinx, eg_sunboat=boat, eg_anubis=anubis, eg_pyramid=pyramid, eg_sunbolt=sunbolt, ir_serpents=serpents, ir_cup=cup, ir_simurgh=simurgh, ir_damavand=damavand, ir_arash=arash, ir_rostam=rostam,
              mx_macuahuitl=macuahuitl, mx_mirror=mirror_, mx_jaguar=jaguar, mx_eagle=eagle, mx_cactus=cactus, mx_quetzalcoatl=quetzalcoatl, mx_sunstone=sunstone)
VIEWS = dict(eg_pyramid=((32, 16), (0, 5)), eg_sunbolt=((50, 20),), ir_arash=((55, 24),), mx_macuahuitl=((40, 40), (0, 88)), mx_sunstone=((0, 0), (32, 10)), mx_quetzalcoatl=((24, 14), (0, 50)), ir_simurgh=((30, 12), (180, 10)))
if __name__ == "__main__": run(MODELS, VIEWS)
