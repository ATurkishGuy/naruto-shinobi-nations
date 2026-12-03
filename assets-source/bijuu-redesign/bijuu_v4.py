"""The tailed beasts, fourth version: organic shapes turned into small cubes (voxel_beast.py).

    python assets-source/bijuu-redesign/bijuu_v4.py [kurama ...]      (from the project root)

Writes geo/bijuu/<key>.geo.json, textures/entity/bijuu/<key>.png and animations/bijuu/<key>.animation.json
(the animations come from bijuu_gen.animations, by bone name), copies into assets-source/bijuu-redesign/
{geo,textures,animations}, and previews/v4_<key>.png drawn the way the game draws it (render_geo.py).
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import voxel_beast as V
from voxel_beast import fur, solid, eye

MOD = 'naruto_shinobi_nations'
RES = 'src/main/resources/assets/' + MOD
SRC = 'assets-source/bijuu-redesign'
# body height in blocks (tails left out) and the renderer's scale (BijuuType), as in bijuu_gen.SIZE
SIZE = {'shukaku': (17.25, 1.0), 'matatabi': (7.875, 1.0), 'isobu': (8.25, 1.0), 'son_goku': (15.75, 1.0), 'kokuo': (12.0, 1.5),
        'saiken': (15.0, 1.0), 'chomei': (12.75, 0.5), 'gyuki': (15.0, 1.0), 'kurama': (12.0, 1.5), 'juubi': (44.0, 3.0)}

BLACK = (22, 14, 12)


def standard_bones(m, body, head, jaw, ears, front, rear, tails):
    m.bone('body', 'root', body)
    m.bone('head', 'body', head)
    m.bone('jaw', 'head', jaw)
    m.bone('appendages', 'head', ears)
    m.bone('right_front_leg', 'root', front)
    m.bone('left_front_leg', 'root', (-front[0], front[1], front[2]))
    m.bone('right_rear_leg', 'root', rear)
    m.bone('left_rear_leg', 'root', (-rear[0], rear[1], rear[2]))
    m.bone('tails', 'body', tails)
    m.bone('left_wing', 'body', body)
    m.bone('right_wing', 'body', body)


def fan_tail(base, roll, lift0, lift1, length, n=5, curl=0.0):
    """Joints of a tail leaving base backward, rolled sideways by roll degrees, its pitch going from lift0 to
    lift1 (0 = straight back, 90 = straight up) along its length."""
    pts = [np.array(base, float)]
    step = length / n
    r = math.radians(roll)
    for i in range(n):
        t = (i + 0.5) / n
        pitch = math.radians(lift0 + (lift1 - lift0) * t + curl * t * t)
        d = np.array([0.0, math.sin(pitch), math.cos(pitch)])           # up / back, in the tail's own plane
        d = np.array([d[1] * math.sin(r) * -1.0, d[1] * math.cos(r), d[2]])  # rolled about the body's long axis
        pts.append(pts[-1] + d * step)
    return [tuple(p) for p in pts]


# ---------------------------------------------------------------------------------------------- Kurama

def kurama():
    m = V.Beast('kurama')
    m.biped = False
    orange, cream, red = (226, 106, 26), (244, 182, 104), (205, 40, 26)
    f = fur(orange, seed=3)
    belly = fur(cream, seed=4, streak=0.08)
    standard_bones(m, body=(0, 26, 0), head=(0, 36, -16), jaw=(0, 36.5, -27), ears=(0, 48, -20),
                   front=(-12, 31, -10), rear=(-10, 27, 15), tails=(0, 29, 22))
    # body: deep chest, a waist, strong haunches
    m.ell('body', (0, 28, -8), (13, 13, 11), f)
    m.cap('body', (0, 27, -3), (0, 25, 12), 11, 10, f)
    m.ell('body', (0, 25, 16), (12, 11, 10), f)
    m.cap('body', (0, 31, -12), (0, 37, -18), 8.5, 7.5, f)                  # neck
    m.ell('body', (0, 25, -16), (8, 10, 4), belly, paint=True)              # pale chest
    # head
    m.ell('head', (0, 42, -22), (10, 9, 9.5), f)
    m.ell('head', (-7, 38.5, -24), (4.2, 4.2, 4.5), f, mirror=True)        # cheek ruff
    m.cap('head', (0, 40.5, -28), (0, 39.0, -38), 4.4, 3.0, f, k=3)         # muzzle
    m.cap('head', (0, 43.0, -27), (0, 41.0, -36), 2.6, 1.6, f, k=3)         # bridge of the nose
    m.ell('head', (0, 39.6, -39.2), (1.9, 1.5, 1.4), solid(BLACK), k=0.6)   # nose
    m.ell('head', (0, 38.0, -34), (3.4, 1.6, 5), belly, paint=True)        # pale under the muzzle
    m.ell('head', (-4.3, 43.4, -29.0), (2.5, 1.6, 1.2), eye(red, slit=True), rot=(0, -12, -14), k=0, mirror=True)
    m.cap('head', (-4.0, 44.6, -28.6), (-8.4, 50.0, -22.5), 1.5, 1.2, solid(BLACK), paint=True, mirror=True)   # streak to the ear
    m.cap('head', (-3.0, 42.2, -30.2), (-1.4, 40.6, -36.5), 0.8, 0.6, solid(BLACK), paint=True, mirror=True)   # the mouth line
    for z in (-36.0, -33.5, -31.0):
        m.cap('head', (-3.0, 38.6, z), (-3.0, 36.4, z - 0.4), 0.7, 0.3, solid((245, 240, 228)), k=0, mirror=True)   # teeth
    m.cap('jaw', (0, 36.6, -28), (0, 36.0, -36.5), 3.2, 2.4, belly, k=1)
    # the long ears: flat, leaning out and back, dark inside and at the tips
    m.ell('appendages', (-7.5, 55, -19.5), (3.4, 9.5, 1.3), f, rot=(-14, 0, 20), k=1.5, mirror=True)
    m.ell('appendages', (-7.6, 55, -20.6), (2.0, 7.5, 0.6), solid((70, 26, 18)), rot=(-14, 0, 20), paint=True, mirror=True)
    m.ell('appendages', (-10.4, 62, -18.4), (2.6, 3.2, 1.6), solid(BLACK), rot=(-14, 0, 20), paint=True, mirror=True)
    # arms: shoulder, upper arm, forearm, paw and claws
    m.ell('right_front_leg', (-11, 30, -10), (5.5, 7, 6), f, mirror=True)
    m.cap('right_front_leg', (-12, 28, -11), (-13, 14, -15), 6.2, 5.0, f, mirror=True)
    m.cap('right_front_leg', (-13, 14, -15), (-13, 4.5, -17), 5.0, 4.4, f, mirror=True)
    m.ell('right_front_leg', (-13, 2.6, -20), (4.6, 2.6, 5.2), f, mirror=True)
    for x in (-15.6, -13.8, -12.0, -10.2):
        m.cap('right_front_leg', (x, 2.0, -24.0), (x, 0.6, -26.6), 0.75, 0.35, solid(BLACK), k=0, mirror=True)
    # hind legs: thigh, shank, long foot
    m.ell('right_rear_leg', (-10, 22, 16), (7, 10, 9), f, mirror=True)
    m.cap('right_rear_leg', (-11, 15, 21), (-11, 4.5, 19), 4.8, 4.0, f, mirror=True)
    m.ell('right_rear_leg', (-11, 2.4, 15), (3.8, 2.4, 6.2), f, mirror=True)
    # nine tails fanned out like a peacock's, thick in the middle, curling up at the end
    for i in range(9):
        roll = (i - 4) * 19.0
        joints = fan_tail((0, 29, 22), roll, 14 + abs(i - 4) * 3, 88 - abs(i - 4) * 4, 60, n=5, curl=14)
        m.tail(joints, [3.6, 5.6, 6.0, 5.2, 3.8, 1.6], fur(orange, seed=10 + i), k=0.5)
    return m


BUILD = {'kurama': kurama}


def write(key, m):
    size, scale = SIZE[key]
    geo = m.voxelise().geo(size, scale)
    sys.path.insert(0, 'assets-source/armor'); sys.path.insert(0, 'assets-source/summons')
    import bijuu_gen
    for root in (RES + '/geo/bijuu', SRC + '/geo'):
        with open(f'{root}/{key}.geo.json', 'w', encoding='utf-8') as fh: json.dump(geo, fh)
    for root in (RES + '/textures/entity/bijuu', SRC + '/textures'):
        Image.fromarray(m.atlas).save(f'{root}/{key}.png')
    m.bones = {n: v for n, v in m.bones.items()}   # animations read parent/pivot/rest from here
    anim = bijuu_gen.animations(m)
    for root in (RES + '/animations/bijuu', SRC + '/animations'):
        with open(f'{root}/{key}.animation.json', 'w', encoding='utf-8') as fh: json.dump(anim, fh, indent=1)
    import render_geo as RG
    Image.fromarray(RG.sheet(f'{RES}/geo/bijuu/{key}.geo.json', f'{RES}/textures/entity/bijuu/{key}.png', (25, 90, 160, 215), size=420)[..., :3]).save(
        f'{SRC}/previews/v4_{key}.png')
    print(key, len(m.box_list), 'boxes, atlas', m.atlas.shape[0], 'filled', int(m.filled.sum()))


if __name__ == '__main__':
    for key in sys.argv[1:] or list(BUILD):
        write(key, BUILD[key]())
