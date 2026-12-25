"""English and Russian models."""
from nat_kit import *  # noqa: F401,F403
from nat_kit import P as Pt

STEEL = Pt("#4E5A68", "#8494A4", "#BCC9D4", "#EEF5FA", "#FFFFFF", lo=.46, sz=4)
ICE = Pt("#2A6E9E", "#5AAEDA", "#A6DDF4", "#E2F7FF", "#FFFFFF", lo=.45, sz=6, amp=.65)
SNOW = Pt("#8FB4CC", "#C6DEEC", "#EEF7FC", "#FFFFFF", lo=.55, sz=7)
CLEAR = alpha(ICE, .74)


def excalibur(dead=False):
    """The king's sword, point down in a halo while the oath holds; dead = grey cracked stone, the oath broken."""
    m, b = new(81, 1.5, ("sword", (0, 60, 0))); s = At(m, "sword", (0, 0, 0)); st = STONE; bl = st if dead else glow("#BFE4FF", "#F2FBFF", "#FFFFFF", an=(1, .3, 1)); go = st if dead else GOLDP; run_ = flat("#2E2D2F") if dead else flat("#E8B73E")
    for i in range(11): w = 11 - .34 * i if i < 10 else 4.6; s((0, 76 - i * 7, 0), (w, 7.2, 2.2), bl); s((0, 76 - i * 7, 0), (w * .30, 7.3, 3.2), run_ if i % 2 else go)
    s((0, 83, 0), (36, 5, 6), go)
    for q in (1, -1): s((q * 19, 85, 0), (7, 9, 7), go, (0, 0, -q * 24)); s((q * 24, 90, 0), (4, 6, 5), go, (0, 0, -q * 40)); s((q * 9, 83, 0), (5, 6.4, 7), st if dead else flat("#2F63D8"))
    s((0, 94, 0), (5, 19, 5), st if dead else flat("#22307A")); [s((0, 88 + i * 4, 0), (6, 1.2, 6), go, (0, 0, 12)) for i in range(4)]; m.ball("sword", (0, 107, 0), (11, 11, 9), go); s((0, 107, 0), (5, 5, 10), st if dead else flat("#E83A4A"), (0, 0, 45))
    if not dead:
        h = At(m, "root", (0, 60, 0)); m.bone("halo", "root", (0, 60, 0)); h = At(m, "halo", (0, 60, 0)); g = alpha(glow("#D8A02E", "#FFE48A", "#FFFFFF"), .8); ring(20, 1, lambda i, a, x, z, t: h((x * 26, 0, z * 26), (8.4, 2.4, 2), g, (0, t, 0))); ring(8, 1, lambda i, a, x, z, t: h.spike((x * 28, 0, z * 28), (x, 0, z), 10, 4, g, 3, .5))
    else:
        for i in range(6): s((3 * (-1) ** i, 70 - i * 11, -1.4), (6, 1, 1.2), INK, (0, 0, 40 * (-1) ** i))
    return m


def hart():
    """The White Hart of the king's forest: silver-white, golden antlers and a crown for a collar."""
    m = voxkit.Beast(1.5, 83); hide = lambda c: over(Pt("#A8B4C4", "#D6DEE8", "#F6F9FC", "#FFFFFF", lo=.56, sz=10)(c), rgb("#FFFFFF"), ((noise(c.p, 5, 4) > .72) & (c.p[:, 1] > 88)) * 1.); wool = Pt("#C2CCDA", "#ECF1F6", "#FFFFFF", v=.3, lo=.4, sz=4); h, j = horse(m, hide, wool, flat("#C8962E"), hart=True); an = glow("#C08A1E", "#F0C44E", "#FFF3B8", sz=6)
    eye = picture("#2A1A10", lambda x, y, r: [("#5EC8F0", r < .7), ("#0A0A10", r < .4), ("#FFFFFF", np.hypot(x + .3, y - .3) < .2)], "#10151E", .16)
    def side(s, n):
        look(h, s, (10.1, -1.4, -14), 90, 0, 7.6, 6, eye); A = [h.o + (s * 4, 12, -3), h.o + (s * 12, 30, 9), h.o + (s * 30, 50, 14), h.o + (s * 40, 76, 4), h.o + (s * 30, 98, -8)]; m.loft("head", A, [(6.4, 6.4), (6, 6), (5.4, 5.4), (4.4, 4.4), (1.6, 1.6)], an, seg=9, fine=1); C = spline(A, 10)
        for k, d, l in ((4, (s * .3, .5, -1), 25), (11, (s * .9, .5, -.7), 24), (18, (s * 1, .6, -.1), 27), (25, (s * .9, .7, .3), 24), (31, (s * .3, 1, .6), 20)): h.spike(C[k] - h.o, d, l, 5, an, 4, 1)
    mirror(side); nk = At(m, "neck", (0, 118, -53)); ring(16, 1, lambda i, a, x, z, t: nk((x * 14.6, -z * 9 - 2, z * 19 + 2), (6, 7, 4), GOLDP, (28, t, 0))); return m


def mist():
    """A bank of Avalon's mist with a drift of apple blossom."""
    m, b = new(85, .8); rg = np.random.default_rng(7); w = alpha(Pt("#7E9AA6", "#B4C8CE", "#E2EEEE", "#FFFFFF", lo=.5, sz=12), lambda c: .30 + .30 * noise(c.p, 14, 5))
    for k in range(4):
        m.bone("bank%d" % k, "root", (0, 0, 0)); q = At(m, "bank%d" % k, (0, 0, 0))
        for i in range(7): x, z, y = rg.uniform(-52, 52), rg.uniform(-52, 52), 5 + k * 9 + rg.uniform(-3, 3); s = rg.uniform(30, 52) * (1 - .1 * k); q((x, y, z), (s, s * .22, s * .74), w, (0, rg.uniform(0, 90), 0)); q((x, y + 2, z), (s * .7, s * .34, s * .5), w, (0, rg.uniform(0, 90), 0))
        for i in range(5): q(tuple(rg.uniform((-50, 6, -50), (50, 60, 50))), (3.4, 1, 3), flat("#FFD6E4"), tuple(rg.uniform(-60, 60, 3)))
    return m


def morgan():
    """Morgan le Fay over her arrowfall: black and violet, a raven's mantle, both hands lifted."""
    m, b = new(87, 1.3); gown = Pt("#120A22", "#2A1650", "#4E2C8A", "#8E62D0", sz=7, lo=.36, v=.2); raven = Pt("#08080E", "#16182A", "#2E3454", "#5A68A0", v=.3, lo=.2, sz=4); p = Man(m, PALE, raven, gown, eye="#8A3AE8", woman=True); p.cap(56, n=7); fade = alpha(gown, lambda c: np.clip((c.p[:, 1] + 24) / 40, 0, 1)); p.skirt(fade, (19, 44), -22, 16)
    for q in (1, -1):
        p.arm(q, (q * 28, 74, -6), (q * 34, 98, -10), w=(9, 9, 11), cuff=GOLDP)
        for i in range(11): f = i / 10; At(m, "body", (0, 0, 0)).spike((q * (8 + 10 * f), 70 - f * 5, 7), (q * (.25 + .9 * f), .55 - 1.4 * f, .5), 34 + 14 * math.sin(math.pi * f), 11, raven, 5, .3)
        o = p.at(q * 35, 112, -11); n = "orb%d" % (q > 0); m.bone(n, "left_arm" if q > 0 else "right_arm", o); m.ball(n, o, (13, 13, 13), glow("#4E1E9E", "#9E5AF0", "#E8C8FF")); r = At(m, n, o)
        for i in range(6): a = 2 * math.pi * i / 6; r.spike((7 * math.cos(a), 7 * math.sin(a), 0), (math.cos(a + .9), math.sin(a + .9), 0), 13, 4, glow("#4E1E9E", "#9E5AF0", "#E8C8FF"), 4, .6)
    p.h((0, 24, -3), (23, 3.4, 21), GOLDP); [p.h.spike(((i - 2) * 4.6, 25, -12), ((i - 2) * .12, 1, -.1), 13 - abs(i - 2) * 3, 4, GOLDP, 3, 1) for i in range(5)]; p.h((0, 25, -13.4), (4, 5, 2), flat("#B45AFF"), (0, 0, 45)); m.box("body", p.at(0, 45, 0), (21, 4, 15), GOLDP); return m


def morgan_arrow():
    m, b = new(89, 2); v = glow("#2E6A1E", "#7ACB3A", "#E8FFB0"); b((0, 8, 4), (1.6, 1.6, 36), Pt("#16101E", "#33254A")); [b((0, 8, -15 - i * 2.6), (6 - i * 1.3, 1.4, 3), v) for i in range(5)]; [b((0, 8, -15 - i * 2.6), (1.4, 6 - i * 1.3, 3), v) for i in range(5)]
    for t in (0, 60, 120): b((0, 8, 18), (8, .8, 9), Pt("#08080E", "#2E3454"), (0, 0, t))
    return m


def green_knight():
    """The Green Knight of the Christmas game: green skin, beard like a bush, a holly bough and the great axe."""
    m, b = new(91, 1.3); green = Pt("#1E4A22", "#3E7E34", "#74B24E", "#B8E07E", lo=.5, sz=6, amp=.3); mail = Pt("#0E2A1A", "#1E5230", "#3A8A4E", "#8AD08A", lo=.4, sz=3); p = Man(m, green, Pt("#143018", "#2A5E26", "#5E9A3A", "#A4D45E", sz=3, an=(1, .3, 1)), mail, eye="#E03A2A"); p.cap(26, n=6); p.beard(34, w=18, n=7); p.skirt(Pt("#143A20", "#2A6E3A", "#52A85A", sz=6), (27, 36), 16, 13, GOLDP, .75)
    for q in (1, -1):
        p.leg(q, cloth=mail, boot=Pt("#0E2A1A", "#2A5E3A", lo=.5)); a = At(m, "body", p.at(q * 18, 68, 0)); a((0, 0, 0), (17, 9, 21), mail, (0, 0, -q * 18)); a((0, 4, 0), (13, 5, 17), GOLDP, (0, 0, -q * 18)); [a.spike((q * 2, 4, (i - 1) * 7), (q * .5, 1, (i - 1) * .3), 13, 6, Pt("#1E5A22", "#5EA83E"), 3, .5) for i in range(3)]
        for i in range(4): p.h.spike((q * 6, 26, 0), (q * (.5 + .2 * i), 1 - .15 * i, .3 * (i - 1.5)), 22 - i * 2, 5, WOOD, 4, 1)
    p.h((0, 24, 0), (24, 3.4, 23), GOLDP); [p.h(((i - 2.5) * 4, 27, -9), (3, 3, 3), flat("#D8242E"), (45, 0, 45)) for i in range(6)]; m.box("body", p.at(0, 46, 0), (32, 5, 19), GOLDP)
    _, H = p.arm(1, (22, 48, -8), (15, 60, -20), w=(12, 11, 9), cuff=GOLDP); q = At(m, "left_arm", H); [q.spike((0, i * 6, 0), ((-1) ** i * .8, 1, .2), 15, 8, Pt("#0E4A1E", "#3E9A3A"), 3, .4) for i in range(5)]; [q(((-1) ** i * 4, 5 + i * 6, -2), (3.6, 3.6, 3.6), flat("#E02A34")) for i in range(4)]
    bn, H = p.arm(-1, (-24, 50, -4), (-25, 44, -20), w=(12, 11, 9), cuff=GOLDP); a = At(m, bn, H); a((0, 12, 0), (4.6, 108, 4.6), WOOD); a((0, 57, 0), (8, 22, 8), GOLDP); a((0, 74, 0), (4, 14, 4), STEEL)
    for i in range(7): a((0, 57, -6 - i * 3.4), (3.4 - i * .3, 20 + i * 5, 3.8), STEEL if i > 1 else Pt("#1E5230", "#3A8A4E")); i < 4 and a((0, 57, 6 + i * 3.4), (3, 16 - i * 4, 3.8), STEEL)
    return m


def round_table():
    """The Round Table seen from above: twelve places in the kings' green and white, the rose in the middle, a sword at every seat."""
    m, b = new(93, 1.2, ("table", (0, 0, 0))); q = At(m, "table", (0, 0, 0)); R = 88
    def top(c):
        x, z = c.p[:, 0], c.p[:, 2]; r = np.hypot(x, z); a = np.arctan2(x, z) / (2 * np.pi) * 24; col = np.where(((np.floor(a) % 2) == 0)[:, None], rgb("#EDE4C6"), rgb("#2E6A3A")).astype(float); col = over(col, rgb("#C89A32"), ((np.abs(r - 78) < 2) | (np.abs(r - 26) < 1.6) | (np.abs(r - 54) < .9)) * 1.); t = np.arctan2(x, z); pet = 17 + 4 * np.cos(5 * t); col = over(col, rgb("#EDE4C6"), (r < 25) * 1.); col = over(col, rgb("#B8202E"), (r < pet) * 1.); col = over(col, rgb("#FFFFFF"), (r < pet * .56) * 1.); col = over(col, rgb("#E8B73E"), (r < 4) * 1.); col = over(col, rgb("#5C3820"), (r > 82) * 1.); return col * (.88 + .2 * noise(c.p, 7, 2))[:, None]
    n = 15
    for i in range(n): z = -R + (i + .5) * 2 * R / n; w = 2 * math.sqrt(max(0, R * R - z * z)); q((0, 5, z), (w, 4, 2 * R / n + .02), top)
    ring(36, 1, lambda i, a, x, z, t: q((x * R, 4.6, z * R), (17, 7, 5), WOOD, (0, t, 0)))
    def seat(i, a, x, z, t):
        for k in range(4): r = 66 - k * 7; q((x * r, 8, z * r), (4.4 if k < 3 else 2.4, 1.4, 7.2), STEEL, (0, t, 0))
        q((x * 71, 8, z * 71), (13, 2, 3), GOLDP, (0, t, 0)); q((x * 76, 8, z * 76), (3, 2, 8), flat("#5A1E18"), (0, t, 0)); q((x * 81, 8, z * 81), (5, 3, 4), GOLDP, (0, t, 0))
    ring(12, 1, seat); m.bone("light", "root", (0, 10, 0)); g = alpha(glow("#D8A02E", "#FFE48A", "#FFFFFF"), .55); l = At(m, "light", (0, 0, 0)); ring(24, 1, lambda i, a, x, z, t: l((x * 96, 6, z * 96), (15, 2, 5), g, (0, t, 0))); return m


# ------------------------------------------------------------------ Russia
def crystal(b, o, d, ln, w, paint=ICE, tw=0):
    """A six-sided ice crystal: two boxes turned on each other, a point on top."""
    d = unit(d); X = unit(np.cross(d, (.3, .1, 1))); Y = np.cross(d, X); o = np.array(o, float) + b.o
    for f0, f1, k in ((0, .72, 1), (.66, .86, .70), (.82, 1, .36)):
        for a in (0, 45): r = math.radians(a + tw); b.m.solid(b.bone, o + d * ln * (f0 + f1) / 2, np.stack([X * math.cos(r) + Y * math.sin(r), d, -X * math.sin(r) + Y * math.cos(r)], 1), (w * k, ln * (f1 - f0), w * k * .82), paint)


def flake(b, o, r, paint=SNOW, th=1.4):
    for i in range(6):
        t = 60 * i; a = math.radians(t); d = np.array([math.cos(a), math.sin(a), 0]); b(np.array(o) + d * r * .5, (r, r * .10, th), paint, (0, 0, t))
        for f, l in ((.5, .30), (.75, .20)):
            for s in (1, -1): e = math.radians(t + s * 60); b(np.array(o) + d * r * f + np.array([math.cos(e), math.sin(e), 0]) * r * l * .5, (r * l, r * .08, th), paint, (0, 0, t + s * 60))


def snow_veil():
    """Grandmother Winter's lace: a ring of rime crystals and great snowflakes turning over it."""
    m, b = new(95, 1.2, ("flakes", (0, 40, 0)), ("frost", (0, 0, 0))); f = At(m, "frost", (0, 0, 0)); rg = np.random.default_rng(2)
    for r, n, l in ((56, 22, 20), (42, 14, 13)): ring(n, 1, lambda i, a, x, z, t: crystal(f, (x * r, -2, z * r), (x * .5, 1, z * .5), l * rg.uniform(.7, 1.4), 7, CLEAR, t))
    ring(12, 1, lambda i, a, x, z, t: f((x * 28, .7, z * 28), (3, 1, 58), SNOW, (0, t, 0))); ring(24, 1, lambda i, a, x, z, t: f((x * 40, .8, z * 40), (11, 1.2, 3), SNOW, (0, t, 0)))
    for i in range(9): a = 2 * math.pi * i / 9; o = np.array([42 * math.cos(a), 22 + 34 * ((i * 4) % 9) / 9, 42 * math.sin(a)]); m.bone("fl%d" % i, "flakes", o); flake(At(m, "fl%d" % i, o), (0, 0, 0), 9 + 3 * (i % 3))
    return m


def storm():
    """The Buran: a breaking wave of snow with a whirlwind walking behind it. It goes to -z."""
    m, b = new(97, .75, ("wave", (0, 0, 0)), ("wind", (0, 0, 30))); w = At(m, "wave", (0, 0, 0)); rg = np.random.default_rng(4); sn = Pt("#5E9CC4", "#A2CCE4", "#DCEEF8", "#FFFFFF", lo=.36, sz=12, amp=.7)
    for i in range(15):
        u = (i - 7) / 7; x = u * 92; k = 1 - .45 * u * u; bend = 26 * u * u; prof = [(x, -2, 24 + bend), (x, 22 * k, 8 + bend), (x, 48 * k, -2 + bend), (x, 70 * k, -14 + bend), (x, 78 * k, -34 + bend), (x, 66 * k, -48 + bend)]; m.loft("wave", prof, [(15, 34), (15, 28), (15, 20), (15, 14), (14, 10), (10, 5)], sn, up=(0, 0, 1), seg=7, fine=2)
        for q in range(3): w.spike((x + rg.uniform(-5, 5), 66 * k, -46 + bend), (rg.uniform(-.4, .4), -.5 - .4 * q, -1 + .3 * q), 16, 7, flat("#FFFFFF"), 3, .7)
        crystal(w, (x, -2, 2 + bend), (u * .3, .9, -.8), 20 + 10 * (i % 2), 8, ICE, i * 20)
    t = At(m, "wind", (0, 0, 40))
    for k in range(9):
        r = 11 + k * 4.4; n = 14; bn = "gy%d" % (k % 3); (bn in m.by) or m.bone(bn, "wind", (0, 0, 40)); g = At(m, bn, (0, 0, 40)); ring(n, 1, lambda i, a, x, z, tt: g((x * r + 4 * math.sin(k), 8 + k * 14 + 5 * i / n, z * r + 4 * math.cos(k * 1.3)), (r * .5, 7, 4), alpha(sn, .72), (0, tt, 12)) if i % 7 else None)
    for i in range(12): o = tuple(rg.uniform((-80, 10, -30), (80, 110, 50))); flake(At(m, "gy%d" % (i % 3), (0, 0, 0)), o, rg.uniform(6, 11))
    return m


def bear():
    """The Siberian beast: a white bear armoured in ice along its back."""
    m = voxkit.Beast(1.2, 99); coat = Pt("#8FA6BC", "#C4D4E2", "#EEF4F8", "#FFFFFF", lo=.52, sz=7, an=(.8, .5, .3)); eye = picture("#8FF0FF", lambda x, y, r: [("#FFFFFF", r < .4)], "#06121E", .3); h, j = beast4(m, coat, coat, Pt("#4A8EB8", "#A6DDF4", "#FFFFFF"), eye, cat=False); b = At(m, "body", (0, 0, 0))
    for z, y, l in ((-44, 114, 26), (-30, 118, 40), (-14, 112, 34), (4, 106, 30), (22, 103, 26), (40, 102, 22)):
        for s in (0, 1, -1): crystal(b, (s * 15, y - 10 - abs(s) * 6, z), (s * .5, 1, .35), l * (1 - .3 * abs(s)), 12 - 2 * abs(s), CLEAR, z)
    for s in (1, -1):
        for i in range(3): crystal(At(m, ("left" if s > 0 else "right") + "_front_leg", (0, 0, 0)), (s * 30, 74 - i * 9, -34 + i * 4), (s * .8, .8, .1), 20, 9, CLEAR, i * 30)
    V.tail(m, "tl", [(0, 92, 62), (0, 90, 70), (0, 86, 78), (0, 82, 84)], [(16, 16), (15, 15), (13, 13), (9, 9)], coat, 3); return m


def frost_field(big=True):
    """A patch of eternal winter: a frozen birch, crystals and drift."""
    m, b = new(101, 1.1, ("ice", (0, 0, 0))); c = At(m, "ice", (0, 0, 0)); rg = np.random.default_rng(9)
    for i in range(17): a, r = rg.uniform(0, 6.28), rg.uniform(4, 44); crystal(c, (r * math.cos(a), -3, r * math.sin(a)), (math.cos(a) * .4, 1, math.sin(a) * .4), rg.uniform(16, 60) * (1.2 - r / 60), rg.uniform(7, 15), CLEAR if i % 2 else ICE, i * 25)
    ring(18, 1, lambda i, a, x, z, t: c((x * 40, 1, z * 40), (24, 5 + 3 * (i % 3), 17), SNOW, (0, t + 12, 0))); return m


def needle():
    """Moroz's needle, flying to -z."""
    m, b = new(111, 1.5, ("ice", (0, 8, 0))); c = At(m, "ice", (0, 8, 0)); crystal(c, (0, 0, 24), (0, 0, -1), 62, 8, ICE)
    for i in range(6): a = math.radians(60 * i); crystal(c, (0, 0, 14), (math.cos(a), math.sin(a), -.7), 17, 5, CLEAR)
    return m


def shell():
    """The ice that closes round the frozen one."""
    m, b = new(103, 1.2); rg = np.random.default_rng(3)
    for y, w, h_ in ((14, 28, 30), (36, 24, 30), (54, 17, 18)): [b((0, y, 0), (w, h_, w * .92), CLEAR, (rg.uniform(-4, 4), t, rg.uniform(-4, 4))) for t in (0, 45)]
    ring(8, 1, lambda i, a, x, z, t: crystal(b, (x * 12, -2, z * 12), (x * .5, 1, z * .5), rg.uniform(20, 44), 9, CLEAR, t)); crystal(b, (2, 50, 0), (.1, 1, .05), 24, 12, CLEAR); return m


def tsar():
    """Tsar Moroz, tall as a fir: ice crown, a beard of icicles, a blue fur-hemmed coat and the staff that freezes rivers."""
    m, b = new(105, 1.2); coat = lambda c: over(Pt("#0E2A66", "#1E4EA8", "#3E82DC", "#8EC4F8", sz=8, lo=.4)(c), rgb("#E8F4FC"), ((np.abs((c.p[:, 1] / 13) % 1 - .5) + np.abs((np.arctan2(c.p[:, 0], c.p[:, 2]) * 2.6) % 1 - .5)) < .17) * 1.); furp = Pt("#C2D6E4", "#EEF6FA", "#FFFFFF", sz=2.4, lo=.5, amp=.8); beard = Pt("#7ABEE0", "#C2E8F8", "#FFFFFF", v=-.4, lo=.75, sz=3, an=(1, .3, 1)); p = Man(m, Pt("#8AB4CE", "#B8D8E8", "#E4F4FA", lo=.5, amp=.2), beard, coat, eye="#1E8AE8"); p.cap(24, n=6); p.beard(58, w=20, n=9)
    p.skirt(coat, (30, 48), 2, 16, furp); ring(18, 1, lambda i, a, x, z, t: m.box("skirt", (x * 24.6, 4, z * 20), (11, 10, 8), furp, (0, t, 0))); m.box("body", p.at(0, 45, 0), (31, 6, 21), GOLDP); m.box("body", p.at(0, 45, -11), (9, 9, 2), flat("#7FE0FF"), (0, 0, 45)); m.loft("body", [p.at(0, 64, 0), p.at(0, 73, 0)], [(40, 28), (30, 25)], furp, up=(0, 0, -1), fine=2)
    p.h((0, 23.6, 0), (25, 6, 25), furp); ring(11, 1, lambda i, a, x, z, t: crystal(p.h, (x * 10.6, 25, z * 10.6), (x * .22, 1, z * .22), 27 if z < -.9 else 17 + 5 * (i % 2), 6, ICE, t))
    _, H = p.arm(1, (28, 62, -4), (36, 82, -12), w=(14, 14, 14), cuff=furp); m.bone("orb", "left_arm", H + (0, 12, 0)); flake(At(m, "orb", H + (0, 12, 0)), (0, 0, 0), 15, ICE, 2.4)
    bn, H = p.arm(-1, (-24, 52, -8), (-27, 58, -22), w=(14, 14, 14), cuff=furp); a = At(m, bn, H); a((0, 8, 0), (5, 130, 5), Pt("#7ABEE0", "#C2E8F8", "#FFFFFF", sz=4)); [a((0, -40 + i * 22, 0), (6.6, 2.4, 6.6), GOLDP) for i in range(5)]; [crystal(a, (0, 68, 0), (x, y, z), 26 if y > .9 else 17, 9, ICE) for x, y, z in ((0, 1, 0), (.8, .7, 0), (-.8, .7, 0), (0, .7, .8), (0, .7, -.8))]; return m


def egg():
    """Koschei's death: a needle in an egg, the egg in an iron-bound chest under oak roots."""
    m, b = new(107, 1.6, ("egg", (0, 30, 0)), ("lid", (0, 16, 11))); wood = WOOD; b((0, 7, 0), (36, 14, 24), wood); [b((x, 7, 0), (4, 15, 25.4), IRON) for x in (-14, 0, 14)]; b((0, 14, -12.4), (7, 8, 2), GOLDP); l = At(m, "lid", (0, 0, 0)); [l((0, 25 - 0 * i, 14 + i * 2), (36 - i, 21 - i * 4, 3), wood) for i in range(3)]; [l((x, 25, 14), (4, 22, 4.4), IRON) for x in (-14, 0, 14)]; b((0, 13.4, 0), (31, 2, 19), flat("#5A0E16"))
    e = At(m, "egg", (0, 30, 0)); sh = lambda c: over(over(Pt("#0A3A2E", "#12684E", "#2EAA7A", "#A8F0C8", lo=.45, sz=5)(c), rgb("#E8B73E"), ((np.abs((c.p[:, 1] - 30) % 9 - 4.5) < .8) | (np.abs((np.arctan2(c.p[:, 0], c.p[:, 2]) * 2.55 + c.p[:, 1] * .11) % 2 - 1) < .11)) * 1.), rgb("#E8303A"), ((np.abs((c.p[:, 1] - 30) % 9) < 1.4) & (np.abs((np.arctan2(c.p[:, 0], c.p[:, 2]) * 2.55) % 1 - .5) < .16)) * 1.)
    for i in range(11): y = -13 + i * 2.7; w = 21 * math.sqrt(max(.03, 1 - ((y + 1.5) / 15.4) ** 2)) * (1 - .012 * (y + 13)); [e((0, y, 0), (w * .94, 2.74, w * .94), sh, (0, t, 0)) for t in (0, 45)]
    m.bone("needle", "egg", (0, 30, 0)); n = At(m, "needle", (0, 30, 0)); g = glow("#46E08A", "#C8FFD8", "#FFFFFF"); n((0, 0, 0), (1.6, 62, 1.6), g, (0, 0, 34)); ring(14, 1, lambda i, a, x, z, t: n((x * 18, 0, z * 18), (7, 1.4, 1.4), g, (0, t, 0)))
    for i in range(6): a = 2 * math.pi * i / 6 + .3; m.loft("root", [(14 * math.cos(a), 1, 10 * math.sin(a)), (25 * math.cos(a), 6, 21 * math.sin(a)), (34 * math.cos(a), -2, 30 * math.sin(a))], [(6, 6), (5, 5), (2, 2)], WOOD, seg=5, fine=1)
    return m


def hut():
    """Baba Yaga's hut on its chicken legs, a skull lantern by the door, smoke-black shingles."""
    m, b = new(109, .95); log = Pt("#2A1A10", "#4A2E1A", "#6E4828", "#9A6C3E", an=(.2, 1, .2), sz=5, lo=.38, amp=.7); sh = Pt("#14181E", "#2A3038", "#46505A", "#6E7A80", lo=.4, sz=5); moss = Pt("#2E4A1E", "#4E7A2A", "#86AE48", sz=3); m.bone("body", "root", (0, 78, 0)); c = At(m, "body", (0, 78, 0)); carve = Pt("#8E2A1E", "#C8462E", "#F08A5A", lo=.5); win = glow("#F09A1E", "#FFD86A", "#FFFBD8")
    c((0, 0, 0), (92, 8, 84), log)
    for i in range(6): y = 9 + i * 10; [c((0, y, z), (94 - 2 * (i % 2), 10.2, 9), log) for z in (-36, 36)]; [c((x, y + (0 if i % 2 else .6), 0), (9, 10.2, 80 + 6 * (i % 2)), log) for x in (-41, 41)]
    c((0, 34, 0), (76, 58, 66), flat("#1A120C")); c((-14, 27, -41.4), (24, 44, 3), Pt("#3A2114", "#6A4424", lo=.45)); c((-14, 27, -42.6), (29, 48, 1.4), carve); c((-14, 27, -43.4), (22, 42, 1.4), WOOD); c((-6, 27, -44.6), (3, 3, 2), GOLDP)
    for x, z, t in ((23, -41.6, 0), (46.6, 6, 90), (-46.6, 6, 90)): c((x, 34, z), (24, 26, 2), carve, (0, t, 0)); c((x * 1.012, 34, z * 1.012), (17, 19, 2), win, (0, t, 0)); c((x * 1.03, 34, z * 1.03), (2, 19, 1.4), carve, (0, t, 0)); c((x * 1.03, 34, z * 1.03), (17, 2, 1.4), carve, (0, t, 0)); c((x * 1.01, 50, z * 1.01), (30, 6, 3), carve, (0, t, 0))
    for s in (1, -1):
        for i in range(8): c((s * (52 - i * 6.6), 64 + i * 6.4, 0), (12, 4.4, 106 - (i % 2) * 5), sh if i % 3 else moss, (0, 0, -s * 44))
        for z in (-49, 49): [c((s * (50 - i * 6.6), 60 + i * 6.6, z), (11, 6, 3), carve, (0, 0, -s * 44)) for i in range(8)]
    for z in (-36, 36): [c((0, 66 + i * 7, z), (82 - i * 13, 7.4, 8), log) for i in range(6)]
    c((0, 115, 0), (8, 6, 110), WOOD); [c.spike((0, 114, s * 50), (0, .9, s * .7), 26, 11, WOOD, 4, .7) for s in (1, -1)]; c((24, 104, 16), (15, 34, 15), STONE); c((24, 122, 16), (18, 5, 18), STONE)
    m.bone("lantern", "body", (-36, 134, -44)); q = At(m, "lantern", (0, 0, 0)); c((-36, 50, -46), (3, 4, 14), IRON); o = At(m, "lantern", (-36, 116, -54)); o((0, 8, 0), (1.4, 14, 1.4), IRON); o((0, -4, 0), (13, 12, 13), flat("#E8E0C8")); o((0, -11, -2), (9, 5, 8), flat("#E8E0C8")); [o((s * 3.2, -4, -6.4), (3.6, 4, 2), win) for s in (1, -1)]; m.by["lantern"]["pivot"] = [-36, 128, -54]
    leg = Pt("#8E5A10", "#D0902A", "#F2C45A", "#FFE9A8", lo=.42, sz=3, an=(1, 2, 1)); fe = Pt("#5E2A14", "#9A4E22", "#D88A46", v=.4, lo=.2, sz=4)
    for s, n in ((1, "left_leg"), (-1, "right_leg")):
        m.bone(n, "root", (s * 24, 76, 4)); m.bone(n + "_low", n, (s * 28, 42, 18)); m.loft(n, [(s * 24, 78, 2), (s * 27, 58, 8), (s * 28, 42, 18)], [(34, 34), (27, 28), (13, 13)], fe, fine=3); u = At(m, n, (s * 26, 56, 10)); ring(9, 1, lambda i, a, x, z, t: u.spike((x * 9, 2, z * 9), (x * .6, -1, z * .6), 18, 9, fe, 3, .5)); m.loft(n + "_low", [(s * 28, 43, 18), (s * 28, 24, 7), (s * 28, 6, 2)], [(12, 12), (9, 9), (11, 11)], leg, seg=6, fine=2); f = At(m, n + "_low", (s * 28, 5, 2))
        for x, z in ((0, -1), (.75, -.75), (-.75, -.75), (0, 1)): m.loft(n + "_low", [f.o, f.o + (x * 15, 0, z * 15), f.o + (x * 25, -2, z * 25)], [(9, 8), (8, 7), (6, 6)], leg, seg=3, fine=1); f.spike((x * 25, -2, z * 25), (x, -.25, z), 11, 6, INK, 3, 1)
    return m


MODELS = dict(en_excalibur=excalibur, en_excalibur_stone=lambda: excalibur(True), en_hart=hart, en_mist=mist, en_morgan=morgan, en_arrow=morgan_arrow, en_green_knight=green_knight, en_round_table=round_table,
              ru_snow_veil=snow_veil, ru_storm=storm, ru_bear=bear, ru_frost=frost_field, ru_shell=shell, ru_needle=needle, ru_tsar=tsar, ru_egg=egg, ru_hut=hut)
VIEWS = dict(en_round_table=((30, 50),), en_mist=((30, 25),), ru_snow_veil=((30, 30),), en_arrow=((60, 25),), ru_needle=((50, 25),), ru_storm=((35, 14), (0, 5)), ru_hut=((32, 12), (90, 5)))
if __name__ == "__main__": run(MODELS, VIEWS)
