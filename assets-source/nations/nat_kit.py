"""Shared parts of the six nation clans' models (German, Spanish, Chinese, Palestinian, English, Russian): people, four-legged beasts, stone, and the runner.
python nat_kit.py [names]   writes models/<name>.geo.json + .png and previews/_<name>.png; nothing goes into the game (nat_game.py does that)."""
import json, math, os, sys
import numpy as np
from turk import *  # noqa: F401,F403
import turk as T
from turk import V, voxkit, At, fur, flat, base, limb, paw, mirror, picture, look, HERE
from beastkit import *  # noqa: F401,F403
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))


def P(*cols, lo=.3, up=.25, amp=.5, sz=5, q=9, an=(1, 1, 1), seed=1, v=0):
    """Hand-painted steps of colour: lighter above, mottled, v = getting lighter toward the end of the part."""
    return lambda c: ramp(list(cols), np.floor(np.clip(lo + up * c.n[:, 1] + amp * (noise(c.p * list(an), sz, seed) - .5) + v * c.v, 0, .999) * q) / q)


def new(seed=1, d=1.5, *bones):
    m = voxkit.Beast(d, seed); m.bone("root", None, (0, 0, 0))
    for n, o in bones: m.bone(n, "root", o)
    return m, At(m, "root", (0, 0, 0))


GOLDP = P("#7A4E12", "#B9801F", "#E8B73E", "#FFE48A", "#FFF9D8", lo=.42, sz=4)
IRON = P("#23272F", "#4A525E", "#7F8A98", "#B8C3CE", "#EEF4F8", lo=.4, sz=5)
WOOD = P("#3A2114", "#5C3820", "#835632", "#AB7A4A", an=(1, .25, 1), sz=3, lo=.35)
STONE = P("#4B4A4C", "#6D6C6E", "#92918F", "#B8B6B0", "#DAD8D0", lo=.42, sz=7, amp=.6)
SKIN = P("#B57C58", "#D9A47C", "#EDC39C", "#F8D9B8", lo=.5, amp=.18)
PALE = P("#9FB4BE", "#C8D8DE", "#E8F1F2", "#FFFFFF", lo=.5, amp=.18)
glow = lambda *c, sz=5, v=0, lo=.35, an=(1, 1, 1): P(*c, lo=lo, up=.1, amp=.7, sz=sz, v=v, an=an)


def alpha(paint, a):
    """The same paint see-through: a is one number 0..1 or a function of the pixel."""
    def f(c):
        col = np.asarray(paint(c), float)[:, :3]; k = a(c) if callable(a) else a
        return np.concatenate([col, np.broadcast_to(np.asarray(k, float) * 255, (len(col),))[:, None]], 1)
    return f


def ring(n, r, f, y=0, off=0.):
    """f(i, angle, x, z, turn) n times round a circle; turn makes a box's front look outwards."""
    for i in range(n): a = 2 * math.pi * (i + off) / n; f(i, a, r * math.sin(a), r * math.cos(a), math.degrees(a))


class Man:
    """A person 96 high (six pixels to the one of a player), looking to -z. arm(s, elbow, hand) and leg or skirt are laid where the pose wants them."""
    def __init__(s, m, skin=SKIN, hair=None, cloth=None, o=(0, 0, 0), parent="root", eye="#3A6FB0", woman=False, chest=True):
        s.m, s.skin, s.hair, s.cloth, s.o, s.w = m, skin, hair, cloth, np.array(o, float), woman; O = s.at
        for n, p, par in (("body", (0, 36, 0), parent), ("head", (0, 72, 0), "body"), ("left_arm", (14, 67, 0), "body"), ("right_arm", (-14, 67, 0), "body")): m.bone(n, par, O(*p))
        if chest:
            W = [(20, 13), (18, 12), (24, 15), (27, 15), (17, 12)] if woman else [(21, 13), (22, 14), (28, 17), (31, 17), (20, 13)]
            m.loft("body", [O(0, 34, 0), O(0, 44, 0), O(0, 56, 0), O(0, 66, 0), O(0, 71, 0)], W, cloth, up=(0, 0, -1), fine=2)
        m.loft("body", [O(0, 68, 0), O(0, 76, -.6)], [(9, 9)] * 2, skin, up=(0, 0, -1), fine=1)
        h = s.h = At(m, "head", O(0, 72, 0)); h((0, 13.4, 0), (19, 19, 20), skin); h((0, 12, -1), (20.4, 12, 16), skin); h((0, 4.6, -3.4), (14, 6, 14), skin); h((0, 2.4, -5), (9, 4, 10), skin); h((0, 9.6, -11), (3.4, 5.6, 3.6), skin, (-12, 0, 0))
        lash = "#1A120E"; e = picture("#FFFFFF", lambda x, y, r: [(eye, np.hypot(x, y * 1.1) < .62), ("#0A0A10", np.hypot(x, y * 1.1) < .3), ("#FFFFFF", np.hypot(x + .25, y - .35) < .16)], lash, .26)
        for q in (1, -1): h.m.decal("head", h.o + np.array([q * 4.9, 13.2, -10.3]), (-1, 0, 0), (0, 1, 0), 6.2, 4.8, e); h((q * 5, 17.4, -10.2), (6.6, 1.5, 1.2), hair or skin, (0, 0, q * (8 if woman else -6))); h((q * 10.2, 11.6, .4), (1.8, 5.4, 4), skin)
        h((0, 5.6, -10), (6, 1.5, 1), flat("#B4484A" if woman else "#8E4A3C"))
    def at(s, x, y, z): return s.o + (x, y, z)
    def arm(s, q, elbow, hand, cloth=None, skin=None, w=(10, 8.4, 7), cuff=None, palm=True):
        b = "left_arm" if q > 0 else "right_arm"; A, E_, H = s.at(q * 14.6, 65, 0), s.at(*elbow), s.at(*hand)
        s.m.loft(b, [A, E_, H], [(w[0], w[0] + 1), (w[1], w[1] + 1), (w[2], w[2])], cloth or s.cloth, up=(0, 0, -1), seg=4, fine=2)
        d = unit(H - E_)
        if cuff: s.m.loft(b, [H - d * 3, H + d * 1.6], [(w[2] + 3, w[2] + 3), (w[2] + 4, w[2] + 4)], cuff, seg=1, fine=1)
        if palm: s.m.loft(b, [H, H + d * 7], [(6.4, 5.4), (5.4, 4.4)], skin or s.skin, seg=1, fine=1)
        return b, H + d * 5
    def leg(s, q, knee=None, foot=None, cloth=None, boot=None):
        b = "left_leg" if q > 0 else "right_leg"; s.m.bone(b, "root" if b not in s.m.by else None, s.at(q * 6, 36, 0)); K_, F = s.at(*(knee or (q * 7, 19, -1))), s.at(*(foot or (q * 7, 3, 0)))
        s.m.loft(b, [s.at(q * 6, 37, 0), K_, F], [(12.4, 13), (10.4, 11), (8, 9)], cloth or s.cloth, up=(0, 0, -1), seg=4, fine=2); f = At(s.m, b, F); f((0, 6, 0), (10.6, 9, 11.6), boot); f((0, -.4, -3), (10, 5.6, 17), boot)
    def skirt(s, paint, r=(20, 34), low=0, n=14, hem=None, d=.8, bone="skirt"):
        """A long robe: a stepped cone with folds."""
        s.m.bone(bone, "body", s.at(0, 38, 0)); s.m.loft(bone, [s.at(0, 40 - (40 - low) * f, 0) for f in (0, .35, .7, 1)], [(r[0], r[0] * d), (r[0] + (r[1] - r[0]) * .4, (r[0] + (r[1] - r[0]) * .4) * d), (r[0] + (r[1] - r[0]) * .75, (r[0] + (r[1] - r[0]) * .75) * d), (r[1], r[1] * d)], paint, up=(0, 0, -1), seg=5, fine=3)
        def fold(i, a, x, z, t): s.m.loft(bone, [s.at(x * r[0] * .48, 38, z * r[0] * .48 * d), s.at(x * r[1] * .5, low + 1, z * r[1] * .5 * d)], [(4, 3), (6.4, 5)], paint, up=(x, 0, z), seg=2, fine=1); hem and s.m.box(bone, s.at(x * r[1] * .52, low + 2, z * r[1] * .52 * d), (8, 3, 4), hem, (0, t, 0))
        ring(n, 1, fold)
    def cap(s, long=0, side=True, n=5):
        """Hair: a skull cap, a fringe, and `long` locks down the back."""
        h, p = s.h, s.hair; h((0, 22, 1), (21.6, 6, 22), p); h((0, 24.6, 1), (17, 3.4, 18), p); h((0, 15, 9.4), (21.4, 18, 5), p)
        for q in (1, -1): side and h((q * 10.2, 16.6, 2.6), (2.6, 13, 14), p); h((q * 5.6, 21, -10.4), (10.6, 4, 2.4), p, (0, 0, q * 14))
        for i in range(n if long else 0):
            x = (i / (n - 1) - .5) * 19; h.spike((x, 14, 9), (x * .012, -1, .16), long * (1 - .10 * (i % 2)), 7, p, 5, .7)
    def beard(s, ln, p=None, w=12, n=5):
        p = p or s.hair; h = s.h; h((0, 7.8, -10.8), (12, 2.4, 2.4), p)
        for q in (1, -1): h((q * 9, 7, -5), (3.4, 10, 10), p)
        for i in range(n): x = (i / (n - 1) - .5) * w; h.spike((x, 5.4, -8.6), (x * .02, -1, -.14), ln * (1 - .028 * abs(x) ** 1.2), 6.6, p, 5, .9)


def horse(m, hide, mane, hoof=flat("#2A2620"), hart=False):
    """Tulpar's body without its wings; hart = slimmer, with a deer's short tail."""
    base(m, (0, 92, 6), (0, 154, -84), (0, 104, 62), (0, 146, -92), left_front_leg=(15, 86, -32), right_front_leg=(-15, 86, -32), left_rear_leg=(15, 90, 46), right_rear_leg=(-15, 90, 46)); m.bone("neck", "body", (0, 104, -40)); m.by["head"]["parent"] = "neck"; k = .84 if hart else 1
    m.loft("body", [(0, 97, 68), (0, 96, 50), (0, 91, 24), (0, 90, 0), (0, 93, -26), (0, 95, -46)], [(28 * k, 32), (44 * k, 44), (43 * k, 42), (45 * k, 46), (44 * k, 50), (30 * k, 40)], hide, caps=(True, True))
    m.loft("neck", [(0, 98, -34), (0, 116, -52), (0, 136, -66), (0, 154, -76), (0, 160, -86)], [(32 * k, 50 * k), (26 * k, 40 * k), (19 * k, 30 * k), (16, 25 * k), (15, 22)], hide); h, j = At(m, "head", (0, 154, -86)), At(m, "jaw", (0, 154, -86)); Q = lambda y, z: (0, 154 + y, -86 + z)
    m.loft("head", [Q(3, 6), Q(1, -6), Q(-7, -18), Q(-17, -31), Q(-26, -42), Q(-31, -48)], [(16, 22), (18.4, 26), (16.4, 23), (12, 16), (12.4, 14), (11, 11)], hide, seg=6); m.loft("head", [Q(-29, -47), Q(-32.4, -50.6)], [(11.6, 11), (9.6, 8.4)], flat("#3A3A46"), seg=1)
    m.loft("jaw", [Q(-10, -2), Q(-17, -14), Q(-26, -27), Q(-34, -39), Q(-37, -43)], [(13, 14), (14.6, 13), (9.6, 9), (9.4, 6.4), (8, 5)], hide, seg=4)
    def side(s, n):
        h((s * 8.8, -1.4, -14), (2, 7.4, 9.4), INK); h((s * 8.8, 2.8, -14), (3.4, 2.6, 11), hide, (-24, 0, 0)); h((s * 4.4, -28, -51.6), (2.6, 3, 1.8), INK, (-40, 0, 0)); d = (s * .9, .55, .1) if hart else (s * .16, 1, -.16); h.spike((s * 5.6, 12, 1), d, 20 if hart else 17, 8, hide, 4, .6)
        for q, x, y0, hy in (("_front", 15, 92, -32), ("_rear", 16, 96, 46)):
            pts = [(s * 13, 92, -32), (s * 16, 72, -34), (s * 15.6, 46, -30), (s * 15, 26, -31), (s * 15, 8, -35)] if q == "_front" else [(s * 12, 96, 46), (s * 17, 74, 44), (s * 17, 50, 54), (s * 16, 30, 62), (s * 16, 8, 56)]
            W = [(21, 34), (17, 24), (11, 13), (8.4, 9.4), (10, 11)] if q == "_front" else [(24, 44), (21, 34), (12, 16), (8.6, 10), (10, 11)]
            limb(m, n + q + "_leg", pts, [(a * k, b * k) for a, b in W], hide, low=n + q + "_low", at=.5); f = At(m, n + q + "_low", (s * x, 0, -36 if q == "_front" else 55)); f((0, 3.4, -1), (13 * k, 7, 15 * k), hoof)
            if hart: f((0, 3.4, -5), (2, 8, 8), flat("#100E10"))
    mirror(side)
    if hart:
        m.chain("tl", "tails", [(0, 108, 66), (0, 104, 80), (0, 94, 88)])
        for i in range(5): At(m, "tl0", (0, 106, 64)).spike(((i - 2) * 3, 0, 0), ((i - 2) * .12, -.5, 1), 22, 8, mane, 4)
        nk = At(m, "neck", (0, 0, 0))
        for i in range(4):
            for q in (0, 1, -1): nk.spike((q * 7, 112 + i * 8, -58 - i * 5), (q * .3, -1, -.35), 22, 9, mane, 4)
    else:
        for i in range(3): h.spike((0, 13.4, -6), ((i - 1) * .3, -.45, -1), 15, 6, mane, 3)
        N = spline([(0, 124, -28), (0, 142, -46), (0, 158, -62), (0, 168, -78)], 8); nk = At(m, "neck", (0, 0, 0))
        for i, p in enumerate(N[::2]):
            for q in (0, 1, -1): nk.spike(p + (q * 4, -6, -6 + abs(q) * 3), (q * .62, .42 - .5 * abs(q), 1), 27 - 4 * abs(q) - (i % 2) * 4, 10, mane, 4, .5)
        V.tail(m, "tl", [(0, 106, 64), (0, 108, 80), (0, 82, 98), (0, 48, 106), (0, 26, 116)], [(9, 9), (13, 13), (17, 14), (14, 11), (3, 3)], mane, 3)
    return h, j


def beast4(m, coat, arm, claw, eyes, k=1., cat=True):
    """The wolf's frame made a great cat, or a bear: heavier, humped, short-tailed."""
    f = 1 if cat else 1.32; base(m, (0, 78, 6), (0, 100, -58), (0, 86, 62), (0, 96, -72), left_front_leg=(15, 76, -34), right_front_leg=(-15, 76, -34), left_rear_leg=(14, 76, 44), right_rear_leg=(-14, 76, 44))
    m.loft("body", [(0, 80, 66), (0, 82, 48), (0, 78 if cat else 82, 22), (0, 79 if cat else 84, -6), (0, 84 if cat else 92, -30), (0, 91, -48), (0, 98, -60)], [(26 * f, 28 * f), (37 * f, 40 * f), (34 * f, 36 * f), (39 * f, 40 * f), (45 * f, 50 * f), (38 * f, 44 * f), (30 * f, 34 * f)], coat, caps=(True, False))
    h, j = At(m, "head", (0, 100, -62)), At(m, "jaw", (0, 100, -62)); w = 1 if cat else .96
    h((0, 5, -8), (33 * w, 25, 25), coat); h((0, 4, -8), (38 * w, 17, 20), coat); h((0, 16, -8), (23, 6, 18), coat); h((0, 12, -21), (20, 8, 11), coat, (24, 0, 0)); ln = 0 if cat else 9
    h((0, .6, -26 - ln / 2), (21, 12, 14 + ln), coat); h((0, 7, -26 - ln / 2), (10, 5, 17 + ln), coat, (14, 0, 0)); h((0, 4.6, -34 - ln), (9, 5, 4), flat("#D07A78") if cat else INK); h((0, -4.4, -24), (15, 2, 16), flat("#6E2430")); j((0, -10, -13), (25, 7, 14), coat); j((0, -10, -25 - ln / 2), (15, 5.4, 15 + ln), coat); j((0, -7, -24), (11, 1.6, 15 + ln), flat("#C25A62"))
    for q in (1, -1): h((q * 5.6, -.6, -32 - ln), (9, 7.6, 8), coat)
    def side(s, n):
        h((s * 9.8, 8.4, -20), (11, 7.6, 2.6), INK, (0, -s * 24, -s * 18)); look(h, s, (9.6, 8.2, -22), 24, 18, 9.6 if cat else 6, 6, eyes); h((s * 9, 13, -21.4), (12, 3.4, 5), coat, (8, -s * 18, -s * 16)); h((s * 12.6, 20, -4), (11, 10, 5), coat, (0, 0, -s * 22)); h((s * 13, 20, -7), (6, 6, 1.6), flat("#C98A86") if cat else INK, (0, 0, -s * 22))
        for x, z, l in ((5.4, -33 - ln, 9), (6.6, -28 - ln, 3.6), (7, -23, 3.6)): h.spike((s * x, -3, z), (0, -1, 0), l, 3.2, IVORY, 3, 1)
        for x, z, l in ((4.6, -30 - ln, 6), (5.6, -25, 3.4)): j.spike((s * x, -7.4, z), (0, 1, 0), l, 2.8, IVORY, 2, 1)
        for i in range(3): h.spike((s * 15, 4 - i * 6, -8), (s, .1 - .4 * i, .5), 13, 10, coat, 3)
        g = f ** .8
        limb(m, n + "_front_leg", [(s * 16, 80, -34), (s * 21 * g, 60, -32), (s * 20 * g, 38, -28), (s * 19 * g, 22, -30), (s * 19 * g, 9, -33)], [(24 * g, 34), (21 * g, 25 * g), (16 * g, 17 * g), (14 * g, 14 * g), (15 * g, 14 * g)], arm, low=n + "_front_low", at=.5); paw(m, n + "_front_low", (s * 19 * g, 9, -33), 16 * g, arm, claw, 4, 9, .30, 4)
        limb(m, n + "_rear_leg", [(s * 14, 80, 46), (s * 20 * g, 62, 42), (s * 20 * g, 42, 43), (s * 19 * g, 26, 56), (s * 18.6 * g, 9, 55)], [(24 * g, 40), (22 * g, 34), (16 * g, 18 * g), (12 * g, 13 * g), (13 * g, 13 * g)], arm, low=n + "_rear_low", at=.5); paw(m, n + "_rear_low", (s * 18.6 * g, 9, 53), 15 * g, arm, claw, 4, 9, .28, 4)
    mirror(side); return h, j


def run(models, views, size=(620, 560)):
    os.makedirs(os.path.join(HERE, "models"), exist_ok=True)
    for name in [a for a in sys.argv[1:] if a in models] or ([] if len(sys.argv) > 1 else models):
        m = models[name](); bones, tex = m.finish(2048, .3); H = next(h for h in (128, 256, 512, 1024, 2048) if m.rows <= h); tex = V.K.small(tex.crop((0, 0, 2048, H)))
        v = views.get(name, ((32, 14), (0, 6))); im = Image.new("RGB", (size[0] * len(v), size[1]))
        for i, (y, p) in enumerate(v): im.paste(shot(bones, tex, y, p, size), (i * size[0], 0))
        im.save(os.path.join(HERE, "previews", "_%s.png" % name)); print(name, "cubes", sum(len(b["cubes"]) for b in bones), "tex", tex.size, *bounds(bones), flush=True)
        json.dump({"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry." + name, "texture_width": 2048, "texture_height": H}, "bones": bones}]}, open(os.path.join(HERE, "models", name + ".geo.json"), "w"), separators=(",", ":")); tex.save(os.path.join(HERE, "models", name + ".png"), optimize=True)


def gallery(names, out, cols=4, size=(620, 560), k=.6):
    """The first view of each on one sheet, to look over."""
    w, h = int(size[0] * k), int(size[1] * k); im = Image.new("RGB", (cols * w, h * math.ceil(len(names) / cols)))
    for i, n in enumerate(names): im.paste(Image.open(os.path.join(HERE, "previews", "_%s.png" % n)).crop((0, 0, *size)).resize((w, h), Image.LANCZOS), (i % cols * w, i // cols * h))
    im.save(os.path.join(HERE, "previews", out), quality=88)
