"""Draws the 16x16 worker contract icon: a cream scroll with wooden rollers, a red seal and a small pickaxe.
Run: python make_worker_contract.py  (writes textures/item/shinobi_worker_contract.png and a 10x preview here)."""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "naruto_shinobi_nations",
                                    "textures", "item", "shinobi_worker_contract.png"))

PAPER, PAPER_SHADE, PAPER_EDGE = (238, 226, 192), (214, 198, 160), (170, 150, 110)
WOOD, WOOD_DARK, WOOD_LIGHT = (120, 78, 44), (78, 48, 26), (156, 104, 62)
INK, SEAL, SEAL_DARK = (60, 50, 44), (196, 40, 40), (140, 24, 24)
IRON, IRON_DARK, HANDLE = (196, 200, 206), (120, 124, 132), (126, 86, 50)

im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
px = im.load()
# the paper, slanted a little by its shading
for y in range(3, 13):
    for x in range(3, 13):
        px[x, y] = PAPER if (x + y) % 7 else PAPER_SHADE
for y in range(3, 13):
    px[3, y] = PAPER_EDGE
    px[12, y] = PAPER_SHADE
# rollers above and below
for x in range(2, 14):
    px[x, 2] = WOOD_LIGHT if x < 13 else WOOD
    px[x, 13] = WOOD if x < 13 else WOOD_DARK
for end in (1, 14):
    px[end, 2] = WOOD_DARK
    px[end, 13] = WOOD_DARK
# lines of writing
for y in (5, 7):
    for x in range(5, 11):
        if (x + y) % 3:
            px[x, y] = INK
# a small pickaxe: head across, handle down to the seal
for x in range(5, 10):
    px[x, 9] = IRON
px[5, 10] = IRON_DARK
px[9, 10] = IRON_DARK
px[7, 10] = HANDLE
px[7, 11] = HANDLE
# the red seal
px[10, 10], px[11, 10], px[10, 11], px[11, 11] = SEAL, SEAL_DARK, SEAL_DARK, SEAL

im.save(OUT)
im.resize((160, 160), Image.NEAREST).save(os.path.join(HERE, "shinobi_worker_contract_preview.png"))
print("wrote", OUT)
