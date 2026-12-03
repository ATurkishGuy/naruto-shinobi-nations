"""Draws the bunk bed and bed scroll item icons (16x16).
Run: python make_bunk_and_scroll.py  (writes textures/item/bunk_bed.png, bed_scroll.png and a 10x preview here)."""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations", "textures", "item"))
WOOD, WOOD_DARK, WOOD_LIGHT = (150, 104, 60), (96, 62, 34), (186, 136, 84)
RED, RED_DARK, WHITE = (178, 40, 40), (120, 24, 24), (236, 236, 236)
PAPER, PAPER_SHADE, PAPER_EDGE, INK = (238, 226, 192), (214, 198, 160), (170, 150, 110), (60, 50, 44)


def bunk():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y in range(1, 16):          # two posts
        px[1, y] = WOOD_DARK
        px[2, y] = WOOD
        px[13, y] = WOOD
        px[14, y] = WOOD_DARK
    for level in (4, 11):           # two bunks: mattress over a rail
        for x in range(3, 13):
            px[x, level] = RED
            px[x, level + 1] = RED_DARK
            px[x, level + 2] = WOOD_LIGHT
        for x in range(3, 6):
            px[x, level - 1] = WHITE  # pillow
    for x in range(1, 15):
        px[x, 1] = WOOD_LIGHT
    return im


def scroll():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y in range(3, 13):
        for x in range(3, 13):
            px[x, y] = PAPER if (x + y) % 7 else PAPER_SHADE
        px[3, y] = PAPER_EDGE
    for x in range(2, 14):
        px[x, 2] = WOOD
        px[x, 13] = WOOD_DARK
    # a little red bed on it
    for x in range(5, 11):
        px[x, 8] = RED
        px[x, 9] = WOOD_DARK
    px[5, 7] = WHITE
    px[6, 7] = WHITE
    px[5, 10] = WOOD_DARK
    px[10, 10] = WOOD_DARK
    for x in range(5, 11, 2):
        px[x, 5] = INK
    return im


images = {"bunk_bed.png": bunk(), "bed_scroll.png": scroll()}
for name, image in images.items():
    image.save(os.path.join(OUT, name))
preview = Image.new("RGBA", (36, 16), (40, 40, 40, 255))
for i, image in enumerate(images.values()):
    preview.paste(image, (i * 20, 0), image)
preview.resize((360, 160), Image.NEAREST).save(os.path.join(HERE, "bunk_and_scroll_preview.png"))
print("ok")
