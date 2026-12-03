"""Draws the village depot chest (front, side, top; 16x16 each) and the work wand icon.
Run: python make_depot_and_wand.py  (writes into textures/block and textures/item, plus a 10x preview here)."""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
TEX = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations", "textures"))

WOOD, WOOD_DARK, WOOD_LIGHT, GRAIN = (138, 92, 52), (86, 54, 30), (170, 118, 70), (118, 78, 44)
IRON, IRON_DARK = (92, 96, 104), (52, 54, 60)
SEAL, SEAL_DARK, SEAL_LIGHT = (40, 120, 200), (24, 70, 130), (120, 190, 240)
PAPER, PAPER_SHADE = (236, 224, 190), (206, 190, 150)


def planks():
    im = Image.new("RGBA", (16, 16), WOOD)
    px = im.load()
    for y in range(16):
        for x in range(16):
            if y % 5 == 4:
                px[x, y] = WOOD_DARK          # plank seams
            elif (x * 3 + y * 7) % 11 == 0:
                px[x, y] = GRAIN
            elif (x + y * 5) % 13 == 0:
                px[x, y] = WOOD_LIGHT
    for i in range(16):                     # iron frame
        px[i, 0] = px[i, 15] = IRON_DARK
        px[0, i] = px[15, i] = IRON_DARK
    for corner in ((1, 1), (14, 1), (1, 14), (14, 14)):
        px[corner] = IRON
    return im


def front():
    im = planks()
    px = im.load()
    # a paper seal tag with a blue spiral, the village's mark
    for y in range(4, 12):
        for x in range(5, 11):
            px[x, y] = PAPER if (x + y) % 6 else PAPER_SHADE
    ring = [(7, 6), (8, 6), (9, 7), (9, 8), (8, 9), (7, 9), (6, 8), (6, 7)]
    for p in ring:
        px[p] = SEAL
    px[7, 7] = SEAL_DARK
    px[8, 8] = SEAL_LIGHT
    for x in range(5, 11):                  # lock band
        px[x, 12] = IRON
    px[7, 13] = px[8, 13] = IRON_DARK
    return im


def side():
    im = planks()
    px = im.load()
    for y in range(1, 15):                  # one iron strap
        px[7, y] = IRON
        px[8, y] = IRON_DARK
    return im


def top():
    im = planks()
    px = im.load()
    for x in range(1, 15):
        px[x, 7] = SEAL_DARK
        px[x, 8] = SEAL
    return im


def wand():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    # a wooden staff from bottom-left to top-right
    for i in range(2, 13):
        px[i, 15 - i] = WOOD
        px[i + 1, 15 - i] = WOOD_DARK
    # a blue paper tag tied near the top, and a white tip
    for y in range(2, 7):
        for x in range(9, 13):
            if x - 9 + (6 - y) < 6:
                px[x, y] = SEAL if (x + y) % 3 else SEAL_LIGHT
    px[13, 1] = px[14, 1] = PAPER
    px[13, 2] = PAPER_SHADE
    px[10, 6] = px[11, 6] = SEAL_DARK
    return im


def plain(seal=False):
    """Frameless planks for chests joined into one: the frame is drawn only on the group's outer edges."""
    im = Image.new("RGBA", (16, 16), WOOD)
    px = im.load()
    for y in range(16):
        for x in range(16):
            if y % 5 == 4:
                px[x, y] = WOOD_DARK
            elif (x * 3 + y * 7) % 11 == 0:
                px[x, y] = GRAIN
            elif (x + y * 5) % 13 == 0:
                px[x, y] = WOOD_LIGHT
    if seal:
        f = front().load()
        for y in range(4, 14):
            for x in range(5, 11):
                px[x, y] = f[x, y]
    return im


def iron():
    im = Image.new("RGBA", (16, 16), IRON_DARK)
    px = im.load()
    for i in range(0, 16, 4):
        px[i, 0] = IRON
    return im


outputs = {
    os.path.join(TEX, "block", "village_depot_plain.png"): plain(),
    os.path.join(TEX, "block", "village_depot_plain_front.png"): plain(True),
    os.path.join(TEX, "block", "village_depot_iron.png"): iron(),
    os.path.join(TEX, "block", "village_depot_front.png"): front(),
    os.path.join(TEX, "block", "village_depot_side.png"): side(),
    os.path.join(TEX, "block", "village_depot_top.png"): top(),
    os.path.join(TEX, "item", "work_wand.png"): wand(),
}
for path, image in outputs.items():
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)
preview = Image.new("RGBA", (len(outputs) * 20, 16), (40, 40, 40, 255))
for i, image in enumerate(outputs.values()):
    preview.paste(image, (i * 20, 0), image)
preview.resize((preview.width * 10, preview.height * 10), Image.NEAREST).save(os.path.join(HERE, "depot_and_wand_preview.png"))
print("ok")
