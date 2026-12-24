"""The six Susanoo stages out of Blockbench cubes: one warrior, dressed further at every stage; users differ in colour and weapon only.
Coordinates of the .geo.json: -z ahead, +x its left, y up. The picture is not coloured: red = how bright (goes through the user's colour
ramp, client/SusanooColours), green = how much of the user's second colour (eyes, jewels, blades). 128 units = the entity's height."""
import math, os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "..", "..", "beasts"))
import beastkit, voxkit
from beastkit import rotm, unit, noise, fbm, angles, spline

HIP, WAIST, SHO, NECK, HEAD = 58, 62, 93, 99, 110
SX, L1, L2 = 22.0, 20.0, 20.0                       # shoulder, upper arm, forearm
# grip to point, in units of the body (it is 128 high), and how far the point lies above the grip's line
LONG = {"katana": 107, "straight": 107, "bolt": 107, "wave": 107, "totsuka": 112, "short": 73, "long": 125, "great": 121, "glaive": 112, "staff": 108, "lance": 112}
RISE = {"katana": 10, "long": 14, "short": 3, "great": 2, "glaive": 16, "totsuka": 13}
GAP = 15.0                                           # from the leading hand to the other one on a grip held in both


def tone(lum, var=26, scale=5, acc=0, alpha=255, wisp=0, seed=1):
    """Chakra: soft clouds, and bright wisps running upwards."""
    def f(c):
        q = c.p * np.array([1, .45, 1]); v = lum + var * (fbm(q, scale, seed) * 2 - 1)
        if wisp: v = v + wisp * np.clip((noise(c.p * np.array([1.3, .22, 1.3]), 3.2, seed + 5) - .6) * 3.2, 0, 1)
        o = np.zeros((len(c.p), 4)); o[:, 0] = v; o[:, 1] = acc; o[:, 3] = alpha
        return o
    return f


def lames(lum, h, dark=.55, seed=3):
    """Lacquered rows with cords, as on a samurai's plates."""
    base = tone(lum, 16, 6, seed=seed)
    def f(c):
        o = base(c); r = (c.p[:, 1] / h) % 1; o[:, 0] *= np.where(r < .16, dark, np.where(r > .84, 1.35, 1)); s = (c.p[:, 0] + c.p[:, 2]) / (h * 1.1) % 1
        o[:, 0] *= np.where((s < .16) & (r > .3) & (r < .7), 1.4, 1); return o
    return f


BONE, BONE_D = tone(205, 34, 4, wisp=40), tone(120, 24, 4)
SKIN, SKIN_L, SKIN_D = tone(122, 34, 7, wisp=80), tone(160, 30, 6, wisp=70), tone(78, 20, 5, wisp=30)
PLATE, PLATE_L, PLATE_D, RIM = tone(96, 18, 7), tone(138, 20, 7), tone(56, 12, 6), tone(208, 20, 5)
LAME, LAME_L = lames(104, 4.4), lames(134, 5)
CLOTH, CLOTH_D = tone(86, 26, 6, wisp=46, seed=8), tone(54, 16, 6, seed=9)
EYE, JEWEL, STEEL, STEEL_L = tone(235, 6, 4, 255), tone(210, 30, 3, 235), tone(176, 24, 6, 200, wisp=60), tone(250, 6, 4, 225)
DARK = tone(14, 6, 4)
FIRE = tone(170, 60, 5, wisp=90, alpha=200, seed=12)


class Body(voxkit.Beast):
    def __init__(s): super().__init__(1.5, 4); s.S = 1

    def b(s, bone, c, size, paint, rot=(0, 0, 0)):
        c = np.array(c, float); M = rotm(*rot); size = np.array(size, float)
        return s.solid(bone, c, M, size, paint)

    def both(s, bone, c, size, paint, rot=(0, 0, 0)):
        """The same on both sides; bone may hold %s for left/right."""
        for q, side in ((1, "left"), (-1, "right")):
            s.b(bone % side if "%s" in bone else bone, (c[0] * q, c[1], c[2]), size, paint, (rot[0], rot[1] * q, rot[2] * q))

    def rod(s, bone, pts, w, paint, flat=1.0, n=None, up=(0, 1, 0), taper=1.0):
        """A bent bar of n boxes through pts, width w (or w0..w1)."""
        P = spline(pts, 10); n = n or max(2, len(pts) * 2); Q = [P[int(round(i))] for i in np.linspace(0, len(P) - 1, n + 1)]; w0, w1 = w if isinstance(w, tuple) else (w, w)
        for i in range(n):
            T = unit(Q[i + 1] - Q[i]); Y = np.array(up, float); Y = np.array([0, 0, 1.]) if abs(unit(Y).dot(T)) > .97 else Y; Y = unit(Y - T * Y.dot(T)); X = np.cross(Y, T); f = (i + .5) / n; a = w0 + (w1 - w0) * f
            s.solid(bone, (Q[i] + Q[i + 1]) / 2, np.stack([X, Y, T], 1), (a, a * flat, np.linalg.norm(Q[i + 1] - Q[i]) + a * .25), paint)


def rig(m, stage):
    legs = stage >= 5
    m.bone("root", None, (0, 0, 0)); m.bone("aim", "root", (0, HIP, 0)); m.bone("chest", "aim", (0, WAIST, 0)); m.bone("head", "chest", (0, NECK, -1))
    for side, q in (("left", 1), ("right", -1)):
        if stage == 1 and q > 0: continue
        m.bone("arm_" + side, "chest", (SX * q, SHO, 0)); m.bone("forearm_" + side, "arm_" + side, (SX * q, SHO - L1, 0))
        m.bone("hand_" + side, "forearm_" + side, (SX * q, SHO - L1 - L2, 0))
        if stage >= 3: m.bone("sword_" + side, "hand_" + side, (SX * q, SHO - L1 - L2, 0))
        if legs: m.bone("leg_" + side, "root", (10.2 * q, HIP, 0)); m.bone("shin_" + side, "leg_" + side, (10.2 * q, HIP / 2 + 2, 0))
        if stage == 6: m.bone("wing_" + side, "chest", (7 * q, 91, 9)); m.bone("wing_tip_" + side, "wing_" + side, (40 * q, 112, 16))


def ribs(m, bone="chest"):
    for i in range(7): m.b(bone, (0, 62 + i * 5.2, 5.5 + 1.2 * math.sin(i / 6 * math.pi)), (5.4 - i * .1, 4.2, 5), BONE); m.b(bone, (0, 62.6 + i * 5.2, 9.2 + 1.2 * math.sin(i / 6 * math.pi)), (1.8, 2.6, 4), BONE_D, (24, 0, 0))
    for i in range(6):                                                                 # the pairs: out of the spine, round the side, down to the front
        y, w = 92 - i * 5.0, [13, 16, 17.5, 17.5, 16, 13][i]; end = 2.6 if i < 4 else 7
        for q in (1, -1): m.rod(bone, [(q * 2, y, 6), (q * w * .75, y + .5, 6.5), (q * w, y - 2, -1), (q * w * .8, y - 5, -9.5), (q * end, y - 6 + (i > 3) * 1.5, -12)], (3.4, 2.5), BONE, .95, 7)
    m.b(bone, (0, 80, -12.4), (4.6, 19, 2.6), BONE); m.b(bone, (0, 90, -12), (8, 4, 3), BONE); m.b(bone, (0, 68.6, -12.2), (2.6, 5, 2), BONE_D)
    for q in (1, -1):
        m.rod(bone, [(q * 2.5, 92, -11.4), (q * 11, 95, -8), (q * 20, 94.6, -1)], (3.4, 3.8), BONE, 1, 4)                 # collar bone
        m.b(bone, (q * 11.5, 88, 8.4), (11, 12, 2), BONE_D, (0, -q * 14, q * 12)); m.b(bone, (q * 13.5, 92.6, 9.6), (12, 2.4, 2.4), BONE, (0, -q * 14, q * 12))


def bone_arm(m, side, q):
    x = SX * q
    a, f, h = "arm_" + side, "forearm_" + side, "hand_" + side
    m.b(a, (x, 93, 0), (7, 7, 7), BONE); m.b(a, (x, 93, 0), (8.4, 4.4, 5), BONE); m.rod(a, [(x, 91, 0), (x + q * .8, 83, .6), (x, 75, 0)], (4.4, 3.8), BONE, 1, 4); m.b(a, (x, 74, 0), (7, 4, 5), BONE)
    for d in (1.7, -1.7): m.rod(f, [(x + d, 72.4, .4), (x + d * 1.3, 63, 0), (x + d * .9, 55.6, 0)], (2.8, 2.4), BONE, 1, 4)
    m.b(f, (x, 72.6, 1.6), (5.4, 3.4, 4), BONE); m.b(f, (x, 55, 0), (6, 3, 4), BONE_D)
    m.b(h, (x, 50.4, 0), (5.4, 4.4, 5.6), BONE_D)
    fingers(m, h, x, q, BONE, 1.7)


def fingers(m, h, x, q, paint, w):
    """A fist closed round a grip that runs along z."""
    for i in range(4):
        z = -3.6 + i * 2.3; m.b(h, (x + q * 3.2, 51.4, z), (w, 4.6, w + .2), paint); m.b(h, (x + q * 1.4, 48.2, z), (4.6, w, w + .2), paint); m.b(h, (x - q * 1.8, 49.8, z), (w, 3.6, w + .2), paint)
    m.b(h, (x - q * 3, 52.4, -3.6), (w + .3, 3, 4.4), paint, (30, 0, 0))


def skull(m):
    b = m.b; h = "head"
    b(h, (0, 102, 2.4), (4.6, 7, 4.6), BONE_D)
    b(h, (0, 114.6, .6), (16, 10, 17), BONE); b(h, (0, 116.4, .6), (13, 11, 15), BONE); b(h, (0, 115, 1), (17.6, 6.6, 12), BONE)                       # dome
    b(h, (0, 112.6, -8.6), (14.6, 2.8, 3), BONE); m.both(h, (4.4, 112.2, -9.4), (6.4, 2.2, 2.4), BONE, (0, 0, -14))                                    # frowning brow
    b(h, (0, 108.4, -5.6), (13, 7, 6), DARK); m.both(h, (3.7, 109, -8.7), (3.4, 2, .8), EYE, (0, 0, -12)); b(h, (0, 108.6, -8.9), (2.2, 5, 1.6), BONE); b(h, (0, 105.8, -8.9), (2.6, 1.8, .9), DARK)
    m.both(h, (6.6, 105.9, -5.6), (3.2, 4, 7), BONE, (0, 14, 0)); b(h, (0, 103.8, -6.8), (9.4, 3, 5), BONE)
    for i in range(6): b(h, (-3.9 + i * 1.56, 101.9, -8.9), (1.2, 1.9, .9), RIM)
    b(h, (0, 98.5, -6.8), (9.4, 2.6, 5), BONE); m.both(h, (5.9, 100.6, -3.6), (2.2, 6, 8), BONE, (12, 0, 0))
    for i in range(6): b(h, (-3.9 + i * 1.56, 100.2, -8.9), (1.2, 1.5, .8), RIM)


def flesh(m, arms=True):
    c = "chest"
    m.b(c, (0, 70, 0), (23, 17, 13), SKIN); m.b(c, (0, 70, 0), (19, 17.6, 16), SKIN); m.b(c, (0, 86, .6), (36, 15, 16), SKIN); m.b(c, (0, 85, .6), (30, 18, 18), SKIN); m.b(c, (0, 78, .4), (31, 9, 15), SKIN)
    m.both(c, (7.4, 87, -8.6), (14, 9.6, 3), SKIN_L, (-8, -10, 4)); m.both(c, (12.4, 95.6, 1), (15, 5, 10), SKIN_L, (0, 0, 20))                       # chest, neck muscle
    for i in range(3): m.both(c, (3.3, 78 - i * 5.2, -8.4 + i * .1), (6, 4.4, 2), SKIN_L)
    m.both(c, (9.4, 73, -6.4), (4, 14, 3), SKIN_D, (0, -28, -8)); m.both(c, (8, 85, 9.6), (13, 15, 2.6), SKIN_L, (6, 8, 0)); m.b(c, (0, 80, 9.2), (2, 30, 1.4), SKIN_D)
    m.b(c, (0, 99, 1), (10, 8, 10), SKIN)
    if arms:
        for side, q in (("left", 1), ("right", -1)): flesh_arm(m, side, q)


def flesh_arm(m, side, q, bare=True):
    x = SX * q; a, f, h = "arm_" + side, "forearm_" + side, "hand_" + side
    m.b(a, (x, 92.4, 0), (12, 11, 12), SKIN_L if bare else SKIN); m.b(a, (x, 92, 0), (13.4, 8, 10), SKIN); m.b(a, (x, 83, 0), (9.6, 15, 10.4), SKIN); m.b(a, (x + q * .6, 83.6, -1.8), (7, 9, 9), SKIN_L); m.b(a, (x, 74.6, .2), (8, 5, 8.4), SKIN)
    m.b(f, (x, 66, 0), (9.4, 11, 9.4), SKIN); m.b(f, (x + q * .5, 67.4, .4), (10.4, 7, 8), SKIN_L); m.b(f, (x, 57, 0), (7.4, 8, 7.4), SKIN)
    m.b(h, (x, 50.6, 0), (7, 5.6, 8.6), SKIN); fingers(m, h, x, q, SKIN_L, 2.2)


def face(m):
    """Stage 3: a demon of bare muscle."""
    b, h = m.b, "head"
    b(h, (0, 111, .6), (16, 18, 16), SKIN); b(h, (0, 113, .6), (17.4, 12, 13), SKIN); b(h, (0, 119, 1.4), (12, 5, 12), SKIN)
    b(h, (0, 113.6, -8.2), (15, 3.2, 3), SKIN_L); m.both(h, (4.3, 113.4, -9.6), (7, 2.4, 2.4), SKIN_L, (0, 0, -16)); m.both(h, (4, 110.6, -8.5), (5, 3, 1.2), DARK, (0, 0, -12)); m.both(h, (4, 110.6, -9.1), (3.6, 1.6, .8), EYE, (0, 0, -12))
    b(h, (0, 109.4, -9.4), (3, 6, 3), SKIN_L, (14, 0, 0)); m.both(h, (5.6, 106.6, -7.4), (4.6, 4, 3.6), SKIN_L, (0, 14, 0)); b(h, (0, 103.6, -7.9), (9.6, 3.6, 1.6), DARK)
    for i in range(6): b(h, (-3.6 + i * 1.44, 104.6, -8.7), (1.1, 1.8 + (i in (1, 4)) * 1.4, .8), RIM); b(h, (-3.6 + i * 1.44, 102.7, -8.6), (1.1, 1.4, .7), RIM)
    b(h, (0, 100.6, -6), (10.4, 3.4, 6), SKIN_L); m.both(h, (8.8, 110, .6), (2, 5, 4), SKIN_L, (0, 0, -10))
    for q in (1, -1): m.rod(h, [(q * 6, 118, -4), (q * 10, 122, -3), (q * 11, 127.4, 1)], (4, 1), BONE, 1, 4)
    for i in range(7):                                                                  # a mane of chakra
        t = (i - 3) / 3; m.rod(h, [(t * 6, 119 - abs(t) * 2, 4), (t * 10, 121 - abs(t) * 5, 10), (t * 13, 112 - abs(t) * 3, 16), (t * 12, 101, 18)], (4.6, 1.4), SKIN_D if i % 2 else SKIN, .6, 5)


def cuirass(m, grand):
    b, c = m.b, "chest"
    b(c, (0, 86.4, -.2), (35, 15, 20), PLATE); b(c, (0, 85, -.2), (31, 19, 21.4), LAME); b(c, (0, 75.4, 0), (27, 10, 18.6), LAME); b(c, (0, 67.6, 0), (25, 8, 17), PLATE_D)
    m.both(c, (8.2, 87.6, -10.6), (14.6, 10.4, 2.4), PLATE_L, (-7, -8, 4)); m.both(c, (8.2, 93.2, -10.3), (15.6, 1.5, 2.6), RIM, (-7, -8, 4)); m.both(c, (8.2, 82, -11.3), (13.6, 1.3, 2), RIM, (-7, -8, 4))
    b(c, (0, 87.4, -12), (4.6, 4.6, 2.2), RIM, (0, 0, 45)); b(c, (0, 87.4, -13), (2.9, 2.9, 1.4), JEWEL, (0, 0, 45))
    for i in range(3): m.both(c, (6.2, 78.6 - i * 4.4, -10 + i * .4), (11.6, 3.7, 1.8), PLATE_L if i % 2 else PLATE, (-6, -10, 0))
    b(c, (0, 64.4, 0), (27.6, 4, 19.4), CLOTH_D); b(c, (0, 64.4, 0), (28.2, 1.5, 20), RIM); b(c, (0, 64.4, -10.4), (7, 5.4, 2), PLATE_L); b(c, (0, 64.4, -11.6), (3, 3, 1), JEWEL, (0, 0, 45))
    m.both(c, (9, 84, 10.6), (16, 16, 2), LAME_L, (5, 6, 0)); b(c, (0, 84, 11.4), (3, 26, 2), RIM)
    b(c, (0, 97.4, .6), (18, 5, 15), PLATE_D); b(c, (0, 99.4, .6), (20, 1.6, 16.6), RIM); m.both(c, (13.6, 96.6, 0), (12, 2.6, 13), PLATE_L, (0, 0, 16))
    for side, q in (("left", 1), ("right", -1)): armour_arm(m, side, q, grand)


def armour_arm(m, side, q, grand):
    x = SX * q; a, f, h = "arm_" + side, "forearm_" + side, "hand_" + side
    flesh_arm(m, side, q, False)
    m.b(a, (x + q * .8, 98, 0), (16, 4, 17), PLATE_L, (0, 0, q * 18)); m.b(a, (x + q * 1, 100.2, 0), (13, 1.4, 14.6), RIM, (0, 0, q * 18))
    n = 5 if grand else 4                                                               # hanging shoulder plates, each row further out
    for i in range(n):
        m.b(a, (x + q * (7.2 + i * 1.25), 95.6 - i * 4.0, 0), (2.2, 4.8, 18 + i * 1.1), PLATE if i % 2 else PLATE_L, (0, 0, -q * 15)); m.b(a, (x + q * (8 + i * 1.25), 93.5 - i * 4.0, 0), (2, 1.0, 18.6 + i * 1.1), RIM, (0, 0, -q * 15))
    m.b(a, (x, 77.6, 0), (10.8, 5, 11.4), CLOTH_D)
    m.b(f, (x, 72.6, .4), (9.6, 4.6, 10.6), PLATE_L); m.b(f, (x, 72.6, 5.4), (4.6, 4.6, 2.6), RIM, (0, 0, 45))
    m.b(f, (x, 62.6, 0), (11, 13, 11), LAME); m.b(f, (x + q * 5, 62.8, 0), (2.4, 14, 8), PLATE_L); m.b(f, (x, 69.4, 0), (12, 1.6, 12), RIM); m.b(f, (x, 56.2, 0), (12, 1.8, 12), RIM); m.b(f, (x + q * 6.4, 63, 0), (1, 5, 5), JEWEL, (45, 0, 0))
    m.b(h, (x + q * 3.4, 52, 0), (2, 5.4, 9), PLATE_L)


def kabuto(m, hood):
    """The helm of stages 4 and 5: a mask, a neck guard of rows, a crescent."""
    b, h = m.b, "head"
    b(h, (0, 110.4, .4), (15.4, 17, 15.4), SKIN_D); b(h, (0, 118.4, .8), (18.4, 5.6, 18.6), PLATE); b(h, (0, 121.6, .8), (14.8, 4, 15), PLATE_L); b(h, (0, 124, .8), (9, 2.4, 9), PLATE); b(h, (0, 125.6, .8), (3.4, 2.6, 3.4), RIM)
    for i in range(5): b(h, (-6.6 + i * 3.3, 120.8, .8), (.9, 6, 17.6 - abs(i - 2) * 1.6), RIM)
    b(h, (0, 116.2, -9.6), (19.4, 2, 5), PLATE_L, (16, 0, 0)); b(h, (0, 115.4, -11.6), (19.8, 1.1, 1.4), RIM, (16, 0, 0))
    for i in range(3):                                                                  # neck guard
        m.both(h, (10.6 + i * 1.5, 113.4 - i * 3.7, 1.6), (2, 4.4, 15 + i), PLATE if i % 2 else PLATE_L, (0, 0, -17)); m.both(h, (11.3 + i * 1.5, 111.4 - i * 3.7, 1.6), (1.8, .9, 15.6 + i), RIM, (0, 0, -17))
        b(h, (0, 113 - i * 3.7, 9.8 + i * 1.5), (20 + i * 2.6, 4.4, 2), PLATE if i % 2 else PLATE_L, (17, 0, 0)); b(h, (0, 111 - i * 3.7, 10.5 + i * 1.5), (20.6 + i * 2.6, .9, 1.8), RIM, (17, 0, 0))
    b(h, (0, 111.6, -8), (13.6, 4, 1.6), DARK); m.both(h, (3.9, 111.7, -9), (4.4, 1.7, .9), EYE, (0, 0, -13)); m.both(h, (4.4, 113.8, -9), (7, 1.8, 2), PLATE_L, (0, 0, -14))
    b(h, (0, 105.4, -7.6), (13.4, 8, 3.4), PLATE_L); b(h, (0, 109, -9.8), (2.6, 5, 3), PLATE_L, (12, 0, 0)); b(h, (0, 104.4, -9.6), (9, 3, 1), DARK); m.both(h, (6, 106.4, -8.6), (3.4, 5, 2.4), PLATE, (0, 18, 0))
    for i in range(5): b(h, (-3.2 + i * 1.6, 105.2, -10.2), (1.1, 1.6 + (i in (0, 4)) * 1.2, .8), RIM); b(h, (-3.2 + i * 1.6, 103.5, -10.1), (1.1, 1.3, .7), RIM)
    b(h, (0, 101, -6.8), (8, 2.6, 4.4), PLATE)
    if not hood:
        b(h, (0, 118.6, -10.2), (5, 5, 1.8), RIM, (0, 0, 45)); b(h, (0, 118.6, -11.2), (3, 3, 1.2), JEWEL, (0, 0, 45))
        for q in (1, -1): m.rod(h, [(q * 1.6, 119, -10), (q * 8, 121, -10), (q * 13, 126, -9), (q * 14, 134, -8)], (3.4, 1.0), RIM, .45, 6, (0, 0, 1))
    else:                                                                              # the yamabushi's cowl over it, and the small cap on the brow
        b(h, (0, 121.6, 2.2), (22.6, 7, 21), CLOTH); b(h, (0, 125.6, 2.6), (17.6, 4, 17), CLOTH); b(h, (0, 128, 4), (10, 3, 11), CLOTH); m.both(h, (12, 112.6, 3.4), (3, 17, 18), CLOTH, (0, 0, -7)); b(h, (0, 113, 13), (24, 20, 3), CLOTH, (8, 0, 0))
        b(h, (0, 119.6, -9.6), (22.6, 2.4, 2.6), RIM); m.both(h, (11.8, 111.4, -6.4), (2.6, 16, 2), RIM, (0, 0, -7)); b(h, (0, 123.4, -10.4), (5.6, 5, 4), PLATE_D); b(h, (0, 126.4, -10.4), (3.4, 2, 2.8), RIM)


def tengu(m):
    """Stage 6: the long-nosed mountain spirit under a tall winged helm."""
    b, h = m.b, "head"
    b(h, (0, 110, .6), (15.6, 18, 15.6), SKIN_D)
    b(h, (0, 105.6, -7.2), (13, 9.6, 3.6), PLATE_L); b(h, (0, 111.8, -7.9), (13.8, 4.4, 1.8), DARK); m.both(h, (4, 111.7, -9.1), (4.8, 1.8, .9), EYE, (0, 0, -15)); m.both(h, (4.6, 114, -9.4), (7.6, 2.2, 2.6), RIM, (0, 0, -17)); b(h, (0, 113.8, -9), (3, 3, 2), PLATE_L)
    m.rod(h, [(0, 109.6, -8.4), (0, 109.2, -13), (0, 110, -18), (0, 111.6, -21.4)], (3.8, 1.8), PLATE_L, 1, 5)                                         # the nose
    m.both(h, (5.4, 107.6, -9), (4.4, 3.6, 2.2), PLATE_L, (0, 16, 0)); b(h, (0, 103.8, -9.4), (9.4, 3.2, 1), DARK); m.both(h, (3.6, 105.9, -10), (5, 1.6, 1.4), RIM, (0, 0, -16))
    for i in range(6): b(h, (-3.4 + i * 1.36, 104.7, -10.1), (1, 1.4 + (i in (0, 5)) * 1.7, .8), RIM)
    b(h, (0, 100.8, -7.6), (8.6, 3, 4.4), PLATE_L); m.rod(h, [(0, 100, -9), (0, 95, -11.4), (0, 88, -11.8)], (4.4, 1.2), RIM, .7, 5)                    # beard
    m.both(h, (3.2, 97.4, -9.4), (1.8, 6, 1.8), RIM, (-10, 0, 8))
    b(h, (0, 118, .8), (19, 5.4, 19), PLATE); b(h, (0, 116, -9.4), (20, 2, 4.6), PLATE_L, (14, 0, 0)); b(h, (0, 115.4, -11.5), (20.6, 1.2, 1.4), RIM, (14, 0, 0))
    b(h, (0, 122, 1), (15.6, 4.4, 15.6), PLATE_L); b(h, (0, 125.4, 1.4), (12, 4, 12), PLATE); b(h, (0, 129, 1.8), (8, 5, 8), PLATE_L); b(h, (0, 133, 2.2), (4.4, 5, 4.4), RIM)                                                 # the peak
    for i in range(3): b(h, (0, 120.4 + i * 4, .8 + i * .4), (19.8 - i * 3.6, 1, 19.8 - i * 3.6), RIM)
    b(h, (0, 119.6, -10.4), (6, 6, 2), RIM, (0, 0, 45)); b(h, (0, 119.6, -11.6), (3.8, 3.8, 1.4), JEWEL, (0, 0, 45))
    for q in (1, -1):
        m.rod(h, [(q * 9, 117, -5), (q * 15, 121, -4), (q * 19, 128, -1), (q * 18.6, 138, 4)], (5.4, 1.2), RIM, .5, 7, (0, 0, 1)); m.rod(h, [(q * 9.4, 115, 0), (q * 16, 117, 3), (q * 21, 122, 8)], (4, 1.2), PLATE_L, .5, 5, (0, 0, 1))
        for i in range(4): m.b(h, (q * (10.6 + i * 1.4), 112.6 - i * 3.8, 2), (2, 4.6, 15.4 + i), PLATE if i % 2 else PLATE_L, (0, 0, -q * 17)); m.b(h, (q * (11.3 + i * 1.4), 110.5 - i * 3.8, 2), (1.8, .9, 16 + i), RIM, (0, 0, -q * 17))
        m.rod(h, [(q * 8, 104, -6.6), (q * 10, 97, -8.8), (q * 9.6, 88, -10)], (2.2, 1.2), RIM, 1, 5)
    for i in range(4): b(h, (0, 112.6 - i * 3.8, 10.2 + i * 1.5), (21 + i * 2.6, 4.6, 2), PLATE if i % 2 else PLATE_L, (17, 0, 0)); b(h, (0, 110.5 - i * 3.8, 10.9 + i * 1.5), (21.6 + i * 2.6, .9, 1.8), RIM, (17, 0, 0))


def tassets(m, rows):
    """The apron of plates hanging off the belt."""
    for k, (x, z, yaw, w) in enumerate([(0, -10.4, 0, 9), (9.6, -8.8, -24, 9), (-9.6, -8.8, 24, 9), (14.2, 0, -90, 10), (-14.2, 0, 90, 10), (8.4, 9.6, 196, 10), (-8.4, 9.6, 164, 10)]):
        n = unit(rotm(0, yaw, 0) @ np.array([0, 0, -1.])); bone = "skirt_%d" % k; m.bone(bone, "aim", (x, 62, z))
        for i in range(rows):
            c = np.array([x, 60.4 - i * 4.3, z]) + n * (i * .85 + .4); m.b(bone, c, (w + i * .55, 4.9, 1.8), PLATE if i % 2 else PLATE_L, (-9, yaw, 0)); m.b(bone, c + n * .5 + np.array([0, -2.1, 0]), (w + .4 + i * .55, .9, 1.7), RIM, (-9, yaw, 0))


def legs(m, grand):
    first = len(m.solids)
    m.b("root", (0, 58, 0), (24, 10, 15), CLOTH_D)
    for side, q in (("left", 1), ("right", -1)):
        x = 8.5 * q; l, s = "leg_" + side, "shin_" + side
        m.b(l, (x, 50, 0), (14.4, 18, 15), CLOTH); m.b(l, (x + q * .6, 40, 0), (16.4, 12, 16.4), CLOTH); m.b(l, (x + q * .4, 34.6, 0), (14.6, 4, 14.6), CLOTH_D)
        for i in range(3): m.b(l, (x + q * (7.2 + .5 * i), 53 - i * 5, 0), (2, 5.8, 13 + i), PLATE if i % 2 else PLATE_L, (0, 0, -q * 5)); m.b(l, (x + q * .4, 50 - i * 4.6, -7.9 - .3 * i), (11 + i, 5, 1.8), LAME, (-4, 0, 0)); m.b(l, (x + q * .4, 47.8 - i * 4.6, -8.5 - .3 * i), (11.4 + i, .9, 1.7), RIM, (-4, 0, 0))
        m.b(s, (x, 32, -1.4), (11.6, 7.6, 13), PLATE_L); m.b(s, (x, 32.6, -8.6), (6, 6, 2.6), RIM, (0, 0, 45)); m.b(s, (x, 32.6, -9.8), (3.4, 3.4, 1.4), JEWEL, (0, 0, 45))
        m.b(s, (x, 20, .8), (10.6, 20, 11.4), CLOTH_D); m.b(s, (x, 20.6, -4.4), (10, 18, 3.4), PLATE); m.b(s, (x, 20.6, -6.2), (3, 18, 1.6), RIM);
        for d in (1, -1): m.b(s, (x + d * 5.4, 20.6, 0), (1.8, 17, 9), PLATE_L)
        for i in range(2): m.b(s, (x, 26 - i * 11, 0), (12.6, 1.8, 13), RIM)
        m.b(s, (x, 7, -1), (11, 6, 14), PLATE); m.b(s, (x, 3, -4), (12, 6, 21), PLATE_D); m.b(s, (x, 5, -7), (10.4, 4, 13), PLATE_L, (10, 0, 0)); m.b(s, (x, 1.1, -4), (12.8, 2.2, 22), RIM)
        for d in (-3.6, 0, 3.6): m.b(s, (x + d, 2.4, -15.4), (2.8, 3.6, 3.6), PLATE_L)
        if grand: m.b(s, (x, 11, 7.4), (6, 8, 3), RIM, (18, 0, 0))
    for p in m.solids[first + 1:]:
        x = 8.5 if p["c"][0] > 0 else -8.5; p["c"] = np.array([x * 1.2 + (p["c"][0] - x) * 1.22, p["c"][1], p["c"][2] * 1.18]); p["size"] = p["size"] * [1.22, 1, 1.18] if abs(p["M"][1, 1]) > .9 else p["size"] * 1.2


def cloak(m):
    """Stage 5: the mountain monk's coat hanging from the shoulders."""
    for k in range(5):
        t = (k - 2) / 2; bone = "cape_%d" % k; m.bone(bone, "chest", (t * 15, 97, 10 - abs(t) * 3)); m.bone(bone + "b", bone, (t * 18, 66, 14 - abs(t) * 3))
        for i in range(8):
            w = 10.6 + i * .7; m.b(bone if i < 4 else bone + "b", (t * (15 + i * 1.1), 93 - i * 8.2, 11.4 + i * .75 - abs(t) * (3 - i * .1)), (w, 9, 2.2 + (k % 2) * .4), CLOTH if (k + i) % 2 else tone(98, 26, 6, wisp=46, seed=8), (4, -t * 16, 0))
        m.b(bone + "b", (t * 23.6, 30.4, 17.6 - abs(t) * 2.3), (16, 1.8, 3), RIM, (4, -t * 16, 0))
    m.both("chest", (12, 97.4, 5), (18, 4, 14), CLOTH, (0, 0, 14)); m.both("chest", (12, 91, -10.8), (5, 18, 2.6), CLOTH, (-4, -10, 10)); m.both("chest", (9.4, 91, -12), (1.4, 18.6, 1.6), RIM, (-4, -10, 10))
    for i in range(6): m.both("chest", (10.6 - i * 1.5, 95 - i * 3.4, -12.6), (2.8, 2.8, 2.6), JEWEL if i % 3 == 0 else RIM)                               # the monk's beads


def wings(m):
    for side, q in (("left", 1), ("right", -1)):
        w, t = "wing_" + side, "wing_tip_" + side
        m.rod(w, [(q * 5, 90, 8), (q * 18, 98, 13), (q * 40, 112, 16)], (7.4, 5.4), PLATE_L, .8, 6); m.rod(t, [(q * 40, 112, 16), (q * 60, 122, 18), (q * 80, 124, 20)], (5.4, 2.6), PLATE_L, .8, 6)
        m.b(w, (q * 40, 112, 16), (7, 7, 7), RIM, (0, 0, 45)); m.b(w, (q * 40, 112, 12), (3.6, 3.6, 2), JEWEL, (0, 0, 45))
        def feather(bone, a, d, ln, wd, paint):
            d = unit(d); a = np.array(a, float); X = unit(np.cross(d, [0, 0, 1.])); Z = np.cross(X, d); M = np.stack([X, -d, Z * -1], 1); M = np.stack([X, -d, np.cross(X, -d)], 1)
            for i, (f0, f1, k) in enumerate(((0, .4, .82), (.36, .74, 1), (.7, .9, .74), (.88, 1, .4))): m.solid(bone, a + d * ln * (f0 + f1) / 2, M, (wd * k, ln * (f1 - f0), 1.5 + .2 * (i % 2)), paint)
            m.solid(bone, a + d * ln * .42, M, (.9, ln * .84, 2.3), RIM)
        for i in range(6): f = i / 5; feather(w, (q * (8 + 31 * f), 91 + 20.4 * f, 12.6 + 4 * f), (q * (.10 + .10 * f), -1, .10), 40 + 14 * f, 8.6, CLOTH if i % 2 else SKIN)
        for i in range(8): f = i / 7; feather(t, (q * (44 + 35 * f), 113.6 + 10 * f, 17 + 3 * f), (q * (.22 + 1.05 * f ** 1.4), -1 + .72 * f ** 1.6, .12), 56 - 9 * f, 8.8, SKIN if i % 2 else CLOTH)
        for i in range(6): f = i / 5; feather(w, (q * (8 + 31 * f), 93 + 20 * f, 9.6 + 4.4 * f), (q * (.16 + .1 * f), -1, .06), 21, 8, SKIN_L if i % 2 else SKIN)
        for i in range(6): f = i / 5; feather(t, (q * (45 + 30 * f), 115 + 9 * f, 14.6 + 3 * f), (q * (.3 + .8 * f), -1 + .5 * f, .06), 24 - 4 * f, 8, SKIN_L if i % 2 else SKIN)


def flames(m, stage):
    """The lower half of stages 1-4 is fire; the later ones only burn at the shoulders."""
    if 1 < stage <= 4:
        for k in range(12):
            a = 2 * math.pi * k / 12; x, z = math.cos(a), math.sin(a) * .82; bone = "flame_%d" % k; m.bone(bone, "aim", (x * 9, 65, z * 9)); drop = (0, 5, 2)[k % 3]
            m.rod(bone, [(x * 9, 67, z * 9), (x * 13, 60, z * 13), (x * (15 + k % 2 * 2), 54, z * (15 + k % 2 * 2)), (x * (18 + k % 3 * 2), 50.4 + drop, z * (18 + k % 3 * 2))], (8.4, 1.6), FIRE, .42, 6, (x, .2, z))
    if stage > 1:
        for q, side in ((1, "left"), (-1, "right")):
            for k in range(3):
                bone = "lick_%s%d" % (side, k); x = q * (13 + 4 * k); m.bone(bone, "chest", (x, 98, 6))
                m.rod(bone, [(x, 96, 6), (x + q * 2.4, 104 + 2 * k, 9), (x + q * (1 + k), 112 + 3 * (k % 2), 10)], (5, .8), FIRE, .5, 4)


# ------------------------------------------------------------------ what they hold. Gripped at the hand's middle, along -z (left: the same).
def grip(m, bone, x, guard="round", long=0):
    y = 50
    m.b(bone, (x, y, 1 + long / 2), (2.7, 3.1, 19 + long), CLOTH_D); [m.b(bone, (x, y, -5 + i * 3.4), (3.1, 3.5, 1), RIM) for i in range(4 + int(long // 3.4))]; m.b(bone, (x, y, 11 + long), (3.6, 4.2, 2.4), RIM)
    if guard == "round": m.b(bone, (x, y, -8.4), (12, 8, 2), RIM); m.b(bone, (x, y, -8.4), (8, 12, 2), RIM)


def edge(m, bone, x, f, w, n, L, thick=2.0, z0=-9):
    """A blade in n pieces out to L; f(t) = how far it bends up (y) at t 0..1. Cutting edge below."""
    w *= 1.1; pts = [np.array([x, 50 + f(i / n), z0 - (L + z0) * i / n]) for i in range(n + 1)]
    for i in range(n):
        T = unit(pts[i + 1] - pts[i]); X = np.array([1., 0, 0]); Y = np.cross(T, X); Y = Y if Y[1] > 0 else -Y; M = np.stack([X, Y, np.cross(X, Y)], 1); ln = np.linalg.norm(pts[i + 1] - pts[i]) + .5; c = (pts[i] + pts[i + 1]) / 2
        k = 1 if i < n - 2 else .8 if i < n - 1 else .5; m.solid(bone, c, M, (thick, w * k, ln), STEEL); m.solid(bone, c - Y * w * k * .42, M, (thick * .5, w * .42 * k, ln), STEEL_L)
        m.solid(bone, c + Y * w * k * .5, M, (thick * 1.25, 1.1, ln), RIM)


def weapons(m, side, names):
    q = 1 if side == "left" else -1; x = SX * q; hand = "sword_" + side; y = 50
    for name in names:
        w = "w_%s_%s" % (name, side); m.bone(w, hand, (x, y, 0)); L, up = LONG.get(name), RISE.get(name, 0)
        if name == "katana": grip(m, w, x, long=11); edge(m, w, x, lambda t: up * t * t, 6.4, 12, L)
        elif name == "long": grip(m, w, x, long=13); edge(m, w, x, lambda t: up * t * t, 7, 14, L)
        elif name == "straight": grip(m, w, x, "none", 11); m.b(w, (x, y, -8.6), (4.4, 16, 2.6), RIM); m.b(w, (x, y, -9.4), (5.4, 4.4, 4), JEWEL); edge(m, w, x, lambda t: 0, 7.6, 10, L)
        elif name == "short": grip(m, w, x); edge(m, w, x, lambda t: up * t, 7.6, 7, L)
        elif name == "great": grip(m, w, x, "none", 13); m.b(w, (x, y, -9), (5, 21, 4), RIM); edge(m, w, x, lambda t: up * t, 16, 9, L, 3.4)
        elif name == "wave": grip(m, w, x, "none"); m.b(w, (x, y, -8.6), (4.4, 13, 3), RIM); m.b(w, (x, y, -8.6), (6, 5, 4), JEWEL); edge(m, w, x, lambda t: 3.6 * math.sin(t * math.pi * 6) * (1 - .5 * t), 7, 24, L)
        elif name == "bolt": grip(m, w, x, long=11); edge(m, w, x, lambda t: 5 * abs((t * 4) % 2 - 1) - 5 * (1 - t), 6.8, 12, L)
        elif name == "glaive":
            m.b(w, (x, y, -13), (3, 3, 82), CLOTH_D); [m.b(w, (x, y, -50 + i * 12), (3.7, 3.7, 1.6), RIM) for i in range(7)]; m.b(w, (x, y, -48), (6, 9, 3), RIM); edge(m, w, x, lambda t: up * t * t, 11, 9, L, 2.6, -49); m.b(w, (x, y, 28), (4.4, 4.4, 5), RIM)
        elif name == "staff":                                                          # the monk's ringed staff
            m.b(w, (x, y, -24), (3, 3, 112), CLOTH_D); [m.b(w, (x, y, -72 + i * 14), (3.9, 3.9, 1.8), RIM) for i in range(8)]; m.b(w, (x, y, 31), (4.2, 4.2, 3), RIM)
            for d in (1, -1): m.rod(w, [(x, y, -78), (x, y + d * 12, -84), (x, y + d * 11, -96), (x, y, -103)], 3, RIM, 1, 7, (1, 0, 0)); m.rod(w, [(x + 2.6, y + d * 11, -87), (x + 2.6, y + d * 16.6, -84), (x + 2.6, y + d * 13.4, -79)], 1.8, STEEL_L, 1, 5, (1, 0, 0))
            m.b(w, (x, y, -91), (2.6, 3, 24), STEEL); m.b(w, (x, y, -104.5), (2.4, 5, 7), STEEL_L)
        elif name == "totsuka":                                                         # a blade of liquid flame poured out of a gourd
            m.b(w, (x, y, 3), (3.2, 3.4, 12), CLOTH_D); m.b(w, (x, y, 11), (9, 9, 8), PLATE_L); m.b(w, (x, y, 11), (7, 11, 6), PLATE_L); m.b(w, (x, y, 6.4), (5.6, 5.6, 3), RIM); m.b(w, (x, y, 18), (6, 6, 7), PLATE_L); m.b(w, (x, y, -6), (7, 7, 5), RIM)
            edge(m, w, x, lambda t: up * t ** 1.6 + 1.7 * math.sin(t * 17) * (1 - t), 9.4, 18, L, 2.8, -7)
            for i in range(9): t = (i + .5) / 9; m.b(w, (x, y + 6 + up * t ** 1.6, -13 - 91 * t), (2, 6.4 - 2.6 * t, 8), STEEL_L, (34, 0, 0))
        elif name == "lance":                                                           # Shisui's drill
            m.b(w, (x, y, 4), (3.6, 3.6, 46), CLOTH_D); m.b(w, (x, y, 27), (6, 6, 3), RIM); m.b(w, (x, y, 9), (4.4, 4.4, 2), RIM); m.b(w, (x, y, -18), (20, 20, 4), RIM)
            for i in range(16): t = i / 16; r = 17 * (1 - t) ** .8 + 1.5; m.b(w, (x, y, -22.6 - i * 5.75), (r, r, 6.1), STEEL if i % 2 else STEEL_L, (0, 0, i * 24))
        elif name == "mirror":                                                          # the Yata mirror, from the shoulder to the knee; it hangs below the hand that holds it
            R, down, off = (31, 17, 8) if m.stage > 4 else (23, 1, 14); o = np.array([x + q * off, y - down, -2]); d = w + "_disc"; m.bone(d, w, o); f = R / 31
            at = lambda r, a, out: o + np.array([q * out, math.sin(a) * r * f, math.cos(a) * r * f])
            for k in range(4): m.b(d, o, (2.4, 58 * f, 24.2 * f), PLATE, (k * 45, 0, 0))
            for k in range(16): a = k * math.pi / 8; m.b(d, at(29, a, .9), (5, 4.6 * f, 12.4 * f), RIM, (math.degrees(a) + 90, 0, 0)); m.b(d, at(29, a + math.pi / 16, 1.8), (5, 2.6 * f, 3.4 * f), JEWEL, (math.degrees(a) + 90, 0, 0))
            for k in range(12): a = k * math.pi / 6; m.b(d, at(9.4, a, 1.7), (1.8, 1.7 * f, 5.4 * f), RIM, (math.degrees(a) + 90, 0, 0))
            for k in range(3): m.b(d, o + np.array([q * 1.6, 0, 0]), (3, 9.4 * f, 5.4 * f), JEWEL, (k * 60, 0, 0))
            for k in range(3):                                                          # three commas chasing each other round the middle
                a = k * 2 * math.pi / 3 + math.pi / 2; [m.b(d, at(17.6, a, 1.9), (2.8, 9.6 * f, 4 * f), STEEL_L, (j * 45 + 10, 0, 0)) for j in range(4)]
                m.rod(d, [tuple(at(r, a + e, 1.9)) for r, e in ((20.4, .10), (22.8, .42), (23.4, .74), (22.6, 1.10))], (6.6 * f, 1.2 * f), STEEL_L, .4 / f, 7, (1, 0, 0))
            m.b(w, (x + q * (off - 3), y, 0), (5, 5, 5), CLOTH_D)
        elif name == "arrow":                                                           # nocked at the hand; drawn only while the bow is (AvatarGeoModel), then flying (SusanooAvatarRenderer.shot)
            m.b(w, (x, y, -39), (2.4, 2.4, 80), STEEL); m.b(w, (x, y, -39), (1.3, 3.6, 76), STEEL_L); m.b(w, (x, y, -75), (4.4, 4.4, 3), RIM); m.b(w, (x, y, 0), (3.4, 3.4, 2.4), RIM)
            for i, (z, h) in enumerate(((-79, 13), (-84, 10), (-89, 6.6), (-93.4, 3))): m.b(w, (x, y, z), (2.6, h, 5.4), STEEL if i % 2 else STEEL_L); m.b(w, (x, y, z), (h * .62, 2, 5.4), STEEL_L if i % 2 else STEEL)
            for d in (1, -1): m.b(w, (x, y + d * 7, -74), (1.8, 6, 3), RIM, (d * 40, 0, 0)); [(m.b(w, (x, y + d * (3.4 + k * .5), -5 - k * 5), (1.2, 6 - k, 6), PLATE_L, (d * 24, 0, 0)), m.b(w, (x + d * (3.4 + k * .5), y, -5 - k * 5), (6 - k, 1.2, 6), PLATE_L, (0, -d * 24, 0))) for k in range(3)]
        elif name == "bow":
            g = 1.3 if m.stage > 4 else 1; m.bone(w + "_string", w, (x, y, 6))
            for d in (1, -1): m.rod(w, [(x, y, -3), (x, y + d * 12 * g, -7), (x, y + d * 25 * g, -3), (x, y + d * 34 * g, 6), (x, y + d * 37 * g, 5)], (4.8 * g, 1.8), STEEL, .8, 9, (1, 0, 0)); m.b(w + "_string", (x, y + d * 17.4 * g, 6), (.6, 34.8 * g, .6), STEEL_L); m.b(w, (x, y + d * 12 * g, -7.4), (5 * g, 4 * g, 4 * g), RIM)
            m.b(w, (x, y, -3), (4.4, 9, 4.4), CLOTH_D)
        elif name == "shuriken":                                                        # Kamui: three curved blades round an open eye
            g = 1.5 if m.stage > 4 else 1.2; o = np.array([x + q * 8, y, 0]); d = w + "_disc"; m.bone(d, w, o)                 # flies off by itself: turns about its middle
            for k in range(3):
                a = k * 2 * math.pi / 3; P = lambda r, e: tuple(o + np.array([0, math.sin(a + e) * r * g, math.cos(a + e) * r * g])); m.rod(d, [P(5, 0), P(12, .2), P(18, .65), P(20, 1.2)], (8 * g, 1.2), STEEL, .26, 8, (1, 0, 0)); m.rod(d, [P(5.6, .3), P(13, .52), P(18.6, .92)], (3 * g, .8), STEEL_L, .8, 5, (1, 0, 0))
            for k in range(6): a = k * math.pi / 3; m.b(d, o + np.array([0, math.sin(a) * 5, math.cos(a) * 5]) * [1, 1, 1] + np.array([0, math.sin(a), math.cos(a)]) * 5 * (g - 1), (3 * g, 2.4 * g, 6 * g), RIM, (math.degrees(a) + 90, 0, 0))


RIGHT = ["katana", "long", "straight", "short", "great", "wave", "bolt", "glaive", "staff", "totsuka", "lance", "arrow"]
LEFT = ["mirror", "bow", "shuriken", "katana", "wave", "short"]
ALPHA = {1: 236, 2: 226, 3: 206, 4: 226, 5: 236, 6: 242}


def build(stage):
    m = Body(); m.stage = stage; rig(m, stage)
    if stage == 1: ribs(m); bone_arm(m, "right", -1)
    elif stage == 2:
        ribs(m); [m.b("chest", (0, 94.6 + i * 3.4, 4.6 - i * .5), (5, 2.7, 4.6), BONE) for i in range(3)]; skull(m); [bone_arm(m, s, q) for s, q in (("left", 1), ("right", -1))]; m.b("aim", (0, 58, 4), (6, 6, 6), BONE)
        m.both("aim", (6.5, 57.4, 2), (9, 7, 5), BONE, (0, -18, 20)); m.both("aim", (11, 60, 0), (4, 6, 9), BONE, (0, 0, 14)); m.b("aim", (0, 55, -4), (8, 3, 3), BONE_D)
    elif stage == 3: flesh(m); face(m)
    else:
        m.b("chest", (0, 99, 1), (10, 8, 10), SKIN_D); cuirass(m, stage == 6); tassets(m, 4 if stage < 6 else 6)
        if stage < 6: kabuto(m, stage == 5)
        else: tengu(m); wings(m)
        if stage >= 5: legs(m, stage == 6)
        if stage == 5: cloak(m)
    if stage < 6: flames(m, stage)
    if stage >= 3: weapons(m, "right", RIGHT); weapons(m, "left", LEFT)
    k, y0 = {1: (2.62, 58), 2: (128 / 71, 50), 3: (128 / 77.5, 50), 4: (128 / 76.5, 50), 5: (1, 0), 6: (1, 0)}[stage]
    for p in m.solids: p["c"] = (p["c"] - [0, y0, 0]) * k; p["size"] = p["size"] * k
    for b in m.bones:
        if b["name"] != "root": b["pivot"] = [round(b["pivot"][0] * k, 3), round((b["pivot"][1] - y0) * k, 3), round(b["pivot"][2] * k, 3)]
    m.k, m.y0 = k, y0; m.stage = stage
    return m


def finish(m, stage, density):
    m.D = density; atlas = 2048
    while True:
        for b in m.bones: b["cubes"] = []
        try: bones, tex = m._finish(atlas, .3); break
        except OverflowError: m.D *= .9
    a = np.asarray(tex).copy(); on = a[..., 3] > 0; a[..., 3] = np.where(on, a[..., 3].astype(int) * ALPHA[stage] // 255, 0); a[..., 2] = 0
    from PIL import Image
    rows = m.rows; h = 2048 if rows > 1024 else 1024
    return bones, Image.fromarray(a[:h].astype(np.uint8), "RGBA")
