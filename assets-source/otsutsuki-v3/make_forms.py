"""The player forms of the other eight Ōtsutsuki (OTSUTSUKI_TASARIM_V3.md), in Kaguya's cube style: same bones and pivots
(assets-source/romance/make_heroine_cubes.py), a man's shoulders and narrower eyes. Looks from the Narutopedia pictures.
python make_forms.py [names...] [--install]"""
import json, math, os, sys
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "romance"))
import make_heroine_cubes as H  # noqa: E402
import preview_geo  # noqa: E402
from make_heroine_cubes import Model, body, limb, cap, bangs, side_locks, robe_legs, wide_sleeves, sleeves, pants, shoes, tipped_curtain, mix, shade, zpreview, RES  # noqa: E402

INK = (30, 26, 36)


# ------------------------------------------------------------------ the face: narrow eyes, one iris drawer per side
def paint_face(m, d, box, face):
    u, v, w, h = box
    sk, sks = m.pal["skin"], m.pal["skin_shadow"]
    line = m.pal["outline"]
    R = lambda x0, y0, x1, y1, c: d.rectangle([u + x0, v + y0, u + x1, v + y1], fill=c)
    E = lambda x0, y0, x1, y1, c: d.ellipse([u + x0, v + y0, u + x1, v + y1], fill=c)
    for y in range(12):
        R(0, y, w - 1, y, mix(sks, sk, y / 12))
    for x in range(6):
        for a in (x, w - 1 - x):
            R(a, 12, a, h - 1, mix(sks, sk, x / 6))
    for y in range(8):                                                             # the jaw narrows
        k = int((y + 1) * 1.1)
        R(0, h - 8 + y, k, h - 8 + y, sks)
        R(w - 1 - k, h - 8 + y, w - 1, h - 8 + y, sks)
    ey = 40
    for i, cx in enumerate((20, 59)):                                              # as seen: left, right
        o = -1 if i == 0 else 1
        d.polygon([(u + cx - o * 10, v + ey + 3), (u + cx - o * 6, v + ey - 4), (u + cx + o * 6, v + ey - 5), (u + cx + o * 11, v + ey - 2),
                   (u + cx + o * 7, v + ey + 5), (u + cx - o * 5, v + ey + 6)], fill=face.get("white", (250, 248, 250)))
        face["eyes"][i](R, E, cx, ey + 0)
        for t in range(18):                                                        # the lid over it, heavy
            x = cx - o * 10 + o * int(t * 21 / 17)
            y = ey - 4 - int(2 * math.sin(t / 17 * math.pi)) + (3 if t < 2 else 0)
            R(min(x, x + o), y - 1, max(x, x + o), y, line)
        if face.get("liner"):
            R(min(cx + o * 8, cx + o * 14), ey - 3, max(cx + o * 8, cx + o * 14), ey - 1, face["liner"])
            R(cx - 8, ey + 7, cx + 8, ey + 8, face["liner"])
        R(cx - 5, ey + 7, cx + 6, ey + 7, mix(line, sk, 0.55))
        b = face.get("brow", "line")
        if b == "dot":                                                             # the noble's two dots
            E(cx + (4 if i == 0 else -4) - 3, ey - 17, cx + (4 if i == 0 else -4) + 3, ey - 12, m.pal["eyebrows"])
        elif b == "short":
            for t in range(9):
                R(cx - o * 6 + o * t, ey - 11 - t // 4, cx - o * 6 + o * t, ey - 9 - t // 4, m.pal["eyebrows"])
        elif b == "line":
            for t in range(17):
                R(cx - o * 9 + o * t, ey - 10 - t // 4, cx - o * 9 + o * t, ey - 8 - t // 4, m.pal["eyebrows"])
    R(39, 47, 39, 53, mix(sks, sk, 0.4))
    R(38, 54, 41, 55, mix(sks, line, 0.3))
    R(33, 63, 46, 63, m.pal["mouth"])
    R(36, 65, 43, 65, mix(sks, sk, 0.3))
    for mark in face.get("marks", ()):
        mark(R, E)


H.paint_face = paint_face
_fill = H.fill


def fill(m, px, box, mat, *a):
    """Hair and horn are strings of small boxes: a dark outline round each would read as steps."""
    keep = m.pal["outline"]
    if mat.startswith(("hair", "horn")):
        m.pal["outline"] = mix(m.pal.get(mat.split("_")[0] + "_shadow", keep), m.pal[mat.split("_")[0]], 0.45)
    _fill(m, px, box, mat, *a)
    m.pal["outline"] = keep


H.fill = fill


def byakugan(tint=(226, 222, 238)):
    def f(R, E, cx, ey):
        E(cx - 5, ey - 5, cx + 5, ey + 5, mix(tint, (120, 110, 150), 0.45))
        E(cx - 4, ey - 4, cx + 4, ey + 4, tint)
        E(cx - 2, ey - 2, cx + 1, ey + 1, (255, 255, 255))
    return f


def rings(outer, inner, tomoe=False):
    def f(R, E, cx, ey):
        E(cx - 6, ey - 6, cx + 6, ey + 6, shade(outer, 0.5))
        E(cx - 5, ey - 5, cx + 5, ey + 5, outer)
        E(cx - 4, ey - 4, cx + 4, ey + 4, inner)
        E(cx - 3, ey - 3, cx + 3, ey + 3, outer)
        E(cx - 1, ey - 1, cx + 1, ey + 1, INK)
    return f


def tenseigan(R, E, cx, ey):
    E(cx - 6, ey - 6, cx + 6, ey + 6, (20, 80, 120))
    E(cx - 5, ey - 5, cx + 5, ey + 5, (70, 200, 235))
    for a in range(8):
        x, y = cx + 3.6 * math.cos(a * math.pi / 4), ey + 3.6 * math.sin(a * math.pi / 4)
        R(round(x), round(y), round(x), round(y), (225, 252, 255))
    E(cx - 2, ey - 2, cx + 2, ey + 2, (225, 252, 255))
    R(cx, ey, cx, ey, (20, 80, 120))


def kokugan(R, E, cx, ey):
    E(cx - 6, ey - 6, cx + 6, ey + 6, (18, 14, 14))
    for a in range(8):
        for r in (3, 5):
            R(round(cx + r * math.cos(a * math.pi / 4)), round(ey + r * math.sin(a * math.pi / 4)), round(cx + r * math.cos(a * math.pi / 4)), round(ey + r * math.sin(a * math.pi / 4)), (216, 168, 50))
    E(cx - 2, ey - 2, cx + 2, ey + 2, (240, 196, 70))
    R(cx, ey, cx, ey, INK)


def mangekyou(R, E, cx, ey):                                                       # Indra's: a red iris, three black blades round the pupil
    E(cx - 6, ey - 6, cx + 6, ey + 6, (60, 6, 12))
    E(cx - 5, ey - 5, cx + 5, ey + 5, (200, 24, 34))
    for a in range(3):
        for r in (2, 3, 4):
            t = a * 2 * math.pi / 3 - 1.2 + r * 0.25
            x, y = round(cx + r * math.cos(t)), round(ey + r * math.sin(t))
            R(x, y, x + (r < 4), y, INK)
    E(cx - 1, ey - 1, cx + 1, ey + 1, INK)


def dark_eye(c):
    def f(R, E, cx, ey):
        E(cx - 5, ey - 5, cx + 5, ey + 5, shade(c, 0.5))
        E(cx - 4, ey - 4, cx + 4, ey + 4, c)
        E(cx - 2, ey - 2, cx + 2, ey + 2, INK)
        R(cx - 3, ey - 3, cx - 2, ey - 2, (255, 255, 255))
    return f


# ------------------------------------------------------------------ painted decals on cube fronts
def magatama(d, cx, cy, r, c=INK):
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=c)
    d.pieslice([cx - r * 2.2, cy - r * 0.2, cx + r, cy + r * 2.6], 270, 360, fill=c)
    if r > 5:
        d.ellipse([cx - r * 0.35, cy - r * 0.35, cx + r * 0.35, cy + r * 0.35], fill=(236, 232, 238))


def decal(draw):
    """A cube tag: paints over the finished front face."""
    return lambda d, box: draw(d, *box)


def tama_row(n, color=INK):
    def f(d, u, v, w, h):
        for i in range(n):
            magatama(d, u + w * (i + 0.5) / n, v + h * 0.42, min(w / n, h) * 0.24, color)
    return decal(f)


def tama_col(n, color=INK):
    def f(d, u, v, w, h):
        for i in range(n):
            magatama(d, u + w * 0.5, v + h * (i + 0.42) / n, min(w, h / n) * 0.26, color)
    return decal(f)


# ------------------------------------------------------------------ a man's build and shared clothes
def man(pal, seed, fold=("robe",)):
    base = {"skin": "#F1ECF1", "skin_shadow": "#CFC4D2", "outline": "#3C3446", "mouth": "#8F7485", "eyebrows": "#A9A4C2", "eyes": "#E6E3F0", "under": "#22202A"}
    base.update(pal)
    m = Model(base, seed)
    m.fabric_fold = set(fold)
    body(m, {})
    m.cube("body", (-5.0, 20.6, -2.05), (5.0, 23.3, 2.05), "skin")                                      # shoulders
    m.cube("body", (-4.0, 15.0, -2.1), (4.0, 21.0, 2.0), "skin")
    return m


def coat(m, mat, bottom=10.6, top=23.7):
    m.cube("body", (-4.35, 17.0, -2.55), (4.35, top, 2.5), mat)
    m.cube("body", (-4.05, 12.6, -2.45), (4.05, 17.2, 2.4), mat)
    m.cube("body", (-4.35, bottom, -2.65), (4.35, 13.0, 2.6), mat)
    m.cube("body", (-5.2, 21.0, -2.25), (5.2, top + 0.15, 2.25), mat)


def lapels(m, mat, under):
    """The kimono's crossed collar: two slanting bands meeting at the obi, the dark suit showing between."""
    m.cube("body", (-1.7, 20.2, -2.75), (1.7, 24.3, -2.5), under)
    for s in (-1, 1):
        m.cube("body", (s * 1.6 - 0.75, 16.2, -3.0), (s * 1.6 + 0.75, 24.0, -2.55), mat, rot=(0, 0, -s * 13), pivot=(s * 1.6, 23.5, -2.8))


def tall_collar(m, mat, lining, h=26.8, open_=2.1, lean=12):
    """A high collar standing clear of the jaw, open in front: outside cloth, lining inside."""
    for s in (-1, 1):
        for k in range(4):                                                                            # from the throat round to the nape, taller behind
            z = -3.1 + k * 1.5
            top = h - 1.5 + min(k, 2) * 0.75
            x = s * (3.0 + (0.6, 1.2, 1.4, 1.1)[k])
            m.cube("body", (x - 0.3, 22.4, z), (x + 0.3, top, z + 1.6), mat, rot=(0, s * (26, 10, 0, -14)[k], -s * lean), pivot=(x, 22.8, z + 0.8))
            m.cube("body", (x - 0.3 - s * 0.42, 22.4, z + 0.1), (x + 0.3 - s * 0.42, top - 0.25, z + 1.5), lining, rot=(0, s * (26, 10, 0, -14)[k], -s * lean), pivot=(x, 22.8, z + 0.8))
    m.cube("body", (-4.0, 22.6, 2.5), (4.0, h, 3.1), mat, rot=(10, 0, 0), pivot=(0, 22.8, 2.8))
    m.cube("body", (-3.8, 22.6, 2.2), (3.8, h - 0.25, 2.55), lining, rot=(10, 0, 0), pivot=(0, 22.8, 2.8))


def neck_tama(m, y=21.7, n=6, mat="magatama", spread=3.2):
    """Magatama round the collar: painted on thin patches of the robe's own colour."""
    def paint(d, box):
        u, v, w, h = box
        d.rectangle([u, v, u + w - 1, v + h - 1], fill=m.pal["robe"])
        magatama(d, u + w * 0.52, v + h * 0.38, w * 0.27, m.pal[mat])
    for i in range(n):
        x = -spread + i * 2 * spread / (n - 1)
        yy = y - 1.7 * (1 - (x / spread) ** 2)
        m.cube("body", (x - 0.62, yy - 0.7, -3.16), (x + 0.62, yy + 0.7, -2.9), "robe", tag=paint)


def spikes(m, mat, rows, bone="hair"):
    """rows: (x, y, z, length, width, tilt_x, tilt_z): tufts drawn out to a point, seven thin steps each, a little flat."""
    n = 7
    for x, y, z, ln, w, rx, rz in rows:
        for k in range(n):
            f = (1 - k / n) ** 0.8
            hw = w * f / 2
            m.cube(bone, (x - hw, y + ln * k / n - 0.15, z - hw * 0.8), (x + hw, y + ln * (k + 1) / n + 0.1, z + hw * 0.8), mat, rot=(rx, 0, rz), pivot=(x, y, z), skip=("down",))


def horn(m, mat, pts, widths, bone="hair", steps=4):
    """A curved horn: a spline through the points, a small box along every step, tapering between the widths."""
    P = [pts[0]] + list(pts) + [pts[-1]]
    W = list(widths) + [widths[-1] * 0.45]
    line = []
    for i in range(len(pts) - 1):
        for k in range(steps):
            t = k / steps
            p = [0.5 * (2 * P[i + 1][a] + (P[i + 2][a] - P[i][a]) * t + (2 * P[i][a] - 5 * P[i + 1][a] + 4 * P[i + 2][a] - P[i + 3][a]) * t * t
                        + (3 * P[i + 1][a] - P[i][a] - 3 * P[i + 2][a] + P[i + 3][a]) * t ** 3) for a in range(3)]
            line.append((p, W[i] + (W[i + 1] - W[i]) * t))
    line.append((list(pts[-1]), W[-1]))
    for (a, w), (b, _) in zip(line, line[1:]):
        d = [b[i] - a[i] for i in range(3)]
        ln = math.sqrt(sum(q * q for q in d))
        rx, rz = math.degrees(math.atan2(-d[2], d[1])), math.degrees(math.asin(-d[0] / ln))
        m.cube(bone, (a[0] - w / 2, a[1] - 0.14, a[2] - w / 2), (a[0] + w / 2, a[1] + ln + 0.14, a[2] + w / 2), mat, rot=(rx, 0, rz), pivot=a)


def wrapped_locks(m, bottom=22.6, x=4.25):
    """Bandage-bound locks in front of the ears (the Sage's family)."""
    for s in (-1, 1):
        m.cube("hair", (s * x - 0.55, 27.6, -3.6), (s * x + 0.55, 31.5, -2.2), "hair")
        for i in range(4):
            y = 27.8 - i * 1.1
            m.cube("hair", (s * x - 0.6 + 0.04 * i, y - 1.0, -3.6), (s * x + 0.6 - 0.04 * i, y, -2.4), "band")
        m.cube("hair", (s * x - 0.45, bottom, -3.45), (s * x + 0.45, 23.5, -2.55), "hair")


# ------------------------------------------------------------------ the eight
def momoshiki():
    m = man({"hair": "#C9CFEA", "hair_shadow": "#8E95C4", "hair_highlight": "#F2F4FF", "robe": "#F4F2F4", "robe_shadow": "#B9B3C2",
             "gold": "#B9A364", "gold_shadow": "#7E6C3C", "grey": "#77727E", "horn": "#9C8E96", "horn_shadow": "#5F525E", "horn_highlight": "#C9BEC2",
             "glove": "#26232B", "veil": "#E5E8F6", "mouth": "#8A7F92"}, 21)
    coat(m, "robe")
    m.cube("body", (-2.7, 23.0, -2.7), (2.7, 25.3, 2.5), "robe")
    m.cube("body", (-2.85, 25.0, -2.8), (2.85, 25.4, 2.6), "gold")
    m.cube("body", (-0.18, 11.0, -2.82), (0.18, 25.0, -2.6), "grey")
    m.cube("body", (-4.45, 13.2, -2.75), (4.45, 14.6, 2.7), "gold")
    m.cube("body", (-2.6, 5.4, -3.15), (2.6, 13.4, -2.75), "robe", rot=(-5, 0, 0), pivot=(0, 13.4, -2.9))
    m.cube("body", (-2.6, 5.0, -3.17), (2.6, 5.6, -2.73), "gold", rot=(-5, 0, 0), pivot=(0, 13.4, -2.9))
    m.cube("body", (-4.0, 4.4, 2.7), (4.0, 13.4, 3.1), "robe", rot=(6, 0, 0), pivot=(0, 13.4, 2.9))
    wide_sleeves(m, "robe", 10.6, 1.5, cuff="gold")
    for side, name in ((-1, "right_arm"), (1, "left_arm")):
        for i in range(3):                                                                              # the gold bands on the shoulder
            limb(m, side, name, (-6.35, 18.9 + i * 1.3, -1.75), (-5.9, 19.5 + i * 1.3, 1.75), "gold")
    limb(m, 1, "left_arm", (-5.75, 9.8, -1.2), (-3.75, 12.0, 1.2), "glove")
    pants(m, "robe", 3.6, 0.7)
    for side, name in ((-1, "right_leg"), (1, "left_leg")):
        limb(m, side, name, (-3.5, 1.2, -1.85), (0.0, 4.0, 1.85), "grey")
        limb(m, side, name, (-3.5, 3.5, -1.95), (0.0, 4.0, 1.95), "gold")
    shoes(m, "glove", 1.3)
    cap(m, "hair", 33.1, 25.0, 25.5, 0.25)
    for s in (-1, 1):                                                                                   # the parted fringe, swept to the temples
        for k in range(5):
            m.cube("hair", (s * (0.55 + k * 0.78) - 0.6, 31.6 - k * 0.78, -4.45 - 0.02 * k), (s * (0.55 + k * 0.78) + 0.6, 33.0, -3.9), "hair", rot=(0, 0, s * (10 + k * 3)), pivot=(s * (0.4 + k * 0.7), 33.0, -4.2))
    for i in range(5):
        x = 0.4 if i % 2 else -0.4
        m.cube("hair", (x - 0.42, 33.2, -4.3 + i * 1.5), (x + 0.42, 33.72, -2.8 + i * 1.5), "hair_shadow", rot=(0, 28 if i % 2 else -28, 0))
    tipped_curtain(m, "hair", 8.6, 3.9, 2.7, 4.5, 7)
    side_locks(m, "hair", 21.0, x=4.05, w=0.9, z0=-3.6, z1=-2.1)
    for s in (-1, 1):                                                                                   # flat bull horns, out then down in front
        horn(m, "horn", [(s * 2.6, 32.4, -0.4), (s * 4.6, 34.3, -0.8), (s * 6.7, 34.4, -1.7), (s * 7.5, 32.4, -2.5), (s * 7.1, 30.8, -3.1)], (2.0, 2.1, 1.7, 1.0))
        horn(m, "horn", [(s * 3.0, 32.6, 1.0), (s * 5.0, 34.0, 1.0), (s * 6.4, 33.8, 0.2)], (1.7, 1.3))
    return m, {"eyes": (byakugan(), byakugan()), "brow": "dot"}


def isshiki():
    m = man({"hair": "#BCC4E4", "hair_shadow": "#8088B4", "hair_highlight": "#E9EDFF", "robe": "#F2EFF1", "robe_shadow": "#B7AFBC", "lining": "#7C2238",
             "lining_shadow": "#4A1024", "lining_highlight": "#A63A52", "pants": "#25222B", "horn": "#E4DACB", "horn_shadow": "#A09280", "skin": "#EFE6EA", "skin_shadow": "#CBBAC4"}, 22, ("robe", "pants"))
    # bare chest with the tattoo, the long open tailcoat
    m.cube("body", (-3.4, 13.0, -2.35), (3.4, 23.0, -2.0), "skin", tag=decal(lambda d, u, v, w, h: (
        d.rectangle([u + w * .5 - 9, v + 10, u + w * .5 + 9, v + 20], fill=INK), d.rectangle([u + w * .5 - 14, v + 12, u + w * .5 + 14, v + 18], fill=INK),
        [magatama(d, u + w * .5, v + 34 + i * 13, 4) for i in range(5)],
        d.line([u + w * .5 - 24, v + 46, u + w * .5 - 8, v + 50], fill=m.pal["skin_shadow"], width=2), d.line([u + w * .5 + 24, v + 46, u + w * .5 + 8, v + 50], fill=m.pal["skin_shadow"], width=2))))
    for s in (-1, 1):
        m.cube("body", (min(s * 2.0, s * 4.4), 11.0, -2.65), (max(s * 2.0, s * 4.4), 23.5, -2.3), "robe")
        m.cube("body", (s * 2.0 - 0.3, 11.0, -2.8), (s * 2.0 + 0.3, 23.0, -2.35), "lining")
        m.cube("body", (min(s * 3.9, s * 4.5), 11.0, -2.5), (max(s * 3.9, s * 4.5), 23.5, 2.5), "robe")
        for i in range(3):                                                                              # the coat's skirt, open in front
            m.cube("body", (min(s * 1.9, s * (4.6 + i * .35)), 2.4 + (2 - i) * 3, -2.75 - i * .2), (max(s * 1.9, s * (4.6 + i * .35)), 11.4 - i * 3, -2.4 - i * .2), "robe")
        m.cube("body", (min(s * 4.3, s * 5.0), 2.4, -2.9), (max(s * 4.3, s * 5.0), 11.4, 2.9), "robe")
        m.cube("body", (min(s * 0.15, s * 4.9), 1.6, 2.5), (max(s * 0.15, s * 4.9), 11.4, 3.0), "robe")
        # the great folded collar: tall at the back of the neck, falling over the shoulders
        m.cube("body", (min(s * 1.9, s * 5.9), 21.0, -3.3), (max(s * 1.9, s * 5.9), 24.4, -2.6), "lining", rot=(0, 0, s * 20), pivot=(s * 2.0, 22.0, -3))
        m.cube("body", (min(s * 2.9, s * 6.6), 23.2, -2.9), (max(s * 2.9, s * 6.6), 24.3, 3.0), "lining", rot=(0, 0, s * -10), pivot=(s * 3.0, 23.5, 0))
        m.cube("body", (min(s * 2.9, s * 3.6), 23.0, -2.6), (max(s * 2.9, s * 3.6), 27.2, 2.8), "lining", rot=(0, 0, -s * 20), pivot=(s * 3.0, 23.0, 0))
    m.cube("body", (-4.4, 11.0, 2.2), (4.4, 23.6, 2.65), "robe", tag=None)
    for s in (-1, 1):                                                                                   # the collar's sides, standing off the neck
        m.cube("body", (s * 4.6 - 0.35, 22.8, -2.4), (s * 4.6 + 0.35, 27.0, 3.0), "lining", rot=(0, 0, -s * 14), pivot=(s * 4.4, 22.8, 0))
        m.cube("body", (s * 5.1 - 0.2, 22.8, -2.3), (s * 5.1 + 0.2, 26.4, 3.1), "robe", rot=(0, 0, -s * 14), pivot=(s * 4.4, 22.8, 0))
    m.cube("body", (-4.2, 23.0, 2.7), (4.2, 27.6, 3.3), "lining", rot=(-14, 0, 0), pivot=(0, 23, 2.8))
    m.cube("body", (-5.2, 21.0, -2.25), (5.2, 23.8, 2.3), "robe")
    m.cube("body", (-1.9, 21.0, -2.5), (1.9, 23.9, -2.1), "skin")
    sleeves(m, "robe", 11.0, 0.35, cuff="lining")
    for side, name in ((-1, "right_arm"), (1, "left_arm")):
        limb(m, side, name, (-6.45, 12.5, -0.6), (-6.2, 22.0, 0.6), "robe")
        for i in range(5):
            limb(m, side, name, (-6.6, 13.0 + i * 1.8, -0.45), (-6.4, 13.9 + i * 1.8, 0.45), "lining")
    m.cube("body", (-4.0, 11.2, -2.3), (4.0, 14.0, 2.2), "pants")
    pants(m, "pants", 0.9, 0.6)
    # cropped hair with the zigzag parting, a goatee, the crown of horn
    m.cube("hair", (-4.2, 31.4, -4.1), (4.2, 33.0, 3.95), "hair")
    m.cube("hair", (-4.2, 26.6, 2.9), (4.2, 32.4, 4.05), "hair")
    m.pair("hair", "hair", (-4.25, 28.6, -1.6), (-3.9, 32.2, 3.7), "hair")
    m.cube("hair", (-3.6, 32.8, -3.6), (3.6, 33.6, 3.2), "hair")
    for i in range(4):
        m.cube("hair", (-3.0 + i * 1.3, 33.5, -3.4 + (i % 2) * 1.6), (-1.6 + i * 1.3, 33.75, -1.6 + (i % 2) * 1.6), "hair_shadow")
        m.cube("hair", (-3.0 + i * 1.3, 33.5, 0.2 + (i % 2) * 1.6), (-1.6 + i * 1.3, 33.75, 1.9 + (i % 2) * 1.6), "hair_shadow")
    m.cube("head", (-0.75, 24.0, -4.3), (0.75, 25.3, -3.7), "hair")
    m.cube("head", (-0.42, 23.3, -4.25), (0.42, 24.2, -3.75), "hair")
    band = [(2.2, 30.2, -4.5), (3.8, 31.2, -4.0), (4.9, 31.7, -1.4), (4.7, 31.8, 2.0), (2.4, 31.9, 4.6), (-2.0, 31.9, 4.7), (-4.8, 31.7, 2.0), (-5.0, 31.5, -1.6)]
    horn(m, "horn", band, (0.9, 1.3, 1.6, 1.7, 1.7, 1.8, 1.9))
    horn(m, "horn", [(-5.0, 31.5, -1.2), (-6.2, 31.8, -3.0), (-8.4, 33.0, -3.8), (-10.4, 35.2, -3.6)], (2.0, 1.7, 1.1))
    return m, {"eyes": (byakugan(), kokugan), "brow": "short"}


def urashiki():
    m = man({"hair": "#B7C6E2", "hair_shadow": "#7788B0", "hair_highlight": "#E6EFFF", "robe": "#EFEEF2", "robe_shadow": "#B3AEC0", "apron": "#DAD5E0",
             "apron_shadow": "#9E95AA", "sash": "#6E5F7E", "trim": "#4D4460", "horn": "#8B7466", "horn_shadow": "#54423A", "horn_highlight": "#B7A190"}, 23, ("robe", "apron"))
    coat(m, "robe")
    m.cube("body", (-3.0, 23.0, -2.8), (3.0, 25.6, 2.6), "robe")
    m.cube("body", (-0.15, 14.0, -2.8), (0.15, 25.4, -2.6), "trim")
    m.cube("body", (-4.55, 13.0, -2.85), (4.55, 14.9, 2.8), "sash")
    m.cube("body", (-1.2, 12.6, -3.2), (1.2, 15.2, -2.8), "trim")
    for i, x in enumerate((-3.0, 0, 3.0)):                                                              # the sectioned apron
        m.cube("body", (x - 1.4, 4.6 + abs(x) * .3, -3.3), (x + 1.4, 13.4, -2.9), "apron", rot=(-4, 0, 0), pivot=(0, 13.4, -3))
        m.cube("body", (x - 1.4, 4.4 + abs(x) * .3, -3.35), (x + 1.4, 5.1 + abs(x) * .3, -2.88), "trim", rot=(-4, 0, 0), pivot=(0, 13.4, -3))
        m.cube("body", (x - 1.4, 4.6 + abs(x) * .3, 2.8), (x + 1.4, 13.4, 3.2), "apron", rot=(4, 0, 0), pivot=(0, 13.4, 3))
    wide_sleeves(m, "robe", 9.8, 1.0, cuff="trim")
    pants(m, "robe", 2.4, 0.4)
    shoes(m, "trim", 2.6)
    cap(m, "hair", 33.0, 25.4, 26.4)
    spikes(m, "hair", [(-2.8, 32.4, -2.6, 3.2, 2.6, -14, 24), (0, 32.8, -2.8, 3.6, 2.8, -18, 3), (2.8, 32.4, -2.6, 3.2, 2.6, -14, -24),
                       (-3.4, 32.2, 0.4, 3.2, 2.6, 4, 40), (3.4, 32.2, 0.4, 3.2, 2.6, 4, -40), (-1.2, 33.0, 0.2, 3.4, 2.8, 8, 10), (1.6, 33.0, 0.6, 3.2, 2.8, 12, -12),
                       (0, 32.4, 2.6, 3.2, 2.8, 40, 0), (-4.0, 27.4, -1.4, 2.6, 1.7, 0, 152), (4.0, 27.4, -1.4, 2.6, 1.7, 0, -152)])
    for i, (y, z, w) in enumerate(((28.8, 4.6, 2.2), (26.0, 5.4, 2.0), (23.0, 5.7, 1.6), (20.4, 5.7, 1.0))):    # the tail
        m.cube("hair", (-w / 2, y - 1.6, z - w / 2), (w / 2, y + 1.7, z + w / 2), "hair")
    for s in (-1, 1):                                                                                   # horns from behind, round to the forehead, a gap between
        horn(m, "horn", [(s * 3.2, 31.0, 4.0), (s * 5.1, 31.2, 1.6), (s * 5.3, 31.0, -1.6), (s * 4.2, 31.0, -4.2), (s * 1.0, 31.1, -5.2)], (1.8, 2.0, 2.1, 2.0))
        m.cube("hair", (min(s * .5, s * 4.6), 30.2, -5.3), (max(s * .5, s * 4.6), 32.2, -4.4), "horn")
        m.cube("hair", (min(s * 4.0, s * 5.5), 28.6, -4.6), (max(s * 4.0, s * 5.5), 31.6, -2.4), "horn")
        for k in range(3):
            m.cube("hair", (min(s * (1.2 + k * 1.1), s * (1.45 + k * 1.1)), 30.15, -5.4), (max(s * (1.2 + k * 1.1), s * (1.45 + k * 1.1)), 32.25, -5.2), "horn_shadow")
    return m, {"eyes": (byakugan(), byakugan()), "brow": "short", "marks": (lambda R, E: (R(30, 61, 32, 62, (143, 116, 133)), R(47, 61, 49, 62, (143, 116, 133))),)}


def toneri():
    m = man({"skin": "#EDEAF0", "skin_shadow": "#C4BFD0", "hair": "#EEF0F6", "hair_shadow": "#A9AEC4", "hair_highlight": "#FFFFFF", "robe": "#F3F2EF", "robe_shadow": "#B7B4B8",
             "obi": "#24222B", "sash": "#A9BE98", "sash_shadow": "#6E8562", "sash_highlight": "#CBDCBB", "lining": "#3E5A50", "gold": "#D8B24C", "magatama": "#2C2A34", "eyebrows": "#B5B8CA"}, 24, ("robe", "sash"))
    coat(m, "robe")
    m.cube("body", (-2.2, 20.4, -2.8), (2.2, 24.0, -2.5), "skin", tag=tama_row(4))
    lapels(m, "robe", "skin")
    neck_tama(m, 22.6, 6, spread=2.6)
    tall_collar(m, "robe", "lining", 27.2, 2.6, 16)
    m.cube("body", (-4.55, 12.8, -2.8), (4.55, 15.6, 2.75), "obi")
    robe_legs(m, "robe", 2.0, 0.5)
    m.cube("body", (-0.75, 13.0, -3.45), (0.75, 26.4, -3.0), "sash", rot=(0, 0, 33), pivot=(0, 18.8, -3.2))   # the sash from the right shoulder to the hip
    m.cube("body", (-0.75, 13.0, 2.75), (0.75, 26.4, 3.1), "sash", rot=(0, 0, 33), pivot=(0, 18.8, 3))
    m.cube("body", (-5.6, 23.0, -3.1), (-3.0, 24.6, 3.1), "sash", rot=(0, 0, 8), pivot=(-4.4, 23.6, 0))
    for a, ln in ((55, 3.6), (20, 3.4), (100, 2.8)):                                                    # its knot and loose ends
        m.cube("body", (-5.6, 24.2, -1.0), (-4.6, 24.2 + ln, 0.6), "sash", rot=(0, 0, a), pivot=(-5.1, 24.4, 0))
    m.cube("body", (-1.6, 17.4, 2.55), (1.6, 20.6, 2.9), "gold")
    wide_sleeves(m, "robe", 11.2, 1.1, cuff="lining")
    for side, name in ((-1, "right_arm"), (1, "left_arm")):
        limb(m, side, name, (-5.75, 10.7, -1.2), (-3.72, 12.6, 1.2), "obi")
    shoes(m, "obi", 2.4)
    cap(m, "hair", 33.1, 25.0, 25.8, 0.4)
    bangs(m, "hair", [(-3.6, 1.3, 28.4, 8), (-2.5, 1.4, 30.0, 14), (-1.2, 1.4, 29.6, 10), (0.2, 1.3, 29.2, 6), (1.5, 1.4, 30.0, -10), (2.7, 1.4, 29.8, -12), (3.8, 1.2, 28.2, -8)])
    side_locks(m, "hair", 25.4, x=4.2, w=1.3, z0=-3.8, z1=-1.4)
    spikes(m, "hair", [(-4.2, 28.6, -1.4, 3.0, 2.0, 0, 128), (4.2, 28.6, -1.4, 3.0, 2.0, 0, -128), (-4.3, 30.6, 0.6, 2.8, 2.2, 0, 100), (4.3, 30.6, 0.6, 2.8, 2.2, 0, -100),
                       (-2.4, 33.0, -0.4, 2.2, 2.6, -4, 38), (2.2, 33.0, 0.2, 2.2, 2.6, 6, -34), (0, 33.2, -1.0, 2.0, 2.6, -20, 6),
                       (-3.0, 26.6, 3.8, 2.8, 2.2, 150, 22), (0, 26.2, 4.0, 3.0, 2.4, 152, 0), (3.0, 26.6, 3.8, 2.8, 2.2, 150, -22), (0, 31.6, 3.8, 2.6, 2.6, 80, 0)])
    return m, {"eyes": (tenseigan, tenseigan), "brow": "line"}


def sage_kimono(m, under="under", obi="obi"):
    """The Sage's family dress: a pale kimono, six magatama round the open collar, a dark suit under it."""
    coat(m, "robe")
    lapels(m, "robe", under)
    neck_tama(m, 22.0, 6)
    m.cube("body", (-4.55, 12.9, -2.8), (4.55, 15.0, 2.75), obi)
    robe_legs(m, "robe", 1.0, 0.5)


def hagoromo():
    m = man({"skin": "#D9CCC6", "skin_shadow": "#A89892", "hair": "#B8A48E", "hair_shadow": "#7E6B5A", "hair_highlight": "#DDCDB9", "robe": "#F1EEEA", "robe_shadow": "#B4ACAE",
             "obi": "#2A2630", "magatama": "#1E1A22", "band": "#EEE8DC", "horn": "#D9CCC6", "horn_shadow": "#A89892", "mouth": "#7A5F5C", "eyebrows": "#9A8672"}, 25)
    sage_kimono(m)
    tall_collar(m, "robe", "obi", 27.0, 2.8, 18)
    m.cube("body", (-3.0, 15.6, 2.55), (3.0, 21.6, 2.75), "robe")
    back = m.by["body"]["cubes"][-1]                                                                    # the Rinnegan and nine magatama on his back
    m.back_rinnegan = back["uv"]["south"]["uv"] + back["uv"]["south"]["uv_size"]
    wide_sleeves(m, "robe", 9.6, 1.4, cuff="obi")
    shoes(m, "obi", 1.4)
    cap(m, "hair", 33.0, 25.0, 26.0, 0.4)
    spikes(m, "hair", [(-4.2, 31.0, 0.2, 4.6, 2.6, 0, 62), (4.2, 31.0, 0.2, 4.6, 2.6, 0, -62), (-4.4, 28.6, 1.2, 4.6, 2.6, 6, 92), (4.4, 28.6, 1.2, 4.6, 2.6, 6, -92),
                       (-4.0, 26.2, 2.0, 4.2, 2.4, 12, 122), (4.0, 26.2, 2.0, 4.2, 2.4, 12, -122), (-2.0, 32.8, 0.0, 3.8, 3.0, 0, 26), (2.0, 32.8, 0.0, 3.8, 3.0, 0, -26),
                       (0, 32.8, 1.0, 4.0, 3.2, 14, 0), (0, 30.4, 4.0, 4.0, 3.0, 74, 0), (-2.4, 26.4, 4.0, 4.0, 2.6, 140, 18), (2.4, 26.4, 4.0, 4.0, 2.6, 140, -18), (0, 26.0, 4.2, 4.6, 2.8, 146, 0)])
    bangs(m, "hair", [(-3.2, 1.5, 29.8, 8), (3.2, 1.5, 29.8, -8)])
    for s in (-1, 1):
        horn(m, "horn", [(s * 2.3, 32.0, -3.0), (s * 2.7, 34.4, -3.2), (s * 3.0, 36.6, -2.8)], (1.5, 0.95))
    m.cube("hair", (3.8, 26.4, -3.5), (4.8, 31.0, -2.4), "hair")                                         # the braid before the left ear, bound
    for i in range(3):
        m.cube("hair", (3.75, 25.2 - i * 1.2, -3.55), (4.85, 26.2 - i * 1.2, -2.35), "band")
    m.cube("hair", (3.95, 20.8, -3.4), (4.65, 22.9, -2.5), "hair")
    for i in range(5):                                                                                  # the goatee down the chest
        m.cube("head", (-0.72 + i * .12, 23.4 - i * 1.6, -4.35), (0.72 - i * .12, 25.2 - i * 1.6, -3.7), "hair")

    def wrinkles(R, E):
        c = mix(m.pal["skin_shadow"], (90, 70, 70), 0.25)
        for x, o in ((12, 1), (67, -1)):
            for i in range(3):
                for t in range(7):
                    R(x + o * t, 50 + i * 4 + t // 3, x + o * t, 50 + i * 4 + t // 3, c)
        for x, o in ((31, -1), (48, 1)):
            for t in range(9):
                R(x + o * (t // 3), 55 + t, x + o * (t // 3), 55 + t, c)
        E(34, 14, 45, 25, (150, 20, 26))
        E(35, 15, 44, 24, (206, 40, 40))
        E(37, 17, 42, 22, (150, 20, 26))
        E(38, 18, 41, 21, (206, 40, 40))
    return m, {"eyes": (rings((176, 158, 212), (112, 92, 160)),) * 2, "brow": "line", "white": (176, 158, 212), "marks": (wrinkles,)}


def hamura():
    m = man({"skin": "#E9E6EE", "skin_shadow": "#BDB7CC", "hair": "#C6DAEE", "hair_shadow": "#7F9BC0", "hair_highlight": "#F2FAFF", "robe": "#EEF2F8", "robe_shadow": "#A9B4CC",
             "lining": "#2F5552", "lining_shadow": "#1B3533", "obi": "#28303E", "magatama": "#1E2430", "horn": "#DDE2EC", "horn_shadow": "#98A2B8", "steel": "#39404E", "gold": "#C8AE62", "eyebrows": "#D6D2DF"}, 26)
    coat(m, "robe")
    lapels(m, "robe", "lining")
    neck_tama(m, 21.6, 6, spread=3.5)
    tall_collar(m, "robe", "lining", 27.4, 2.7, 17)
    m.cube("body", (-4.55, 12.9, -2.8), (4.55, 14.8, 2.75), "obi")
    robe_legs(m, "robe", 1.0, 0.6)
    wide_sleeves(m, "robe", 9.8, 1.3, cuff="lining")
    shoes(m, "obi", 1.4)
    m.cube("body", (4.7, 13.0, -6.0), (5.4, 14.0, 7.0), "steel", rot=(18, 0, 0), pivot=(5, 13.5, 0))        # the sword at his left hip
    m.cube("body", (4.4, 12.7, -6.5), (5.7, 14.3, -6.0), "gold", rot=(18, 0, 0), pivot=(5, 13.5, 0))
    m.cube("body", (4.75, 13.1, -9.6), (5.35, 13.9, -6.5), "robe", rot=(18, 0, 0), pivot=(5, 13.5, 0))
    cap(m, "hair", 33.0, 25.0, 25.4, 0.3)
    bangs(m, "hair", [(-3.7, 1.1, 27.4, 4), (-2.6, 1.4, 30.3, 10), (-1.2, 1.5, 30.0, 14), (0.3, 1.5, 30.2, 16), (1.9, 1.5, 30.6, -14), (3.0, 1.3, 30.4, -12), (3.8, 1.0, 27.6, -4)])
    tipped_curtain(m, "hair", 11.4, 4.6, 2.7, 4.6, 8)
    side_locks(m, "hair", 21.6, x=4.15, w=1.2, z0=-3.9, z1=-2.1)
    m.pair("hair", "hair", (-4.8, 17.0, -1.9), (-3.8, 30.0, 1.2), "hair")
    for s in (-1, 1):
        horn(m, "horn", [(s * 2.6, 32.4, -2.4), (s * 3.3, 34.2, -2.6), (s * 3.5, 36.0, -2.2)], (1.2, 0.75))
    return m, {"eyes": (byakugan(), byakugan()), "brow": None}


def brothers_hair(m):
    wrapped_locks(m)


def indra():
    m = man({"skin": "#F0CDB6", "skin_shadow": "#C79A84", "hair": "#6B4B3A", "hair_shadow": "#3E281F", "hair_highlight": "#96705A", "robe": "#EFE8DC", "robe_shadow": "#B3A79A",
             "obi": "#3A2C48", "magatama": "#1E1A22", "band": "#F2EEE4", "mouth": "#A9685C", "eyebrows": "#4A3128", "outline": "#2E1F24"}, 27)
    sage_kimono(m)
    tall_collar(m, "robe", "robe", 26.2, 2.9, 24)
    m.cube("body", (-4.7, 12.2, -2.95), (4.7, 12.9, 2.9), "magatama")
    sleeves(m, "under", 11.0, 0.05)
    wide_sleeves(m, "robe", 11.0, 1.0)
    shoes(m, "under", 2.6)
    cap(m, "hair", 33.2, 25.0, 25.8, 0.4)
    bangs(m, "hair", [(-3.6, 1.3, 29.0, 8), (-2.4, 1.4, 30.3, 14), (-1.2, 1.3, 30.0, 12), (0.2, 1.1, 27.9, 5), (1.4, 1.3, 30.2, -12), (2.6, 1.4, 30.3, -14), (3.7, 1.3, 29.0, -8)])
    spikes(m, "hair", [(-4.3, 31.0, -1.2, 4.4, 2.6, -6, 66), (4.3, 31.0, -1.2, 4.4, 2.6, -6, -66), (-4.4, 28.8, 0.4, 3.8, 2.4, 0, 98), (4.4, 28.8, 0.4, 3.8, 2.4, 0, -98),
                       (-2.4, 33.0, -1.0, 3.6, 2.8, -12, 36), (2.4, 33.0, -1.0, 3.6, 2.8, -12, -30), (0.4, 33.0, -1.6, 3.2, 2.8, -26, 6), (0, 32.4, 2.4, 3.8, 3.0, 40, 0), (0, 30.0, 3.8, 3.4, 2.8, 86, 0)])
    tipped_curtain(m, "hair", 13.6, 3.8, 2.7, 4.4, 6)
    wrapped_locks(m)
    return m, {"eyes": (mangekyou, mangekyou), "brow": "short", "liner": (92, 112, 178)}


def asura():
    m = man({"skin": "#EBC3A6", "skin_shadow": "#BE8D74", "hair": "#7A5A45", "hair_shadow": "#483022", "hair_highlight": "#A58268", "robe": "#F4F2EE", "robe_shadow": "#B5AFB0",
             "obi": "#3B2C2A", "magatama": "#1E1A22", "band": "#E6EBF2", "band_shadow": "#A2ACBE", "mouth": "#9C5C4E", "eyebrows": "#4E3527", "outline": "#2E1F20"}, 28)
    sage_kimono(m)
    tall_collar(m, "robe", "robe", 26.2, 2.9, 24)
    sleeves(m, "under", 11.0, 0.05)
    wide_sleeves(m, "robe", 12.4, 0.8)
    pants(m, "under", 1.8, 0.2)
    shoes(m, "obi", 2.6)
    cap(m, "hair", 32.9, 25.6, 26.6, 0.25)
    spikes(m, "hair", [(x, 32.2, z, 3.2 + (i % 2) * .7, 2.1, z * 7, -x * 8) for i, (x, z) in enumerate(
        [(-3.2, -2.8), (-1.6, -3.2), (0, -3.0), (1.6, -3.2), (3.2, -2.8), (-3.6, -0.6), (-1.4, -0.8), (1.0, -0.6), (3.5, -0.8), (-3.0, 1.6), (-0.4, 1.8), (2.4, 1.6), (-1.6, 3.2), (1.4, 3.2)])])
    tipped_curtain(m, "hair", 21.6, 3.4, 2.7, 4.0, 5)
    m.cube("hair", (-4.6, 29.9, -4.75), (4.6, 32.3, 4.4), "band")
    m.cube("hair", (-4.7, 30.9, -4.85), (4.7, 31.1, 4.5), "band_shadow")
    m.cube("hair", (-1.0, 29.0, 4.3), (0.0, 31.6, 4.9), "band", rot=(10, 0, 18), pivot=(0, 31.2, 4.5))
    m.cube("hair", (0.0, 28.4, 4.3), (1.0, 31.6, 4.9), "band", rot=(10, 0, -14), pivot=(0, 31.2, 4.5))
    wrapped_locks(m)
    return m, {"eyes": (dark_eye((104, 78, 58)),) * 2, "brow": "line"}


CHARS = {f.__name__: f for f in (momoshiki, isshiki, urashiki, toneri, hagoromo, hamura, indra, asura)}


def back_eye(m, tex):
    """Hagoromo's back: the great Rinnegan over nine magatama."""
    u, v, w, h = m.back_rinnegan
    d = ImageDraw.Draw(tex)
    cx, cy, r = u + w / 2, v + h * 0.30, h * 0.27
    for i, k in enumerate((1, .76, .52, .28)):
        d.ellipse([cx - r * k, cy - r * k, cx + r * k, cy + r * k], outline=INK, width=2, fill=None if i < 3 else INK)
    for row in range(3):
        for c in range(3):
            magatama(d, cx + (c - 1) * w * 0.2, v + h * (0.68 + row * 0.115), 1.8)


def main():
    names = [a for a in sys.argv[1:] if not a.startswith("--")] or list(CHARS)
    out = os.path.join(HERE, "cubes")
    tiles = []
    for name in names:
        m, face = CHARS[name]()
        tex = H.build_texture(m, face)
        if hasattr(m, "back_rinnegan"):
            back_eye(m, tex)
        H.scale_head(m)
        preview_geo.game(m.bones)
        geo = {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry.unknown", "texture_width": H.ATLAS,
               "texture_height": H.ATLAS, "visible_bounds_width": 4, "visible_bounds_height": 4, "visible_bounds_offset": [0, 1.25, 0]}, "bones": m.bones}]}
        g = geo["minecraft:geometry"][0]
        json.dump(geo, open(os.path.join(out, name + ".geo.json"), "w"), indent=1)
        tex.save(os.path.join(out, name + ".png"))
        sheet = zpreview.sheet(g, tex, 16, (0, 35, 90, 180)).crop((0, 16 * 64 - 16 * 40, 16 * 44 * 4, 16 * 64))
        sheet.save(os.path.join(out, name + "_sheet.png"))
        sc = 40
        im = zpreview.render(g, tex, 20, sc, (int(sc * 24), int(sc * 42)), bg=(46, 48, 58))
        base = im.height - 20
        im.crop((0, int(base - 39 * sc), im.width, int(base - 20 * sc))).save(os.path.join(out, name + "_face.png"))
        tiles.append((name, sheet))
        if "--install" in sys.argv:
            json.dump(geo, open(os.path.join(RES, "geo", "entity", name + "_form.geo.json"), "w"), separators=(",", ":"))
            tex.save(os.path.join(RES, "textures", "entity", name + "_form.png"))
        print(name, "cubes", sum(len(b["cubes"]) for b in m.bones), "atlas rows", m.cur[1] + m.cur[2])
    w, h = tiles[0][1].size
    k = 0.5
    allim = Image.new("RGB", (int(w * k) * 2, int(h * k) * ((len(tiles) + 1) // 2)))
    for i, (n, s) in enumerate(tiles):
        allim.paste(s.resize((int(w * k), int(h * k))).convert("RGB"), ((i % 2) * int(w * k), (i // 2) * int(h * k)))
    allim.save(os.path.join(out, "_all.png"))


if __name__ == "__main__":
    main()
