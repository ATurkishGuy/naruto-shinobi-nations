"""Every armor set of the mod: what it is made of. Run from the project root:

    python assets-source/armor/armor_sets.py

Writes geo/armor/*.geo.json, textures/armor/*.png, item icons and models, the cloth animation, lang entries
(en_us, tr_tr), previews (assets-source/armor/previews) and prints the Java enum lines for ShinobiArmorSet.
"""
import json, os, sys
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from armor_engine import *

MOD = 'naruto_shinobi_nations'
RES = 'src/main/resources/assets/' + MOD
SRC = 'assets-source/armor'

METAL, GOLD, WHITE, BLACK = col('bcc3cb'), col('d8b24a'), col('ecebe4'), col('1d1e22')
BANDAGE, STRAW, RED = col('ddd6c4'), col('cdb37a'), col('b3262a')

SYMBOLS = {
    'leaf': [".###...", "#...#..", "#.#.##.", "#..#...", ".##...."],
    'sand': ["#####", "#...#", ".#.#.", "..#..", ".###."],
    'mist': ["##..##.", ".##..##", "##..##.", ".##..##"],
    'cloud': [".##.##.", "#######", "#######", ".#####."],
    'stone': ["###.###", "#.#.#.#", "###.###", ".#...#."],
    'sound': ["..###", "..#.#", "..#..", "###..", "###.."],
    'rain': ["#.#.#.#", "#.#.#.#", "#.#.#.#", "#.#.#.#"],
    'oil': ["..#..", "#.###", "..#.#", "#.###", "#.#.#"],
    'senju': ["#.....#", "##...##", ".#####.", "..###..", "...#..."],
    None: [],
}
CLOUD = [".WWWW..WWW..", "WRRRRWWRRRW.", "WRRRRRRRRRRW", ".WRRRRRRRRW.", "..WWRRRWWW..", "....WWW....."]
CLOUD_S = [".WWW.WW.", "WRRRWRRW", "WRRRRRRW", ".WWRRWW.", "...WW..."]
SWIRL = ["..###..", ".#...#.", "#..##.#", "#.#.#.#", "#.###.#", ".#....#", "..####."]
FAN = ["RRRRRR", "RRRRRR", "WWWWWW", "WWWWWW", ".WWWW.", "..WW..", "..WW.."]
KANJI = {
    'fire': ["..#..", "#.#.#", ".###.", ".#.#.", "#...#"], 'wind': ["#####", "#.#.#", "#####", "#.#.#", "#...#"],
    'water': ["..#..", "#.##.", ".##.#", ".#.#.", "#.#.#"], 'lightning': ["#####", "#.#.#", "#####", "#.#.#", "#####"],
    'earth': ["..#..", "#####", "..#..", "..#..", "#####"],
}

# ---------------------------------------------------------------- small posts

def hem(dark):
    return lambda face, img: hline(img, -1, dark) if face not in ('up', 'down') else None


def rows(dark, step=4, start=2):
    def run(face, img):
        if face in ('up', 'down'): return
        for y in range(start, img.shape[0], step): hline(img, y, dark)
    return run


def mesh(face, img):
    if face in ('up', 'down'): return
    h, w = img.shape[:2]
    for y in range(h):
        for x in range(w):
            if (x + y) % 2 == 0: px(img, x, y, col('3a3d44'))


def on(face_name, fn):
    return lambda face, img: fn(img) if face == face_name else None


# ---------------------------------------------------------------- head pieces

def headband(m, cloth, symbol, slashed=False, plate=METAL, tails=True, y=28.6, horns=None):
    dark = shade(cloth, 0.72)
    m.cube('armorHead', (-4, y, -4), (8, 2, 8), mat(cloth, post=hem(dark)), 0.62)

    def plate_post(face, img):
        if face != 'north': return
        border(img, shade(plate, 0.7))
        px(img, 1, img.shape[0] // 2, shade(plate, 0.5)); px(img, img.shape[1] - 2, img.shape[0] // 2, shade(plate, 0.5))
        if symbol: decal(img, SYMBOLS[symbol], {'#': shade(plate, 0.42)})
        if slashed: hline(img, img.shape[0] // 2, col('2a2c30'), 2, img.shape[1] - 2)
    m.cube('armorHead', (-3.25, y - 0.2, -5.15), (6.5, 2.5, 0.6), mat(plate, grad=0.25, post=plate_post))
    if tails:
        m.cube('tails', (-1.1, y + 0.1, 4.55), (2.2, 1.8, 0.9), mat(cloth, post=hem(dark)))
        m.cube('tails', (-1.7, y - 4.6, 4.8), (1.3, 5, 0.3), mat(cloth, post=hem(dark)), rot=(0, 0, -7), piv=(-1, y + 0.4, 4.9))
        m.cube('tails', (0.4, y - 5.4, 4.8), (1.3, 5.8, 0.3), mat(cloth, post=hem(dark)), rot=(0, 0, 7), piv=(1, y + 0.4, 4.9))
    if horns:
        m.both('armorHead', (-3.6, y + 2.0, -5.0), (1.1, 1.7, 0.7), mat(horns, grad=0.3))


def face_mask(m, c, h=2.6):
    m.cube('armorHead', (-4, 24, -4), (8, h, 8), mat(c, post=hem(shade(c, 0.75))), 0.55)


def bandage_mask(m):
    m.cube('armorHead', (-4, 24, -4), (8, 2.6, 8), mat(BANDAGE, post=rows(shade(BANDAGE, 0.8), 2, 1)), 0.55)


def straw_hat(m, straw=STRAW):
    d = shade(straw, 0.8)
    ring = lambda face, img: (border(img, d), [vline(img, x, d) for x in range(3, img.shape[1], 4)] if face == 'up' else None)
    for (r, y, h) in ((7.2, 30.4, 0.8), (5.8, 31.2, 0.9), (4.3, 32.1, 0.9), (2.7, 33.0, 0.8), (1.1, 33.8, 0.7)):
        m.cube('armorHead', (-r, y, -r), (2 * r, h, 2 * r), mat(straw, post=ring))

    def strips(face, img):
        if face in ('up', 'down'): return
        for x in range(img.shape[1]):
            if x % 3 != 0: rect(img, x, 1, x + 1, img.shape[0], (0, 0, 0), 0)
    veil = mat(WHITE, post=strips)
    m.cube('veil', (-6.9, 26.8, -7.0), (13.8, 3.6, 0.2), veil)
    m.cube('veil', (-6.9, 26.8, 6.8), (13.8, 3.6, 0.2), veil)
    m.both('veil', (-7.0, 26.8, -6.9), (0.2, 3.6, 13.8), veil)
    m.cube('veil', (5.6, 28.4, -7.3), (0.9, 1.6, 0.5), mat(GOLD, grad=0.3))  # the little bell


def kage_hat(m, colour, glyph):
    d = shade(WHITE, 0.82)
    m.cube('armorHead', (-6.6, 30.5, -6.6), (13.2, 0.9, 13.2), mat(WHITE, post=lambda f, i: border(i, colour) if f in ('up', 'down') else rect(i, 0, 0, i.shape[1], i.shape[0], colour)))
    m.cube('armorHead', (-4.8, 31.3, -4.8), (9.6, 1.5, 9.6), mat(WHITE, post=hem(d)))
    m.cube('armorHead', (-3.2, 32.7, -3.2), (6.4, 1.1, 6.4), mat(WHITE, post=hem(d)))
    m.cube('armorHead', (-1.4, 33.7, -1.4), (2.8, 0.7, 2.8), mat(colour))
    m.cube('armorHead', (-2.2, 30.9, -5.2), (4.4, 2.9, 0.45),
           mat(colour, post=on('north', lambda img: (border(img, shade(colour, 0.7)), decal(img, KANJI[glyph], {'#': WHITE})))))
    cloth = mat(WHITE, post=hem(d))
    m.cube('veil', (-6.0, 24.4, 5.9), (12, 6.2, 0.3), cloth)
    m.both('veil', (-6.3, 24.4, -1.5), (0.3, 6.2, 7.6), cloth)


def anbu_mask(m, mark=RED):
    porcelain = col('eeeae0')
    face = ["KK....KK", "KK....KK", "........", "R......R", "RR....RR", "...RR...", "..R..R.."]
    m.cube('armorHead', (-3.7, 24.3, -5.1), (7.4, 7.4, 0.75),
           mat(porcelain, grad=0.14, post=on('north', lambda img: (border(img, shade(porcelain, 0.78)), decal(img, face, {'K': BLACK, 'R': mark}, cy=0.5)))))
    m.both('armorHead', (-3.6, 31.3, -5.0), (1.7, 1.5, 0.6), mat(porcelain, post=on('north', lambda img: px(img, 1, 1, mark))))
    m.cube('armorHead', (-4, 27, -4), (8, 1.2, 8), mat(BLACK), 0.56)


def spiral_mask(m, c=col('e07a1f')):
    spiral = ["..KKKKKK..", ".K......K.", "K..KKKK..K", "K.K....K.K", "K.K.KK.K.K", "K.K..K.K.K", "K..KKK.K.K", ".K.....K.K", "..KKKKK..K"]
    m.cube('armorHead', (-4, 24, -4), (8, 8, 8), mat(col('232228'), post=hem(BLACK)), 0.6)
    m.cube('armorHead', (-3.8, 24.2, -5.2), (7.6, 7.6, 0.7),
           mat(c, grad=0.16, post=on('north', lambda img: (decal(img, spiral, {'K': shade(c, 0.45)}), rect(img, 9, 5, 11, 7, BLACK)))))


def kabuto(m, c, crest=GOLD):
    d = shade(c, 0.7)
    m.cube('armorHead', (-4, 28.4, -4), (8, 3.6, 8), mat(c, post=posts(rows(d, 3, 2), hem(d))), 0.9)
    m.cube('armorHead', (-3.2, 32.8, -3.2), (6.4, 0.9, 6.4), mat(c, post=hem(d)))
    m.cube('armorHead', (-5.3, 24.2, 3.9), (10.6, 4.8, 1.1), mat(c, post=rows(d, 3, 2)))
    m.both('armorHead', (-5.8, 24.4, -2.4), (1.0, 4.6, 6.4), mat(c, post=rows(d, 3, 2)))
    vee = ["#........#", "##......##", ".##....##.", "..##..##..", "...####...", "....##...."]

    def crest_post(face, img):
        if face in ('north', 'south'):
            img[..., 3] = 0
            decal(img, vee, {'#': crest}, cy=0.5)
        else: img[..., 3] = 0
    m.cube('armorHead', (-2.6, 31.2, -5.3), (5.2, 3.2, 0.3), mat(crest, post=crest_post))
    teeth = lambda img: (border(img, BLACK), [px(img, x, img.shape[0] - 3, WHITE) for x in range(3, img.shape[1] - 3, 2)])
    m.cube('armorHead', (-3.6, 24.1, -5.0), (7.2, 3.5, 0.7), mat(col('3a2a2a'), post=on('north', teeth)))


def piercings(m):
    stud = mat(col('2b2d33'), noise=0)
    for x in (-1.6, -0.3, 1.0):
        m.cube('armorHead', (x, 26.6, -4.75), (0.6, 0.6, 0.5), stud)
    m.both('armorHead', (-4.9, 26.2, -1.5), (0.5, 0.6, 0.6), stud)
    m.both('armorHead', (-4.9, 26.2, -0.3), (0.5, 0.6, 0.6), stud)
    m.both('armorHead', (-4.9, 26.2, 0.9), (0.5, 0.6, 0.6), stud)


# ---------------------------------------------------------------- body pieces

def shirt(m, c, sleeve=12, post=None, inf=0.35, collar_mesh=False):
    d = shade(c, 0.75)

    def body_post(face, img):
        if collar_mesh and face == 'north':
            w = img.shape[1]
            for y in range(0, 5):
                for x in range(w // 2 - 4 + y, w // 2 + 4 - y):
                    px(img, x, y, col('8c8f96') if (x + y) % 2 else col('3a3d44'))
        if post: post(face, img)
    m.cube('armorBody', (-4, 12, -2), (8, 12, 4), mat(c, post=posts(hem(d), body_post)), inf)
    m.both('armorRightArm', (-8, 24 - sleeve, -2), (4, sleeve, 4), mat(c, post=hem(d)), inf)


def forearm(m, c, post=None, h=4.6, inf=0.5):
    m.both('armorRightArm', (-8, 12.3, -2), (4, h, 4), mat(c, post=post or rows(shade(c, 0.8), 2, 1)), inf)


def flak(m, c, shoulders=False, emblem=None, emblem_c=RED):
    d, l = shade(c, 0.72), shade(c, 1.12)

    def body_post(face, img):
        if face in ('up', 'down'): return
        for y in range(5, img.shape[0], 6): hline(img, y, d)
        hline(img, -1, d)
        if face == 'north': vline(img, img.shape[1] // 2, d); vline(img, img.shape[1] // 2 - 1, l)
        if face == 'south' and emblem: decal(img, emblem, {'#': emblem_c, 'R': RED, 'W': WHITE}, cy=0.45)
    m.cube('armorBody', (-4, 12.6, -2), (8, 11, 4), mat(c, post=body_post), 0.85)
    roll = mat(shade(c, 0.9), grad=0.3, post=hem(d))
    m.cube('armorBody', (-3.2, 22.9, -3.4), (6.4, 1.9, 1.2), roll)
    m.cube('armorBody', (-3.4, 22.9, 2.2), (6.8, 2.4, 1.2), roll)
    m.both('armorBody', (-4.5, 22.9, -2.4), (1.2, 2.1, 4.8), roll)

    def pocket(face, img):
        if face != 'north': return
        border(img, d); hline(img, 2, d); px(img, img.shape[1] // 2, 3, l)
    m.both('armorBody', (-3.6, 18.2, -3.5), (3.0, 3.2, 0.7), mat(c, post=pocket))
    m.both('armorBody', (-3.5, 13.9, -3.4), (2.8, 2.5, 0.6), mat(c, post=pocket))
    if shoulders:
        m.both('armorRightArm', (-8.8, 21.3, -2.7), (4.7, 2.9, 5.4), mat(c, post=posts(hem(d), rows(d, 3, 2))))
        m.cube('armorBody', (-2.4, 12.2, 2.9), (4.8, 2.6, 1.5), mat(shade(c, 0.85), post=lambda f, i: border(i, d)))


def cloak(m, c, lining, collar=True, open_front=False, length=11.6, cuffs=True, front_post=None, back_post=None,
          body_post=None, sleeve_post=None, trim=None):
    d = shade(c, 0.74)
    edge = trim or d

    def bodyp(face, img):
        if face == 'north' and open_front:
            w = img.shape[1]
            rect(img, w // 2 - 2, 0, w // 2 + 2, img.shape[0], lining)
            vline(img, w // 2 - 3, edge); vline(img, w // 2 + 2, edge)
        if body_post: body_post(face, img)
    m.cube('armorBody', (-4, 12, -2), (8, 12, 4), mat(c, post=bodyp), 1.0)
    sp = posts(sleeve_post, hem(edge))
    m.both('armorRightArm', (-8, 13.4, -2), (4, 10.6, 4), mat(c, post=sleeve_post), 0.95)
    if cuffs:
        m.both('armorRightArm', (-8.3, 11.3, -2.3), (4.6, 2.6, 4.6), mat(c, post=sp, faces={'down': lining}), 1.0)
    if collar:
        cm = mat(c, post=lambda f, i: hline(i, 0, edge) if f not in ('up', 'down') else None, faces={'up': lining})
        if open_front:
            m.both('armorBody', (-4.7, 23.1, -3.6), (3.6, 3.7, 0.8), cm)
        else:
            m.cube('armorBody', (-4.7, 23.1, -3.6), (9.4, 3.7, 0.8), cm)
        m.cube('armorBody', (-4.7, 23.1, 2.8), (9.4, 4.3, 0.8), cm)
        m.both('armorBody', (-5.3, 23.1, -2.9), (0.8, 4.0, 5.8), cm)
    y0 = 12.6 - length
    skirt = lambda p: mat(c, post=posts(p, hem(edge)), faces={'south': c})
    if open_front:
        m.both('clothFront', (-5, y0, -3.35), (4.2, length, 0.8), skirt(front_post))
        m.cube('clothFront', (-0.8, y0 + 0.4, -2.9), (1.6, length - 0.4, 0.4), mat(lining))
    else:
        m.cube('clothFront', (-5, y0, -3.35), (10, length, 0.8), skirt(front_post))
    m.cube('clothBack', (-5, y0, 2.55), (10, length, 0.8), skirt(back_post))
    m.both('clothRight', (-5.35, y0, -2.9), (0.8, length, 5.8), skirt(None))


def mantle(m, c, trim):
    post = lambda f, i: (hline(i, -1, trim), hline(i, -2, trim)) if f not in ('up', 'down') else None
    m.cube('armorBody', (-5.6, 19.8, -3.6), (11.2, 4.4, 7.2), mat(c, post=post))
    m.both('armorRightArm', (-9.3, 20.4, -3.1), (4.6, 3.8, 6.2), mat(c, post=post))


def plate_armor(m, c, lace, under, crest=None):
    d = shade(c, 0.68)

    def lam(face, img):
        if face in ('up', 'down'): return
        for n, y in enumerate(range(2, img.shape[0], 3)):
            hline(img, y, d)
            if n % 2 == 0:
                for x in range(2, img.shape[1], 4): px(img, x, y, mix(c, lace, 0.6))
        border(img, d, 'lr')
    shirt(m, under)
    m.cube('armorBody', (-4, 16.8, -2), (8, 6.8, 4), mat(c, post=posts(lam, on('north', (lambda img: decal(img, crest, {'R': RED, 'W': WHITE, '#': GOLD}, cy=0.45)) if crest else (lambda img: None)))), 1.0)
    m.cube('armorBody', (-4, 12.6, -2), (8, 4.2, 4), mat(c, post=lam), 0.8)
    for i, (x, y, w, dz) in enumerate(((-8.9, 21.1, 4.6, 5.8), (-9.3, 19.5, 5.0, 6.0), (-9.6, 17.9, 5.3, 6.2))):
        m.both('armorRightArm', (x, y, -dz / 2), (w, 1.7, dz), mat(c, post=lam))
    forearm(m, c, post=lam)
    tas = mat(c, post=posts(lam, hem(d)))
    m.both('clothFront', (-4.7, 5.8, -3.35), (4.3, 6.8, 0.8), tas)
    m.both('clothBack', (-4.7, 5.8, 2.55), (4.3, 6.8, 0.8), tas)
    m.both('clothRight', (-5.45, 6.2, -2.6), (0.8, 6.4, 5.2), tas)


def rope_belt(m, c, tails=True):
    d = shade(c, 0.7)

    def twist(face, img):
        if face in ('up', 'down'): return
        for x in range(img.shape[1]):
            for y in range(img.shape[0]):
                if (x + y) % 3 == 0: px(img, x, y, d)
    rm = mat(c, post=twist)
    m.cube('armorBody', (-4, 12.2, -2), (8, 2, 4), rm, 1.3)
    m.cube('bow', (-4.8, 11.0, 3.1), (3.8, 3.6, 1.4), rm, rot=(0, 0, 22), piv=(-1, 12.6, 3.8))
    m.cube('bow', (1.0, 11.0, 3.1), (3.8, 3.6, 1.4), rm, rot=(0, 0, -22), piv=(1, 12.6, 3.8))
    m.cube('bow', (-1.1, 11.5, 3.0), (2.2, 2.8, 1.8), rm)
    if tails:
        m.cube('bow', (-1.7, 5.6, 3.3), (1.3, 6, 0.9), rm, rot=(0, 0, -6), piv=(-1, 11.6, 3.7))
        m.cube('bow', (0.4, 4.8, 3.3), (1.3, 6.8, 0.9), rm, rot=(0, 0, 6), piv=(1, 11.6, 3.7))


def waist_cloth(m, c, length=8.5):
    d = shade(c, 0.74)
    cm = mat(c, post=hem(d))
    m.cube('clothFront', (-2.6, 12.4 - length, -3.2), (5.2, length, 0.6), cm)
    m.cube('clothBack', (-4.6, 12.4 - length, 2.6), (9.2, length, 0.6), cm)
    m.both('clothRight', (-5.2, 12.4 - length, -1.2), (0.6, length, 3.9), cm)


def gourd(m, c=col('c9a468')):
    d = shade(c, 0.62)
    marks = lambda f, i: [px(i, x, y, d) for x in range(1, i.shape[1] - 1, 3) for y in range(1, i.shape[0] - 1, 4)]
    gm = mat(c, grad=0.22, post=marks)
    m.cube('armorBody', (-2.9, 13.2, 2.9), (5.8, 5.6, 4.6), gm)
    m.cube('armorBody', (-2.2, 18.6, 3.2), (4.4, 4.2, 3.8), gm)
    m.cube('armorBody', (-0.8, 22.6, 4.2), (1.6, 1.5, 1.6), mat(shade(c, 0.8)))
    m.cube('armorBody', (-0.9, 11.4, -3.25), (1.8, 14.4, 0.5), mat(col('8a8478'), post=lambda f, i: border(i, col('5c574e'), 'lr')),
           rot=(0, 0, 38), piv=(0, 18.4, -3))
    m.cube('armorBody', (-0.9, 11.4, 2.45), (1.8, 14.4, 0.5), mat(col('8a8478')), rot=(0, 0, -38), piv=(0, 18.4, 2.7))


def scroll_back(m):
    paper = mat(col('e3d7b4'), post=lambda f, i: (border(i, col('b9a878'), 'tb')))
    m.cube('armorBody', (-4.2, 13.0, 2.9), (8.4, 2.8, 2.8), paper)
    m.both('armorBody', (-5.2, 12.8, 2.7), (1.0, 3.2, 3.2), mat(RED))


def tanto(m):
    m.cube('armorBody', (-0.6, 12.6, 3.0), (1.2, 8.6, 0.9), mat(BLACK), rot=(0, 0, 32), piv=(0, 18, 3.4))
    m.cube('armorBody', (-0.55, 21.2, 3.05), (1.1, 3.2, 0.8), mat(col('7a2a2a'), post=rows(BLACK, 2, 1)), rot=(0, 0, 32), piv=(0, 18, 3.4))


def chest_plate(m, c):
    d = shade(c, 0.72)
    m.cube('armorBody', (-4, 14.2, -2), (8, 9.4, 4), mat(c, grad=0.2, post=lambda f, i: (border(i, d), hline(i, i.shape[0] // 2, d)) if f not in ('up', 'down') else None), 0.8)
    m.both('armorBody', (-3.6, 22.6, -2.6), (1.6, 1.6, 5.2), mat(shade(c, 0.85)))


def harness(m, c=col('5a4636')):
    belt = mat(c, post=lambda f, i: border(i, shade(c, 0.7), 'lr'))
    m.cube('armorBody', (-1.0, 11.6, -2.75), (2.0, 14, 0.5), belt, rot=(0, 0, -36), piv=(0, 18.4, -2.5))
    m.cube('armorBody', (-1.0, 11.6, 2.25), (2.0, 14, 0.5), belt, rot=(0, 0, 36), piv=(0, 18.4, 2.5))
    m.cube('armorBody', (-4, 12, -2), (8, 1.8, 4), mat(c, post=on('north', lambda img: rect(img, img.shape[1] // 2 - 1, 0, img.shape[1] // 2 + 1, img.shape[0], METAL))), 0.5)


# ---------------------------------------------------------------- legs and feet

def pants(m, c, post=None, inf=0.3, holster=None, wrap=False, belt=None):
    d = shade(c, 0.75)

    def pp(face, img):
        if belt and face not in ('up', 'down'): rect(img, 0, 0, img.shape[1], 2, belt)
        if post: post(face, img)
    m.both('armorRightLeg', (-3.9, 0, -2), (4, 12, 4), mat(c, post=posts(hem(d), pp)), inf)
    if wrap:
        m.cube('armorRightLeg', (-3.9, 6.0, -2), (4, 3.4, 4), mat(BANDAGE, post=rows(shade(BANDAGE, 0.8), 2, 1)), 0.42)
    if holster:
        m.cube('armorRightLeg', (-5.0, 6.1, -1.5), (1.1, 3.2, 3.0), mat(holster, post=lambda f, i: border(i, shade(holster, 0.65))))


def knee_guards(m, c):
    m.both('armorRightLeg', (-3.7, 4.6, -2.75), (3.6, 3.2, 0.7), mat(c, grad=0.25, post=lambda f, i: border(i, shade(c, 0.7))))


def sandals(m, c, shin=None, tall=5.0):
    wrap = shin or c
    strap, d = shade(c, 0.8), shade(wrap, 0.78)

    def boot(face, img):
        if face in ('up', 'down'): return
        h, w = img.shape[:2]
        top = h - 5
        for y in range(1, top, 2): hline(img, y, d)
        rect(img, 0, top, w, h, strap)
        if face == 'north':
            rect(img, 1, top + 2, w - 1, h - 1, (0, 0, 0), 0)   # open toes
            vline(img, w // 2, strap, top + 2, h - 1)
        elif face in ('east', 'west'):
            rect(img, 2, top + 2, w - 2, h - 1, (0, 0, 0), 0)
    m.both('armorRightBoot', (-3.9, 0, -2), (4, tall, 4), mat(wrap, post=boot), 0.5)
    m.both('armorRightBoot', (-4.45, 0, -2.75), (5.1, 0.6, 5.5), mat(shade(c, 0.55)))


def geta(m, c=RED):
    m.both('armorRightBoot', (-4.4, 1.3, -2.9), (5, 0.7, 5.8), mat(c, post=lambda f, i: border(i, shade(c, 0.7))))
    m.both('armorRightBoot', (-4.2, 0, -1.9), (4.6, 1.3, 1.0), mat(shade(c, 0.8)))
    m.both('armorRightBoot', (-4.2, 0, 0.9), (4.6, 1.3, 1.0), mat(shade(c, 0.8)))
    m.both('armorRightBoot', (-3.9, 2.0, -2), (4, 0.9, 4), mat(BLACK), 0.45)


def greaves(m, c):
    d = shade(c, 0.68)
    m.both('armorRightBoot', (-3.9, 0.6, -2), (4, 6.2, 4), mat(c, post=posts(rows(d, 3, 2), hem(d))), 0.55)
    m.both('armorRightBoot', (-4.45, 0, -2.75), (5.1, 0.7, 5.5), mat(BLACK))


# ---------------------------------------------------------------- the sets

VILLAGES = {  # vest, shirt, band cloth, symbol, en, tr
    'leaf': ('5f7f4b', '2c3b63', '2c3b63', 'leaf', 'Konoha', 'Konoha'),
    'sand': ('b39a6b', '4a3a2e', '2e2c2b', 'sand', 'Suna', 'Suna'),
    'mist': ('6f8ba1', '3d4654', '2f3e55', 'mist', 'Kiri', 'Kiri'),
    'cloud': ('dedcd0', '3b3b40', 'dedcd0', 'cloud', 'Kumo', 'Kumo'),
    'stone': ('7b5a3c', '8c3b34', '8c3b34', 'stone', 'Iwa', 'Iwa'),
    'sound': ('6b6276', '3a3440', '3a3440', 'sound', 'Oto', 'Oto'),
    'rogue': ('3b3d42', '26272b', '26272b', None, 'Missing-nin', 'Kaçak Ninja'),
}
RANKS = {'genin': ('Genin', 'GENIN', 96), 'chunin': ('Chunin', 'CHUNIN', 192), 'jonin': ('Jonin', 'JONIN', 384)}
SETS = []  # (key, en, tr, tier, rank, price, builder, icons)


def village_set(v, rank):
    vest, sh, band, sym, en, tr = VILLAGES[v]
    vest, sh, band = col(vest), col(sh), col(band)
    emblem = SWIRL if v == 'leaf' else None

    def build(m):
        headband(m, band, sym, slashed=(v == 'rogue'))
        if rank == 'genin':
            shirt(m, sh, sleeve=5.5, collar_mesh=True)
            forearm(m, BANDAGE, h=5.2, inf=0.42)
        else:
            shirt(m, sh)
            flak(m, vest, shoulders=(rank == 'jonin'), emblem=emblem if rank == 'jonin' else None)
            if rank == 'jonin': forearm(m, METAL, h=4.2)
        if v == 'mist':
            pants(m, shade(sh, 0.9), post=rows(shade(sh, 1.35), 2, 1), holster=shade(sh, 0.6), wrap=True)
        else:
            pants(m, shade(sh, 0.9), holster=shade(sh, 0.6), wrap=True)
        if rank == 'jonin': knee_guards(m, METAL)
        sandals(m, band if v != 'cloud' else sh, shin=BANDAGE if rank == 'genin' else None)
    rk = RANKS[rank]
    chest_kind = 'shirt' if rank == 'genin' else 'vest'
    chest_cols = (sh, BANDAGE, sh) if rank == 'genin' else (vest, shade(vest, 0.8), sh)
    SETS.append((f'{v}_{rank}', f'{en} {rk[0]}', f'{tr} {rk[0]}', 'RANK', rk[1], rk[2], build,
                 {'helmet': ('band', band, METAL, band), 'chest': (chest_kind,) + chest_cols,
                  'legs': (shade(sh, 0.9), BANDAGE, shade(sh, 0.6)), 'boots': (band if v != 'cloud' else sh,)}))


for _v in VILLAGES:
    for _r in RANKS: village_set(_v, _r)

AK_BLACK, AK_LINING = col('24232a'), col('8f1d22')
CLOUDS = {'R': col('c22a2e'), 'W': WHITE}


def akatsuki_cloak(m, open_front=False):
    cloak(m, AK_BLACK, AK_LINING, open_front=open_front,
          front_post=on('north', lambda img: (decal(img, CLOUD_S if open_front else CLOUD, CLOUDS, cx=0.5, cy=0.3), decal(img, CLOUD_S, CLOUDS, cx=0.3 if not open_front else 0.5, cy=0.78))),
          back_post=on('south', lambda img: (decal(img, CLOUD, CLOUDS, cx=0.35, cy=0.25), decal(img, CLOUD, CLOUDS, cx=0.65, cy=0.72))),
          body_post=lambda f, img: decal(img, CLOUD, CLOUDS, cy=0.4) if f == 'south' else (decal(img, CLOUD_S, CLOUDS, cx=0.28, cy=0.55) if f == 'north' and not open_front else None),
          sleeve_post=lambda f, img: decal(img, CLOUD_S, CLOUDS, cy=0.55) if f in ('east', 'west') else None, trim=AK_LINING)
    pants(m, col('2b2c33'))
    sandals(m, col('2b2c33'), shin=WHITE)


def add(key, en, tr, tier, rank, price, build, icons):
    SETS.append((key, en, tr, tier, rank, price, build, icons))


AK_ICONS = lambda helm: {'helmet': helm, 'chest': ('cloak', AK_BLACK, AK_LINING, col('c22a2e')),
                         'legs': (col('2b2c33'), col('2b2c33'), col('2b2c33')), 'boots': (col('2b2c33'),)}


def b_anbu(m):
    anbu_mask(m)
    shirt(m, col('26272c'), sleeve=4.5)
    chest_plate(m, col('9aa0a8'))
    forearm(m, col('9aa0a8'), h=5.2)
    tanto(m)
    pants(m, col('26272c'), holster=BLACK, wrap=True)
    knee_guards(m, col('9aa0a8'))
    sandals(m, col('26272c'))
add('anbu', 'ANBU', 'ANBU', 'CHARACTER', 'ANBU', 640, b_anbu,
    {'helmet': ('mask', col('eeeae0'), RED, RED), 'chest': ('vest', col('9aa0a8'), col('7c828a'), col('26272c')),
     'legs': (col('26272c'), BANDAGE, BLACK), 'boots': (col('26272c'),)})


def b_akatsuki(m):
    straw_hat(m)
    akatsuki_cloak(m)
add('akatsuki', 'Akatsuki', 'Akatsuki', 'CHARACTER', 'JONIN', 768, b_akatsuki, AK_ICONS(('hat', STRAW, WHITE, WHITE)))


def b_kakashi(m):
    headband(m, col('2c3b63'), 'leaf')
    m.cube('armorHead', (0.2, 26.6, -4.95), (4.4, 3.2, 0.45), mat(col('2c3b63')), rot=(0, 0, 14), piv=(2.4, 28.6, -4.7))  # over the left eye
    face_mask(m, col('2a3350'))
    shirt(m, col('2c3b63'))
    flak(m, col('5f7f4b'), shoulders=True, emblem=SWIRL)
    forearm(m, col('2a2c33'), h=3.6)
    m.both('armorRightArm', (-8.2, 12.5, -2.9), (4.4, 2.6, 0.5), mat(METAL, grad=0.25))
    pants(m, col('28355a'), holster=col('1c2440'), wrap=True)
    sandals(m, col('2c3b63'))
add('kakashi', 'Kakashi', 'Kakashi', 'CHARACTER', 'JONIN', 896, b_kakashi,
    {'helmet': ('band', col('2c3b63'), METAL, col('2a3350')), 'chest': ('vest', col('5f7f4b'), col('4c663c'), col('2c3b63')),
     'legs': (col('28355a'), BANDAGE, col('1c2440')), 'boots': (col('2c3b63'),)})


def b_itachi(m):
    headband(m, col('2c3b63'), 'leaf', slashed=True)
    akatsuki_cloak(m, open_front=True)
    m.cube('armorBody', (-2.2, 21.6, -3.2), (4.4, 0.6, 0.5), mat(METAL, post=lambda f, i: [px(i, x, 0, col('5b6068')) for x in range(1, i.shape[1], 3)]))
add('itachi', 'Itachi', 'Itachi', 'CHARACTER', 'JONIN', 960, b_itachi, AK_ICONS(('band', col('2c3b63'), METAL, col('2c3b63'))))


def b_kisame(m):
    headband(m, col('2f3e55'), 'mist', slashed=True)
    akatsuki_cloak(m)
add('kisame', 'Kisame', 'Kisame', 'CHARACTER', 'JONIN', 960, b_kisame, AK_ICONS(('band', col('2f3e55'), METAL, col('2f3e55'))))


def b_pain(m):
    headband(m, col('2b2c33'), 'rain', slashed=True)
    piercings(m)
    akatsuki_cloak(m)
add('pain', 'Pain', 'Pain', 'CHARACTER', 'JONIN', 1024, b_pain, AK_ICONS(('band', col('2b2c33'), METAL, col('e07a1f'))))


def b_obito(m):
    spiral_mask(m)
    indigo = col('2f2a4a')
    cloak(m, indigo, col('1f1c30'), collar=False, front_post=on('north', lambda img: decal(img, FAN, {'R': RED, 'W': WHITE}, cy=0.3)),
          back_post=on('south', lambda img: decal(img, FAN, {'R': RED, 'W': WHITE}, cy=0.3)))
    m.cube('armorBody', (-4.4, 21.6, -2.6), (8.8, 2.6, 5.2), mat(col('4f7a52'), post=hem(col('3a5c3d'))))  # scarf
    m.cube('clothFront', (1.4, 14.4, -3.6), (1.8, 7.4, 0.4), mat(col('4f7a52'), post=hem(col('3a5c3d'))))
    pants(m, col('242230'))
    sandals(m, col('242230'), shin=WHITE)
add('obito', 'Obito', 'Obito', 'CHARACTER', 'JONIN', 1024, b_obito,
    {'helmet': ('mask', col('e07a1f'), col('8a4a12'), col('8a4a12')), 'chest': ('cloak', col('2f2a4a'), col('4f7a52'), col('4f7a52')),
     'legs': (col('242230'),) * 3, 'boots': (col('242230'),)})


def b_sasuke(m):
    headband(m, col('232a45'), 'leaf', slashed=True)
    grey = col('d9d6cc')
    shirt(m, grey, sleeve=7, post=on('north', lambda img: (rect(img, img.shape[1] // 2 - 2, 0, img.shape[1] // 2 + 2, 12, col('c9a184')), vline(img, img.shape[1] // 2 - 3, shade(grey, 0.7)), vline(img, img.shape[1] // 2 + 2, shade(grey, 0.7)))), inf=0.5)
    m.cube('armorBody', (-3.6, 22.8, 2.2), (7.2, 2.8, 0.9), mat(grey))
    m.both('armorBody', (-4.5, 22.8, -1.6), (0.9, 2.5, 4.2), mat(grey))
    m.cube('armorBody', (-4, 12, -2), (8, 12, 4), mat(grey, post=on('south', lambda img: decal(img, FAN, {'R': RED, 'W': WHITE}, cy=0.25)), faces={}), 0.52)
    forearm(m, col('232a45'), h=5.4)
    rope_belt(m, col('7a5aa6'))
    waist_cloth(m, col('2a3152'))
    pants(m, col('2a3152'))
    sandals(m, col('232a45'), shin=col('232a45'), tall=6.5)
add('sasuke', 'Sasuke', 'Sasuke', 'CHARACTER', 'JONIN', 960, b_sasuke,
    {'helmet': ('band', col('232a45'), METAL, col('232a45')), 'chest': ('shirt', col('d9d6cc'), col('c9a184'), col('7a5aa6')),
     'legs': (col('2a3152'), col('2a3152'), col('232a45')), 'boots': (col('232a45'),)})


def b_naruto(m):
    orange, blk = col('f08a1c'), col('26262b')
    headband(m, blk, 'leaf')

    def jacket(face, img):
        if face in ('up', 'down'): return
        rect(img, 0, 0, img.shape[1], 9, blk)
        if face == 'north': vline(img, img.shape[1] // 2, shade(orange, 0.6), 9)
        if face == 'south': decal(img, SWIRL, {'#': RED}, cy=0.62)
    m.cube('armorBody', (-4, 12, -2), (8, 12, 4), mat(orange, post=posts(jacket, hem(shade(orange, 0.7)))), 0.6)
    arm = lambda face, img: (rect(img, 0, 0, img.shape[1], 8, blk), decal(img, ["WWW", "W.W", "WWW"], {'W': WHITE}, cy=0.25) if face in ('east', 'west') else None) if face not in ('up', 'down') else None
    m.both('armorRightArm', (-8, 12.6, -2), (4, 11.4, 4), mat(orange, post=posts(arm, hem(blk))), 0.55)
    roll = mat(blk, grad=0.25)
    m.cube('armorBody', (-3.2, 22.9, -3.1), (6.4, 1.8, 1.0), roll)
    m.cube('armorBody', (-3.4, 22.9, 2.1), (6.8, 2.2, 1.0), roll)
    m.both('armorBody', (-4.3, 22.9, -2.2), (1.0, 2.0, 4.4), roll)
    pants(m, orange, holster=blk, wrap=True)
    sandals(m, blk)
add('naruto', 'Naruto', 'Naruto', 'CHARACTER', 'JONIN', 960, b_naruto,
    {'helmet': ('band', col('26262b'), METAL, col('26262b')), 'chest': ('shirt', col('f08a1c'), col('26262b'), col('26262b')),
     'legs': (col('f08a1c'), BANDAGE, col('26262b')), 'boots': (col('26262b'),)})


def b_gaara(m):
    maroon = col('7a2a2e')
    headband(m, col('2e2c2b'), 'sand', tails=False)
    cloak(m, maroon, col('4a1a1d'), collar=False, open_front=True, length=9.5, cuffs=False)
    m.cube('armorBody', (-4.6, 22.8, 2.4), (9.2, 2.6, 0.9), mat(maroon))
    m.both('armorBody', (-5.1, 22.8, -2.4), (0.9, 2.4, 5.0), mat(maroon))
    m.cube('armorBody', (-4, 14, -2), (8, 6.5, 4), mat(col('8a8478'), post=lambda f, i: border(i, col('5c574e'), 'tb') if f not in ('up', 'down') else None), 1.15)
    gourd(m)
    pants(m, col('3a2326'))
    sandals(m, col('2e2c2b'), shin=col('3a2326'))
add('gaara', 'Gaara', 'Gaara', 'CHARACTER', 'JONIN', 960, b_gaara,
    {'helmet': ('band', col('2e2c2b'), METAL, col('2e2c2b')), 'chest': ('cloak', col('7a2a2e'), col('8a8478'), col('c9a468')),
     'legs': (col('3a2326'),) * 3, 'boots': (col('2e2c2b'),)})


def b_zabuza(m):
    headband(m, col('2f3e55'), 'mist', tails=False)
    bandage_mask(m)
    harness(m)
    camo = lambda f, i: [px(i, x, y, col('d8d8d0')) for x in range(i.shape[1]) for y in range(i.shape[0]) if (x * 3 + y * 5) % 7 < 2]
    m.both('armorRightArm', (-8, 12.3, -2), (4, 7, 4), mat(col('6f7780'), post=camo), 0.5)
    pants(m, col('7f8fa0'), post=rows(col('5d6c7c'), 2, 1), belt=col('5a4636'))
    m.both('armorRightBoot', (-3.9, 2.5, -2), (4, 6, 4), mat(col('6f7780'), post=camo), 0.52)
    sandals(m, col('2f3e55'), tall=2.6)
add('zabuza', 'Zabuza', 'Zabuza', 'CHARACTER', 'JONIN', 896, b_zabuza,
    {'helmet': ('band', col('2f3e55'), METAL, BANDAGE), 'chest': ('shirt', col('5a4636'), col('6f7780'), col('6f7780')),
     'legs': (col('7f8fa0'), col('5d6c7c'), col('5a4636')), 'boots': (col('6f7780'),)})


def b_jiraiya(m):
    green, red = col('6f8a5c'), col('b3312f')
    headband(m, col('3a3d44'), 'oil', tails=False, horns=METAL)
    shirt(m, green, collar_mesh=True)
    cloak(m, red, col('7d1f1f'), collar=False, open_front=True, length=6.5, cuffs=True,
          sleeve_post=lambda f, i: decal(i, ["YY", "YY"], {'Y': GOLD}, cy=0.3) if f in ('east', 'west') else None)
    scroll_back(m)
    forearm(m, col('3a3d44'), post=mesh, h=4.4, inf=0.45)
    pants(m, green, belt=BLACK)
    geta(m)
add('jiraiya', 'Jiraiya', 'Jiraiya', 'CHARACTER', 'JONIN', 960, b_jiraiya,
    {'helmet': ('band', col('3a3d44'), METAL, METAL), 'chest': ('cloak', col('b3312f'), col('6f8a5c'), GOLD),
     'legs': (col('6f8a5c'), col('6f8a5c'), BLACK), 'boots': (RED,)})


def b_orochimaru(m):
    tan, purple = col('cbbd9a'), col('6d4f96')
    headband(m, col('3a3440'), 'sound', tails=False)
    shirt(m, col('2a2a30'))
    m.cube('armorBody', (-4, 12, -2), (8, 11, 4), mat(tan, post=posts(hem(shade(tan, 0.75)), on('north', lambda img: (rect(img, img.shape[1] // 2 - 2, 0, img.shape[1] // 2 + 2, 7, col('2a2a30')))))), 0.7)
    m.both('armorRightArm', (-8, 17, -2), (4, 7, 4), mat(tan, post=hem(shade(tan, 0.75))), 0.62)
    rope_belt(m, purple)
    waist_cloth(m, tan, length=7)
    pants(m, col('2a2a30'))
    sandals(m, col('2a2a30'), shin=BANDAGE, tall=6)
add('orochimaru', 'Orochimaru', 'Orochimaru', 'CHARACTER', 'JONIN', 960, b_orochimaru,
    {'helmet': ('band', col('3a3440'), METAL, col('3a3440')), 'chest': ('shirt', col('cbbd9a'), col('2a2a30'), col('6d4f96')),
     'legs': (col('2a2a30'),) * 3, 'boots': (col('2a2a30'),)})

KAGE = {'hokage': ('fire', 'c8312e', 'Hokage'), 'kazekage': ('wind', '3f8f5a', 'Kazekage'), 'mizukage': ('water', '2f62b0', 'Mizukage'),
        'raikage': ('lightning', 'd9b32c', 'Raikage'), 'tsuchikage': ('earth', '8a5a34', 'Tsuchikage')}


def kage_set(key):
    glyph, c, name = KAGE[key]
    c = col(c)

    def build(m):
        kage_hat(m, c, glyph)
        stripe = on('north', lambda img: rect(img, img.shape[1] // 2 - 2, 0, img.shape[1] // 2 + 2, img.shape[0], c))
        cloak(m, WHITE, shade(WHITE, 0.8), collar=False, front_post=stripe, body_post=lambda f, i: stripe(f, i), trim=c)
        mantle(m, c, shade(c, 0.7))
        m.cube('clothBack', (-2.4, 4.0, 3.36), (4.8, 6.4, 0.1), mat(c, post=on('south', lambda img: decal(img, KANJI[glyph], {'#': WHITE}))))
        pants(m, col('2b2c33'))
        sandals(m, col('2b2c33'), shin=WHITE)
    add(key, name, name, 'LEGENDARY', 'KAGE', 2048, build,
        {'helmet': ('khat', WHITE, WHITE, c), 'chest': ('robe', WHITE, c, c), 'legs': (col('2b2c33'),) * 3, 'boots': (col('2b2c33'),)})


for _k in KAGE: kage_set(_k)


def b_madara(m):
    navy, red = col('232a45'), col('9c2a2a')
    headband(m, navy, None, plate=col('7a2424'), tails=False)
    plate_armor(m, red, col('d9c9a0'), navy)
    m.cube('armorBody', (-4.2, 22.6, 2.2), (8.4, 3.0, 0.9), mat(navy))
    m.both('armorBody', (-4.9, 22.6, -2.0), (0.9, 2.8, 4.8), mat(navy))
    m.cube('armorBody', (-2.2, 15.6, 3.05), (4.4, 5.2, 0.1), mat(navy, post=on('south', lambda img: decal(img, FAN, {'R': RED, 'W': WHITE}))))
    pants(m, navy)
    greaves(m, red)
add('madara', 'Madara', 'Madara', 'LEGENDARY', 'KAGE', 2560, b_madara,
    {'helmet': ('band', col('232a45'), col('7a2424'), col('232a45')), 'chest': ('plate', col('9c2a2a'), col('9c2a2a'), col('d9c9a0')),
     'legs': (col('232a45'),) * 3, 'boots': (col('9c2a2a'),)})


def b_hashirama(m):
    blk, red = col('2a2a2e'), col('a8322c')
    headband(m, col('efe9d8'), 'senju')
    plate_armor(m, red, col('e8dcb8'), blk)
    pants(m, blk)
    greaves(m, red)
add('hashirama', 'Hashirama', 'Hashirama', 'LEGENDARY', 'KAGE', 2560, b_hashirama,
    {'helmet': ('band', col('efe9d8'), METAL, col('efe9d8')), 'chest': ('plate', col('a8322c'), col('a8322c'), col('e8dcb8')),
     'legs': (col('2a2a2e'),) * 3, 'boots': (col('a8322c'),)})


def b_samurai(m):
    steel, lace = col('5d6672'), col('c9a24a')
    kabuto(m, steel)
    plate_armor(m, steel, lace, col('2a2c33'))
    pants(m, col('34363d'), belt=col('8a2a2a'))
    knee_guards(m, steel)
    greaves(m, steel)
add('samurai', 'Iron Samurai', 'Demir Samuray', 'LEGENDARY', 'JONIN', 2048, b_samurai,
    {'helmet': ('kabuto', col('5d6672'), col('3a2a2a'), GOLD), 'chest': ('plate', col('5d6672'), col('5d6672'), col('c9a24a')),
     'legs': (col('34363d'), col('5d6672'), col('8a2a2a')), 'boots': (col('5d6672'),)})

# ---------------------------------------------------------------- icons

ICONS = {
 'band': ["................", "................", "................", "...AAAAAAAAAA...", "..AABBBBBBBBAA..", "..ABBbBBBBbBBA..", "..AABBBBBBBBAA..",
          "...AAAAAAAAaa...", "............aA..", "...........aAA..", "..........aAA...", "..........AA....", ".........aA.....", "................", "................", "................"],
 'hat': ["................", ".......AA.......", "......AAAA......", ".....AAaAAA.....", "....AAAaAAAA....", "...AAAAAaAAAA...", "..AAAAAAAaAAAA..",
         ".AAaAAAAAAAaAAA.", "AAAAAAAAAAAAAAAA", ".aaaaaaaaaaaaaa.", ".B.B.B.B.B.B.B..", ".B.B.B.B.B.B.B..", ".B.B.B.B.B.B.B..", "...B...B...B....", "................", "................"],
 'khat': ["................", "......AAAA......", ".....AAAAAA.....", "....AAACCAAA....", "...AAACCCCAAA...", "..AAAACCCCAAAA..", ".AAAAACCCCAAAAA.",
          "AAAAAAAAAAAAAAAA", ".CCCCCCCCCCCCCC.", "..B..........B..", "..B..........B..", "..B..........B..", "..B..........B..", "................", "................", "................"],
 'mask': ["................", "................", "....AAAAAAAA....", "...AAAAAAAAAA...", "..AAAAAAAAAAAA..", "..AAKKAAAAKKAA..", "..AAKKAAAAKKAA..",
          "..AAAAAAAAAAAA..", "..ACAAAAAAAACA..", "..ACCAAAAAACCA..", "...AAAAAAAAAA...", "...AAACCCCAAA...", "....AAAAAAAA....", ".....aaaaaa.....", "................", "................"],
 'kabuto': ["................", "...C........C...", "...CC......CC...", "....CC.AA.CC....", ".....CAAAAC.....", "....AAAAAAAA....", "...AAAAAAAAAA...",
            "...AaaaaaaaaA...", "..AAAAAAAAAAAA..", "..AA.KKKKKK.AA..", ".AAA.KBBBBK.AAA.", ".AAA.KBKKBK.AAA.", ".AA...KBBK...AA.", ".a.....KK.....a.", "................", "................"],
 'vest': ["................", "...AA......AA...", "..AAAA....AAAA..", ".AAAAAa..aAAAAA.", ".AAAAAAaaAAAAAA.", "..AAAAAAaAAAAA..", "..ABBBAAaABBBA..",
          "..ABBBAAaABBBA..", "..ABBBAAaABBBA..", "..AAAAAAaAAAAA..", "..AAAAAAaAAAAA..", "..ABBAAAaAABBA..", "..ABBAAAaAABBA..", "..AAAAAAaAAAAA..", "..aaaaaaaaaaaa..", "................"],
 'cloak': ["....AA....AA....", "...AAAA..AAAA...", "...AAAAAAAAAA...", "..AAAAAaaAAAAA..", ".AAAAAAaaAAAAAA.", "AAAAAAAaaAAAAAAA", "AAA.AAAaaAAA.AAA",
           "AA..ACCaaAAA..AA", "AA..CCCCaAAA..AA", "....ACCaaAAA....", "....AAAaaACC....", "....AAAaaCCCC...", "...AAAAaaACCA...", "...AAAAaaAAAA...", "...AAAAaaAAAA...", "...aaaaaaaaaa..."],
 'robe': ["....BB....BB....", "...BBBB..BBBB...", "...BBBBBBBBBB...", "..BBBBBBBBBBBB..", ".BBBBBBbbBBBBBB.", "AAAbbbbCCbbbbAAA", "AAA.AAACCAAA.AAA",
          "AA..AAACCAAA..AA", "AA..AAACCAAA..AA", "....AAACCAAA....", "....AAACCAAA....", "....AAACCAAA....", "...AAAACCAAAA...", "...AAAACCAAAA...", "...AAAACCAAAA...", "...aaaaCCaaaa..."],
 'plate': ["................", ".BB..........BB.", "BBBB.AAAAAA.BBBB", "BbbBAAAAAAAABbbB", "BBBBAaCaCaCABBBB", "BbbBAAAAAAAABbbB", ".BB.AaCaCaCA.BB.",
           "....AAAAAAAA....", "....AaCaCaCA....", "....AAAAAAAA....", "...CCCCCCCCCC...", "...AAA.AA.AAA...", "...AaA.Aa.AaA...", "...AAA.AA.AAA...", "...AaA.Aa.AaA...", "................"],
 'shirt': ["................", "...AAA....AAA...", "..AAAAA..AAAAA..", ".AAAAAABBAAAAAA.", "AAAAAAABBAAAAAAA", "AAA.AAAAAAAA.AAA", "AA..AAAAAAAA..AA",
           "....AAAAAAAA....", "....AAAAAAAA....", "....AAAAAAAA....", "....AAAAAAAA....", "....AAAAAAAA....", "....CCCCCCCC....", "....AAAAAAAA....", "....aaaaaaaa....", "................"],
 'pants': ["................", "...CCCCCCCCCC...", "...AAAAAAAAAA...", "...AAAAAAAAAA...", "...AAAAaaAAAA...", "...AAAA..AAAA...", "...AAAA..AAAA...",
           "...BBBB..AAAA...", "...BBBB..AAAA...", "...AAAA..AAAA...", "...AAAA..AAAA...", "...AAAA..AAAA...", "...AAAA..AAAA...", "...AAAA..AAAA...", "...aaaa..aaaa...", "................"],
 'sandal': ["................", "................", "................", "................", "................", "..AAAA....AAAA..", "..AaaA....AaaA..",
            "..AAAA....AAAA..", "..AaaA....AaaA..", "..AAAA....AAAA..", "..A..AA...A..AA.", "..AA..AA..AA..AA", "..KKKKKK..KKKKKK", "................", "................", "................"],
}


def icon(kind, a, b, c):
    pal = {'A': a, 'a': shade(a, 0.68), 'B': b, 'b': shade(b, 0.68), 'C': c, 'K': BLACK}
    img = np.zeros((16, 16, 4), np.uint8)
    rows_ = ICONS[kind]
    for y in range(16):
        for x in range(16):
            ch = rows_[y][x]
            if ch == '.': continue
            base = pal[ch]
            f = 1.0 + 0.14 * (0.5 - y / 15.0)
            img[y, x] = shade(base, f) + (255,)
    # dark outline where a filled pixel touches empty space
    out = img.copy()
    for y in range(16):
        for x in range(16):
            if img[y, x, 3]:
                edge = any(not (0 <= x + dx < 16 and 0 <= y + dy < 16) or not img[y + dy, x + dx, 3] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                if edge: out[y, x, :3] = shade(tuple(int(v) for v in img[y, x, :3]), 0.6)
    return out


NOUN = {'band': ('Headband', 'Alın Bandı'), 'hat': ('Straw Hat', 'Hasır Şapka'), 'khat': ('Hat', 'Şapkası'), 'mask': ('Mask', 'Maskesi'),
        'kabuto': ('Helmet', 'Miğferi'), 'vest': ('Flak Jacket', 'Yeleği'), 'cloak': ('Cloak', 'Pelerini'), 'robe': ('Robe', 'Cübbesi'),
        'plate': ('Armor', 'Zırhı'), 'shirt': ('Outfit', 'Kıyafeti'), 'pants': ('Trousers', 'Pantolonu'), 'sandal': ('Sandals', 'Sandaleti')}

ANIM = {
    'idle': (4.0, {'clothFront': [(-1, 0, 0), (1.5, 0, 0)], 'clothBack': [(2, 0, 0), (-1, 0, 0)], 'clothRight': [(0, 0, 1), (0, 0, -1)],
                   'clothLeft': [(0, 0, -1), (0, 0, 1)], 'tails': [(4, 0, 0), (9, 0, 2)], 'veil': [(1, 0, 0), (-1, 0, 0)], 'bow': [(2, 0, 0), (5, 0, 0)]}),
    'walk': (1.0, {'clothFront': [(-10, 0, 0), (-3, 0, 0)], 'clothBack': [(14, 0, 0), (22, 0, 0)], 'clothRight': [(0, 0, 6), (0, 0, 10)],
                   'clothLeft': [(0, 0, -6), (0, 0, -10)], 'tails': [(28, 0, -3), (38, 0, 3)], 'veil': [(5, 0, 0), (8, 0, 0)], 'bow': [(10, 0, 0), (16, 0, 0)]}),
    'run': (0.5, {'clothFront': [(-16, 0, 0), (-8, 0, 0)], 'clothBack': [(34, 0, 0), (44, 0, 0)], 'clothRight': [(0, 0, 12), (0, 0, 16)],
                  'clothLeft': [(0, 0, -12), (0, 0, -16)], 'tails': [(55, 0, -4), (65, 0, 4)], 'veil': [(10, 0, 0), (14, 0, 0)], 'bow': [(22, 0, 0), (30, 0, 0)]}),
}


def animations():
    out = {}
    for name, (length, bones) in ANIM.items():
        b = {}
        for bone, (k0, k1) in bones.items():
            half = length / 2 if name != 'idle' else length / 2
            keys = {}
            steps = 4 if name != 'idle' else 2
            for i in range(steps + 1):
                keys[str(round(length * i / steps, 4))] = list(k0 if i % 2 == 0 else k1)
            b[bone] = {'rotation': keys}
        out['animation.armor.' + name] = {'loop': True, 'animation_length': length, 'bones': b}
    return {'format_version': '1.8.0', 'animations': out}


def update_lang(path, entries):
    s = open(path, encoding='utf-8', newline='').read()
    nl = '\r\n' if '\r\n' in s else '\n'
    lines = s.split(nl)
    index = {l.strip().split('":')[0] + '"': i for i, l in enumerate(lines) if l.strip().startswith('"')}
    last = max(i for i, l in enumerate(lines) if l.strip() == '}')
    new = []
    for k, v in entries.items():
        entry = '  ' + json.dumps(k) + ': ' + json.dumps(v, ensure_ascii=False)
        if json.dumps(k) in index:
            i = index[json.dumps(k)]
            lines[i] = entry + (',' if lines[i].rstrip().endswith(',') else '')
        else: new.append(entry)
    if new:
        k2 = last - 1
        while not lines[k2].strip(): k2 -= 1
        if not lines[k2].rstrip().endswith(','): lines[k2] += ','
        lines[k2 + 1:k2 + 1] = [e + ',' for e in new[:-1]] + [new[-1]]
    s = nl.join(lines)
    json.loads(s)
    open(path, 'w', encoding='utf-8', newline='').write(s)


def main():
    body = mannequin()
    en, tr, java, sheets = {}, {}, [], []
    for key, name_en, name_tr, tier, rank, price, build, icons in SETS:
        m = Model(key)
        m.inflate_scale = 0.25   # 2026-11-12: the first sets looked bulky on the body; layers now sit close to it
        build(m)
        m.build()
        geo = m.geo()
        for root in (RES + '/geo/armor', SRC + '/geo'):
            write_json(f'{root}/{key}.geo.json', geo)
        for root in (RES + '/textures/armor', SRC + '/textures'):
            write_png(f'{root}/{key}.png', m.atlas)
        sheets.append(preview(m, body))
        pieces = {'helmet': icons['helmet'], 'chest': icons['chest'], 'legs': ('pants',) + tuple(icons['legs']),
                  'boots': ('sandal', icons['boots'][0], icons['boots'][0], icons['boots'][0])}
        for piece, (kind, a, b, c) in pieces.items():
            item = f'armor_{key}_{piece}'
            write_png(f'{RES}/textures/item/armor/{key}_{piece}.png', icon(kind, a, b, c))
            write_json(f'{RES}/models/item/{item}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/armor/{key}_{piece}'}})
            en[f'item.{MOD}.{item}'] = f'{name_en} {NOUN[kind][0]}'
            tr[f'item.{MOD}.{item}'] = f'{name_tr} {NOUN[kind][1]}'
        en[f'armor_set.{MOD}.{key}'] = name_en
        tr[f'armor_set.{MOD}.{key}'] = name_tr
        java.append(f'    {key.upper()}("{key}", Tier.{tier}, NinjaRank.{rank}, {price}),')
        print(key, m.size, len(m.cubes))
    write_json(RES + '/animations/armor/armor.animation.json', animations())
    write_json(SRC + '/armor.animation.json', animations())
    update_lang(RES + '/lang/en_us.json', en)
    update_lang(RES + '/lang/tr_tr.json', tr)
    os.makedirs(SRC + '/previews', exist_ok=True)
    per = 6
    for i in range(0, len(sheets), per):
        row = np.concatenate(sheets[i:i + per] + [np.zeros_like(sheets[0])] * (per - len(sheets[i:i + per])), axis=1)
        write_png(f'{SRC}/previews/sheet_{i // per + 1}.png', row)
    for (key, *_), sheet in zip(SETS, sheets):
        write_png(f'{SRC}/previews/{key}.png', sheet)
    open(SRC + '/java_enum.txt', 'w', encoding='utf-8').write('\n'.join(java) + '\n')
    print(len(SETS), 'sets')


if __name__ == '__main__':
    main()
