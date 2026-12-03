"""The nine tailed beasts and the Ten-Tails, redesigned: models, textures and animations (with two attacks each).

    python assets-source/bijuu-redesign/bijuu_gen.py        (from the project root)

Editable source. Keeps the bone names the game uses (root, body, head, the four legs, tails, wings, appendages)
and each beast's size in the world (its hitbox height). The old models are kept in assets-source/bijuu-redesign/old.
The .geo.json files open in Blockbench (Bedrock entity).
"""
import math, os, shutil, sys
import numpy as np
sys.path.insert(0, 'assets-source/armor'); sys.path.insert(0, 'assets-source/summons')
import armor_engine as E
from armor_engine import col, shade, mix, mat, decal, rect, px, hline, vline, border, write_json, write_png
from summon_gen import Beast, eye
sys.path.insert(0, 'assets-source/bijuu-redesign')
import render_geo as RG

MOD = 'naruto_shinobi_nations'
RES = 'src/main/resources/assets/' + MOD
SRC = 'assets-source/bijuu-redesign'
WHITE, BLACK = col('f4f1e8'), col('1a1a1e')
# hitbox height in blocks and the renderer's scale, from BijuuEntity / BijuuType
SIZE = {'shukaku': (17.25, 1.0), 'matatabi': (7.875, 1.0), 'isobu': (8.25, 1.0), 'son_goku': (15.75, 1.0), 'kokuo': (12.0, 1.5),
        'saiken': (15.0, 1.0), 'chomei': (12.75, 0.5), 'gyuki': (15.0, 1.0), 'kurama': (12.0, 1.5), 'juubi': (44.0, 3.0)}


def fur(c, belly=None, stripes=None, spots=None, marks=None, grad=0.16):
    c = col(c) if isinstance(c, str) else c
    def post(face, img):
        h, w = img.shape[:2]
        if spots:
            for y in range(h):
                for x in range(w):
                    if E._noise(x // 2, y // 2, 33) > 0.84: px(img, x, y, spots)
        if stripes and face != 'down':
            for i in range(0, w + h, 7):
                for t in range(3):
                    for y in range(h):
                        x = i + t - y // 2
                        if 0 <= x < w: px(img, x, y, stripes)
        if marks and face in ('north', 'east', 'west', 'up'):
            for n, y in enumerate(range(3, h - 1, 7)):   # curse-mark bands: broken lines, offset row by row
                for x in range(1 + (n % 2) * 4, w - 1, 9): rect(img, x, y, min(w - 1, x + 6), y + 1, marks)
    return mat(c, grad=grad, post=post, faces={'down': belly} if belly else None)


class Bijuu(Beast):
    def __init__(self, key, biped=False):
        bones = {'root': (None, (0, 0, 0), None), 'body': ('root', (0, 20, 0), None), 'head': ('body', (0, 26, -10), None),
                 'jaw': ('head', (0, 24, -12), None), 'left_front_leg': ('root', (6, 18, -8), None), 'right_front_leg': ('root', (-6, 18, -8), None),
                 'left_rear_leg': ('root', (6, 14, 8), None), 'right_rear_leg': ('root', (-6, 14, 8), None), 'tails': ('body', (0, 18, 12), None),
                 'left_wing': ('body', (4, 26, 0), None), 'right_wing': ('body', (-4, 26, 0), None), 'appendages': ('head', (0, 30, -10), None)}
        super().__init__(key, bones)
        self.biped = biped
        self.tails = 0

    def pivot(self, bone, piv, rot=None):
        parent = self.bones[bone][0]
        self.bones[bone] = (parent, piv, rot)

    def sym(self, bone, o, s, m, rot=None, piv=None):
        """A cube on the right (-x) and its mirror on the left; bone names swap right_/left_."""
        self.cube(bone, o, s, m, 0.0, rot, piv)
        other = bone.replace('right_', 'left_') if 'right_' in bone else bone
        self.cube(other, (-(o[0] + s[0]), o[1], o[2]), s, m, 0.0,
                  None if rot is None else (rot[0], -rot[1], -rot[2]), None if piv is None else (-piv[0], piv[1], piv[2]))

    def tail(self, base, thick, lengths, m, widths=None, tip=None, flat=False, fluke=False):
        """One tail: a chain of segment bones pointing back, each tapering into the next; bent by fan()."""
        i = self.tails = self.tails + 1
        widths = widths or [thick * (1.0 - 0.15 * k) for k in range(len(lengths))]
        parent, z = 'tails', base[2]
        for s, (L, t) in enumerate(zip(lengths, widths), 1):
            name = f'tail{i}_{s}'
            self.bones[name] = (parent, (base[0], base[1], z), None)
            nxt = widths[s] if s < len(widths) else t * 0.55
            h, h2 = (t * 0.45, nxt * 0.45) if flat else (t, nxt)
            last = s == len(lengths)
            mt = tip if tip and last else m
            self.cube(name, (base[0] - t / 2, base[1] - h / 2, z), (t, h, L * 0.6), mt)          # thick half
            self.cube(name, (base[0] - (t + nxt) / 4, base[1] - (h + h2) / 4, z + L * 0.55), ((t + nxt) / 2, (h + h2) / 2, L * 0.5), mt)
            if last and fluke:
                self.cube(name, (base[0] - t * 1.6, base[1] - 0.3, z + L * 0.7), (t * 3.2, 0.6, L * 0.5), mt)
            parent, z = name, z + L

    def fan(self, spread=16, lift=30, curl=14, around=False):
        """Rest pose of the tails: lifted, then fanned apart like a peacock's (rolled about the body's long axis;
        around=True turns them round the body instead, for Gyuki's tentacles), curling toward the tip."""
        n = self.tails
        for i in range(1, n + 1):
            yaw = (i - (n + 1) / 2.0) * (spread if n > 1 else 0)
            s = 1
            while f'tail{i}_{s}' in self.bones:
                name = f'tail{i}_{s}'
                parent, piv, _ = self.bones[name]
                wob = math.cos(i * 2.4)   # not all in one plane: a little lift and turn, different for each tail
                first = (lift, yaw, 0) if around else (lift + 7 * wob, 9 * wob if n > 2 else 0, yaw)
                self.bones[name] = (parent, piv, first if s == 1 else (curl, 0, 0))
                s += 1

    def geo(self):
        key = self.key
        height = max(c['o'][1] + c['s'][1] for c in self.cubes if not c['bone'].startswith('tail'))
        k = SIZE[key][0] * 16.0 / SIZE[key][1] / height
        g = super().geo()
        d = g['minecraft:geometry'][0]
        d['description'].update({'identifier': 'geometry.' + key, 'visible_bounds_width': 40, 'visible_bounds_height': 30, 'visible_bounds_offset': [0, 8, 0]})
        for b in d['bones']:
            b['pivot'] = [round(v * k, 3) for v in b['pivot']]
            for c in b.get('cubes', []):
                c['origin'] = [round(v * k, 3) for v in c['origin']]
                c['size'] = [round(v * k, 3) for v in c['size']]
                if 'pivot' in c: c['pivot'] = [round(v * k, 3) for v in c['pivot']]
        return g


# ---------------------------------------------------------------- shaping tools (v3)
# Every rotation written here is in the game's convention (GeckoLib applies Bedrock rotations as -x, -y, z);
# render_geo.py draws exactly what the game will. Models face -z, y up; the beast's right side is -x.


def seg(m, bone, a, b, w, mt, h=None, inf=0.0, mirror=False):
    """A box from point a to point b, w wide and h tall across (h defaults to w)."""
    a, b = np.array(a, float), np.array(b, float)
    v = b - a
    L = float(np.linalg.norm(v))
    v = v / L
    al, be = math.asin(max(-1.0, min(1.0, -v[1]))), math.atan2(v[0], v[2])
    rot = (round(-math.degrees(al), 2), round(-math.degrees(be), 2), 0.0)
    h = h or w
    o, s, piv = (a[0] - w / 2, a[1] - h / 2, a[2]), (w, h, L), tuple(float(c) for c in a)
    m.cube(bone, o, s, mt, inf, rot, piv)
    if mirror:
        other = bone.replace('right_', 'left_') if 'right_' in bone else bone
        m.cube(other, (-(o[0] + s[0]), o[1], o[2]), s, mt, inf, (rot[0], -rot[1], -rot[2]), (-piv[0], piv[1], piv[2]))


def limb(m, bone, pts, widths, mt, mirror=True, hs=None):
    """A chain of boxes through pts (joints overlap a little so no gap opens)."""
    for i in range(len(pts) - 1):
        a, b = np.array(pts[i], float), np.array(pts[i + 1], float)
        d = (b - a) / np.linalg.norm(b - a)
        w = widths[i]
        seg(m, bone, a - d * w * 0.25, b + d * widths[min(i + 1, len(widths) - 1)] * 0.25, w, mt,
            None if hs is None else hs[i], mirror=mirror)


def blob(m, bone, c, r, mt, n=5, mirror=False):
    """A rounded volume: n slabs, each an octagon-ish cross of two boxes, narrowing toward the top and bottom."""
    cx, cy, cz = c
    rx, ry, rz = r
    for i in range(n):
        y0, y1 = -1 + 2 * i / n, -1 + 2 * (i + 1) / n
        f = max(0.42, math.sqrt(max(0.0, 1 - ((y0 + y1) / 2) ** 2)))
        for kx, kz in ((1.0, 0.74), (0.74, 1.0)):
            o = (cx - rx * f * kx, cy + ry * y0, cz - rz * f * kz)
            s = (2 * rx * f * kx, ry * (y1 - y0), 2 * rz * f * kz)
            if mirror:
                m.sym(bone, o, s, mt)
            else:
                m.cube(bone, o, s, mt)


def fang(m, bone, at, size, down=True, mt=None, mirror=True):
    """A tooth: a short box, narrower at the tip (two boxes)."""
    x, y, z = at
    w = size
    mt = mt or mat(WHITE, noise=0.02, grad=0.2)
    sign = -1 if down else 1
    y0 = y if not down else y - w * 1.6
    (m.sym if mirror else m.cube)(bone, (x - w / 2, y0, z - w / 2), (w, w * 1.6, w), mt)
    y1 = y + sign * w * 1.6 if not down else y - w * 2.5
    (m.sym if mirror else m.cube)(bone, (x - w / 4, y1 if down else y + w * 1.6, z - w / 4), (w / 2, w * 0.9, w / 2), mt)


def eye_plate(iris, kind='slit', rim=BLACK, white=None):
    """An eye seen from the front: dark rim, iris, pupil (slit, round, star or the Rinne-Sharingan)."""
    def post(face, img):
        h, w = img.shape[:2]
        if face != 'north': return
        img[..., :3] = rim
        cx, cy = (w - 1) / 2, (h - 1) / 2
        for y in range(h):
            for x in range(w):
                dx, dy = (x - cx) / max(1, w / 2 - 1), (y - cy) / max(1, h / 2 - 1)
                r = math.hypot(dx, dy)
                if white and r < 1.05: img[y, x, :3] = white
                if r < (0.78 if white else 1.0): img[y, x, :3] = shade(iris, 1.08 - 0.25 * r)
                if kind == 'slit' and abs(dx) < 0.16 and abs(dy) < 0.82: img[y, x, :3] = BLACK
                if kind == 'round' and r < 0.34: img[y, x, :3] = BLACK
                if kind == 'star' and (abs(dx) < 0.12 and abs(dy) < 0.75 or abs(dy) < 0.12 and abs(dx) < 0.75 or r < 0.22):
                    img[y, x, :3] = BLACK
                if kind == 'rinne':
                    if any(abs(r - k) < 0.07 for k in (0.3, 0.55, 0.8)) or r < 0.12: img[y, x, :3] = BLACK
                    for k in range(9):   # nine tomoe on the rings
                        a = 2 * math.pi * k / 9
                        rr = 0.425 if k < 3 else 0.675
                        a += 0.35 * (k // 3)
                        if math.hypot(dx - rr * math.cos(a), dy - rr * math.sin(a)) < 0.075: img[y, x, :3] = BLACK
        if kind != 'rinne':
            for y in range(max(0, h // 4), max(1, h // 4) + 1):
                for x in range(int(w * 0.62), int(w * 0.62) + 1):
                    if 0 <= x < w: img[y, x, :3] = (250, 250, 250)
    return mat(iris, grad=0.0, noise=0.0, post=post)


def hide(c, belly=None, streak=None, spots=None, marks=None, grad=0.18, noise=0.05):
    """Fur or skin: a vertical light-to-dark gradient, fine grain, optional streaks, spots and drawn markings."""
    c = col(c) if isinstance(c, str) else c
    def post(face, img):
        h, w = img.shape[:2]
        if streak:
            for x in range(w):
                for y in range(h):
                    if E._noise(x, y // 3, 17) > 0.8: px(img, x, y, mix(img[y, x, :3], streak, 0.55))
        if spots:
            for y in range(h):
                for x in range(w):
                    if E._noise(x // 2, y // 2, 33) > 0.86: px(img, x, y, spots)
        if marks: marks(face, img)
    return mat(c, grad=grad, noise=noise, post=post, faces={'down': belly} if belly else None)


def sand_marks(ink):
    """Shukaku's curse marks: waving lines and hooks in dark blue, broken so they read as patterns."""
    def draw(face, img):
        h, w = img.shape[:2]
        if face == 'down': return
        for row, y0 in enumerate(range(2, h, 9)):
            for x in range(w):
                y = int(y0 + 2.2 * math.sin((x + row * 5) / 3.2))
                if (x // 6 + row) % 3 != 2 and 0 <= y < h:
                    px(img, x, y, ink)
                    if y + 1 < h: px(img, x, y + 1, ink)
    return draw


def plates(line):
    """Shell plates: a grid of dark seams, rows offset."""
    def draw(face, img):
        h, w = img.shape[:2]
        for y in range(0, h, 7): hline(img, y, line)
        for row, y in enumerate(range(0, h, 7)):
            for x in range((row % 2) * 4, w, 8): rect(img, x, y, x + 1, min(h, y + 7), line)
    return draw


def flames(c1, c2):
    """Blue fire licking up the sides."""
    def draw(face, img):
        h, w = img.shape[:2]
        if face in ('down',): return
        for x in range(w):
            top = int(h * (0.55 + 0.35 * math.sin(x * 0.9) * math.sin(x * 0.37 + 1)))
            for y in range(max(0, top), h):
                px(img, x, y, c1 if (y - top) % 5 else c2)
    return draw


# ---------------------------------------------------------------- the beasts (v3)


def b_kurama():
    m = Bijuu('kurama')
    fur_c = hide('e5711c', belly=col('f2b063'), streak=col('c4520f'))
    pale = hide('f2b063', streak=col('e59a48'))
    dark = hide('2b1610', noise=0.03)
    # a crouched fox, chest high, shoulders broad, hindquarters low
    blob(m, 'body', (0, 25, -8), (11, 11, 9), fur_c, n=6)
    blob(m, 'body', (0, 22, 4), (9.5, 9, 11), fur_c, n=5)
    blob(m, 'body', (0, 20, 13), (10, 9, 7), fur_c, n=5)
    blob(m, 'body', (0, 22, -14), (8, 8, 4), pale, n=4)                         # pale chest
    m.pivot('body', (0, 22, 0)); m.pivot('tails', (0, 24, 17))
    # head
    blob(m, 'head', (0, 37, -20), (7.5, 6.5, 7), fur_c, n=5)
    seg(m, 'head', (0, 35.8, -24), (0, 34.6, -34.5), 7.0, fur_c, h=5.2)          # the long muzzle
    seg(m, 'head', (0, 37.6, -24), (0, 36.0, -33), 4.4, fur_c, h=2.2)           # bridge of the nose
    m.cube('head', (-1.6, 35.4, -35.6), (3.2, 2.2, 1.8), dark)                   # nose
    for x in (-3.6, 3.6):
        m.cube('head', (x - 1.7, 37.7, -27.3), (3.4, 2.4, 0.6), eye_plate(col('d8141c'), 'slit'))
    m.sym('head', (-6.8, 38.2, -27.0), (4.4, 2.0, 7.2), dark)                    # the black streak from eye to ear
    m.sym('head', (-7.6, 34.0, -24.0), (1.2, 4.6, 6.0), pale)                   # cheek fur
    for z in (-34.0, -31.6, -29.2):                                              # upper teeth
        fang(m, 'head', (-2.8, 33.4, z), 0.9)
    fang(m, 'head', (-3.0, 33.6, -26.8), 1.2)
    seg(m, 'jaw', (0, 32.6, -24.5), (0, 31.8, -33.8), 6.0, pale, h=2.4)
    for z in (-33.0, -30.0):
        fang(m, 'jaw', (-2.4, 33.2, z), 0.8, down=False)
    m.pivot('head', (0, 34, -15)); m.pivot('jaw', (0, 33, -24))
    # the long ears, black at the back and tip
    for ear_mt, w, off in ((fur_c, 6.4, 0.0), (dark, 3.6, -0.6)):
        seg(m, 'appendages', (-4.6, 42.0, -18.6 + off), (-8.8, 57.0, -14.0 + off), w, ear_mt, h=1.8, mirror=True)
    seg(m, 'appendages', (-7.7, 52.5, -14.6), (-8.6, 56.4, -13.4), 3.0, dark, h=1.8, mirror=True)
    m.pivot('appendages', (0, 42, -18))
    # arms: shoulder, forearm, a hand with claws
    limb(m, 'right_front_leg', [(-9.5, 29, -11), (-11, 15, -15), (-10.5, 4, -18)], [7.0, 5.8, 5.4], fur_c)
    m.sym('right_front_leg', (-14.2, 0, -24.0), (7.6, 3.4, 8.0), fur_c)
    for i, x in enumerate((-13.6, -11.6, -9.6, -7.6)):
        seg(m, 'right_front_leg', (x + 0.7, 1.2, -23.6), (x + 0.7, 0.2, -27.0), 1.0, mat(col('2b1610')), mirror=True)
    m.pivot('right_front_leg', (-9.5, 28, -11)); m.pivot('left_front_leg', (9.5, 28, -11))
    # hind legs: a heavy thigh, a slim shank, a long foot
    blob(m, 'right_rear_leg', (-8.5, 17, 13), (4.6, 7.0, 6.2), fur_c, n=4, mirror=True)
    limb(m, 'right_rear_leg', [(-9.0, 12, 17), (-9.0, 3, 15)], [4.6, 4.2], fur_c)
    m.sym('right_rear_leg', (-12.0, 0, 8.0), (6.0, 3.0, 9.0), fur_c)
    m.pivot('right_rear_leg', (-8.5, 22, 13)); m.pivot('left_rear_leg', (8.5, 22, 13))
    # nine great tails, fluffy, darker toward the base
    for i in range(9):
        m.tail((0, 24, 17), 6.2, [9, 11, 11, 10, 8], fur_c, widths=[6.0, 7.8, 8.2, 7.2, 5.0], tip=pale)
    m.fan(spread=15, lift=40, curl=12)
    return m


def b_shukaku():
    m = Bijuu('shukaku', biped=True)
    ink = col('27357a')
    sand = hide('d6b97c', belly=col('e6d3a3'), marks=sand_marks(ink), grad=0.14)
    belly = hide('e6d3a3', marks=sand_marks(ink), grad=0.1)
    black = hide('1d1a19', noise=0.02)
    blob(m, 'body', (0, 24, 1), (14, 16, 13), sand, n=6)                         # the round belly
    blob(m, 'body', (0, 23, -7.5), (10, 12, 6), belly, n=5)
    blob(m, 'body', (0, 37, 0), (12, 8, 11), sand, n=4)                          # shoulders
    m.pivot('body', (0, 24, 0)); m.pivot('tails', (0, 22, 12))
    blob(m, 'head', (0, 51, -2), (11, 10, 10), sand, n=6)
    for x in (-5.2, 5.2):                                                        # the black around the eyes, then the eye
        m.cube('head', (x - 4.0, 50.0, -12.6), (8.0, 7.2, 0.6), black)
        m.cube('head', (x - 2.6, 51.2, -13.0), (5.2, 4.8, 0.6), eye_plate(col('e8c84a'), 'star'))
    m.cube('head', (-6.5, 44.6, -12.8), (13, 3.0, 0.6), mat(col('3a1712'), noise=0))   # the open mouth
    for x in (-5.0, -3.0, -1.0, 1.0, 3.0, 5.0):
        m.cube('head', (x - 0.6, 46.1, -13.2), (1.2, 1.4, 0.5), mat(WHITE, noise=0))
        m.cube('jaw', (x + 0.4, 44.6, -13.2), (1.2, 1.2, 0.5), mat(WHITE, noise=0))
    blob(m, 'jaw', (0, 43.2, -6), (9, 2.2, 7), sand, n=2)
    m.pivot('head', (0, 44, -2)); m.pivot('jaw', (0, 45, -4))
    for x in (-8.0, 8.0):                                                        # small round ears
        blob(m, 'appendages', (x, 59.5, -1.5), (2.8, 2.6, 1.6), sand, n=3)
    m.pivot('appendages', (0, 58, -1))
    limb(m, 'right_front_leg', [(-12.5, 39, -2), (-17.5, 28, -6), (-15.5, 19, -12)], [6.4, 5.8, 5.6], sand)
    blob(m, 'right_front_leg', (-15.5, 17, -13.5), (3.6, 2.6, 3.4), sand, n=3, mirror=True)
    for x in (-17.4, -15.5, -13.6):
        seg(m, 'right_front_leg', (x, 16.4, -16.2), (x, 15.0, -18.6), 1.0, mat(col('3a2a20')), mirror=True)
    m.pivot('right_front_leg', (-12.5, 39, -2)); m.pivot('left_front_leg', (12.5, 39, -2))
    blob(m, 'right_rear_leg', (-8, 9, 1), (6, 8, 7), sand, n=4, mirror=True)
    m.sym('right_rear_leg', (-12.5, 0, -9.5), (9, 3.4, 12), sand)
    m.pivot('right_rear_leg', (-8, 14, 1)); m.pivot('left_rear_leg', (8, 14, 1))
    m.tail((0, 22, 12), 10, [9, 10, 10, 9, 8], sand, widths=[10, 11.5, 11, 9, 6.5], tip=belly)
    m.fan(spread=0, lift=42, curl=17)
    return m


def b_matatabi():
    m = Bijuu('matatabi')
    navy, blue, cyan = col('14245a'), col('2f66d8'), col('86e4ff')
    body_mt = hide(navy, belly=col('1d3478'), marks=flames(blue, cyan), grad=0.1)
    fire = hide(cyan, streak=col('e6faff'), grad=0.25)
    blue_fire = hide(blue, streak=cyan, grad=0.25)
    blob(m, 'body', (0, 19, -9), (7, 7.5, 7), body_mt, n=5)
    blob(m, 'body', (0, 18, 2), (6.2, 6.5, 10), body_mt, n=5)
    blob(m, 'body', (0, 18.5, 11), (6.8, 7, 6), body_mt, n=5)
    m.pivot('body', (0, 18, 0)); m.pivot('tails', (0, 21, 15))
    for i, (z, hgt) in enumerate(((-10, 6), (-4, 7.5), (3, 7), (9, 6))):          # the blue fire along the back
        seg(m, 'body', (0, 24, z), (0.0, 24 + hgt, z + 3.5), 3.4 - i * 0.2, blue_fire, h=2.4)
        seg(m, 'body', (0, 25 + hgt * 0.5, z + 1.5), (0, 26 + hgt, z + 4.5), 1.6, fire)
    blob(m, 'head', (0, 27, -19), (6.2, 5.2, 5.2), body_mt, n=5)
    m.cube('head', (-2.6, 24.0, -26.0), (5.2, 3.0, 3.0), body_mt)                 # muzzle
    m.cube('head', (-0.9, 26.0, -26.4), (1.8, 1.0, 0.6), mat(col('0a0f22')))
    m.cube('head', (-4.8, 27.6, -24.4), (3.2, 2.4, 0.6), eye_plate(col('f0d020'), 'slit'))   # right eye yellow
    m.cube('head', (1.6, 27.6, -24.4), (3.2, 2.4, 0.6), eye_plate(col('34c860'), 'slit'))    # left eye green
    fang(m, 'head', (-1.6, 24.0, -25.4), 0.7)
    m.cube('jaw', (-2.2, 22.6, -25.6), (4.4, 1.4, 4.0), body_mt)
    m.pivot('head', (0, 24, -15)); m.pivot('jaw', (0, 23.5, -22))
    for ear, w in ((body_mt, 3.6), (blue_fire, 2.0)):
        seg(m, 'appendages', (-3.8, 31.0, -19.5), (-5.6, 37.5, -18.0), w, ear, h=1.4, mirror=True)
    seg(m, 'appendages', (0, 32, -18), (0.0, 38.0, -14.0), 2.6, fire, h=1.6)     # a flame tuft between the ears
    m.pivot('appendages', (0, 31, -19))
    limb(m, 'right_front_leg', [(-5.0, 18, -10), (-5.4, 8, -12), (-5.4, 2, -12.5)], [3.6, 3.0, 3.0], body_mt)
    m.sym('right_front_leg', (-7.2, 0, -15.4), (4.0, 2.2, 5.0), body_mt)
    m.pivot('right_front_leg', (-5, 17, -10)); m.pivot('left_front_leg', (5, 17, -10))
    blob(m, 'right_rear_leg', (-5.2, 15, 11), (3.0, 5.0, 4.0), body_mt, n=3, mirror=True)
    limb(m, 'right_rear_leg', [(-5.4, 11, 13), (-5.4, 2, 12)], [3.0, 2.8], body_mt)
    m.sym('right_rear_leg', (-7.2, 0, 8.6), (4.0, 2.2, 5.0), body_mt)
    m.pivot('right_rear_leg', (-5.2, 17, 11)); m.pivot('left_rear_leg', (5.2, 17, 11))
    for i in range(2):
        m.tail((0, 21, 15), 4.2, [6, 7, 7, 6, 5], body_mt, widths=[4.2, 4.6, 4.4, 3.8, 3.0], tip=fire)
    m.fan(spread=34, lift=34, curl=18)
    return m


def b_isobu():
    m = Bijuu('isobu')
    hide_mt = hide('7e8a85', belly=col('b46a5e'), spots=col('66726d'))
    shell = hide('556a5e', marks=plates(col('34433a')), grad=0.12)
    spike = hide('dcd3bc', grad=0.35)
    red = hide('b45a52')
    blob(m, 'body', (0, 8, 0), (13, 5.5, 15), hide_mt, n=4)
    blob(m, 'body', (0, 14.5, 1), (17.5, 6.5, 18.5), shell, n=5)
    blob(m, 'body', (0, 20.5, 2), (12, 3.5, 13), shell, n=3)
    m.pivot('body', (0, 12, 0)); m.pivot('tails', (0, 10, 17))
    import random
    rnd = random.Random(4)
    for x, z in ((-12, -8), (-5, -12), (4, -12), (11, -7), (-15, 2), (-7, -2), (1, -4), (8, 0), (15, 3),
                 (-11, 10), (-3, 8), (5, 10), (12, 12), (-5, 15), (3, 16)):          # spikes all over the shell
        top = 21 + rnd.uniform(-1.5, 1.5) - abs(x) * 0.25
        seg(m, 'body', (x, top - 3, z), (x * 1.18, top + 4.5 + rnd.uniform(0, 2.5), z + 1.5), 2.6, spike)
        seg(m, 'body', (x * 1.18, top + 4, z + 1.4), (x * 1.24, top + 7 + rnd.uniform(0, 2), z + 2), 1.4, spike)
    blob(m, 'head', (0, 11, -19.5), (6.2, 5.2, 5.8), hide_mt, n=4)
    seg(m, 'head', (0, 11.4, -24), (0, 10.4, -29.5), 6.4, hide_mt, h=4.4)          # snout
    m.cube('head', (-4.6, 13.2, -25.6), (3.4, 3.4, 0.6), eye_plate(col('d8462a'), 'round', white=col('f4e8c0')))   # the one eye
    seg(m, 'head', (2.8, 13.0, -22), (5.4, 16.5, -27), 4.4, spike, h=2.0)            # the bone plate over the other
    for x in (-3.4, -1.2, 1.2, 3.4):
        seg(m, 'head', (x, 15.4, -20), (x * 1.2, 19.5, -16 + abs(x)), 1.6, spike)    # crest spikes
    m.cube('jaw', (-2.8, 7.6, -29.2), (5.6, 1.8, 7.0), red)
    fang(m, 'head', (-2.2, 9.2, -28.6), 0.8)
    m.pivot('head', (0, 10, -15)); m.pivot('jaw', (0, 8.6, -23))
    m.pivot('appendages', (0, 16, -18))
    limb(m, 'right_front_leg', [(-13, 9, -10), (-21, 5, -15), (-23.5, 2, -20)], [6.0, 5.4, 5.0], hide_mt, hs=[4.5, 4.0])
    for x in (-25.0, -23.0, -21.0):
        seg(m, 'right_front_leg', (x, 1.6, -21.0), (x - 0.6, 0.4, -24.4), 1.2, spike, mirror=True)
    m.pivot('right_front_leg', (-13, 9, -10)); m.pivot('left_front_leg', (13, 9, -10))
    limb(m, 'right_rear_leg', [(-12, 8, 11), (-16, 3, 14)], [5.6, 5.0], hide_mt)
    m.pivot('right_rear_leg', (-12, 8, 11)); m.pivot('left_rear_leg', (12, 8, 11))
    for i in range(3):
        m.tail((0, 10, 17), 7.5, [6, 7, 7, 6, 5], hide_mt, widths=[7.5, 8.5, 8.5, 7.5, 6.0], tip=red, flat=True)
    m.fan(spread=40, lift=20, curl=10)
    return m


def b_son_goku():
    m = Bijuu('son_goku', biped=True)
    red = hide('b8261c', belly=col('8e1e18'), streak=col('7e1712'))
    face = hide('5f7f4c', grad=0.1)
    bone_mt = hide('ead9a6', grad=0.3)
    blob(m, 'body', (0, 40, 0), (15, 12, 11), red, n=6)                          # the great chest and shoulders
    blob(m, 'body', (0, 28, 1), (12, 8.5, 9.5), red, n=4)
    blob(m, 'body', (0, 20, 1), (11, 5, 9), red, n=3)
    for x in (-13.5, 13.5):                                                      # shoulder spikes
        for k, (dy, dz) in enumerate(((2, -2), (0, 2), (-3, 0))):
            seg(m, 'body', (x * 0.95, 47 + dy, dz), (x * 1.25, 52 + dy - k, dz + 2), 2.6 - k * 0.3, bone_mt)
    m.pivot('body', (0, 30, 0)); m.pivot('tails', (0, 22, 9))
    blob(m, 'head', (0, 57, -4), (8.5, 8, 8), red, n=5)                           # the mane
    m.cube('head', (-6.2, 51.4, -13.0), (12.4, 9.6, 3.0), face)                   # the green face
    blob(m, 'head', (0, 52.6, -14.2), (4.4, 2.6, 2.0), face, n=2)                  # muzzle
    m.cube('head', (-1.4, 54.2, -16.4), (2.8, 1.4, 0.6), mat(col('2a3424')))
    for x in (-3.4, 3.4):
        m.cube('head', (x - 1.6, 56.6, -13.4), (3.2, 2.2, 0.6), eye_plate(col('f2cc2a'), 'round', white=col('f6efd6')))
    m.cube('head', (-6.6, 59.0, -13.6), (13.2, 1.6, 2.0), face)                   # brow
    fang(m, 'head', (-2.2, 51.6, -15.2), 0.9)
    m.cube('jaw', (-4, 49.2, -15.4), (8, 2.0, 4.0), face)
    m.pivot('head', (0, 50, -4)); m.pivot('jaw', (0, 51, -12))
    limb(m, 'appendages', [(-5.0, 62, -6), (-9.5, 67, -6), (-11.5, 73, -3)], [3.0, 2.4, 1.6], bone_mt)   # two great horns
    limb(m, 'appendages', [(-2.6, 63, -9), (-3.6, 67, -10)], [1.8, 1.2], bone_mt)
    m.pivot('appendages', (0, 62, -6))
    limb(m, 'right_front_leg', [(-16, 47, -1), (-21.5, 31, -3), (-21, 16, -8)], [8.2, 7.4, 7.0], red)
    m.sym('right_front_leg', (-25.4, 9.5, -12.5), (9.0, 7.0, 8.5), red)            # fist
    seg(m, 'right_front_leg', (-23.5, 31, -1), (-28, 33, 3), 2.4, bone_mt, mirror=True)   # elbow spike
    m.pivot('right_front_leg', (-16, 47, -1)); m.pivot('left_front_leg', (16, 47, -1))
    blob(m, 'right_rear_leg', (-8, 13, 1), (5.6, 7, 6), red, n=4, mirror=True)
    limb(m, 'right_rear_leg', [(-8.6, 9, 2), (-9, 2, 0)], [6.0, 5.6], red)
    m.sym('right_rear_leg', (-12.5, 0, -7.0), (8, 3.0, 10.0), red)
    m.pivot('right_rear_leg', (-8, 18, 1)); m.pivot('left_rear_leg', (8, 18, 1))
    for i in range(4):
        m.tail((0, 22, 9), 6, [8, 10, 10, 9, 7], red, widths=[6.0, 7.0, 7.0, 6.0, 4.5], tip=hide('8e1e18'))
    m.fan(spread=26, lift=36, curl=12)
    return m


def b_kokuo():
    m = Bijuu('kokuo')
    white = hide('efebe2', belly=col('f8f5ee'), grad=0.12)
    tan = hide('d4b07a', grad=0.2)
    red = hide('c43a2e')
    blob(m, 'body', (0, 30, -10), (8, 8.5, 8), white, n=5)
    blob(m, 'body', (0, 29.5, 2), (7.5, 7.5, 10), white, n=5)
    blob(m, 'body', (0, 30, 12), (8, 8, 7), white, n=5)
    m.pivot('body', (0, 29, 0)); m.pivot('tails', (0, 32, 17))
    seg(m, 'body', (0, 33, -13), (0, 44, -21), 7.0, white, h=8.0)                  # the neck
    seg(m, 'body', (0, 37.5, -11.5), (0, 47, -19), 2.6, tan, h=4.0)               # mane
    blob(m, 'head', (0, 47.5, -24.5), (5.0, 4.8, 5.6), white, n=4)
    seg(m, 'head', (0, 46.6, -29), (0, 44.6, -38.5), 4.4, white, h=3.6)           # the dolphin beak
    m.cube('jaw', (-1.8, 42.6, -37.4), (3.6, 1.6, 8.0), white)
    for x in (-3.3, 3.3):
        m.cube('head', (x - 1.4, 47.6, -29.6), (2.8, 2.0, 0.6), eye_plate(col('2a9fb4'), 'round'))
        m.cube('head', (x - 1.8, 46.6, -29.9), (3.6, 0.8, 0.6), red)              # red marks under the eyes
    m.pivot('head', (0, 46, -22)); m.pivot('jaw', (0, 43.4, -30))
    seg(m, 'appendages', (0, 51, -27), (0, 52.5, -37.5), 1.6, tan)                 # five horns
    limb(m, 'appendages', [(-2.6, 52, -24), (-5.5, 57, -21), (-6.5, 60, -17)], [1.8, 1.4, 1.0], tan)
    limb(m, 'appendages', [(-4.0, 50.5, -21), (-9.0, 53, -17), (-11, 54, -12)], [1.6, 1.2, 0.9], tan)
    m.pivot('appendages', (0, 51, -24))
    limb(m, 'right_front_leg', [(-5.2, 28, -11), (-5.6, 14, -12), (-5.6, 2, -12)], [4.2, 3.4, 3.4], white)
    m.sym('right_front_leg', (-7.6, 0, -14.4), (4.4, 3.0, 4.6), tan)
    m.pivot('right_front_leg', (-5.2, 28, -11)); m.pivot('left_front_leg', (5.2, 28, -11))
    blob(m, 'right_rear_leg', (-5.4, 25, 12), (3.6, 6.0, 5.0), white, n=3, mirror=True)
    limb(m, 'right_rear_leg', [(-5.6, 20, 14), (-5.8, 10, 11), (-5.8, 2, 13)], [3.6, 3.2, 3.2], white)
    m.sym('right_rear_leg', (-7.8, 0, 10.6), (4.4, 3.0, 4.6), tan)
    m.pivot('right_rear_leg', (-5.4, 28, 12)); m.pivot('left_rear_leg', (5.4, 28, 12))
    for i in range(5):
        m.tail((0, 32, 17), 3.6, [6, 7, 7, 6, 5], white, widths=[3.6, 4.2, 4.2, 3.6, 3.0], tip=tan, fluke=True)
    m.fan(spread=20, lift=22, curl=8)
    return m


def b_saiken():
    m = Bijuu('saiken', biped=True)
    slime = hide('f1eee6', belly=col('dce7ec'), spots=col('e0e7ea'), grad=0.12)
    blue = hide('cfe1ea', grad=0.15)
    pink = hide('d57a86')
    blob(m, 'body', (0, 8, 3), (14, 8, 16), slime, n=4)
    blob(m, 'body', (0, 21, -1), (11, 9, 11), slime, n=5)
    blob(m, 'body', (0, 32, -4), (8.5, 7, 8), slime, n=5)
    seg(m, 'body', (0, 30, 6), (0, 10, 18), 8.0, blue, h=3.0)                     # the mantle down the back
    import random
    rnd = random.Random(6)
    for i in range(10):                                                           # slime dripping
        x, z = rnd.uniform(-12, 12), rnd.uniform(-14, 14)
        seg(m, 'body', (x, 9, z), (x, 9 - rnd.uniform(3, 7), z), 1.6, blue)
    m.pivot('body', (0, 16, 0)); m.pivot('tails', (0, 8, 17))
    m.cube('head', (-5.0, 30.0, -12.4), (10.0, 5.4, 0.6), pink)                   # the gaping mouth
    m.cube('head', (-3.6, 30.8, -12.8), (7.2, 3.6, 0.6), mat(col('4a1e28'), noise=0))
    limb(m, 'head', [(-3.6, 37, -6), (-6.2, 44, -9), (-7.4, 49, -10)], [2.6, 2.2, 2.0], slime)   # the eye stalks
    blob(m, 'head', (-7.6, 50.5, -10.4), (2.6, 2.4, 2.4), slime, n=3, mirror=True)
    for x in (-7.6, 7.6):
        m.cube('head', (x - 1.3, 50.0, -12.9), (2.6, 2.2, 0.6), eye_plate(col('e8d04a'), 'round'))
    m.cube('jaw', (-4.4, 28.6, -12.2), (8.8, 1.6, 4.0), slime)
    m.pivot('head', (0, 32, -6)); m.pivot('jaw', (0, 30, -10)); m.pivot('appendages', (0, 38, -6))
    limb(m, 'right_front_leg', [(-10, 26, -5), (-15, 20, -9), (-15.5, 15, -13)], [5.0, 4.4, 4.0], slime)
    blob(m, 'right_front_leg', (-15.5, 13.5, -14), (2.8, 2.2, 2.8), blue, n=2, mirror=True)
    m.pivot('right_front_leg', (-10, 26, -5)); m.pivot('left_front_leg', (10, 26, -5))
    m.pivot('right_rear_leg', (-6, 4, -8)); m.pivot('left_rear_leg', (6, 4, -8))
    for i in range(6):
        m.tail((0, 8, 17), 6, [6, 7, 6, 6, 5], slime, widths=[6.0, 6.4, 6.0, 5.0, 4.0], tip=blue)
    m.fan(spread=26, lift=18, curl=12)
    return m


def b_chomei():
    m = Bijuu('chomei')
    shell = hide('2f7d76', marks=plates(col('1e5550')), grad=0.15)
    blue = hide('3667b0', belly=col('263f78'), grad=0.15)
    dark = hide('1c2f5a')
    orange = col('f08a22')
    blob(m, 'body', (0, 16, -5), (8, 6.5, 7.5), shell, n=4)                     # thorax
    blob(m, 'body', (0, 15, 9), (8.5, 6.5, 11), blue, n=5)                        # abdomen
    for z in (2, 7, 12, 17):
        m.cube('body', (-7.6, 20.4, z), (15.2, 1.2, 1.0), dark)                  # abdomen bands
    m.pivot('body', (0, 15, 0)); m.pivot('tails', (0, 15, 19))
    blob(m, 'head', (0, 15, -15.5), (5, 4.4, 4), shell, n=3)
    limb(m, 'head', [(0, 18, -17), (0, 23, -23), (0, 30, -27), (0, 34, -26)], [3.4, 2.8, 2.2, 1.6], dark, mirror=False)   # the horn
    seg(m, 'head', (0, 30, -27), (-3, 33, -30), 1.4, dark, mirror=True)           # forked tip
    for x in (-3.6, 3.6):
        m.cube('head', (x - 1.3, 15.8, -19.6), (2.6, 2.2, 0.6), eye_plate(col('f05a1a'), 'round'))
    m.cube('jaw', (-2.4, 11.6, -19.2), (4.8, 1.4, 3.0), dark)
    m.pivot('head', (0, 15, -12)); m.pivot('jaw', (0, 12, -17))
    limb(m, 'appendages', [(0, 21, -9), (0, 26, -15), (0, 28, -19)], [2.6, 2.0, 1.4], dark, mirror=False)   # the thorax horn
    m.pivot('appendages', (0, 21, -9))
    for bone, z in (('right_front_leg', -9), ('body', -1), ('right_rear_leg', 7)):   # six legs: up and out, then down
        limb(m, bone, [(-6.5, 13, z), (-13, 15, z - 1), (-15.5, 0.5, z - 2)], [2.2, 1.8, 1.6], blue)
    m.pivot('right_front_leg', (-6.5, 13, -9)); m.pivot('left_front_leg', (6.5, 13, -9))
    m.pivot('right_rear_leg', (-6.5, 13, 7)); m.pivot('left_rear_leg', (6.5, 13, 7))
    def wing(face, img):
        for x in range(0, img.shape[1], 4): vline(img, x, col('b85a10'))
        for y in range(0, img.shape[0], 6): hline(img, y, col('c86a18'))
        border(img, col('8a3e08'))
    wm = mat(orange, grad=0.1, post=wing)
    for i, (z, ang, L) in enumerate(((-4, 10, 30), (0, 0, 27), (4, -10, 23))):   # six wings, three a side
        tip = (-5 - L * math.cos(math.radians(ang)), 23 + 5 - i * 2.5, z + 3 + L * math.sin(math.radians(-ang)) * 0.6 + i * 4)
        seg(m, 'right_wing', (-4.5, 22 - i * 0.6, z), tip, 7.5 - i, wm, h=0.5, mirror=True)
    m.pivot('right_wing', (-4.5, 22, 0)); m.pivot('left_wing', (4.5, 22, 0))
    m.tail((0, 15, 19), 4, [6, 7, 7, 6, 5], blue, widths=[4.0, 4.4, 4.0, 3.4, 2.6], tip=mat(orange))
    m.fan(spread=0, lift=28, curl=14)
    return m


def b_gyuki():
    m = Bijuu('gyuki', biped=True)
    skin = hide('6a4c5e', belly=col('8a6676'), streak=col('573d4c'))
    under = hide('c8a69a', spots=col('e6cfc4'))
    horn = hide('ede2c2', grad=0.35)
    blob(m, 'body', (0, 10, 2), (12, 7, 11), skin, n=4)                          # where the tentacles meet
    blob(m, 'body', (0, 24, 0), (11, 8, 9), skin, n=4)
    blob(m, 'body', (0, 36, -1), (15, 8.5, 10), skin, n=5)                       # broad chest
    blob(m, 'body', (-6, 36, -8.5), (6, 5, 3), skin, n=3, mirror=True)           # pectorals
    m.pivot('body', (0, 24, 0)); m.pivot('tails', (0, 9, 4))
    blob(m, 'head', (0, 49.5, -4), (7.5, 7, 7.5), skin, n=5)
    blob(m, 'head', (0, 46, -11.5), (5, 4, 3.5), under, n=3)                      # muzzle
    for x in (-1.8, 1.8):
        m.cube('head', (x - 0.7, 46.6, -15.2), (1.4, 1.4, 0.6), mat(col('2a1a20')))
    for x in (-3.6, 3.6):
        m.cube('head', (x - 1.6, 50.6, -11.6), (3.2, 2.0, 0.6), eye_plate(col('f2ebd8'), 'round'))
    m.cube('head', (-6.4, 52.6, -11.4), (12.8, 1.8, 2.0), skin)                   # brow
    fang(m, 'head', (-3.0, 44.0, -13.0), 1.0)
    m.cube('jaw', (-4.2, 42.0, -14.2), (8.4, 2.0, 4.6), under)
    m.pivot('head', (0, 44, -2)); m.pivot('jaw', (0, 43.5, -10))
    limb(m, 'appendages', [(-6, 54, -4), (-13, 56, -6), (-18.5, 61, -3), (-19.5, 67, 2)], [3.8, 3.2, 2.4, 1.6], horn)   # the ox horns
    m.pivot('appendages', (0, 54, -4))
    limb(m, 'right_front_leg', [(-15.5, 42, -1), (-21.5, 29, -3), (-21.5, 17, -9)], [8.0, 7.2, 6.8], skin)
    m.sym('right_front_leg', (-25.6, 10.4, -13.8), (8.6, 7.0, 8.4), skin)
    m.pivot('right_front_leg', (-15.5, 42, -1)); m.pivot('left_front_leg', (15.5, 42, -1))
    m.pivot('right_rear_leg', (-6, 6, -6)); m.pivot('left_rear_leg', (6, 6, -6))
    for i in range(8):                                                           # eight tentacles, spread all round
        m.tail((0, 9, 4), 6, [9, 10, 10, 9, 8, 7], skin, widths=[6.6, 6.0, 5.2, 4.4, 3.6, 2.8], tip=under)
    m.fan(spread=40, lift=-10, curl=12, around=True)
    return m


def b_juubi():
    m = Bijuu('juubi', biped=True)
    skin = hide('5f5650', belly=col('6e655e'), streak=col('4a423d'))
    dark = hide('3f3834', streak=col('2c2724'))
    tooth = mat(col('e8e2d2'), grad=0.25, noise=0.02)
    red = col('c4141e')
    blob(m, 'body', (0, 42, 3), (18, 14, 15), skin, n=6)                         # the hunched back and shoulders
    blob(m, 'body', (0, 28, 0), (15, 10, 12), skin, n=5)
    blob(m, 'body', (0, 18, 0), (12, 5, 10), skin, n=3)
    import random
    rnd = random.Random(10)
    for i in range(16):                                                          # thorns along the back
        x, y = rnd.uniform(-14, 14), rnd.uniform(34, 54)
        z = 12 + (54 - y) * 0.15
        seg(m, 'body', (x, y, z), (x * 1.1, y + rnd.uniform(3, 7), z + rnd.uniform(4, 8)), rnd.uniform(1.6, 3.0), dark)
    m.pivot('body', (0, 30, 0)); m.pivot('tails', (0, 24, 14))
    blob(m, 'head', (0, 56, -14), (11, 8.5, 9), skin, n=5)
    m.cube('head', (-5.5, 54.5, -24.0), (11, 11, 0.8), eye_plate(red, 'rinne', rim=col('5a0a10')))   # the one great eye
    m.cube('head', (-7, 64.6, -21.5), (14, 2.4, 4), dark)                         # brow ridge over it
    for x, h, lean in ((-9, 10, -18), (-4.5, 13, -6), (0, 15, 0), (4.5, 13, 6), (9, 10, 18)):   # the crown of horns
        seg(m, 'appendages', (x, 62, -12), (x + lean * 0.3, 62 + h, -10), 2.6, dark)
    m.cube('head', (-9.5, 48.8, -23.6), (19, 3.6, 1.0), mat(col('2a1416'), noise=0))   # the wide mouth
    for x in range(-9, 10, 2):
        m.cube('head', (x - 0.6, 50.6, -24.0), (1.2, 1.8, 0.6), tooth)
    blob(m, 'jaw', (0, 47, -16), (10, 2.6, 8), skin, n=2)
    for x in range(-8, 9, 2):
        m.cube('jaw', (x - 0.6, 48.4, -24.0), (1.2, 1.6, 0.6), tooth)
    m.pivot('head', (0, 52, -10)); m.pivot('jaw', (0, 49.5, -12)); m.pivot('appendages', (0, 62, -12))
    limb(m, 'right_front_leg', [(-18, 48, -4), (-27, 30, -8), (-28, 11, -16)], [9.4, 8.2, 7.6], skin)   # long, gorilla arms
    m.sym('right_front_leg', (-32.5, 2.0, -22.0), (10, 9.0, 9.5), skin)
    for x in (-31.5, -29.0, -26.5):
        seg(m, 'right_front_leg', (x, 3.0, -21.8), (x - 0.4, 0.3, -26.0), 1.8, dark, mirror=True)
    m.pivot('right_front_leg', (-18, 48, -4)); m.pivot('left_front_leg', (18, 48, -4))
    blob(m, 'right_rear_leg', (-9.5, 12, 2), (6.5, 8, 7), skin, n=4, mirror=True)
    m.sym('right_rear_leg', (-15, 0, -8), (11, 4, 13), skin)
    m.pivot('right_rear_leg', (-9.5, 18, 2)); m.pivot('left_rear_leg', (9.5, 18, 2))
    for i in range(10):
        m.tail((0, 24, 14), 7, [10, 11, 11, 10, 9, 8], skin, widths=[7.6, 7.2, 6.6, 5.8, 4.6, 3.4], tip=dark)
    m.fan(spread=15, lift=34, curl=10)
    return m


BUILD = {'shukaku': b_shukaku, 'matatabi': b_matatabi, 'isobu': b_isobu, 'son_goku': b_son_goku, 'kokuo': b_kokuo,
         'saiken': b_saiken, 'chomei': b_chomei, 'gyuki': b_gyuki, 'kurama': b_kurama, 'juubi': b_juubi}


def keys(length, steps, fn):
    return {str(round(length * i / steps, 4)): [round(v, 2) for v in fn(2 * math.pi * i / steps)] for i in range(steps + 1)}


def animations(m):
    """idle, walk, two attacks, special, bomb, roar, transform; the tails of each beast move one after another."""
    s, A = math.sin, {}
    rest = {name: (rot or (0, 0, 0)) for name, (_, _, rot) in m.bones.items()}
    def tails(length, steps, amp, speed=1.0, extra=(0, 0, 0)):
        out = {}
        for i in range(1, m.tails + 1):
            for seg in range(1, 9):
                name = f'tail{i}_{seg}'
                if name not in m.bones: continue
                r = rest[name]
                out[name] = {'rotation': keys(length, steps, lambda t, i=i, seg=seg, r=r: (
                    r[0] + extra[0] * (1 if seg == 1 else 0.4) + amp * s(speed * t + i * 0.9 - seg * 0.7),
                    r[1] + amp * 0.6 * s(speed * t + i * 1.7), r[2]))}
        return out
    def add(name, length, bones, loop=False):
        A['animation.bijuu.' + name] = {'loop': loop, 'animation_length': length, 'bones': bones}
    arm, other = 'right_front_leg', 'left_front_leg'
    idle = {'body': {'scale': keys(2.4, 6, lambda t: (1 + 0.012 * s(t), 1 + 0.02 * s(t), 1 + 0.012 * s(t)))},
            'head': {'rotation': keys(2.4, 6, lambda t: (2.5 * s(t), 3 * s(t * 0.5), 0))},
            'left_wing': {'rotation': keys(2.4, 6, lambda t: (0, 0, -4 * s(t)))}, 'right_wing': {'rotation': keys(2.4, 6, lambda t: (0, 0, 4 * s(t)))}}
    idle.update(tails(2.4, 8, 5))
    add('idle', 2.4, idle, loop=True)
    swing = 20 if m.biped else 28
    walk = {'root': {'position': keys(1.0, 8, lambda t: (0, 1.2 * abs(s(t)), 0))},
            'body': {'rotation': keys(1.0, 8, lambda t: (1.5 * s(2 * t), 0, 2.0 * s(t)))},
            'left_front_leg': {'rotation': keys(1.0, 8, lambda t: (swing * s(t), 0, 0))}, 'right_front_leg': {'rotation': keys(1.0, 8, lambda t: (-swing * s(t), 0, 0))},
            'left_rear_leg': {'rotation': keys(1.0, 8, lambda t: (-swing * s(t), 0, 0))}, 'right_rear_leg': {'rotation': keys(1.0, 8, lambda t: (swing * s(t), 0, 0))},
            'left_wing': {'rotation': keys(1.0, 8, lambda t: (0, 0, -18 * s(2 * t)))}, 'right_wing': {'rotation': keys(1.0, 8, lambda t: (0, 0, 18 * s(2 * t)))}}
    walk.update(tails(1.0, 8, 9, speed=1.0))
    add('walk', 1.0, walk, loop=True)
    def strike(limb, side):
        b = {'root': {'position': {'0.0': [0, 0, 0], '0.2': [0, 0.5, 3], '0.34': [0, -0.5, -9], '0.62': [0, 0, 0]}},
             'body': {'rotation': {'0.0': [0, 0, 0], '0.2': [-10, 14 * side, 0], '0.34': [14, -18 * side, 0], '0.62': [0, 0, 0]}},
             limb: {'rotation': {'0.0': [0, 0, 0], '0.2': [-95, 0, 22 * side], '0.34': [48, 0, -12 * side], '0.5': [20, 0, 0], '0.62': [0, 0, 0]}},
             'head': {'rotation': {'0.0': [0, 0, 0], '0.2': [-12, 0, 0], '0.34': [16, 0, 0], '0.62': [0, 0, 0]}},
             'jaw': {'rotation': {'0.0': [0, 0, 0], '0.26': [26, 0, 0], '0.5': [4, 0, 0], '0.62': [0, 0, 0]}}}
        return b
    add('attack_primary', 0.62, strike(arm, 1))
    second = strike(other, -1)
    second['tails'] = {'rotation': {'0.0': [0, 0, 0], '0.22': [26, 0, 0], '0.36': [-62, 0, 0], '0.5': [-20, 0, 0], '0.62': [0, 0, 0]}}   # the tails whip over
    add('attack_secondary', 0.62, second)
    special = {'root': {'rotation': {'0.0': [0, 0, 0], '0.3': [-16, 0, 0], '0.75': [-16, 0, 0], '1.05': [0, 0, 0]}},
               'tails': {'rotation': {'0.0': [0, 0, 0], '0.35': [-34, 0, 0], '0.75': [-34, 0, 0], '1.05': [0, 0, 0]}},
               'appendages': {'rotation': {'0.0': [0, 0, 0], '0.3': [-14, 0, 0], '1.05': [0, 0, 0]}}}
    add('special', 1.05, special)
    bomb = {'root': {'position': {'0.0': [0, 0, 0], '0.5': [0, -1.5, 2], '1.1': [0, -1.5, 2], '1.2': [0, 0.5, -3], '1.42': [0, 0, 0]}},
            'body': {'rotation': {'0.0': [0, 0, 0], '0.5': [-8, 0, 0], '1.1': [-8, 0, 0], '1.2': [10, 0, 0], '1.42': [0, 0, 0]}},
            'head': {'rotation': {'0.0': [0, 0, 0], '0.5': [-24, 0, 0], '1.1': [-24, 0, 0], '1.2': [12, 0, 0], '1.42': [0, 0, 0]}},
            'jaw': {'rotation': {'0.0': [0, 0, 0], '0.4': [38, 0, 0], '1.2': [38, 0, 0], '1.42': [0, 0, 0]}},
            'tails': {'rotation': {'0.0': [0, 0, 0], '0.5': [-58, 0, 0], '1.1': [-58, 0, 0], '1.42': [0, 0, 0]}}}      # the tails point over the head at the bomb
    add('bijuu_bomb', 1.42, bomb)
    roar = {'root': {'rotation': keys(1.38, 12, lambda t: (-6 * abs(s(t / 2)), 0, 1.5 * s(6 * t)))},
            'head': {'rotation': {'0.0': [0, 0, 0], '0.3': [-30, 0, 0], '1.1': [-30, 0, 0], '1.38': [0, 0, 0]}},
            'jaw': {'rotation': {'0.0': [0, 0, 0], '0.3': [36, 0, 0], '1.1': [36, 0, 0], '1.38': [0, 0, 0]}},
            'left_wing': {'rotation': {'0.0': [0, 0, 0], '0.3': [0, 0, -30], '1.38': [0, 0, 0]}}, 'right_wing': {'rotation': {'0.0': [0, 0, 0], '0.3': [0, 0, 30], '1.38': [0, 0, 0]}}}
    roar.update(tails(1.38, 12, 12, speed=3.0, extra=(-18, 0, 0)))
    add('roar', 1.38, roar)
    add('transform', 1.15, {'root': {'scale': {'0.0': [0.15, 0.15, 0.15], '0.7': [1.08, 1.08, 1.08], '1.15': [1, 1, 1]},
                                     'rotation': {'0.0': [0, -180, 0], '0.8': [0, 0, 0]}},
                            'tails': {'rotation': {'0.0': [-40, 0, 0], '1.15': [0, 0, 0]}}})
    return {'format_version': '1.8.0', 'animations': A}


def main():
    os.makedirs(SRC + '/old', exist_ok=True)
    sheets = []
    only = sys.argv[1:]
    for key, build in BUILD.items():
        if only and key not in only: continue
        for kind, path in (('geo', f'{RES}/geo/bijuu/{key}.geo.json'), ('png', f'{RES}/textures/entity/bijuu/{key}.png'),
                           ('anim', f'{RES}/animations/bijuu/{key}.animation.json')):
            keep = f'{SRC}/old/{os.path.basename(path)}'
            if os.path.exists(path) and not os.path.exists(keep): shutil.copyfile(path, keep)      # the models before the redesign
        m = build()
        m.build()
        for root in (RES + '/geo/bijuu', SRC + '/geo'): write_json(f'{root}/{key}.geo.json', m.geo())
        for root in (RES + '/textures/entity/bijuu', SRC + '/textures'): write_png(f'{root}/{key}.png', m.atlas)
        for root in (RES + '/animations/bijuu', SRC + '/animations'): write_json(f'{root}/{key}.animation.json', animations(m))
        # drawn the way the game draws it (bone and cube rotations included): render_geo.py
        sheets.append(RG.sheet(f'{RES}/geo/bijuu/{key}.geo.json', f'{RES}/textures/entity/bijuu/{key}.png', (35, 145), size=300)[..., :3])
        print(key, m.size, len(m.cubes), 'cubes', m.tails, 'tails')
    from PIL import Image
    if only: return
    Image.fromarray(np.concatenate([np.concatenate(sheets[i:i + 2], axis=1) for i in range(0, len(sheets), 2)], axis=0)).save(SRC + '/previews/all_bijuu.png')


if __name__ == '__main__':
    main()
