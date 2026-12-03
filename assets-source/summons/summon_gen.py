"""Sage beasts (toads of Myoboku, snakes of Ryuchi, slugs of Shikkotsu): models, textures, animations, previews.

    python assets-source/summons/summon_gen.py        (from the project root)

Editable source of the summon models. The .geo.json files open in Blockbench (Bedrock entity).
"""
import math, os, sys
import numpy as np
sys.path.insert(0, 'assets-source/armor')
import armor_engine as E
from armor_engine import col, shade, mix, mat, posts, decal, rect, px, hline, vline, border, write_json, write_png

MOD = 'naruto_shinobi_nations'
RES = 'src/main/resources/assets/' + MOD
SRC = 'assets-source/summons'
WHITE, BLACK, GOLD = col('ecebe4'), col('1d1e22'), col('d8b24a')


class Beast(E.Model):
    """A model with its own bones: name -> (parent, pivot, rotation or None)."""
    def __init__(self, key, bones):
        super().__init__(key)
        self.bones = bones

    def pair(self, bone, o, s, m, inf=0.0, rot=None, piv=None):
        self.cube(bone, o, s, m, inf, rot, piv)
        mrot = None if rot is None else (rot[0], -rot[1], -rot[2])
        mpiv = None if piv is None else (-piv[0], piv[1], piv[2])
        self.cube(bone[:-1] + 'L' if bone.endswith('R') else bone, (-(o[0] + s[0]), o[1], o[2]), s, m, inf, mrot, mpiv)

    def geo(self):
        out = []
        for name, (parent, pivot, rotation) in self.bones.items():
            b = {'name': name, 'pivot': list(pivot)}
            if parent: b['parent'] = parent
            if rotation: b['rotation'] = list(rotation)
            cubes = []
            for c in self.cubes:
                if c['bone'] != name: continue
                q = {'origin': list(c['o']), 'size': list(c['s']),
                     'uv': {f: {'uv': [c['uv'][f][0], c['uv'][f][1]], 'uv_size': [c['uv'][f][2], c['uv'][f][3]]} for f in E.FACES}}
                if c['inf']: q['inflate'] = c['inf']
                if c['rot']:
                    q['rotation'] = list(c['rot'])
                    q['pivot'] = list(c['piv'] or [c['o'][i] + c['s'][i] / 2.0 for i in range(3)])
                cubes.append(q)
            if cubes: b['cubes'] = cubes
            out.append(b)
        return {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': 'geometry.' + self.key, 'texture_width': self.size, 'texture_height': self.size,
                            'visible_bounds_width': 12, 'visible_bounds_height': 8, 'visible_bounds_offset': [0, 2, 0]},
            'bones': out}]}


def skin(c, belly=None, spots=None, stripes=None, grad=0.16):
    """Hide: darker spots scattered on it, a paler underside, optional rings across the back."""
    def post(face, img):
        h, w = img.shape[:2]
        if spots:
            for y in range(h):
                for x in range(w):
                    if E._noise(x // 2, y // 2, 91) > 0.86: px(img, x, y, spots)
        if stripes and face in ('up', 'east', 'west'):
            for x in range(0, w, 6): rect(img, x, 0, x + 2, h, stripes)
    return mat(c, grad=grad, post=post, faces={'down': belly} if belly else None)


def eye(iris, pupil=BLACK, slit=False):
    def post(face, img):
        h, w = img.shape[:2]
        if face in ('up', 'down', 'south'): return
        if slit: rect(img, w // 2 - 1, 1, w // 2 + 1, h - 1, pupil)
        else: rect(img, w // 2 - 2, h // 2 - 2, w // 2 + 2, h // 2 + 2, pupil)
        px(img, w // 2 + 1, h // 2 - 2, WHITE)
    return mat(iris, grad=0.05, noise=0.0, post=post)


# ---------------------------------------------------------------- toads

TOAD_BONES = {
    'root': (None, (0, 0, 0), None), 'body': ('root', (0, 8, 2), None), 'head': ('body', (0, 13, -8), None),
    'jaw': ('head', (0, 10.5, -9), None), 'armR': ('body', (-8, 7, -6), None), 'armL': ('body', (8, 7, -6), None),
    'legR': ('body', (-9, 7, 6), None), 'legL': ('body', (9, 7, 6), None), 'gear': ('body', (0, 14, 6), None),
}


def toad(key, c, belly, marks, vest=None, pipe=False, swords=0, hair=None, cape=None, kanji=None, elder=False):
    m = Beast(key, dict(TOAD_BONES))
    hide = skin(c, belly, spots=shade(c, 0.78))
    pale = mat(belly, grad=0.12)
    m.cube('body', (-9, 4, -9), (18, 11, 19), hide)
    m.cube('body', (-8, 2.6, -8), (16, 1.6, 17), pale)
    for x, z in ((-6, -2), (3, 4), (-1, 7), (6, -4), (-5, 6)):
        m.cube('body', (x, 14.6, z), (2.4, 1.0, 2.4), mat(shade(c, 0.85)))
    face = lambda f, img: decal(img, ["M..........M", "MM........MM", ".M........M."], {'M': marks}, cy=0.75) if f == 'north' else \
        (rect(img, 0, img.shape[0] // 2, img.shape[1], img.shape[0] // 2 + 2, marks) if f in ('east', 'west') else None)
    m.cube('head', (-8, 9.5, -17), (16, 8.5, 9), mat(c, grad=0.16, post=posts(lambda f, i: None, face)))
    m.cube('head', (-8.4, 9.2, -17.4), (16.8, 1.4, 9.4), mat(shade(c, 0.86)))  # upper lip
    m.pair('head', (-8.6, 16.6, -14.5), (4.6, 4.4, 4.6), eye(col('e8c53a')))
    m.pair('head', (-8.9, 20.6, -14.8), (5.2, 1.0, 5.2), mat(shade(c, 0.8)))   # brow ridge
    m.pair('head', (-2.2, 13.2, -17.3), (1.2, 0.8, 0.5), mat(BLACK))            # nostrils
    m.cube('jaw', (-7.5, 7.2, -16.6), (15, 2.6, 8.4), pale)
    m.pair('armR', (-12.5, 2, -9.5), (4.5, 7, 4.5), hide)
    m.pair('armR', (-14, 0, -14), (7, 2, 7), mat(shade(c, 0.9), post=lambda f, i: [vline(i, x, shade(c, 0.7)) for x in range(3, i.shape[1], 4)] if f == 'up' else None))
    m.pair('legR', (-14.5, 2, 1.5), (6.5, 8.5, 9.5), hide)
    m.pair('legR', (-15.5, 0, -3), (7.5, 2, 13), mat(shade(c, 0.9), post=lambda f, i: [vline(i, x, shade(c, 0.7)) for x in range(3, i.shape[1], 4)] if f == 'up' else None))
    if vest:
        vm = lambda face, img: (border(img, shade(vest, 0.7), 'b'), decal(img, kanji, {'#': WHITE}, cy=0.45) if face == 'south' and kanji else None,
                                rect(img, img.shape[1] // 2 - 3, 0, img.shape[1] // 2 + 3, img.shape[0], (0, 0, 0), 0) if face == 'north' else None)
        m.cube('body', (-9, 7.5, -9), (18, 7.5, 19), mat(vest, post=vm), 0.5)
        m.pair('armR', (-12.5, 6, -9.5), (4.5, 3.5, 4.5), mat(vest), 0.5)
    if cape:
        m.cube('gear', (-8, 5, 9.2), (16, 10, 0.8), mat(cape, post=lambda f, i: hline(i, -1, shade(cape, 0.7))))
        m.cube('body', (-9.5, 14.2, -9.5), (19, 1.4, 20), mat(cape))
    if hair:
        m.cube('head', (-6, 18.2, -12), (12, 2.2, 6), mat(hair))
        m.pair('head', (-8.2, 14.5, -9.5), (1.4, 5, 3), mat(hair))
        m.cube('jaw', (-2.5, 4.2, -16.9), (5, 3.2, 1), mat(hair))                 # beard
    if pipe:
        m.cube('jaw', (3.5, 9.4, -24), (1.4, 1.4, 8), mat(col('6b4a2a')), rot=(0, -18, 0), piv=(4, 10, -17))
        m.cube('jaw', (5.2, 9.0, -26.5), (2.4, 2.8, 2.4), mat(col('3a3a3e')), rot=(0, -18, 0), piv=(4, 10, -17))
    if elder:   # the Great Toad Sage: heavy lids, long white brows, a broad sage's hat with the oil kanji, a wrinkled belly
        m.pair('head', (-8.9, 18.2, -15.0), (5.2, 2.6, 5.0), mat(shade(c, 0.72)))                 # lids over the top of the eyes
        m.pair('head', (-10.6, 20.4, -15.2), (4.0, 1.0, 1.6), mat(WHITE), rot=(0, 0, 14))          # brows hanging out sideways
        m.pair('head', (-12.0, 18.6, -15.0), (2.2, 1.0, 1.4), mat(WHITE), rot=(0, 0, 40))
        hat = col('6e5a3a')
        m.cube('head', (-9.5, 21.2, -17.5), (19, 1.2, 19), mat(hat, post=lambda f, i: border(i, shade(hat, 0.7), 'tb')))
        m.cube('head', (-6.5, 22.4, -14.5), (13, 2.0, 13), mat(shade(hat, 1.08)))
        m.cube('head', (-3.5, 24.4, -11.5), (7, 1.8, 7), mat(shade(hat, 1.15), post=lambda f, i: decal(i, KANJI_ABURA, {'#': BLACK}, cy=0.5) if f == 'north' else None))
        for y in (5.0, 7.0, 9.0):
            m.cube('body', (-7.5, y, -9.35), (15, 0.5, 0.4), mat(shade(belly, 0.8), noise=0))        # wrinkles
    for i in range(swords):
        x = -2 if swords == 1 else (-7, 3)[i]
        m.cube('gear', (x, 9, 10.2), (3.4, 15, 1.6), mat(col('2b2f45'), post=lambda f, im: border(im, GOLD, 'tb')), rot=(0, 0, 28 if i == 0 else -28), piv=(x + 1.7, 14, 11))
        m.cube('gear', (x + 0.6, 23.5, 10.4), (2.2, 5, 1.2), mat(col('8a2a2a'), post=E_rows(BLACK)), rot=(0, 0, 28 if i == 0 else -28), piv=(x + 1.7, 14, 11))
    return m


def E_rows(dark):
    return lambda face, img: [hline(img, y, dark) for y in range(1, img.shape[0], 2)] if face not in ('up', 'down') else None


# ---------------------------------------------------------------- snakes

def snake(key, c, belly, rings=None, horns=0, eyes=col('e8c53a'), pipe=False):
    segs = 12
    bones = {'root': (None, (0, 0, 0), None)}
    parent = 'root'
    for i in range(segs):                      # tail is seg11 at the back; the chain runs from the middle both ways
        pass
    # chain from the tail forward would whip the head; so it is rooted mid-body: front chain f1..f6 (toward -z), back chain b1..b6
    bones['mid'] = ('root', (0, 3.5, 0), None)
    for i in range(1, 7):
        bones[f'f{i}'] = ('mid' if i == 1 else f'f{i - 1}', (0, 3.5, -8.0 * (i - 1)), (-18, 0, 0) if i in (4, 5) else None)
        bones[f'b{i}'] = ('mid' if i == 1 else f'b{i - 1}', (0, 3.5, 8.0 * (i - 1)), None)
    bones['head'] = ('f6', (0, 3.5, -46), (30, 0, 0))
    bones['jaw'] = ('head', (0, 2.6, -47), None)
    bones['tongue'] = ('jaw', (0, 2.4, -57), None)
    m = Beast(key, bones)
    hide = skin(c, belly, spots=shade(c, 0.82), stripes=rings)
    for i in range(1, 7):
        w = 7.0 - (0.35 * (i - 1) if i > 3 else 0)
        m.cube(f'f{i}', (-w / 2, 0.2 + (7 - w) / 4, -8.0 * i), (w, w, 8.2), hide)
        wb = 7.0 - 0.95 * (i - 1)
        m.cube(f'b{i}', (-wb / 2, 0.1, 8.0 * (i - 1)), (wb, max(1.2, wb), 8.2), hide)
    m.cube('head', (-4.5, 2.6, -58), (9, 4.6, 12), mat(c, grad=0.18, faces={'down': belly}))
    m.cube('head', (-3.6, 6.9, -56), (7.2, 1.2, 9), mat(shade(c, 0.88)))
    m.pair('head', (-4.8, 5.0, -55), (1.2, 1.8, 2.6), eye(eyes, slit=True))
    m.cube('jaw', (-4.2, 1.0, -57.5), (8.4, 1.8, 11), mat(belly))
    m.pair('jaw', (-3.2, -0.6, -57), (0.7, 2.0, 0.7), mat(WHITE, noise=0))        # fangs
    m.cube('tongue', (-0.5, 1.9, -61.5), (1.0, 0.3, 4.5), mat(col('b3262a'), noise=0))
    m.pair('tongue', (-1.2, 1.9, -63.5), (0.7, 0.3, 2.2), mat(col('b3262a'), noise=0))
    for i in range(horns):
        x = (-4.6, -3.2)[i % 2]
        m.pair('head', (x, 7.4 - (i // 2) * 0.2, -50 + (i % 2) * 2.4), (1.2, 3.4 - (i % 2), 1.2), mat(col('d9d2bd'), grad=0.3), rot=(-25, 0, 0))
    if pipe:
        m.cube('jaw', (2.8, 1.6, -64), (1.0, 1.0, 7), mat(col('6b4a2a')))
        m.cube('jaw', (2.3, 1.0, -66), (2.0, 2.4, 2.0), mat(GOLD))
        m.cube('head', (-3.8, 8.0, -55.5), (7.6, 2.6, 7.6), mat(col('2a2a30')))    # sage's cap
        m.cube('head', (-1.4, 10.6, -53.2), (2.8, 1.0, 2.8), mat(col('8f1d22')))
    return m


# ---------------------------------------------------------------- slugs

def slug(key, c=col('f1f0ea'), stripe=col('3f6fd0')):
    bones = {'root': (None, (0, 0, 0), None), 'body': ('root', (0, 4, 4), None)}
    for i in range(1, 5):
        bones[f't{i}'] = ('body' if i == 1 else f't{i - 1}', (0, 3, 6 + 7.0 * (i - 1)), None)
    bones['chest'] = ('body', (0, 5, -4), (-38, 0, 0))
    bones['head'] = ('chest', (0, 6, -13), (20, 0, 0))
    for n, x in (('stalkR', -2.4), ('stalkL', 2.4), ('feelerR', -2.2), ('feelerL', 2.2)):
        bones[n] = ('head', (x, 9.5 if 'stalk' in n else 4.5, -19), None)
    m = Beast(key, bones)

    def back(face, img):
        h, w = img.shape[:2]
        if face == 'up':
            for x in (w // 2 - 5, w // 2 - 1, w // 2 + 3): rect(img, x, 0, x + 2, h, stripe)
        if face in ('east', 'west'): rect(img, 0, 2, w, 4, stripe)
    hide = mat(c, grad=0.14, noise=0.02, post=back)
    m.cube('body', (-6, 0, -5), (12, 8, 12), hide)
    for i in range(1, 5):
        w = 11.0 - 2.1 * i
        m.cube(f't{i}', (-w / 2, 0, 6 + 7.0 * (i - 1)), (w, max(1.6, 7.5 - 1.6 * i), 7.2), hide)
    m.cube('chest', (-5.2, 1.5, -14), (10.4, 7.5, 10.5), hide)
    m.cube('head', (-4.4, 2.6, -20.5), (8.8, 7, 8), mat(c, grad=0.14, noise=0.02, post=back))
    m.pair('stalkR', (-3.2, 9.3, -19.6), (1.6, 6.5, 1.6), mat(c, noise=0.02), rot=(-18, 0, 8))
    m.pair('stalkR', (-3.5, 15.4, -21.9), (2.2, 2.2, 2.2), eye(c, pupil=col('2a2f45')), rot=(-18, 0, 8), piv=(-2.4, 12.5, -18.8))
    m.pair('feelerR', (-2.9, 3.8, -22.8), (1.3, 1.3, 3.2), mat(c, noise=0.02))
    m.cube('head', (-1.6, 3.0, -20.7), (3.2, 0.6, 0.4), mat(shade(c, 0.6), noise=0))
    return m


KANJI_EBI = ["#####", "..#..", "#####", "#.#.#", "#####"]
KANJI_ABURA = ["#.###", "..#.#", "#.###", "..#.#", "#.###"]   # 油, small
BEASTS = [  # key, en, tr, family, scale, health, width, height, egg colours, builder
    ('gamabunta', 'Gamabunta', 'Gamabunta', 'toad', 7.0, 900, 8.0, 7.0, 0x9B3B2A, 0x2B2F6B,
     lambda: toad('gamabunta', col('9b3b2a'), col('d9b99a'), col('4a2a5a'), vest=col('2b2f6b'), pipe=True, swords=1, kanji=KANJI_EBI)),
    ('gamakichi', 'Gamakichi', 'Gamakichi', 'toad', 2.4, 240, 2.8, 2.5, 0xE8862A, 0x3F4FB0,
     lambda: toad('gamakichi', col('e8862a'), col('f3d9a8'), col('4a3f9a'), vest=col('3f4fb0'))),
    ('gamaken', 'Gamaken', 'Gamaken', 'toad', 6.5, 800, 7.5, 6.5, 0xB0457A, 0x1D1E22,
     lambda: toad('gamaken', col('b0457a'), col('e9c7d4'), BLACK, vest=col('26262b'))),
    ('gamahiro', 'Gamahiro', 'Gamahiro', 'toad', 6.5, 800, 7.5, 6.5, 0x3F8F8A, 0xD8B24A,
     lambda: toad('gamahiro', col('3f8f8a'), col('cfe3cf'), col('24504c'), swords=2)),
    ('fukasaku', 'Fukasaku', 'Fukasaku', 'toad', 0.55, 80, 0.7, 0.6, 0x6FA05A, 0xECEBE4,
     lambda: toad('fukasaku', col('6fa05a'), col('dfe9c9'), col('3f6f3a'), hair=WHITE, cape=col('4a4a55'))),
    ('shima', 'Shima', 'Shima', 'toad', 0.55, 80, 0.7, 0.6, 0x7FA86A, 0x9A6FC0,
     lambda: toad('shima', col('7fa86a'), col('e3ecd0'), col('7a3f8a'), hair=col('9a6fc0'), cape=col('3a3440'))),
    ('manda', 'Manda', 'Manda', 'snake', 5.5, 900, 5.0, 3.2, 0x5A3F8A, 0x1D1E22,
     lambda: snake('manda', col('5a3f8a'), col('c9b9de'), rings=col('2a1f45'), horns=4, eyes=col('7fd04a'))),
    ('aoda', 'Aoda', 'Aoda', 'snake', 4.5, 700, 4.2, 2.8, 0x3F6FB0, 0xE8C53A,
     lambda: snake('aoda', col('3f6fb0'), col('c9dcef'))),
    ('white_snake_sage', 'White Snake Sage', 'Beyaz Yılan Bilgesi', 'snake', 6.5, 1200, 5.5, 3.6, 0xECEBE4, 0x8F1D22,
     lambda: snake('white_snake_sage', col('e9e6da'), col('f6f4ec'), eyes=col('d04a4a'), pipe=True)),
    ('ogama', 'Great Toad Sage', 'Büyük Kurbağa Bilgesi', 'toad', 4.5, 2000, 6.0, 5.0, 0x8A9A6A, 0x6E5A3A,
     lambda: toad('ogama', col('8a9a6a'), col('e4e0c8'), col('5a4a3a'), cape=col('5a3a5a'), elder=True)),
    ('ryuchi_snake', 'Ryuchi Snake', 'Ryūchi Yılanı', 'snake', 1.3, 40, 1.4, 0.9, 0x6A3F9A, 0xB8F04A,
     lambda: snake('ryuchi_snake', col('6a3f9a'), col('cdb6e6'), rings=col('3a2260'), eyes=col('b8f04a'))),
    ('katsuyu', 'Katsuyu', 'Katsuyu', 'slug', 6.0, 1000, 5.0, 5.0, 0xF1F0EA, 0x3F6FD0, lambda: slug('katsuyu')),
    ('katsuyu_small', 'Katsuyu (division)', 'Katsuyu (bölünmüş)', 'slug', 0.9, 60, 0.8, 0.8, 0xF1F0EA, 0x6F9FE0, lambda: slug('katsuyu_small')),
]


def wave(length, steps, fn):
    return {str(round(length * i / steps, 4)): [round(v, 2) for v in fn(2 * math.pi * i / steps)] for i in range(steps + 1)}


def animations(family):
    A = {}
    def add(name, length, bones, loop=True):
        A[f'animation.summon.{name}'] = {'loop': loop, 'animation_length': length, 'bones': bones}
    s = math.sin
    if family == 'toad':
        add('idle', 3.0, {'body': {'scale': wave(3, 6, lambda t: (1 + 0.02 * s(t), 1 + 0.035 * s(t), 1 + 0.02 * s(t)))},
                           'jaw': {'rotation': wave(3, 6, lambda t: (2 + 2 * s(t), 0, 0))}})
        add('walk', 1.0, {'root': {'position': wave(1, 8, lambda t: (0, max(0, 5 * s(t)), 0))},
                           'body': {'rotation': wave(1, 8, lambda t: (-10 * s(t), 0, 0))},
                           'legR': {'rotation': wave(1, 8, lambda t: (35 * max(0, s(t)), 0, 0))}, 'legL': {'rotation': wave(1, 8, lambda t: (35 * max(0, s(t)), 0, 0))},
                           'armR': {'rotation': wave(1, 8, lambda t: (-25 * max(0, s(t)), 0, 0))}, 'armL': {'rotation': wave(1, 8, lambda t: (-25 * max(0, s(t)), 0, 0))}})
        add('attack', 0.8, {'body': {'rotation': {'0.0': [0, 0, 0], '0.25': [12, 0, 0], '0.45': [-14, 0, 0], '0.8': [0, 0, 0]},
                                      'position': {'0.0': [0, 0, 0], '0.45': [0, 1, -5], '0.8': [0, 0, 0]}},
                             'armR': {'rotation': {'0.0': [0, 0, 0], '0.25': [-70, 0, 0], '0.45': [40, 0, 0], '0.8': [0, 0, 0]}},
                             'jaw': {'rotation': {'0.0': [0, 0, 0], '0.3': [28, 0, 0], '0.8': [0, 0, 0]}}}, loop=False)
    elif family == 'snake':
        idle, walk = {}, {}
        for i in range(1, 7):
            idle[f'f{i}'] = {'rotation': wave(4, 8, lambda t, i=i: (-18 if i in (4, 5) else 0, 3 * s(t + i * 0.7), 0))}
            idle[f'b{i}'] = {'rotation': wave(4, 8, lambda t, i=i: (0, 4 * s(t - i * 0.7), 0))}
            walk[f'f{i}'] = {'rotation': wave(1.2, 12, lambda t, i=i: (-18 if i in (4, 5) else 0, 13 * s(t + i * 0.9), 0))}
            walk[f'b{i}'] = {'rotation': wave(1.2, 12, lambda t, i=i: (0, 16 * s(t - i * 0.9), 0))}
        idle['tongue'] = {'scale': {'0.0': [1, 1, 0.2], '3.2': [1, 1, 0.2], '3.4': [1, 1, 1], '3.6': [1, 1, 0.3], '3.8': [1, 1, 1], '4.0': [1, 1, 0.2]}}
        add('idle', 4.0, idle)
        add('walk', 1.2, walk)
        add('attack', 0.7, {'f4': {'rotation': {'0.0': [-18, 0, 0], '0.2': [-42, 0, 0], '0.38': [8, 0, 0], '0.7': [-18, 0, 0]}},
                             'f5': {'rotation': {'0.0': [-18, 0, 0], '0.2': [-34, 0, 0], '0.38': [10, 0, 0], '0.7': [-18, 0, 0]}},
                             'jaw': {'rotation': {'0.0': [0, 0, 0], '0.25': [40, 0, 0], '0.45': [0, 0, 0]}}}, loop=False)
    else:
        idle = {'stalkR': {'rotation': wave(3, 6, lambda t: (6 * s(t), 0, 5 * s(t + 1)))}, 'stalkL': {'rotation': wave(3, 6, lambda t: (6 * s(t + 2), 0, -5 * s(t)))},
                'chest': {'rotation': wave(3, 6, lambda t: (-38 + 2 * s(t), 0, 0))}}
        walk = {'body': {'scale': wave(1.6, 8, lambda t: (1 - 0.03 * s(t), 1 - 0.03 * s(t), 1 + 0.08 * s(t)))},
                'chest': {'rotation': wave(1.6, 8, lambda t: (-38 + 4 * s(t), 0, 0))}}
        for i in range(1, 5):
            walk[f't{i}'] = {'rotation': wave(1.6, 8, lambda t, i=i: (0, 5 * s(t - i), 0)), 'scale': wave(1.6, 8, lambda t, i=i: (1, 1, 1 + 0.07 * s(t - i * 0.8)))}
        add('idle', 3.0, idle)
        add('walk', 1.6, walk)
        add('attack', 0.8, {'chest': {'rotation': {'0.0': [-38, 0, 0], '0.25': [-58, 0, 0], '0.45': [-10, 0, 0], '0.8': [-38, 0, 0]}},
                             'head': {'rotation': {'0.0': [20, 0, 0], '0.45': [-10, 0, 0], '0.8': [20, 0, 0]}}}, loop=False)
    return {'format_version': '1.8.0', 'animations': A}


def main():
    sys.path.insert(0, 'assets-source/armor')
    from armor_sets import update_lang
    en, tr, java, sheets = {}, {}, [], []
    for key, name_en, name_tr, family, scale, health, width, height, bg, fg, build in BEASTS:
        m = build()
        m.build()
        for root in (RES + '/geo/summon', SRC + '/geo'): write_json(f'{root}/{key}.geo.json', m.geo())
        for root in (RES + '/textures/entity/summon', SRC + '/textures'): write_png(f'{root}/{key}.png', m.atlas)
        write_json(f'{RES}/models/item/{key}_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
        en[f'entity.{MOD}.{key}'] = name_en; tr[f'entity.{MOD}.{key}'] = name_tr
        en[f'item.{MOD}.{key}_spawn_egg'] = name_en + ' Spawn Egg'; tr[f'item.{MOD}.{key}_spawn_egg'] = name_tr + ' Çağırma Yumurtası'
        java.append(f'    {key.upper()}("{key}", Family.{family.upper()}, {scale}F, {health}.0D, {width}F, {height}F, 0x{bg:06X}, 0x{fg:06X}),')
        front = E.render(m.cubes, 35, pitch=18, scale=3.2, W=300, H=230)
        back = E.render(m.cubes, 215, pitch=18, scale=3.2, W=300, H=230)
        img = np.concatenate([front, back], axis=1)
        bgc = np.zeros_like(img); bgc[..., :3] = (58, 64, 74); bgc[..., 3] = 255
        al = img[..., 3:4] / 255.0
        bgc[..., :3] = (img[..., :3] * al + bgc[..., :3] * (1 - al)).astype(np.uint8)
        sheets.append(bgc)
        print(key, m.size, len(m.cubes))
    for family in ('toad', 'snake', 'slug'):
        for root in (RES + '/animations/summon', SRC + '/animations'): write_json(f'{root}/{family}.animation.json', animations(family))
    en[f'itemGroup.{MOD}.summons'] = 'Naruto: Sage Beasts'; tr[f'itemGroup.{MOD}.summons'] = 'Naruto: Bilge Hayvanları'
    update_lang(RES + '/lang/en_us.json', en); update_lang(RES + '/lang/tr_tr.json', tr)
    cols = 3
    while len(sheets) % cols: sheets.append(np.zeros_like(sheets[0]))
    rows_ = [np.concatenate(sheets[i:i + cols], axis=1) for i in range(0, len(sheets), cols)]
    write_png(SRC + '/previews/all_beasts.png', np.concatenate(rows_, axis=0))
    open(SRC + '/java_enum.txt', 'w', encoding='utf-8').write('\n'.join(java) + '\n')


if __name__ == '__main__':
    main()
