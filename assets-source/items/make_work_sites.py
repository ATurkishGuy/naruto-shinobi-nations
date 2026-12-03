"""Draws the work blocks' textures (16x16): a framed wooden post with each job's sign on its sides, one top.
Run: python make_work_sites.py  (writes textures/block/work_site_<job>.png, work_site_top.png and a 10x preview here)."""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations", "textures", "block"))
WOOD, WOOD_DARK, WOOD_LIGHT, GRAIN = (150, 106, 62), (90, 58, 32), (184, 136, 86), (128, 88, 50)
IRON, IRON_DARK = (110, 114, 122), (60, 62, 68)
PLATE = (226, 214, 180)
SEAL, SEAL_DARK = (40, 120, 200), (24, 70, 130)


def base():
    im = Image.new("RGBA", (16, 16), WOOD)
    px = im.load()
    for y in range(16):
        for x in range(16):
            if (x * 5 + y * 3) % 13 == 0:
                px[x, y] = GRAIN
            elif (x + y * 7) % 17 == 0:
                px[x, y] = WOOD_LIGHT
    for i in range(16):
        px[i, 0] = px[i, 15] = IRON_DARK
        px[0, i] = px[15, i] = IRON_DARK
    # a pale sign plate in the middle
    for y in range(3, 13):
        for x in range(3, 13):
            px[x, y] = PLATE
    for i in range(3, 13):
        px[i, 3] = px[i, 12] = WOOD_DARK
        px[3, i] = px[12, i] = WOOD_DARK
    return im


def paint(points, colors):
    im = base()
    px = im.load()
    for (x, y), c in zip(points, colors):
        px[x, y] = c
    return im


def sign(pattern, palette):
    """pattern: 8 rows of 8 characters over the plate (x 4..11, y 4..11); '.' is plate."""
    im = base()
    px = im.load()
    for row, line in enumerate(pattern):
        for col, ch in enumerate(line):
            if ch != ".":
                px[4 + col, 4 + row] = palette[ch]
    return im


GOLD, GREEN, STEEL, BROWN, RED, BLUE, WHITE, GREY = (220, 180, 60), (80, 160, 60), (170, 176, 186), (110, 72, 40), (190, 50, 50), (60, 110, 200), (240, 240, 240), (120, 120, 120)
SIGNS = {
    "farm": ["...g....", "..ggg...", "...g.g..", "..g.ggg.", ".ggg.g..", "...g....", "...b....", "...b...."],
    "forest": [".....ss.", "....sss.", "...bss..", "..b.s...", ".b......", "b.......", "........", "........"],
    "mine": [".sssss..", "s..b..s.", "...b....", "...b....", "...b....", "...b....", "...b....", "........"],
    "ranch": ["........", ".ww..ww.", ".wwwwww.", "wwkwwkww", "wwwwwwww", ".wwppww.", ".w....w.", "........"],
    "repair": ["..ssss..", ".ssssss.", "...bb...", "...bb...", "...bb...", "..kkkk..", ".kkkkkk.", "........"],
    "courier": ["........", ".bbbbbb.", ".bkkkkb.", ".bbbbbb.", ".b.gg.b.", ".bbbbbb.", "........", "........"],
    "craft": ["bbbbbbbb", "bkbkbkkb", "bbbbbbbb", "bkbkbkkb", "bbbbbbbb", "b......b", "b......b", "........"],
    "gather": ["...bb...", "..b..b..", ".bbbbbb.", ".bgggb..", ".bgsgb..", ".bbbbbb.", "..b..b..", "........"],
}
PALETTE = {"g": GOLD, "s": STEEL, "b": BROWN, "w": WHITE, "k": (40, 40, 40), "p": (230, 150, 160)}

images = {f"work_site_{job}.png": sign(p, PALETTE) for job, p in SIGNS.items()}
top = base()
tp = top.load()
for y in range(3, 13):
    for x in range(3, 13):
        tp[x, y] = WOOD
for (x, y) in [(7, 5), (8, 5), (10, 7), (10, 8), (7, 10), (8, 10), (5, 7), (5, 8), (9, 6), (6, 6), (9, 9), (6, 9)]:
    tp[x, y] = SEAL
tp[7, 7] = tp[8, 8] = SEAL_DARK
images["work_site_top.png"] = top
for name, image in images.items():
    image.save(os.path.join(OUT, name))
preview = Image.new("RGBA", (len(images) * 20, 16), (40, 40, 40, 255))
for i, image in enumerate(images.values()):
    preview.paste(image, (i * 20, 0), image)
preview.resize((preview.width * 8, 128), Image.NEAREST).save(os.path.join(HERE, "work_sites_preview.png"))
print("ok")
